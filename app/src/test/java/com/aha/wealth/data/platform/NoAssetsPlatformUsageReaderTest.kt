package com.aha.wealth.data.platform

import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Test

class NoAssetsPlatformUsageReaderTest {
    @Test
    fun beforeAssetsExistNoPlatformHasHoldings() =
        runTest {
            assertEquals(emptyMap<String, Any>(), NoAssetsPlatformUsageReader().observeHoldings().first())
        }

    @Test
    fun beforeAssetsExistNoPlatformHasAssetsOrHistory() =
        runTest {
            val reader = NoAssetsPlatformUsageReader()

            assertEquals(0, reader.activeAssetCount("any"))
            assertFalse(reader.hasAnyAsset("any"))
        }
}
