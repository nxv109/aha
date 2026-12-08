package com.aha.wealth.domain.reminder

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.ZoneId
import java.time.ZonedDateTime

/** R2 and R3 of F-019: when the update reminder speaks, and the day count it shows. */
class ReminderPolicyTest {
    private val zone = ZoneId.of("Asia/Ho_Chi_Minh")

    /** 10:00 on 31/12/2026, a time inside the 09:00–21:00 window. */
    private val now = at(2026, 12, 31, 10, 0)

    private fun at(
        year: Int,
        month: Int,
        day: Int,
        hour: Int,
        minute: Int,
    ): ZonedDateTime = ZonedDateTime.of(year, month, day, hour, minute, 0, 0, zone)

    private fun input(
        anchor: ZonedDateTime = now.minusDays(30),
        thresholdDays: Int = 30,
        hasTrackedAssets: Boolean = true,
        notificationsAllowed: Boolean = true,
        lastReminder: ZonedDateTime? = null,
    ) = ReminderInput(thresholdDays, anchor, hasTrackedAssets, notificationsAllowed, lastReminder)

    @Test
    fun thirtyDaysAfterTheAnchorItSpeaksWithTheDayCount() {
        assertEquals(30L, ReminderPolicy.daysToNotify(input(), now))
    }

    @Test
    fun twentyNineDaysAfterTheAnchorItStaysQuiet() {
        assertNull(ReminderPolicy.daysToNotify(input(anchor = now.minusDays(29)), now))
    }

    @Test
    fun daysAreCalendarDaysNotTwentyFourHourBlocks() {
        val lateAnchor = at(2026, 12, 30, 23, 59)

        assertEquals(
            1L,
            ReminderPolicy.daysToNotify(input(anchor = lateAnchor, thresholdDays = 1), at(2026, 12, 31, 9, 0)),
        )
    }

    @Test
    fun itSpeaksOnlyFromNineInTheMorningUntilBeforeNineAtNight() {
        fun on(
            hour: Int,
            minute: Int,
        ) = ReminderPolicy.daysToNotify(input(anchor = at(2026, 12, 1, 10, 0)), at(2026, 12, 31, hour, minute))

        assertNull(on(8, 59))
        assertEquals(30L, on(9, 0))
        assertEquals(30L, on(20, 59))
        assertNull(on(21, 0))
    }

    @Test
    fun turnedOffItStaysQuiet() {
        assertNull(ReminderPolicy.daysToNotify(input(thresholdDays = 0, anchor = now.minusDays(400)), now))
    }

    @Test
    fun withoutATrackedAssetItStaysQuiet() {
        assertNull(ReminderPolicy.daysToNotify(input(hasTrackedAssets = false), now))
    }

    @Test
    fun withoutPermissionToNotifyItStaysQuiet() {
        assertNull(ReminderPolicy.daysToNotify(input(notificationsAllowed = false), now))
    }

    @Test
    fun afterAReminderSinceTheAnchorItWaitsSevenDaysAndShowsTheRealCount() {
        val anchor = now.minusDays(37)

        assertNull(ReminderPolicy.daysToNotify(input(anchor = anchor, lastReminder = now.minusDays(6)), now))
        assertEquals(37L, ReminderPolicy.daysToNotify(input(anchor = anchor, lastReminder = now.minusDays(7)), now))
    }

    @Test
    fun aReminderFromBeforeTheAnchorDoesNotHoldItBack() {
        val anchor = now.minusDays(30)

        assertEquals(30L, ReminderPolicy.daysToNotify(input(anchor = anchor, lastReminder = anchor.minusDays(1)), now))
    }

    @Test
    fun anAnchorFromAnotherZoneIsCountedByTheDaysOfTheDeviceZone() {
        // 23:30 on 30/11 in London is 06:30 on 01/12 in Ho Chi Minh City: 30 days before 31/12 there.
        val anchor = ZonedDateTime.of(2026, 11, 30, 23, 30, 0, 0, ZoneId.of("Europe/London"))

        assertEquals(30L, ReminderPolicy.daysToNotify(input(anchor = anchor), now))
    }
}
