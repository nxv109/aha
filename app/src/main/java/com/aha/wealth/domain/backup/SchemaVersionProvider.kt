package com.aha.wealth.domain.backup

/** The database schema version of this build of the app. */
fun interface SchemaVersionProvider {
    fun current(): Int
}
