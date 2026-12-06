package com.aha.wealth.domain.asset

import com.aha.wealth.domain.platform.InMemoryPlatformRepository
import com.aha.wealth.domain.platform.PlatformStatus
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test
import java.math.BigDecimal
import java.time.LocalDate

class UpdateAssetUseCaseTest {
    private val platforms =
        InMemoryPlatformRepository(
            listOf(testPlatform(), testPlatform("tcbs", "TCBS"), testPlatform("old", "Cũ", PlatformStatus.ARCHIVED)),
        )

    private val fpt = storedAsset("fpt", "FPT")

    private fun valuation(
        id: String,
        assetId: String = "fpt",
        date: LocalDate = testToday,
    ) = Valuation(
        id,
        assetId,
        date,
        BigDecimal("1000"),
        BigDecimal("85000"),
        BigDecimal("85000000"),
        Currencies.VND,
        ValuationSource.MANUAL,
        1L,
    )

    private fun repository(
        vararg assets: Asset,
        valuations: List<Valuation> = assets.map { valuation("v-${it.id}", it.id) },
    ) = InMemoryAssetRepository(assets.toList(), valuations)

    private fun useCase(assets: AssetRepository) = UpdateAssetUseCase(assets, platforms, fixedAssetClock)

    private fun edit(
        name: String = "FPT",
        categoryId: String = "stock",
        platformId: String? = "vcb",
        unit: AssetUnit? = AssetUnit.SHARE,
        costBasis: String = "",
        note: String = "",
    ) = AssetEdit(name, categoryId, platformId, unit, costBasis, note)

    @Test
    fun nameNotePlatformAndCostBasisChangeWhileTheValuationsStayTheSame() =
        runTest {
            val assets = repository(fpt)
            val before = assets.valuations

            val result =
                useCase(assets)(
                    "fpt",
                    edit(
                        name = "  FPT   Telecom ",
                        platformId = "tcbs",
                        costBasis = "72.000.000",
                        note = " Mua đợt 1 ",
                    ),
                )

            assertEquals(AssetResult.Saved("fpt"), result)
            assertEquals(
                fpt.copy(
                    name = "FPT Telecom",
                    platformId = "tcbs",
                    costBasis = BigDecimal("72000000"),
                    note = "Mua đợt 1",
                    updatedAt = testNow,
                ),
                assets.assets.single(),
            )
            assertEquals(before, assets.valuations)
        }

    @Test
    fun clearingTheCostBasisAndNoteStoresNothing() =
        runTest {
            val assets = repository(fpt.copy(costBasis = BigDecimal("1"), note = "x"))

            useCase(assets)("fpt", edit(costBasis = "", note = "   "))

            assertEquals(null, assets.assets.single().costBasis)
            assertEquals(null, assets.assets.single().note)
        }

    @Test
    fun aQuantityAssetCanOnlyMoveToAGroupThatValuesByQuantity() =
        runTest {
            val assets = repository(fpt)

            val result = useCase(assets)("fpt", edit(categoryId = "deposit", unit = AssetUnit.SHARE))

            assertEquals(AssetResult.Invalid(setOf(AssetError.MethodNotAllowed)), result)
            assertEquals(fpt, assets.assets.single())
        }

    @Test
    fun movingToAnotherGroupNeedsAUnitOfThatGroup() =
        runTest {
            val assets = repository(fpt)

            assertEquals(
                AssetResult.Invalid(setOf(AssetError.UnitInvalid)),
                useCase(assets)("fpt", edit(categoryId = "gold", unit = AssetUnit.SHARE)),
            )
            assertEquals(
                AssetResult.Saved("fpt"),
                useCase(assets)("fpt", edit(categoryId = "gold", unit = AssetUnit.CHI)),
            )
            assertEquals("gold" to AssetUnit.CHI, assets.assets.single().let { it.categoryId to it.unit })
        }

    @Test
    fun theUnitIsLockedOnceTheAssetHasTwoValuations() =
        runTest {
            val assets =
                repository(fpt, valuations = listOf(valuation("a"), valuation("b", date = testToday.minusDays(1))))

            val result = useCase(assets)("fpt", edit(categoryId = "etf", unit = AssetUnit.FUND_CERT))

            assertEquals(AssetResult.Invalid(setOf(AssetError.UnitLocked)), result)
        }

