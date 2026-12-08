package com.aha.wealth.domain.lock

/** Time that keeps running while the device sleeps and cannot be set by the user, unlike the wall clock (L5). */
interface MonotonicClock {
    fun elapsedMillis(): Long
}
