package id.unsia.kasirku.util

import kotlin.math.abs

object CurrencyFormatter {
    fun formatRupiah(amount: Long): String {
        val isNegative = amount < 0
        val digits = abs(amount).toString()
        val grouped = buildString {
            digits.forEachIndexed { index, ch ->
                val remaining = digits.length - index
                if (index > 0 && remaining % 3 == 0) {
                    append('.')
                }
                append(ch)
            }
        }
        return if (isNegative) "-Rp $grouped" else "Rp $grouped"
    }

    fun parseAmount(raw: String): Long {
        val cleaned = raw.filter { it.isDigit() }
        return cleaned.toLongOrNull() ?: 0L
    }
}
