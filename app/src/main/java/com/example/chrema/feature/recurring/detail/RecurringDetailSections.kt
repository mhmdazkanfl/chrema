package com.example.chrema.feature.recurring.detail

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.rememberScrollState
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
import com.example.chrema.data.local.entity.RecurringFrequencyUnit
import com.example.chrema.data.local.entity.RecurringKind
import com.example.chrema.data.local.entity.RecurringOccurrenceAction
import com.example.chrema.data.local.entity.RecurringStatus
import com.example.chrema.data.repository.RecurringOccurrence
import com.example.chrema.data.repository.RecurringRule
import com.example.chrema.data.repository.endDate
import com.example.chrema.data.repository.processedDate
import com.example.chrema.data.repository.scheduledDate
import com.example.chrema.data.repository.startDate
import com.example.chrema.feature.recurring.analytics.RecurringRuleSummary
import com.example.chrema.feature.recurring.components.iconRes
import com.example.chrema.feature.recurring.components.occurrenceActionLabelRes
import com.example.chrema.feature.recurring.components.quickActionLabelRes
import com.example.chrema.feature.recurring.components.recurringCadenceLabel
import com.example.chrema.feature.recurring.components.recurringDueText
import com.example.chrema.feature.recurring.components.recurringDueUrgencyColor
import com.example.chrema.feature.recurring.components.recurringKindPalette
import com.example.chrema.feature.recurring.components.singleLabelRes
import com.example.chrema.ui.theme.ChremaThemeDefaults
import com.example.chrema.ui.theme.ChremaTileShapes
import java.time.LocalDate
import java.util.Locale

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
internal fun RecurringDetailHeroCard(
    summary: RecurringRuleSummary,
    locale: Locale,
    onOpenRecordSheet: () -> Unit,
    onSkipCycle: () -> Unit,
    onPause: () -> Unit,
    onResume: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val spacing = ChremaThemeDefaults.spacing
    val rule = summary.rule
    val isInactive = rule.status != RecurringStatus.ACTIVE
    val palette = recurringKindPalette(rule.kind, isInactive = isInactive)

    val formattedAmount = remember(rule.amount, locale) {
        formatCurrency(rule.amount, locale)
    }
    val formattedMonthly = remember(summary.monthlyAmount, locale) {
        formatCurrency(summary.monthlyAmount, locale)
    }
    val formattedAnnual = remember(summary.annualAmount, locale) {
        formatCurrency(summary.annualAmount, locale)
    }
    val cadenceLabel = recurringCadenceLabel(rule.frequencyUnit, rule.intervalCount)
    val dueText = recurringDueText(summary = summary, locale = locale)
    val dueColor = recurringDueUrgencyColor(summary.dueUrgency)
    val isMonthlySingle = (rule.frequencyUnit == RecurringFrequencyUnit.MONTH) && (rule.intervalCount == 1)

    Surface(
        shape = MaterialTheme.shapes.extraLarge,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        modifier = modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(spacing.heroCardContentPadding),
            verticalArrangement = Arrangement.spacedBy(spacing.cardContentGap),
        ) {
            // Top badge pills: Kind + Cadence + Auto-pay / Status
            Row(
                horizontalArrangement = Arrangement.spacedBy(spacing.xs),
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
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(spacing.xs),
                    ) {
                        Icon(
                            painter = painterResource(rule.kind.iconRes()),
                            contentDescription = null,
                            tint = palette.onContainer,
                            modifier = Modifier.size(16.dp),
                        )
                        Text(
                            text = stringResource(rule.kind.singleLabelRes()),
                            style = MaterialTheme.typography.labelMediumEmphasized,
                            color = palette.onContainer,
                        )
                    }
                }

                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                ) {
                    Text(
                        text = cadenceLabel,
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(
                            horizontal = spacing.md,
                            vertical = spacing.xs,
                        ),
                    )
                }

                if (rule.autoPay && (rule.status == RecurringStatus.ACTIVE)) {
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.secondaryContainer,
                    ) {
                        Text(
                            text = stringResource(R.string.recurring_badge_autopay),
                            style = MaterialTheme.typography.labelMediumEmphasized,
                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                            modifier = Modifier.padding(
                                horizontal = spacing.md,
                                vertical = spacing.xs,
                            ),
                        )
                    }
                }
            }

            // Hero amount + normalized rate
            Column(verticalArrangement = Arrangement.spacedBy(spacing.xxs)) {
                Text(
                    text = formattedAmount,
                    style = MaterialTheme.typography.displaySmallEmphasized.copy(
                        fontFeatureSettings = "tnum",
                    ),
                    color = palette.accent,
                    maxLines = 1,
                    softWrap = false,
                    autoSize = TextAutoSize.StepBased(
                        minFontSize = 22.sp,
                        maxFontSize = 36.sp,
                        stepSize = 2.sp,
                    ),
                )
                Text(
                    text = if (isMonthlySingle) {
                        stringResource(R.string.recurring_detail_yearly_rate, formattedAnnual)
                    } else {
                        stringResource(
                            R.string.recurring_detail_normalized_rate,
                            formattedMonthly,
                            formattedAnnual,
                        )
                    },
                    style = MaterialTheme.typography.bodySmall.copy(
                        fontFeatureSettings = "tnum",
                    ),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            // Status / next due callout
            Surface(
                shape = MaterialTheme.shapes.large,
                color = MaterialTheme.colorScheme.surfaceContainer,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = spacing.md, vertical = spacing.sm),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(spacing.sm),
                ) {
                    Icon(
                        painter = painterResource(
                            when (rule.status) {
                                RecurringStatus.COMPLETED -> R.drawable.ic_check
                                RecurringStatus.PAUSED -> R.drawable.ic_schedule
                                RecurringStatus.ACTIVE -> R.drawable.ic_calendar_today
                            },
                        ),
                        contentDescription = null,
                        tint = dueColor,
                    )
                    Text(
                        text = when (rule.status) {
                            RecurringStatus.PAUSED -> stringResource(R.string.recurring_detail_paused_banner)
                            RecurringStatus.COMPLETED -> stringResource(R.string.recurring_detail_completed_banner)
                            RecurringStatus.ACTIVE -> dueText
                        },
                        style = MaterialTheme.typography.labelLargeEmphasized.copy(
                            fontFeatureSettings = "tnum",
                        ),
                        color = dueColor,
                    )
                }
            }

            // Finite cycle progress indicator
            val totalCycles = rule.totalOccurrences
            if ((totalCycles != null) && (totalCycles > 0)) {
                val animatedProgress by animateFloatAsState(
                    targetValue = summary.cycleProgress ?: 0f,
                    animationSpec = MaterialTheme.motionScheme.defaultSpatialSpec(),
                    label = "recurringCycleProgress",
                )
                val isWaveMoving = (animatedProgress > 0f) && (animatedProgress < 1f)
                Column(verticalArrangement = Arrangement.spacedBy(spacing.xs)) {
                    Text(
                        text = pluralStringResource(
                            R.plurals.recurring_detail_cycles_progress,
                            totalCycles,
                            rule.completedOccurrences,
                            totalCycles,
                        ),
                        style = MaterialTheme.typography.labelMediumEmphasized.copy(
                            fontFeatureSettings = "tnum",
                        ),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    LinearWavyProgressIndicator(
                        progress = { animatedProgress },
                        waveSpeed = if (isWaveMoving) 16.dp else 0.dp,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }

            // Primary action buttons
            when (rule.status) {
                RecurringStatus.ACTIVE -> {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(spacing.sm),
                    ) {
                        Button(
                            onClick = onOpenRecordSheet,
                            shapes = ButtonDefaults.shapesFor(ButtonDefaults.MediumContainerHeight),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = ButtonDefaults.MediumContainerHeight),
                        ) {
                            Icon(
                                painter = painterResource(R.drawable.ic_check),
                                contentDescription = null,
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(modifier = Modifier.width(spacing.xs))
                            Text(
                                text = stringResource(rule.kind.quickActionLabelRes()),
                                style = MaterialTheme.typography.titleSmallEmphasized,
                                maxLines = 1,
                            )
                        }

                        FilledTonalButton(
                            onClick = onSkipCycle,
                            shapes = ButtonDefaults.shapesFor(ButtonDefaults.MediumContainerHeight),
                            modifier = Modifier.heightIn(min = ButtonDefaults.MediumContainerHeight),
                        ) {
                            Text(
                                text = stringResource(R.string.recurring_action_skip),
                                style = MaterialTheme.typography.titleSmallEmphasized,
                                maxLines = 1,
                            )
                        }

                        FilledTonalButton(
                            onClick = onPause,
                            shapes = ButtonDefaults.shapesFor(ButtonDefaults.MediumContainerHeight),
                            colors = ButtonDefaults.filledTonalButtonColors(
                                containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                                contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                            ),
                            contentPadding = PaddingValues(horizontal = spacing.md),
                            modifier = Modifier.heightIn(min = ButtonDefaults.MediumContainerHeight),
                        ) {
                            Text(
                                text = stringResource(R.string.recurring_action_pause),
                                style = MaterialTheme.typography.labelLargeEmphasized,
                                maxLines = 1,
                            )
                        }
                    }
                }

                RecurringStatus.PAUSED -> {
                    Button(
                        onClick = onResume,
                        shapes = ButtonDefaults.shapesFor(ButtonDefaults.MediumContainerHeight),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = ButtonDefaults.MediumContainerHeight),
                    ) {
                        Icon(
                            painter = painterResource(R.drawable.ic_autorenew),
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(modifier = Modifier.width(spacing.xs))
                        Text(
                            text = stringResource(R.string.recurring_action_resume),
                            style = MaterialTheme.typography.titleSmallEmphasized,
                        )
                    }
                }

                RecurringStatus.COMPLETED -> Unit
            }
        }
    }
}

