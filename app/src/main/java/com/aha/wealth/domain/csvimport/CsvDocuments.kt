package com.aha.wealth.domain.csvimport

/** The files the owner picks, by their document reference (a URI as text), so the domain needs no Android types. */
interface CsvDocuments {
    /** C1, C11: reads the picked file off the main thread; never throws. */
    suspend fun read(ref: String): CsvReadResult

    /** I-S2: the name the picked file shows in the system, or null when it has none. */
    suspend fun displayName(ref: String): String?

    /** I-S1: writes the template to the place the owner chose. False when it could not be written. */
    suspend fun writeTemplate(ref: String): Boolean
}
