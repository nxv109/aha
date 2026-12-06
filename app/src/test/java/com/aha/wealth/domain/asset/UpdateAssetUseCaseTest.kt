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

    private val crypto = customCategory("crypto-id", "Tiền điện tử", ValuationMethod.QUANTITY_PRICE)

    private fun useCase(
        assets: AssetRepository,
        categories: AssetCategoryRepository = InMemoryAssetCategoryRepository(DefaultAssetCategories.all + crypto),
    ) = UpdateAssetUseCase(assets, categories, platforms, fixedAssetClock)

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
        val ids = { asset: Asset, count: Int ->
            AssetEditRules.categoriesFor(asset, count, DefaultAssetCategories.all).map { it.id }
        }
        val deposit = fpt.copy(valuationMethod = ValuationMethod.TOTAL_VALUE, unit = null)

        assertEquals(listOf("gold", "stock", "etf", "fund", "bond", "other"), ids(fpt, 1))
        assertEquals(listOf("stock"), ids(fpt, 2))
        assertEquals(DefaultAssetCategories.all.map { it.id }, ids(deposit, 3))
        assertEquals(listOf("etf", "fund"), ids(fpt.copy(categoryId = "etf", unit = AssetUnit.FUND_CERT), 2))
        assertEquals(true, AssetEditRules.canChangeUnit(fpt, 1))
        assertEquals(false, AssetEditRules.canChangeUnit(fpt, 2))
        assertEquals(false, AssetEditRules.canChangeUnit(deposit, 1))
    }

    // G10: a custom group offers only the unit "đơn vị", so a quantity asset moves there only while A4 lets
    // the unit change; a total-value asset always may.
    @Test
    fun goldWithOneValuationMovesToACustomGroupAndTakesTheUnitDonVi() =
        runTest {
            val gold = fpt.copy(id = "sjc", name = "Vàng SJC", categoryId = "gold", unit = AssetUnit.CHI)
            val assets = repository(gold)

            val result =
                useCase(assets)("sjc", edit(name = "Vàng SJC", categoryId = "crypto-id", unit = AssetUnit.UNIT))

            assertEquals(AssetResult.Saved("sjc"), result)
            assertEquals("crypto-id" to AssetUnit.UNIT, assets.assets.single().let { it.categoryId to it.unit })
        }

    @Test
    fun goldWithTwoValuationsCannotMoveToACustomGroup() =
        runTest {
            val gold = fpt.copy(id = "sjc", name = "Vàng SJC", categoryId = "gold", unit = AssetUnit.CHI)
            val assets = repository(gold, valuations = listOf(valuation("v1", "sjc"), valuation("v2", "sjc")))

            val result =
                useCase(assets)("sjc", edit(name = "Vàng SJC", categoryId = "crypto-id", unit = AssetUnit.UNIT))

            assertEquals(AssetResult.Invalid(setOf(AssetError.UnitLocked)), result)
            assertEquals("gold", assets.assets.single().categoryId)
        }

    @Test
    fun aTotalValueAssetAlwaysMovesToACustomGroup() =
        runTest {
            val deposit =
                fpt.copy(
                    id = "so",
                    name = "Sổ",
                    categoryId = "deposit",
                    valuationMethod = ValuationMethod.TOTAL_VALUE,
                    unit = null,
                )
            val assets = repository(deposit, valuations = listOf(valuation("v1", "so"), valuation("v2", "so")))

            val result = useCase(assets)("so", edit(name = "Sổ", categoryId = "crypto-id", unit = null))

            assertEquals(AssetResult.Saved("so"), result)
            assertEquals("crypto-id", assets.assets.single().categoryId)
        }

    @Test
    fun theGroupsOfferedIncludeACustomGroupOnlyWhileTheUnitMayChange() {
        val all = DefaultAssetCategories.all + crypto
        val ids = { asset: Asset, count: Int -> AssetEditRules.categoriesFor(asset, count, all).map { it.id } }
        val deposit = fpt.copy(valuationMethod = ValuationMethod.TOTAL_VALUE, unit = null)

        assertEquals(listOf("gold", "stock", "etf", "fund", "bond", "other", "crypto-id"), ids(fpt, 1))
        assertEquals(listOf("stock"), ids(fpt, 2))
        assertEquals(all.map { it.id }, ids(deposit, 2))
    }

    private val archivedCar = customCategory("car", "Xe", status = AssetCategoryStatus.ARCHIVED, sortOrder = 101)

    @Test
    fun anAssetInAnArchivedGroupStaysThereAndCanBeRenamed() =
        runTest {
            val btc =
                storedAsset(
                    "btc",
                    "Bitcoin",
                    status = AssetStatus.STOPPED,
                ).copy(categoryId = "car", unit = AssetUnit.UNIT)
            val assets = repository(btc)
            val categories = InMemoryAssetCategoryRepository(DefaultAssetCategories.all + archivedCar)

            val result =
                useCase(assets, categories)("btc", edit(name = "BTC", categoryId = "car", unit = AssetUnit.UNIT))

            assertEquals(AssetResult.Saved("btc"), result)
            assertEquals("BTC", assets.assets.single().name)
        }

    @Test
    fun anAssetCannotMoveIntoAnotherArchivedGroup() =
        runTest {
            val assets = repository(fpt)
            val categories = InMemoryAssetCategoryRepository(DefaultAssetCategories.all + archivedCar)

            val result = useCase(assets, categories)("fpt", edit(categoryId = "car", unit = AssetUnit.UNIT))

            assertEquals(AssetResult.Invalid(setOf(AssetError.CategoryUnavailable)), result)
            assertEquals(fpt, assets.assets.single())
        }

    @Test
    fun theGroupsOfferedKeepTheCurrentArchivedGroupAndDropTheOtherArchivedOnes() {
        val archivedCrypto = crypto.copy(status = AssetCategoryStatus.ARCHIVED, archivedAt = 1L)
        val all = DefaultAssetCategories.all + archivedCrypto + archivedCar
        val deposit = fpt.copy(valuationMethod = ValuationMethod.TOTAL_VALUE, unit = null)

        assertEquals(
            DefaultAssetCategories.all.map { it.id },
            AssetEditRules.categoriesFor(deposit, 1, all).map { it.id },
        )
        assertEquals(
            DefaultAssetCategories.all.map { it.id } + "car",
            AssetEditRules.categoriesFor(deposit.copy(categoryId = "car"), 1, all).map { it.id },
        )
    }
}
