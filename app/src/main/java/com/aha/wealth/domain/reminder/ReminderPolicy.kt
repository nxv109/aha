package com.aha.wealth.domain.reminder

import java.time.LocalTime
import java.time.ZonedDateTime
import java.time.temporal.ChronoUnit

/** What R3 of F-019 needs to decide; [thresholdDays] is 0 when the reminder is off. */
data class ReminderInput(
    val thresholdDays: Int,
    /** R2: the last quick update, or when the PIN was set when there was none yet. */
    val anchor: ZonedDateTime,
    val hasTrackedAssets: Boolean,
    val notificationsAllowed: Boolean,
    val lastReminder: ZonedDateTime?,
)

/** R2 and R3 of F-019. Days are calendar days in the zone of [now], the device's own. */
object ReminderPolicy {
    private val window = LocalTime.of(9, 0)..<LocalTime.of(21, 0)
    private const val REPEAT_DAYS = 7L

    /** R3: whether to notify now; returns the day count to show, or null to stay quiet. */
    fun daysToNotify(
        input: ReminderInput,
        now: ZonedDateTime,
    ): Long? {
        if (input.thresholdDays == 0 || !input.hasTrackedAssets || !input.notificationsAllowed) return null
        if (now.toLocalTime() !in window) return null
        val days = daysBetween(input.anchor, now)
        if (days < input.thresholdDays) return null
        val last = input.lastReminder
        val quietSinceAnchor = last == null || last.isBefore(input.anchor)
        val repeatDue = last != null && daysBetween(last, now) >= REPEAT_DAYS
        return if (quietSinceAnchor || repeatDue) days else null
    }

    private fun daysBetween(
        from: ZonedDateTime,
        now: ZonedDateTime,
    ): Long = ChronoUnit.DAYS.between(from.withZoneSameInstant(now.zone).toLocalDate(), now.toLocalDate())
}
