package com.aha.wealth.domain.csvexport

import com.aha.wealth.domain.asset.AssetCategory
import com.aha.wealth.domain.asset.AssetWithValue
import com.aha.wealth.domain.asset.Valuation
import com.aha.wealth.domain.csvimport.CsvVocabulary
import com.aha.wealth.domain.platform.Platform
import com.aha.wealth.domain.transaction.AssetTransaction
import com.aha.wealth.domain.transaction.CashFlowClassifier
import java.math.BigDecimal
import java.text.Collator
import java.time.Instant
import java.time.ZoneId
import java.util.Locale

/** Everything an export reads, at one moment. */
data class ExportData(
    val categories: List<AssetCategory>,
    val platforms: List<Platform>,
    val assets: List<AssetWithValue>,
    val valuations: List<Valuation>,
    val transactions: List<AssetTransaction>,
    val zoneId: ZoneId,
)

/**
 * The rows of F-020's three files, header first: real amounts (C10), numbers without thousands separators and with a
 * decimal comma, dates as `yyyy-MM-dd`, words in Vietnamese.
 */
class ExportTables(
    private val data: ExportData,
) {
    private val categories = data.categories.associateBy { it.id }
    private val platforms = data.platforms.associateBy { it.id }
    private val collator = Collator.getInstance(Locale.forLanguageTag("vi-VN"))

    /** Assets by their group's order, then by name. */
    private val assets =
        data.assets.sortedWith(
            compareBy<AssetWithValue> { categories[it.asset.categoryId]?.sortOrder ?: Int.MAX_VALUE }
                .thenBy(collator) { it.asset.name }
                .thenBy { it.asset.id },
        )
    private val position = assets.withIndex().associate { (index, item) -> item.asset.id to index }
    private val byId = assets.associate { it.asset.id to it.asset }

    fun assets(): List<List<String>> =
        listOf(ASSET_HEADER) +
            assets.map { (asset, current) ->
                listOf(
                    asset.name,
                    categoryName(asset.categoryId),
                    platformName(asset.platformId),
                    CsvVocabulary.methodName(asset.valuationMethod),
                    asset.unit?.let(CsvVocabulary::unitName).orEmpty(),
                    number(current.quantity),
                    number(current.unitPrice),
                    number(current.value),
                    current.valuationDate.toString(),
                    number(asset.costBasis),
                    CsvVocabulary.statusName(asset.status),
                    asset.stoppedAt?.let(::date).orEmpty(),
                    asset.note.orEmpty(),
                )
            }

    /** Valuations by asset (in the asset file's order), then by date. */
    fun valuations(): List<List<String>> =
        listOf(VALUATION_HEADER) +
            data.valuations
                .filter { it.assetId in position }
                .sortedWith(
                    compareBy<Valuation> { position.getValue(it.assetId) }
                        .thenBy { it.valuationDate }
                        .thenBy { it.createdAt },
                ).map {
                    val asset = byId.getValue(it.assetId)
                    listOf(
                        asset.name,
                        platformName(asset.platformId),
                        it.valuationDate.toString(),
                        number(it.quantity),
                        number(it.unitPrice),
                        number(it.value),
                        CsvVocabulary.sourceName(it.source),
                    )
                }

    /** Every transaction, canceled ones too, by date then by when it was recorded. */
    fun transactions(): List<List<String>> =
        listOf(TRANSACTION_HEADER) +
            data.transactions.sortedWith(compareBy<AssetTransaction> { it.date }.thenBy { it.createdAt }).map { tx ->
                val asset = byId[tx.assetId]
                val target = tx.counterAssetId?.let(byId::get)
                val flow =
                    CashFlowClassifier.of(
                        tx,
                        sourceInvests = invests(asset?.categoryId),
                        targetInvests = invests(target?.categoryId),
                    )
                listOf(
                    tx.date.toString(),
                    CsvVocabulary.transactionTypeName(tx.type),
                    asset?.name.orEmpty(),
                    asset?.let { platformName(it.platformId) }.orEmpty(),
                    target?.name.orEmpty(),
                    number(tx.quantity),
                    number(tx.unitPrice),
                    number(tx.fee),
                    number(tx.amount),
                    CsvVocabulary.cashFlowName(flow),
                    number(tx.costDelta),
                    CsvVocabulary.transactionStatusName(tx.status),
                    tx.note.orEmpty(),
                )
            }

    private fun invests(categoryId: String?) = categoryId?.let(categories::get)?.countsAsInvestment ?: false

    /** A default group by its Vietnamese name, a custom group by the name the owner gave it (F-004). */
    private fun categoryName(id: String): String {
        val category = categories[id]
        return if (category == null || category.isDefault) {
            CsvVocabulary.categoryName(id).orEmpty()
        } else {
            category.name.orEmpty()
        }
    }

    private fun date(epochMillis: Long) =
        Instant
            .ofEpochMilli(epochMillis)
            .atZone(data.zoneId)
            .toLocalDate()
            .toString()

    private fun platformName(id: String) = platforms[id]?.name.orEmpty()

    private fun number(value: BigDecimal?): String =
        value
            ?.stripTrailingZeros()
            ?.toPlainString()
            ?.replace('.', ',')
            .orEmpty()

    companion object {
        val ASSET_HEADER =
            listOf(
                "Tên",
                "Nhóm",
                "Nền tảng",
                "Cách định giá",
                "Đơn vị",
                "Số lượng",
                "Giá",
                "Giá trị hiện tại",
                "Ngày định giá",
                "Giá vốn",
                "Trạng thái",
                "Ngày ngừng",
                "Ghi chú",
            )
        val VALUATION_HEADER = listOf("Tài sản", "Nền tảng", "Ngày định giá", "Số lượng", "Giá", "Giá trị", "Nguồn")
        val TRANSACTION_HEADER =
            listOf(
                "Ngày",
                "Loại",
                "Tài sản",
                "Nền tảng",
                "Tài sản đích",
                "Số lượng",
                "Giá",
                "Phí",
                "Số tiền",
                "Phân loại",
                "Giá vốn thay đổi",
                "Trạng thái",
                "Ghi chú",
            )
    }
}
