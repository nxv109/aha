package com.aha.wealth.data.reminder

import androidx.room3.Room
import androidx.sqlite.driver.bundled.BundledSQLiteDriver
import com.aha.wealth.core.database.AhaDatabase
import com.aha.wealth.core.database.withAhaSetup
import com.aha.wealth.data.asset.AssetEntity
import com.aha.wealth.data.platform.PlatformEntity
import com.aha.wealth.data.quickupdate.QuickUpdateEntity
import com.aha.wealth.domain.platform.PlatformStatus
import com.aha.wealth.domain.platform.PlatformType
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** R2 and R3c of F-019 in SQL: the newest save of a quick update, and whether any asset is tracked. */
class RoomReminderSourceTest {
    private val database =
        Room
            .inMemoryDatabaseBuilder<AhaDatabase>()
            .setDriver(BundledSQLiteDriver())
            .withAhaSetup()
            .build()
    private val source = RoomReminderSource(database.quickUpdateDao(), database.assetDao())

    private var platformAdded = false

    @After
    fun closeDatabase() = database.close()

    private suspend fun addAsset(
        id: String,
        status: String,
    ) {
        if (!platformAdded) {
            database.platformDao().insert(
                PlatformEntity(
                    "vcb",
                    "Vietcombank",
                    "vietcombank",
                    PlatformType.BANK,
                    null,
                    PlatformStatus.ACTIVE,
                    null,
                    1L,
                    1L,
                ),
            )
            platformAdded = true
        }
        database.assetDao().insertAsset(
            AssetEntity(
                id = id,
                name = "Tài sản $id",
                nameKey = "tài sản $id",
                categoryId = "deposit",
                platformId = "vcb",
                valuationMethod = "TOTAL_VALUE",
                unit = null,
                currency = "VND",
                costBasis = null,
                note = null,
                status = status,
                stoppedAt = if (status == "STOPPED") 5L else null,
                createdAt = 1L,
                updatedAt = 1L,
            ),
        )
    }

    @Test
    fun withoutAQuickUpdateThereIsNoLatestSave() =
        runTest {
            assertNull(source.latestQuickUpdateAt())
        }

    @Test
    fun theLatestSaveWinsEvenWhenItsUpdateDayIsOlder() =
        runTest {
            val dao = database.quickUpdateDao()
            dao.insert(
                QuickUpdateEntity("q1", valuationDate = 20_400L, savedAt = 1_000L, editedCount = 1, unchangedCount = 0),
            )
            // Saved later, for an earlier day: R2 counts from when the owner last updated, not from the day updated.
            dao.insert(
                QuickUpdateEntity("q2", valuationDate = 20_300L, savedAt = 3_000L, editedCount = 1, unchangedCount = 0),
            )

            assertEquals(3_000L, source.latestQuickUpdateAt())
        }

    @Test
    fun onlyATrackedAssetCounts() =
        runTest {
            assertFalse(source.hasTrackedAssets())

            addAsset("a1", "STOPPED")
            assertFalse(source.hasTrackedAssets())

            addAsset("a2", "TRACKED")
            assertTrue(source.hasTrackedAssets())
        }
}
