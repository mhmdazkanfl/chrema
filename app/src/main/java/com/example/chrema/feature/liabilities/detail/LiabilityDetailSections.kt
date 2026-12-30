package com.example.chrema.feature.liabilities.detail

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ButtonGroup
import androidx.compose.material3.ButtonGroupDefaults
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.LinearWavyProgressIndicator
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.ListItemShapes
import androidx.compose.material3.LocalTextStyle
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.chrema.R
import com.example.chrema.core.format.formatAprPercent
import com.example.chrema.core.format.formatCurrency
import com.example.chrema.core.format.formatDateSkeleton
import com.example.chrema.core.format.formatSignedCurrency
import com.example.chrema.core.format.formatWholePercent
import com.example.chrema.data.local.entity.LiabilityEntryType
import com.example.chrema.data.local.entity.LiabilityType
import com.example.chrema.data.repository.localDate
import com.example.chrema.data.repository.startedDate
import com.example.chrema.data.repository.targetPayoffDate
import com.example.chrema.feature.liabilities.analytics.LiabilitySummary
import com.example.chrema.feature.liabilities.components.iconRes
import com.example.chrema.feature.liabilities.components.labelRes
import com.example.chrema.feature.liabilities.components.liabilityCategoryPalette
import com.example.chrema.ui.theme.ChremaThemeDefaults
import com.example.chrema.ui.theme.ChremaTileShapes
import java.math.BigDecimal
import java.util.Locale

