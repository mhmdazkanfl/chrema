package com.example.chrema.feature.debts.detail

import androidx.annotation.DrawableRes
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.LinearWavyProgressIndicator
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.ListItemShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedListItem
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.chrema.R
import com.example.chrema.core.format.formatCurrency
import com.example.chrema.core.format.formatDateSkeleton
import com.example.chrema.core.format.formatSignedCurrency
import com.example.chrema.core.format.formatWholePercent
import com.example.chrema.data.local.entity.DebtDirection
import com.example.chrema.data.local.entity.DebtEntryType
import com.example.chrema.data.local.entity.DebtStatus
import com.example.chrema.data.repository.localDate
import com.example.chrema.data.repository.occurredDate
import com.example.chrema.data.repository.settledDate
import com.example.chrema.feature.debts.analytics.DebtDueUrgency
import com.example.chrema.feature.debts.analytics.DebtSummary
import com.example.chrema.feature.debts.components.debtDirectionPalette
import com.example.chrema.feature.debts.components.debtDueBadgeText
import com.example.chrema.feature.debts.components.iconRes
import com.example.chrema.feature.debts.components.labelRes
import com.example.chrema.ui.theme.ChremaThemeDefaults
import com.example.chrema.ui.theme.ChremaTileShapes
import java.util.Locale

