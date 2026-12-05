package com.aha.wealth.presentation.platform.detail

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.aha.wealth.core.designsystem.AhaSpace
import com.aha.wealth.core.designsystem.AhaTheme
import com.aha.wealth.domain.platform.Platform
import com.aha.wealth.domain.platform.PlatformDetail
import com.aha.wealth.domain.platform.PlatformHoldings
import com.aha.wealth.domain.platform.PlatformListItem
import com.aha.wealth.domain.platform.PlatformStatus
import com.aha.wealth.domain.platform.PlatformType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "w411dp-h891dp-xxhdpi")
class PlatformDetailScreenTest {
    @get:Rule
    val composeRule = createComposeRule()

    private val calls = mutableListOf<String>()

    private fun loaded(
        note: String? = null,
        status: PlatformStatus = PlatformStatus.ACTIVE,
        canDelete: Boolean = true,
    ) = PlatformDetailUiState.Loaded(
        PlatformDetail(
            PlatformListItem(
                Platform("m", "Ví MoMo", PlatformType.E_WALLET, note, status, null, 1L, 1L),
                PlatformHoldings.NONE,
            ),
            activeAssetCount = 0,
            canDelete = canDelete,
        ),
    )

    private fun show(
        state: PlatformDetailUiState,
        dialog: PlatformDetailDialog? = null,
    ) {
        composeRule.setContent {
            AhaTheme {
                PlatformDetailScreen(
                    state = state,
                    dialog = dialog,
                    actions =
                        PlatformDetailActions(
                            onBack = { calls += "back" },
                            onEdit = { calls += "edit:$it" },
                            onArchive = { calls += "archive" },
                            onRestore = { calls += "restore" },
                            onDelete = { calls += "delete" },
                            onConfirmArchive = { calls += "confirmArchive" },
                            onConfirmDelete = { calls += "confirmDelete" },
                            onDismissDialog = { calls += "dismiss" },
                        ),
                )
            }
        }
    }

    private fun openMenu() = composeRule.onNodeWithContentDescription("Thêm lựa chọn").performClick()

    @Test
    fun showsNameTypeNoteTotalAndNoAssets() {
        show(loaded(note = "Ví phụ"))

        composeRule.onNodeWithText("Ví MoMo").assertIsDisplayed()
        composeRule.onNodeWithText("Ví điện tử").assertIsDisplayed()
        composeRule.onNodeWithText("Ví phụ").assertIsDisplayed()
        composeRule.onNodeWithText("Tổng giá trị").assertIsDisplayed()
        composeRule.onNodeWithText("0 ₫").assertIsDisplayed()
        composeRule.onNodeWithText("Chưa có tài sản").assertIsDisplayed()
    }

    @Test
    fun withoutANoteNothingIsShownForIt() {
        show(loaded())

        composeRule.onNodeWithText("Ví phụ").assertDoesNotExist()
        composeRule.onNodeWithText("Ví điện tử").assertIsDisplayed()
    }

    @Test
    fun menuOffersEditForThisPlatform() {
        show(loaded())

        openMenu()
        composeRule.onNodeWithText("Sửa").performClick()

        assertEquals(listOf("edit:m"), calls)
    }

    @Test
    fun activePlatformMenuOffersArchiveAndDeleteButNotRestore() {
        show(loaded())

        openMenu()
        composeRule.onNodeWithText("Khôi phục").assertDoesNotExist()
        composeRule.onNodeWithText("Xoá").assertIsDisplayed()
        composeRule.onNodeWithText("Lưu trữ").performClick()

        assertEquals(listOf("archive"), calls)
        composeRule.onNodeWithText("Đã lưu trữ").assertDoesNotExist()
    }

    @Test
    fun archivedPlatformShowsTheBannerAndOffersRestore() {
        show(loaded(status = PlatformStatus.ARCHIVED))

        composeRule.onNodeWithText("Đã lưu trữ").assertIsDisplayed()
        openMenu()
        composeRule.onNodeWithText("Lưu trữ").assertDoesNotExist()
        composeRule.onNodeWithText("Khôi phục").performClick()

        assertEquals(listOf("restore"), calls)
    }

    @Test
    fun archivedBannerKeepsItsDistanceFromTheTypeRow() {
        show(loaded(status = PlatformStatus.ARCHIVED))

        val banner = composeRule.onNodeWithText("Đã lưu trữ").getUnclippedBoundsInRoot()
        val typeRow = composeRule.onNodeWithText("Ví điện tử").getUnclippedBoundsInRoot()

        assertTrue("gap ${typeRow.top - banner.bottom}", typeRow.top - banner.bottom >= AhaSpace.md)
    }

    @Test
    fun deleteIsOfferedOnlyWhenAllowed() {
        show(loaded(canDelete = false))

        openMenu()

        composeRule.onNodeWithText("Sửa").assertIsDisplayed()
        composeRule.onNodeWithText("Xoá").assertDoesNotExist()
    }

    @Test
    fun menuDeleteAsksToDelete() {
        show(loaded())

        openMenu()
        composeRule.onNodeWithText("Xoá").performClick()

        assertEquals(listOf("delete"), calls)
    }

    @Test
    fun archiveConfirmationNamesThePlatformAndExplainsHistoryStays() {
        show(loaded(), PlatformDetailDialog.ConfirmArchive)

        composeRule.onNodeWithText("Lưu trữ «Ví MoMo»?").assertIsDisplayed()
        composeRule.onNodeWithText("Nền tảng sẽ ẩn khỏi danh sách, lịch sử vẫn giữ nguyên.").assertIsDisplayed()
        composeRule.onNodeWithText("Huỷ").performClick()
        composeRule.onNodeWithText("Lưu trữ").performClick()

        assertEquals(listOf("dismiss", "confirmArchive"), calls)
    }

    @Test
    fun deleteConfirmationSaysItIsPermanent() {
        show(loaded(), PlatformDetailDialog.ConfirmDelete)

        composeRule.onNodeWithText("Xoá vĩnh viễn «Ví MoMo»?").assertIsDisplayed()
        composeRule.onNodeWithText("Xoá").performClick()

        assertEquals(listOf("confirmDelete"), calls)
    }

    @Test
    fun blockedArchiveSaysHowManyAssetsAreStillTracked() {
        show(loaded(), PlatformDetailDialog.ArchiveBlocked(3))

        composeRule.onNodeWithText("Còn 3 tài sản đang theo dõi. Hãy ngừng theo dõi chúng trước.").assertIsDisplayed()
        composeRule.onNodeWithText("Đã hiểu").performClick()

        assertEquals(listOf("dismiss"), calls)
    }

    @Test
    fun backArrowLeaves() {
        show(loaded())

        composeRule.onNodeWithContentDescription("Quay lại").performClick()

        assertEquals(listOf("back"), calls)
    }

    @Test
    fun missingPlatformSaysSo() {
        show(PlatformDetailUiState.Missing)

        composeRule.onNodeWithText("Không tìm thấy nền tảng này").assertIsDisplayed()
    }
}
