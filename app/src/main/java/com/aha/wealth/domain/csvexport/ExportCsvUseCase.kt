package com.aha.wealth.domain.csvexport

import com.aha.wealth.core.common.Clock
import com.aha.wealth.core.common.DefaultDispatcher
import com.aha.wealth.domain.asset.AssetCategoryRepository
import com.aha.wealth.domain.asset.AssetRepository
import com.aha.wealth.domain.platform.PlatformRepository
import com.aha.wealth.domain.transaction.TransactionRepository
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import java.time.Instant
import java.time.ZoneId
import javax.inject.Inject

sealed interface ExportResult {
    data class Written(
        val files: Int,
    ) : ExportResult

    data object Failed : ExportResult
}

/** F-020: the assets, valuations and (when there are any) transactions as CSV files in one folder (C9, C10). */
class ExportCsvUseCase @Inject constructor(
    private val categories: AssetCategoryRepository,
    private val platforms: PlatformRepository,
    private val assets: AssetRepository,
    private val transactions: TransactionRepository,
    private val folder: CsvFolder,
    private val clock: Clock,
    private val zoneId: ZoneId,
    @param:DefaultDispatcher private val dispatcher: CoroutineDispatcher,
) {
    /** E-S1 says how many files the export writes before the folder is picked. */
    suspend fun fileCount(): Int = if (transactions.observeAll().first().isEmpty()) 2 else 3

    /** C11: the rows are read, sorted and written away from the main thread. */
    suspend operator fun invoke(folderRef: String): ExportResult = withContext(dispatcher) { export(folderRef) }

    private suspend fun export(folderRef: String): ExportResult {
        val data = load()
        val tables = ExportTables(data)
        val day = Instant.ofEpochMilli(clock.nowMillis()).atZone(zoneId).toLocalDate()
        val files =
            buildList {
                add(CsvFile("aha-tai-san-$day.csv", tables.assets()))
                add(CsvFile("aha-moc-dinh-gia-$day.csv", tables.valuations()))
                // The transaction log is optional (F-013): no transactions, no empty file.
                if (data.transactions.isNotEmpty()) add(CsvFile("aha-giao-dich-$day.csv", tables.transactions()))
            }
        return if (folder.write(folderRef, files)) ExportResult.Written(files.size) else ExportResult.Failed
    }

    private suspend fun load(): ExportData {
        val current = assets.observeAll().first()
        return ExportData(
            categories = categories.observeAll().first(),
            platforms = platforms.observeAll().first(),
            assets = current,
            valuations = current.flatMap { assets.observeValuations(it.asset.id).first() },
            transactions = transactions.observeAll().first(),
            zoneId = zoneId,
        )
    }
}