private data class DebtDetailRowSpec(
    val key: String,
    val label: String,
    val value: String,
    @param:DrawableRes val iconRes: Int,
)

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
internal fun DebtDetailHeroCard(
    summary: DebtSummary,
    locale: Locale,
    onOpenSettlementSheet: () -> Unit,
    onOpenAdjustSheet: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val debt = summary.debt
    val spacing = ChremaThemeDefaults.spacing
    val extended = ChremaThemeDefaults.extendedColors
    val palette = debtDirectionPalette(
        direction = debt.direction,
        isClosed = !summary.isOpen,
    )

    val formattedRemaining = remember(debt.remainingAmount, locale) {
        formatCurrency(debt.remainingAmount, locale)
    }
    val formattedOriginal = remember(debt.originalAmount, locale) {
        formatCurrency(debt.originalAmount, locale)
    }
    val formattedSettled = remember(summary.settledAmount, locale) {
        formatCurrency(summary.settledAmount, locale)
    }
    val formattedPercent = remember(summary.settlementProgress, locale) {
        formatWholePercent(summary.settlementProgress, locale)
    }
    val settledDateText = remember(debt.settledAt, locale) {
        debt.settledDate()?.let { formatDateSkeleton(it, "yMMMd", locale) }
    }
    val dueBadge = debtDueBadgeText(summary)

    val animatedProgress by animateFloatAsState(
        targetValue = summary.settlementProgress,
        animationSpec = MaterialTheme.motionScheme.defaultSpatialSpec(),
        label = "debtDetailProgress",
    )
    val isWaveActive = summary.isOpen && (summary.settlementProgress > 0f) && (summary.settlementProgress < 1f)

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.extraLarge,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(spacing.heroCardPadding),
            verticalArrangement = Arrangement.spacedBy(spacing.cardContentGap),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Surface(
                    shape = CircleShape,
                    color = palette.container,
                ) {
                    Row(
                        modifier = Modifier.padding(
                            horizontal = spacing.md,
                            vertical = spacing.xs,
                        ),
                        horizontalArrangement = Arrangement.spacedBy(spacing.xs),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            painter = painterResource(debt.direction.iconRes()),
                            contentDescription = null,
                            tint = palette.onContainer,
                            modifier = Modifier.size(16.dp),
                        )
                        Text(
                            text = stringResource(debt.direction.labelRes()),
                            style = MaterialTheme.typography.labelMediumEmphasized,
                            color = palette.onContainer,
                        )
                    }
                }

                if (dueBadge != null) {
                    val badgeBg = when (summary.dueUrgency) {
                        DebtDueUrgency.OVERDUE -> MaterialTheme.colorScheme.errorContainer
                        DebtDueUrgency.DUE_TODAY,
                        DebtDueUrgency.DUE_SOON,
                        -> extended.warningContainer
                        else -> MaterialTheme.colorScheme.surfaceContainerHigh
                    }
                    val badgeFg = when (summary.dueUrgency) {
                        DebtDueUrgency.OVERDUE -> MaterialTheme.colorScheme.onErrorContainer
                        DebtDueUrgency.DUE_TODAY,
                        DebtDueUrgency.DUE_SOON,
                        -> extended.onWarningContainer
                        else -> MaterialTheme.colorScheme.onSurfaceVariant
                    }
                    Surface(
                        shape = CircleShape,
                        color = badgeBg,
                    ) {
                        Text(
                            text = dueBadge,
                            style = MaterialTheme.typography.labelSmallEmphasized.copy(
                                fontFeatureSettings = "tnum",
                            ),
                            color = badgeFg,
                            modifier = Modifier.padding(spacing.badgeContentPadding),
                        )
                    }
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(spacing.xxs)) {
                Text(
                    text = debt.counterpartyName,
                    style = MaterialTheme.typography.titleMediumEmphasized,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = stringResource(
                        if (debt.direction == DebtDirection.RECEIVABLE) {
                            R.string.debt_detail_remaining_receivable
                        } else {
                            R.string.debt_detail_remaining_payable
                        },
                    ),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.Bottom,
                horizontalArrangement = Arrangement.spacedBy(spacing.sm),
            ) {
                Text(
                    text = formattedRemaining,
                    style = MaterialTheme.typography.displaySmallEmphasized.copy(
                        fontFeatureSettings = "tnum",
                    ),
                    color = palette.accent,
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis,
                    autoSize = TextAutoSize.StepBased(
                        minFontSize = 22.sp,
                        maxFontSize = 36.sp,
                        stepSize = 2.sp,
                    ),
                    modifier = Modifier.weight(1f, fill = false),
                )

                Text(
                    text = stringResource(R.string.debt_detail_of_original, formattedOriginal),
                    style = MaterialTheme.typography.bodyMedium.copy(
                        fontFeatureSettings = "tnum",
                    ),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    modifier = Modifier.padding(bottom = spacing.xs),
                )
            }

            Column(verticalArrangement = Arrangement.spacedBy(spacing.xs)) {
                Text(
                    text = when {
                        (debt.status == DebtStatus.FORGIVEN) && (settledDateText != null) ->
                            stringResource(R.string.debt_detail_forgiven_banner, settledDateText)
                        (debt.status == DebtStatus.SETTLED) && (settledDateText != null) ->
                            stringResource(R.string.debt_detail_settled_banner, settledDateText)
                        debt.direction == DebtDirection.RECEIVABLE ->
                            stringResource(
                                R.string.debt_detail_collected_progress,
                                formattedPercent,
                                formattedSettled,
                            )
                        else ->
                            stringResource(
                                R.string.debt_detail_repaid_progress,
                                formattedPercent,
                                formattedSettled,
                            )
                    },
                    style = MaterialTheme.typography.labelLargeEmphasized.copy(
                        fontFeatureSettings = "tnum",
                    ),
                    color = if (summary.isOpen) palette.accent else MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )

                LinearWavyProgressIndicator(
                    progress = { animatedProgress },
                    color = if (debt.status == DebtStatus.FORGIVEN) {
                        MaterialTheme.colorScheme.outline
                    } else {
                        palette.accent
                    },
                    trackColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                    waveSpeed = if (isWaveActive) 10.dp else 0.dp,
                    modifier = Modifier.fillMaxWidth(),
                )
            }

            if (summary.isOpen) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(spacing.inlineGap),
                ) {
                    Button(
                        onClick = onOpenSettlementSheet,
                        shapes = ButtonDefaults.shapes(),
                        modifier = Modifier
                            .weight(1.3f)
                            .heightIn(min = ButtonDefaults.MinHeight),
                    ) {
                        Icon(
                            painter = painterResource(R.drawable.ic_payments),
                            contentDescription = null,
                            modifier = Modifier.size(ButtonDefaults.IconSize),
                        )
                        Spacer(modifier = Modifier.width(spacing.xs))
                        Text(
                            text = stringResource(
                                if (debt.direction == DebtDirection.RECEIVABLE) {
                                    R.string.debt_detail_action_collect
                                } else {
                                    R.string.debt_detail_action_repay
                                },
                            ),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }

                    FilledTonalButton(
                        onClick = onOpenAdjustSheet,
                        shapes = ButtonDefaults.shapes(),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = ButtonDefaults.MinHeight),
                    ) {
                        Text(
                            text = stringResource(R.string.debt_detail_action_adjust),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            } else {
                FilledTonalButton(
                    onClick = onOpenAdjustSheet,
                    shapes = ButtonDefaults.shapes(),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Icon(
                        painter = painterResource(R.drawable.ic_add),
                        contentDescription = null,
                        modifier = Modifier.size(ButtonDefaults.IconSize),
                    )
                    Spacer(modifier = Modifier.width(spacing.xs))
                    Text(text = stringResource(R.string.debt_detail_action_adjust))
                }
            }
        }
    }
}

