package com.aha.wealth.data.asset

import com.aha.wealth.core.common.NameNormalizer
import com.aha.wealth.domain.asset.Asset
import com.aha.wealth.domain.asset.AssetStatus
import com.aha.wealth.domain.asset.AssetTimeline
import com.aha.wealth.domain.asset.AssetUnit
import com.aha.wealth.domain.asset.AssetValueOn
import com.aha.wealth.domain.asset.AssetWithValue
import com.aha.wealth.domain.asset.DatedValue
import com.aha.wealth.domain.asset.Valuation
import com.aha.wealth.domain.asset.ValuationMethod
import com.aha.wealth.domain.asset.ValuationSource
import java.math.BigDecimal
import java.time.LocalDate

internal fun AssetEntity.toDomain() =
    Asset(
        id = id,
        name = name,
        categoryId = categoryId,
        platformId = platformId,
        valuationMethod = ValuationMethod.valueOf(valuationMethod),
        unit = unit?.let(AssetUnit::valueOf),
        currency = currency,
        costBasis = costBasis?.let(::BigDecimal),
        note = note,
        status = AssetStatus.valueOf(status),
        stoppedAt = stoppedAt,
        createdAt = createdAt,
        updatedAt = updatedAt,
    )

internal fun Asset.toEntity() =
    AssetEntity(
        id = id,
        name = name,
        nameKey = NameNormalizer.key(name),
        categoryId = categoryId,
        platformId = platformId,
        valuationMethod = valuationMethod.name,
        unit = unit?.name,
        currency = currency,
        costBasis = costBasis?.toPlainString(),
        note = note,
        status = status.name,
        stoppedAt = stoppedAt,
        createdAt = createdAt,
        updatedAt = updatedAt,
    )

internal fun ValuationEntity.toDomain() =
    Valuation(
        id = id,
        assetId = assetId,
        valuationDate = LocalDate.ofEpochDay(valuationDate),
        quantity = quantity?.let(::BigDecimal),
        unitPrice = unitPrice?.let(::BigDecimal),
        value = BigDecimal(value),
        currency = currency,
        source = ValuationSource.valueOf(source),
        createdAt = createdAt,
        quickUpdateId = quickUpdateId,
    )

internal fun Valuation.toEntity() =
    ValuationEntity(
        id = id,
        assetId = assetId,
        valuationDate = valuationDate.toEpochDay(),
        quantity = quantity?.toPlainString(),
        unitPrice = unitPrice?.toPlainString(),
        value = value.toPlainString(),
        currency = currency,
        source = source.name,
        createdAt = createdAt,
        quickUpdateId = quickUpdateId,
    )

internal fun AssetWithCurrentValuation.toDomain() = AssetWithValue(asset.toDomain(), current.toDomain())

internal fun AssetValueOnRow.toDomain() =
    AssetValueOn(assetId, AssetStatus.valueOf(status), stoppedAt, BigDecimal(value))

/** Groups the sorted rows of [VALUATION_TIMELINE] by asset; each asset keeps its valuations' order. */
internal fun List<AssetTimelineRow>.toTimelines(): List<AssetTimeline> =
    groupBy { it.assetId }.map { (assetId, rows) ->
        val first = rows.first()
        AssetTimeline(
            assetId,
            AssetStatus.valueOf(first.status),
            first.stoppedAt,
            rows.map { DatedValue(LocalDate.ofEpochDay(it.valuationDate), BigDecimal(it.value)) },
        )
    }
