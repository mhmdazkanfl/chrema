package com.example.chrema.core.format

import androidx.compose.foundation.text.input.InputTransformation
import androidx.compose.foundation.text.input.OutputTransformation
import androidx.compose.foundation.text.input.TextFieldBuffer
import androidx.compose.foundation.text.input.insert
import androidx.compose.runtime.Immutable
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.input.OffsetMapping
import androidx.compose.ui.text.input.TransformedText
import androidx.compose.ui.text.input.VisualTransformation
import java.math.BigDecimal
import java.text.DecimalFormat
import java.text.NumberFormat
import java.util.Locale

private const val MAX_INTEGER_DIGITS = 15

@Immutable
data class LocaleCurrencyFormatSpec(
    val currencySymbol: String,
    val positivePrefix: String,
    val positiveSuffix: String,
    val negativePrefix: String,
    val negativeSuffix: String,
    val groupingSeparator: Char,
    val decimalSeparator: Char,
    val isGroupingUsed: Boolean,
    val groupingSize: Int,
    val maxFractionDigits: Int,
) {
    companion object {
        fun forLocale(locale: Locale): LocaleCurrencyFormatSpec {
            val hasCountry = locale.country.isNotEmpty()
            val numberFormat = if (hasCountry) {
                NumberFormat.getCurrencyInstance(locale)
            } else {
                NumberFormat.getNumberInstance(locale)
            }
            val decimalFormat = numberFormat as? DecimalFormat
            val symbols = decimalFormat?.decimalFormatSymbols

            val maxFractionDigits = numberFormat.maximumFractionDigits.coerceAtLeast(0)
            val groupingSize = decimalFormat?.groupingSize?.takeIf { it > 0 } ?: 3
            val currencySymbol = if (hasCountry) {
                symbols?.currencySymbol.orEmpty()
            } else {
                ""
            }

            return LocaleCurrencyFormatSpec(
                currencySymbol = currencySymbol,
                positivePrefix = decimalFormat?.positivePrefix.orEmpty(),
                positiveSuffix = decimalFormat?.positiveSuffix.orEmpty(),
                negativePrefix = decimalFormat?.negativePrefix ?: "-",
                negativeSuffix = decimalFormat?.negativeSuffix.orEmpty(),
                groupingSeparator = symbols?.groupingSeparator ?: ',',
                decimalSeparator = symbols?.monetaryDecimalSeparator
                    ?: symbols?.decimalSeparator
                    ?: '.',
                isGroupingUsed = numberFormat.isGroupingUsed,
                groupingSize = groupingSize,
                maxFractionDigits = maxFractionDigits,
            )
        }
    }
}

/**
 * Sanitizes raw user text into a canonical numeric representation (`-?[0-9]*(\.[0-9]*)?`)
 * suitable for [LocaleCurrencyVisualTransformation] and [parseCurrencyInput].
 */
