package com.aha.wealth.domain.backup

import java.io.IOException
import java.io.OutputStream

/** The only door from the backup use cases to the file system the user picked. Implemented over SAF on Android. */
interface BackupStorage {
    /** Opens [destination], gives [block] its stream, then closes it. Throws [IOException] when it cannot be written. */
    fun write(
        destination: BackupDestination,
        block: (OutputStream) -> Unit,
    )

    /** The file the user picked to restore from, readable as many times as needed. */
    fun source(destination: BackupDestination): BackupSource

    /** The name the user gave the file in the picker, or null when the provider does not tell. */
    fun displayName(destination: BackupDestination): String?
}
