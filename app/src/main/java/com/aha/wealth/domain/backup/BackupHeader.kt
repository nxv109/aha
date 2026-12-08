package com.aha.wealth.domain.backup

/** What the clear part of a `.aha` file says, readable before the password is asked. */
data class BackupHeader(
    val schemaVersion: Int,
    val createdAt: Long,
)
