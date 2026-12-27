package com.example.chrema.ui.components

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.ListItemShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedListItem
import androidx.compose.material3.Surface
import androidx.compose.material3.SwipeToDismissBox
import androidx.compose.material3.SwipeToDismissBoxValue
import androidx.compose.material3.Text
import androidx.compose.material3.rememberSwipeToDismissBoxState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.chrema.R
import com.example.chrema.core.format.formatCurrency
import com.example.chrema.core.format.formatDateSkeleton
import com.example.chrema.data.repository.TransactionRecord
import com.example.chrema.data.repository.TransactionType
import com.example.chrema.data.repository.localDate
import com.example.chrema.ui.theme.ChremaThemeDefaults
import com.example.chrema.ui.theme.ChremaTileShapes
import java.math.BigDecimal
import java.time.LocalDate
import java.util.Locale

enum class TransactionRowSubtitleMode {
    ACCOUNT,
    DATE_INSTEAD_OF_ACCOUNT,
    DATE_AND_ACCOUNT,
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
@ReadOnlyComposable
fun transactionTypeAccentColor(type: TransactionType): Color {
    val extended = ChremaThemeDefaults.extendedColors
    return when (type) {
        TransactionType.EXPENSE -> extended.expense
        TransactionType.INCOME -> extended.income
        TransactionType.TRANSFER -> extended.transfer
    }
}

@Composable
@ReadOnlyComposable
fun transactionTypeContainerColor(type: TransactionType): Color {
    val extended = ChremaThemeDefaults.extendedColors
    return when (type) {
        TransactionType.EXPENSE -> extended.expenseContainer
        TransactionType.INCOME -> extended.incomeContainer
        TransactionType.TRANSFER -> extended.transferContainer
    }
}

@Composable
@ReadOnlyComposable
fun transactionTypeOnContainerColor(type: TransactionType): Color {
    val extended = ChremaThemeDefaults.extendedColors
    return when (type) {
        TransactionType.EXPENSE -> extended.onExpenseContainer
        TransactionType.INCOME -> extended.onIncomeContainer
        TransactionType.TRANSFER -> extended.onTransferContainer
    }
}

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

@Composable
fun formatRelativeDayLabel(
    date: LocalDate,
    today: LocalDate,
    locale: Locale,
): String = when (date) {
    today -> stringResource(R.string.transactions_date_today)
    today.minusDays(1) -> stringResource(R.string.transactions_date_yesterday)
    else -> {
        val skeleton = if (date.year == today.year) "MMMEd" else "yMMMEd"
        formatDateSkeleton(date = date, skeleton = skeleton, locale = locale)
    }
}

@Composable
fun TransactionRecord.resolvedTitle(): String {
    if (title.isNotBlank()) return title
    val deletedAccountLabel = stringResource(R.string.transactions_transfer_deleted_account)
    return when {
        type == TransactionType.TRANSFER -> stringResource(
            R.string.transactions_transfer_route,
            account.name,
            destinationAccount?.name ?: deletedAccountLabel,
        )
        category != null -> category.name
        else -> stringResource(type.labelRes())
    }
}

@Composable
fun ChremaTransactionRow(
    transaction: TransactionRecord,
    shapes: ListItemShapes,
    locale: Locale,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    perspectiveAccountId: Long? = null,
    subtitleMode: TransactionRowSubtitleMode = TransactionRowSubtitleMode.ACCOUNT,
    isAmountVisible: Boolean = true,
) {
    val categoryName = transaction.category?.name
    val typeLabel = stringResource(transaction.type.labelRes())
    val deletedAccountLabel = stringResource(R.string.transactions_transfer_deleted_account)
    val destinationName = transaction.destinationAccount?.name ?: deletedAccountLabel
    val primaryTitle = transaction.resolvedTitle()

    val formattedDate = if (subtitleMode != TransactionRowSubtitleMode.ACCOUNT) {
        remember(transaction.occurredAt, locale) {
            formatDateSkeleton(
                date = transaction.localDate(),
                skeleton = "MMMd",
                locale = locale,
            )
        }
    } else {
        ""
    }

    val subtitle = when (subtitleMode) {
        TransactionRowSubtitleMode.DATE_INSTEAD_OF_ACCOUNT -> when {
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

        TransactionRowSubtitleMode.ACCOUNT,
        TransactionRowSubtitleMode.DATE_AND_ACCOUNT,
        -> {
            val baseSubtitle = when (transaction.type) {
                TransactionType.TRANSFER -> if (transaction.title.isNotBlank()) {
                    stringResource(
                        R.string.transactions_transfer_route,
                        transaction.account.name,
                        destinationName,
                    )
                } else {
                    typeLabel
                }
                TransactionType.EXPENSE,
                TransactionType.INCOME,
                -> if ((categoryName != null) && transaction.title.isNotBlank()) {
                    "$categoryName · ${transaction.account.name}"
                } else {
                    transaction.account.name
                }
            }
            if (subtitleMode == TransactionRowSubtitleMode.DATE_AND_ACCOUNT) {
                "$formattedDate · $baseSubtitle"
            } else {
                baseSubtitle
            }
        }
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

    val spacing = ChremaThemeDefaults.spacing
    SegmentedListItem(
        onClick = onClick,
        shapes = shapes,
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        colors = ListItemDefaults.segmentedColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        ),
        contentPadding = spacing.listItemContentPadding,
        leadingContent = {
            Surface(
                shape = ChremaTileShapes.BadgeLarge,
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
                horizontalArrangement = Arrangement.spacedBy(spacing.microGap),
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
                        modifier = Modifier.size(14.dp),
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

@Composable
fun ChremaSwipeableTransactionRow(
    transaction: TransactionRecord,
    shapes: ListItemShapes,
    locale: Locale,
    subtitleMode: TransactionRowSubtitleMode,
    onClick: () -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val dismissState = rememberSwipeToDismissBoxState()

    SwipeToDismissBox(
        state = dismissState,
        modifier = modifier
            .fillMaxWidth()
            .clip(shapes.shape),
        enableDismissFromStartToEnd = false,
        enableDismissFromEndToStart = true,
        onDismiss = { direction ->
            if (direction == SwipeToDismissBoxValue.EndToStart) {
                onDelete()
            }
        },
        backgroundContent = {
            if (dismissState.dismissDirection == SwipeToDismissBoxValue.EndToStart) {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    shape = shapes.shape,
                    color = MaterialTheme.colorScheme.errorContainer,
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = ChremaThemeDefaults.spacing.screenHorizontal),
                        contentAlignment = Alignment.CenterEnd,
                    ) {
                        Icon(
                            painter = painterResource(R.drawable.ic_delete),
                            contentDescription = stringResource(R.string.action_delete),
                            tint = MaterialTheme.colorScheme.onErrorContainer,
                            modifier = Modifier.size(22.dp),
                        )
                    }
                }
            }
        },
    ) {
        ChremaTransactionRow(
            transaction = transaction,
            shapes = shapes,
            locale = locale,
            onClick = onClick,
            subtitleMode = subtitleMode,
        )
    }
}
