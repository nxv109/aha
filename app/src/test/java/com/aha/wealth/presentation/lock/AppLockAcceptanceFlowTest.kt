package com.aha.wealth.presentation.lock

import android.Manifest
import android.app.Application
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isSelectable
import androidx.compose.ui.test.junit4.v2.createEmptyComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextReplacement
import androidx.lifecycle.Lifecycle
import androidx.test.core.app.ActivityScenario
import androidx.test.core.app.ApplicationProvider
import com.aha.wealth.MainActivity
import com.aha.wealth.domain.asset.AssetRepository
import com.aha.wealth.domain.asset.Valuation
import com.aha.wealth.domain.asset.ValuationSource
import com.aha.wealth.domain.asset.storedAsset
import com.aha.wealth.domain.asset.testPlatform
import com.aha.wealth.domain.lock.DeviceSettings
import com.aha.wealth.domain.lock.SetPinUseCase
import com.aha.wealth.domain.platform.PlatformRepository
import dagger.hilt.android.testing.HiltAndroidRule
import dagger.hilt.android.testing.HiltAndroidTest
import dagger.hilt.android.testing.HiltTestApplication
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertNotNull
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import java.math.BigDecimal
import java.time.LocalDate
import javax.inject.Inject

/**
 * F-018 end to end through `MainActivity`: the owner's whole path with the lock, in the order of the spec's success
 * criteria. The smaller flows sit in `AppLockGateFlowTest`, `AutoLockFlowTest`, `ChangePinFlowTest`,
 * `UnlockBiometricFlowTest` and `SecuritySettingsFlowTest`.
 */
@HiltAndroidTest
@RunWith(RobolectricTestRunner::class)
@Config(application = HiltTestApplication::class, qualifiers = "w411dp-h891dp-xxhdpi")
class AppLockAcceptanceFlowTest {
    @get:Rule(order = 0)
    val hiltRule = HiltAndroidRule(this)

    @get:Rule(order = 1)
    val composeRule = createEmptyComposeRule()

    @Inject lateinit var lockStart: TestLockStart

    @Inject lateinit var monotonic: TestMonotonicClock

    @Inject lateinit var settings: DeviceSettings

    @Inject lateinit var setPin: SetPinUseCase

    @Inject lateinit var assets: AssetRepository

    @Inject lateinit var platforms: PlatformRepository

    private lateinit var scenario: ActivityScenario<MainActivity>

    private val lockTitle = "Nhập mã PIN để mở Aha"
    private val tabRole = SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.Tab)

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

    private fun backgroundFor(millis: Long) {
        scenario.moveToState(Lifecycle.State.CREATED)
        monotonic.now += millis
        scenario.moveToState(Lifecycle.State.RESUMED)
    }

    private fun seedAnAsset() =
        runBlocking {
            platforms.insert(testPlatform("tcbs", "TCBS"))
            assets.create(
                storedAsset("fpt", "FPT", platformId = "tcbs"),
                Valuation(
                    "v",
                    "fpt",
                    LocalDate.now().minusDays(5),
                    BigDecimal("1000"),
                    BigDecimal("85000"),
                    BigDecimal("85000000"),
                    "VND",
                    ValuationSource.MANUAL,
                    1L,
                ),
            )
        }

    @Test
    fun aFreshInstallSetsAPinChangesItAndOnlyTheNewOneOpensTheAppAfterTheNextLock() {
        lockStart.realLock = true
        launch()
        waitFor(hasText("Đặt mã PIN"))

        // The second entry differs: back to the first step with the error.
        typePin("123456")
        waitFor(hasText("Nhập lại mã PIN"))
        typePin("123457")
        waitFor(hasText("Hai lần nhập không khớp. Đặt lại mã PIN."))
        typePin("123456")
        waitFor(hasText("Nhập lại mã PIN"))
        typePin("123456")
        waitFor(hasText("Tổng quan"))

        composeRule.onNodeWithContentDescription("Cài đặt").performClick()
        waitFor(hasText("Đổi mã PIN"))
        composeRule.onNode(hasText("Đổi mã PIN") and hasClickAction()).performClick()
        waitFor(hasText("Nhập mã PIN hiện tại"))
        typePin("000000")
        waitFor(hasText("Mã PIN không đúng. Còn 4 lần thử."))
        typePin("123456")
        waitFor(hasText("Mã PIN mới"))
        typePin("654321")
        waitFor(hasText("Nhập lại mã PIN mới"))
        typePin("654321")
        waitFor(hasText("Đã đổi mã PIN"))

        backgroundFor(61_000)
        waitFor(hasText(lockTitle))
        typePin("123456")
        waitFor(hasText("Mã PIN không đúng. Còn 4 lần thử."))
        composeRule.onAllNodesWithText("Bảo mật", useUnmergedTree = true).assertCountEquals(0)
        typePin("654321")

        // The unlock brings back the screen the owner was on, not the first one.
        waitFor(hasText("Bảo mật"))
    }

    @Test
    fun aLockoutIsStillCountingAfterTheAppIsClosedAndOpenedAgain() {
        lockStart.realLock = true
        launch()
        waitFor(hasText("Đặt mã PIN"))
        typePin("123456")
        waitFor(hasText("Nhập lại mã PIN"))
        typePin("123456")
        waitFor(hasText("Tổng quan"))
        backgroundFor(61_000)
        waitFor(hasText(lockTitle))

        // Each wrong PIN is checked before the next digits are taken, so wait for the answer every time.
        listOf(4, 3, 2, 1).forEach { left ->
            typePin("000000")
            waitFor(hasText("Mã PIN không đúng. Còn $left lần thử."))
        }
        typePin("000000")
        waitFor(hasText("Nhập sai quá nhiều lần. Thử lại sau 0:", substring = true))

        scenario.close()
        launch()
        waitFor(hasText(lockTitle))
        waitFor(hasText("Nhập sai quá nhiều lần. Thử lại sau 0:", substring = true))
        // The right PIN does nothing while the pad is locked.
        typePin("123456")
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Tổng quan").assertDoesNotExist()
        assertNotNull(settings.pin)
    }

    @Test
    fun theValueSheetOfAnAssetLeftOpenComesBackAfterTheLock() {
        runBlocking { setPin("123456") }
        seedAnAsset()
        launch()
        waitFor(hasText("Tổng quan"))
        composeRule.onNode(hasText("Tài sản") and isSelectable() and tabRole).performClick()
        waitFor(hasText("FPT"))
        composeRule.onNodeWithText("FPT").performClick()
        waitFor(hasText("Lịch sử định giá"))
        composeRule.onNode(hasText("Cập nhật giá") and hasClickAction()).performClick()
        waitFor(hasText("Lưu giá mới"))
        composeRule.onNode(hasSetTextAction() and hasText("Giá 1 cổ phiếu")).performTextReplacement("90000")

        // 30 seconds away: no lock, the sheet is as it was.
        backgroundFor(30_000)
        composeRule.waitForIdle()
        composeRule.onNodeWithText(lockTitle).assertDoesNotExist()
        composeRule.onNodeWithText("Lưu giá mới").performScrollTo().assertExists()

        // 61 seconds away: the lock replaces the app, then gives it back.
        backgroundFor(61_000)
        waitFor(hasText(lockTitle))
        composeRule.onAllNodesWithText("Lưu giá mới", useUnmergedTree = true).assertCountEquals(0)
        typePin("123456")

        waitFor(hasText("Lưu giá mới"))
        waitFor(hasSetTextAction() and hasText("90000", substring = true))
        composeRule.onNode(hasContentDescription("Quay lại")).assertExists()
    }
}
