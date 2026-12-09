package com.aha.wealth.domain.csvimport

import com.aha.wealth.domain.asset.AssetCategory
import com.aha.wealth.domain.asset.AssetCategoryStatus
import com.aha.wealth.domain.asset.AssetUnit
import com.aha.wealth.domain.asset.DefaultAssetCategories
import com.aha.wealth.domain.asset.ValuationMethod
import org.junit.Assert.assertEquals
import org.junit.Test
import java.math.BigDecimal
import java.time.LocalDate

class ImportValidatorTest {
    private val today = LocalDate.of(2026, 12, 9)

    private val categories =
        DefaultAssetCategories.all +
            AssetCategory(
                "crypto-id",
                ValuationMethod.TOTAL_VALUE,
                AssetCategory.CUSTOM_UNITS,
                isDefault = false,
                name = "Tiền số",
            ) +
            AssetCategory(
                "art-id",
                ValuationMethod.TOTAL_VALUE,
                AssetCategory.CUSTOM_UNITS,
                isDefault = false,
                name = "Đồ cổ",
                status = AssetCategoryStatus.ARCHIVED,
            )

    private val header =
        (
            ImportHeader.read(
                listOf(
                    CsvRow(
                        1,
                        ImportColumn.entries.map {
                            it.title
                        },
                    ),
                    CsvRow(2, listOf("x")),
                ),
            ) as HeaderResult.Ready
        ).header

    private fun check(vararg cells: Pair<ImportColumn, String>): RowCheck {
        val values = mapOf(*cells)
        return ImportValidator.check(
            CsvRow(7, ImportColumn.entries.map { values[it].orEmpty() }),
            header,
            categories,
            today,
        )
    }

    private fun deposit(vararg extra: Pair<ImportColumn, String>) =
        check(
            ImportColumn.NAME to "Sổ tiết kiệm 12 tháng",
            ImportColumn.CATEGORY to "Tiền gửi",
            ImportColumn.PLATFORM to "Vietcombank",
            ImportColumn.VALUE to "200.000.000",
            *extra,
        )

    private fun stock(vararg extra: Pair<ImportColumn, String>) =
        check(
            ImportColumn.NAME to "FPT",
            ImportColumn.CATEGORY to "Cổ phiếu",
            ImportColumn.PLATFORM to "TCBS",
            ImportColumn.QUANTITY to "1.000",
            ImportColumn.PRICE to "85.000",
            *extra,
        )

    @Test
    fun aDepositRowReadsAsATotalValueWithTodayAsItsDate() {
        val row = deposit(ImportColumn.COST_BASIS to "190.000.000", ImportColumn.NOTE to " Đáo hạn 06/2027 ")

        assertEquals(emptyList<RowError>(), row.errors)
        assertEquals(7, row.line)
        assertEquals("deposit", row.input.categoryId)
        assertEquals(ValuationMethod.TOTAL_VALUE, row.input.valuationMethod)
        assertEquals(today, row.input.valuationDate)
        assertEquals(BigDecimal("200000000"), ImportAmounts.value(row.input))
        assertEquals(BigDecimal("190000000"), ImportAmounts.costBasis(row.input))
        assertEquals("Vietcombank", row.platformName)
        assertEquals("Tiền gửi", row.categoryName)
    }

    @Test
    fun aStockRowTakesTheMethodAndTheOnlyUnitOfItsGroup() {
        val row = stock(ImportColumn.DATE to "05/12/2026")

        assertEquals(emptyList<RowError>(), row.errors)
        assertEquals(ValuationMethod.QUANTITY_PRICE, row.input.valuationMethod)
        assertEquals(AssetUnit.SHARE, row.input.unit)
        assertEquals(LocalDate.of(2026, 12, 5), row.input.valuationDate)
        assertEquals(BigDecimal("85000000"), ImportAmounts.value(row.input))
    }

    @Test
    fun goldNeedsItsUnitAndAcceptsTheWrittenMethod() {
        val gold =
            arrayOf(
                ImportColumn.NAME to "Vàng nhẫn",
                ImportColumn.CATEGORY to "vàng",
                ImportColumn.PLATFORM to "Két nhà",
            )

        assertEquals(
            listOf(RowError.UnitMissing),
            check(*gold, ImportColumn.QUANTITY to "2", ImportColumn.PRICE to "7.500.000").errors,
        )
        val chosen =
            check(
                *gold,
                ImportColumn.METHOD to "so luong x gia",
                ImportColumn.UNIT to "Chỉ",
                ImportColumn.QUANTITY to "0,5",
                ImportColumn.PRICE to "7.500.000",
            )
        assertEquals(emptyList<RowError>(), chosen.errors)
        assertEquals(AssetUnit.CHI, chosen.input.unit)
        assertEquals(BigDecimal("3750000"), ImportAmounts.value(chosen.input))
    }