fun sanitizeCurrencyInput(
    raw: String,
    spec: LocaleCurrencyFormatSpec,
): String {
    if (raw.isEmpty()) return ""

    val trimmed = raw.trim()
    val isNegative = trimmed.startsWith('-')
    val unsigned = if (isNegative) trimmed.drop(1) else trimmed

    val hasGrouping = unsigned.contains(spec.groupingSeparator)
    val hasDecimal = unsigned.contains(spec.decimalSeparator)
    val hasDifferentSeparators = spec.groupingSeparator != spec.decimalSeparator

    // Normalize pasted strings that contain both grouping and decimal separators,
    // or multiple occurrences of the grouping separator.
    val cleaned = when {
        hasDifferentSeparators && hasGrouping && hasDecimal -> {
            unsigned.filter { it != spec.groupingSeparator }
        }

        hasGrouping && (unsigned.count { it == spec.groupingSeparator } > 1) -> {
            unsigned.filter { it != spec.groupingSeparator }
        }

        else -> unsigned
    }

    val integerDigits = StringBuilder()
    val fractionDigits = StringBuilder()
    var seenDecimal = false

    for (ch in cleaned) {
        when {
            ch.isDigit() -> {
                if (!seenDecimal) {
                    if (integerDigits.length < MAX_INTEGER_DIGITS) {
                        integerDigits.append(ch)
                    }
                } else if (fractionDigits.length < spec.maxFractionDigits) {
                    fractionDigits.append(ch)
                }
            }

            (ch == '.' || ch == spec.decimalSeparator || ch == ',') &&
                spec.maxFractionDigits > 0 &&
                !seenDecimal -> {
                seenDecimal = true
            }
        }
    }

    val normalizedInteger = when {
        integerDigits.isEmpty() && seenDecimal -> "0"
        integerDigits.isEmpty() -> ""
        else -> {
            val stripped = integerDigits.toString().trimStart('0')
            stripped.ifEmpty { "0" }
        }
    }

    if (normalizedInteger.isEmpty() && !seenDecimal) {
        return if (isNegative) "-" else ""
    }

    return buildString {
        if (isNegative) append('-')
        append(normalizedInteger)
        if (seenDecimal) {
            append('.')
            append(fractionDigits)
        }
    }
}

fun parseCurrencyInput(sanitized: String): BigDecimal? {
    if (sanitized.isEmpty() || sanitized == "-") return null
    val normalized = if (sanitized.endsWith('.')) {
        sanitized.dropLast(1)
    } else {
        sanitized
    }
    if (normalized.isEmpty() || normalized == "-") return null
    return runCatching { BigDecimal(normalized) }.getOrNull()
}

class LocaleCurrencyVisualTransformation(
    private val spec: LocaleCurrencyFormatSpec,
    private val includeAffixes: Boolean = true,
) : VisualTransformation {

    override fun filter(text: AnnotatedString): TransformedText {
        val original = text.text
        if (original.isEmpty()) {
            return TransformedText(AnnotatedString(""), OffsetMapping.Identity)
        }

        val isNegative = original.startsWith('-')
        val prefix = when {
            includeAffixes && isNegative -> spec.negativePrefix
            includeAffixes -> spec.positivePrefix
            isNegative -> "-"
            else -> ""
        }
        val suffix = when {
            includeAffixes && isNegative -> spec.negativeSuffix
            includeAffixes -> spec.positiveSuffix
            else -> ""
        }

        val numberStart = if (isNegative) 1 else 0
        val dotIndex = original.indexOf('.', startIndex = numberStart)
        val intEnd = if (dotIndex >= 0) dotIndex else original.length
        val integerLength = intEnd - numberStart

        val transformedBuilder = StringBuilder(original.length + prefix.length + suffix.length + 6)
        val originalToTransformed = IntArray(original.length + 1)

        if (isNegative) {
            originalToTransformed[0] = 0
            transformedBuilder.append(prefix)
            originalToTransformed[1] = transformedBuilder.length
        } else {
            transformedBuilder.append(prefix)
            originalToTransformed[0] = transformedBuilder.length
        }

        for (i in numberStart until intEnd) {
            transformedBuilder.append(original[i])
            val origNextIndex = i + 1
            originalToTransformed[origNextIndex] = transformedBuilder.length

            val remainingDigits = intEnd - origNextIndex
            if (
                spec.isGroupingUsed &&
                integerLength > spec.groupingSize &&
                remainingDigits > 0 &&
                remainingDigits % spec.groupingSize == 0
            ) {
                transformedBuilder.append(spec.groupingSeparator)
            }
        }

        if (dotIndex >= 0) {
            transformedBuilder.append(spec.decimalSeparator)
            originalToTransformed[dotIndex + 1] = transformedBuilder.length

            for (i in (dotIndex + 1) until original.length) {
                transformedBuilder.append(original[i])
                originalToTransformed[i + 1] = transformedBuilder.length
            }
        }

        transformedBuilder.append(suffix)
        val transformedText = transformedBuilder.toString()

        val transformedToOriginal = IntArray(transformedText.length + 1)
        var origCursor = 0
        for (transOffset in 0..transformedText.length) {
            while (
                origCursor < original.length &&
                originalToTransformed[origCursor + 1] <= transOffset
            ) {
                origCursor++
            }
            transformedToOriginal[transOffset] = origCursor
        }

        val offsetMapping = object : OffsetMapping {
            override fun originalToTransformed(offset: Int): Int =
                originalToTransformed[offset.coerceIn(0, original.length)]

            override fun transformedToOriginal(offset: Int): Int =
                transformedToOriginal[offset.coerceIn(0, transformedText.length)]
        }

        return TransformedText(
            text = AnnotatedString(transformedText),
            offsetMapping = offsetMapping,
        )
    }

    override fun equals(other: Any?): Boolean =
        (this === other) || (
            (other is LocaleCurrencyVisualTransformation) &&
                (spec == other.spec) &&
                (includeAffixes == other.includeAffixes)
            )

    override fun hashCode(): Int = (31 * spec.hashCode()) + includeAffixes.hashCode()
}