@Composable
internal fun DebtCounterpartyPeerCard(
    peerSummary: CounterpartyPeerSummary,
    locale: Locale,
    onAddAnotherForPerson: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val spacing = ChremaThemeDefaults.spacing
    val formattedNet = remember(peerSummary.totalNetWithPerson, locale) {
        formatSignedCurrency(peerSummary.totalNetWithPerson, locale)
    }

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.extraLarge,
        color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.6f),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(spacing.cardPadding),
            horizontalArrangement = Arrangement.spacedBy(spacing.md),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(spacing.xxs),
            ) {
                Text(
                    text = stringResource(R.string.debt_detail_peer_title, peerSummary.counterpartyName),
                    style = MaterialTheme.typography.titleSmallEmphasized,
                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = pluralStringResource(
                        R.plurals.debt_detail_peer_summary,
                        peerSummary.otherOpenCount,
                        peerSummary.otherOpenCount,
                        formattedNet,
                    ),
                    style = MaterialTheme.typography.bodySmall.copy(
                        fontFeatureSettings = "tnum",
                    ),
                    color = MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.85f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }

            FilledTonalButton(
                onClick = onAddAnotherForPerson,
                shapes = ButtonDefaults.shapes(),
                contentPadding = PaddingValues(
                    horizontal = spacing.compactButtonHorizontal,
                    vertical = spacing.none,
                ),
            ) {
                Text(
                    text = stringResource(R.string.debt_detail_peer_new_action),
                    maxLines = 1,
                )
            }
        }
    }
}

