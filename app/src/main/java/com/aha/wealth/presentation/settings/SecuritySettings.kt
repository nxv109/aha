package com.aha.wealth.presentation.settings

import com.aha.wealth.domain.lock.AutoLock

/** How the "Mở bằng vân tay" row looks (L9): gone, dimmed because no fingerprint is enrolled, or usable. */
enum class FingerprintRow { Hidden, NotEnrolled, Usable }

/** What the "Bảo mật" group of Settings shows besides the change-PIN row. */
data class SecuritySettings(
    val fingerprint: FingerprintRow,
    val fingerprintOn: Boolean,
    val autoLock: AutoLock,
)
