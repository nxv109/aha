package com.aha.wealth.presentation.asset.form

import androidx.activity.ComponentActivity
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTextReplacement
import androidx.compose.ui.unit.dp
import androidx.lifecycle.SavedStateHandle
import com.aha.wealth.core.designsystem.AhaTheme
import com.aha.wealth.core.navigation.AssetRoutes
import com.aha.wealth.domain.asset.AssetCategory
import com.aha.wealth.domain.asset.AssetError
import com.aha.wealth.domain.asset.CreateAssetUseCase
import com.aha.wealth.domain.asset.InMemoryAssetCategoryRepository
import com.aha.wealth.domain.asset.InMemoryAssetRepository
import com.aha.wealth.domain.asset.ObserveAssetsUseCase
import com.aha.wealth.domain.asset.ValuationMethod
import com.aha.wealth.domain.asset.customCategory
import com.aha.wealth.domain.asset.defaultCategory
import com.aha.wealth.domain.asset.fixedAssetClock
import com.aha.wealth.domain.asset.sequentialIds
import com.aha.wealth.domain.asset.testPlatform
import com.aha.wealth.domain.asset.testToday
import com.aha.wealth.domain.asset.testZone
import com.aha.wealth.domain.goal.InMemoryGoalRepository
import com.aha.wealth.domain.goal.ObserveGoalsUseCase
import com.aha.wealth.domain.platform.InMemoryPlatformRepository
import com.aha.wealth.testing.AmountsVisible
import com.aha.wealth.testing.amountKey
import com.aha.wealth.testing.pressAmountKeys
import com.aha.wealth.testing.textField
import kotlinx.coroutines.Dispatchers
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "w411dp-h891dp-xxhdpi")
class AssetFormScreenTest {
    @get:Rule
    val composeRule = createAndroidComposeRule<ComponentActivity>()

    private val calls = mutableListOf<String>()

    private val actions =
        AssetFormActions(
            onNameChange = { calls += "name:$it" },
            onCategoryChange = {},
            onPlatformChange = { calls += "platform:$it" },
            onAddPlatform = { calls += "addPlatform" },
            onMethodChange = { calls += "method:$it" },
            onUnitChange = { calls += "unit:$it" },
            onQuantityChange = { calls += "quantity:$it" },
            onUnitPriceChange = { calls += "price:$it" },
            onTotalValueChange = { calls += "amount:$it" },
            onDateChange = { calls += "date:$it" },
            onCostBasisChange = { calls += "cost:$it" },
            onNoteChange = { calls += "note:$it" },
            onToggleMore = { calls += "more" },
            onSave = { calls += "save" },
            onBack = { calls += "back" },
            onConfirmDiscard = { calls += "discard" },
            onDismissDiscard = { calls += "keep" },
        )

    private fun state(
        categoryId: String = "deposit",
        category: AssetCategory? = null,
        errors: Set<AssetError> = emptySet(),
        moreExpanded: Boolean = false,
        showDiscardDialog: Boolean = false,
    ): AssetFormUiState {
        val draft = AssetDraft(valuationMethod = ValuationMethod.TOTAL_VALUE, valuationDate = testToday)
        return AssetFormUiState(
            category = category ?: defaultCategory(categoryId),
            today = testToday,
            draft = draft,
            initialDraft = draft,
            platforms = listOf(testPlatform("vcb", "Vietcombank"), testPlatform("tcb", "Techcombank")),
            moreExpanded = moreExpanded,
            errors = errors,
            isLoading = false,
            showDiscardDialog = showDiscardDialog,
        )
    }

    private fun show(state: AssetFormUiState) =
        composeRule.setContent { AmountsVisible { AssetFormScreen(state = state, actions = actions) } }

    private fun text(value: String) = composeRule.onNodeWithText(value, useUnmergedTree = true)

