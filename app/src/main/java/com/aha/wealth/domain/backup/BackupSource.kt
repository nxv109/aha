package com.aha.wealth.domain.backup

import java.io.InputStream

/** A backup file the user picked, readable as many times as needed. Implemented over SAF on Android. */
fun interface BackupSource {
    fun open(): InputStream
}
