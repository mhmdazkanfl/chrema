package com.example.chrema.feature.transactions.detail

import androidx.annotation.DrawableRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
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
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.chrema.R
import com.example.chrema.core.format.formatDateSkeleton
import com.example.chrema.data.repository.TransactionRecord
import com.example.chrema.data.repository.TransactionType
import com.example.chrema.ui.ChremaTopAppBar
import com.example.chrema.ui.components.formatSignedTransactionAmount
import com.example.chrema.ui.components.iconRes
import com.example.chrema.ui.components.labelRes
import com.example.chrema.ui.components.resolvedTitle
import com.example.chrema.ui.components.transactionTypeContainerColor
import com.example.chrema.ui.components.transactionTypeOnContainerColor
import com.example.chrema.ui.theme.ChremaThemeDefaults
import java.time.Instant
import java.time.ZoneId
import java.util.Locale

@Composable
internal fun TransactionDetailTopBar(
    showActions: Boolean,
    isScrolled: Boolean,
    onNavigateBack: () -> Unit,
    onEdit: () -> Unit,
    onDuplicate: () -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val spacing = ChremaThemeDefaults.spacing
    ChremaTopAppBar(
        title = stringResource(R.string.transaction_detail_title),
        isScrolled = isScrolled,
        onNavigateBack = onNavigateBack,
        modifier = modifier,
        actions = {
            if (showActions) {
                IconButton(
                    onClick = onDuplicate,
                    shapes = IconButtonDefaults.shapes(),
                ) {
                    Icon(
                        painter = painterResource(R.drawable.ic_content_copy),
                        contentDescription = stringResource(R.string.transaction_detail_duplicate),
                    )
                }

                IconButton(
                    onClick = onDelete,
                    shapes = IconButtonDefaults.shapes(),
                ) {
                    Icon(
                        painter = painterResource(R.drawable.ic_delete),
                        contentDescription = stringResource(R.string.transaction_detail_delete),
                        tint = MaterialTheme.colorScheme.error,
                    )
                }

                FilledTonalButton(
                    onClick = onEdit,
                    shapes = ButtonDefaults.shapes(),
                    contentPadding = spacing.compactButtonContentPadding,
                    modifier = Modifier.padding(end = spacing.topBarActionEnd),
                ) {
                    Icon(
                        painter = painterResource(R.drawable.ic_edit),
                        contentDescription = null,
                        modifier = Modifier.size(16.dp),
                    )
                    Spacer(modifier = Modifier.width(spacing.compactGap))
                    Text(text = stringResource(R.string.action_edit))
                }
            }
        },
    )
}

