package com.aha.wealth.data.asset

import androidx.room3.Room
import androidx.sqlite.driver.bundled.BundledSQLiteDriver
import app.cash.turbine.test
import com.aha.wealth.core.common.NameNormalizer
import com.aha.wealth.core.database.AhaDatabase
import com.aha.wealth.core.database.withAhaSetup
import com.aha.wealth.data.platform.PlatformEntity
import com.aha.wealth.domain.asset.Asset
import com.aha.wealth.domain.asset.AssetStatus
import com.aha.wealth.domain.asset.AssetTimeline
import com.aha.wealth.domain.asset.AssetUnit
import com.aha.wealth.domain.asset.AssetValueOn
import com.aha.wealth.domain.asset.AssetWithValue
import com.aha.wealth.domain.asset.DatedValue
import com.aha.wealth.domain.asset.DefaultAssetCategories
import com.aha.wealth.domain.asset.Valuation
import com.aha.wealth.domain.asset.ValuationMethod
import com.aha.wealth.domain.asset.ValuationSource
import com.aha.wealth.domain.platform.PlatformStatus
import com.aha.wealth.domain.platform.PlatformType
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.math.BigDecimal
import java.time.LocalDate

class RoomAssetRepositoryTest {
    private val database =
        Room
            .inMemoryDatabaseBuilder<AhaDatabase>()
            .setDriver(BundledSQLiteDriver())
            .withAhaSetup()
            .build()
    private val dao = database.assetDao()
    private val repository = RoomAssetRepository(dao)

    @Before
    fun addPlatforms() =
        runTest {
            listOf("vcb" to "Vietcombank", "tcbs" to "TCBS").forEach { (id, name) ->
                database.platformDao().insert(
                    PlatformEntity(
                        id,
                        name,
                        name.lowercase(),
                        PlatformType.BANK,
                        null,
                        PlatformStatus.ACTIVE,
                        null,
                        1L,
                        1L,
                    ),
                )
            }
        }

    @After
    fun closeDatabase() = database.close()

    private fun gold(
        id: String = "gold-1",
        name: String = "Vàng nhẫn",
        platformId: String = "vcb",
        status: AssetStatus = AssetStatus.TRACKED,
    ) = Asset(
        id = id,
        name = name,
        categoryId = "gold",
        platformId = platformId,
        valuationMethod = ValuationMethod.QUANTITY_PRICE,
        unit = AssetUnit.CHI,
        currency = "VND",
        costBasis = BigDecimal("123456789012345"),
        note = "Cất ở nhà",
        status = status,
        stoppedAt = if (status == AssetStatus.STOPPED) 9L else null,
        createdAt = 1L,
        updatedAt = 2L,
    )

    private fun valuation(
        id: String,
        assetId: String = "gold-1",
        date: LocalDate = LocalDate.of(2026, 12, 6),
        createdAt: Long = 3L,
        value: String = "17000000",
    ) = Valuation(
        id = id,
        assetId = assetId,
        valuationDate = date,
        quantity = BigDecimal("2.000001"),
        unitPrice = BigDecimal("8500000"),
        value = BigDecimal(value),
        currency = "VND",
        source = ValuationSource.MANUAL,
        createdAt = createdAt,
    )

    @Test
    fun aCreatedAssetReadsBackWithItsFirstValuationAndNoDigitIsLost() =
        runTest {
            repository.create(gold(), valuation("v1").copy(quantity = BigDecimal("0.000001")))

            assertEquals(
                AssetWithValue(gold(), valuation("v1").copy(quantity = BigDecimal("0.000001"))),
                repository.observeById("gold-1").first(),
            )
            assertEquals(1, repository.valuationCount("gold-1"))
            assertNull(repository.observeById("missing").first())
        }

    @Test
    fun aFailedValuationInsertLeavesNoAssetBehind() =
        runTest {
            val failed = runCatching { repository.create(gold(), valuation("v1", assetId = "someone-else")) }.isFailure

            assertTrue(failed)
            assertNull(dao.getAsset("gold-1"))
            assertEquals(emptyList<AssetWithValue>(), repository.observeAll().first())
        }

