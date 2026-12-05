package com.aha.wealth.presentation.platform

import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isSelectable
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextReplacement
import com.aha.wealth.MainActivity
import com.aha.wealth.domain.platform.Platform
import com.aha.wealth.domain.platform.PlatformRepository
import com.aha.wealth.domain.platform.PlatformStatus
import com.aha.wealth.domain.platform.PlatformType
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

@HiltAndroidTest
@RunWith(RobolectricTestRunner::class)
@Config(application = HiltTestApplication::class, qualifiers = "w411dp-h891dp-xxhdpi")
class EditPlatformFlowTest {
    @get:Rule(order = 0)
    val hiltRule = HiltAndroidRule(this)

    @get:Rule(order = 1)
    val composeRule = createAndroidComposeRule<MainActivity>()

    @Inject
    lateinit var repository: PlatformRepository

    private val tabRole = SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.Tab)

    @Before
    fun seed() {
        hiltRule.inject()
        runBlocking {
            repository.insert(
                Platform("momo", "Ví MoMo", PlatformType.E_WALLET, "Ví chính", PlatformStatus.ACTIVE, null, 1L, 1L),
            )
        }
    }

    private fun waitFor(matcher: SemanticsMatcher) =
        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodes(matcher).fetchSemanticsNodes().isNotEmpty()
        }

    @Test
    fun openingAPlatformShowsItsDetailAndEditingReturnsToItWithTheNewName() {
        composeRule.onNode(hasText("Tài sản") and isSelectable() and tabRole).performClick()
        composeRule.onNodeWithText("Nền tảng").performClick()
        waitFor(hasText("Ví MoMo"))
        composeRule.onNodeWithText("Ví MoMo").performClick()

        waitFor(hasText("Chưa có tài sản"))
        composeRule.onNodeWithText("Ví MoMo").assertExists()
        composeRule.onNodeWithText("Ví điện tử").assertExists()
        composeRule.onNodeWithText("Ví chính").assertExists()
        composeRule.onNodeWithText("0\u00A0₫").assertExists()

        composeRule.onNodeWithContentDescription("Thêm lựa chọn").performClick()
        composeRule.onNodeWithText("Sửa").performClick()

        waitFor(hasText("Sửa nền tảng"))
        waitFor(hasSetTextAction() and hasText("Ví MoMo"))
        composeRule.onNode(hasSetTextAction() and hasText("Ví MoMo")).performTextReplacement("VÍ MOMO")
        composeRule.onNodeWithText("Lưu").performClick()

        waitFor(hasText("VÍ MOMO") and !hasSetTextAction())
        composeRule.onNode(hasSetTextAction() and hasText("Tên")).assertDoesNotExist()
        composeRule.onNodeWithText("Chưa có tài sản").assertExists()
        composeRule.onNode(hasContentDescription("Thêm lựa chọn")).assertExists()
    }
}