@Composable
internal fun TransactionDetailHeroCard(
    transaction: TransactionRecord,
    locale: Locale,
    modifier: Modifier = Modifier,
) {
    val containerColor = transactionTypeContainerColor(transaction.type)
    val contentColor = transactionTypeOnContainerColor(transaction.type)
    val heroTitle = transaction.resolvedTitle()
    val formattedAmount = remember(transaction.type, transaction.amount, locale) {
        formatSignedTransactionAmount(
            type = transaction.type,
            amount = transaction.amount,
            locale = locale,
        )
    }

    val spacing = ChremaThemeDefaults.spacing
    Surface(
        modifier = modifier,
        shape = MaterialTheme.shapes.extraLarge,
        color = containerColor,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(spacing.heroCardContentPadding),
            verticalArrangement = Arrangement.spacedBy(spacing.cardContentGap),
        ) {
            Surface(
                shape = CircleShape,
                color = contentColor.copy(alpha = 0.12f),
            ) {
                Row(
                    modifier = Modifier.padding(spacing.pillContentPadding),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(spacing.compactGap),
                ) {
                    Icon(
                        painter = painterResource(transaction.type.iconRes()),
                        contentDescription = null,
                        tint = contentColor,
                        modifier = Modifier.size(15.dp),
                    )
                    Text(
                        text = stringResource(transaction.type.labelRes()),
                        style = MaterialTheme.typography.labelMediumEmphasized,
                        color = contentColor,
                    )
                }
            }

            Text(
                text = formattedAmount,
                style = MaterialTheme.typography.headlineLargeEmphasized.copy(
                    fontFeatureSettings = "tnum",
                ),
                color = contentColor,
                maxLines = 1,
                autoSize = TextAutoSize.StepBased(minFontSize = 20.sp, maxFontSize = 36.sp),
            )

            Text(
                text = heroTitle,
                style = MaterialTheme.typography.titleMedium,
                color = contentColor.copy(alpha = 0.85f),
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

private data class DetailRowSpec(
    val label: String,
    val value: String,
    val isMuted: Boolean = false,
    @param:DrawableRes val iconRes: Int? = null,
    val accountId: Long? = null,
)

@Composable
internal fun TransactionDetailsSection(
    transaction: TransactionRecord,
    locale: Locale,
    onAccountClick: (Long) -> Unit,
    modifier: Modifier = Modifier,
) {
    val occurredDateText = remember(transaction.occurredAt, locale) {
        val date = Instant.ofEpochMilli(transaction.occurredAt)
            .atZone(ZoneId.systemDefault())
            .toLocalDate()
        formatDateSkeleton(date = date, skeleton = "yMMMd", locale = locale)
    }
    val createdDateText = remember(transaction.createdAt, locale) {
        val date = Instant.ofEpochMilli(transaction.createdAt)
            .atZone(ZoneId.systemDefault())
            .toLocalDate()
        formatDateSkeleton(date = date, skeleton = "yMMMd", locale = locale)
    }

    val categoryLabel = stringResource(R.string.transaction_detail_category_label)
    val noCategoryLabel = stringResource(R.string.transaction_detail_no_category)
    val fromAccountLabel = stringResource(R.string.transaction_detail_from_account_label)
    val toAccountLabel = stringResource(R.string.transaction_detail_to_account_label)
    val accountLabel = stringResource(R.string.transaction_detail_account_label)
    val deletedAccountLabel = stringResource(R.string.transactions_transfer_deleted_account)
    val dateLabel = stringResource(R.string.transaction_detail_date_label)
    val noteLabel = stringResource(R.string.transaction_detail_note_label)
    val noNoteLabel = stringResource(R.string.transaction_detail_no_note)
    val recordedLabel = stringResource(R.string.transaction_detail_recorded_label)

    val rows = remember(transaction, occurredDateText, createdDateText, deletedAccountLabel) {
        buildList {
            if (transaction.type != TransactionType.TRANSFER) {
                val category = transaction.category
                add(
                    DetailRowSpec(
                        label = categoryLabel,
                        value = category?.name ?: noCategoryLabel,
                        isMuted = category == null,
                    ),
                )
            }
            if (transaction.type == TransactionType.TRANSFER) {
                add(
                    DetailRowSpec(
                        label = fromAccountLabel,
                        value = transaction.account.name,
                        iconRes = R.drawable.ic_accounts_outlined,
                        accountId = transaction.account.id,
                    ),
                )
                val destination = transaction.destinationAccount
                add(
                    DetailRowSpec(
                        label = toAccountLabel,
                        value = destination?.name ?: deletedAccountLabel,
                        isMuted = destination == null,
                        iconRes = R.drawable.ic_accounts_outlined,
                        accountId = destination?.id,
                    ),
                )
            } else {
                add(
                    DetailRowSpec(
                        label = accountLabel,
                        value = transaction.account.name,
                        iconRes = R.drawable.ic_accounts_outlined,
                        accountId = transaction.account.id,
                    ),
                )
            }
            add(DetailRowSpec(label = dateLabel, value = occurredDateText, iconRes = R.drawable.ic_calendar_today))
            val hasNote = transaction.note.isNotBlank()
            add(
                DetailRowSpec(
                    label = noteLabel,
                    value = if (hasNote) transaction.note else noNoteLabel,
                    isMuted = !hasNote,
                    iconRes = R.drawable.ic_notes,
                ),
            )
            add(DetailRowSpec(label = recordedLabel, value = createdDateText))
        }
    }

    val spacing = ChremaThemeDefaults.spacing
    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(spacing.sectionHeaderGap),
    ) {
        Text(
            text = stringResource(R.string.transaction_detail_section_title),
            style = MaterialTheme.typography.titleMediumEmphasized,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.padding(horizontal = spacing.sectionHeaderInset),
        )

        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(ListItemDefaults.SegmentedGap),
        ) {
            rows.forEachIndexed { index, spec ->
                TransactionDetailFieldRow(
                    spec = spec,
                    shapes = ListItemDefaults.segmentedShapes(index = index, count = rows.size),
                    onAccountClick = onAccountClick,
                )
            }
        }
    }
}

@Composable
private fun TransactionDetailFieldRow(
    spec: DetailRowSpec,
    shapes: ListItemShapes,
    onAccountClick: (Long) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = ListItemDefaults.segmentedColors(
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
    )
    val contentPadding = ChremaThemeDefaults.spacing.listItemContentPadding
    val leading: (@Composable () -> Unit)? = spec.iconRes?.let { iconRes ->
        {
            Surface(
                shape = MaterialTheme.shapes.small,
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                modifier = Modifier.size(34.dp),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        painter = painterResource(iconRes),
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(18.dp),
                    )
                }
            }
        }
    }
    val overline: @Composable () -> Unit = {
        Text(
            text = spec.label,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
    val valueContent: @Composable () -> Unit = {
        Text(
            text = spec.value,
            style = MaterialTheme.typography.bodyLarge,
            color = if (spec.isMuted) {
                MaterialTheme.colorScheme.onSurfaceVariant
            } else {
                MaterialTheme.colorScheme.onSurface
            },
        )
    }

    val targetAccountId = spec.accountId
    if (targetAccountId != null) {
        SegmentedListItem(
            onClick = { onAccountClick(targetAccountId) },
            shapes = shapes,
            modifier = modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            colors = colors,
            contentPadding = contentPadding,
            leadingContent = leading,
            overlineContent = overline,
            trailingContent = {
                Icon(
                    painter = painterResource(R.drawable.ic_chevron_right),
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(18.dp),
                )
            },
            content = valueContent,
        )
    } else {
        SegmentedListItem(
            shapes = shapes,
            modifier = modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            colors = colors,
            contentPadding = contentPadding,
            leadingContent = leading,
            overlineContent = overline,
            content = valueContent,
        )
    }
}