    @Test
    fun theCurrentValueIsTheLatestDateAndOnTheSameDateTheLastOneEntered() =
        runTest {
            repository.create(gold(), valuation("old", date = LocalDate.of(2026, 11, 1), value = "1"))
            dao.insertValuation(valuation("same-day-first", createdAt = 10L, value = "2").toEntity())
            dao.insertValuation(valuation("same-day-last", createdAt = 20L, value = "3").toEntity())

            assertEquals(
                "same-day-last",
                repository
                    .observeById("gold-1")
                    .first()
                    ?.current
                    ?.id,
            )
            assertEquals(
                listOf("same-day-last", "same-day-first", "old"),
                repository.observeValuations("gold-1").first().map { it.id },
            )
            assertEquals(3, repository.valuationCount("gold-1"))
        }

    @Test
    fun theListEmitsAgainWhenAnAssetOrAValuationIsAdded() =
        runTest {
            repository.observeAll().test {
                assertEquals(emptyList<AssetWithValue>(), awaitItem())

                repository.create(gold(), valuation("v1", value = "1"))
                assertEquals(listOf("1"), awaitItem().map { it.current.value.toPlainString() })

                dao.insertValuation(valuation("v2", date = LocalDate.of(2026, 12, 7), value = "2").toEntity())
                assertEquals(listOf("2"), awaitItem().map { it.current.value.toPlainString() })
            }
        }

    @Test
    fun onlyATrackedAssetOnTheSamePlatformCountsAsANameMatch() =
        runTest {
            repository.create(gold(id = "a", name = "Vàng SJC", platformId = "tcbs"), valuation("v1", assetId = "a"))
            repository.create(
                gold(id = "b", name = "Vàng SJC", status = AssetStatus.STOPPED),
                valuation("v2", assetId = "b"),
            )
            val key = NameNormalizer.key("VÀNG sjc")

            assertNull(repository.findTrackedByName("vcb", key))
            assertEquals("a", repository.findTrackedByName("tcbs", key)?.id)
        }

    @Test
    fun anUpdatedAssetReadsBackWithItsNewNameKeyAndTheSameValuations() =
        runTest {
            repository.create(gold(), valuation("v1"))
            val changed =
                gold(
                    name = "Vàng SJC",
                    platformId = "tcbs",
                ).copy(note = null, costBasis = null, updatedAt = 9L)

            repository.update(changed)

            assertEquals(changed, repository.get("gold-1"))
            assertEquals(listOf("v1"), repository.observeValuations("gold-1").first().map { it.id })
            assertEquals("gold-1", repository.findTrackedByName("tcbs", NameNormalizer.key("vàng sjc"))?.id)
            assertNull(repository.get("missing"))
        }

    @Test
    fun deletingAnAssetRemovesItsValuationsAndLeavesTheOthers() =
        runTest {
            repository.create(gold(), valuation("v1"))
            repository.create(gold(id = "gold-2", name = "Vàng miếng"), valuation("v2", assetId = "gold-2"))

            repository.delete("gold-1")

            assertNull(repository.get("gold-1"))
            assertEquals(0, repository.valuationCount("gold-1"))
            assertEquals(listOf("gold-2"), repository.observeAll().first().map { it.asset.id })
        }

    @Test
    fun theStoredGroupsMatchTheDefaultGroupsInCode() =
        runTest {
            assertEquals(
                DefaultAssetCategories.all.map { it.id to it.defaultMethod.name },
                dao.categories().map { it.id to it.defaultMethod },
            )
        }

