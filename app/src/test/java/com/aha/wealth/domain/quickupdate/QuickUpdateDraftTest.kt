package com.aha.wealth.domain.quickupdate

import com.aha.wealth.domain.asset.testToday
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** F-005 U3, U4, U7, U8 and the n/N counters. */
class QuickUpdateDraftTest {
    private val draft = QuickUpdateDraft(testToday)

    @Test
    fun aRowIsLockedOnlyWhenItsNewestValuationIsAfterTheUpdateDate() {
        assertTrue(depositRow("a", date = testToday.plusDays(1)).isLocked(testToday))
        assertFalse(depositRow("a", date = testToday).isLocked(testToday))
        assertFalse(depositRow("a", date = testToday.minusDays(1)).isLocked(testToday))
    }

    @Test
    fun typingMakesARowEditedAndClearingEveryFieldMakesItUntouchedAgain() {
        val row = stockRow("fpt")

        val typed = draft.type(row, "", "90000")
        assertEquals(RowEntry.Edited("", "90000"), typed.entryOf(row))

        assertEquals(RowEntry.Untouched, typed.type(row, "", "").entryOf(row))
        assertEquals(RowEntry.Untouched, draft.entryOf(row))
    }

    @Test
    fun unchangedDropsTheNumbersASecondTapUnmarksAndTypingMakesItEdited() {
        val row = depositRow("a")

        val unchanged = draft.type(row, "201000000").toggleUnchanged(row)
        assertEquals(RowEntry.Unchanged, unchanged.entryOf(row))

        assertEquals(RowEntry.Untouched, unchanged.toggleUnchanged(row).entryOf(row))
        assertEquals(RowEntry.Edited("5"), unchanged.type(row, "5").entryOf(row))
    }

    @Test
    fun theRestUnchangedMarksOnlyUntouchedRowsThatAreNotLocked() {
        val edited = depositRow("edited")
        val untouched = depositRow("untouched")
        val locked = depositRow("locked", date = testToday.plusDays(1))
        val rows = listOf(edited, untouched, locked)

        val marked = draft.type(edited, "1").markRestUnchanged(rows)

        assertEquals(RowEntry.Edited("1"), marked.entryOf(edited))
        assertEquals(RowEntry.Unchanged, marked.entryOf(untouched))
        assertEquals(RowEntry.Untouched, marked.entryOf(locked))
    }

    @Test
    fun aLockedRowTakesNoNumbersAndNoUnchangedMark() {
        val locked = depositRow("locked", date = testToday.plusDays(1))

        assertEquals(RowEntry.Untouched, draft.type(locked, "1").entryOf(locked))
        assertEquals(RowEntry.Untouched, draft.toggleUnchanged(locked).entryOf(locked))
    }

    @Test
    fun anEarlierDateLocksNewerRowsAndDropsWhatWasTypedInThem() {
        val recent = depositRow("recent", date = testToday.minusDays(2))
        val old = depositRow("old", date = testToday.minusDays(30))
        val rows = listOf(recent, old)
        val typed = draft.type(recent, "1").type(old, "2")

        val earlier = typed.withDate(testToday.minusDays(5), rows)

        assertEquals(testToday.minusDays(5), earlier.date)
        assertTrue(recent.isLocked(earlier.date))
        assertEquals(RowEntry.Untouched, earlier.entryOf(recent))
        assertEquals(RowEntry.Edited("2"), earlier.entryOf(old))
        // Going back to today does not bring the dropped numbers back.
        assertEquals(RowEntry.Untouched, earlier.withDate(testToday, rows).entryOf(recent))
    }

    @Test
    fun theCounterCountsEditedAndUnchangedRowsOutOfTheRowsThatAreNotLocked() {
        val vcb = depositRow("a", platformId = "vcb")
        val vcbLocked = depositRow("b", platformId = "vcb", date = testToday.plusDays(1))
        val tcbs = stockRow("fpt", platformId = "tcbs")
        val tcbsUntouched = stockRow("vnm", platformId = "tcbs")
        val rows = listOf(vcb, vcbLocked, tcbs, tcbsUntouched)

        val worked = draft.type(vcb, "1").toggleUnchanged(tcbs)

        assertEquals(Progress(0, 3), draft.progress(rows))
        assertEquals(Progress(2, 3), worked.progress(rows))
        assertEquals(Progress(1, 1), worked.progress(rows.filter { it.asset.platformId == "vcb" }))
        assertEquals(Progress(1, 2), worked.progress(rows.filter { it.asset.platformId == "tcbs" }))
    }
}
