package com.aha.wealth.presentation

import com.aha.wealth.domain.backup.InMemoryBackupSettings
import com.aha.wealth.domain.backup.RestoreNotice
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/** S0 of F-017: the result of a restore or an undo is told once, after the restart. */
class RestoreNoticeViewModelTest {
    private val settings = InMemoryBackupSettings()

    @Test
    fun withNothingToTellThereIsNoNotice() {
        assertNull(RestoreNoticeViewModel(settings).notice.value)
    }

    @Test
    fun aRestoreIsToldWithTheFileName() {
        settings.restoreNotice = RestoreNotice.Restored("aha-backup-2026-11-20.aha")

        val viewModel = RestoreNoticeViewModel(settings)

        assertEquals(RestoreNotice.Restored("aha-backup-2026-11-20.aha"), viewModel.notice.value)
    }

    @Test
    fun anUndoIsToldToo() {
        settings.restoreNotice = RestoreNotice.Undone

        assertEquals(RestoreNotice.Undone, RestoreNoticeViewModel(settings).notice.value)
    }

    @Test
    fun onceShownItIsForgottenAndDoesNotComeBackOnTheNextStart() {
        settings.restoreNotice = RestoreNotice.Undone
        val viewModel = RestoreNoticeViewModel(settings)

        viewModel.onShown()

        assertNull(viewModel.notice.value)
        assertNull(settings.restoreNotice)
        assertNull(RestoreNoticeViewModel(settings).notice.value)
    }
}
