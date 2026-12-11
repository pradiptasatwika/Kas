package com.example.util

import java.text.DecimalFormat
import java.text.DecimalFormatSymbols
import java.util.Locale
import kotlin.math.abs

object FormatUtils {
    private val idLocale = Locale.forLanguageTag("id-ID")
    private val idrSymbols = DecimalFormatSymbols(idLocale).apply {
        groupingSeparator = '.'
        decimalSeparator = ','
    }

    private val integerFormatter = ThreadLocal.withInitial {
        DecimalFormat("#,###", idrSymbols)
    }

    fun formatRupiah(amount: Long, showPlusSign: Boolean = false, currency: String = "IDR"): String {
        val prefix = currencySymbol(currency)
        val absValue = abs(amount)
        val formattedNumber = integerFormatter.get()!!.format(absValue)
        return when {
            amount < 0L -> "-$prefix $formattedNumber"
            amount > 0L && showPlusSign -> "+$prefix $formattedNumber"
            else -> "$prefix $formattedNumber"
        }
    }

    fun formatCompactRupiah(amount: Long, currency: String = "IDR"): String {
        val prefix = currencySymbol(currency)
        val sign = if (amount < 0L) "-" else ""
        val absValue = abs(amount)
        return when {
            absValue >= 1_000_000_000L -> {
                val billions = absValue / 1_000_000_000.0
                "$sign$prefix ${trimTrailingZero(billions)} M"
            }
            absValue >= 1_000_000L -> {
                val millions = absValue / 1_000_000.0
                "$sign$prefix ${trimTrailingZero(millions)} jt"
            }
            absValue >= 10_000L -> {
                val thousands = absValue / 1_000L
                "$sign$prefix ${thousands}rb"
            }
            else -> "$sign$prefix ${integerFormatter.get()!!.format(absValue)}"
        }
    }

    fun formatPlainInteger(amount: Long): String {
        return integerFormatter.get()!!.format(amount)
    }

    fun formatMaskedRupiah(
        currency: String = "IDR",
        dots: Int = 7,
        prefixSign: String = ""
    ): String {
        val prefix = currencySymbol(currency)
        val mask = "•".repeat(dots.coerceAtLeast(3))
        return "$prefixSign$prefix $mask"
    }

    fun parseIntegerDigits(raw: String): Long {
        val digitsOnly = raw.filter { it.isDigit() }
        if (digitsOnly.isEmpty()) return 0L
        return digitsOnly.take(15).toLongOrNull() ?: 0L
    }

    fun currencySymbol(currency: String): String {
        return when (currency.uppercase(Locale.US)) {
            "IDR" -> "Rp"
            "USD" -> "$"
            "SGD" -> "S$"
            "EUR" -> "€"
            "MYR" -> "RM"
            else -> currency
        }
    }

    private fun trimTrailingZero(value: Double): String {
        val rounded = String.format(idLocale, "%.1f", value)
        return if (rounded.endsWith(",0")) rounded.dropLast(2) else rounded
    }
}
