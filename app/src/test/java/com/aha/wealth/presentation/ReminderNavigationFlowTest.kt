package com.aha.wealth.presentation

import android.content.Context
import android.content.Intent
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createEmptyComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.core.app.ActivityScenario
import androidx.test.core.app.ApplicationProvider
import com.aha.wealth.MainActivity
import com.aha.wealth.domain.lock.SetPinUseCase
import com.aha.wealth.presentation.lock.TestLockStart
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

/** R6 of F-019 through `MainActivity`: a tap on the reminder opens quick update, never past the lock. */
@HiltAndroidTest
@RunWith(RobolectricTestRunner::class)
@Config(application = HiltTestApplication::class, qualifiers = "w411dp-h891dp-xxhdpi")
class ReminderNavigationFlowTest {
    @get:Rule(order = 0)
    val hiltRule = HiltAndroidRule(this)

    @get:Rule(order = 1)
    val composeRule = createEmptyComposeRule()

    @Inject lateinit var lockStart: TestLockStart

    @Inject lateinit var setPin: SetPinUseCase

    private val context = ApplicationProvider.getApplicationContext<Context>()
    private val quickUpdate = "Chưa có tài sản nào đang theo dõi"

    @Before
    fun inject() {
        hiltRule.inject()
    }

    private fun fromReminder(destination: String = "quick-update") =
        Intent(context, MainActivity::class.java).putExtra("aha.destination", destination)

    private fun waitFor(matcher: SemanticsMatcher) =
        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodes(matcher, useUnmergedTree = true).fetchSemanticsNodes().isNotEmpty()
        }

    private fun typePin(pin: String) = pin.forEach { composeRule.onNodeWithText("$it").performClick() }

    @Test
    fun aTapWhileLockedShowsTheLockFirstThenQuickUpdate() {
        runBlocking { setPin("123456") }
        lockStart.realLock = true

        ActivityScenario.launch<MainActivity>(fromReminder())

        waitFor(hasText("Nhập mã PIN để mở Aha"))
        composeRule.onNodeWithText(quickUpdate).assertDoesNotExist()
        typePin("123456")
        waitFor(hasText(quickUpdate))
    }

    @Test
    fun aTapWhileTheAppIsOpenGoesStraightToQuickUpdate() {
        val scenario = ActivityScenario.launch(MainActivity::class.java)
        waitFor(hasText("Tổng quan"))

        scenario.onActivity { it.onNewIntent(fromReminder()) }

        waitFor(hasText(quickUpdate))
    }

    @Test
    fun theDestinationIsUsedOnceRebuildingTheActivityDoesNotOpenItAgain() {
        val scenario = ActivityScenario.launch<MainActivity>(fromReminder())
        waitFor(hasText(quickUpdate))
        scenario.onActivity { it.onBackPressedDispatcher.onBackPressed() }
        waitFor(hasText("Tổng quan"))

        scenario.recreate()

        waitFor(hasText("Tổng quan"))
        composeRule.onNodeWithText(quickUpdate).assertDoesNotExist()
    }

    @Test
    fun anUnknownDestinationIsIgnored() {
        ActivityScenario.launch<MainActivity>(fromReminder("settings"))

        waitFor(hasText("Tổng quan"))
        composeRule.onNodeWithText("Bảo mật").assertDoesNotExist()
    }
}
