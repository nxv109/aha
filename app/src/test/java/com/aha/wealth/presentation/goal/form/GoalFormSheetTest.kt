package com.aha.wealth.presentation.goal.form

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.getBoundsInRoot
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isHeading
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import com.aha.wealth.core.designsystem.AhaTheme
import com.aha.wealth.domain.asset.testToday
import com.aha.wealth.domain.goal.GoalError
import com.aha.wealth.domain.goal.GoalInput
import com.aha.wealth.testing.AmountsVisible
import com.aha.wealth.testing.pressAmountKeys
import com.aha.wealth.testing.textField
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.time.YearMonth

@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "w411dp-h891dp-xxhdpi")
class GoalFormSheetTest {
    @get:Rule
    val composeRule = createComposeRule()

    private val calls = mutableListOf<String>()
    private val actions =
        GoalFormActions(
            onNameChange = { calls += "name:$it" },
            onSave = { calls += "save" },
            onConfirmDiscard = { calls += "discard" },
        )

    private val empty = GoalInput("", "", null, "")

    private fun form(
        mode: GoalFormMode = GoalFormMode.Create,
        draft: GoalInput = empty,
        errors: Set<GoalError> = emptySet(),
        showDiscard: Boolean = false,
    ) = GoalFormState(mode, draft, empty, testToday, errors = errors, showDiscard = showDiscard)

    private fun show(state: GoalFormState) =
        composeRule.setContent { AhaTheme { AmountsVisible { GoalFormContent(state, actions) } } }

    @Test
    fun creatingOffersSuggestionsTheFourFieldsAndTheCreateButton() {
        show(form())

        composeRule.onNode(hasText("Tạo mục tiêu") and isHeading()).assertIsDisplayed()
        composeRule.onNodeWithText("Quỹ khẩn cấp").assertIsDisplayed()
        composeRule.onNodeWithText("Tích luỹ dài hạn").assertIsDisplayed()
        composeRule.onNodeWithText("Mua xe").assertIsDisplayed()
        composeRule.onNodeWithText("Nghỉ hưu").performClick()
        composeRule.onNodeWithText("Tên mục tiêu").assertIsDisplayed()
        composeRule.onNodeWithText("Số tiền mục tiêu").assertIsDisplayed()
        composeRule.onNodeWithText("Hạn (tuỳ chọn)").assertIsDisplayed()
        composeRule.onNodeWithText("Mô tả (tuỳ chọn)").performScrollTo().assertIsDisplayed()
        composeRule.onNode(hasText("Tạo mục tiêu") and hasClickAction()).performScrollTo().performClick()

        composeRule.onNodeWithText("Lưu").assertDoesNotExist()
        assertEquals(listOf("name:Nghỉ hưu", "save"), calls)
    }

    @Test
    fun theTargetAndTheDeadlineSitSideBySide() {
        show(form())

        val target = composeRule.onNodeWithText("Số tiền mục tiêu").getBoundsInRoot()
        val deadline = composeRule.onNodeWithText("Hạn (tuỳ chọn)").getBoundsInRoot()

        assertEquals(target.top, deadline.top)
        assertTrue(deadline.left >= target.right)
    }

    @Test
    fun aTypedTargetAndDeadlineShowWhatToPutAsideEachMonth() {
        show(form(draft = GoalInput("Quỹ khẩn cấp", "200000000", YearMonth.of(2027, 6), "")))

        composeRule
            .onNodeWithText("Cần thêm khoảng 28.572.000\u00A0₫ mỗi tháng để kịp hạn.")
            .performScrollTo()
            .assertIsDisplayed()
    }

    @Test
    fun noPaceWithoutBothATargetAndADeadlineOrWhenEditing() {
        show(form(draft = GoalInput("Quỹ khẩn cấp", "200000000", null, "")))
        composeRule.onNodeWithText("mỗi tháng để kịp hạn.", substring = true).assertDoesNotExist()
    }

    @Test
    fun editingShowsNoPaceEither() {
        show(
            form(
                GoalFormMode.Edit("emergency", null),
                GoalInput("Quỹ khẩn cấp", "200000000", YearMonth.of(2027, 6), ""),
            ),
        )
        composeRule.onNodeWithText("mỗi tháng để kịp hạn.", substring = true).assertDoesNotExist()
    }

