package com.aha.wealth.domain.backup

/** Starts the app over in a new process, so the staged database is swapped in before Room opens (B6). */
fun interface AppRestarter {
    fun restart()
}