    @Test
    fun aDepositFormShowsItsGroupFieldsAndTodayWithTheOptionalPartFolded() {
        show(state())

        text("Loại: Tiền gửi").assertIsDisplayed()
        text("Tên tài sản").assertIsDisplayed()
        text("Vietcombank").assertIsDisplayed()
        text("Techcombank").assertIsDisplayed()
        text("Số dư gốc").assertIsDisplayed()
        text("06/12/2026").assertIsDisplayed()
        text("Nguồn định giá: nhập tay").assertIsDisplayed()
        text("Thông tin thêm (tuỳ chọn)").performScrollTo().assertIsDisplayed()
        text("Ghi chú").assertDoesNotExist()
    }

    @Test
    fun theCostBasisSitsBetweenTheAmountAndTheDateWhileTheOptionalPartHoldsOnlyTheNote() {
        show(state(moreExpanded = true))

        val amount = text("Số dư gốc").fetchSemanticsNode().positionInRoot.y
        val cost = text("Giá vốn (tổng số tiền đã bỏ ra)").fetchSemanticsNode().positionInRoot.y
        val date = text("06/12/2026").fetchSemanticsNode().positionInRoot.y
        val more = text("Thông tin thêm (tuỳ chọn)").fetchSemanticsNode().positionInRoot.y
        assertTrue("amount < cost < date < more", amount < cost && cost < date && date < more)
        text("Ghi chú").performScrollTo().assertIsDisplayed()
        assertEquals(1, composeRule.onAllNodesWithText("Giá vốn (tổng số tiền đã bỏ ra)").fetchSemanticsNodes().size)
    }

    @Test
    fun cashHasNoCostBasisField() {
        show(state(categoryId = "cash", moreExpanded = true))

        text("Ghi chú").performScrollTo().assertIsDisplayed()
        text("Giá vốn (tổng số tiền đã bỏ ra)").assertDoesNotExist()
    }

    @Test
    fun theAmountLabelFollowsTheGroup() {
        val labels = mutableListOf<String>()
        composeRule.setContent {
            AmountsVisible {
                listOf("cash", "real_estate", "other", "fund").forEach {
                    labels +=
                        androidx.compose.ui.res
                            .stringResource(amountLabelRes(it))
                }
            }
        }

        assertEquals(listOf("Số dư", "Giá trị ước tính", "Giá trị hiện tại", "Giá trị hiện tại"), labels)
    }

    @Test
    fun eachErrorShowsUnderItsField() {
        show(
            state(
                errors =
                    setOf(
                        AssetError.NameTaken,
                        AssetError.PlatformMissing,
                        AssetError.AmountInvalid,
                        AssetError.DateInFuture,
                        AssetError.NoteTooLong,
                    ),
                moreExpanded = true,
            ),
        )

        listOf(
            "Nền tảng này đã có tài sản tên này",
            "Chọn nơi đang giữ tài sản này.",
            "Số tiền phải lớn hơn 0.",
            "Ngày định giá không được sau hôm nay",
            "Ghi chú tối đa 500 ký tự",
        ).forEach { text(it).performScrollTo().assertIsDisplayed() }
    }

    @Test
    fun anEmptyOrTooLongNameHasItsOwnMessage() {
        show(state(errors = setOf(AssetError.NameTooLong)))

        text("Tên tối đa 50 ký tự").assertIsDisplayed()
    }

    @Test
    fun anEmptyNameAsksForOne() {
        show(state(errors = setOf(AssetError.NameEmpty)))

        text("Nhập tên để dễ nhận ra tài sản này.").assertIsDisplayed()
    }

    @Test
    fun choosingAPlatformSavingAndOpeningTheOptionalPartReachTheActions() {
        show(state())

        text("Techcombank").performClick()
        text("Nền tảng mới").performClick()
        text("Thông tin thêm (tuỳ chọn)").performScrollTo().performClick()
        text("Tiếp tục").performClick()

        assertEquals(listOf("platform:tcb", "addPlatform", "more", "save"), calls)
    }

    @Test
    fun leavingWithChangesAsksToDiscard() {
        show(state(showDiscardDialog = true))

        text("Bỏ thay đổi?").assertIsDisplayed()
        text("Tiếp tục sửa").performClick()
        text("Bỏ").performClick()

        assertEquals(listOf("keep", "discard"), calls)
    }