    @Test
    fun editingHasNoSuggestionsAndSaves() {
        show(form(GoalFormMode.Edit("emergency", null), GoalInput("Quỹ khẩn cấp", "200000000", null, "")))

        composeRule.onNodeWithText("Sửa mục tiêu").assertIsDisplayed()
        composeRule.onNodeWithText("Nghỉ hưu").assertDoesNotExist()
        composeRule.onNodeWithText("Lưu").performScrollTo().performClick()
        assertEquals(listOf("save"), calls)
    }

    @Test
    fun theTypedAmountIsGroupedEvenWhileAmountsAreHidden() {
        show(form(draft = GoalInput("Quỹ khẩn cấp", "200000000", YearMonth.of(2027, 6), "")))

        composeRule.onNodeWithText("200.000.000").assertIsDisplayed()
        composeRule.onNodeWithText("06/2027").assertIsDisplayed()
    }

    @Test
    fun everyErrorHasItsSentence() {
        var state by mutableStateOf(
            form(
                errors =
                    setOf(
                        GoalError.NameTooLong,
                        GoalError.TargetInvalid,
                        GoalError.MonthInPast,
                        GoalError.DescriptionTooLong,
                    ),
            ),
        )
        composeRule.setContent { AhaTheme { GoalFormContent(state, actions) } }

        composeRule.onNodeWithText("Tên mục tiêu tối đa 50 ký tự.").assertIsDisplayed()
        composeRule.onNodeWithText("Nhập số tiền mục tiêu lớn hơn 0.").assertIsDisplayed()
        composeRule.onNodeWithText("Hạn phải từ tháng này trở đi.").assertIsDisplayed()
        composeRule.onNodeWithText("Mô tả tối đa 500 ký tự.").performScrollTo().assertIsDisplayed()

        state = form(errors = setOf(GoalError.NameEmpty))
        composeRule.onNodeWithText("Đặt tên cho mục tiêu.").assertIsDisplayed()
        state = form(errors = setOf(GoalError.NameTaken))
        composeRule.onNodeWithText("Đã có mục tiêu tên này.").assertIsDisplayed()
    }

    @Test
    fun theDeadlineFieldOpensTheMonthPicker() {
        show(form())

        composeRule.onNodeWithText("Hạn (tuỳ chọn)").performClick()

        composeRule.onNodeWithText("Chọn hạn").assertIsDisplayed()
        composeRule.onNodeWithText("Bỏ hạn").assertIsDisplayed()
    }

    @Test
    fun closingWithChangesAsksToDiscard() {
        show(form(showDiscard = true))

        composeRule.onNodeWithText("Bỏ thay đổi?").assertIsDisplayed()
        composeRule.onNodeWithText("Bỏ").performClick()
        assertEquals(listOf("discard"), calls)
    }

    private fun showTyping() {
        val typing =
            GoalFormActions(
                onTargetChange = { calls += "target:$it" },
                onSave = { calls += "save" },
            )
        composeRule.setContent { AhaTheme { GoalFormContent(form(), typing) } }
        composeRule.textField("Số tiền mục tiêu").performClick()
    }

    @Test
    fun aTargetTypedAsAnExpressionIsSentAsItsResultAndSaved() {
        showTyping()

        composeRule.pressAmountKeys("1", "2", "nhân", "5", "000", "000")
        composeRule
            .onNode(
                androidx.compose.ui.test
                    .hasText("Tạo mục tiêu") and
                    androidx.compose.ui.test
                        .hasClickAction(),
            ).performScrollTo()
            .performClick()

        assertEquals(listOf("target:60000000", "save"), calls.takeLast(2))
    }

    @Test
    fun aDivisionByZeroStopsTheSave() {
        showTyping()

        composeRule.pressAmountKeys("1", "000", "chia", "0")
        composeRule
            .onNode(
                androidx.compose.ui.test
                    .hasText("Tạo mục tiêu") and
                    androidx.compose.ui.test
                        .hasClickAction(),
            ).performScrollTo()
            .performClick()

        assertFalse("save" in calls)
        composeRule.onNodeWithText("Không chia được cho 0.").assertExists()
    }
}
