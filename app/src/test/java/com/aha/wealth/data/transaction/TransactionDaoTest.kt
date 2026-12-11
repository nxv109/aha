package com.aha.wealth.data.transaction

import androidx.room3.Room
import androidx.room3.useReaderConnection
import androidx.sqlite.driver.bundled.BundledSQLiteDriver
import com.aha.wealth.core.database.AhaDatabase
import com.aha.wealth.core.database.withAhaSetup
import com.aha.wealth.data.asset.AssetEntity
import com.aha.wealth.data.asset.ValuationEntity
import com.aha.wealth.data.platform.PlatformEntity
import com.aha.wealth.domain.platform.PlatformStatus
import com.aha.wealth.domain.platform.PlatformType
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Before
import org.junit.Test

class TransactionDaoTest {
    private val database =
        Room
            .inMemoryDatabaseBuilder<AhaDatabase>()
            .setDriver(BundledSQLiteDriver())
            .withAhaSetup()
            .build()
    private val dao = database.transactionDao()

    @After
    fun closeDatabase() = database.close()

    private fun asset(
        id: String,
        costBasis: String?,
    ) = AssetEntity(id, id, id, "fund", "vcb", "TOTAL_VALUE", null, "VND", costBasis, null, "TRACKED", null, 1L, 1L)

    private fun transaction(
        id: String,
        assetId: String = "fund",
        day: Long = 20_000L,
        counterAssetId: String? = null,
        createdAt: Long = 1L,
    ) = TransactionEntity(
        id = id,
        assetId = assetId,
        counterAssetId = counterAssetId,
        type = if (counterAssetId == null) "DEPOSIT" else "TRANSFER",
        transactionDate = day,
        quantity = null,
        unitPrice = null,
        fee = null,
        amount = "10000000",
        externalMoney = false,
        costDelta = "10000000",
        currency = "VND",
        note = null,
        status = "ACTIVE",
        canceledAt = null,
        createdAt = createdAt,
        updatedAt = createdAt,
    )

    private suspend fun costOf(assetId: String): String? = database.assetDao().getAsset(assetId)?.costBasis

    @Before
    fun addAssets() =
        runTest {
            database.platformDao().insert(
                PlatformEntity("vcb", "VCB", "vcb", PlatformType.BANK, null, PlatformStatus.ACTIVE, null, 1L, 1L),
            )
            listOf("fund" to "45000000", "cash" to null, "spare" to null).forEach { (id, cost) ->
                database.assetDao().insertAssetWithValuation(
                    asset(id, cost),
                    ValuationEntity("v-$id", id, 20_000L, null, null, "50000000", "VND", "MANUAL", 1L),
                )
            }
        }

    @Test
    fun aTransactionIsStoredWithItsAssetsNewCostBasis() =
        runTest {
            dao.insertWithCostBasis(transaction("t1"), "55000000")

            assertEquals("55000000", costOf("fund"))
            assertEquals(listOf("t1"), dao.observeAll().first().map { it.id })
            assertEquals(transaction("t1"), dao.get("t1"))

            dao.updateWithCostBasis(transaction("t1").copy(amount = "5000000", costDelta = "5000000"), "50000000")
            assertEquals("50000000", costOf("fund"))
            assertEquals("5000000", dao.get("t1")?.amount)
        }

    @Test
    fun aTransactionThatCannotBeStoredLeavesTheCostBasisAsItWas() =
        runTest {
            try {
                dao.insertWithCostBasis(transaction("t1", counterAssetId = "nowhere"), "55000000")
                fail("A transfer to an unknown asset must not be stored")
            } catch (expected: Exception) {
                // The foreign key on counter_asset_id refuses the row.
            }

            assertEquals("45000000", costOf("fund"))
            assertNull(dao.get("t1"))
        }

    @Test
    fun anAssetHoldsTransactionsAsSourceOrTarget() =
        runTest {
            dao.insertWithCostBasis(transaction("t1", assetId = "cash", counterAssetId = "fund"), null)

            assertTrue(dao.hasAny("cash"))
            assertTrue(dao.hasAny("fund"))
            assertFalse(dao.hasAny("spare"))
            assertEquals(listOf("t1"), dao.observeForAsset("fund").first().map { it.id })
            assertEquals(emptyList<String>(), dao.observeForAsset("spare").first().map { it.id })
        }

    @Test
    fun anAssetWithTransactionsCannotBeDeletedEvenAsTarget() =
        runTest {
            dao.insertWithCostBasis(transaction("t1", assetId = "cash", counterAssetId = "fund"), null)

            listOf("cash", "fund").forEach { id ->
                try {
                    database.assetDao().deleteAsset(id)
                    fail("$id has a transaction and must stay")
                } catch (expected: Exception) {
                    // ON DELETE RESTRICT.
                }
            }
            assertTrue(database.assetDao().getAsset("fund") != null)
        }

    @Test
    fun aPeriodReadsNewestFirstThroughTheDateIndex() =
        runTest {
            dao.insertWithCostBasis(transaction("old", day = 19_990L), "1")
            dao.insertWithCostBasis(transaction("a", day = 20_000L, createdAt = 1L), "2")
            dao.insertWithCostBasis(transaction("b", day = 20_000L, createdAt = 2L), "3")
            dao.insertWithCostBasis(transaction("new", day = 20_010L), "4")

            assertEquals(listOf("new", "b", "a"), dao.observeSince(20_000L).first().map { it.id })
            assertTrue(
                queryPlan("SELECT * FROM asset_transaction WHERE transaction_date >= 20000")
                    .any { "index_asset_transaction_transaction_date" in it },
            )
        }

    private suspend fun queryPlan(sql: String): List<String> =
        database.useReaderConnection { connection ->
            connection.usePrepared("EXPLAIN QUERY PLAN $sql") { statement ->
                buildList { while (statement.step()) add(statement.getText(3)) }
            }
        }

    @Test
    fun theSuggestedValuationIsStoredWithTheTransactionAndReplacesTheOldOne() =
        runTest {
            val newer = ValuationEntity("v-new", "fund", 20_000L, null, null, "60000000", "VND", "MANUAL", 2L)

            dao.insertWithCostBasis(transaction("t1"), "55000000", newer, replacingValuationId = "v-fund")

            assertEquals(listOf(newer), database.assetDao().valuations("fund"))
            assertEquals("55000000", costOf("fund"))
        }

    @Test
    fun aValuationThatCannotBeStoredLeavesTheTransactionOutAndTheOldValuationIn() =
        runTest {
            val clashing = ValuationEntity("v-cash", "fund", 20_000L, null, null, "60000000", "VND", "MANUAL", 2L)

            val failed =
                runCatching { dao.insertWithCostBasis(transaction("t1"), "55000000", clashing, "v-fund") }.isFailure

            assertTrue(failed)
            assertNull(dao.get("t1"))
            assertEquals("45000000", costOf("fund"))
            assertEquals(listOf("v-fund"), database.assetDao().valuations("fund").map { it.id })
        }
}
