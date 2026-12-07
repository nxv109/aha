package com.aha.wealth.domain.transaction

/** T5: whether a transaction moved money into the invested part, out of it, or neither. */
enum class CashFlow { IN, OUT, NONE }

object CashFlowClassifier {
    /**
     * [sourceInvests] and [targetInvests] are the current `counts_as_investment` of the asset's group and of the
     * receiving asset's group (a transfer only).
     */
    fun of(
        tx: AssetTransaction,
        sourceInvests: Boolean,
        targetInvests: Boolean = false,
    ): CashFlow {
        if (tx.status == TransactionStatus.CANCELED) return CashFlow.NONE
        return when (tx.type) {
            TransactionType.DEPOSIT -> CashFlow.IN
            TransactionType.WITHDRAW -> CashFlow.OUT
            TransactionType.BUY -> if (tx.externalMoney) CashFlow.IN else CashFlow.NONE
            TransactionType.SELL -> if (tx.externalMoney) CashFlow.OUT else CashFlow.NONE
            TransactionType.TRANSFER -> transfer(sourceInvests, targetInvests)
            else -> CashFlow.NONE
        }
    }

    /** A transfer counts only when it crosses the invested part; TX-S1 says so before saving. */
    fun transfer(
        sourceInvests: Boolean,
        targetInvests: Boolean,
    ): CashFlow =
        when {
            !sourceInvests && targetInvests -> CashFlow.IN
            sourceInvests && !targetInvests -> CashFlow.OUT
            else -> CashFlow.NONE
        }
}
