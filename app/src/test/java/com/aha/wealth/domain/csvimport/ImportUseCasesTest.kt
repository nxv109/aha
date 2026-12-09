package com.aha.wealth.domain.csvimport

import com.aha.wealth.core.common.NameNormalizer
import com.aha.wealth.domain.asset.Asset
import com.aha.wealth.domain.asset.AssetStatus
import com.aha.wealth.domain.asset.AssetUnit
import com.aha.wealth.domain.asset.InMemoryAssetCategoryRepository
import com.aha.wealth.domain.asset.InMemoryAssetRepository
import com.aha.wealth.domain.asset.Valuation
import com.aha.wealth.domain.asset.ValuationMethod
import com.aha.wealth.domain.asset.ValuationSource
import com.aha.wealth.domain.asset.fixedAssetClock
import com.aha.wealth.domain.asset.sequentialIds
import com.aha.wealth.domain.asset.storedAsset
import com.aha.wealth.domain.asset.testPlatform
import com.aha.wealth.domain.asset.testToday
import com.aha.wealth.domain.asset.testZone
import com.aha.wealth.domain.platform.InMemoryPlatformRepository
import com.aha.wealth.domain.platform.Platform
import com.aha.wealth.domain.platform.PlatformStatus
import com.aha.wealth.domain.platform.PlatformType
import com.aha.wealth.testing.HeldDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.math.BigDecimal

class ImportUseCasesTest {
    private val title = ImportColumn.entries.joinToString(";") { it.title }

    private val platforms =
        InMemoryPlatformRepository(
            listOf(
                testPlatform("vcb", "Vietcombank"),
                testPlatform("old", "Ngân hàng cũ", status = PlatformStatus.ARCHIVED),
            ),
        )
    private val assets =
        InMemoryAssetRepository(
            listOf(
                storedAsset("kept", "Sổ đang giữ", platformId = "vcb"),
                storedAsset("gone", "Sổ đã tất toán", platformId = "vcb", status = AssetStatus.STOPPED),
            ),
        )
    private val preview =
        PreviewImportUseCase(
            InMemoryAssetCategoryRepository(),
            platforms,
            assets,
            fixedAssetClock,
            testZone,
            Dispatchers.Unconfined,
        )

    /** Writes what the import repository gets into the in-memory repositories, all or nothing. */
    private val written =
        object : ImportRepository {
            override suspend fun saveAll(
                platforms: List<Platform>,
                assets: List<Asset>,
                valuations: List<Valuation>,
            ) {
                platforms.forEach { this@ImportUseCasesTest.platforms.insert(it) }
                assets.zip(valuations).forEach { (asset, valuation) ->
                    this@ImportUseCasesTest.assets.create(asset, valuation)
                }
            }
        }
    private val commit = CommitImportUseCase(written, sequentialIds(), fixedAssetClock)

    private suspend fun previewOf(vararg lines: String): ImportPreview {
        val text = (listOf(title) + lines).joinToString("\n")
        val rows = text.lines().mapIndexed { index, line -> CsvRow(index + 1, line.split(";")) }
        return preview(CsvReadResult.Table(rows))
    }

    private suspend fun rowsOf(vararg lines: String) = previewOf(*lines) as ImportPreview.Rows

    private val template =
        arrayOf(
            "Sổ tiết kiệm 12 tháng;Tiền gửi;Vietcombank;Ngân hàng;Tổng giá trị;;;;200.000.000;;Đáo hạn 06/2027;",
            "FPT;Cổ phiếu;TCBS;Công ty chứng khoán;Số lượng × giá;cổ phiếu;1.000;85.000;;80.000.000;;",
            "Vàng nhẫn;Vàng;Két nhà;Tiền mặt/Két;Số lượng × giá;chỉ;2;7.500.000;;;;",
        )

    @Test
    fun theTemplateIsReadyWithTwoNewPlatformsAndItsTotal() =
        runTest {
            val rows = rowsOf(*template)

            assertTrue(rows.isReady)
            assertEquals(
                listOf(NewPlatform("TCBS", PlatformType.SECURITIES), NewPlatform("Két nhà", PlatformType.CASH)),
                rows.newPlatforms,
            )
            assertEquals(BigDecimal("300000000"), rows.total)
            assertEquals(listOf(false, true, true), rows.rows.map { it.isNewPlatform })
            val fpt = rows.rows[1]
            assertEquals(BigDecimal("1000"), fpt.quantity)
            assertEquals(AssetUnit.SHARE, fpt.unit)
            assertEquals(BigDecimal("85000"), fpt.unitPrice)
            assertEquals(BigDecimal("85000000"), fpt.value)
        }

    @Test
    fun rowsAreCheckedOnTheBackgroundDispatcherAwayFromTheCaller() =
        runTest {
            val background = HeldDispatcher()
            val offMain =
                PreviewImportUseCase(
                    InMemoryAssetCategoryRepository(),
                    platforms,
                    assets,
                    fixedAssetClock,
                    testZone,
                    background,
                )
            val rows = (listOf(title) + template).mapIndexed { index, line -> CsvRow(index + 1, line.split(";")) }

            val result = async { offMain(CsvReadResult.Table(rows)) }
            runCurrent()
            assertFalse(result.isCompleted)

            background.runAll()
            assertTrue((result.await() as ImportPreview.Rows).isReady)
        }

    @Test
    fun aFileThatCannotBeReadIsOneError() =
        runTest {
            assertEquals(ImportPreview.Failed(FileError.NotUtf8), preview(CsvReadResult.NotUtf8))
            assertEquals(ImportPreview.Failed(FileError.Unreadable), preview(CsvReadResult.Unreadable))
            assertEquals(ImportPreview.Failed(FileError.TooLarge), preview(CsvReadResult.TooLarge))
            assertEquals(ImportPreview.Failed(FileError.Empty), previewOf())
        }

