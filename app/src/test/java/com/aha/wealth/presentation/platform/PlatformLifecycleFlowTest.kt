package com.aha.wealth.presentation.platform

import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isSelectable
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import com.aha.wealth.MainActivity
import com.aha.wealth.domain.platform.Platform
import com.aha.wealth.domain.platform.PlatformRepository
import com.aha.wealth.domain.platform.PlatformStatus
import com.aha.wealth.domain.platform.PlatformType
import dagger.hilt.android.testing.HiltAndroidRule
import dagger.hilt.android.testing.HiltAndroidTest
import dagger.hilt.android.testing.HiltTestApplication
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import javax.inject.Inject

@HiltAndroidTest
@RunWith(RobolectricTestRunner::class)
@Config(application = HiltTestApplication::class, qualifiers = "w411dp-h891dp-xxhdpi")
class PlatformLifecycleFlowTest {
    @get:Rule(order = 0)
    val hiltRule = HiltAndroidRule(this)

    @get:Rule(order = 1)
    val composeRule = createAndroidComposeRule<MainActivity>()

    @Inject
    lateinit var repository: PlatformRepository

    private val tabRole = SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.Tab)

    @Before
    fun inject() = hiltRule.inject()

    private fun seed(platform: Platform) = runBlocking { repository.insert(platform) }

    private fun platform(
        id: String,
        name: String,
        status: PlatformStatus = PlatformStatus.ACTIVE,
    ) = Platform(
        id,
        name,
        PlatformType.E_WALLET,
        null,
        status,
        if (status ==
            PlatformStatus.ARCHIVED
        ) {
            5L
        } else {
            null
        },
        1L,
        1L,
    )

    private fun waitFor(matcher: SemanticsMatcher) =
        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodes(matcher).fetchSemanticsNodes().isNotEmpty()
        }

    private fun waitUntilGone(matcher: SemanticsMatcher) =
        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodes(matcher).fetchSemanticsNodes().isEmpty()
        }

    private fun pressBack() {
        composeRule.runOnUiThread { composeRule.activity.onBackPressedDispatcher.onBackPressed() }
        composeRule.waitForIdle()
    }

    private fun openPlatformsSection() {
        composeRule.onNode(hasText("Tài sản") and isSelectable() and tabRole).performClick()
        composeRule.onNodeWithText("Nền tảng").performClick()
    }

    private fun chooseFromMenu(item: String) {
        composeRule.onNodeWithContentDescription("Thêm lựa chọn").performClick()
        composeRule.onNodeWithText(item).performClick()
    }

    @Test
    fun archivedPlatformMovesToTheArchivedGroupComesBackOnRestoreAndIsGoneAfterDelete() {
        seed(platform("momo", "Ví MoMo"))
        openPlatformsSection()
        waitFor(hasText("Ví MoMo"))
        composeRule.onNodeWithText("Ví MoMo").performClick()

        waitFor(hasText("Chưa có tài sản"))
        chooseFromMenu("Lưu trữ")
        composeRule.onNodeWithText("Lưu trữ «Ví MoMo»?").assertExists()
        composeRule.onNodeWithText("Lưu trữ").performClick()
        waitFor(hasText("Đã lưu trữ"))

        pressBack()
        waitFor(hasText("Đã lưu trữ (1)"))
        composeRule.onNodeWithText("Ví MoMo").assertDoesNotExist()
        composeRule.onNodeWithText("Đã lưu trữ (1)").performClick()
        composeRule.onNodeWithText("Ví MoMo").performClick()

        waitFor(hasText("Đã lưu trữ"))
        chooseFromMenu("Khôi phục")
        waitUntilGone(hasText("Đã lưu trữ"))

        pressBack()
        waitFor(hasText("Ví MoMo"))
        composeRule.onNodeWithText("Đã lưu trữ (1)").assertDoesNotExist()
        composeRule.onNodeWithText("Ví MoMo").performClick()

        waitFor(hasText("Chưa có tài sản"))
        chooseFromMenu("Xoá")
        composeRule.onNodeWithText("Xoá vĩnh viễn «Ví MoMo»?").assertExists()
        composeRule.onNodeWithText("Xoá").performClick()

        waitFor(hasText("Chưa có nền tảng nào", substring = true))
        composeRule.onNodeWithText("Ví MoMo").assertDoesNotExist()
        assertNull(runBlocking { repository.getById("momo") })
    }

    @Test
    fun addingTheNameOfAnArchivedPlatformOffersToRestoreItAndOpensIt() {
        seed(platform("momo", "MoMo", PlatformStatus.ARCHIVED))
        openPlatformsSection()
        waitFor(hasText("Đã lưu trữ (1)"))
        composeRule.onNodeWithContentDescription("Thêm nền tảng").performClick()

        composeRule.onNode(hasSetTextAction() and hasText("Tên")).performTextInput("momo")
        composeRule.onNodeWithText("Lưu").performClick()
        waitFor(hasText("Nền tảng «MoMo» đang được lưu trữ"))
        composeRule.onNodeWithText("Khôi phục").performClick()

        waitFor(hasText("Chưa có tài sản"))
        composeRule.onNodeWithText("MoMo").assertExists()
        composeRule.onNodeWithText("Đã lưu trữ").assertDoesNotExist()
        assertEquals(PlatformStatus.ACTIVE, runBlocking { repository.getById("momo")?.status })

        pressBack()
        waitFor(hasText("MoMo"))
        composeRule.onNodeWithText("Đã lưu trữ (1)").assertDoesNotExist()
        composeRule.onNode(hasSetTextAction() and hasText("Tên")).assertDoesNotExist()
    }
}
