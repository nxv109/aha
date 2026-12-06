package com.aha.wealth.data.settings

import androidx.room3.Room
import androidx.sqlite.driver.bundled.BundledSQLiteDriver
import app.cash.turbine.test
import com.aha.wealth.core.database.AhaDatabase
import com.aha.wealth.core.database.withAhaSetup
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** F-009: `hide_amounts` in `app_setting`; a missing or unreadable value means amounts are shown. */
class RoomAppSettingsRepositoryTest {
    private val database =
        Room
            .inMemoryDatabaseBuilder<AhaDatabase>()
            .setDriver(BundledSQLiteDriver())
            .withAhaSetup()
            .build()
    private val dao = database.appSettingDao()
    private val repository = RoomAppSettingsRepository(dao)

    @After
    fun closeDatabase() = database.close()

    @Test
    fun aMissingKeyMeansAmountsAreShown() =
        runTest {
            assertFalse(repository.observeHideAmounts().first())
        }

    @Test
    fun turningHidingOnAndOffIsSavedAndEmittedAgain() =
        runTest {
            repository.observeHideAmounts().test {
                assertFalse(awaitItem())

                repository.setHideAmounts(true)
                assertTrue(awaitItem())
                assertEquals(AppSettingEntity("hide_amounts", "true"), dao.get("hide_amounts"))

                repository.setHideAmounts(false)
                assertFalse(awaitItem())
                assertEquals(AppSettingEntity("hide_amounts", "false"), dao.get("hide_amounts"))
            }
        }

    @Test
    fun anUnreadableValueMeansAmountsAreShown() =
        runTest {
            dao.upsert(AppSettingEntity("hide_amounts", "abc"))

            assertFalse(repository.observeHideAmounts().first())
        }
}
