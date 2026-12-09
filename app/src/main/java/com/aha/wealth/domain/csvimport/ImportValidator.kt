package com.aha.wealth.domain.csvimport

import com.aha.wealth.core.common.NameNormalizer
import com.aha.wealth.domain.asset.AssetCategory
import com.aha.wealth.domain.asset.AssetError
import com.aha.wealth.domain.asset.AssetValidation
import com.aha.wealth.domain.asset.NewAssetInput
import com.aha.wealth.domain.asset.ValuationMethod
import java.math.BigDecimal
import java.time.LocalDate

/** A row read and checked on its own; the platform and duplicate rules (C5, C6) need the whole file. */
data class RowCheck(
    val line: Int,
    val name: String,
    val categoryName: String,
    val platformName: String,
    val platformTypeText: String,
    val input: NewAssetInput,
    val errors: List<RowError>,
)

/**
 * C2–C4: reads a row into the asset form's input and checks it with the form's own rules ([AssetValidation]). The
 * CSV adds only what a file can get wrong: missing or badly written cells, and names that match nothing.
 */
object ImportValidator {
    /** Stands in for a cell already reported, so the form's rules do not report it again. */
    private const val REPORTED = "1"

    fun check(
        row: CsvRow,
        header: ImportHeader,
        categories: List<AssetCategory>,
        today: LocalDate,
    ): RowCheck {
        fun cell(column: ImportColumn) = header.cell(row, column)
        val cellErrors = mutableMapOf<ImportColumn, RowError>()
        val categoryText = cell(ImportColumn.CATEGORY)
        val category = categoryOf(categoryText, categories)
        val methodText = cell(ImportColumn.METHOD)
        // An empty or unreadable method falls back to the group's own; the unreadable one is reported below.
        val method = CsvVocabulary.methodOf(methodText) ?: category?.defaultMethod ?: ValuationMethod.TOTAL_VALUE
        val unitText = cell(ImportColumn.UNIT)
        val quantityPrice = method == ValuationMethod.QUANTITY_PRICE
        val unit =
            when {
                !quantityPrice -> null
                unitText.isEmpty() -> category?.units?.singleOrNull()
                else -> CsvVocabulary.unitOf(unitText)
            }

        fun number(
            column: ImportColumn,
            needed: Boolean,
            missing: RowError?,
        ): String {
            val text = cell(column)
            if (!needed) return ""
            if (text.isEmpty()) {
                if (missing == null) return ""
                cellErrors[column] = missing
                return REPORTED
            }
            val number = CsvNumber.parse(text) ?: return REPORTED.also { cellErrors[column] = RowError.BadNumber(text) }
            return formText(number)
        }
        val quantity = number(ImportColumn.QUANTITY, quantityPrice, RowError.QuantityMissing)
        val unitPrice = number(ImportColumn.PRICE, quantityPrice, RowError.PriceMissing)
        val totalValue = number(ImportColumn.VALUE, !quantityPrice, RowError.ValueMissing)
        val costBasis = number(ImportColumn.COST_BASIS, true, null)
        val dateText = cell(ImportColumn.DATE)
        val date =
            if (dateText.isEmpty()) {
                today
            } else {
                CsvDate.parse(dateText)
                    ?: today.also { cellErrors[ImportColumn.DATE] = RowError.BadDate(dateText) }
            }
        val platformName = NameNormalizer.displayName(cell(ImportColumn.PLATFORM))
        val input =
            NewAssetInput(
                name = cell(ImportColumn.NAME),
                categoryId = category?.id.orEmpty(),
                platformId = null,
                valuationMethod = method,
                unit = unit,
                quantity = quantity,
                unitPrice = unitPrice,
                totalValue = totalValue,
                valuationDate = date,
                costBasis = costBasis,
                note = cell(ImportColumn.NOTE),
            )
        val form = AssetValidation.validate(input.copy(platformId = platformName.ifEmpty { null }), category, today)
        val categoryName = category?.let { CsvVocabulary.categoryName(it.id) ?: it.name } ?: categoryText

        fun fromForm(
            error: AssetError,
            reported: RowError,
        ) = reported.takeIf { error in form }
        // One sentence per cell, in the order of the columns.
        val all =
            listOfNotNull(
                fromForm(AssetError.NameEmpty, RowError.NameEmpty),
                fromForm(AssetError.NameTooLong, RowError.NameTooLong),
                fromForm(
                    AssetError.CategoryUnknown,
                    if (categoryText.isEmpty()) RowError.CategoryMissing else RowError.UnknownCategory(categoryText),
                ),
                fromForm(AssetError.CategoryUnavailable, RowError.ArchivedCategory(categoryName)),
                fromForm(AssetError.PlatformMissing, RowError.PlatformMissing),
                RowError.BadMethod(methodText).takeIf {
                    methodText.isNotEmpty() &&
                        CsvVocabulary.methodOf(methodText) == null
                },
                fromForm(AssetError.MethodNotAllowed, RowError.MethodNotAllowed(categoryName)),
                fromForm(
                    AssetError.UnitInvalid,
                    if (unitText.isEmpty()) RowError.UnitMissing else RowError.BadUnit(unitText),
                ),
                cellErrors[ImportColumn.QUANTITY],
                fromForm(AssetError.QuantityInvalid, RowError.QuantityInvalid),
                fromForm(AssetError.QuantityTooPrecise, RowError.QuantityTooPrecise),
                cellErrors[ImportColumn.PRICE],
                fromForm(AssetError.PriceInvalid, RowError.PriceInvalid),
                cellErrors[ImportColumn.VALUE],
                fromForm(AssetError.AmountInvalid, RowError.ValueInvalid),
                cellErrors[ImportColumn.COST_BASIS],
                fromForm(AssetError.CostBasisInvalid, RowError.CostBasisInvalid),
                fromForm(AssetError.NoteTooLong, RowError.NoteTooLong),
                cellErrors[ImportColumn.DATE],
                fromForm(AssetError.DateInFuture, RowError.DateInFuture),
            )
        return RowCheck(
            line = row.line,
            name = NameNormalizer.displayName(input.name),
            categoryName = categoryName,
            platformName = platformName,
            platformTypeText = cell(ImportColumn.PLATFORM_TYPE),
            input = input,
            errors = all,
        )
    }

    /** C4: default groups by their Vietnamese name, own groups by theirs; both by name key. */
    private fun categoryOf(
        text: String,
        categories: List<AssetCategory>,
    ): AssetCategory? {
        if (text.isEmpty()) return null
        val defaultId = CsvVocabulary.defaultCategoryIdOf(text)
        val key = NameNormalizer.key(text)
        return categories.firstOrNull { category ->
            if (category.isDefault) category.id == defaultId else category.name?.let(NameNormalizer::key) == key
        }
    }

    /** "1234567" or "1,5": what [com.aha.wealth.domain.asset.DecimalInput] reads back to the same number. */
    private fun formText(number: BigDecimal) = number.toPlainString().replace('.', ',')
}
