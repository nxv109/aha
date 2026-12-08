package com.aha.wealth.presentation.settings.backup

import java.time.Instant
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter

/** "HH:mm dd/MM/yyyy", the way the backup screens write a moment. */
internal object BackupFormat {
    private val formatter = DateTimeFormatter.ofPattern("HH:mm dd/MM/yyyy")

    fun dateTime(value: LocalDateTime): String = value.format(formatter)

    fun dateTime(
        epochMillis: Long,
        zone: ZoneId = ZoneId.systemDefault(),
    ): String = dateTime(LocalDateTime.ofInstant(Instant.ofEpochMilli(epochMillis), zone))
}
