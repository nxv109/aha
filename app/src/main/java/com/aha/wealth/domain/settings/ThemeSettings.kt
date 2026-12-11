package com.aha.wealth.domain.settings

import kotlinx.coroutines.flow.StateFlow

/**
 * The palette choice of this device (R10 of F-019). It is not in the database, so a backup never carries it, and it
 * is read at once so the first frame already has the right palette.
 */
interface ThemeSettings {
    val themeMode: StateFlow<ThemeMode>

    fun setThemeMode(mode: ThemeMode)
}
