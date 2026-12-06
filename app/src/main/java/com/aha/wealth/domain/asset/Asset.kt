package com.aha.wealth.domain.asset

import java.math.BigDecimal
import java.time.LocalDate

data class Asset(
    val id: String,
    val name: String,
    val categoryId: String,
    val platformId: String,
    val valuationMethod: ValuationMethod,
    val unit: AssetUnit?,
    val currency: String,
    val costBasis: BigDecimal?,
    val note: String?,
    val status: AssetStatus,
    val stoppedAt: Long?,
    val createdAt: Long,
    val updatedAt: Long,
)

enum class AssetStatus { TRACKED, STOPPED }

enum class ValuationMethod { TOTAL_VALUE, QUANTITY_PRICE }

enum class ValuationSource { MANUAL, CSV_IMPORT, API }

enum class AssetUnit { CHI, LUONG, GRAM, SHARE, FUND_CERT, BOND, UNIT }

data class Valuation(
    val id: String,
    val assetId: String,
    val valuationDate: LocalDate,
    val quantity: BigDecimal?,
    val unitPrice: BigDecimal?,
    val value: BigDecimal,
    val currency: String,
    val source: ValuationSource,
    val createdAt: Long,
    /** F-005: the quick update that wrote this valuation, or null. */
    val quickUpdateId: String? = null,
)

object Currencies {
    const val VND = "VND"
}

data class NewAssetInput(
    val name: String,
    val categoryId: String,
    val platformId: String?,
    val valuationMethod: ValuationMethod,
    val unit: AssetUnit?,
    val quantity: String,
    val unitPrice: String,
    val totalValue: String,
    val valuationDate: LocalDate,
    val costBasis: String,
    val note: String,
)
