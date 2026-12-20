package com.simfinledger.app

import com.simfinledger.app.data.local.MoneyUtils
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Locale

class MoneyUtilsTest {

    @Test
    fun parseAmountToCents_handlesPositiveNegativeAndDecimals() {
        assertEquals(-4520L, MoneyUtils.parseAmountToCents("-45.20"))
        assertEquals(125000L, MoneyUtils.parseAmountToCents("1250.00"))
        assertEquals(0L, MoneyUtils.parseAmountToCents("0"))
        assertEquals(1999L, MoneyUtils.parseAmountToCents("19.994"))
        assertEquals(2000L, MoneyUtils.parseAmountToCents("19.995"))
        assertEquals(123456L, MoneyUtils.parseAmountToCents("1,234.56"))
        assertEquals(0L, MoneyUtils.parseAmountToCents("not-a-number"))
    }

    @Test
    fun formatCurrency_formatsUsdWithSignOptions() {
        assertEquals("-$45.20", MoneyUtils.formatCurrency("-45.20", "USD", showPlusForPositive = true, locale = Locale.US))
        assertEquals("+$1,250.00", MoneyUtils.formatCurrency("1250.00", "USD", showPlusForPositive = true, locale = Locale.US))
        assertEquals("$1,250.00", MoneyUtils.formatCurrency("1250.00", "USD", showPlusForPositive = false, locale = Locale.US))
        assertEquals("$0.00", MoneyUtils.formatCurrency("0.00", "USD", showPlusForPositive = true, locale = Locale.US))
    }

    @Test
    fun formatCurrency_fallsBackForCustomNonIsoCurrency() {
        val formatted = MoneyUtils.formatCurrency("250.5", "PTS", showPlusForPositive = false, locale = Locale.US)
        assertTrue(formatted.contains("PTS"))
        assertTrue(formatted.contains("250.50"))
    }
}
