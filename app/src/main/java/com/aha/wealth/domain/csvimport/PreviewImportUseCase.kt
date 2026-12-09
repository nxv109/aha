package com.aha.wealth.domain.csvimport

import com.aha.wealth.core.common.Clock
import com.aha.wealth.core.common.DefaultDispatcher
import com.aha.wealth.core.common.NameNormalizer
import com.aha.wealth.domain.asset.AssetCategoryRepository
import com.aha.wealth.domain.asset.AssetRepository
import com.aha.wealth.domain.platform.PlatformError
import com.aha.wealth.domain.platform.PlatformRepository
import com.aha.wealth.domain.platform.PlatformStatus
import com.aha.wealth.domain.platform.PlatformType
import com.aha.wealth.domain.platform.PlatformValidation
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import java.time.Instant
import java.time.ZoneId
import javax.inject.Inject

/** I-S2: reads a file into rows and checks each against the file (C1–C4) and what is already saved (C5, C6). */
class PreviewImportUseCase @Inject constructor(
    private val categories: AssetCategoryRepository,
    private val platforms: PlatformRepository,
    private val assets: AssetRepository,
    private val clock: Clock,
    private val zoneId: ZoneId,
    @param:DefaultDispatcher private val dispatcher: CoroutineDispatcher,
) {
    /** C11: up to 500 rows are checked away from the main thread. */
    suspend operator fun invoke(read: CsvReadResult): ImportPreview = withContext(dispatcher) { check(read) }

    private suspend fun check(read: CsvReadResult): ImportPreview {
        val table =
            when (read) {
                CsvReadResult.NotUtf8 -> return ImportPreview.Failed(FileError.NotUtf8)
                CsvReadResult.Unreadable -> return ImportPreview.Failed(FileError.Unreadable)
                CsvReadResult.TooLarge -> return ImportPreview.Failed(FileError.TooLarge)
                is CsvReadResult.Table -> read
            }
        val ready =
            when (val header = ImportHeader.read(table.rows)) {
                is HeaderResult.Failed -> return ImportPreview.Failed(header.error)
                is HeaderResult.Ready -> header
            }
        val today = Instant.ofEpochMilli(clock.nowMillis()).atZone(zoneId).toLocalDate()
        val groups = categories.observeAll().first()
        val checks = ready.rows.map { ImportValidator.check(it, ready.header, groups, today) }
        val newPlatforms = linkedMapOf<String, NewPlatform>()
        val firstLineOf = mutableMapOf<Pair<String, String>, Int>()
        val rows =
            checks.map { check ->
                val platformKey = NameNormalizer.key(check.platformName)
                val existing = if (platformKey.isEmpty()) null else platforms.findByNameKey(platformKey)
                val errors = check.errors.toMutableList()
                if (platformKey.isNotEmpty()) {
                    when {
                        existing?.status == PlatformStatus.ARCHIVED -> {
                            errors +=
                                RowError.ArchivedPlatform(existing.name)
                        }

                        existing == null -> {
                            newPlatformError(check)?.let(errors::add)
                        }
                    }
                }
                val type = CsvVocabulary.platformTypeOf(check.platformTypeText)
                if (existing == null && platformKey.isNotEmpty() &&
                    (check.platformTypeText.isEmpty() || type != null)
                ) {
                    newPlatforms.getOrPut(platformKey) { NewPlatform(check.platformName, type ?: PlatformType.OTHER) }
                }
                val nameKey = NameNormalizer.key(check.name)
                if (nameKey.isNotEmpty() && platformKey.isNotEmpty()) {
                    val earlier = firstLineOf.getOrPut(nameKey to platformKey) { check.line }
                    when {
                        earlier != check.line -> {
                            errors += RowError.DuplicateOf(earlier)
                        }

                        existing?.status == PlatformStatus.ACTIVE &&
                            assets.findTrackedByName(existing.id, nameKey) != null -> {
                            errors += RowError.NameTaken
                        }
                    }
                }
                previewRow(check, existing?.id, existing == null && platformKey.isNotEmpty(), errors)
            }
        return ImportPreview.Rows(
            rows.sortedWith(compareBy({ it.errors.isEmpty() }, { it.line })),
            newPlatforms.values.toList(),
        )
    }

    /** C5: a platform the file creates must have a valid name (F-001) and, when given, a known type. */
    private fun newPlatformError(check: RowCheck): RowError? =
        when {
            PlatformValidation.validate(check.platformName, null) == PlatformError.NameTooLong -> {
                RowError.PlatformNameTooLong
            }

            check.platformTypeText.isNotEmpty() && CsvVocabulary.platformTypeOf(check.platformTypeText) == null -> {
                RowError.BadPlatformType(check.platformTypeText)
            }

            else -> {
                null
            }
        }

    /** I-S2 shows a row's amounts, errors or not, unless an amount cell or the method they follow is wrong. */
    private fun amountsKnown(errors: List<RowError>) =
        errors.none { it is RowError.BadNumber || it is RowError.BadMethod || it in AMOUNT_ERRORS }

    private fun previewRow(
        check: RowCheck,
        platformId: String?,
        isNewPlatform: Boolean,
        errors: List<RowError>,
    ): PreviewRow {
        val valid = amountsKnown(errors)
        return PreviewRow(
            line = check.line,
            name = check.name,
            categoryName = check.categoryName,
            platformName = check.platformName,
            isNewPlatform = isNewPlatform,
            quantity = if (valid) ImportAmounts.quantity(check.input) else null,
            unit = check.input.unit,
            unitPrice = if (valid) ImportAmounts.unitPrice(check.input) else null,
            value = if (valid) ImportAmounts.value(check.input) else null,
            errors = errors,
            input = check.input,
            platformId = platformId,
        )
    }

    private companion object {
        val AMOUNT_ERRORS =
            setOf(
                RowError.QuantityMissing,
                RowError.QuantityInvalid,
                RowError.QuantityTooPrecise,
                RowError.PriceMissing,
                RowError.PriceInvalid,
                RowError.ValueMissing,
                RowError.ValueInvalid,
            )
    }
}