    @Test
    fun aTotalValueAssetMovesToAnyGroupAndKeepsNoUnit() =
        runTest {
            val deposit = fpt.copy(categoryId = "deposit", valuationMethod = ValuationMethod.TOTAL_VALUE, unit = null)
            val assets = repository(deposit)

            val result = useCase(assets)("fpt", edit(categoryId = "gold", unit = AssetUnit.CHI))

            assertEquals(AssetResult.Saved("fpt"), result)
            assertEquals("gold" to null, assets.assets.single().let { it.categoryId to it.unit })
        }

    @Test
    fun renamingToItsOwnNameInAnotherCaseIsAllowedButAnotherAssetsNameIsNot() =
        runTest {
            val assets = repository(fpt, storedAsset("vnm", "VNM"))

            assertEquals(AssetResult.Saved("fpt"), useCase(assets)("fpt", edit(name = "fpt")))
            assertEquals(
                AssetResult.Invalid(setOf(AssetError.NameTaken)),
                useCase(assets)("fpt", edit(name = "vnm")),
            )
        }

    @Test
    fun aNameOnAnotherPlatformOrOfAStoppedAssetIsFree() =
        runTest {
            val assets =
                repository(
                    fpt,
                    storedAsset("vnm", "VNM", platformId = "tcbs"),
                    storedAsset("hpg", "HPG", status = AssetStatus.STOPPED),
                )

            assertEquals(AssetResult.Saved("fpt"), useCase(assets)("fpt", edit(name = "VNM")))
            assertEquals(AssetResult.Saved("fpt"), useCase(assets)("fpt", edit(name = "HPG")))
        }

    @Test
    fun theNewPlatformMustBeActiveButAnArchivedPlatformItAlreadyHasIsKept() =
        runTest {
            val assets = repository(fpt, storedAsset("old-1", "SSI", platformId = "old", status = AssetStatus.STOPPED))

            assertEquals(
                AssetResult.Invalid(setOf(AssetError.PlatformUnavailable)),
                useCase(assets)("fpt", edit(platformId = "old")),
            )
            assertEquals(
                AssetResult.Invalid(setOf(AssetError.PlatformUnavailable)),
                useCase(assets)("fpt", edit(platformId = "gone")),
            )
            assertEquals(
                AssetResult.Saved("old-1"),
                useCase(assets)("old-1", edit(name = "SSI mới", platformId = "old")),
            )
        }

    @Test
    fun theFormRulesApplyAsWhenAdding() =
        runTest {
            val assets = repository(fpt)

            val result =
                useCase(assets)(
                    "fpt",
                    edit(name = " ", platformId = null, costBasis = "1,5", note = "a".repeat(501)),
                )

            assertEquals(
                AssetResult.Invalid(
                    setOf(
                        AssetError.NameEmpty,
                        AssetError.PlatformMissing,
                        AssetError.CostBasisInvalid,
                        AssetError.NoteTooLong,
                    ),
                ),
                result,
            )
        }

    @Test
    fun anUnknownGroupOrAMissingAssetIsRefused() =
        runTest {
            val assets = repository(fpt)

            assertEquals(
                AssetResult.Invalid(setOf(AssetError.CategoryUnknown)),
                useCase(assets)("fpt", edit(categoryId = "crypto")),
            )
            assertEquals(AssetResult.Missing, useCase(assets)("gone", edit()))
        }

    @Test
    fun theGroupsOfferedFollowTheMethodAndWhetherTheUnitCanChange() {
        val ids = { asset: Asset, count: Int -> AssetEditRules.categoriesFor(asset, count).map { it.id } }
        val deposit = fpt.copy(valuationMethod = ValuationMethod.TOTAL_VALUE, unit = null)

        assertEquals(listOf("gold", "stock", "etf", "fund", "bond", "other"), ids(fpt, 1))
        assertEquals(listOf("stock"), ids(fpt, 2))
        assertEquals(DefaultAssetCategories.all.map { it.id }, ids(deposit, 3))
        assertEquals(listOf("etf", "fund"), ids(fpt.copy(categoryId = "etf", unit = AssetUnit.FUND_CERT), 2))
        assertEquals(true, AssetEditRules.canChangeUnit(fpt, 1))
        assertEquals(false, AssetEditRules.canChangeUnit(fpt, 2))
        assertEquals(false, AssetEditRules.canChangeUnit(deposit, 1))
    }
}
