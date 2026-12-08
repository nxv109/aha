package com.aha.wealth.domain.reminder

/** R8 of F-019: the one update reminder on the device. It never carries an amount or a name. */
interface ReminderNotifier {
    /** Shows "Đã [days] ngày bạn chưa cập nhật", replacing the one already shown. */
    fun show(days: Long)

    /** R5: takes the reminder away, if one is shown. */
    fun cancel()
}

/** R3d of F-019: whether Android lets Aha show notifications at all. */
interface NotificationAccess {
    fun enabled(): Boolean

    /** R7: Android 13+ has a notification permission that is not granted yet; Android 8–12 has none to ask for. */
    fun canAsk(): Boolean
}
