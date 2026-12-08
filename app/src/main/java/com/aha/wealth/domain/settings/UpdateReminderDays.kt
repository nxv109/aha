package com.aha.wealth.domain.settings

/** R1 of F-019: the `update_reminder_days` values. 0 turns the reminder off; a missing value means [DEFAULT]. */
object UpdateReminderDays {
    const val OFF = 0
    const val DEFAULT = 30
    val CHOICES = listOf(14, 30, 45, 60)

    /** A missing value, or one the screen never offers, means [DEFAULT]. */
    fun parse(text: String?): Int = text?.toIntOrNull()?.takeIf(::isValid) ?: DEFAULT

    fun isValid(days: Int): Boolean = days == OFF || days in CHOICES
}
