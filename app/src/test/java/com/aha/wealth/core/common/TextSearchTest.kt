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
}
