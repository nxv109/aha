package com.aha.wealth.domain.report

import com.aha.wealth.domain.transaction.TransactionStatus
import com.aha.wealth.domain.transaction.TransactionType
import com.aha.wealth.domain.transaction.testTransaction
import java.time.LocalDate

/** The transactions of F-014's sample (today 06/12/2026), on `sampleAssets`. */
object ReportSampleTransactions {
    private fun day(
        month: Int,
        day: Int,
    ) = LocalDate.of(2026, month, day)

    val deposit =
        testTransaction(TransactionType.DEPOSIT, "30000000", id = "deposit", assetId = "fund-b", date = day(10, 10))
    val transfer =
        testTransaction(
            TransactionType.TRANSFER,
            "20000000",
            id = "transfer",
            assetId = "vcb-cash",
            counterAssetId = "fund-b",
            date = day(11, 15),
        )
    val buy =
        testTransaction(
            TransactionType.BUY,
            "9013500",
            id = "buy",
            date = day(11, 20),
            quantity = "100",
            unitPrice = "90000",
            fee = "13500",
            externalMoney = true,
        )
    val withdraw =
        testTransaction(TransactionType.WITHDRAW, "5000000", id = "withdraw", assetId = "fund-b", date = day(11, 25))
    val dividend = testTransaction(TransactionType.DIVIDEND, "1000000", id = "dividend", date = day(12, 1))
    val canceledDeposit =
        testTransaction(
            TransactionType.DEPOSIT,
            "7000000",
            id = "canceled",
            assetId = "fund-b",
            date = day(12, 2),
            status = TransactionStatus.CANCELED,
        )

    val all = listOf(deposit, transfer, buy, withdraw, dividend, canceledDeposit)
}
