package com.aha.wealth.presentation.history.report

import com.aha.wealth.domain.asset.AssetRepository
import com.aha.wealth.domain.platform.PlatformRepository
import com.aha.wealth.domain.transaction.TransactionRepository
import com.aha.wealth.domain.transaction.TransactionType
import com.aha.wealth.domain.transaction.sampleFpt
import com.aha.wealth.domain.transaction.sampleFund
import com.aha.wealth.domain.transaction.testTransaction
import com.aha.wealth.presentation.transaction.TransactionFlowSample
import java.time.LocalDate

/**
 * The F-014 spec's sample on the real database, moved to today: F-013's three assets, then a deposit two months
 * ago, a transfer, an outside-money FPT buy and a withdrawal last month, and a dividend this month. The rows are
 * stored as they are, so the cost bases stay the spec's 80.000.000 ₫ and 45.000.000 ₫.
 */
object ReportsFlowSample {
    suspend fun add(
        platforms: PlatformRepository,
        assets: AssetRepository,
        transactions: TransactionRepository,
    ) {
        TransactionFlowSample.add(platforms, assets)
        val today = LocalDate.now()
        val lastMonth = today.minusMonths(1)
        val fund = sampleFund.costBasis
        val fpt = sampleFpt.costBasis
        transactions.record(
            testTransaction(TransactionType.DEPOSIT, "30000000", "deposit", "fund-b", today.minusMonths(2)),
            fund,
        )
        transactions.record(
            testTransaction(
                TransactionType.TRANSFER,
                "20000000",
                "transfer",
                "vcb-cash",
                lastMonth,
                counterAssetId = "fund-b",
                createdAt = 2L,
            ),
            null,
        )
        transactions.record(
            testTransaction(
                TransactionType.BUY,
                "9013500",
                "buy",
                "fpt",
                lastMonth,
                quantity = "100",
                unitPrice = "90000",
                fee = "13500",
                externalMoney = true,
                createdAt = 3L,
            ),
            fpt,
        )
        transactions.record(
            testTransaction(TransactionType.WITHDRAW, "5000000", "withdraw", "fund-b", lastMonth, createdAt = 4L),
            fund,
        )
        transactions.record(testTransaction(TransactionType.DIVIDEND, "1000000", "dividend", "fpt", today), fpt)
    }
}
