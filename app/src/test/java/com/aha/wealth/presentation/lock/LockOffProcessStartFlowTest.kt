package com.aha.wealth.presentation.lock

import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.junit4.v2.createEmptyComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.lifecycle.Lifecycle
import androidx.test.core.app.ActivityScenario
import com.aha.wealth.MainActivity
import com.aha.wealth.domain.lock.DeviceSettings
import com.aha.wealth.domain.lock.SetPinUseCase
import dagger.hilt.android.testing.HiltAndroidRule
import dagger.hilt.android.testing.HiltAndroidTest
import dagger.hilt.android.testing.HiltTestApplication
import kotlinx.coroutines.runBlocking
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import javax.inject.Inject

/** F-018 L12 on a new process with the real start policy: a PIN exists, the lock is off, so the app opens at once. */
@HiltAndroidTest
@RunWith(RobolectricTestRunner::class)
@Config(application = HiltTestApplication::class, qualifiers = "w411dp-h891dp-xxhdpi")
class LockOffProcessStartFlowTest {
    @get:Rule(order = 0)
    val hiltRule = HiltAndroidRule(this)

    @get:Rule(order = 1)
    val composeRule = createEmptyComposeRule()

    @Inject lateinit var setPin: SetPinUseCase

    @Inject lateinit var settings: DeviceSettings

    @Inject lateinit var lockStart: TestLockStart

    @Inject lateinit var monotonic: TestMonotonicClock

    private lateinit var scenario: ActivityScenario<MainActivity>

    @Before
    fun launchWithTheLockOff() {
        hiltRule.inject()
        runBlocking { setPin("123456") }
        settings.lockEnabled = false
        lockStart.realLock = true
        scenario = ActivityScenario.launch(MainActivity::class.java)
    }

    private fun waitFor(matcher: SemanticsMatcher) =
        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodes(matcher, useUnmergedTree = true).fetchSemanticsNodes().isNotEmpty()
        }

    @Test
    fun theAppOpensWithoutAskingForThePin() {
        waitFor(hasContentDescription("Cài đặt"))

        composeRule.onNodeWithText("Nhập mã PIN để mở Aha").assertDoesNotExist()
    }

    @Test
    fun anHourAwayDoesNotLockIt() {
        waitFor(hasContentDescription("Cài đặt"))

        scenario.moveToState(Lifecycle.State.CREATED)
        monotonic.now += 3_600_000L
        scenario.moveToState(Lifecycle.State.RESUMED)

        waitFor(hasContentDescription("Cài đặt"))
        composeRule.onNodeWithText("Nhập mã PIN để mở Aha").assertDoesNotExist()
    }
}
