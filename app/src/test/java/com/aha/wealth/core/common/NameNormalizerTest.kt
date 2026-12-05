package com.aha.wealth.core.common

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Test

class NameNormalizerTest {
    @Test
    fun displayName_trimsEndsAndCollapsesInnerWhitespace() {
        assertEquals("Ví MoMo", NameNormalizer.displayName("  Ví   MoMo "))
    }

    @Test
    fun displayName_treatsTabsNewlinesAndNoBreakSpacesAsWhitespace() {
        assertEquals("Ví MoMo", NameNormalizer.displayName("\tVí  \nMoMo "))
    }

    @Test
    fun displayName_collapsesNoBreakAndOtherUnicodeSpaces() {
        assertEquals("Ví MoMo Pay", NameNormalizer.displayName("\u00A0Ví\u00A0\u00A0MoMo\u2003\u3000Pay\u00A0"))
    }

    @Test
    fun displayName_keepsCharactersOutsideTheBasicPlane() {
        assertEquals("Quỹ 💰 vàng", NameNormalizer.displayName(" Quỹ  💰\tvàng "))
    }

    @Test
    fun displayName_ofBlankInputIsEmpty() {
        assertEquals("", NameNormalizer.displayName("   "))
    }

    @Test
    fun key_ignoresCaseIncludingVietnameseDiacritics() {
        assertEquals(NameNormalizer.key("ví momo"), NameNormalizer.key("VÍ MOMO"))
    }

    @Test
    fun key_isTheSameForDecomposedAndPrecomposedInput() {
        val precomposed = "Ví MoMo".let { java.text.Normalizer.normalize(it, java.text.Normalizer.Form.NFC) }
        val decomposed = "Ví MoMo"

        assertNotEquals(precomposed, decomposed)
        assertEquals(NameNormalizer.key(precomposed), NameNormalizer.key(decomposed))
    }

    @Test
    fun key_ignoresExtraWhitespace() {
        assertEquals(NameNormalizer.key("Ví MoMo"), NameNormalizer.key("  Ví   MoMo "))
    }

    @Test
    fun key_keepsDifferentDiacriticsApart() {
        assertNotEquals(NameNormalizer.key("An"), NameNormalizer.key("Ân"))
    }
}
