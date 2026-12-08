package com.aha.wealth.domain.lock

/** How long the app may stay in the background before it locks again (L5). */
enum class AutoLock(
    val thresholdMillis: Long,
) {
    IMMEDIATE(0),
    ONE_MINUTE(60_000),
    FIVE_MINUTES(300_000),
}
