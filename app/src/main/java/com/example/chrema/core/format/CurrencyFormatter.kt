package com.example.chrema.core.format

import java.math.BigDecimal
import java.text.NumberFormat
import java.util.Locale

private val currencyFormatterCache = ThreadLocal.withInitial {
    mutableMapOf<Locale, NumberFormat>()
}

private val percentFormatterCache = ThreadLocal.withInitial {
    mutableMapOf<Locale, NumberFormat>()
}

private val wholePercentFormatterCache = ThreadLocal.withInitial {
    mutableMapOf<Locale, NumberFormat>()
}

private val aprPercentFormatterCache = ThreadLocal.withInitial {
    mutableMapOf<Locale, NumberFormat>()
}

private fun cachedCurrencyFormatter(locale: Locale): NumberFormat {
    val map = currencyFormatterCache.get() ?: return createCurrencyFormatter(locale)
    return map.getOrPut(locale) { createCurrencyFormatter(locale) }
}

private fun createCurrencyFormatter(locale: Locale): NumberFormat =
    if (locale.country.isNotEmpty()) {
        NumberFormat.getCurrencyInstance(locale)
    } else {
        NumberFormat.getNumberInstance(locale)
    }

private fun cachedPercentFormatter(locale: Locale): NumberFormat {
    val map = percentFormatterCache.get() ?: return createPercentFormatter(locale)
    return map.getOrPut(locale) { createPercentFormatter(locale) }
}

private fun createPercentFormatter(locale: Locale): NumberFormat =
    NumberFormat.getPercentInstance(locale).apply {
        minimumFractionDigits = 0
        maximumFractionDigits = 1
    }

private fun cachedWholePercentFormatter(locale: Locale): NumberFormat {
    val map = wholePercentFormatterCache.get() ?: return createWholePercentFormatter(locale)
    return map.getOrPut(locale) { createWholePercentFormatter(locale) }
}

private fun createWholePercentFormatter(locale: Locale): NumberFormat =
    NumberFormat.getPercentInstance(locale).apply {
        maximumFractionDigits = 0
    }

private fun cachedAprPercentFormatter(locale: Locale): NumberFormat {
    val map = aprPercentFormatterCache.get() ?: return createAprPercentFormatter(locale)
    return map.getOrPut(locale) { createAprPercentFormatter(locale) }
}

private fun createAprPercentFormatter(locale: Locale): NumberFormat =
    NumberFormat.getPercentInstance(locale).apply {
        minimumFractionDigits = 0
        maximumFractionDigits = 2
    }

fun formatCurrency(
    amount: BigDecimal,
    locale: Locale = Locale.getDefault(),
): String = cachedCurrencyFormatter(locale).format(amount)

fun formatSignedCurrency(
    amount: BigDecimal,
    locale: Locale = Locale.getDefault(),
    showPositiveSign: Boolean = true,
): String = when (amount.signum()) {
    1 -> {
        val formatted = formatCurrency(amount = amount, locale = locale)
        if (showPositiveSign) "+$formatted" else formatted
    }
    -1 -> "-${formatCurrency(amount = amount.abs(), locale = locale)}"
    else -> formatCurrency(amount = BigDecimal.ZERO, locale = locale)
}

fun formatSignedPercent(
    percent: Double,
    locale: Locale = Locale.getDefault(),
): String {
    val formatter = cachedPercentFormatter(locale)
    val ratio = percent / 100.0
    return when {
        percent > 0.0 -> "+${formatter.format(ratio)}"
        percent < 0.0 -> "-${formatter.format(-ratio)}"
        else -> formatter.format(0.0)
    }
}

fun formatWholePercent(
    ratio: Float,
    locale: Locale = Locale.getDefault(),
): String = cachedWholePercentFormatter(locale).format(ratio.toDouble())

fun formatAprPercent(
    aprPercent: BigDecimal,
    locale: Locale = Locale.getDefault(),
): String = cachedAprPercentFormatter(locale).format(aprPercent.toDouble() / 100.0)
