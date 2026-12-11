package com.aha.wealth.domain.asset

import com.aha.wealth.domain.goal.GoalStatus
import com.aha.wealth.domain.goal.InMemoryGoalRepository
import com.aha.wealth.domain.goal.storedGoal
import com.aha.wealth.domain.platform.InMemoryPlatformRepository
import com.aha.wealth.domain.platform.PlatformStatus
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test
import java.math.BigDecimal

class CreateAssetUseCaseTest {
    private val platforms =
        InMemoryPlatformRepository(
            listOf(testPlatform(), testPlatform("tcbs", "TCBS"), testPlatform("old", "Cũ", PlatformStatus.ARCHIVED)),
        )

    private val goals =
        InMemoryGoalRepository(
            listOf(
                storedGoal(),
                storedGoal("car", "Mua xe"),
                storedGoal("house", "Mua nhà", status = GoalStatus.PAUSED),
            ),
        )

    private fun useCase(
        assets: AssetRepository,
        categories: AssetCategoryRepository = InMemoryAssetCategoryRepository(),
    ) = CreateAssetUseCase(assets, categories, platforms, goals, sequentialIds(), fixedAssetClock, testZone)

    @Test
    fun aDepositIsSavedWithItsFirstValuationAsTheTypedTotal() =
        runTest {
            val assets = InMemoryAssetRepository()

            val result =
                useCase(assets)(
                    depositInput(name = "  Sổ   tiết kiệm ", costBasis = "190.000.000", note = "  12 tháng "),
                )

            assertEquals(AssetResult.Saved("id-1"), result)
            assertEquals(
                listOf(
                    Asset(
                        id = "id-1",
                        name = "Sổ tiết kiệm",
                        categoryId = "deposit",
                        platformId = "vcb",
                        valuationMethod = ValuationMethod.TOTAL_VALUE,
                        unit = null,
                        currency = "VND",
                        costBasis = BigDecimal("190000000"),
                        note = "12 tháng",
                        status = AssetStatus.TRACKED,
                        stoppedAt = null,
                        createdAt = testNow,
                        updatedAt = testNow,
                    ),
                ),
                assets.assets,
            )
            assertEquals(
                listOf(
                    Valuation(
                        id = "id-2",
                        assetId = "id-1",
                        valuationDate = testToday,
                        quantity = null,
                        unitPrice = null,
                        value = BigDecimal("200000000"),
                        currency = "VND",
                        source = ValuationSource.MANUAL,
                        createdAt = testNow,
                    ),
                ),
                assets.valuations,
            )
        }

    @Test
    fun aStockKeepsQuantityAndPriceAndStoresTheRoundedValue() =
        runTest {
            val assets = InMemoryAssetRepository()

            useCase(assets)(stockInput(quantity = "1,5", unitPrice = "3"))

            val valuation = assets.valuations.single()
            assertEquals(BigDecimal("1.5"), valuation.quantity)
            assertEquals(BigDecimal("3"), valuation.unitPrice)
            assertEquals(BigDecimal("5"), valuation.value)
            assertEquals(AssetUnit.SHARE, assets.assets.single().unit)
            assertEquals(null, assets.assets.single().costBasis)
            assertEquals(null, assets.assets.single().note)
        }

    @Test
    fun aNameAlreadyTrackedOnTheSamePlatformIsRejectedIgnoringCase() =
        runTest {
            val assets = InMemoryAssetRepository(listOf(storedAsset("a1", "VÍ VÀNG")))

            val result = useCase(assets)(stockInput(name = "ví vàng"))

            assertEquals(AssetResult.Invalid(setOf(AssetError.NameTaken)), result)
            assertEquals(1, assets.assets.size)
        }

    @Test
    fun theSameNameIsFineOnAnotherPlatformOrWhenTheOtherAssetIsStopped() =
        runTest {
            val assets =
                InMemoryAssetRepository(
                    listOf(
                        storedAsset("a1", "FPT", platformId = "tcbs"),
                        storedAsset("a2", "FPT", status = AssetStatus.STOPPED),
                    ),
                )

            assertEquals(AssetResult.Saved("id-1"), useCase(assets)(stockInput(name = "FPT")))
        }

    @Test
    fun anArchivedOrUnknownPlatformCannotHoldANewAsset() =
        runTest {
            val assets = InMemoryAssetRepository()

            val archived = useCase(assets)(depositInput(platformId = "old"))
            val unknown = useCase(assets)(depositInput(platformId = "nope"))

            assertEquals(AssetResult.Invalid(setOf(AssetError.PlatformUnavailable)), archived)
            assertEquals(AssetResult.Invalid(setOf(AssetError.PlatformUnavailable)), unknown)
            assertEquals(emptyList<Asset>(), assets.assets)
        }

