package com.aha.wealth.presentation.transaction

import com.aha.wealth.domain.asset.Asset
import com.aha.wealth.domain.asset.DecimalInput
import com.aha.wealth.domain.asset.Valuation
import com.aha.wealth.domain.transaction.AssetTransaction
import com.aha.wealth.domain.transaction.CashFlow
import com.aha.wealth.domain.transaction.CashFlowClassifier
import com.aha.wealth.domain.transaction.CostBasisEffect
import com.aha.wealth.domain.transaction.CostSnapshot
import com.aha.wealth.domain.transaction.FollowUpValuation
import com.aha.wealth.domain.transaction.TransactionError
import com.aha.wealth.domain.transaction.TransactionInput
import com.aha.wealth.domain.transaction.TransactionRules
import com.aha.wealth.domain.transaction.TransactionType
import java.math.BigDecimal
import java.time.LocalDate

/** The asset TX-S1 records for: its current valuation and whether its group counts as investment (T2, T5). */
data class TransactionAsset(
    val asset: Asset,
    val current: Valuation,
    val investing: Boolean,
)

/** The receiving asset of a transfer. */
data class TransactionTarget(
    val id: String,
    val name: String,
    val investing: Boolean,
)

/** What was saved: TX-S3's words for a new transaction, and the valuation TX-S2's switch added with it (T7). */
data class TransactionSaved(
    val transaction: AssetTransaction,
    val asset: Asset,
    val edited: Boolean,
    val valuation: Valuation? = null,
)

data class RecordTransactionState(
    val draft: TransactionInput,
    val initial: TransactionInput,
    val today: LocalDate,
    /** TX-S0 until an asset is picked; straight to TX-S1 from S7 and when editing. */
    val step: RecordStep = RecordStep.DETAILS,
    val asset: TransactionAsset? = null,
    val initialAssetId: String? = null,
    /** Set from S7 and when editing: the asset cannot change. */
    val assetLocked: Boolean = false,
    val target: TransactionTarget? = null,
    val editingId: String? = null,
    /** The cost basis T6 starts from: the asset's, or for an edit the one with the old delta given back (T8). */
    val costBase: BigDecimal? = null,
    val errors: Set<TransactionError> = emptySet(),
    val attempted: Boolean = false,
    val loading: Boolean = false,
    val saving: Boolean = false,
    val showDiscard: Boolean = false,
    /** TX-S2: the valuation T7 suggests for the draft, and whether its switch is on (off at first). */
    val followUp: FollowUpValuation? = null,
    val applyFollowUp: Boolean = false,
    val saved: TransactionSaved? = null,
    val exitRequested: Boolean = false,
) {
    val isEdit: Boolean get() = editingId != null

    /** T2's chips; none until an asset is chosen. */
    val types: List<TransactionType>
        get() = asset?.let { TransactionRules.allowedTypes(it.asset, it.investing) }.orEmpty()

    val amount: BigDecimal? get() = TransactionRules.amount(draft)

    val isDirty: Boolean get() = draft != initial || asset?.asset?.id != initialAssetId

    /** "Giá vốn: {cũ} → {mới}" for a type T6 moves, once the numbers are valid and the asset has a cost basis. */
    val costChange: Pair<BigDecimal, BigDecimal>?
        get() {
            val type = draft.type?.takeIf { it in COST_TYPES } ?: return null
            val chosen = asset ?: return null
            val old = chosen.asset.costBasis ?: return null
            val base = costBase ?: return null
            val total = amount ?: return null
            val snapshot = CostSnapshot(base, chosen.current.quantity, chosen.current.value)
            val delta = CostBasisEffect.delta(type, total, DecimalInput.parse(draft.quantity), snapshot) ?: return null
            return old to base + delta
        }

    /** T6 on an asset without cost basis: the transaction leaves it unset. */
    val showsNoCostBasis: Boolean
        get() = draft.type in COST_TYPES && asset != null && asset.asset.costBasis == null

    /** T4: the held quantity a sale goes beyond, for the warning line; null when it does not. */
    val oversold: BigDecimal?
        get() {
            val held = asset?.current?.quantity
            return held.takeIf { TransactionRules.sellsMoreThanHeld(draft, it) }
        }

    /** T5 for the chosen transfer target, said before saving. */
    val transferFlow: CashFlow?
        get() {
            if (draft.type != TransactionType.TRANSFER) return null
            val source = asset ?: return null
            val to = target ?: return null
            return CashFlowClassifier.transfer(source.investing, to.investing)
        }

    /** T5 for TX-S2's sentence; null until a type is chosen. */
    val cashFlow: CashFlow?
        get() {
            val type = draft.type ?: return null
            val source = asset ?: return null
            return CashFlowClassifier.of(type, draft.externalMoney, source.investing, target?.investing ?: false)
        }

    /** The state after [draft] is typed: errors follow the typing only after the first save. */
    fun withDraft(draft: TransactionInput): RecordTransactionState =
        copy(draft = draft, errors = if (attempted) validate(draft) else emptySet())

    /** T4 as far as TX-S1 can tell, and "Chọn một tài sản." while none is chosen. */
    fun validate(draft: TransactionInput = this.draft): Set<TransactionError> =
        if (asset == null) setOf(TransactionError.AssetMissing) else TransactionRules.validate(draft, today)

    private companion object {
        val COST_TYPES =
            setOf(TransactionType.BUY, TransactionType.SELL, TransactionType.DEPOSIT, TransactionType.WITHDRAW)
    }
}

/** T8: an edit starts from every field of [this] as typed; a trade's amount is worked out again. */
internal fun AssetTransaction.toDraft(): TransactionInput {
    val trade = type == TransactionType.BUY || type == TransactionType.SELL
    return TransactionInput(
        type = type,
        date = date,
        quantity =
            quantity
                ?.stripTrailingZeros()
                ?.toPlainString()
                ?.replace('.', ',')
                .orEmpty(),
        unitPrice = unitPrice?.toPlainString().orEmpty(),
        fee = fee?.toPlainString().orEmpty(),
        amount = if (trade) "" else amount.toPlainString(),
        counterAssetId = counterAssetId,
        externalMoney = externalMoney,
        note = note.orEmpty(),
    )
}