    private fun showWithViewModel(
        categoryId: String,
        amountsHidden: Boolean = false,
    ): AssetFormViewModel {
        val assets = InMemoryAssetRepository()
        val platforms = InMemoryPlatformRepository(listOf(testPlatform()))
        val categories = InMemoryAssetCategoryRepository()
        val goals = InMemoryGoalRepository()
        val viewModel =
            AssetFormViewModel(
                SavedStateHandle(mapOf(AssetRoutes.ARG_CATEGORY to categoryId)),
                CreateAssetUseCase(
                    assets,
                    categories,
                    platforms,
                    goals,
                    sequentialIds(),
                    fixedAssetClock,
                    testZone,
                ),
                assets,
                platforms,
                categories,
                ObserveGoalsUseCase(
                    goals,
                    ObserveAssetsUseCase(assets, platforms, categories, fixedAssetClock, testZone),
                    fixedAssetClock,
                    testZone,
                    Dispatchers.Unconfined,
                ),
                fixedAssetClock,
                testZone,
            )
        composeRule.setContent {
            if (amountsHidden) {
                // F-009: nothing provides the setting, so read-only amounts are hidden.
                AhaTheme {
                    AssetFormRoute(
                        onExit = {},
                        onOverview = {},
                        onAddAnother = {},
                        onLeave = {},
                        viewModel = viewModel,
                    )
                }
            } else {
                AmountsVisible {
                    AssetFormRoute(
                        onExit = {},
                        onOverview = {},
                        onAddAnother = {},
                        onLeave = {},
                        viewModel = viewModel,
                    )
                }
            }
        }
        return viewModel
    }

    private fun field(label: String) = composeRule.onNode(hasSetTextAction() and hasText(label))

    @Test
    fun typedDigitsShowWithThousandSeparators() {
        val viewModel = showWithViewModel("deposit")

        field("Số dư gốc").performTextInput("200000000")

        field("Số dư gốc").assert(hasText("200.000.000"))
        assertEquals("200000000", viewModel.uiState.value.draft.totalValue)
    }

    @Test
    fun aStockWorksOutItsValueBeforeSaving() {
        showWithViewModel("stock")
        text("Nhập số lượng và giá để tính").performScrollTo().assertIsDisplayed()

        field("Số lượng").performTextInput("1000")
        field("Giá hiện tại 1 cổ phiếu").performTextInput("85000")

        field("Số lượng").assert(hasText("1.000"))
        text("1.000 cổ phiếu × 85.000\u00A0₫").performScrollTo().assertIsDisplayed()
        text("85.000.000\u00A0₫").performScrollTo().assertIsDisplayed()
    }

    @Test
    fun whileAmountsAreHiddenTheWorkedOutValueStillShowsItsNumber() {
        showWithViewModel("stock", amountsHidden = true)

        field("Số lượng").performTextInput("1000")
        field("Giá hiện tại 1 cổ phiếu").performTextInput("85000")

        text("1.000 cổ phiếu × 85.000\u00A0₫").performScrollTo().assertIsDisplayed()
        text("85.000.000\u00A0₫").performScrollTo().assertIsDisplayed()
    }

    private val costBasis = "Giá vốn (tổng số tiền đã bỏ ra)"
    private val costQuestion = "Bạn mua với đúng giá hiện tại?"

    private fun typeGold(
        quantity: String,
        price: String,
    ) {
        field("Số lượng").performTextReplacement(quantity)
        field("Giá hiện tại 1 chỉ").performTextReplacement(price)
    }

    @Test
    fun nothingIsOfferedAsCostBasisUntilThereIsAValue() {
        showWithViewModel("gold")
        field(costBasis).performScrollTo().assertIsDisplayed()

        field("Số lượng").performTextInput("5")

        text(costQuestion).assertDoesNotExist()
    }

