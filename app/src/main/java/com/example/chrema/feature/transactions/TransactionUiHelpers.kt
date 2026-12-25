package com.example.chrema.feature.transactions

import android.text.format.DateFormat
import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.ListItemShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedListItem
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.chrema.R
import com.example.chrema.core.format.formatCurrency
import com.example.chrema.data.repository.TransactionRecord
import com.example.chrema.data.repository.TransactionType
import com.example.chrema.ui.theme.ChremaThemeDefaults
import java.math.BigDecimal
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

private val TransactionSingleItemShape = RoundedCornerShape(20.dp)
private val TransactionTopItemShape = RoundedCornerShape(
    topStart = 20.dp,
    topEnd = 20.dp,
    bottomStart = 6.dp,
    bottomEnd = 6.dp,
)
private val TransactionMiddleItemShape = RoundedCornerShape(6.dp)
private val TransactionBottomItemShape = RoundedCornerShape(
    topStart = 6.dp,
    topEnd = 6.dp,
    bottomStart = 20.dp,
    bottomEnd = 20.dp,
)

fun transactionRowShape(index: Int, count: Int): Shape = when {
    count <= 1 -> TransactionSingleItemShape
    index == 0 -> TransactionTopItemShape
    index == (count - 1) -> TransactionBottomItemShape
    else -> TransactionMiddleItemShape
}

@StringRes
fun TransactionType.labelRes(): Int = when (this) {
    TransactionType.EXPENSE -> R.string.transactions_filter_expense
    TransactionType.INCOME -> R.string.transactions_filter_income
    TransactionType.TRANSFER -> R.string.transactions_filter_transfer
}

@DrawableRes
fun TransactionType.iconRes(): Int = when (this) {
    TransactionType.EXPENSE -> R.drawable.ic_expense
    TransactionType.INCOME -> R.drawable.ic_income
    TransactionType.TRANSFER -> R.drawable.ic_swap_horiz
}

@Composable
fun transactionTypeAccentColor(type: TransactionType): Color {
    val extended = ChremaThemeDefaults.extendedColors
    return when (type) {
        TransactionType.EXPENSE -> extended.expense
        TransactionType.INCOME -> extended.income
        TransactionType.TRANSFER -> extended.transfer
    }
}

@Composable
fun transactionTypeContainerColor(type: TransactionType): Color {
    val extended = ChremaThemeDefaults.extendedColors
    return when (type) {
        TransactionType.EXPENSE -> extended.expenseContainer
        TransactionType.INCOME -> extended.incomeContainer
        TransactionType.TRANSFER -> extended.transferContainer
    }
}

@Composable
fun transactionTypeOnContainerColor(type: TransactionType): Color {
    val extended = ChremaThemeDefaults.extendedColors
    return when (type) {
        TransactionType.EXPENSE -> extended.onExpenseContainer
        TransactionType.INCOME -> extended.onIncomeContainer
        TransactionType.TRANSFER -> extended.onTransferContainer
    }
}

fun TransactionRecord.localDate(zoneId: ZoneId = ZoneId.systemDefault()): LocalDate =
    Instant.ofEpochMilli(occurredAt).atZone(zoneId).toLocalDate()

fun formatSignedTransactionAmount(
    type: TransactionType,
    amount: BigDecimal,
    locale: Locale,
    perspectiveAccountId: Long? = null,
    sourceAccountId: Long? = null,
): String {
    val absFormatted = formatCurrency(amount = amount.abs(), locale = locale)
    return when (type) {
        TransactionType.EXPENSE -> "-$absFormatted"
        TransactionType.INCOME -> "+$absFormatted"
        TransactionType.TRANSFER -> when (perspectiveAccountId) {
            null -> absFormatted
            sourceAccountId -> "-$absFormatted"
            else -> "+$absFormatted"
        }
    }
}

fun formatSignedNetAmount(
    amount: BigDecimal,
    locale: Locale,
): String = when (amount.signum()) {
    1 -> "+${formatCurrency(amount = amount, locale = locale)}"
    -1 -> "-${formatCurrency(amount = amount.abs(), locale = locale)}"
    else -> formatCurrency(amount = BigDecimal.ZERO, locale = locale)
}

@Composable
fun formatRelativeDayLabel(
    date: LocalDate,
    today: LocalDate,
    locale: Locale,
): String = when (date) {
    today -> stringResource(R.string.transactions_date_today)
    today.minusDays(1) -> stringResource(R.string.transactions_date_yesterday)
    else -> {
        val pattern = if (date.year == today.year) "EEEMMMd" else "yMMMd"
        val formatter = remember(locale, pattern) {
            DateTimeFormatter.ofPattern(DateFormat.getBestDateTimePattern(locale, pattern), locale)
        }
        remember(date, formatter) { date.format(formatter) }
    }
}

