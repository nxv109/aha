package com.aha.wealth.domain.quickupdate

import com.aha.wealth.domain.asset.AssetError
import com.aha.wealth.domain.asset.AssetStatus
import com.aha.wealth.domain.asset.InMemoryAssetRepository
import com.aha.wealth.domain.asset.Valuation
import com.aha.wealth.domain.asset.ValuationSource
import com.aha.wealth.domain.asset.fixedAssetClock
import com.aha.wealth.domain.asset.sequentialIds
import com.aha.wealth.domain.asset.testNow
import com.aha.wealth.domain.asset.testToday
import com.aha.wealth.domain.asset.testZone
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.math.BigDecimal

/** F-005 U9, U10, U12: saving one quick update. */
class QuickUpdateUseCaseTest {
    private lateinit var assets: InMemoryAssetRepository
    private lateinit var quickUpdates: InMemoryQuickUpdateRepository

    private fun saveUseCase(
        rows: List<QuickUpdateRow>,
        extraValuations: List<Valuation> = emptyList(),
    ): SaveQuickUpdateUseCase {
        assets = InMemoryAssetRepository(rows.map { it.asset }, rows.map { it.current } + extraValuations)
        quickUpdates = InMemoryQuickUpdateRepository(assets)
        return SaveQuickUpdateUseCase(assets, quickUpdates, sequentialIds(), fixedAssetClock, testZone)
    }

    private fun valuationsOf(assetId: String) = assets.valuations.filter { it.assetId == assetId }

    @Test
    fun editedAndUnchangedRowsGetOneValuationEachLinkedToOneQuickUpdate() =
        runTest {
            val edited = depositRow("sav")
            val unchanged = stockRow("fpt")
            val untouched = depositRow("idle")
            val save = saveUseCase(listOf(edited, unchanged, untouched))
            val draft = QuickUpdateDraft(testToday).type(edited, "201000000").toggleUnchanged(unchanged)

            val result = save(draft)

            val quickUpdate = quickUpdates.saved.single()
            assertEquals(testToday, quickUpdate.valuationDate)
            assertEquals(testNow, quickUpdate.savedAt)
            assertEquals(1, quickUpdate.editedCount)
            assertEquals(1, quickUpdate.unchangedCount)
            val written = assets.valuations.filter { it.quickUpdateId == quickUpdate.id }
            assertEquals(listOf("sav", "fpt"), written.map { it.assetId })
            assertTrue(written.all { it.valuationDate == testToday && it.source == ValuationSource.MANUAL })
            assertEquals(BigDecimal("201000000"), written[0].value)
            val copied = written[1]
            assertEquals(
                Triple(unchanged.current.quantity, unchanged.current.unitPrice, unchanged.current.value),
                Triple(copied.quantity, copied.unitPrice, copied.value),
            )
            assertEquals(listOf(untouched.current), valuationsOf("idle"))
            assertEquals(1, (result as QuickUpdateResult.Saved).summary.editedCount)
            assertEquals(2, result.summary.savedCount)
        }

    @Test
    fun aValuationOfTheUpdateDateIsReplacedAndOlderOnesAreKept() =
        runTest {
            val row = depositRow("sav", date = testToday)
            val older = row.current.copy(id = "older", valuationDate = testToday.minusDays(40))
            val save = saveUseCase(listOf(row), listOf(older))

            save(QuickUpdateDraft(testToday).type(row, "201000000"))

            val kept = valuationsOf("sav").sortedBy { it.valuationDate }
            assertEquals(listOf(older.valuationDate, testToday), kept.map { it.valuationDate })
            assertEquals(listOf(older.value, BigDecimal("201000000")), kept.map { it.value })
        }

    @Test
    fun anEarlierUpdateDateIsTheDateOfTheNewValuations() =
        runTest {
            val row = depositRow("sav")
            val save = saveUseCase(listOf(row))
            val yesterday = testToday.minusDays(1)

            save(QuickUpdateDraft(yesterday).type(row, "1"))

            assertEquals(yesterday, valuationsOf("sav").single { it.id != row.current.id }.valuationDate)
        }

    @Test
    fun theTotalsAreTakenOverEveryTrackedAssetBeforeAndAfterSaving() =
        runTest {
            val replaced = depositRow("sav", date = testToday)
            val untouched = stockRow("fpt")
            val stoppedRow = depositRow("old", value = "999")
            val stopped = stoppedRow.copy(asset = stoppedRow.asset.copy(status = AssetStatus.STOPPED))
            val save = saveUseCase(listOf(replaced, untouched, stopped))

            val result = save(QuickUpdateDraft(testToday).type(replaced, "201000000"))

            val summary = (result as QuickUpdateResult.Saved).summary
            assertEquals(QuickUpdateSummary(testToday, 1, 0, BigDecimal("285000000"), BigDecimal("286000000")), summary)
            assertEquals(BigDecimal("1000000"), summary.change)
            assertEquals(BigDecimal("0.4"), summary.changePercent)
        }

    @Test
    fun aRowWithWrongNumbersStopsTheWholeSave() =
        runTest {
            val good = depositRow("sav")
            val bad = stockRow("fpt")
            val save = saveUseCase(listOf(good, bad))
            val before = assets.valuations

            val result = save(QuickUpdateDraft(testToday).type(good, "1").type(bad, "", "0"))

            assertEquals(QuickUpdateResult.Invalid(mapOf("fpt" to setOf(AssetError.PriceInvalid))), result)
            assertEquals(before, assets.valuations)
            assertTrue(quickUpdates.saved.isEmpty())
        }

    @Test
    fun nothingIsSavedWhenNoRowIsEditedOrUnchangedAndALockedRowWritesNothing() =
        runTest {
            val locked = depositRow("new", date = testToday)
            val save = saveUseCase(listOf(locked, depositRow("sav")))
            val yesterday = testToday.minusDays(1)

            assertEquals(QuickUpdateResult.NothingToSave, save(QuickUpdateDraft(testToday)))
            assertEquals(
                QuickUpdateResult.NothingToSave,
                save(QuickUpdateDraft(yesterday, mapOf("new" to RowEntry.Edited("5")))),
            )
            assertEquals(2, assets.valuations.size)
            assertTrue(quickUpdates.saved.isEmpty())
        }
}
