package com.aha.wealth.domain.history

import app.cash.turbine.test
import com.aha.wealth.core.common.Clock
import com.aha.wealth.domain.asset.DefaultAssetCategories
import com.aha.wealth.domain.asset.InMemoryAssetCategoryRepository
import com.aha.wealth.domain.asset.InMemoryAssetRepository
import com.aha.wealth.domain.asset.ObserveAssetsUseCase
import com.aha.wealth.domain.asset.testZone
import com.aha.wealth.domain.dashboard.DashboardSample
import com.aha.wealth.domain.dashboard.DashboardSample.valuation
import com.aha.wealth.domain.dashboard.ObserveChangeBaselineUseCase
import com.aha.wealth.domain.dashboard.ObserveDashboardUseCase
import com.aha.wealth.domain.history.WealthHistorySample.point
import com.aha.wealth.domain.platform.InMemoryPlatformRepository
import com.aha.wealth.domain.quickupdate.InMemoryQuickUpdateRepository
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.Instant
import java.time.LocalDate

/** W5 and W9 of F-010, on the sample of the spec's Success Criteria (today 05/12/2026). */
class ObserveWealthHistoryUseCaseTest {
    private var now = Instant.parse("2026-12-05T03:00:00Z").toEpochMilli()
    private val clock =
        object : Clock {
            override fun nowMillis() = now
        }

    private val sav20Nov = valuation("sav-2", "sav", LocalDate.of(2026, 11, 20), "204000000")
    private val repository =
        InMemoryAssetRepository(
            listOf(
                DashboardSample.saving,
                DashboardSample.fpt,
                DashboardSample.stopped(DashboardSample.gold, WealthHistorySample.goldStoppedAt),
            ),
            listOf(
                valuation("sav-1", "sav", LocalDate.of(2026, 9, 15), "200000000"),
                sav20Nov,
                valuation("fpt-1", "fpt", LocalDate.of(2026, 10, 10), "80000000", "1000", "80000"),
                valuation("fpt-2", "fpt", WealthHistorySample.today, "90000000", "1000", "90000"),
                valuation("gold-1", "gold", LocalDate.of(2026, 9, 1), "15000000", "2", "7500000"),
            ),
        )

    private fun TestScope.useCase() =
        ObserveWealthHistoryUseCase(repository, clock, testZone, StandardTestDispatcher(testScheduler))

    private suspend fun TestScope.dashboardTotal() =
        ObserveDashboardUseCase(
            ObserveAssetsUseCase(
                repository,
                InMemoryPlatformRepository(DashboardSample.platforms),
                InMemoryAssetCategoryRepository(DefaultAssetCategories.all),
                clock,
                testZone,
            ),
            InMemoryPlatformRepository(DashboardSample.platforms),
            ObserveChangeBaselineUseCase(InMemoryQuickUpdateRepository(repository), repository, testZone),
            StandardTestDispatcher(testScheduler),
        )().first().total

    @Test
    fun theSampleGivesOnePointPerMonthAndTheLastIsTheTotalOfS0() =
        runTest {
            val points = useCase()().first()

            assertEquals(WealthHistorySample.expected, points)
            assertEquals(dashboardTotal(), points.last().value)
        }

    @Test
    fun editingAValuationChangesItsMonthAndTheLastPointStillMatchesS0() =
        runTest {
            useCase()().test {
                awaitItem()

                repository.updateValuation(sav20Nov.copy(value = "200000000".toBigDecimal()))
                val points = awaitItem()

                assertEquals(point(2026, 11, "280000000"), points[2])
                assertEquals(point(2026, 12, "290000000"), points.last())
                assertEquals(dashboardTotal(), points.last().value)
                cancelAndIgnoreRemainingEvents()
            }
        }

    @Test
    fun stoppingOrDeletingAnAssetUpdatesThePoints() =
        runTest {
            useCase()().test {
                awaitItem()

                repository.update(DashboardSample.stopped(DashboardSample.fpt, now))
                assertEquals(point(2026, 12, "204000000"), awaitItem().last())

                repository.delete("gold")
                assertEquals(point(2026, 9, "200000000"), awaitItem().first())
                cancelAndIgnoreRemainingEvents()
            }
        }

    @Test
    fun todayIsReadAgainAtEachEmission() =
        runTest {
            useCase()().test {
                assertEquals(4, awaitItem().size)

                now = Instant.parse("2027-01-02T03:00:00Z").toEpochMilli()
                repository.deleteValuation("gold-1")

                assertEquals(point(2027, 1, "294000000"), awaitItem().last())
                cancelAndIgnoreRemainingEvents()
            }
        }
}