@Composable
fun TransactionRowItem(
    transaction: TransactionRecord,
    shape: Shape,
    locale: Locale,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    perspectiveAccountId: Long? = null,
    showDateInsteadOfAccount: Boolean = false,
) {
    TransactionRowItem(
        transaction = transaction,
        shapes = ListItemDefaults.shapes(shape = shape),
        locale = locale,
        onClick = onClick,
        modifier = modifier,
        perspectiveAccountId = perspectiveAccountId,
        showDateInsteadOfAccount = showDateInsteadOfAccount,
    )
}

@Composable
fun TransactionRowItem(
    transaction: TransactionRecord,
    shapes: ListItemShapes,
    locale: Locale,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    perspectiveAccountId: Long? = null,
    showDateInsteadOfAccount: Boolean = false,
    showDateInSubtitle: Boolean = false,
    isAmountVisible: Boolean = true,
) {
    val categoryName = transaction.category?.name
    val typeLabel = stringResource(transaction.type.labelRes())
    val deletedAccountLabel = stringResource(R.string.transactions_transfer_deleted_account)
    val destinationName = transaction.destinationAccount?.name ?: deletedAccountLabel

    val primaryTitle = when {
        transaction.title.isNotBlank() -> transaction.title
        transaction.type == TransactionType.TRANSFER -> stringResource(
            R.string.transactions_transfer_route,
            transaction.account.name,
            destinationName,
        )

        categoryName != null -> categoryName
        else -> typeLabel
    }

    val dateFormatter = remember(locale) {
        DateTimeFormatter.ofPattern(DateFormat.getBestDateTimePattern(locale, "MMMd"), locale)
    }
    val formattedDate = remember(transaction.occurredAt, dateFormatter) {
        transaction.localDate().format(dateFormatter)
    }
    val subtitle = if (showDateInsteadOfAccount) {
        when {
            transaction.type == TransactionType.TRANSFER -> {
                val otherParty = if (perspectiveAccountId == transaction.account.id) {
                    "→ $destinationName"
                } else {
                    "← ${transaction.account.name}"
                }
                "$otherParty · $formattedDate"
            }

            (categoryName != null) && transaction.title.isNotBlank() ->
                "$categoryName · $formattedDate"

            else -> formattedDate
        }
    } else {
        val baseSubtitle = when (transaction.type) {
            TransactionType.TRANSFER -> {
                if (transaction.title.isNotBlank()) {
                    stringResource(
                        R.string.transactions_transfer_route,
                        transaction.account.name,
                        destinationName,
                    )
                } else {
                    typeLabel
                }
            }

            TransactionType.EXPENSE,
            TransactionType.INCOME,
            -> {
                if ((categoryName != null) && transaction.title.isNotBlank()) {
                    "$categoryName · ${transaction.account.name}"
                } else {
                    transaction.account.name
                }
            }
        }
        if (showDateInSubtitle) "$formattedDate · $baseSubtitle" else baseSubtitle
    }

    val containerTint = transactionTypeContainerColor(transaction.type)
    val onContainerTint = transactionTypeOnContainerColor(transaction.type)

    val amountColor = when {
        transaction.type != TransactionType.TRANSFER -> transactionTypeAccentColor(transaction.type)
        perspectiveAccountId == null -> ChremaThemeDefaults.extendedColors.transfer
        perspectiveAccountId == transaction.account.id -> ChremaThemeDefaults.extendedColors.expense
        else -> ChremaThemeDefaults.extendedColors.income
    }

    val formattedAmount = remember(
        transaction.type,
        transaction.amount,
        locale,
        perspectiveAccountId,
        transaction.account.id,
    ) {
        formatSignedTransactionAmount(
            type = transaction.type,
            amount = transaction.amount,
            locale = locale,
            perspectiveAccountId = perspectiveAccountId,
            sourceAccountId = transaction.account.id,
        )
    }

    SegmentedListItem(
        onClick = onClick,
        shapes = shapes,
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        colors = ListItemDefaults.segmentedColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        ),
        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
        leadingContent = {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = containerTint,
                modifier = Modifier.size(42.dp),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        painter = painterResource(transaction.type.iconRes()),
                        contentDescription = null,
                        tint = onContainerTint,
                        modifier = Modifier.size(20.dp),
                    )
                }
            }
        },
        supportingContent = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false),
                )
                if (transaction.note.isNotBlank()) {
                    Icon(
                        painter = painterResource(R.drawable.ic_notes),
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                        modifier = Modifier.size(13.dp),
                    )
                }
            }
        },
        trailingContent = {
            Text(
                text = if (isAmountVisible) {
                    formattedAmount
                } else {
                    stringResource(R.string.home_balance_hidden)
                },
                style = MaterialTheme.typography.titleSmallEmphasized.copy(
                    fontFeatureSettings = "tnum",
                ),
                color = if (isAmountVisible) {
                    amountColor
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                },
                maxLines = 1,
            )
        },
    ) {
        Text(
            text = primaryTitle,
            style = MaterialTheme.typography.titleSmallEmphasized,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}
