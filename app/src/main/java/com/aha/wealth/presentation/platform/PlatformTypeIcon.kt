package com.aha.wealth.presentation.platform

import androidx.annotation.StringRes
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBox
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Place
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.ui.graphics.vector.ImageVector
import com.aha.wealth.R
import com.aha.wealth.domain.platform.PlatformType

val PlatformType.icon: ImageVector
    get() =
        when (this) {
            PlatformType.BANK -> Icons.Filled.AccountBox
            PlatformType.SECURITIES -> Icons.Filled.Build
            PlatformType.FUND -> Icons.Filled.Favorite
            PlatformType.E_WALLET -> Icons.Filled.ShoppingCart
            PlatformType.CASH -> Icons.Filled.Lock
            PlatformType.GOLD_VAULT -> Icons.Filled.Place
            PlatformType.OTHER -> Icons.Filled.MoreVert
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
