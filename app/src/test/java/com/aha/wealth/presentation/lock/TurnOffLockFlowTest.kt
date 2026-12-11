package com.aha.wealth.presentation.lock

import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertIsOff
import androidx.compose.ui.test.assertIsOn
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

/** F-018 L12 through `MainActivity`: Settings → Khoá ứng dụng → current PIN → the lock is off, and it can come back. */
@HiltAndroidTest
@RunWith(RobolectricTestRunner::class)
@Config(application = HiltTestApplication::class, qualifiers = "w411dp-h891dp-xxhdpi")
class TurnOffLockFlowTest {
    @get:Rule(order = 0)
    val hiltRule = HiltAndroidRule(this)

    @get:Rule(order = 1)
    val composeRule = createEmptyComposeRule()

    @Inject lateinit var setPin: SetPinUseCase

    @Inject lateinit var settings: DeviceSettings

    @Inject lateinit var monotonic: TestMonotonicClock

    private lateinit var scenario: ActivityScenario<MainActivity>

    @Before
    fun openSettings() {
        hiltRule.inject()
        runBlocking { setPin("123456") }
        scenario = ActivityScenario.launch(MainActivity::class.java)
        waitFor(hasContentDescription("Cài đặt"))
        composeRule.onNodeWithContentDescription("Cài đặt").performClick()
        waitFor(hasText("Bảo mật"))
    }

    private fun waitFor(matcher: SemanticsMatcher) =
        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodes(matcher, useUnmergedTree = true).fetchSemanticsNodes().isNotEmpty()
        }

    private fun typePin(pin: String) = pin.forEach { composeRule.onNodeWithText("$it").performClick() }

    private val lockSwitch = isToggleable() and hasText("Khoá ứng dụng")

    private fun startTurningOff() {
        composeRule.onNode(lockSwitch).assertIsOn().performClick()
        waitFor(hasText("Nhập mã PIN hiện tại"))
    }

    @Test
    fun theRightPinTurnsTheLockOffAndTheSecurityRowsGo() {
        startTurningOff()

        typePin("123456")

        waitFor(hasText("Ai cầm máy cũng mở được Aha"))
        composeRule.onNode(lockSwitch).assertIsOff()
        composeRule.onNodeWithText("Đổi mã PIN").assertDoesNotExist()
        composeRule.onNodeWithText("Tự khoá sau").assertDoesNotExist()
        assertFalse(settings.lockEnabled)
        assertTrue(settings.pin != null)
    }

    @Test
    fun aWrongPinStaysOnTheScreenAndBackLeavesTheLockOn() {
        startTurningOff()

        typePin("000000")
        waitFor(hasText("Mã PIN không đúng. Còn 4 lần thử."))
        composeRule.onNodeWithContentDescription("Quay lại").performClick()

        waitFor(hasText("Bảo mật"))
        composeRule.onNode(lockSwitch).assertIsOn()
        assertTrue(settings.lockEnabled)
        assertEquals(1, settings.failedAttempts)
    }

    @Test
    fun turningTheLockBackOnBringsTheRowsBackAndTheNextLongAbsenceLocks() {
        startTurningOff()
        typePin("123456")
        waitFor(hasText("Ai cầm máy cũng mở được Aha"))

        composeRule.onNode(lockSwitch).performClick()

        waitFor(hasText("Hỏi mã PIN mỗi khi mở Aha"))
        composeRule.onNodeWithText("Đổi mã PIN").assertExists()
        assertTrue(settings.lockEnabled)

        scenario.moveToState(Lifecycle.State.CREATED)
        monotonic.now += 61_000L
        scenario.moveToState(Lifecycle.State.RESUMED)

        waitFor(hasText("Nhập mã PIN để mở Aha"))
    }
}
