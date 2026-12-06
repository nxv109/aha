package com.aha.wealth.presentation.quickupdate

import androidx.lifecycle.SavedStateHandle
import com.aha.wealth.domain.quickupdate.QuickUpdateDraft
import com.aha.wealth.domain.quickupdate.RowEntry
import java.time.LocalDate

/**
 * Keeps the S8 draft in a [SavedStateHandle] with types it takes as they are: the date as an epoch
 * day and each touched row as one string, so the numbers survive the process being stopped.
 */
internal object QuickUpdateDraftCodec {
    const val KEY_DATE = "quickUpdate.date"
    const val KEY_ROWS = "quickUpdate.rows"

    private const val SEPARATOR = '\u001F'
    private const val PARTS = 4
    private const val EDITED = "E"
    private const val UNCHANGED = "U"

    /** One string per touched row: id, state, then the two typed numbers. */
    fun encode(draft: QuickUpdateDraft): ArrayList<String> =
        draft.entries.mapNotNullTo(ArrayList()) { (assetId, entry) ->
            when (entry) {
                is RowEntry.Edited -> listOf(assetId, EDITED, entry.first, entry.second)
                RowEntry.Unchanged -> listOf(assetId, UNCHANGED, "", "")
                RowEntry.Untouched -> null
            }?.joinToString(SEPARATOR.toString())
        }

    fun decode(
        epochDay: Long,
        rows: List<String>,
    ): QuickUpdateDraft =
        QuickUpdateDraft(
            date = LocalDate.ofEpochDay(epochDay),
            entries =
                rows
                    .mapNotNull { row ->
                        val parts = row.split(SEPARATOR)
                        if (parts.size != PARTS) return@mapNotNull null
                        val (assetId, state, first, second) = parts
                        when (state) {
                            EDITED -> assetId to RowEntry.Edited(first, second)
                            UNCHANGED -> assetId to RowEntry.Unchanged
                            else -> null
                        }
                    }.toMap(),
        )

    fun save(
        handle: SavedStateHandle,
        draft: QuickUpdateDraft,
    ) {
        handle[KEY_DATE] = draft.date.toEpochDay()
        handle[KEY_ROWS] = encode(draft)
    }

    fun restore(handle: SavedStateHandle): QuickUpdateDraft? {
        val epochDay = handle.get<Long>(KEY_DATE) ?: return null
        return decode(epochDay, handle.get<ArrayList<String>>(KEY_ROWS).orEmpty())
    }

    /** The owner left on purpose (discarded or saved): nothing is brought back. */
    fun clear(handle: SavedStateHandle) {
        handle.remove<Long>(KEY_DATE)
        handle.remove<ArrayList<String>>(KEY_ROWS)
    }
}
