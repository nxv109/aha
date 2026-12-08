package com.aha.wealth.presentation.settings

import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertIsOff
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isToggleable
import androidx.compose.ui.test.junit4.v2.createEmptyComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.lifecycle.Lifecycle
import androidx.test.core.app.ActivityScenario
import com.aha.wealth.MainActivity
import com.aha.wealth.core.security.BiometricResult
import com.aha.wealth.core.security.BiometricStatus
import com.aha.wealth.domain.lock.AutoLock
import com.aha.wealth.domain.lock.DeviceSettings
import com.aha.wealth.domain.lock.SetPinUseCase
import com.aha.wealth.presentation.lock.FakeBiometricAvailability
import com.aha.wealth.presentation.lock.FakeSystemBiometricPrompt
import com.aha.wealth.presentation.lock.TestMonotonicClock
import dagger.hilt.android.testing.HiltAndroidRule
import dagger.hilt.android.testing.HiltAndroidTest
import dagger.hilt.android.testing.HiltTestApplication
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import javax.inject.Inject

/** F-018 L5 and L9 from the Settings rows, through `MainActivity`. */
@HiltAndroidTest
@RunWith(RobolectricTestRunner::class)
@Config(application = HiltTestApplication::class, qualifiers = "w411dp-h891dp-xxhdpi")
class SecuritySettingsFlowTest {
    @get:Rule(order = 0)
    val hiltRule = HiltAndroidRule(this)

    @get:Rule(order = 1)
    val composeRule = createEmptyComposeRule()

    @Inject lateinit var settings: DeviceSettings

    @Inject lateinit var setPin: SetPinUseCase

    @Inject lateinit var monotonic: TestMonotonicClock

    @Inject lateinit var sensor: FakeBiometricAvailability

    @Inject lateinit var prompt: FakeSystemBiometricPrompt

    private lateinit var scenario: ActivityScenario<MainActivity>

    @Before
    fun openSettings() {
        hiltRule.inject()
        runBlocking { setPin("123456") }
        sensor.status = BiometricStatus.Available
        scenario = ActivityScenario.launch(MainActivity::class.java)
        waitFor(hasContentDescription("Cài đặt"))
        composeRule.onNodeWithContentDescription("Cài đặt").performClick()
        waitFor(hasText("Bảo mật"))
    }

    private fun waitFor(matcher: SemanticsMatcher) =
        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodes(matcher, useUnmergedTree = true).fetchSemanticsNodes().isNotEmpty()
        }

    private val fingerprintSwitch = isToggleable() and hasText("Mở bằng vân tay")

    @Test
    fun choosingImmediateSavesItAndTheVeryNextLeaveLocks() {
        composeRule.onNode(hasClickAction() and hasText("Tự khoá sau") and hasText("1 phút")).performClick()
        composeRule.onNodeWithText("Ngay khi rời ứng dụng").performClick()
        assertEquals(AutoLock.IMMEDIATE, settings.autoLock)

        scenario.moveToState(Lifecycle.State.CREATED)
        scenario.moveToState(Lifecycle.State.RESUMED)

        waitFor(hasText("Nhập mã PIN để mở Aha"))
    }

    @Test
    fun theFingerprintSwitchTurnsOnOnlyAfterTheSystemPromptSucceedsAndOffAtOnce() {
        composeRule.onNode(fingerprintSwitch).assertIsOff().performClick()
        assertTrue(prompt.isShowing)
        assertFalse(settings.biometricEnabled)
        composeRule.onNode(fingerprintSwitch).assertIsOff()

        prompt.complete(BiometricResult.Success)
        composeRule.waitForIdle()

        assertTrue(settings.biometricEnabled)
        composeRule.onNode(fingerprintSwitch).assertIsOn().performClick()
        assertFalse(settings.biometricEnabled)
    }

    @Test
    fun aCancelledPromptLeavesTheSwitchOff() {
        composeRule.onNode(fingerprintSwitch).performClick()

        prompt.complete(BiometricResult.Dismissed)
        composeRule.waitForIdle()

        assertFalse(settings.biometricEnabled)
        composeRule.onNode(fingerprintSwitch).assertIsOff()
    }

    @Test
    fun timeInTheFingerprintPromptIsNotBackgroundTime() {
        settings.autoLock = AutoLock.IMMEDIATE
        composeRule.onNode(fingerprintSwitch).performClick()
        assertTrue(prompt.isShowing)

        scenario.moveToState(Lifecycle.State.CREATED)
        monotonic.now += 120_000
        scenario.moveToState(Lifecycle.State.RESUMED)
        prompt.complete(BiometricResult.Dismissed)

        composeRule.waitForIdle()
        composeRule.onNodeWithText("Nhập mã PIN để mở Aha").assertDoesNotExist()
        composeRule.onNodeWithText("Bảo mật").assertExists()
    }
}
