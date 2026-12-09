package com.aha.wealth.domain.csvimport

import com.aha.wealth.core.common.Clock
import com.aha.wealth.core.common.IdGenerator
import com.aha.wealth.core.common.NameNormalizer
import com.aha.wealth.domain.asset.Asset
import com.aha.wealth.domain.asset.AssetStatus
import com.aha.wealth.domain.asset.Currencies
import com.aha.wealth.domain.asset.Valuation
import com.aha.wealth.domain.asset.ValuationSource
import com.aha.wealth.domain.platform.Platform
import com.aha.wealth.domain.platform.PlatformStatus
import javax.inject.Inject

/**
 * C7, C8: saves a preview without errors in one go: the new platforms, then for each row one tracked asset and its
 * first valuation from the file. Never changes what is already saved. Returns how many assets were added.
 */
class CommitImportUseCase @Inject constructor(
    private val repository: ImportRepository,
    private val idGenerator: IdGenerator,
    private val clock: Clock,
) {
    suspend operator fun invoke(preview: ImportPreview.Rows): Int {
        if (!preview.isReady) return 0
        val now = clock.nowMillis()
        val created =
            preview.newPlatforms.map {
                Platform(idGenerator.newId(), it.name, it.type, null, PlatformStatus.ACTIVE, null, now, now)
            }
        val createdIds = created.associate { NameNormalizer.key(it.name) to it.id }
        val assets = mutableListOf<Asset>()
        val valuations = mutableListOf<Valuation>()
        preview.rows.forEach { row ->
            val input = row.input
            val asset =
                Asset(
                    id = idGenerator.newId(),
                    name = row.name,
                    categoryId = input.categoryId,
                    platformId = row.platformId ?: createdIds.getValue(NameNormalizer.key(row.platformName)),
                    valuationMethod = input.valuationMethod,
                    unit = input.unit,
                    currency = Currencies.VND,
                    costBasis = ImportAmounts.costBasis(input),
                    note = input.note.trim().ifEmpty { null },
                    status = AssetStatus.TRACKED,
                    stoppedAt = null,
                    createdAt = now,
                    updatedAt = now,
                )
            assets += asset
            valuations +=
                Valuation(
                    id = idGenerator.newId(),
                    assetId = asset.id,
                    valuationDate = input.valuationDate,
                    quantity = row.quantity,
                    unitPrice = row.unitPrice,
                    value = checkNotNull(row.value),
                    currency = Currencies.VND,
                    source = ValuationSource.CSV_IMPORT,
                    createdAt = now,
                )
        }
        repository.saveAll(created, assets, valuations)
        return assets.size
    }
}
