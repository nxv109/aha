package com.aha.wealth.domain.report

import app.cash.turbine.test
import com.aha.wealth.domain.asset.AssetStatus
import com.aha.wealth.domain.asset.InMemoryAssetCategoryRepository
import com.aha.wealth.domain.asset.InMemoryAssetRepository
import com.aha.wealth.domain.asset.ObserveAssetsUseCase
import com.aha.wealth.domain.asset.fixedAssetClock
import com.aha.wealth.domain.asset.testPlatform
import com.aha.wealth.domain.asset.testToday
import com.aha.wealth.domain.asset.testZone
import com.aha.wealth.domain.platform.InMemoryPlatformRepository
import com.aha.wealth.domain.transaction.sampleAssets
import com.aha.wealth.domain.transaction.sampleFpt
import com.aha.wealth.domain.transaction.sampleValuation
import com.aha.wealth.domain.transaction.sampleValuations
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test
import java.math.BigDecimal

class ObserveCostValueReportUseCaseTest {
    private val assets = InMemoryAssetRepository(sampleAssets, sampleValuations)

    private fun TestScope.useCase() =
        ObserveCostValueReportUseCase(
            ObserveAssetsUseCase(
                assets,
                InMemoryPlatformRepository(listOf(testPlatform("tcbs", "TCBS"), testPlatform())),
                InMemoryAssetCategoryRepository(),
                fixedAssetClock,
                testZone,
            ),
            StandardTestDispatcher(testScheduler),
        )

    @Test
    fun stoppingAnAssetTakesItOutOfTheTable() =
        runTest {
            useCase()().test {
                val before = awaitItem()
                assertEquals(listOf("stock", "fund"), before.groups.map { it.category.id })
                assertEquals(BigDecimal("10000000"), before.total!!.gain)

                assets.update(sampleFpt.copy(status = AssetStatus.STOPPED, stoppedAt = 2L))

                val after = awaitItem()
                assertEquals(listOf("fund"), after.groups.map { it.category.id })
                assertEquals(BigDecimal("5000000"), after.total!!.gain)
                assertEquals(1, after.withCost)
                assertEquals(2, after.tracked)
            }
        }

    @Test
    fun aNewValueChangesTheGain() =
        runTest {
            useCase()().test {
                awaitItem()

                assets.addValuation(sampleValuation("fund-b", "40000000", date = testToday).copy(id = "v-new"), null)

                val fund = awaitItem().groups.single { it.category.id == "fund" }.line
                assertEquals(BigDecimal("-5000000"), fund.gain)
                assertEquals(BigDecimal("-11.1"), fund.percent)
            }
        }
}
