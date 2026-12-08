package com.aha.wealth.presentation.lock

import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createEmptyComposeRule
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.lifecycle.Lifecycle
import androidx.test.core.app.ActivityScenario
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
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import javax.inject.Inject

/** F-018 L9 through `MainActivity`: the lock screen offers the fingerprint first and the PIN always. */
@HiltAndroidTest
@RunWith(RobolectricTestRunner::class)
@Config(application = HiltTestApplication::class, qualifiers = "w411dp-h891dp-xxhdpi")
class UnlockBiometricFlowTest {
    @get:Rule(order = 0)
    val hiltRule = HiltAndroidRule(this)

    @get:Rule(order = 1)
    val composeRule = createEmptyComposeRule()

    @Inject lateinit var lockStart: TestLockStart

    @Inject lateinit var monotonic: TestMonotonicClock

    @Inject lateinit var settings: DeviceSettings

    @Inject lateinit var setPin: SetPinUseCase

    @Inject lateinit var sensor: FakeBiometricAvailability

    @Inject lateinit var prompt: FakeSystemBiometricPrompt

    private lateinit var scenario: ActivityScenario<MainActivity>

    private val lockTitle = "Nhập mã PIN để mở Aha"
    private val fingerprintKey = hasContentDescription("Mở bằng vân tay")

    @Before
    fun givenAPinAndALockedApp() {
        hiltRule.inject()
        runBlocking { setPin("123456") }
        lockStart.realLock = true
    }

    private fun launch() {
        scenario = ActivityScenario.launch(MainActivity::class.java)
        waitFor(hasText(lockTitle))
    }

    private fun waitFor(matcher: SemanticsMatcher) =
        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodes(matcher, useUnmergedTree = true).fetchSemanticsNodes().isNotEmpty()
        }

    private fun typePin(pin: String) = pin.forEach { composeRule.onNodeWithText("$it").performClick() }

    private fun givenFingerprintOn() {
        settings.biometricEnabled = true
        sensor.status = BiometricStatus.Available
    }

    @Test
    fun openingTheLockScreenShowsThePromptAndARecognisedFingerprintOpensTheApp() {
        givenFingerprintOn()
        launch()

        assertTrue(prompt.isShowing)
        assertEquals(1, prompt.shown)
        prompt.complete(BiometricResult.Success)

        waitFor(hasText("Tổng quan"))
    }

    @Test
    fun dismissingThePromptLeavesThePadAndAKeyThatShowsItAgain() {
        givenFingerprintOn()
        launch()

        prompt.complete(BiometricResult.Dismissed)
        waitFor(fingerprintKey)
        composeRule.onNodeWithText("Tổng quan").assertDoesNotExist()

        composeRule.onNodeWithContentDescription("Mở bằng vân tay").performClick()
        assertEquals(2, prompt.shown)
        prompt.complete(BiometricResult.Dismissed)

        typePin("123456")
        waitFor(hasText("Tổng quan"))
        assertEquals(0, settings.failedAttempts)
    }

    @Test
    fun withoutASensorThereIsNoPromptAndNoKey() {
        settings.biometricEnabled = true
        sensor.status = BiometricStatus.NoHardware
        launch()

        assertEquals(0, prompt.shown)
        composeRule.onAllNodesWithContentDescription("Mở bằng vân tay").assertCountEquals(0)
    }

    @Test
    fun whenTheFingerprintsWereRemovedOnlyThePinIsOfferedAndTheSettingStaysOn() {
        settings.biometricEnabled = true
        sensor.status = BiometricStatus.NotEnrolled
        launch()

        assertEquals(0, prompt.shown)
        composeRule.onAllNodesWithContentDescription("Mở bằng vân tay").assertCountEquals(0)
        assertTrue(settings.biometricEnabled)
    }

    @Test
    fun withTheFingerprintTurnedOffThereIsNoPrompt() {
        sensor.status = BiometricStatus.Available
        launch()

        assertEquals(0, prompt.shown)
        assertFalse(prompt.isShowing)
        composeRule.onAllNodesWithContentDescription("Mở bằng vân tay").assertCountEquals(0)
    }

    @Test
    fun theNextLockAsksForTheFingerprintAgain() {
        givenFingerprintOn()
        launch()
        prompt.complete(BiometricResult.Success)
        waitFor(hasText("Tổng quan"))

        scenario.moveToState(Lifecycle.State.CREATED)
        monotonic.now += 61_000
        scenario.moveToState(Lifecycle.State.RESUMED)

        waitFor(hasText(lockTitle))
        assertEquals(2, prompt.shown)
        assertTrue(prompt.isShowing)
    }
}
