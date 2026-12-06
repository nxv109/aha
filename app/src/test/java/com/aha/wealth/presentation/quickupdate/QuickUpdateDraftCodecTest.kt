package com.aha.wealth.presentation.quickupdate

import androidx.lifecycle.SavedStateHandle
import com.aha.wealth.domain.asset.testToday
import com.aha.wealth.domain.quickupdate.QuickUpdateDraft
import com.aha.wealth.domain.quickupdate.RowEntry
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Test

/** F-005 S8: the draft survives the process being stopped. */
class QuickUpdateDraftCodecTest {
    private val draft =
        QuickUpdateDraft(
            testToday.minusDays(3),
            mapOf(
                "sav" to RowEntry.Edited("201000000"),
                "fpt" to RowEntry.Edited("", "90000"),
                "sjc" to RowEntry.Edited("1,5", ""),
                "vcb-wallet" to RowEntry.Unchanged,
            ),
        )

    @Test
    fun theDateTheStatesAndTheNumbersComeBackAsTheyWere() {
        val rows = QuickUpdateDraftCodec.encode(draft)

        assertEquals(draft, QuickUpdateDraftCodec.decode(draft.date.toEpochDay(), rows))
    }

    @Test
    fun aHandleKeepsTheDraftUntilItIsCleared() {
        val handle = SavedStateHandle()
        assertNull(QuickUpdateDraftCodec.restore(handle))

        QuickUpdateDraftCodec.save(handle, draft)
        assertEquals(draft, QuickUpdateDraftCodec.restore(handle))

        QuickUpdateDraftCodec.clear(handle)
        assertNull(QuickUpdateDraftCodec.restore(handle))
        assertFalse(handle.contains(QuickUpdateDraftCodec.KEY_ROWS))
    }

    @Test
    fun aRowThatCannotBeReadIsLeftOut() {
        val rows = arrayListOf("broken", "sav\u001FE\u001F5\u001F")

        assertEquals(
            QuickUpdateDraft(testToday, mapOf("sav" to RowEntry.Edited("5"))),
            QuickUpdateDraftCodec.decode(testToday.toEpochDay(), rows),
        )
    }
}
