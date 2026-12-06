package com.aha.wealth.presentation.quickupdate

import com.aha.wealth.domain.asset.AssetStatus
import com.aha.wealth.domain.asset.InMemoryAssetRepository
import com.aha.wealth.domain.asset.fixedAssetClock
import com.aha.wealth.domain.asset.testPlatform
import com.aha.wealth.domain.asset.testToday
import com.aha.wealth.domain.asset.testZone
import com.aha.wealth.domain.platform.InMemoryPlatformRepository
import com.aha.wealth.domain.quickupdate.ObserveQuickUpdateRowsUseCase
import com.aha.wealth.domain.quickupdate.Progress
import com.aha.wealth.domain.quickupdate.QuickUpdateRow
import com.aha.wealth.domain.quickupdate.RowChange
import com.aha.wealth.domain.quickupdate.RowEntry
import com.aha.wealth.domain.quickupdate.depositRow
import com.aha.wealth.domain.quickupdate.stockRow
import com.aha.wealth.testing.MainDispatcherRule
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import java.math.BigDecimal

/** F-005 S8: what the quick update screen shows. */
class QuickUpdateViewModelTest {
    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val platforms =
        InMemoryPlatformRepository(listOf(testPlatform("vcb", "Vietcombank"), testPlatform("tcbs", "TCBS")))

    private fun viewModel(vararg rows: QuickUpdateRow): QuickUpdateViewModel {
        val assets = InMemoryAssetRepository(rows.map { it.asset }, rows.map { it.current })
        return QuickUpdateViewModel(ObserveQuickUpdateRowsUseCase(assets, platforms), fixedAssetClock, testZone)
    }

    private suspend fun QuickUpdateViewModel.loaded() = uiState.first { it != QuickUpdateUiState.Loading }

    @Test
    fun withoutATrackedAssetTheScreenIsEmpty() =
        runTest {
            val stopped = depositRow("old")

            val state = viewModel(stopped.copy(asset = stopped.asset.copy(status = AssetStatus.STOPPED))).loaded()

            assertEquals(QuickUpdateUiState.Empty, state)
        }

    @Test
    fun theRowsComeByPlatformOnTodayWithNewerOnesLocked() =
        runTest {
            val newer = depositRow("new", platformId = "vcb", date = testToday.plusDays(1), value = "1")
            val sav = depositRow("sav", platformId = "vcb", value = "200000000")
            val fpt = stockRow("fpt", platformId = "tcbs")

            val state = viewModel(newer, sav, fpt).loaded() as QuickUpdateUiState.Editing

            assertEquals(testToday, state.date)
            assertEquals(listOf("Vietcombank", "TCBS"), state.cards.map { it.name })
            assertEquals(
                listOf(
                    QuickUpdateRowState(sav, RowEntry.Untouched, locked = false),
                    QuickUpdateRowState(newer, RowEntry.Untouched, locked = true),
                ),
                state.cards[0].rows,
            )
        }

    private suspend fun QuickUpdateViewModel.editing() = loaded() as QuickUpdateUiState.Editing

    private fun QuickUpdateUiState.Editing.row(assetId: String) =
        cards.flatMap { it.rows }.single { it.row.asset.id == assetId }

    @Test
    fun typedNumbersKeepOnlyDigitsAndShowTheChangeAndTheNewValue() =
        runTest {
            val viewModel = viewModel(depositRow("sav", platformId = "vcb"), stockRow("fpt", platformId = "tcbs"))
            viewModel.loaded()

            viewModel.onAmountChange("sav", "201.000.000")
            viewModel.onPriceChange("fpt", "90.000")
            viewModel.onQuantityChange("fpt", "1.5")

            val state = viewModel.editing()
            val sav = state.row("sav")
            assertEquals(RowEntry.Edited("201000000"), sav.entry)
            assertEquals(RowChange(BigDecimal("1000000"), BigDecimal("0.5"), false), sav.change)
            val fpt = state.row("fpt")
            assertEquals(RowEntry.Edited("1,5", "90000"), fpt.entry)
            assertEquals(BigDecimal("135000"), fpt.newValue)
            assertEquals(Progress(2, 2), state.progress)
            assertEquals(Progress(1, 1), state.cards.single { it.platformId == "vcb" }.progress)
        }

    @Test
    fun unchangedAndTheRestUnchangedFillTheCounterAndHideTheRestButton() =
        runTest {
            val viewModel =
                viewModel(
                    depositRow("a", platformId = "vcb"),
                    depositRow("b", platformId = "vcb"),
                    depositRow("locked", platformId = "vcb", date = testToday.plusDays(1)),
                )
            assertEquals(true, viewModel.editing().canMarkRest)

            viewModel.onToggleUnchanged("a")
            assertEquals(RowEntry.Unchanged, viewModel.editing().row("a").entry)
            assertEquals(Progress(1, 2), viewModel.editing().progress)

            viewModel.onMarkRestUnchanged()
            val state = viewModel.editing()
            assertEquals(Progress(2, 2), state.progress)
            assertEquals(false, state.canMarkRest)
            assertEquals(RowEntry.Untouched, state.row("locked").entry)

            viewModel.onToggleUnchanged("a")
            assertEquals(RowEntry.Untouched, viewModel.editing().row("a").entry)
        }
}
