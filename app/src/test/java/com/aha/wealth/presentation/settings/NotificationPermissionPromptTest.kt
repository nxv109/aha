package com.aha.wealth.presentation.settings

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.ComponentActivity
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.aha.wealth.core.designsystem.AhaTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

/** R7 of F-019: the app's own explanation, then Android's permission dialog; every way out moves on. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [33])
class NotificationPermissionPromptTest {
    @get:Rule
    val composeRule = createAndroidComposeRule<ComponentActivity>()

    private val calls = mutableListOf<String>()

    private fun show(days: Int = 30) {
        composeRule.setContent {
            AhaTheme {
                NotificationPermissionPrompt(
                    days = days,
                    onLater = { calls += "later" },
                    onAsk = { calls += "ask" },
                    onAnswered = { calls += "answered" },
                )
            }
        }
    }

    @Test
    fun itExplainsWithTheChosenDays() {
        show(days = 45)

        composeRule.onNodeWithText("Cho phép Aha nhắc cập nhật?").assertExists()
        composeRule
            .onNodeWithText("Aha gửi thông báo khi đã 45 ngày bạn chưa cập nhật nhanh. Thông báo không có số tiền.")
            .assertExists()
    }

    @Test
    fun laterDoesNotAskAndroid() {
        show()

        composeRule.onNodeWithText("Để sau").performClick()

        assertEquals(listOf("later"), calls)
        assertNull(shadowOf(composeRule.activity).lastRequestedPermission)
    }

    @Test
    fun allowAsksAndroidForThePermissionAndTheAnswerMovesOn() {
        show()

        composeRule.onNodeWithText("Cho phép").performClick()
        composeRule.waitForIdle()

        assertEquals(listOf("ask"), calls)
        val request = shadowOf(composeRule.activity).lastRequestedPermission!!
        assertEquals(listOf(Manifest.permission.POST_NOTIFICATIONS), request.requestedPermissions.toList())

        // A refusal moves on the same way an approval does.
        composeRule.activity.onRequestPermissionsResult(
            request.requestCode,
            request.requestedPermissions,
            intArrayOf(PackageManager.PERMISSION_DENIED),
        )
        composeRule.waitForIdle()

        assertEquals(listOf("ask", "answered"), calls)
    }
}