class LocaleCurrencyInputTransformation(
    private val spec: LocaleCurrencyFormatSpec,
) : InputTransformation {

    override fun TextFieldBuffer.transformInput() {
        val proposed = asCharSequence().toString()
        val sanitized = sanitizeCurrencyInput(raw = proposed, spec = spec)
        if (sanitized == proposed) return

        if (sanitized == originalText.toString()) {
            revertAllChanges()
        } else {
            replace(start = 0, end = length, text = sanitized)
        }
    }

    override fun equals(other: Any?): Boolean =
        (this === other) || (
            (other is LocaleCurrencyInputTransformation) && (spec == other.spec)
            )

    override fun hashCode(): Int = spec.hashCode()
}

class LocaleCurrencyOutputTransformation(
    private val spec: LocaleCurrencyFormatSpec,
    private val includeAffixes: Boolean = true,
) : OutputTransformation {

    override fun TextFieldBuffer.transformOutput() {
        if (length == 0) return

        val isNegative = charAt(0) == '-'
        val prefix = when {
            includeAffixes && isNegative -> spec.negativePrefix
            includeAffixes -> spec.positivePrefix
            isNegative -> "-"
            else -> ""
        }
        val suffix = when {
            includeAffixes && isNegative -> spec.negativeSuffix
            includeAffixes -> spec.positiveSuffix
            else -> ""
        }

        val numberStart = if (isNegative) 1 else 0
        var dotIndex = -1
        for (i in numberStart until length) {
            if (charAt(i) == '.') {
                dotIndex = i
                break
            }
        }

        val intEnd = if (dotIndex >= 0) dotIndex else length
        val integerLength = intEnd - numberStart

        if (suffix.isNotEmpty()) {
            insert(length, suffix)
        }

        if (dotIndex >= 0 && spec.decimalSeparator != '.') {
            replace(dotIndex, dotIndex + 1, spec.decimalSeparator.toString())
        }

        if (spec.isGroupingUsed && integerLength > spec.groupingSize) {
            var groupPos = intEnd - spec.groupingSize
            val separator = spec.groupingSeparator.toString()
            while (groupPos > numberStart) {
                insert(groupPos, separator)
                groupPos -= spec.groupingSize
            }
        }

        if (isNegative) {
            if (prefix != "-") {
                replace(0, 1, prefix)
            }
        } else if (prefix.isNotEmpty()) {
            insert(0, prefix)
        }
    }

    override fun equals(other: Any?): Boolean =
        (this === other) || (
            (other is LocaleCurrencyOutputTransformation) &&
                (spec == other.spec) &&
                (includeAffixes == other.includeAffixes)
            )

    override fun hashCode(): Int = (31 * spec.hashCode()) + includeAffixes.hashCode()
}
