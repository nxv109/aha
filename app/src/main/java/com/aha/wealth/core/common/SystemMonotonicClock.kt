package com.aha.wealth.core.common

import android.os.SystemClock
import com.aha.wealth.domain.lock.MonotonicClock
import javax.inject.Inject

class SystemMonotonicClock @Inject constructor() : MonotonicClock {
    override fun elapsedMillis(): Long = SystemClock.elapsedRealtime()
}
