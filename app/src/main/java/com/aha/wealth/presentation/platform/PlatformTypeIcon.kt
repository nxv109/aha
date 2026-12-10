package com.aha.wealth.presentation.platform

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import com.aha.wealth.R
import com.aha.wealth.domain.platform.PlatformType

@get:DrawableRes
val PlatformType.icon: Int
    get() =
        when (this) {
            PlatformType.BANK -> R.drawable.ic_platform_bank
            PlatformType.SECURITIES -> R.drawable.ic_platform_securities
            PlatformType.FUND -> R.drawable.ic_platform_fund
            PlatformType.E_WALLET -> R.drawable.ic_platform_e_wallet
            PlatformType.CASH -> R.drawable.ic_platform_cash
            PlatformType.GOLD_VAULT -> R.drawable.ic_platform_gold_vault
            PlatformType.OTHER -> R.drawable.ic_platform_other
        }

@get:StringRes
val PlatformType.labelRes: Int
    get() =
        when (this) {
            PlatformType.BANK -> R.string.platform_type_bank
            PlatformType.SECURITIES -> R.string.platform_type_securities
            PlatformType.FUND -> R.string.platform_type_fund
            PlatformType.E_WALLET -> R.string.platform_type_e_wallet
            PlatformType.CASH -> R.string.platform_type_cash
            PlatformType.GOLD_VAULT -> R.string.platform_type_gold_vault
            PlatformType.OTHER -> R.string.platform_type_other
        }