    @Test
    fun theValuationDateIsJudgedAgainstTodayInTheDeviceTimeZone() =
        runTest {
            val assets = InMemoryAssetRepository()

            val result = useCase(assets)(depositInput(valuationDate = testToday.plusDays(1)))

            assertEquals(AssetResult.Invalid(setOf(AssetError.DateInFuture)), result)
        }

    @Test
    fun fieldErrorsAndADuplicateNameAreReportedTogether() =
        runTest {
            val assets = InMemoryAssetRepository(listOf(storedAsset("a1", "FPT")))

            val result = useCase(assets)(stockInput(name = "FPT", unitPrice = ""))

            assertEquals(AssetResult.Invalid(setOf(AssetError.NameTaken, AssetError.PriceInvalid)), result)
        }

    @Test
    fun aMissingPlatformOrAnEmptyNameIsReportedWithoutADuplicateLookup() =
        runTest {
            val assets = InMemoryAssetRepository(listOf(storedAsset("a1", "")))

            assertEquals(
                AssetResult.Invalid(setOf(AssetError.PlatformMissing)),
                useCase(assets)(depositInput(platformId = null)),
            )
            assertEquals(AssetResult.Invalid(setOf(AssetError.NameEmpty)), useCase(assets)(depositInput(name = " ")))
        }

    @Test
    fun anAssetValuedByItsTotalNeverKeepsAUnit() =
        runTest {
            val assets = InMemoryAssetRepository()

            useCase(assets)(depositInput().copy(categoryId = "fund", unit = AssetUnit.FUND_CERT))

            assertEquals(null, assets.assets.single().unit)
        }

    @Test
    fun anAssetIsCreatedInACustomGroupWithTheUnitDonVi() =
        runTest {
            val assets = InMemoryAssetRepository()
            val categories =
                InMemoryAssetCategoryRepository(
                    DefaultAssetCategories.all +
                        customCategory("crypto-id", "Tiền điện tử", ValuationMethod.QUANTITY_PRICE),
                )

            val result =
                useCase(assets, categories)(
                    stockInput(
                        name = "Bitcoin",
                        quantity = "0,5",
                        unitPrice = "2.000.000.000",
                        unit = AssetUnit.UNIT,
                        categoryId = "crypto-id",
                    ),
                )

            assertEquals(AssetResult.Saved("id-1"), result)
            assertEquals("crypto-id" to AssetUnit.UNIT, assets.assets.single().let { it.categoryId to it.unit })
            assertEquals(
                AssetResult.Invalid(setOf(AssetError.UnitInvalid)),
                useCase(assets, categories)(stockInput(name = "ETH", unit = AssetUnit.SHARE, categoryId = "crypto-id")),
            )
        }

    @Test
    fun anAssetIsNotCreatedInAGroupArchivedWhileTheFormWasOpen() =
        runTest {
            val assets = InMemoryAssetRepository()
            val archived = customCategory("c1", "Crypto", status = AssetCategoryStatus.ARCHIVED)
            val categories = InMemoryAssetCategoryRepository(DefaultAssetCategories.all + archived)

            val result = useCase(assets, categories)(depositInput().copy(categoryId = "c1"))

            assertEquals(AssetResult.Invalid(setOf(AssetError.CategoryUnavailable)), result)
            assertEquals(emptyList<Asset>(), assets.assets)
        }

    @Test
    fun goalSharesAreSavedWithTheNewAsset() =
        runTest {
            val assets = InMemoryAssetRepository()

            val result = useCase(assets)(depositInput(), mapOf("emergency" to 60, "car" to 40))

            assertEquals(AssetResult.Saved("id-1"), result)
            assertEquals(mapOf("id-1" to mapOf("emergency" to 60, "car" to 40)), assets.createdAllocations)
        }

    @Test
    fun sharesBreakingM5SaveNothing() =
        runTest {
            val rejected = AssetResult.Invalid(setOf(AssetError.AllocationRejected))
            listOf(
                mapOf("emergency" to 60, "car" to 41),
                mapOf("house" to 10),
                mapOf("gone" to 10),
                mapOf("emergency" to 0),
                mapOf("emergency" to 101),
            ).forEach { shares ->
                val assets = InMemoryAssetRepository()

                assertEquals(shares.toString(), rejected, useCase(assets)(depositInput(), shares))
                assertEquals(emptyList<Asset>(), assets.assets)
            }
        }
}
