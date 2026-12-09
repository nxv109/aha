package com.aha.wealth.domain.csvimport

import com.aha.wealth.domain.asset.AssetUnit
import com.aha.wealth.domain.asset.ValuationMethod
import com.aha.wealth.domain.platform.PlatformType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class CsvVocabularyLookupTest {
    @Test
    fun fixedValuesAreFoundWithOrWithoutMarks() {
        assertEquals(AssetUnit.CHI, CsvVocabulary.unitOf("chỉ"))
        assertEquals(AssetUnit.FUND_CERT, CsvVocabulary.unitOf("ccq"))
        assertEquals(AssetUnit.SHARE, CsvVocabulary.unitOf(" Co phieu "))
        assertEquals(PlatformType.SECURITIES, CsvVocabulary.platformTypeOf("Công ty chứng khoán"))
        assertEquals(PlatformType.CASH, CsvVocabulary.platformTypeOf("tien mat/ket"))
        assertEquals(ValuationMethod.QUANTITY_PRICE, CsvVocabulary.methodOf("Số lượng × giá"))
        assertEquals(ValuationMethod.QUANTITY_PRICE, CsvVocabulary.methodOf("so luong x gia"))
        assertEquals(ValuationMethod.TOTAL_VALUE, CsvVocabulary.methodOf("TỔNG GIÁ TRỊ"))
    }

    @Test
    fun anUnknownValueIsNotFound() {
        assertNull(CsvVocabulary.unitOf("kg"))
        assertNull(CsvVocabulary.platformTypeOf("Sàn crypto"))
        assertNull(CsvVocabulary.methodOf("Giá thị trường"))
    }

    @Test
    fun defaultGroupsAreFoundByTheirNameKey() {
        assertEquals("deposit", CsvVocabulary.defaultCategoryIdOf("tiền gửi"))
        assertEquals("other", CsvVocabulary.defaultCategoryIdOf(" Tài  sản khác "))
        assertNull(CsvVocabulary.defaultCategoryIdOf("tien gui"))
        assertNull(CsvVocabulary.defaultCategoryIdOf("Crypto"))
    }
}
