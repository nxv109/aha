package com.aha.wealth.domain.backup

/** Where a backup file is written: an opaque location handed out by the file picker (a `content://` URI as text). */
@JvmInline
value class BackupDestination(
    val value: String,
)
