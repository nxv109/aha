package com.aha.wealth.data.asset

import androidx.room3.Room
import androidx.sqlite.driver.bundled.BundledSQLiteDriver
import com.aha.wealth.core.database.AhaDatabase
import com.aha.wealth.core.database.withAhaSetup
import com.aha.wealth.data.platform.PlatformEntity
import com.aha.wealth.domain.platform.PlatformStatus
import com.aha.wealth.domain.platform.PlatformType
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class CategoryDaoTest {
    private val database =
        Room
            .inMemoryDatabaseBuilder<AhaDatabase>()
            .setDriver(BundledSQLiteDriver())
            .withAhaSetup()
            .build()
    private val dao = database.categoryDao()
    private val assetDao = database.assetDao()

    @After
    fun closeDatabase() = database.close()

    private val crypto =
        AssetCategoryEntity(
            id = "c1",
            isDefault = false,
            name = "Tiền điện tử",
            defaultMethod = "QUANTITY_PRICE",
            sortOrder = 100,
            nameKey = "tiền điện tử",
            status = "ACTIVE",
            archivedAt = null,
            createdAt = 5L,
            updatedAt = 6L,
            staleAfterDays = 35,
            countsAsInvestment = true,
        )

    private suspend fun addAsset(
        id: String,
        status: String,
    ) {
        if (database.platformDao().getById("vcb") == null) {
            database.platformDao().insert(
                PlatformEntity("vcb", "VCB", "vcb", PlatformType.BANK, null, PlatformStatus.ACTIVE, null, 1L, 1L),
            )
        }
        assetDao.insertAsset(
            AssetEntity(id, id, id, "c1", "vcb", "TOTAL_VALUE", null, "VND", null, null, status, null, 1L, 1L),
        )
    }

    @Test
    fun aNewDatabaseGivesTheNineDefaultGroupsTheirKeysAndActiveStatus() =
        runTest {
            val groups = dao.observeAll().first()

            assertEquals(
                listOf(
                    "cash|tiền mặt",
                    "deposit|tiền gửi",
                    "gold|vàng",
                    "stock|cổ phiếu",
                    "etf|etf",
                    "fund|quỹ mở",
                    "bond|trái phiếu",
                    "real_estate|bất động sản",
                    "other|tài sản khác",
                ),
                groups.map { "${it.id}|${it.nameKey}" },
            )
            assertTrue(groups.all { it.status == "ACTIVE" && it.archivedAt == null && it.createdAt > 0 })
        }

    @Test
    fun aCustomGroupIsStoredWithEveryFieldAndListedAfterTheDefaults() =
        runTest {
            dao.insert(crypto)

            assertEquals(crypto, dao.getById("c1"))
            assertEquals(
                "c1",
                dao
                    .observeAll()
                    .first()
                    .last()
                    .id,
            )
            assertEquals(100, dao.maxSortOrder())
        }

    @Test
    fun findingByNameKeyCoversDefaultAndCustomGroups() =
        runTest {
            dao.insert(crypto)

            assertEquals("deposit", dao.findByNameKey("tiền gửi")?.id)
            assertEquals("c1", dao.findByNameKey("tiền điện tử")?.id)
            assertNull(dao.findByNameKey("bảo hiểm"))
        }

    @Test
    fun countsSeparateTrackedAssetsFromEveryAsset() =
        runTest {
            dao.insert(crypto)
            addAsset("btc", "TRACKED")
            addAsset("eth", "STOPPED")

            assertEquals(1, dao.countTrackedAssets("c1"))
            assertEquals(2, dao.countAssets("c1"))
            assertEquals(0, dao.countAssets("deposit"))
        }

    @Test
    fun anUpdateChangesTheStoredGroup() =
        runTest {
            dao.insert(crypto)
            val archived = crypto.copy(name = "Crypto", nameKey = "crypto", status = "ARCHIVED", archivedAt = 9L)

            dao.update(archived)

            assertEquals(archived, dao.getById("c1"))
        }

    @Test
    fun aGroupThatHeldAnAssetCannotBeDeletedButAnEmptyOneCan() =
        runTest {
            dao.insert(crypto)
            dao.insert(crypto.copy(id = "c2", nameKey = "bảo hiểm", sortOrder = 101))
            addAsset("btc", "STOPPED")

            val deleteFailed = runCatching { dao.deleteById("c1") }.isFailure
            dao.deleteById("c2")

            assertTrue(deleteFailed)
            assertEquals(crypto, dao.getById("c1"))
            assertNull(dao.getById("c2"))
        }
}
