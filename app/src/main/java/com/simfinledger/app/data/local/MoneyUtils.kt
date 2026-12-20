package com.simfinledger.app.data.local

import java.math.BigDecimal
import java.math.RoundingMode
import java.text.NumberFormat
import java.util.Currency
import java.util.Locale

object MoneyUtils {

    fun parseBigDecimal(amount: String): BigDecimal {
        val cleaned = amount.trim().replace(",", "")
        if (cleaned.isEmpty()) return BigDecimal.ZERO
        return cleaned.toBigDecimalOrNull() ?: BigDecimal.ZERO
    }

    fun parseAmountToCents(amount: String): Long {
        val decimal = parseBigDecimal(amount)
        return try {
            decimal.movePointRight(2).setScale(0, RoundingMode.HALF_UP).longValueExact()
        } catch (_: ArithmeticException) {
            0L
        }
    }

    fun formatCurrency(
        amount: String,
        currencyCode: String,
        showPlusForPositive: Boolean = false,
        locale: Locale = Locale.getDefault()
    ): String {
        return formatCurrency(
            amount = parseBigDecimal(amount),
            currencyCode = currencyCode,
            showPlusForPositive = showPlusForPositive,
            locale = locale
        )
    }

    fun formatCurrency(
        amount: BigDecimal,
        currencyCode: String,
        showPlusForPositive: Boolean = false,
        locale: Locale = Locale.getDefault()
    ): String {
        val normalizedCode = currencyCode.trim().uppercase(Locale.ROOT).ifEmpty { "USD" }
        val scaled = amount.setScale(2, RoundingMode.HALF_UP)

        val formattedAbs = runCatching {
            val currency = Currency.getInstance(normalizedCode)
            val formatter = NumberFormat.getCurrencyInstance(locale)
            formatter.currency = currency
            formatter.format(scaled.abs())
        }.getOrElse {
            "$normalizedCode ${scaled.abs().toPlainString()}"
        }

        return when {
            scaled.signum() < 0 -> "-$formattedAbs"
            scaled.signum() > 0 && showPlusForPositive -> "+$formattedAbs"
            else -> formattedAbs
        }
    }
}
