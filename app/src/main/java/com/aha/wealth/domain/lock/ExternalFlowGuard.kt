package com.aha.wealth.domain.lock

import javax.inject.Inject
import javax.inject.Singleton

/**
 * L6: set just before the app opens a system screen of its own (a file picker, the fingerprint prompt, the
 * notification settings) and cleared when the result comes back. Time away in such a screen does not count
 * towards the auto-lock.
 */
@Singleton
class ExternalFlowGuard @Inject constructor() {
    @Volatile
    var inProgress: Boolean = false
        private set

    fun begin() {
        inProgress = true
    }

    fun end() {
        inProgress = false
    }
}
