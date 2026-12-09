package com.aha.wealth.domain.csvexport

import com.aha.wealth.domain.asset.AssetCategory
import com.aha.wealth.domain.asset.AssetStatus
import com.aha.wealth.domain.asset.AssetUnit
import com.aha.wealth.domain.asset.DefaultAssetCategories
import com.aha.wealth.domain.asset.InMemoryAssetCategoryRepository
import com.aha.wealth.domain.asset.InMemoryAssetRepository
import com.aha.wealth.domain.asset.ValuationMethod
import com.aha.wealth.domain.asset.ValuationSource
import com.aha.wealth.domain.asset.storedAsset
import com.aha.wealth.domain.asset.testPlatform
import com.aha.wealth.domain.asset.testZone
import com.aha.wealth.domain.platform.InMemoryPlatformRepository
import com.aha.wealth.domain.transaction.AssetTransaction
import com.aha.wealth.domain.transaction.InMemoryTransactionRepository
import com.aha.wealth.domain.transaction.TransactionStatus
import com.aha.wealth.domain.transaction.TransactionType
import com.aha.wealth.domain.transaction.sampleValuation
import com.aha.wealth.domain.transaction.testTransaction
import com.aha.wealth.testing.HeldDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.math.BigDecimal
import java.time.Instant
import java.time.LocalDate

class ExportCsvUseCaseTest {
    private val crypto =
        AssetCategory(
            "crypto",
            ValuationMethod.TOTAL_VALUE,
            emptyList(),
            isDefault = false,
            name = "Tiền số",
            sortOrder = 10,
        )
    private val categories = InMemoryAssetCategoryRepository(DefaultAssetCategories.all + crypto)
    private val platforms =
        InMemoryPlatformRepository(listOf(testPlatform("vcb", "Vietcombank"), testPlatform("tcbs", "TCBS")))

    private val fpt =
        storedAsset("fpt", "FPT", platformId = "tcbs").copy(costBasis = BigDecimal("80000000"), note = "Lướt; sóng")
    private val ring =
        storedAsset("ring", "Vàng nhẫn").copy(categoryId = "gold", unit = AssetUnit.CHI)
    private val oldDeposit =
        storedAsset("old", "Sổ cũ", status = AssetStatus.STOPPED).copy(
            categoryId = "deposit",
            valuationMethod = ValuationMethod.TOTAL_VALUE,
            unit = null,
            stoppedAt = Instant.parse("2026-11-20T03:00:00Z").toEpochMilli(),
        )
    private val coin =
        storedAsset(
            "coin",
            "Ví lạnh",
        ).copy(categoryId = "crypto", valuationMethod = ValuationMethod.TOTAL_VALUE, unit = null)

    private val assets =
        InMemoryAssetRepository(
            listOf(fpt, ring, oldDeposit, coin),
            listOf(
                sampleValuation("fpt", "85000000", quantity = "1000", unitPrice = "85000"),
                sampleValuation(
                    "ring",
                    "3500000",
                    quantity = "0.5",
                    unitPrice = "7000000",
                    date = LocalDate.of(2026, 11, 1),
                ).copy(id = "v-ring-1"),
                sampleValuation(
                    "ring",
                    "3750000",
                    quantity = "0.5",
                    unitPrice = "7500000",
                    date = LocalDate.of(2026, 12, 1),
                ).copy(id = "v-ring-2", source = ValuationSource.CSV_IMPORT),
                sampleValuation("old", "1234567", date = LocalDate.of(2026, 10, 1)),
                sampleValuation("coin", "5000000").copy(source = ValuationSource.API),
            ),
        )

    private val written = mutableListOf<CsvFile>()
    private var folderWorks = true
    private val folder =
        object : CsvFolder {
            override suspend fun write(
                folderRef: String,
                files: List<CsvFile>,
            ): Boolean {
                if (folderWorks) written += files
                return folderWorks
            }
        }

    private val clock =
        object : com.aha.wealth.core.common.Clock {
            override fun nowMillis() = Instant.parse("2026-12-09T03:00:00Z").toEpochMilli()
        }

    private fun exportWith(vararg transactions: AssetTransaction) =
        ExportCsvUseCase(
            categories,
            platforms,
            assets,
            InMemoryTransactionRepository(assets, transactions.toList()),
            folder,
            clock,
            testZone,
            Dispatchers.Unconfined,
        )

    private val export = exportWith()

    private fun file(prefix: String) = written.single { it.name.startsWith(prefix) }

    @Test
    fun theFilesAreBuiltOnTheBackgroundDispatcherAwayFromTheCaller() =
        runTest {
            val background = HeldDispatcher()
            val offMain =
                ExportCsvUseCase(
                    categories,
                    platforms,
                    assets,
                    InMemoryTransactionRepository(assets, emptyList()),
                    folder,
                    clock,
                    testZone,
                    background,
                )

            val result = async { offMain("content://folder") }
            runCurrent()
            assertFalse(result.isCompleted)
            assertTrue(written.isEmpty())

            background.runAll()
            assertEquals(ExportResult.Written(2), result.await())
        }

