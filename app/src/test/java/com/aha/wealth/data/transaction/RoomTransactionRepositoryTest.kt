package com.aha.wealth.data.transaction

import androidx.room3.Room
import androidx.sqlite.driver.bundled.BundledSQLiteDriver
import app.cash.turbine.test
import com.aha.wealth.core.database.AhaDatabase
import com.aha.wealth.core.database.withAhaSetup
import com.aha.wealth.data.asset.AssetEntity
import com.aha.wealth.data.asset.ValuationEntity
import com.aha.wealth.data.platform.PlatformEntity
import com.aha.wealth.domain.platform.PlatformStatus
import com.aha.wealth.domain.platform.PlatformType
import com.aha.wealth.domain.transaction.TransactionStatus
import com.aha.wealth.domain.transaction.TransactionType
import com.aha.wealth.domain.transaction.testTransaction
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.math.BigDecimal
import java.time.LocalDate

class RoomTransactionRepositoryTest {
    private val database =
        Room
            .inMemoryDatabaseBuilder<AhaDatabase>()
            .setDriver(BundledSQLiteDriver())
            .withAhaSetup()
            .build()
    private val repository = RoomTransactionRepository(database.transactionDao())

    private val buy =
        testTransaction(
            TransactionType.BUY,
            "9013500",
            id = "buy",
            date = LocalDate.of(2026, 12, 5),
            quantity = "0.123456",
            unitPrice = "90000",
            fee = "13500",
            externalMoney = true,
            costDelta = "9013500",
            note = "mua thêm theo kế hoạch tháng 12",
        )

    @After
    fun closeDatabase() = database.close()

    private suspend fun costOf(assetId: String): String? = database.assetDao().getAsset(assetId)?.costBasis

    @Before
    fun addAssets() =
        runTest {
            database.platformDao().insert(
                PlatformEntity(
                    "tcbs",
                    "TCBS",
                    "tcbs",
                    PlatformType.SECURITIES,
                    null,
                    PlatformStatus.ACTIVE,
                    null,
                    1L,
                    1L,
                ),
            )
            listOf("fpt" to "80000000", "cash" to null, "fund" to "45000000").forEach { (id, cost) ->
                database.assetDao().insertAssetWithValuation(
                    AssetEntity(
                        id,
                        id,
                        id,
                        "fund",
                        "tcbs",
                        "TOTAL_VALUE",
                        null,
                        "VND",
                        cost,
                        null,
                        "TRACKED",
                        null,
                        1L,
                        1L,
                    ),
                    ValuationEntity("v-$id", id, 20_000L, null, null, "50000000", "VND", "MANUAL", 1L),
                )
            }
        }

    @Test
    fun aRecordedTransactionComesBackAsItWasAndMovesTheCostBasis() =
        runTest {
            repository.observeAll().test {
                assertEquals(emptyList<Any>(), awaitItem())

                repository.record(buy, BigDecimal("89013500"))

                assertEquals(listOf(buy), awaitItem())
            }
            assertEquals(buy, repository.get("buy"))
            assertEquals("89013500", costOf("fpt"))
        }

    @Test
    fun anUpdateReplacesTheTransactionAndItsCostBasis() =
        runTest {
            repository.record(buy, BigDecimal("89013500"))
            val canceled = buy.copy(status = TransactionStatus.CANCELED, canceledAt = 9L, updatedAt = 9L)

            repository.update(canceled, BigDecimal("80000000"))

            assertEquals(canceled, repository.get("buy"))
            assertEquals("80000000", costOf("fpt"))
        }

    @Test
    fun anAssetWithoutCostBasisKeepsNone() =
        runTest {
            repository.record(testTransaction(TransactionType.OTHER, "1000", id = "o", assetId = "cash"), null)

            assertNull(costOf("cash"))
        }

    @Test
    fun aTransferBelongsToBothAssets() =
        runTest {
            val transfer =
                testTransaction(
                    TransactionType.TRANSFER,
                    "20000000",
                    id = "t",
                    assetId = "cash",
                    counterAssetId = "fund",
                )
            repository.record(transfer, null)

            assertEquals(listOf(transfer), repository.observeForAsset("fund").first())
            assertEquals(listOf(transfer), repository.observeForAsset("cash").first())
            assertTrue(repository.hasAny("fund"))
            assertFalse(repository.hasAny("fpt"))
            assertEquals("45000000", costOf("fund"))
        }

    @Test
    fun aPeriodStartsOnItsFirstDay() =
        runTest {
            val old =
                testTransaction(
                    TransactionType.OTHER,
                    "1",
                    id = "old",
                    assetId = "cash",
                    date = LocalDate.of(2026, 9, 30),
                )
            val first =
                testTransaction(
                    TransactionType.OTHER,
                    "2",
                    id = "first",
                    assetId = "cash",
                    date = LocalDate.of(2026, 10, 1),
                )
            repository.record(old, null)
            repository.record(first, null)

            assertEquals(listOf(first), repository.observeSince(LocalDate.of(2026, 10, 1)).first())
            assertEquals(listOf(first, old), repository.observeAll().first())
        }
}
