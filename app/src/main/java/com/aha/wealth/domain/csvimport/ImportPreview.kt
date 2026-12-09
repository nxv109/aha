package com.aha.wealth.domain.csvimport

import com.aha.wealth.domain.asset.AssetUnit
import com.aha.wealth.domain.asset.NewAssetInput
import com.aha.wealth.domain.platform.PlatformType
import java.math.BigDecimal

/** I-S2: a file that could not be read at all, or its rows with what is wrong in each (C1–C6). */
sealed interface ImportPreview {
    data class Failed(
        val error: FileError,
    ) : ImportPreview

    data class Rows(
        /** Rows with errors first, then the others, each group by line. */
        val rows: List<PreviewRow>,
        val newPlatforms: List<NewPlatform>,
    ) : ImportPreview {
        val errorCount: Int get() = rows.count { it.errors.isNotEmpty() }

        val isReady: Boolean get() = errorCount == 0

        /** The value of every row; only meaningful when [isReady]. */
        val total: BigDecimal get() = rows.mapNotNull { it.value }.fold(BigDecimal.ZERO, BigDecimal::add)
    }
}

data class NewPlatform(
    val name: String,
    val type: PlatformType,
)

data class PreviewRow(
    val line: Int,
    val name: String,
    val categoryName: String,
    val platformName: String,
    val isNewPlatform: Boolean,
    /** Amounts are known unless an amount cell of the row is wrong. */
    val quantity: BigDecimal?,
    val unit: AssetUnit?,
    val unitPrice: BigDecimal?,
    val value: BigDecimal?,
    val errors: List<RowError>,
    internal val input: NewAssetInput,
    /** The platform the row goes to: an existing id, or null for a [NewPlatform] of the same name. */
    internal val platformId: String?,
)
