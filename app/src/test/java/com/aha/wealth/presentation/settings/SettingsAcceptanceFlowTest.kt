package com.aha.wealth.presentation.settings

import android.app.NotificationManager
import android.content.Context
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isSelectable
import androidx.compose.ui.test.junit4.v2.createEmptyComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.core.app.ActivityScenario
import androidx.test.core.app.ApplicationProvider
import com.aha.wealth.MainActivity
import com.aha.wealth.domain.reminder.RecordingReminderScheduler
import com.aha.wealth.domain.reminder.ReminderSettings
import com.aha.wealth.domain.settings.AppSettingsRepository
import com.aha.wealth.domain.settings.ThemeMode
import com.aha.wealth.domain.settings.ThemeSettings
import dagger.hilt.android.testing.HiltAndroidRule
import dagger.hilt.android.testing.HiltAndroidTest
import dagger.hilt.android.testing.HiltTestApplication
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import javax.inject.Inject

/** F-019 acceptance through `MainActivity`: the gear on S0, the five groups, the reminder row and its permission. */
@HiltAndroidTest
@RunWith(RobolectricTestRunner::class)
@Config(application = HiltTestApplication::class, qualifiers = "w411dp-h891dp-xxhdpi", sdk = [33])
class SettingsAcceptanceFlowTest {
    @get:Rule(order = 0)
    val hiltRule = HiltAndroidRule(this)

    @get:Rule(order = 1)
    val composeRule = createEmptyComposeRule()

    private val context = ApplicationProvider.getApplicationContext<Context>()

    @Inject lateinit var appSettings: AppSettingsRepository

    @Inject lateinit var reminder: ReminderSettings

    @Inject lateinit var themeSettings: ThemeSettings

    @Inject lateinit var scheduler: RecordingReminderScheduler

    @Before
    fun openSettingsFromTheGear() {
        hiltRule.inject()
        // A fresh install on Android 13+: no permission yet, so notifications are off (Robolectric needs telling).
        shadowOf(context.getSystemService(NotificationManager::class.java)).setNotificationsEnabled(false)
        ActivityScenario.launch(MainActivity::class.java)
        waitFor(hasContentDescription("Cài đặt"))
        composeRule.onNodeWithContentDescription("Cài đặt").performClick()
        waitFor(hasText("Nhắc nhở"))
    }

    private fun waitFor(matcher: SemanticsMatcher) =
        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodes(matcher, useUnmergedTree = true).fetchSemanticsNodes().isNotEmpty()
        }

    private fun top(text: String) =
        composeRule
            .onNodeWithText(text)
            .getUnclippedBoundsInRoot()
            .top

    private fun chooseReminderDays(choice: String) {
        composeRule.onNode(hasClickAction() and hasText("Nhắc cập nhật")).performScrollTo().performClick()
        composeRule.onNode(isSelectable() and hasText(choice)).performClick()
        composeRule.onNodeWithText("Lưu").performClick()
    }

    @Test
    fun theFiveGroupsComeInTheSpecOrder() {
        val tops = listOf("Hiển thị", "Bảo mật", "Nhắc nhở", "Dữ liệu", "Giới thiệu").map(::top)

        assertEquals(tops.sorted(), tops)
    }

    @Test
    fun choosing45DaysChangesTheRowAndOffersThePermissionOnce() {
        chooseReminderDays("45 ngày")

        // Android 13+, never asked: the explanation follows the save (R7).
        waitFor(hasText("Aha gửi thông báo khi đã 45 ngày bạn chưa cập nhật nhanh. Thông báo không có số tiền."))
        composeRule.onNodeWithText("Để sau").performClick()

        waitFor(hasText("Sau 45 ngày"))
        composeRule.onNodeWithText("Chưa cho phép thông báo").assertExists()
        assertEquals(45, runBlocking { appSettings.observeReminderDays().first() })
        assertEquals(listOf(true), scheduler.syncs.takeLast(1))
        assertTrue(reminder.notificationPromptShown)

        chooseReminderDays("60 ngày")

        waitFor(hasText("Sau 60 ngày"))
        composeRule.onNodeWithText("Cho phép Aha nhắc cập nhật?").assertDoesNotExist()
    }

    @Test
    fun aValueRestoredFromABackupShowsOnTheRow() {
        runBlocking { appSettings.setReminderDays(60) }

        waitFor(hasText("Sau 60 ngày"))
    }

    @Test
    fun theAutomaticBackupRowOpensItsScreen() {
        composeRule.onNode(hasClickAction() and hasText("Sao lưu tự động")).performScrollTo().performClick()

        waitFor(hasText("Bật sao lưu tự động"))
    }

    @Test
    fun choosingDarkInTheThemeDialogSavesItOnThisDevice() {
        assertEquals(ThemeMode.SYSTEM, themeSettings.themeMode.value)

        composeRule.onNode(hasClickAction() and hasText("Giao diện") and hasText("Theo hệ thống")).performClick()
        composeRule.onNode(isSelectable() and hasText("Tối")).performClick()
        composeRule.onNodeWithText("Lưu").performClick()

        composeRule.waitForIdle()
        assertEquals(ThemeMode.DARK, themeSettings.themeMode.value)
    }
}
