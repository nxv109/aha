package com.aha.wealth.presentation

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createEmptyComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.test.core.app.ActivityScenario
import com.aha.wealth.MainActivity
import com.aha.wealth.domain.backup.BackupSettings
import com.aha.wealth.domain.backup.RestoreNotice
import dagger.hilt.android.testing.HiltAndroidRule
import dagger.hilt.android.testing.HiltAndroidTest
import dagger.hilt.android.testing.HiltTestApplication
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import javax.inject.Inject

/** B7, B8 of F-017: the first screen after the restart says once what the restore or the undo did. */
@HiltAndroidTest
@RunWith(RobolectricTestRunner::class)
@Config(application = HiltTestApplication::class, qualifiers = "w411dp-h891dp-xxhdpi")
class RestoreNoticeFlowTest {
    @get:Rule(order = 0)
    val hiltRule = HiltAndroidRule(this)

    @get:Rule(order = 1)
    val composeRule = createEmptyComposeRule()

    @Inject lateinit var backupSettings: BackupSettings

    @Before
    fun inject() {
        hiltRule.inject()
    }

    private fun startAndWait() {
        ActivityScenario.launch(MainActivity::class.java)
        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodes(hasText("Tổng quan")).fetchSemanticsNodes().isNotEmpty()
        }
    }

    @Test
    fun afterARestoreTheFirstScreenNamesTheRestoredFileOnce() {
        backupSettings.restoreNotice = RestoreNotice.Restored("aha-backup-2026-12-09.aha")

        startAndWait()

        composeRule.onNodeWithText("Đã khôi phục từ aha-backup-2026-12-09.aha").assertIsDisplayed()
        assertNull(backupSettings.restoreNotice)
    }

    @Test
    fun afterAnUndoTheFirstScreenSaysTheOldDataIsBackOnce() {
        backupSettings.restoreNotice = RestoreNotice.Undone

        startAndWait()

        composeRule.onNodeWithText("Đã quay lại dữ liệu trước lần khôi phục").assertIsDisplayed()
        assertNull(backupSettings.restoreNotice)
    }
}
