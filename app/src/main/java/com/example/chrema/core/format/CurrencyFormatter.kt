package com.example.chrema.core.format

import java.math.BigDecimal
import java.text.NumberFormat
import java.util.Locale

fun formatCurrency(
    amount: BigDecimal,
    locale: Locale = Locale.getDefault(),
): String {
    val formatter = if (locale.country.isNotEmpty()) {
        NumberFormat.getCurrencyInstance(locale)
    } else {
        NumberFormat.getNumberInstance(locale)
    }
    return formatter.format(amount)
}
