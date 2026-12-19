package id.unsia.kasirku

import id.unsia.kasirku.util.CurrencyFormatter
import org.junit.Assert.assertEquals
import org.junit.Test

class CurrencyFormatterTest {

    @Test
    fun formatRupiah_formatsAmountsWithDotThousandsSeparator() {
        assertEquals("Rp 0", CurrencyFormatter.formatRupiah(0L))
        assertEquals("Rp 500", CurrencyFormatter.formatRupiah(500L))
        assertEquals("Rp 22.000", CurrencyFormatter.formatRupiah(22000L))
        assertEquals("Rp 1.250.000", CurrencyFormatter.formatRupiah(1250000L))
        assertEquals("-Rp 5.000", CurrencyFormatter.formatRupiah(-5000L))
    }

    @Test
    fun parseAmount_extractsNumericValueSafely() {
        assertEquals(50000L, CurrencyFormatter.parseAmount("50000"))
        assertEquals(50000L, CurrencyFormatter.parseAmount("Rp 50.000"))
        assertEquals(0L, CurrencyFormatter.parseAmount(""))
        assertEquals(0L, CurrencyFormatter.parseAmount("abc"))
    }
}