    @Test
    fun theOfferSitsAsTheCostBasisSupportingLineWithTheLinkAlignedUnderIt() {
        showWithViewModel("gold")
        typeGold("5", "8500000")
        // F-027 K8: the first Back only closes the keypad, which would cover the link.
        pressBack()
        text(costQuestion).performScrollTo()

        val priceField = field("Giá hiện tại 1 chỉ").fetchSemanticsNode().boundsInRoot
        val hint = text("Giá thị trường hôm nay, không phải giá lúc mua.").fetchSemanticsNode().boundsInRoot
        val costField = field(costBasis).fetchSemanticsNode().boundsInRoot
        val question = text(costQuestion).fetchSemanticsNode().boundsInRoot
        val link = text("Dùng 42.500.000 ₫ làm giá vốn").fetchSemanticsNode().boundsInRoot

        assertEquals(
            "question under its field like the price hint",
            hint.top - priceField.bottom,
            question.top - costField.bottom,
            1f,
        )
        assertEquals("question lines up with the hint", hint.left, question.left, 1f)
        assertEquals("link text lines up with the question", question.left, link.left, 1f)
        composeRule.onNodeWithText("Dùng 42.500.000\u00A0₫ làm giá vốn").assertHeightIsAtLeast(48.dp)
    }

    @Test
    fun moneyFieldsSpanTheFormLikeTheOtherFields() {
        showWithViewModel("gold")

        val quantity = field("Số lượng").fetchSemanticsNode().boundsInRoot
        val price = field("Giá hiện tại 1 chỉ").fetchSemanticsNode().boundsInRoot
        val costField = field(costBasis).fetchSemanticsNode().boundsInRoot

        assertEquals("price field width", quantity.width, price.width, 1f)
        assertEquals("cost basis field width", quantity.width, costField.width, 1f)
    }

    @Test
    fun theWorkedOutValueIsOfferedAsCostBasisAndFillsItOnTap() {
        showWithViewModel("gold")
        typeGold("5", "8500000")

        text(costQuestion).performScrollTo().assertIsDisplayed()
        text("Dùng 42.500.000 ₫ làm giá vốn").performScrollTo().performClick()

        field(costBasis).assert(hasText("42.500.000"))
        text(costQuestion).assertDoesNotExist()
    }

    @Test
    fun aValueChangedAfterTheFillKeepsTheCostBasisAndIsOfferedAgain() {
        showWithViewModel("gold")
        typeGold("5", "8500000")
        text("Dùng 42.500.000 ₫ làm giá vốn").performScrollTo().performClick()

        field("Số lượng").performTextReplacement("6")

        field(costBasis).assert(hasText("42.500.000"))
        text("Dùng 51.000.000 ₫ làm giá vốn").performScrollTo().assertIsDisplayed()
    }

    @Test
    fun theOfferReplacesACostBasisTypedBefore() {
        showWithViewModel("gold")
        field(costBasis).performTextInput("35000000")
        typeGold("5", "8500000")

        text("Dùng 42.500.000 ₫ làm giá vốn").performScrollTo().performClick()

        field(costBasis).assert(hasText("42.500.000"))
    }

    @Test
    fun whileAmountsAreHiddenTheOfferStillShowsItsNumber() {
        showWithViewModel("deposit", amountsHidden = true)

        field("Số dư gốc").performTextInput("200000000")

        text("Dùng 200.000.000 ₫ làm giá vốn").performScrollTo().assertIsDisplayed()
    }

    @Test
    fun aFundCanSwitchToQuantityTimesPriceWithNavPerCertificate() {
        showWithViewModel("fund")
        text("Cách định giá").assertIsDisplayed()
        text("Giá trị hiện tại").assertIsDisplayed()

        text("Số lượng × giá").performClick()

        field("NAV / CCQ hiện tại").performScrollTo().assertIsDisplayed()
        field("Số lượng").performTextInput("10")
        field("Số lượng").assert(hasText("CCQ"))
    }

    @Test
    fun aDepositCannotChangeHowItIsValued() {
        showWithViewModel("deposit")

        text("Cách định giá").assertDoesNotExist()
        text("Số lượng × giá").assertDoesNotExist()
    }

