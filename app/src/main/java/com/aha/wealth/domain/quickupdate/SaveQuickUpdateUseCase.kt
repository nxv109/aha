package com.aha.wealth.domain.quickupdate

import com.aha.wealth.core.common.Clock
import com.aha.wealth.core.common.IdGenerator
import com.aha.wealth.domain.asset.AssetRepository
import com.aha.wealth.domain.asset.AssetStatus
import com.aha.wealth.domain.asset.Valuation
import com.aha.wealth.domain.asset.ValuationSource
import com.aha.wealth.domain.asset.toValuation
import kotlinx.coroutines.flow.first
import java.math.BigDecimal
import java.time.Instant
import java.time.ZoneId
import javax.inject.Inject

/** U9, U10, U12: checks the draft, writes one quick update and its valuations, and sums the totals. */
class SaveQuickUpdateUseCase @Inject constructor(
    private val assets: AssetRepository,
    private val quickUpdates: QuickUpdateRepository,
    private val idGenerator: IdGenerator,
    private val clock: Clock,
    private val zoneId: ZoneId,
) {
    suspend operator fun invoke(draft: QuickUpdateDraft): QuickUpdateResult {
        val now = clock.nowMillis()
        val today = Instant.ofEpochMilli(now).atZone(zoneId).toLocalDate()
        val rows = trackedRows()
        val worked = rows.map { it to draft.entryOf(it) }.filter { (_, entry) -> entry != RowEntry.Untouched }

        val errors =
            worked
                .mapNotNull { (row, entry) ->
                    (entry as? RowEntry.Edited)
                        ?.let { QuickUpdateRules.errors(row, it, draft.date, today) }
                        ?.takeIf { it.isNotEmpty() }
                        ?.let { row.asset.id to it }
                }.toMap()
        if (errors.isNotEmpty()) return QuickUpdateResult.Invalid(errors)
        if (worked.isEmpty()) return QuickUpdateResult.NothingToSave

        val quickUpdate =
            QuickUpdate(
                id = idGenerator.newId(),
                valuationDate = draft.date,
                savedAt = now,
                editedCount = worked.count { (_, entry) -> entry is RowEntry.Edited },
                unchangedCount = worked.count { (_, entry) -> entry == RowEntry.Unchanged },
            )
        val valuations =
            worked.map { (row, entry) ->
                valuationOf(row, entry, draft, now).copy(quickUpdateId = quickUpdate.id)
            }
        // V2: a row that is not locked has a valuation on the update date only when that one is its newest.
        val replacedIds = worked.map { (row, _) -> row.current }.filter { it.valuationDate == draft.date }.map { it.id }

        val totalBefore = rows.total()
        quickUpdates.save(quickUpdate, valuations, replacedIds)
        return QuickUpdateResult.Saved(
            QuickUpdateSummary(
                date = draft.date,
                editedCount = quickUpdate.editedCount,
                unchangedCount = quickUpdate.unchangedCount,
                totalBefore = totalBefore,
                totalAfter = trackedRows().total(),
            ),
        )
    }

    private suspend fun trackedRows(): List<QuickUpdateRow> =
        assets
            .observeAll()
            .first()
            .filter { it.asset.status == AssetStatus.TRACKED }
            .map { QuickUpdateRow(it.asset, it.current) }

    private fun List<QuickUpdateRow>.total(): BigDecimal = sumOf { it.current.value }

    /** U10: an edited row saves its numbers; an unchanged row copies the current quantity, price and value. */
    private fun valuationOf(
        row: QuickUpdateRow,
        entry: RowEntry,
        draft: QuickUpdateDraft,
        now: Long,
    ): Valuation =
        when (entry) {
            is RowEntry.Edited -> {
                QuickUpdateRules.input(row, entry, draft.date).toValuation(row.asset, idGenerator.newId(), now)
            }

            else -> {
                row.current.copy(
                    id = idGenerator.newId(),
                    valuationDate = draft.date,
                    source = ValuationSource.MANUAL,
                    createdAt = now,
                )
            }
        }
}
