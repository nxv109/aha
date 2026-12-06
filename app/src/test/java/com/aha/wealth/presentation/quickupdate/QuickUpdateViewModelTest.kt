package com.aha.wealth.presentation.quickupdate

import com.aha.wealth.domain.asset.AssetStatus
import com.aha.wealth.domain.asset.InMemoryAssetRepository
import com.aha.wealth.domain.asset.fixedAssetClock
import com.aha.wealth.domain.asset.testPlatform
import com.aha.wealth.domain.asset.testToday
import com.aha.wealth.domain.asset.testZone
import com.aha.wealth.domain.platform.InMemoryPlatformRepository
import com.aha.wealth.domain.quickupdate.ObserveQuickUpdateRowsUseCase
import com.aha.wealth.domain.quickupdate.QuickUpdateRow
import com.aha.wealth.domain.quickupdate.RowEntry
import com.aha.wealth.domain.quickupdate.depositRow
import com.aha.wealth.domain.quickupdate.stockRow
import com.aha.wealth.testing.MainDispatcherRule
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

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
}