    @Test
    fun goldOffersThreeUnitsAndAsksForTodaysPricePerChiFirst() {
        showWithViewModel("gold")

        listOf("chỉ", "lượng", "gram").forEach { text(it).performScrollTo().assertIsDisplayed() }
        field("Giá hiện tại 1 chỉ").performScrollTo().assertIsDisplayed()
        text("Giá thị trường hôm nay, không phải giá lúc mua.").performScrollTo().assertIsDisplayed()

        text("gram").performClick()

        field("Giá hiện tại 1 gram").performScrollTo().assertIsDisplayed()
    }

    @Test
    fun quantityAndPriceErrorsShowUnderTheirFields() {
        val viewModel = showWithViewModel("stock")
        field("Số lượng").performTextInput("1,1234567")
        composeRule.runOnIdle { viewModel.save() }

        text("Số lượng tối đa 6 chữ số thập phân").performScrollTo().assertIsDisplayed()
        text("Nhập giá để tính giá trị hiện tại.").performScrollTo().assertIsDisplayed()
    }

    @Test
    fun aCustomGroupFormShowsTheGroupNameAndTheGenericHints() {
        show(state(category = customCategory("c1", "Bảo hiểm")))

        text("Loại: Bảo hiểm").assertIsDisplayed()
        text("Giá trị hiện tại").assertIsDisplayed()
        // An M3 placeholder shows only while its field has focus.
        composeRule.onNode(hasSetTextAction() and hasText("Tên tài sản")).performClick()
        text("Ví dụ: tên khoản").assertIsDisplayed()
    }

    @Test
    fun aGroupArchivedWhileTheFormWasOpenIsSaidUnderTheGroup() {
        show(state(errors = setOf(AssetError.CategoryUnavailable)))

        text("Nhóm này đang được lưu trữ. Hãy khôi phục nhóm hoặc chọn nhóm khác.").assertIsDisplayed()
    }

    private fun pressBack() {
        composeRule.runOnUiThread { composeRule.activity.onBackPressedDispatcher.onBackPressed() }
        composeRule.waitForIdle()
    }

    @Test
    fun anAmountTypedOnTheKeypadIsSentAsItsResultAndSaved() {
        show(state())

        composeRule.textField("Số dư gốc").performClick()
        composeRule.pressAmountKeys("5", "000", "000", "cộng", "2", "000", "000")
        composeRule.onNodeWithText("Tiếp tục").performClick()

        assertEquals(listOf("amount:7000000", "save"), calls.filter { it.startsWith("amount:7") || it == "save" })
        composeRule.textField("7.000.000").assertExists()
    }

    @Test
    fun aDivisionByZeroStopsTheSave() {
        show(state())

        composeRule.textField("Số dư gốc").performClick()
        composeRule.pressAmountKeys("1", "000", "chia", "0")
        composeRule.onNodeWithText("Tiếp tục").performClick()

        assertEquals(false, "save" in calls)
        composeRule.onNodeWithText("Không chia được cho 0.").assertExists()
    }

    @Test
    fun backWithTheKeypadOpenOnlyClosesTheKeypad() {
        show(state())
        composeRule.textField("Số dư gốc").performClick()
        composeRule.amountKey("Xong").assertIsDisplayed()

        pressBack()

        composeRule.amountKey("Xong").assertDoesNotExist()
        assertEquals(false, "back" in calls)
    }

    @Test
    fun theDetailsAreTheSecondOfFourStepsWithContinuePinnedBelow() {
        show(state())

        text("Bước 2/4").assertIsDisplayed()
        text("Thông tin tài sản").assertIsDisplayed()
        text("Tiếp tục").assertIsDisplayed()
        text("Lưu").assertDoesNotExist()
        composeRule.onNodeWithContentDescription("Quay lại").performClick()
        assertEquals(listOf("back"), calls)
    }

    @Test
    fun theEditFormHasNoStepLine() {
        show(state().copy(isEdit = true))

        text("Sửa tài sản").assertIsDisplayed()
        text("Lưu").assertIsDisplayed()
        text("Bước 2/4").assertDoesNotExist()
        text("Tiếp tục").assertDoesNotExist()
    }
}