    @Test
    fun withoutTransactionsTwoFilesAreWritten() =
        runTest {
            assertEquals(2, export.fileCount())

            assertEquals(ExportResult.Written(2), export("content://folder"))

            assertEquals(
                listOf("aha-tai-san-2026-12-09.csv", "aha-moc-dinh-gia-2026-12-09.csv"),
                written.map { it.name },
            )
        }

    @Test
    fun theAssetFileHasEveryAssetInGroupOrderWithPlainNumbersAndIsoDates() =
        runTest {
            export("content://folder")

            assertEquals(
                listOf(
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
                    ),
                    listOf(
                        "Sổ cũ",
                        "Tiền gửi",
                        "Vietcombank",
                        "Tổng giá trị",
                        "",
                        "",
                        "",
                        "1234567",
                        "2026-10-01",
                        "",
                        "Đã ngừng theo dõi",
                        "2026-11-20",
                        "",
                    ),
                    listOf(
                        "Vàng nhẫn",
                        "Vàng",
                        "Vietcombank",
                        "Số lượng × giá",
                        "chỉ",
                        "0,5",
                        "7500000",
                        "3750000",
                        "2026-12-01",
                        "",
                        "Đang theo dõi",
                        "",
                        "",
                    ),
                    listOf(
                        "FPT",
                        "Cổ phiếu",
                        "TCBS",
                        "Số lượng × giá",
                        "cổ phiếu",
                        "1000",
                        "85000",
                        "85000000",
                        "2026-12-01",
                        "80000000",
                        "Đang theo dõi",
                        "",
                        "Lướt; sóng",
                    ),
                    listOf(
                        "Ví lạnh",
                        "Tiền số",
                        "Vietcombank",
                        "Tổng giá trị",
                        "",
                        "",
                        "",
                        "5000000",
                        "2026-12-01",
                        "",
                        "Đang theo dõi",
                        "",
                        "",
                    ),
                ),
                file("aha-tai-san").rows,
            )
        }

    @Test
    fun theValuationFileListsEveryValuationByAssetThenDateWithItsSource() =
        runTest {
            export("content://folder")

            assertEquals(
                listOf(
                    listOf("Tài sản", "Nền tảng", "Ngày định giá", "Số lượng", "Giá", "Giá trị", "Nguồn"),
                    listOf("Sổ cũ", "Vietcombank", "2026-10-01", "", "", "1234567", "nhập tay"),
                    listOf("Vàng nhẫn", "Vietcombank", "2026-11-01", "0,5", "7000000", "3500000", "nhập tay"),
                    listOf("Vàng nhẫn", "Vietcombank", "2026-12-01", "0,5", "7500000", "3750000", "nhập file"),
                    listOf("FPT", "TCBS", "2026-12-01", "1000", "85000", "85000000", "nhập tay"),
                    listOf("Ví lạnh", "Vietcombank", "2026-12-01", "", "", "5000000", "API"),
                ),
                file("aha-moc-dinh-gia").rows,
            )
        }

    @Test
    fun withTransactionsAThirdFileListsThemByDateIncludingCanceledOnes() =
        runTest {
            val export =
                exportWith(
                    testTransaction(
                        TransactionType.BUY,
                        "8515000",
                        id = "buy",
                        date = LocalDate.of(2026, 12, 2),
                        quantity = "100",
                        unitPrice = "85000",
                        fee = "15000",
                        externalMoney = true,
                        costDelta = "8515000",
                        createdAt = 5L,
                    ),
                    testTransaction(
                        TransactionType.WITHDRAW,
                        "1000000",
                        id = "out",
                        assetId = "old",
                        date = LocalDate.of(2026, 11, 15),
                        note = "Rút bớt",
                        status = TransactionStatus.CANCELED,
                    ),
                    testTransaction(
                        TransactionType.TRANSFER,
                        "2000000",
                        id = "move",
                        assetId = "old",
                        counterAssetId = "fpt",
                        date = LocalDate.of(2026, 12, 2),
                        createdAt = 6L,
                    ),
                )

            assertEquals(3, export.fileCount())
            assertEquals(ExportResult.Written(3), export("content://folder"))

            assertEquals("aha-giao-dich-2026-12-09.csv", written.last().name)
            assertEquals(
                listOf(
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
                    ),
                    listOf(
                        "2026-11-15",
                        "Rút tiền",
                        "Sổ cũ",
                        "Vietcombank",
                        "",
                        "",
                        "",
                        "",
                        "1000000",
                        "Không tính",
                        "",
                        "Đã huỷ",
                        "Rút bớt",
                    ),
                    listOf(
                        "2026-12-02",
                        "Mua",
                        "FPT",
                        "TCBS",
                        "",
                        "100",
                        "85000",
                        "15000",
                        "8515000",
                        "Nạp",
                        "8515000",
                        "Hiệu lực",
                        "",
                    ),
                    listOf(
                        "2026-12-02",
                        "Chuyển nội bộ",
                        "Sổ cũ",
                        "Vietcombank",
                        "FPT",
                        "",
                        "",
                        "",
                        "2000000",
                        "Không tính",
                        "",
                        "Hiệu lực",
                        "",
                    ),
                ),
                file("aha-giao-dich").rows,
            )
        }

    @Test
    fun aFolderThatCannotBeWrittenFails() =
        runTest {
            folderWorks = false

            assertEquals(ExportResult.Failed, export("content://folder"))
            assertTrue(written.isEmpty())
        }
}
