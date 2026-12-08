package com.aha.wealth.core.common

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class TextSearchTest {
    @Test
    fun foldingDropsMarksAndCase() {
        assertEquals("quy mo dong a", TextSearch.fold("Quỹ mở Đông Á"))
        assertEquals("tiet kiem", TextSearch.fold("TIẾT KIỆM"))
    }

    @Test
    fun aQueryWithoutMarksFindsAnyField() {
        assertTrue(TextSearch.matches("quy mo", "Quỹ mở B", null))
        assertTrue(TextSearch.matches("FPT", "Cổ phiếu fpt"))
        assertTrue(TextSearch.matches("thang 12", "FPT", "mua thêm theo kế hoạch tháng 12"))
        assertFalse(TextSearch.matches("vang", "Quỹ mở B", null))
    }

    @Test
    fun aBlankQueryMatchesEverything() {
        assertTrue(TextSearch.matches("  ", "FPT"))
    }

    @Test
    fun foldingTrimsAndJoinsSpacesAndTreatsComposedAndDecomposedTheSame() {
        assertEquals("so tiet", TextSearch.fold("  Sổ   tiết  "))
        assertEquals("dong", TextSearch.fold("Đồng"))
        val composed = java.text.Normalizer.normalize("Tiết Kiệm", java.text.Normalizer.Form.NFC)
        val decomposed = java.text.Normalizer.normalize("Tiết Kiệm", java.text.Normalizer.Form.NFD)
        assertEquals(TextSearch.fold(composed), TextSearch.fold(decomposed))
    }

    @Test
    fun everyWordMustAppearInSomeField() {
        assertTrue(TextSearch.matchesEveryWord("fpt tcbs", listOf("FPT", "TCBS", null)))
        assertFalse(TextSearch.matchesEveryWord("fpt vcb", listOf("FPT", "TCBS", null)))
        assertTrue(
            TextSearch.matchesEveryWord("dao han", listOf("Sổ tiết kiệm 12 tháng", "Vietcombank", "đáo hạn tháng 6")),
        )
        assertTrue(TextSearch.matchesEveryWord("tiet  KIEM ", listOf("Sổ tiết kiệm online", "Techcombank", null)))
    }

    @Test
    fun aBlankQueryMatchesEveryAssetAndNullFieldsAreSkipped() {
        assertTrue(TextSearch.matchesEveryWord("   ", listOf("FPT")))
        assertTrue(TextSearch.matchesEveryWord("", listOf(null)))
        assertFalse(TextSearch.matchesEveryWord("fpt", listOf(null, null)))
    }
}