    @Test
    fun theValueOnADayIsEachAssetsLatestValuationUpToThatDay() =
        runTest {
            val dec3 = LocalDate.of(2026, 12, 3)
            repository.create(gold(), valuation("nov", date = LocalDate.of(2026, 11, 1), value = "1"))
            dao.insertValuation(valuation("dec3-first", date = dec3, createdAt = 10L, value = "2").toEntity())
            dao.insertValuation(valuation("dec3-last", date = dec3, createdAt = 20L, value = "3").toEntity())
            dao.insertValuation(valuation("dec5", date = LocalDate.of(2026, 12, 5), value = "4").toEntity())
            repository.create(
                gold("later", status = AssetStatus.STOPPED),
                valuation("later-1", assetId = "later", date = LocalDate.of(2026, 12, 4), value = "9"),
            )

            assertEquals(
                listOf(AssetValueOn("gold-1", AssetStatus.TRACKED, null, BigDecimal("3"))),
                repository.observeValuesOn(dec3).first(),
            )
            assertEquals(
                listOf(
                    AssetValueOn("gold-1", AssetStatus.TRACKED, null, BigDecimal("3")),
                    AssetValueOn("later", AssetStatus.STOPPED, 9L, BigDecimal("9")),
                ),
                repository.observeValuesOn(LocalDate.of(2026, 12, 4)).first().sortedBy { it.assetId },
            )
            assertEquals(emptyList<AssetValueOn>(), repository.observeValuesOn(LocalDate.of(2026, 10, 31)).first())
        }

    @Test
    fun theValueOnADayEmitsAgainWhenAValuationIsAdded() =
        runTest {
            val dec3 = LocalDate.of(2026, 12, 3)
            repository.create(gold(), valuation("v1", date = LocalDate.of(2026, 12, 1), value = "1"))

            repository.observeValuesOn(dec3).test {
                assertEquals(listOf("1"), awaitItem().map { it.value.toPlainString() })

                dao.insertValuation(valuation("v2", date = dec3, value = "2").toEntity())
                assertEquals(listOf("2"), awaitItem().map { it.value.toPlainString() })
                cancelAndIgnoreRemainingEvents()
            }
        }

    @Test
    fun theTimelineHasEveryValuationOfEveryAssetSortedByDateThenCreation() =
        runTest {
            val dec3 = LocalDate.of(2026, 12, 3)
            repository.create(gold(), valuation("dec5", date = LocalDate.of(2026, 12, 5), value = "4"))
            dao.insertValuation(valuation("dec3-last", date = dec3, createdAt = 20L, value = "3").toEntity())
            dao.insertValuation(valuation("dec3-first", date = dec3, createdAt = 10L, value = "2").toEntity())
            repository.create(
                gold("later", status = AssetStatus.STOPPED),
                valuation("later-1", assetId = "later", date = LocalDate.of(2026, 12, 4), value = "9"),
            )

            assertEquals(
                listOf(
                    AssetTimeline(
                        "gold-1",
                        AssetStatus.TRACKED,
                        null,
                        listOf(
                            DatedValue(dec3, BigDecimal("2")),
                            DatedValue(dec3, BigDecimal("3")),
                            DatedValue(LocalDate.of(2026, 12, 5), BigDecimal("4")),
                        ),
                    ),
                    AssetTimeline(
                        "later",
                        AssetStatus.STOPPED,
                        9L,
                        listOf(DatedValue(LocalDate.of(2026, 12, 4), BigDecimal("9"))),
                    ),
                ),
                repository.observeValuationTimeline().first(),
            )
        }

    @Test
    fun theTimelineEmitsAgainWhenAValuationChangesOrAnAssetGoes() =
        runTest {
            repository.create(gold(), valuation("v1", date = LocalDate.of(2026, 12, 1), value = "1"))
            repository.create(gold("gold-2", name = "Vàng miếng"), valuation("w1", assetId = "gold-2", value = "5"))

            repository.observeValuationTimeline().test {
                assertEquals(listOf("gold-1", "gold-2"), awaitItem().map { it.assetId })

                repository.updateValuation(valuation("v1", date = LocalDate.of(2026, 12, 1), value = "2"))
                assertEquals(
                    BigDecimal("2"),
                    awaitItem()
                        .first()
                        .valuations
                        .single()
                        .value,
                )

                repository.delete("gold-2")
                assertEquals(listOf("gold-1"), awaitItem().map { it.assetId })
                cancelAndIgnoreRemainingEvents()
            }
        }
}