@Composable
internal fun RecurringUpcomingForecastCard(
    upcomingDates: List<LocalDate>,
    locale: Locale,
    modifier: Modifier = Modifier,
) {
    val spacing = ChremaThemeDefaults.spacing
    Surface(
        shape = MaterialTheme.shapes.extraLarge,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        modifier = modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(spacing.cardContentPadding),
            verticalArrangement = Arrangement.spacedBy(spacing.sm),
        ) {
            Text(
                text = stringResource(R.string.recurring_detail_upcoming_title),
                style = MaterialTheme.typography.titleSmallEmphasized,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(spacing.sm),
            ) {
                upcomingDates.forEachIndexed { index, date ->
                    val isNext = index == 0
                    val dateText = remember(date, locale) {
                        formatDateSkeleton(date, "MMM d, yyyy", locale)
                    }
                    Surface(
                        shape = MaterialTheme.shapes.medium,
                        color = if (isNext) {
                            MaterialTheme.colorScheme.primaryContainer
                        } else {
                            MaterialTheme.colorScheme.surfaceContainerHigh
                        },
                    ) {
                        Text(
                            text = dateText,
                            style = (if (isNext) {
                                MaterialTheme.typography.labelMediumEmphasized
                            } else {
                                MaterialTheme.typography.labelMedium
                            }).copy(fontFeatureSettings = "tnum"),
                            color = if (isNext) {
                                MaterialTheme.colorScheme.onPrimaryContainer
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            },
                            modifier = Modifier.padding(
                                horizontal = spacing.md,
                                vertical = spacing.sm,
                            ),
                            maxLines = 1,
                        )
                    }
                }
            }
        }
    }
}

