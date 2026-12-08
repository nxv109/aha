package com.aha.wealth.presentation.lock

import android.Manifest
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createEmptyComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.core.app.ActivityScenario
import com.aha.wealth.MainActivity
import com.aha.wealth.core.security.BiometricStatus
import com.aha.wealth.domain.lock.ExternalFlowGuard
import dagger.hilt.android.testing.HiltAndroidRule
import dagger.hilt.android.testing.HiltAndroidTest
import dagger.hilt.android.testing.HiltTestApplication
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import javax.inject.Inject

/** R7 of F-019 through `MainActivity`: the first PIN on Android 13+ is followed by the notification explanation. */
@HiltAndroidTest
@RunWith(RobolectricTestRunner::class)
@Config(application = HiltTestApplication::class, qualifiers = "w411dp-h891dp-xxhdpi", sdk = [33])
class SetPinNotificationFlowTest {
    @get:Rule(order = 0)
    val hiltRule = HiltAndroidRule(this)

    @get:Rule(order = 1)
    val composeRule = createEmptyComposeRule()

    @Inject lateinit var lockStart: TestLockStart

    @Inject lateinit var sensor: FakeBiometricAvailability

    @Inject lateinit var guard: ExternalFlowGuard

    private lateinit var scenario: ActivityScenario<MainActivity>

    @Before
    fun inject() {
        hiltRule.inject()
    }

    private fun waitFor(matcher: SemanticsMatcher) =
        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodes(matcher, useUnmergedTree = true).fetchSemanticsNodes().isNotEmpty()
        }

    private fun typePin(pin: String) = pin.forEach { composeRule.onNodeWithText("$it").performClick() }

    private fun setUpANewPin() {
        lockStart.realLock = true
        scenario = ActivityScenario.launch(MainActivity::class.java)
        waitFor(hasText("Đặt mã PIN"))
        typePin("123456")
        waitFor(hasText("Nhập lại mã PIN"))
        typePin("123456")
    }

    private fun lastRequestedPermissions(): List<String> {
        var permissions = emptyList<String>()
        scenario.onActivity {
            permissions =
                shadowOf(it)
                    .lastRequestedPermission
                    ?.requestedPermissions
                    ?.toList()
                    .orEmpty()
        }
        return permissions
    }

    @Test
    fun afterTheFingerprintQuestionComesTheExplanationAndAllowAsksAndroid() {
        sensor.status = BiometricStatus.Available
        setUpANewPin()

        waitFor(hasText("Mở bằng vân tay?"))
        composeRule.onNodeWithText("Cho phép Aha nhắc cập nhật?").assertDoesNotExist()
        composeRule.onNodeWithText("Để sau").performClick()

        waitFor(hasText("Cho phép Aha nhắc cập nhật?"))
        composeRule
            .onNodeWithText("Aha gửi thông báo khi đã 30 ngày bạn chưa cập nhật nhanh. Thông báo không có số tiền.")
            .assertExists()
        composeRule.onNodeWithText("Tổng quan").assertDoesNotExist()
        composeRule.onNodeWithText("Cho phép").performClick()
        composeRule.waitForIdle()

        assertEquals(listOf(Manifest.permission.POST_NOTIFICATIONS), lastRequestedPermissions())
        assertTrue(guard.inProgress)
    }

    @Test
    fun laterOpensTheOverviewWithoutAskingAndroid() {
        setUpANewPin()

        waitFor(hasText("Cho phép Aha nhắc cập nhật?"))
        composeRule.onNodeWithText("Để sau").performClick()

        waitFor(hasText("Tổng quan"))
        assertTrue(lastRequestedPermissions().isEmpty())
        assertFalse(guard.inProgress)
    }

    @Test
    @Config(sdk = [32])
    fun android12OpensTheOverviewWithNoExplanation() {
        setUpANewPin()

        waitFor(hasText("Tổng quan"))
        composeRule.onNodeWithText("Cho phép Aha nhắc cập nhật?").assertDoesNotExist()
        var requested: Any? = null
        scenario.onActivity { requested = shadowOf(it).lastRequestedPermission }
        assertNull(requested)
    }
}
