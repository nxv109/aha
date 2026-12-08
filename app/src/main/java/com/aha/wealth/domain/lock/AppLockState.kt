package com.aha.wealth.domain.lock

enum class AppLockState {
    /** No PIN yet: every launch goes to the first-time PIN screen, with no way around it (L1). */
    NeedsSetup,

    /** A PIN exists and the app has not been opened with it (L5). */
    Locked,

    Unlocked,
}