@Composable
internal fun RecurringDetailsGroup(
    rule: RecurringRule,
    locale: Locale,
    onToggleAutoPay: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    val spacing = ChremaThemeDefaults.spacing
    val cadenceText = recurringCadenceLabel(rule.frequencyUnit, rule.intervalCount)
    val startDateText = remember(rule.startAt, locale) {
        formatDateSkeleton(rule.startDate(), "MMM d, yyyy", locale)
    }
    val endConditionText = when {
        rule.endAt != null -> {
            val formatted = remember(rule.endAt, locale) {
                formatDateSkeleton(rule.endDate()!!, "MMM d, yyyy", locale)
            }
            stringResource(R.string.recurring_detail_end_on_date, formatted)
        }
        rule.totalOccurrences != null -> pluralStringResource(
            R.plurals.recurring_detail_end_after_count,
            rule.totalOccurrences,
            rule.totalOccurrences,
        )
        else -> stringResource(R.string.recurring_detail_end_never)
    }
    val accountValue = when (rule.kind) {
        RecurringKind.TRANSFER -> {
            val from = rule.account?.name
            val to = rule.destinationAccount?.name
            if ((from != null) && (to != null)) {
                stringResource(R.string.recurring_detail_accounts_transfer_value, from, to)
            } else {
                from ?: to ?: stringResource(R.string.recurring_record_sheet_account_none)
            }
        }
        else -> rule.account?.name ?: stringResource(R.string.recurring_record_sheet_account_none)
    }

    val rows = buildList {
        add(stringResource(R.string.recurring_detail_cadence_label) to cadenceText)
        if (rule.kind != RecurringKind.TRANSFER) {
            add(
                stringResource(R.string.recurring_detail_category_label) to
                    (rule.category?.name ?: stringResource(R.string.debt_detail_not_set)),
            )
        }
        add(stringResource(R.string.recurring_detail_account_label) to accountValue)
        add(
            stringResource(R.string.recurring_detail_amount_mode_label) to stringResource(
                if (rule.isVariableAmount) {
                    R.string.recurring_detail_amount_variable
                } else {
                    R.string.recurring_detail_amount_fixed
                },
            ),
        )
        add(stringResource(R.string.recurring_detail_start_date_label) to startDateText)
        add(stringResource(R.string.recurring_detail_end_condition_label) to endConditionText)
        if (rule.note.isNotBlank()) {
            add(stringResource(R.string.recurring_detail_note_label) to rule.note)
        }
    }

    val totalCount = rows.size + 1
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(ListItemDefaults.SegmentedGap),
    ) {
        rows.forEachIndexed { index, pair ->
            SegmentedListItem(
                onClick = {},
                enabled = false,
                shapes = ListItemDefaults.segmentedShapes(index = index, count = totalCount),
                colors = ListItemDefaults.segmentedColors(
                    containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                    disabledContainerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                    disabledContentColor = MaterialTheme.colorScheme.onSurface,
                    disabledSupportingContentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                    disabledTrailingContentColor = MaterialTheme.colorScheme.onSurface,
                ),
                contentPadding = spacing.listItemContentPadding,
                trailingContent = {
                    Text(
                        text = pair.second,
                        style = MaterialTheme.typography.bodyMedium.copy(
                            fontFeatureSettings = "tnum",
                        ),
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                },
            ) {
                Text(
                    text = pair.first,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }

        // Interactive Auto-post switch row
        val autoPaySupporting = when {
            rule.isVariableAmount -> stringResource(R.string.recurring_detail_autopay_unavailable_variable)
            !rule.canAutoPay -> stringResource(R.string.recurring_detail_autopay_unavailable_account)
            rule.autoPay -> stringResource(R.string.recurring_detail_autopay_on)
            else -> stringResource(R.string.recurring_detail_autopay_off)
        }
        SegmentedListItem(
            onClick = { if (rule.canAutoPay) onToggleAutoPay(!rule.autoPay) },
            enabled = rule.canAutoPay,
            shapes = ListItemDefaults.segmentedShapes(index = rows.size, count = totalCount),
            colors = ListItemDefaults.segmentedColors(
                containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                disabledContainerColor = MaterialTheme.colorScheme.surfaceContainerLow,
            ),
            contentPadding = spacing.listItemContentPadding,
            supportingContent = {
                Text(
                    text = autoPaySupporting,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            },
            trailingContent = {
                Switch(
                    checked = rule.autoPay,
                    onCheckedChange = if (rule.canAutoPay) onToggleAutoPay else null,
                    enabled = rule.canAutoPay,
                )
            },
        ) {
            Text(
                text = stringResource(R.string.recurring_detail_autopay_label),
                style = MaterialTheme.typography.titleSmallEmphasized,
                color = MaterialTheme.colorScheme.onSurface,
            )
        }
    }
}

@Composable
internal fun RecurringStatsRow(
    stats: RecurringDetailStats,
    locale: Locale,
    modifier: Modifier = Modifier,
) {
    val spacing = ChremaThemeDefaults.spacing
    val formattedTotal = remember(stats.totalLoggedAmount, locale) {
        formatCurrency(stats.totalLoggedAmount, locale)
    }
    val formattedAvg = remember(stats.averageLoggedAmount, locale) {
        stats.averageLoggedAmount?.let { formatCurrency(it, locale) } ?: "—"
    }

    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(spacing.connectedCardGap),
    ) {
        StatTile(
            label = stringResource(R.string.recurring_detail_stat_total),
            value = formattedTotal,
            shape = ChremaTileShapes.ConnectedLeft,
            modifier = Modifier.weight(1f),
        )
        StatTile(
            label = stringResource(R.string.recurring_detail_stat_average),
            value = formattedAvg,
            shape = ChremaTileShapes.ConnectedMiddle,
            modifier = Modifier.weight(1f),
        )
        StatTile(
            label = stringResource(R.string.recurring_detail_stat_cycles),
            value = stats.paidCount.toString(),
            shape = ChremaTileShapes.ConnectedRight,
            modifier = Modifier.weight(0.75f),
        )
    }
}

@Composable
private fun StatTile(
    label: String,
    value: String,
    shape: androidx.compose.ui.graphics.Shape,
    modifier: Modifier = Modifier,
) {
    val spacing = ChremaThemeDefaults.spacing
    Surface(
        shape = shape,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        modifier = modifier,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = spacing.md, vertical = spacing.md),
            verticalArrangement = Arrangement.spacedBy(spacing.xxs),
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = value,
                style = MaterialTheme.typography.titleSmallEmphasized.copy(
                    fontFeatureSettings = "tnum",
                ),
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
internal fun RecurringOccurrenceRow(
    occurrence: RecurringOccurrence,
    kind: RecurringKind,
    shapes: ListItemShapes,
    locale: Locale,
    onOpenTransaction: ((Long) -> Unit)?,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val spacing = ChremaThemeDefaults.spacing
    val isSkipped = occurrence.action == RecurringOccurrenceAction.SKIPPED
    val palette = recurringKindPalette(kind, isInactive = isSkipped)
    val processedText = remember(occurrence.processedAt, locale) {
        formatDateSkeleton(occurrence.processedDate(), "MMM d, yyyy", locale)
    }
    val scheduledText = remember(occurrence.scheduledAt, locale) {
        formatDateSkeleton(occurrence.scheduledDate(), "MMM d", locale)
    }
    val formattedAmount = remember(occurrence.amount, locale) {
        formatCurrency(occurrence.amount, locale)
    }
    val actionTitle = stringResource(occurrenceActionLabelRes(occurrence.action, kind))
    val txId = occurrence.transactionId

    SegmentedListItem(
        onClick = { if ((txId != null) && (onOpenTransaction != null)) onOpenTransaction(txId) },
        enabled = (txId != null) && (onOpenTransaction != null),
        shapes = shapes,
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        colors = ListItemDefaults.segmentedColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
            disabledContainerColor = MaterialTheme.colorScheme.surfaceContainerLow,
            disabledContentColor = MaterialTheme.colorScheme.onSurface,
            disabledSupportingContentColor = MaterialTheme.colorScheme.onSurfaceVariant,
            disabledTrailingContentColor = MaterialTheme.colorScheme.onSurface,
        ),
        contentPadding = spacing.listItemActionContentPadding,
        leadingContent = {
            Surface(
                shape = ChremaTileShapes.BadgeMedium,
                color = palette.container,
                modifier = Modifier.size(38.dp),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        painter = painterResource(
                            when (occurrence.action) {
                                RecurringOccurrenceAction.SKIPPED -> R.drawable.ic_close
                                RecurringOccurrenceAction.AUTO_POSTED -> R.drawable.ic_autorenew
                                RecurringOccurrenceAction.PAID -> R.drawable.ic_check
                            },
                        ),
                        contentDescription = null,
                        tint = palette.onContainer,
                    )
                }
            }
        },
        supportingContent = {
            val cycleStr = stringResource(R.string.recurring_detail_occurrence_cycle, scheduledText)
            val detail = buildString {
                append(processedText)
                append(" · ")
                append(cycleStr)
                if (occurrence.note.isNotBlank()) {
                    append(" · ")
                    append(occurrence.note)
                }
            }
            Text(
                text = detail,
                style = MaterialTheme.typography.bodySmall.copy(fontFeatureSettings = "tnum"),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        },
        trailingContent = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (!isSkipped) {
                    Text(
                        text = formattedAmount,
                        style = MaterialTheme.typography.titleSmallEmphasized.copy(
                            fontFeatureSettings = "tnum",
                        ),
                        color = palette.accent,
                        maxLines = 1,
                    )
                }
                IconButton(
                    onClick = onDelete,
                    shapes = IconButtonDefaults.shapes(),
                ) {
                    Icon(
                        painter = painterResource(R.drawable.ic_delete),
                        contentDescription = stringResource(R.string.recurring_detail_occurrence_delete),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        },
    ) {
        Text(
            text = actionTitle,
            style = MaterialTheme.typography.titleSmallEmphasized,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}
