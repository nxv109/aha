package com.aha.wealth.domain.asset

import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test

class CreateCategoryUseCaseTest {
    private fun useCase(repository: AssetCategoryRepository) =
        CreateCategoryUseCase(repository, sequentialIds(), fixedAssetClock)

    @Test
    fun aNewGroupIsSavedWithItsNormalizedNameAfterTheDefaultGroups() =
        runTest {
            val repository = InMemoryAssetCategoryRepository()

            val result = useCase(repository)(CategoryInput("  Tiền   điện tử ", ValuationMethod.QUANTITY_PRICE))

            assertEquals(CategoryResult.Saved("id-1"), result)
            assertEquals(
                AssetCategory(
                    id = "id-1",
                    defaultMethod = ValuationMethod.QUANTITY_PRICE,
                    units = listOf(AssetUnit.UNIT),
                    isDefault = false,
                    name = "Tiền điện tử",
                    status = AssetCategoryStatus.ACTIVE,
                    sortOrder = 100,
                    archivedAt = null,
                    createdAt = testNow,
                    updatedAt = testNow,
                    staleAfterDays = 35,
                ),
                repository.get("id-1"),
            )
        }

    @Test
    fun aNewGroupCountsAsInvestmentUnlessTheOwnerSaysOtherwise() =
        runTest {
            val repository = InMemoryAssetCategoryRepository()
            val create = useCase(repository)

            create(CategoryInput("Bảo hiểm", ValuationMethod.TOTAL_VALUE))
            create(CategoryInput("Ví điện tử", ValuationMethod.TOTAL_VALUE, countsAsInvestment = false))

            assertEquals(listOf(true, false), repository.categories.drop(9).map { it.countsAsInvestment })
        }

    @Test
    fun eachLaterGroupComesAfterTheLastOne() =
        runTest {
            val repository = InMemoryAssetCategoryRepository()
            val create = useCase(repository)

            create(CategoryInput("Tiền điện tử", ValuationMethod.TOTAL_VALUE))
            create(CategoryInput("Bảo hiểm", ValuationMethod.TOTAL_VALUE))

            assertEquals(listOf(100, 101), repository.categories.drop(9).map { it.sortOrder })
        }

    @Test
    fun aBadNameIsRefusedAndNothingIsSaved() =
        runTest {
            val repository = InMemoryAssetCategoryRepository()

            assertEquals(
                CategoryResult.Invalid(CategoryError.NameEmpty),
                useCase(repository)(CategoryInput("  ", ValuationMethod.TOTAL_VALUE)),
            )
            assertEquals(
                CategoryResult.Invalid(CategoryError.NameTooLong),
                useCase(repository)(CategoryInput("a".repeat(31), ValuationMethod.TOTAL_VALUE)),
            )
            assertEquals(9, repository.categories.size)
        }

    @Test
    fun aNameOfADefaultOrActiveGroupIsTakenWhateverItsCase() =
        runTest {
            val repository =
                InMemoryAssetCategoryRepository(DefaultAssetCategories.all + customCategory("c1", "Bảo hiểm"))

            listOf("tiền gửi", " TIỀN GỬI ", "bảo   HIỂM").forEach { name ->
                assertEquals(
                    name,
                    CategoryResult.Invalid(CategoryError.NameTaken),
                    useCase(repository)(CategoryInput(name, ValuationMethod.TOTAL_VALUE)),
                )
            }
            assertEquals(10, repository.categories.size)
        }

    @Test
    fun aNameOfAnArchivedGroupPointsToThatGroup() =
        runTest {
            val repository =
                InMemoryAssetCategoryRepository(
                    DefaultAssetCategories.all + customCategory("c1", "Crypto", status = AssetCategoryStatus.ARCHIVED),
                )

            val result = useCase(repository)(CategoryInput("crypto", ValuationMethod.TOTAL_VALUE))

            assertEquals(CategoryResult.Invalid(CategoryError.NameArchived("c1", "Crypto")), result)
            assertEquals(10, repository.categories.size)
        }
}
