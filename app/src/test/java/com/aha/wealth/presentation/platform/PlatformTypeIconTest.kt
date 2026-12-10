package com.aha.wealth.presentation.platform

import com.aha.wealth.R
import com.aha.wealth.domain.platform.PlatformType
import org.junit.Assert.assertEquals
import org.junit.Test

class PlatformTypeIconTest {
    @Test
    fun eachPlatformTypeHasItsOwnIcon() {
        val expected =
            mapOf(
                PlatformType.BANK to R.drawable.ic_platform_bank,
                PlatformType.SECURITIES to R.drawable.ic_platform_securities,
                PlatformType.FUND to R.drawable.ic_platform_fund,
                PlatformType.E_WALLET to R.drawable.ic_platform_e_wallet,
                PlatformType.CASH to R.drawable.ic_platform_cash,
                PlatformType.GOLD_VAULT to R.drawable.ic_platform_gold_vault,
                PlatformType.OTHER to R.drawable.ic_platform_other,
            )

        assertEquals(expected, PlatformType.entries.associateWith { it.icon })
        assertEquals(PlatformType.entries.size, expected.values.toSet().size)
    }
}
