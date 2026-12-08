package com.aha.wealth.domain.backup

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** B11 of F-017: only the newest five `aha-auto-*` files stay, and nothing else is ever on the delete list. */
class BackupRetentionTest {
    private fun auto(day: Int) = "aha-auto-2026-12-%02d-0300.aha".format(day)

    @Test
    fun sevenAutomaticBackupsLeaveTheTwoOldestToDelete() {
        val names = (1..7).map(::auto)

        assertEquals(listOf(auto(1), auto(2)), BackupRetention.toDelete(names))
    }

    @Test
    fun theOrderTheProviderListsThemInDoesNotMatter() {
        val names = listOf(auto(5), auto(1), auto(7), auto(3), auto(2), auto(6), auto(4))

        assertEquals(listOf(auto(1), auto(2)), BackupRetention.toDelete(names))
    }

    @Test
    fun fiveOrFewerAreAllKept() {
        assertEquals(emptyList<String>(), BackupRetention.toDelete((1..5).map(::auto)))
        assertEquals(emptyList<String>(), BackupRetention.toDelete(emptyList()))
    }

    @Test
    fun otherFilesAreNeverDeletedAndDoNotCountTowardsTheFive() {
        val others = listOf("ghi-chu.txt", "aha-backup-2026-01-01.aha", "aha-auto-notes.aha", "aha-auto-2026-12-01.aha")
        val names = others + (1..6).map(::auto)

        val doomed = BackupRetention.toDelete(names)

        assertEquals(listOf(auto(1)), doomed)
        assertTrue(doomed.none { it in others })
    }

    @Test
    fun aCopyTheProviderRenamedIsNotAnAutomaticBackup() {
        assertFalse(BackupRetention.isAutoBackup("aha-auto-2026-12-01-0300 (1).aha"))
        assertFalse(BackupRetention.isAutoBackup("aha-auto-2026-12-01-0300.aha.bak"))
        assertTrue(BackupRetention.isAutoBackup("aha-auto-2026-12-01-0300.aha"))
    }

    @Test
    fun twoRunsOnTheSameDayKeepTheLaterOne() {
        val names =
            (1..5).map(::auto) + listOf("aha-auto-2026-12-05-0900.aha", "aha-auto-2026-12-05-1800.aha")

        assertEquals(listOf(auto(1), auto(2)), BackupRetention.toDelete(names))
    }
}
