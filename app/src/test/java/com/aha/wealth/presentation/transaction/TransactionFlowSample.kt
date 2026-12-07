package com.aha.wealth.presentation.transaction

import com.aha.wealth.domain.asset.AssetRepository
import com.aha.wealth.domain.asset.testPlatform
import com.aha.wealth.domain.platform.PlatformRepository
import com.aha.wealth.domain.transaction.sampleCash
import com.aha.wealth.domain.transaction.sampleFpt
import com.aha.wealth.domain.transaction.sampleFund
import com.aha.wealth.domain.transaction.sampleValuation
import java.time.LocalDate

/**
 * The F-013 spec's sample on the real database, moved to today: FPT 1.000 × 85.000 (cost 80.000.000 ₫), Quỹ mở B
 * 50.000.000 ₫ (cost 45.000.000 ₫) and Tài khoản Vietcombank 30.000.000 ₫, all valued four days ago.
 */
object TransactionFlowSample {
    private val valuationDay: LocalDate = LocalDate.now().minusDays(4)

    suspend fun add(
        platforms: PlatformRepository,
        assets: AssetRepository,
    ) {
        platforms.insert(testPlatform())
        platforms.insert(testPlatform("tcbs", "TCBS"))
        assets.create(sampleFpt, sampleValuation("fpt", "85000000", "1000", "85000", valuationDay))
        assets.create(sampleFund, sampleValuation("fund-b", "50000000", date = valuationDay))
        assets.create(sampleCash, sampleValuation("vcb-cash", "30000000", date = valuationDay))
    }
}