@Composable
internal fun DebtDetailMetadataSection(
    summary: DebtSummary,
    locale: Locale,
    onToggleIncludeInNetWorth: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    val debt = summary.debt
    val spacing = ChremaThemeDefaults.spacing
    val notSet = stringResource(R.string.debt_detail_not_set)

    val occurredText = remember(debt.occurredAt, locale) {
        formatDateSkeleton(debt.occurredDate(), "yMMMd", locale)
    }
    val dueText = remember(summary.dueDate, locale) {
        summary.dueDate?.let { formatDateSkeleton(it, "yMMMd", locale) }
    }
    val originalText = remember(debt.originalAmount, locale) {
        formatCurrency(debt.originalAmount, locale)
    }
    val settledText = remember(summary.settledAmount, locale) {
        formatCurrency(summary.settledAmount, locale)
    }

    val rows = buildList {
        add(
            DebtDetailRowSpec(
                key = "counterparty",
                label = stringResource(R.string.debt_detail_counterparty_label),
                value = debt.counterpartyName,
                iconRes = R.drawable.ic_debts_receivables_outlined,
            ),
        )
        add(
            DebtDetailRowSpec(
                key = "category",
                label = stringResource(R.string.debt_detail_category_label),
                value = stringResource(debt.category.labelRes()),
                iconRes = R.drawable.ic_category,
            ),
        )
        add(
            DebtDetailRowSpec(
                key = "original",
                label = stringResource(R.string.debt_detail_original_amount_label),
                value = originalText,
                iconRes = R.drawable.ic_payments,
            ),
        )
        add(
            DebtDetailRowSpec(
                key = "settled",
                label = stringResource(R.string.debt_detail_settled_amount_label),
                value = settledText,
                iconRes = R.drawable.ic_check,
            ),
        )
        add(
            DebtDetailRowSpec(
                key = "occurred",
                label = stringResource(R.string.debt_detail_occurred_label),
                value = occurredText,
                iconRes = R.drawable.ic_calendar_today,
            ),
        )
        add(
            DebtDetailRowSpec(
                key = "due",
                label = stringResource(R.string.debt_detail_due_label),
                value = dueText ?: notSet,
                iconRes = R.drawable.ic_schedule,
            ),
        )
        if (debt.note.isNotBlank()) {
            add(
                DebtDetailRowSpec(
                    key = "note",
                    label = stringResource(R.string.debt_detail_note_label),
                    value = debt.note,
                    iconRes = R.drawable.ic_notes,
                ),
            )
        }
    }

    val totalCount = rows.size + 1

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(ListItemDefaults.SegmentedGap),
    ) {
        rows.forEachIndexed { index, spec ->
            SegmentedListItem(
                onClick = {},
                enabled = false,
                shapes = ListItemDefaults.segmentedShapes(index = index, count = totalCount),
                colors = ListItemDefaults.segmentedColors(
                    containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                    disabledContainerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                    disabledContentColor = MaterialTheme.colorScheme.onSurface,
                    disabledLeadingContentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                    disabledTrailingContentColor = MaterialTheme.colorScheme.onSurface,
                ),
                contentPadding = spacing.listItemContentPadding,
                leadingContent = {
                    Icon(
                        painter = painterResource(spec.iconRes),
                        contentDescription = null,
                    )
                },
                trailingContent = {
                    Text(
                        text = spec.value,
                        style = MaterialTheme.typography.titleSmallEmphasized.copy(
                            fontFeatureSettings = "tnum",
                        ),
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                },
            ) {
                Text(
                    text = spec.label,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }

        SegmentedListItem(
            onClick = { onToggleIncludeInNetWorth(!debt.includeInNetWorth) },
            shapes = ListItemDefaults.segmentedShapes(index = rows.size, count = totalCount),
            verticalAlignment = Alignment.CenterVertically,
            colors = ListItemDefaults.segmentedColors(
                containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
            ),
            contentPadding = spacing.listItemContentPadding,
            supportingContent = {
                Text(
                    text = stringResource(
                        if (debt.direction == DebtDirection.RECEIVABLE) {
                            R.string.debt_form_include_net_worth_receivable_desc
                        } else {
                            R.string.debt_form_include_net_worth_payable_desc
                        },
                    ),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            },
            trailingContent = {
                Switch(
                    checked = debt.includeInNetWorth,
                    onCheckedChange = onToggleIncludeInNetWorth,
                )
            },
        ) {
            Text(
                text = stringResource(R.string.debt_form_include_net_worth_title),
                style = MaterialTheme.typography.titleSmallEmphasized,
                color = MaterialTheme.colorScheme.onSurface,
            )
        }
    }
}

@Composable
internal fun DebtHistoryEntryRow(
    item: DebtHistoryItem,
    direction: DebtDirection,
    shapes: ListItemShapes,
    locale: Locale,
    onDeleteEntry: (Long) -> Unit,
    modifier: Modifier = Modifier,
) {
    val entry = item.entry
    val spacing = ChremaThemeDefaults.spacing
    val extended = ChremaThemeDefaults.extendedColors

    val dateText = remember(entry.recordedAt, locale) {
        formatDateSkeleton(entry.localDate(), "yMMMd", locale)
    }
    val amountText = remember(entry.entryType, entry.amount, locale) {
        when (entry.entryType) {
            DebtEntryType.SETTLEMENT -> formatSignedCurrency(entry.amount.negate(), locale)
            DebtEntryType.ADDITION -> formatSignedCurrency(entry.amount, locale)
            DebtEntryType.FORGIVEN -> formatSignedCurrency(entry.amount.negate(), locale)
            DebtEntryType.INITIAL,
            DebtEntryType.ADJUSTMENT,
            -> formatCurrency(entry.amount, locale)
        }
    }
    val balanceAfterText = remember(entry.balanceAfter, locale) {
        formatCurrency(entry.balanceAfter, locale)
    }

    val badgeIcon = when (entry.entryType) {
        DebtEntryType.INITIAL -> direction.iconRes()
        DebtEntryType.SETTLEMENT -> R.drawable.ic_check
        DebtEntryType.ADDITION -> R.drawable.ic_add
        DebtEntryType.FORGIVEN -> R.drawable.ic_cancel
        DebtEntryType.ADJUSTMENT -> R.drawable.ic_tune
    }
    val amountColor = when (entry.entryType) {
        DebtEntryType.SETTLEMENT -> extended.income
        DebtEntryType.ADDITION -> extended.expense
        DebtEntryType.FORGIVEN -> MaterialTheme.colorScheme.onSurfaceVariant
        DebtEntryType.INITIAL,
        DebtEntryType.ADJUSTMENT,
        -> MaterialTheme.colorScheme.onSurface
    }
    val subtitle = buildString {
        append(dateText)
        if (!item.accountName.isNullOrBlank()) {
            append(" · ")
            append(item.accountName)
        }
        if (entry.note.isNotBlank()) {
            append(" · ")
            append(entry.note)
        }
    }

    SegmentedListItem(
        onClick = {},
        enabled = false,
        shapes = shapes,
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        colors = ListItemDefaults.segmentedColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
            disabledContainerColor = MaterialTheme.colorScheme.surfaceContainerLow,
            disabledContentColor = MaterialTheme.colorScheme.onSurface,
            disabledLeadingContentColor = MaterialTheme.colorScheme.onSurfaceVariant,
            disabledTrailingContentColor = MaterialTheme.colorScheme.onSurface,
        ),
        contentPadding = if (item.canDelete) {
            spacing.listItemActionContentPadding
        } else {
            spacing.listItemContentPadding
        },
        leadingContent = {
            Surface(
                shape = ChremaTileShapes.BadgeMedium,
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                modifier = Modifier.size(38.dp),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        painter = painterResource(badgeIcon),
                        contentDescription = null,
                        tint = amountColor,
                    )
                }
            }
        },
        supportingContent = {
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        },
        trailingContent = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(spacing.xs),
            ) {
                Column(
                    horizontalAlignment = Alignment.End,
                    verticalArrangement = Arrangement.spacedBy(spacing.xxs),
                ) {
                    Text(
                        text = amountText,
                        style = MaterialTheme.typography.titleSmallEmphasized.copy(
                            fontFeatureSettings = "tnum",
                        ),
                        color = amountColor,
                        maxLines = 1,
                    )
                    Text(
                        text = stringResource(
                            R.string.debt_detail_history_balance_after,
                            balanceAfterText,
                        ),
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontFeatureSettings = "tnum",
                        ),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                    )
                }

                if (item.canDelete) {
                    IconButton(
                        onClick = { onDeleteEntry(entry.id) },
                        shapes = IconButtonDefaults.shapes(),
                    ) {
                        Icon(
                            painter = painterResource(R.drawable.ic_delete),
                            contentDescription = stringResource(R.string.debt_detail_history_delete),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        },
    ) {
        Text(
            text = stringResource(entry.entryType.labelRes(direction)),
            style = MaterialTheme.typography.titleSmallEmphasized,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}
