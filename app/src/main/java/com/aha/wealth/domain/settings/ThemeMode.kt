package com.aha.wealth.domain.settings

/** R10 of F-019: which palette the app uses; [SYSTEM] follows the night mode of the phone. */
enum class ThemeMode(
    val key: String,
) {
    SYSTEM("system"),
    LIGHT("light"),
    DARK("dark"),
    ;

    companion object {
        /** A missing or unknown value is [SYSTEM], so an old or damaged file never forces a palette. */
        fun fromKey(key: String?): ThemeMode = entries.firstOrNull { it.key == key } ?: SYSTEM
    }
}
