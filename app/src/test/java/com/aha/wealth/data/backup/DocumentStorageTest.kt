package com.aha.wealth.data.backup

import android.content.Context
import android.net.Uri
import androidx.test.core.app.ApplicationProvider
import com.aha.wealth.domain.backup.BackupDestination
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import java.io.File
import java.io.IOException

@RunWith(RobolectricTestRunner::class)
class DocumentStorageTest {
    private val context = ApplicationProvider.getApplicationContext<Context>()
    private val storage = DocumentStorage(context)
    private val file = File(context.cacheDir, "picked.aha")

    private fun destination(f: File = file) = BackupDestination(Uri.fromFile(f).toString())

    @Test
    fun writesWhatTheBlockProducesAndReplacesOlderContent() {
        file.writeText("older and longer content")

        storage.write(destination()) { it.write(byteArrayOf(1, 2, 3)) }

        assertEquals(listOf<Byte>(1, 2, 3), file.readBytes().toList())
    }

    @Test
    fun aBlockThatFailsPropagatesTheErrorAndRemovesNothingItCannotRemove() {
        try {
            storage.write(destination()) { throw IOException("disk full") }
            fail("expected IOException")
        } catch (expected: IOException) {
            assertEquals("disk full", expected.message)
        }
    }

    @Test
    fun aDestinationThatCannotBeOpenedIsAnIoError() {
        val missing = File(context.cacheDir, "no-dir/x.aha")

        try {
            storage.write(destination(missing)) {}
            fail("expected IOException")
        } catch (expected: IOException) {
            assertTrue(!missing.exists())
        }
    }

    @Test
    fun theDisplayNameOfAFileUriIsItsLastSegment() {
        assertEquals("picked.aha", storage.displayName(destination()))
    }
}