    @Test
    fun groupsMatchByNameKeyAndAnUnknownOrArchivedOneIsAnError() {
        assertEquals(
            "crypto-id",
            check(
                ImportColumn.NAME to "BTC",
                ImportColumn.CATEGORY to "tiền số",
                ImportColumn.PLATFORM to "Ví",
                ImportColumn.VALUE to "1",
            ).input.categoryId,
        )
        assertEquals(listOf(RowError.UnknownCategory("Crypto")), deposit(ImportColumn.CATEGORY to "Crypto").errors)
        assertEquals(listOf(RowError.UnknownCategory("tien gui")), deposit(ImportColumn.CATEGORY to "tien gui").errors)
        assertEquals(listOf(RowError.ArchivedCategory("Đồ cổ")), deposit(ImportColumn.CATEGORY to "Đồ cổ").errors)
        assertEquals(listOf(RowError.CategoryMissing), deposit(ImportColumn.CATEGORY to "").errors)
    }

    @Test
    fun everyMissingOrWrongCellIsReportedOnTheSameRow() {
        val row =
            check(
                ImportColumn.NAME to "",
                ImportColumn.CATEGORY to "Cổ phiếu",
                ImportColumn.PLATFORM to "",
                ImportColumn.QUANTITY to "",
                ImportColumn.PRICE to "1000.5",
                ImportColumn.COST_BASIS to "-5",
                ImportColumn.NOTE to "x".repeat(501),
                ImportColumn.DATE to "31/02/2026",
            )

        assertEquals(
            listOf(
                RowError.NameEmpty,
                RowError.PlatformMissing,
                RowError.QuantityMissing,
                RowError.BadNumber("1000.5"),
                RowError.BadNumber("-5"),
                RowError.NoteTooLong,
                RowError.BadDate("31/02/2026"),
            ),
            row.errors,
        )
    }

    @Test
    fun theFormsOwnRulesGiveTheRemainingErrors() {
        assertEquals(listOf(RowError.NameTooLong), deposit(ImportColumn.NAME to "a".repeat(51)).errors)
        assertEquals(listOf(RowError.ValueMissing), deposit(ImportColumn.VALUE to "").errors)
        assertEquals(listOf(RowError.ValueInvalid), deposit(ImportColumn.VALUE to "0").errors)
        assertEquals(listOf(RowError.ValueInvalid), deposit(ImportColumn.VALUE to "1,5").errors)
        assertEquals(listOf(RowError.CostBasisInvalid), deposit(ImportColumn.COST_BASIS to "1,5").errors)
        assertEquals(emptyList<RowError>(), deposit(ImportColumn.COST_BASIS to "0").errors)
        assertEquals(listOf(RowError.DateInFuture), deposit(ImportColumn.DATE to "2026-12-10").errors)
        assertEquals(listOf(RowError.PriceMissing), stock(ImportColumn.PRICE to "").errors)
        assertEquals(listOf(RowError.PriceInvalid), stock(ImportColumn.PRICE to "0").errors)
        assertEquals(listOf(RowError.QuantityInvalid), stock(ImportColumn.QUANTITY to "0").errors)
        assertEquals(listOf(RowError.QuantityTooPrecise), stock(ImportColumn.QUANTITY to "0,0000001").errors)
    }

    @Test
    fun aMethodOrUnitTheGroupCannotUseIsAnError() {
        assertEquals(
            listOf(RowError.BadMethod("Giá thị trường")),
            deposit(ImportColumn.METHOD to "Giá thị trường").errors,
        )
        assertEquals(
            listOf(RowError.MethodNotAllowed("Tiền gửi")),
            deposit(
                ImportColumn.METHOD to "Số lượng × giá",
                ImportColumn.QUANTITY to "1",
                ImportColumn.PRICE to "1",
            ).errors,
        )
        assertEquals(listOf(RowError.BadUnit("kg")), stock(ImportColumn.UNIT to "kg").errors)
        assertEquals(listOf(RowError.BadUnit("chỉ")), stock(ImportColumn.UNIT to "chỉ").errors)
    }

    @Test
    fun theNameAndPlatformAreTidiedAndThePlatformTypeIsKeptForLater() {
        val row =
            deposit(
                ImportColumn.NAME to "  Sổ   tiết kiệm ",
                ImportColumn.PLATFORM to " VPS ",
                ImportColumn.PLATFORM_TYPE to "Công ty chứng khoán",
            )

        assertEquals("Sổ tiết kiệm", row.name)
        assertEquals("VPS", row.platformName)
        assertEquals("Công ty chứng khoán", row.platformTypeText)
    }
}