    @Test
    fun manyRowsOnOneNewPlatformMakeItOnceWithTheTypeOfTheFirstOrOther() =
        runTest {
            val rows =
                rowsOf(
                    "Quỹ A;Quỹ mở;VPS;;;;;;10.000.000;;;",
                    "Quỹ B;Quỹ mở;vps;Công ty chứng khoán;;;;;20.000.000;;;",
                )

            assertEquals(listOf(NewPlatform("VPS", PlatformType.OTHER)), rows.newPlatforms)
            assertEquals(2, commit(rows))
            assertEquals(1, platforms.all.count { NameNormalizer.key(it.name) == "vps" })
        }

    @Test
    fun aRowWithErrorsStillShowsItsAmountsWhenItsAmountCellsAreRight() =
        runTest {
            val rows =
                rowsOf(
                    "Ví lạnh;Crypto;Vietcombank;;;;;;5.000.000;;;",
                    "FPT;Cổ phiếu;ngân hàng cũ;;;cổ phiếu;100;85.000;;;;",
                    "Bitcoin;Crypto;Vietcombank;;;;;;1000.5;;;",
                ).rows
            val unknownGroup = rows.single { it.line == 2 }
            val archivedPlatform = rows.single { it.line == 3 }
            val badNumber = rows.single { it.line == 4 }

            assertEquals(BigDecimal("5000000"), unknownGroup.value)
            assertEquals(BigDecimal("100"), archivedPlatform.quantity)
            assertEquals(BigDecimal("85000"), archivedPlatform.unitPrice)
            assertEquals(BigDecimal("8500000"), archivedPlatform.value)
            assertEquals(null, badNumber.value)
        }

    @Test
    fun anArchivedPlatformABadTypeOrALongNewNameIsAnError() =
        runTest {
            val rows =
                rowsOf(
                    "Sổ A;Tiền gửi;ngân hàng cũ;;;;;;1;;;",
                    "Sổ B;Tiền gửi;Sàn mới;Sàn crypto;;;;;1;;;",
                    "Sổ C;Tiền gửi;${"n".repeat(51)};;;;;;1;;;",
                )

            assertEquals(listOf(RowError.ArchivedPlatform("Ngân hàng cũ")), rows.rows[0].errors)
            assertEquals(listOf(RowError.BadPlatformType("Sàn crypto")), rows.rows[1].errors)
            assertEquals(listOf(RowError.PlatformNameTooLong), rows.rows[2].errors)
            assertFalse(rows.isReady)
        }

    @Test
    fun aTrackedNameOnThePlatformOrAnEarlierRowIsADuplicateButAStoppedOneIsNot() =
        runTest {
            val rows =
                rowsOf(
                    "sổ đang giữ;Tiền gửi;Vietcombank;;;;;;1;;;",
                    "Sổ đã tất toán;Tiền gửi;Vietcombank;;;;;;1;;;",
                    "Sổ mới;Tiền gửi;VPS;;;;;;1;;;",
                    "Ví;Tiền gửi;Vietcombank;;;;;;1;;;",
                    "SỔ MỚI;Tiền gửi;vps;;;;;;1;;;",
                )

            assertEquals(listOf(2, 6, 3, 4, 5), rows.rows.map { it.line })
            assertEquals(listOf(RowError.NameTaken), rows.rows[0].errors)
            assertEquals(listOf(RowError.DuplicateOf(4)), rows.rows[1].errors)
            assertEquals(emptyList<RowError>(), rows.rows[2].errors)
            assertEquals(BigDecimal("1"), rows.rows[0].value)
        }

    @Test
    fun importingWritesNewPlatformsAndOneTrackedAssetWithOneCsvValuationPerRow() =
        runTest {
            val before = listOf(assets.get("kept"), assets.get("gone"))

            assertEquals(3, commit(rowsOf(*template)))

            assertEquals(before, listOf(assets.get("kept"), assets.get("gone")))
            val all = assets.observeAll().first().map { it.asset }
            assertEquals(3, all.size)
            val fpt = all.single { it.name == "FPT" }
            assertEquals(AssetStatus.TRACKED, fpt.status)
            assertEquals(ValuationMethod.QUANTITY_PRICE, fpt.valuationMethod)
            assertEquals(BigDecimal("80000000"), fpt.costBasis)
            assertEquals(platforms.all.single { it.name == "TCBS" }.id, fpt.platformId)
            assertEquals("vcb", all.single { it.name == "Sổ tiết kiệm 12 tháng" }.platformId)
            assertEquals("Đáo hạn 06/2027", all.single { it.name == "Sổ tiết kiệm 12 tháng" }.note)
            val valuation = assets.observeValuations(fpt.id).first().single()
            assertEquals(ValuationSource.CSV_IMPORT, valuation.source)
            assertEquals(testToday, valuation.valuationDate)
            assertEquals(BigDecimal("85000000"), valuation.value)
            assertEquals(PlatformType.CASH, platforms.all.single { it.name == "Két nhà" }.type)
        }

    @Test
    fun aPreviewWithErrorsIsNeverWritten() =
        runTest {
            val rows = rowsOf("FPT;Cổ phiếu;TCBS;;;;;;;;;")

            assertEquals(0, commit(rows))
            assertEquals(2, platforms.all.size)
            assertEquals(emptyList<Any>(), assets.observeAll().first())
        }
}
