package com.aha.wealth.domain.settings

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

class InMemoryThemeSettings(
    initial: ThemeMode = ThemeMode.SYSTEM,
) : ThemeSettings {
    private val mode = MutableStateFlow(initial)

    override val themeMode: StateFlow<ThemeMode> = mode

    override fun setThemeMode(mode: ThemeMode) {
        this.mode.value = mode
    }
}
