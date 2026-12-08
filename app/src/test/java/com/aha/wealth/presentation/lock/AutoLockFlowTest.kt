package com.aha.wealth.presentation.lock

import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createEmptyComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.lifecycle.Lifecycle
import androidx.test.core.app.ActivityScenario
import com.aha.wealth.MainActivity
import com.aha.wealth.domain.asset.AssetRepository
import com.aha.wealth.domain.asset.Valuation
import com.aha.wealth.domain.asset.ValuationSource
import com.aha.wealth.domain.asset.storedAsset
import com.aha.wealth.domain.asset.testPlatform
import com.aha.wealth.domain.lock.AutoLock
import com.aha.wealth.domain.lock.DeviceSettings
import com.aha.wealth.domain.lock.ExternalFlowGuard
import com.aha.wealth.domain.lock.SetPinUseCase
import com.aha.wealth.domain.platform.PlatformRepository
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
import java.math.BigDecimal
import java.time.LocalDate
import javax.inject.Inject

/** F-018 L5, L6 and L7 through `MainActivity`: the app is open, leaves the screen, and comes back. */
@HiltAndroidTest
@RunWith(RobolectricTestRunner::class)
@Config(application = HiltTestApplication::class, qualifiers = "w411dp-h891dp-xxhdpi")
class AutoLockFlowTest {
    @get:Rule(order = 0)
    val hiltRule = HiltAndroidRule(this)

    @get:Rule(order = 1)
    val composeRule = createEmptyComposeRule()

    @Inject lateinit var monotonic: TestMonotonicClock

    @Inject lateinit var settings: DeviceSettings

    @Inject lateinit var setPin: SetPinUseCase

    @Inject lateinit var externalFlow: ExternalFlowGuard

    @Inject lateinit var platforms: PlatformRepository

    @Inject lateinit var assets: AssetRepository

    private lateinit var scenario: ActivityScenario<MainActivity>

    private val lockTitle = "Nhập mã PIN để mở Aha"
    private val assetsEmpty = "Thêm tài sản đầu tiên"

    @Before
    fun openTheAppWithAPinSet() {
        hiltRule.inject()
        runBlocking { setPin("123456") }
        scenario = ActivityScenario.launch(MainActivity::class.java)
        waitFor(hasText("Tổng quan"))
    }

    private fun waitFor(matcher: SemanticsMatcher) =
        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodes(matcher, useUnmergedTree = true).fetchSemanticsNodes().isNotEmpty()
        }

    private fun typePin(pin: String) = pin.forEach { composeRule.onNodeWithText("$it").performClick() }

    /** The app leaves the screen, [millis] pass, and it comes back. */
    private fun backgroundFor(millis: Long) {
        scenario.moveToState(Lifecycle.State.CREATED)
        monotonic.now += millis
        scenario.moveToState(Lifecycle.State.RESUMED)
    }

    private fun goToAssets() {
        composeRule.onNodeWithText("Tài sản").performClick()
        waitFor(hasText(assetsEmpty))
    }

    @Test
    fun aMinuteInTheBackgroundLocksAndUnlockingComesBackToTheSameScreen() {
        goToAssets()

        backgroundFor(61_000)

        waitFor(hasText(lockTitle))
        composeRule.onAllNodesWithText(assetsEmpty, useUnmergedTree = true).assertCountEquals(0)
        composeRule.onAllNodesWithText("Tổng quan", useUnmergedTree = true).assertCountEquals(0)

        typePin("123456")

        waitFor(hasText(assetsEmpty))
    }

    @Test
    fun aSecondLockAfterAnUnlockAsksForThePinAgain() {
        backgroundFor(61_000)
        waitFor(hasText(lockTitle))
        typePin("123456")
        waitFor(hasText("Tổng quan"))

        backgroundFor(61_000)

        waitFor(hasText(lockTitle))
        composeRule.waitForIdle()
        composeRule.onAllNodesWithText("Tổng quan", useUnmergedTree = true).assertCountEquals(0)
        composeRule.onNodeWithText(lockTitle).assertExists()
    }

    @Test
    fun halfAMinuteInTheBackgroundDoesNotLock() {
        goToAssets()

        backgroundFor(30_000)

        composeRule.waitForIdle()
        composeRule.onAllNodesWithText(lockTitle).assertCountEquals(0)
        composeRule.onNodeWithText(assetsEmpty).assertExists()
    }

    @Test
    fun immediateLocksOnAnyReturn() {
        settings.autoLock = AutoLock.IMMEDIATE

        backgroundFor(0)

        waitFor(hasText(lockTitle))
    }

    @Test
    fun aRotationDoesNotLockEvenWithImmediate() {
        settings.autoLock = AutoLock.IMMEDIATE

        scenario.recreate()

        waitFor(hasText("Tổng quan"))
        composeRule.onAllNodesWithText(lockTitle).assertCountEquals(0)
    }

    @Test
    fun timeInASystemScreenOfTheAppIsNotBackgroundTime() {
        goToAssets()

        externalFlow.begin()
        scenario.moveToState(Lifecycle.State.CREATED)
        monotonic.now += 120_000
        scenario.moveToState(Lifecycle.State.RESUMED)
        externalFlow.end()

        composeRule.waitForIdle()
        composeRule.onAllNodesWithText(lockTitle).assertCountEquals(0)
        composeRule.onNodeWithText(assetsEmpty).assertExists()
    }

    @Test
    fun aSheetLeftOpenIsStillOpenAfterTheLockIsOpened() {
        val sheetHint = "Sổ tiết kiệm, vàng, cổ phiếu…"
        // The "+" button is only on a dashboard that has an asset.
        runBlocking {
            platforms.insert(testPlatform("tcbs", "TCBS"))
            assets.create(
                storedAsset("fpt", "FPT", "tcbs"),
                Valuation(
                    "fpt-v",
                    "fpt",
                    LocalDate.now(),
                    BigDecimal("1000"),
                    BigDecimal("85000"),
                    BigDecimal("85000000"),
                    "VND",
                    ValuationSource.MANUAL,
                    1L,
                ),
            )
        }
        waitFor(hasContentDescription("Thêm mới"))
        composeRule.onNodeWithContentDescription("Thêm mới").performClick()
        waitFor(hasText(sheetHint))

        backgroundFor(61_000)
        waitFor(hasText(lockTitle))
        composeRule.onAllNodesWithText(sheetHint, useUnmergedTree = true).assertCountEquals(0)
        typePin("123456")

        waitFor(hasText(sheetHint))
    }

    @Test
    fun theLockScreenLeavesNothingOfTheAppForAScreenReader() {
        backgroundFor(61_000)
        waitFor(hasText(lockTitle))

        composeRule.onAllNodes(hasContentDescription("Cài đặt"), useUnmergedTree = true).assertCountEquals(0)
        composeRule.onAllNodes(hasContentDescription("Thêm mới"), useUnmergedTree = true).assertCountEquals(0)
    }
}
