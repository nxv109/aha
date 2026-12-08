package com.aha.wealth.presentation.lock

import android.Manifest
import android.app.Application
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createEmptyComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.core.app.ActivityScenario
import androidx.test.core.app.ApplicationProvider
import com.aha.wealth.MainActivity
import com.aha.wealth.core.security.BiometricResult
import com.aha.wealth.core.security.BiometricStatus
import com.aha.wealth.domain.lock.DeviceSettings
import com.aha.wealth.domain.lock.SetPinUseCase
import dagger.hilt.android.testing.HiltAndroidRule
import dagger.hilt.android.testing.HiltAndroidTest
import dagger.hilt.android.testing.HiltTestApplication
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import javax.inject.Inject

/** F-018 L1 and L7 through `MainActivity`: the gate decides what the first thing on screen is. */
@HiltAndroidTest
@RunWith(RobolectricTestRunner::class)
@Config(application = HiltTestApplication::class, qualifiers = "w411dp-h891dp-xxhdpi")
class AppLockGateFlowTest {
    @get:Rule(order = 0)
    val hiltRule = HiltAndroidRule(this)

    @get:Rule(order = 1)
    val composeRule = createEmptyComposeRule()

    @Inject lateinit var lockStart: TestLockStart

    @Inject lateinit var settings: DeviceSettings

    @Inject lateinit var setPin: SetPinUseCase

    @Inject lateinit var sensor: FakeBiometricAvailability

    @Inject lateinit var prompt: FakeSystemBiometricPrompt

    private lateinit var scenario: ActivityScenario<MainActivity>

    @Before
    fun inject() {
        hiltRule.inject()
        // F-019 R7 has its own test (SetPinNotificationFlowTest): here Android has no permission left to ask for.
        shadowOf(ApplicationProvider.getApplicationContext<Application>())
            .grantPermissions(Manifest.permission.POST_NOTIFICATIONS)
    }

    private fun launch() {
        scenario = ActivityScenario.launch(MainActivity::class.java)
    }

    private fun waitFor(matcher: SemanticsMatcher) =
        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodes(matcher, useUnmergedTree = true).fetchSemanticsNodes().isNotEmpty()
        }

    private fun typePin(pin: String) = pin.forEach { composeRule.onNodeWithText("$it").performClick() }

    @Test
    fun withoutTheLockTheAppOpensOnTheOverview() {
        launch()

        waitFor(hasText("Tổng quan"))
    }

    @Test
    fun aFreshInstallAsksForAPinThenOpensTheApp() {
        lockStart.realLock = true
        launch()

        waitFor(hasText("Đặt mã PIN"))
        composeRule.onNodeWithText("Tổng quan").assertDoesNotExist()

        typePin("123456")
        waitFor(hasText("Nhập lại mã PIN"))
        typePin("123456")

        waitFor(hasText("Tổng quan"))
        assertNotNull(settings.pin)
    }

    private fun setUpANewPin() {
        lockStart.realLock = true
        launch()
        waitFor(hasText("Đặt mã PIN"))
        typePin("123456")
        waitFor(hasText("Nhập lại mã PIN"))
        typePin("123456")
    }

    @Test
    fun withAUsableFingerprintANewPinIsFollowedByTheQuestionAndTurningOnOpensTheApp() {
        sensor.status = BiometricStatus.Available
        setUpANewPin()

        waitFor(hasText("Mở bằng vân tay?"))
        composeRule.onNodeWithText("Tổng quan").assertDoesNotExist()
        composeRule.onNodeWithText("Bật").performClick()
        assertTrue(prompt.isShowing)
        prompt.complete(BiometricResult.Success)

        waitFor(hasText("Tổng quan"))
        assertTrue(settings.biometricEnabled)
    }

    @Test
    fun answeringLaterOpensTheAppWithTheFingerprintOff() {
        sensor.status = BiometricStatus.Available
        setUpANewPin()

        waitFor(hasText("Mở bằng vân tay?"))
        composeRule.onNodeWithText("Để sau").performClick()

        waitFor(hasText("Tổng quan"))
        assertFalse(settings.biometricEnabled)
        assertEquals(0, prompt.shown)
    }

    @Test
    fun withoutASensorANewPinOpensTheAppWithNoQuestion() {
        setUpANewPin()

        waitFor(hasText("Tổng quan"))
        composeRule.onNodeWithText("Mở bằng vân tay?").assertDoesNotExist()
    }

    @Test
    fun aLockedAppShowsTheLockScreenDrawsNothingOfTheAppAndBackSendsItToTheBackground() {
        runBlocking { setPin("123456") }
        lockStart.realLock = true
        launch()

        waitFor(hasText("Nhập mã PIN để mở Aha"))
        composeRule.onNodeWithText("Tổng quan").assertDoesNotExist()
        composeRule.onNodeWithText("Đặt mã PIN").assertDoesNotExist()

        scenario.onActivity { it.onBackPressedDispatcher.onBackPressed() }
        scenario.onActivity { assertFalse(it.isFinishing) }
    }

    @Test
    fun theRightPinOpensTheApp() {
        runBlocking { setPin("123456") }
        lockStart.realLock = true
        launch()
        waitFor(hasText("Nhập mã PIN để mở Aha"))

        typePin("123456")

        waitFor(hasText("Tổng quan"))
    }

    @Test
    fun aWrongPinSaysHowManyTriesAreLeftAndStaysLocked() {
        runBlocking { setPin("123456") }
        lockStart.realLock = true
        launch()
        waitFor(hasText("Nhập mã PIN để mở Aha"))

        typePin("000000")

        waitFor(hasText("Mã PIN không đúng. Còn 4 lần thử."))
        composeRule.onNodeWithText("Tổng quan").assertDoesNotExist()
    }
}
