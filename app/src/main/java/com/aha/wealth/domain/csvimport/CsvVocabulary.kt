package com.aha.wealth.domain.csvimport

import com.aha.wealth.core.common.NameNormalizer
import com.aha.wealth.core.common.TextSearch
import com.aha.wealth.domain.asset.AssetStatus
import com.aha.wealth.domain.asset.AssetUnit
import com.aha.wealth.domain.asset.ValuationMethod
import com.aha.wealth.domain.asset.ValuationSource
import com.aha.wealth.domain.platform.PlatformType
import com.aha.wealth.domain.transaction.CashFlow
import com.aha.wealth.domain.transaction.TransactionStatus
import com.aha.wealth.domain.transaction.TransactionType

/**
 * The Vietnamese words of the CSV files. They repeat the app's own labels (a test keeps them equal), because the
 * domain reads and writes files without an Android context.
 */
object CsvVocabulary {
    private val categories =
        mapOf(
            "cash" to "Tiền mặt",
            "deposit" to "Tiền gửi",
            "gold" to "Vàng",
            "stock" to "Cổ phiếu",
            "etf" to "ETF",
            "fund" to "Quỹ mở",
            "bond" to "Trái phiếu",
            "real_estate" to "Bất động sản",
            "other" to "Tài sản khác",
        )

    private val units =
        mapOf(
            AssetUnit.CHI to "chỉ",
            AssetUnit.LUONG to "lượng",
            AssetUnit.GRAM to "gram",
            AssetUnit.SHARE to "cổ phiếu",
            AssetUnit.FUND_CERT to "CCQ",
            AssetUnit.BOND to "trái phiếu",
            AssetUnit.UNIT to "đơn vị",
        )

    private val platformTypes =
        mapOf(
            PlatformType.BANK to "Ngân hàng",
            PlatformType.SECURITIES to "Công ty chứng khoán",
            PlatformType.FUND to "Nền tảng quỹ",
            PlatformType.E_WALLET to "Ví điện tử",
            PlatformType.CASH to "Tiền mặt/Két",
            PlatformType.GOLD_VAULT to "Nơi giữ vàng",
            PlatformType.OTHER to "Khác",
        )

    private val methods =
        mapOf(
            ValuationMethod.TOTAL_VALUE to "Tổng giá trị",
            ValuationMethod.QUANTITY_PRICE to "Số lượng × giá",
        )

    private val transactionTypes =
        mapOf(
            TransactionType.BUY to "Mua",
            TransactionType.SELL to "Bán",
            TransactionType.DEPOSIT to "Nạp tiền",
            TransactionType.WITHDRAW to "Rút tiền",
            TransactionType.TRANSFER to "Chuyển nội bộ",
            TransactionType.INTEREST to "Nhận lãi",
            TransactionType.DIVIDEND to "Nhận cổ tức",
            TransactionType.FEE to "Phí",
            TransactionType.OTHER to "Khác",
        )

    fun categoryName(categoryId: String): String? = categories[categoryId]

    fun unitName(unit: AssetUnit): String = units.getValue(unit)

    fun platformTypeName(type: PlatformType): String = platformTypes.getValue(type)

    fun methodName(method: ValuationMethod): String = methods.getValue(method)

    fun transactionTypeName(type: TransactionType): String = transactionTypes.getValue(type)

    fun statusName(status: AssetStatus): String =
        when (status) {
            AssetStatus.TRACKED -> "Đang theo dõi"
            AssetStatus.STOPPED -> "Đã ngừng theo dõi"
        }

    /** F-020's own words for the files: they differ from the app's labels ("Nhập tay", "Nhập từ CSV" …). */
    fun sourceName(source: ValuationSource): String =
        when (source) {
            ValuationSource.MANUAL -> "nhập tay"
            ValuationSource.CSV_IMPORT -> "nhập file"
            ValuationSource.API -> "API"
        }

    fun transactionStatusName(status: TransactionStatus): String =
        when (status) {
            TransactionStatus.ACTIVE -> "Hiệu lực"
            TransactionStatus.CANCELED -> "Đã huỷ"
        }

    fun cashFlowName(flow: CashFlow): String =
        when (flow) {
            CashFlow.IN -> "Nạp"
            CashFlow.OUT -> "Rút"
            CashFlow.NONE -> "Không tính"
        }

    /** C4: a default group by its name key (case does not matter, marks do). */
    fun defaultCategoryIdOf(name: String): String? {
        val key = NameNormalizer.key(name)
        return categories.entries.firstOrNull { NameNormalizer.key(it.value) == key }?.key
    }

    fun unitOf(text: String): AssetUnit? = units.lookUp(text)

    fun platformTypeOf(text: String): PlatformType? = platformTypes.lookUp(text)

    /** "x" stands for "×". */
    fun methodOf(text: String): ValuationMethod? = methods.lookUp(text)

    private fun <T> Map<T, String>.lookUp(text: String): T? {
        val wanted = looseKey(text)
        return entries.firstOrNull { looseKey(it.value) == wanted }?.key
    }

    private fun looseKey(text: String) = TextSearch.fold(text).replace('×', 'x')
}