private const val CREDIT_UTILIZATION_WARN = 0.30f
private const val CREDIT_UTILIZATION_HIGH = 0.70f

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
internal fun LiabilityDetailHeroCard(
    summary: LiabilitySummary,
    locale: Locale,
    onLogPayment: () -> Unit,
    onUpdateBalance: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val spacing = ChremaThemeDefaults.spacing
    val extended = ChremaThemeDefaults.extendedColors
    val liability = summary.liability
    val palette = liabilityCategoryPalette(liability.category)

    val formattedBalance = remember(liability.currentBalance, locale) {
        formatCurrency(liability.currentBalance, locale)
    }
    val formattedApr = remember(liability.interestRateApr, locale) {
        liability.interestRateApr
            ?.takeIf { it > BigDecimal.ZERO }
            ?.let { formatAprPercent(it, locale) }
    }
    val formattedShare = remember(summary.portfolioShare, locale) {
        formatWholePercent(summary.portfolioShare, locale)
    }

    val logPaymentLabel = stringResource(R.string.liability_detail_log_payment)
    val updateBalanceLabel = stringResource(R.string.liability_detail_update_balance)

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.extraLarge,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(spacing.heroCardContentPadding),
            verticalArrangement = Arrangement.spacedBy(spacing.cardContentGap),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(spacing.sm),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Surface(
                        shape = ChremaTileShapes.BadgeLarge,
                        color = if (summary.isPaidOff) extended.incomeContainer else palette.container,
                        contentColor = if (summary.isPaidOff) extended.onIncomeContainer else palette.onContainer,
                        modifier = Modifier.size(44.dp),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                painter = painterResource(
                                    if (summary.isPaidOff) R.drawable.ic_check else liability.category.iconRes(),
                                ),
                                contentDescription = null,
                                modifier = Modifier.size(20.dp),
                            )
                        }
                    }

                    Column {
                        Text(
                            text = stringResource(R.string.liability_detail_remaining_label),
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Text(
                            text = if (liability.lender.isNotBlank()) {
                                "${stringResource(liability.category.labelRes())} · ${liability.lender}"
                            } else {
                                stringResource(liability.category.labelRes())
                            },
                            style = MaterialTheme.typography.titleSmallEmphasized,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }

                Surface(
                    shape = CircleShape,
                    color = when {
                        summary.isPaidOff -> extended.incomeContainer
                        liability.includeInNetWorth -> MaterialTheme.colorScheme.secondaryContainer
                        else -> MaterialTheme.colorScheme.surfaceContainerHighest
                    },
                    contentColor = when {
                        summary.isPaidOff -> extended.onIncomeContainer
                        liability.includeInNetWorth -> MaterialTheme.colorScheme.onSecondaryContainer
                        else -> MaterialTheme.colorScheme.onSurfaceVariant
                    },
                ) {
                    Text(
                        text = when {
                            summary.isPaidOff -> stringResource(R.string.liabilities_paid_off_badge)
                            liability.includeInNetWorth -> stringResource(R.string.liability_detail_in_net_worth)
                            else -> stringResource(R.string.liabilities_excluded_badge)
                        },
                        style = MaterialTheme.typography.labelSmallEmphasized,
                        modifier = Modifier.padding(spacing.badgeContentPadding),
                    )
                }
            }

            Text(
                text = formattedBalance,
                style = MaterialTheme.typography.displaySmallEmphasized.copy(
                    fontFeatureSettings = "tnum",
                ),
                color = if (summary.isPaidOff) extended.income else MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis,
                autoSize = TextAutoSize.StepBased(
                    minFontSize = 22.sp,
                    maxFontSize = 36.sp,
                    stepSize = 2.sp,
                ),
            )

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(spacing.inlineGap),
                verticalArrangement = Arrangement.spacedBy(spacing.inlineGap),
            ) {
                if (formattedApr != null) {
                    Surface(
                        shape = CircleShape,
                        color = extended.expenseContainer,
                        contentColor = extended.onExpenseContainer,
                    ) {
                        Text(
                            text = stringResource(R.string.liabilities_apr_badge, formattedApr),
                            style = MaterialTheme.typography.labelMediumEmphasized.copy(
                                fontFeatureSettings = "tnum",
                            ),
                            modifier = Modifier.padding(spacing.pillContentPadding),
                        )
                    }
                }

                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.surfaceContainerHighest,
                    contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                ) {
                    Text(
                        text = stringResource(liability.type.labelRes()),
                        style = MaterialTheme.typography.labelMedium,
                        modifier = Modifier.padding(spacing.pillContentPadding),
                    )
                }

                if (!summary.isPaidOff && (summary.portfolioShare > 0f)) {
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.surfaceContainerHighest,
                        contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                    ) {
                        Text(
                            text = stringResource(R.string.liabilities_share_of_total, formattedShare),
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontFeatureSettings = "tnum",
                            ),
                            modifier = Modifier.padding(spacing.pillContentPadding),
                        )
                    }
                }
            }

            if ((summary.payoffProgress != null) && (summary.paidOffAmount != null) && (liability.originalAmount != null)) {
                val animatedPayoff by animateFloatAsState(
                    targetValue = summary.payoffProgress.coerceIn(0f, 1f),
                    animationSpec = MaterialTheme.motionScheme.defaultSpatialSpec(),
                    label = "detailPayoffProgress",
                )
                val formattedPaid = remember(summary.paidOffAmount, locale) {
                    formatCurrency(summary.paidOffAmount, locale)
                }
                val formattedOriginal = remember(liability.originalAmount, locale) {
                    formatCurrency(liability.originalAmount, locale)
                }
                val formattedPct = remember(summary.payoffProgress, locale) {
                    formatWholePercent(summary.payoffProgress, locale)
                }
                val isActive = (animatedPayoff > 0f) && (animatedPayoff < 1f)

                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(spacing.xs),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = stringResource(R.string.liability_detail_payoff_progress_title),
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Text(
                            text = formattedPct,
                            style = MaterialTheme.typography.labelLargeEmphasized.copy(
                                fontFeatureSettings = "tnum",
                            ),
                            color = extended.income,
                        )
                    }

                    LinearWavyProgressIndicator(
                        progress = { animatedPayoff },
                        color = extended.income,
                        trackColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                        waveSpeed = if (isActive) 10.dp else 0.dp,
                        modifier = Modifier.fillMaxWidth(),
                    )

                    Text(
                        text = stringResource(
                            R.string.liability_detail_payoff_progress_detail,
                            formattedPaid,
                            formattedOriginal,
                        ),
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontFeatureSettings = "tnum",
                        ),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            } else if ((summary.creditUtilization != null) && (summary.availableCredit != null) && (liability.creditLimit != null)) {
                val clampedUtil = summary.creditUtilization.coerceIn(0f, 1f)
                val animatedUtil by animateFloatAsState(
                    targetValue = clampedUtil,
                    animationSpec = MaterialTheme.motionScheme.defaultSpatialSpec(),
                    label = "detailCreditUtilization",
                )
                val utilColor = when {
                    summary.creditUtilization >= CREDIT_UTILIZATION_HIGH -> extended.expense
                    summary.creditUtilization >= CREDIT_UTILIZATION_WARN -> extended.warning
                    else -> extended.income
                }
                val formattedAvailable = remember(summary.availableCredit, locale) {
                    formatCurrency(summary.availableCredit, locale)
                }
                val formattedLimit = remember(liability.creditLimit, locale) {
                    formatCurrency(liability.creditLimit, locale)
                }
                val formattedPct = remember(summary.creditUtilization, locale) {
                    formatWholePercent(summary.creditUtilization, locale)
                }

                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(spacing.xs),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = stringResource(R.string.liability_detail_utilization_title),
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Text(
                            text = formattedPct,
                            style = MaterialTheme.typography.labelLargeEmphasized.copy(
                                fontFeatureSettings = "tnum",
                            ),
                            color = utilColor,
                        )
                    }

                    LinearWavyProgressIndicator(
                        progress = { animatedUtil },
                        color = utilColor,
                        trackColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                        waveSpeed = if ((animatedUtil > 0f) && (animatedUtil < 1f)) 10.dp else 0.dp,
                        modifier = Modifier.fillMaxWidth(),
                    )

                    Text(
                        text = stringResource(
                            R.string.liability_detail_utilization_detail,
                            formattedAvailable,
                            formattedLimit,
                        ),
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontFeatureSettings = "tnum",
                        ),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            ButtonGroup(
                overflowIndicator = { menuState ->
                    ButtonGroupDefaults.OverflowIndicator(menuState = menuState)
                },
                horizontalArrangement = Arrangement.spacedBy(spacing.sm),
                modifier = Modifier.fillMaxWidth(),
            ) {
                customItem(
                    buttonGroupContent = {
                        val interactionSource = remember { MutableInteractionSource() }
                        Button(
                            onClick = onLogPayment,
                            shapes = ButtonDefaults.shapes(),
                            contentPadding = PaddingValues(
                                horizontal = spacing.md,
                                vertical = spacing.compactButtonVertical,
                            ),
                            interactionSource = interactionSource,
                            modifier = Modifier
                                .weight(1f)
                                .animateWidth(interactionSource = interactionSource),
                        ) {
                            Icon(
                                painter = painterResource(R.drawable.ic_payments),
                                contentDescription = null,
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(modifier = Modifier.width(spacing.compactGap))
                            Text(
                                text = logPaymentLabel,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    },
                    menuContent = { state ->
                        DropdownMenuItem(
                            text = { Text(text = logPaymentLabel) },
                            onClick = {
                                onLogPayment()
                                state.dismiss()
                            },
                        )
                    },
                )
                customItem(
                    buttonGroupContent = {
                        val interactionSource = remember { MutableInteractionSource() }
                        FilledTonalButton(
                            onClick = onUpdateBalance,
                            shapes = ButtonDefaults.shapes(),
                            contentPadding = PaddingValues(
                                horizontal = spacing.md,
                                vertical = spacing.compactButtonVertical,
                            ),
                            interactionSource = interactionSource,
                            modifier = Modifier
                                .weight(1f)
                                .animateWidth(interactionSource = interactionSource),
                        ) {
                            Icon(
                                painter = painterResource(R.drawable.ic_edit),
                                contentDescription = null,
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(modifier = Modifier.width(spacing.compactGap))
                            Text(
                                text = updateBalanceLabel,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    },
                    menuContent = { state ->
                        DropdownMenuItem(
                            text = { Text(text = updateBalanceLabel) },
                            onClick = {
                                onUpdateBalance()
                                state.dismiss()
                            },
                        )
                    },
                )
            }
        }
    }
}

@Composable
internal fun LiabilityPayoffProjectionCard(
    summary: LiabilitySummary,
    locale: Locale,
    modifier: Modifier = Modifier,
) {
    if (summary.isPaidOff) return
    val spacing = ChremaThemeDefaults.spacing
    val extended = ChremaThemeDefaults.extendedColors
    val projection = summary.payoffProjection
    val monthlyInterest = summary.monthlyInterestEstimate

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.extraLarge,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(spacing.cardContentPadding),
            verticalArrangement = Arrangement.spacedBy(spacing.cardContentGap),
        ) {
            Text(
                text = stringResource(R.string.liability_detail_projection_title),
                style = MaterialTheme.typography.titleMediumEmphasized,
                color = MaterialTheme.colorScheme.onSurface,
            )

            when {
                projection?.isNegativeAmortization == true -> {
                    val formattedInterest = remember(monthlyInterest, locale) {
                        formatCurrency(monthlyInterest ?: BigDecimal.ZERO, locale)
                    }
                    Surface(
                        shape = MaterialTheme.shapes.large,
                        color = extended.expenseContainer,
                        contentColor = extended.onExpenseContainer,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(spacing.cardContentPadding),
                            horizontalArrangement = Arrangement.spacedBy(spacing.md),
                            verticalAlignment = Alignment.Top,
                        ) {
                            Icon(
                                painter = painterResource(R.drawable.ic_warning),
                                contentDescription = null,
                                modifier = Modifier.size(20.dp),
                            )
                            Text(
                                text = stringResource(
                                    R.string.liability_detail_projection_warning_negative_amort,
                                    formattedInterest,
                                ),
                                style = MaterialTheme.typography.bodyMedium.copy(
                                    fontFeatureSettings = "tnum",
                                ),
                            )
                        }
                    }
                }

                projection != null -> {
                    val payoffDateLabel = remember(projection.projectedPayoffDate, locale) {
                        projection.projectedPayoffDate?.let { formatDateSkeleton(it, "yMMM", locale) }
                    } ?: stringResource(R.string.liability_detail_projection_over_50y)

                    val durationLabel = when (val months = projection.monthsToPayoff) {
                        null -> stringResource(R.string.liability_detail_projection_over_50y)
                        else -> {
                            val years = months / 12
                            val remMonths = months % 12
                            if (years > 0) {
                                stringResource(
                                    R.string.liability_detail_projection_years_months,
                                    years,
                                    remMonths,
                                )
                            } else {
                                pluralStringResource(
                                    R.plurals.liability_detail_projection_months_only,
                                    months,
                                    months,
                                )
                            }
                        }
                    }

                    val formattedTotalInterest = remember(projection.projectedTotalInterest, locale) {
                        projection.projectedTotalInterest?.let { formatCurrency(it, locale) }
                    } ?: stringResource(R.string.liability_detail_not_set)

                    val formattedMonthlyInterest = remember(monthlyInterest, locale) {
                        monthlyInterest?.let { formatCurrency(it, locale) }
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(IntrinsicSize.Min),
                        horizontalArrangement = Arrangement.spacedBy(spacing.connectedCardGap),
                    ) {
                        ProjectionMetricTile(
                            label = stringResource(R.string.liability_detail_projection_estimated_payoff),
                            value = payoffDateLabel,
                            supporting = durationLabel,
                            shape = ChremaTileShapes.ConnectedLeft,
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight(),
                        )
                        ProjectionMetricTile(
                            label = stringResource(R.string.liability_detail_projection_remaining_interest),
                            value = formattedTotalInterest,
                            supporting = formattedMonthlyInterest?.let {
                                stringResource(R.string.liabilities_hero_metric_monthly_interest, it)
                            },
                            valueColor = if ((projection.projectedTotalInterest ?: BigDecimal.ZERO) > BigDecimal.ZERO) {
                                extended.expense
                            } else {
                                MaterialTheme.colorScheme.onSurface
                            },
                            shape = ChremaTileShapes.ConnectedRight,
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight(),
                        )
                    }
                }

                monthlyInterest != null -> {
                    val formattedMonthly = remember(monthlyInterest, locale) {
                        formatCurrency(monthlyInterest, locale)
                    }
                    Column(verticalArrangement = Arrangement.spacedBy(spacing.sm)) {
                        ProjectionMetricTile(
                            label = stringResource(R.string.liability_detail_projection_monthly_interest),
                            value = formattedMonthly,
                            supporting = null,
                            valueColor = extended.expense,
                            shape = MaterialTheme.shapes.large,
                            modifier = Modifier.fillMaxWidth(),
                        )
                        Text(
                            text = stringResource(R.string.liability_detail_projection_setup_hint),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }

                else -> {
                    Text(
                        text = stringResource(R.string.liability_detail_projection_setup_hint),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }
}

@Composable
private fun ProjectionMetricTile(
    label: String,
    value: String,
    supporting: String?,
    shape: Shape,
    modifier: Modifier = Modifier,
    valueColor: Color = MaterialTheme.colorScheme.onSurface,
) {
    val spacing = ChremaThemeDefaults.spacing
    Surface(
        modifier = modifier,
        shape = shape,
        color = MaterialTheme.colorScheme.surfaceContainer,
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
                style = MaterialTheme.typography.titleMediumEmphasized.copy(
                    fontFeatureSettings = "tnum",
                ),
                color = valueColor,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis,
                autoSize = TextAutoSize.StepBased(
                    minFontSize = 12.sp,
                    maxFontSize = LocalTextStyle.current.fontSize.takeIf { it.isSp } ?: 16.sp,
                    stepSize = 1.sp,
                ),
            )
            if (supporting != null) {
                Text(
                    text = supporting,
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontFeatureSettings = "tnum",
                    ),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@Composable
internal fun LiabilityDetailMetadataCard(
    summary: LiabilitySummary,
    locale: Locale,
    onToggleIncludeInNetWorth: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    val spacing = ChremaThemeDefaults.spacing
    val liability = summary.liability

    val formattedApr = remember(liability.interestRateApr, locale) {
        liability.interestRateApr?.let { formatAprPercent(it, locale) }
    } ?: stringResource(R.string.liability_detail_not_set)
    val formattedMinPayment = remember(liability.minimumPayment, locale) {
        liability.minimumPayment?.let { formatCurrency(it, locale) }
    } ?: stringResource(R.string.liability_detail_not_set)
    val formattedOriginal = remember(liability.originalAmount, locale) {
        liability.originalAmount?.let { formatCurrency(it, locale) }
    }
    val formattedLimit = remember(liability.creditLimit, locale) {
        liability.creditLimit?.let { formatCurrency(it, locale) }
    }
    val formattedNextDue = remember(summary.nextDueDate, locale) {
        summary.nextDueDate?.let { formatDateSkeleton(it, "yMMMd", locale) }
    }
    val formattedStarted = remember(liability.startedAt, locale) {
        formatDateSkeleton(liability.startedDate(), "yMMMd", locale)
    }
    val formattedTarget = remember(liability.targetPayoffAt, locale) {
        liability.targetPayoffDate()?.let { formatDateSkeleton(it, "yMMMd", locale) }
    }
    val formattedTotalPaid = remember(summary.totalLoggedPayments, locale) {
        formatCurrency(summary.totalLoggedPayments, locale)
    }

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.extraLarge,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(spacing.cardContentPadding),
            verticalArrangement = Arrangement.spacedBy(spacing.md),
        ) {
            Text(
                text = stringResource(R.string.liability_detail_details_title),
                style = MaterialTheme.typography.titleMediumEmphasized,
                color = MaterialTheme.colorScheme.onSurface,
            )

            if (liability.lender.isNotBlank()) {
                MetadataRow(
                    label = stringResource(R.string.liability_detail_lender_label),
                    value = liability.lender,
                )
            }
            MetadataRow(
                label = stringResource(R.string.liability_detail_category_label),
                value = stringResource(liability.category.labelRes()),
            )
            MetadataRow(
                label = stringResource(R.string.liability_detail_type_label),
                value = stringResource(liability.type.labelRes()),
            )
            MetadataRow(
                label = stringResource(R.string.liability_detail_apr_label),
                value = formattedApr,
            )
            MetadataRow(
                label = stringResource(R.string.liability_detail_min_payment_label),
                value = formattedMinPayment,
            )
            if (formattedNextDue != null) {
                MetadataRow(
                    label = stringResource(R.string.liability_detail_due_day_label),
                    value = formattedNextDue,
                )
            }
            if ((liability.type != LiabilityType.REVOLVING) && (formattedOriginal != null)) {
                MetadataRow(
                    label = stringResource(R.string.liability_detail_original_amount_label),
                    value = formattedOriginal,
                )
            }
            if ((liability.type == LiabilityType.REVOLVING) && (formattedLimit != null)) {
                MetadataRow(
                    label = stringResource(R.string.liability_detail_credit_limit_label),
                    value = formattedLimit,
                )
            }
            MetadataRow(
                label = stringResource(R.string.liability_detail_started_label),
                value = formattedStarted,
            )
            if (formattedTarget != null) {
                MetadataRow(
                    label = stringResource(R.string.liability_detail_target_payoff_label),
                    value = formattedTarget,
                )
            }
            if (summary.totalLoggedPayments > BigDecimal.ZERO) {
                MetadataRow(
                    label = stringResource(R.string.liability_detail_total_paid_label),
                    value = formattedTotalPaid,
                )
            }

            if (liability.note.isNotBlank()) {
                HorizontalDivider(
                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f),
                )
                Column(verticalArrangement = Arrangement.spacedBy(spacing.xs)) {
                    Text(
                        text = stringResource(R.string.liability_detail_note_label),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Text(
                        text = liability.note,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                }
            }

            HorizontalDivider(
                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f),
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(spacing.xxs),
                ) {
                    Text(
                        text = stringResource(R.string.liability_form_net_worth_title),
                        style = MaterialTheme.typography.titleSmallEmphasized,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Text(
                        text = stringResource(
                            if (liability.includeInNetWorth) {
                                R.string.liability_form_net_worth_subtitle
                            } else {
                                R.string.liability_detail_excluded_net_worth
                            },
                        ),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Spacer(modifier = Modifier.width(spacing.md))
                Switch(
                    checked = liability.includeInNetWorth,
                    onCheckedChange = onToggleIncludeInNetWorth,
                )
            }
        }
    }
}

@Composable
private fun MetadataRow(
    label: String,
    value: String,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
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

@Composable
internal fun LiabilityHistoryRow(
    item: LiabilityHistoryItem,
    canDelete: Boolean,
    shapes: ListItemShapes,
    locale: Locale,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val spacing = ChremaThemeDefaults.spacing
    val extended = ChremaThemeDefaults.extendedColors
    val entry = item.entry

    val formattedDate = remember(entry.recordedAt, locale) {
        formatDateSkeleton(entry.localDate(), "yMMMd", locale)
    }
    val formattedBalanceAfter = remember(entry.balanceAfter, locale) {
        formatCurrency(entry.balanceAfter, locale)
    }
    val formattedDelta = remember(item.balanceDelta, locale) {
        item.balanceDelta?.let { formatSignedCurrency(it, locale) }
    }
    val formattedSignedPayment = remember(entry.amount, locale) {
        formatSignedCurrency(entry.amount.negate(), locale)
    }
    val formattedSignedIncrease = remember(entry.amount, locale) {
        formatSignedCurrency(entry.amount, locale)
    }

    val typeLabel = stringResource(entry.entryType.labelRes())
    val splitLine = if ((entry.entryType == LiabilityEntryType.PAYMENT) &&
        (entry.principalAmount != null) &&
        (entry.interestAmount != null) &&
        (entry.interestAmount > BigDecimal.ZERO)
    ) {
        val principalStr = remember(entry.principalAmount, locale) {
            formatCurrency(entry.principalAmount, locale)
        }
        val interestStr = remember(entry.interestAmount, locale) {
            formatCurrency(entry.interestAmount, locale)
        }
        stringResource(R.string.liability_detail_history_split, principalStr, interestStr)
    } else {
        null
    }

    val supportingText = buildString {
        append(formattedDate)
        if (splitLine != null) {
            append(" · ")
            append(splitLine)
        }
        if (entry.note.isNotBlank()) {
            append(" · ")
            append(entry.note)
        }
    }

    val headlineAmount: String
    val headlineColor: Color
    when (entry.entryType) {
        LiabilityEntryType.PAYMENT -> {
            headlineAmount = formattedSignedPayment
            headlineColor = extended.income
        }

        LiabilityEntryType.CHARGE,
        LiabilityEntryType.INTEREST,
        -> {
            headlineAmount = formattedSignedIncrease
            headlineColor = extended.expense
        }

        LiabilityEntryType.INITIAL -> {
            headlineAmount = formattedBalanceAfter
            headlineColor = MaterialTheme.colorScheme.onSurface
        }

        LiabilityEntryType.ADJUSTMENT -> {
            headlineAmount = formattedDelta ?: formattedBalanceAfter
            headlineColor = when {
                (item.balanceDelta ?: BigDecimal.ZERO) > BigDecimal.ZERO -> extended.expense
                (item.balanceDelta ?: BigDecimal.ZERO) < BigDecimal.ZERO -> extended.income
                else -> MaterialTheme.colorScheme.onSurface
            }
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
            disabledSupportingContentColor = MaterialTheme.colorScheme.onSurfaceVariant,
            disabledLeadingContentColor = MaterialTheme.colorScheme.onSurfaceVariant,
            disabledTrailingContentColor = MaterialTheme.colorScheme.onSurface,
        ),
        contentPadding = if (canDelete) {
            spacing.listItemActionContentPadding
        } else {
            spacing.listItemContentPadding
        },
        supportingContent = {
            Text(
                text = supportingText,
                style = MaterialTheme.typography.bodySmall.copy(
                    fontFeatureSettings = "tnum",
                ),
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
                        text = headlineAmount,
                        style = MaterialTheme.typography.titleSmallEmphasized.copy(
                            fontFeatureSettings = "tnum",
                        ),
                        color = headlineColor,
                        maxLines = 1,
                    )
                    if (entry.entryType != LiabilityEntryType.INITIAL) {
                        Text(
                            text = stringResource(
                                R.string.liability_detail_history_balance_after,
                                formattedBalanceAfter,
                            ),
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontFeatureSettings = "tnum",
                            ),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                        )
                    }
                }

                if (canDelete) {
                    IconButton(
                        onClick = onDelete,
                        shapes = IconButtonDefaults.shapes(),
                    ) {
                        Icon(
                            painter = painterResource(R.drawable.ic_delete),
                            contentDescription = stringResource(R.string.liability_detail_history_delete),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }
            }
        },
    ) {
        Text(
            text = typeLabel,
            style = MaterialTheme.typography.titleSmallEmphasized,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}
