package com.aha.wealth.presentation.csvimport

import androidx.test.core.app.ApplicationProvider
import com.aha.wealth.R
import com.aha.wealth.domain.asset.AssetStatus
import com.aha.wealth.domain.asset.AssetUnit
import com.aha.wealth.domain.asset.DefaultAssetCategories
import com.aha.wealth.domain.asset.ValuationMethod
import com.aha.wealth.domain.csvimport.CsvVocabulary
import com.aha.wealth.domain.platform.PlatformType
import com.aha.wealth.domain.transaction.TransactionType
import com.aha.wealth.presentation.asset.categoryLabelRes
import com.aha.wealth.presentation.asset.labelRes
import com.aha.wealth.presentation.platform.labelRes
import com.aha.wealth.presentation.transaction.labelRes
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/** The names a CSV file uses are the names the app shows, so a file filled in from the screen reads back. */
@RunWith(RobolectricTestRunner::class)
class CsvVocabularyTest {
    private val context = ApplicationProvider.getApplicationContext<android.content.Context>()

    private fun text(id: Int) = context.getString(id)

    @Test
    fun theNamesAreTheAppsOwn() {
        DefaultAssetCategories.all.forEach {
            assertEquals(
                text(categoryLabelRes(it.id)),
                CsvVocabulary.categoryName(it.id),
            )
        }
        AssetUnit.entries.forEach { assertEquals(text(it.labelRes), CsvVocabulary.unitName(it)) }
        PlatformType.entries.forEach { assertEquals(text(it.labelRes), CsvVocabulary.platformTypeName(it)) }
        ValuationMethod.entries.forEach { assertEquals(text(it.labelRes), CsvVocabulary.methodName(it)) }
        TransactionType.entries.forEach { assertEquals(text(it.labelRes), CsvVocabulary.transactionTypeName(it)) }
        assertEquals(text(R.string.asset_filter_tracked), CsvVocabulary.statusName(AssetStatus.TRACKED))
        assertEquals(text(R.string.asset_filter_stopped), CsvVocabulary.statusName(AssetStatus.STOPPED))
    }
}
