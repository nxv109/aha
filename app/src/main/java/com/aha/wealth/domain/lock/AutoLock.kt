package com.aha.wealth.domain.lock

/** How long the app may stay in the background before it locks again (L5). The thresholds arrive with the policy. */
enum class AutoLock { IMMEDIATE, ONE_MINUTE, FIVE_MINUTES }
