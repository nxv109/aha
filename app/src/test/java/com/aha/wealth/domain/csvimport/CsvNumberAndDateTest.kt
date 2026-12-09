package com.aha.wealth.domain.csvimport

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.math.BigDecimal
import java.time.LocalDate

class CsvNumberAndDateTest {
    @Test
    fun vietnameseNumbersAreRead() {
        assertEquals(BigDecimal("1234567"), CsvNumber.parse("1.234.567"))
        assertEquals(BigDecimal("1234567"), CsvNumber.parse("1234567"))
        assertEquals(BigDecimal("1.5"), CsvNumber.parse("1,5"))
        assertEquals(BigDecimal("0.000125"), CsvNumber.parse("0,000125"))
        assertEquals(BigDecimal("200000000"), CsvNumber.parse(" 200.000.000 ₫ "))
        assertEquals(BigDecimal("1000.25"), CsvNumber.parse("1.000,25"))
        assertEquals(BigDecimal("85000"), CsvNumber.parse("₫85.000"))
    }

    @Test
    fun anAmbiguousNumberIsAnErrorNeverAGuess() {
        listOf("1000.5", "1,234,567", "-5", "1.23", "", "abc", "1 000", "12.3456").forEach {
            assertNull(it, CsvNumber.parse(it))
        }
    }

    @Test
    fun datesAreReadInBothForms() {
        assertEquals(LocalDate.of(2026, 12, 5), CsvDate.parse("05/12/2026"))
        assertEquals(LocalDate.of(2026, 12, 5), CsvDate.parse(" 2026-12-05 "))
    }

    @Test
    fun anImpossibleOrShortDateIsRejected() {
        listOf("31/02/2026", "5/12/26", "2026-02-30", "12/05", "hôm nay").forEach {
            assertNull(it, CsvDate.parse(it))
        }
    }
}
