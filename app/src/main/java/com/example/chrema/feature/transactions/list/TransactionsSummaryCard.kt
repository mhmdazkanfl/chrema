package com.example.chrema.feature.transactions.list

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.chrema.R
import com.example.chrema.core.format.formatCurrency
import com.example.chrema.core.format.formatSignedCurrency
import com.example.chrema.ui.theme.ChremaThemeDefaults
import java.math.BigDecimal
import java.math.RoundingMode
import java.util.Locale

private const val RATIO_EDGE_EPSILON = 0.01f

@Composable
internal fun TransactionsSummaryCard(
    summary: TransactionPeriodSummary,
    locale: Locale,
    modifier: Modifier = Modifier,
) {
    val spacing = ChremaThemeDefaults.spacing
    val extendedColors = ChremaThemeDefaults.extendedColors
    val formattedNet = remember(summary.netFlow, locale) {
        formatSignedCurrency(amount = summary.netFlow, locale = locale)
    }
    val formattedIncome = remember(summary.totalIncome, locale) {
        formatCurrency(amount = summary.totalIncome, locale = locale)
    }
    val formattedExpense = remember(summary.totalExpense, locale) {
        formatCurrency(amount = summary.totalExpense, locale = locale)
    }

    val totalVolume = remember(summary.totalIncome, summary.totalExpense) {
        summary.totalIncome.add(summary.totalExpense)
    }
    val hasVolume = totalVolume > BigDecimal.ZERO
    val targetIncomeRatio = remember(summary.totalIncome, totalVolume, hasVolume) {
        if (hasVolume) {
            summary.totalIncome
                .divide(totalVolume, 4, RoundingMode.HALF_UP)
                .toFloat()
                .coerceIn(0f, 1f)
        } else {
            0f
        }
    }
    val animatedIncomeRatio = animateFloatAsState(
        targetValue = targetIncomeRatio,
        animationSpec = MaterialTheme.motionScheme.defaultSpatialSpec(),
        label = "transactionsIncomeRatio",
    )

    val netColor = when (summary.netFlow.signum()) {
        1 -> extendedColors.income
        -1 -> extendedColors.expense
        else -> MaterialTheme.colorScheme.onSurface
    }
    val trackColor = MaterialTheme.colorScheme.surfaceContainerHighest
    val incomeColor = extendedColors.income
    val expenseColor = extendedColors.expense
    val splitBarGap = spacing.connectedCardGap

    Surface(
        modifier = modifier,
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
                verticalAlignment = Alignment.Top,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(spacing.listItemTextGap),
                ) {
                    Text(
                        text = stringResource(R.string.transactions_summary_net_label),
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Text(
                        text = formattedNet,
                        style = MaterialTheme.typography.headlineMediumEmphasized.copy(
                            fontFeatureSettings = "tnum",
                        ),
                        color = netColor,
                        maxLines = 1,
                        autoSize = TextAutoSize.StepBased(
                            minFontSize = 18.sp,
                            maxFontSize = 28.sp,
                        ),
                    )
                }

                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                ) {
                    Text(
                        text = pluralStringResource(
                            R.plurals.transactions_count,
                            summary.transactionCount,
                            summary.transactionCount,
                        ),
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontFeatureSettings = "tnum",
                        ),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(spacing.pillContentPadding),
                    )
                }
            }

            Spacer(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(8.dp)
                    .drawWithCache {
                        val radius = CornerRadius(size.height / 2f, size.height / 2f)
                        val maxGapPx = splitBarGap.toPx()
                        onDrawBehind {
                            if (!hasVolume) {
                                drawRoundRect(color = trackColor, cornerRadius = radius)
                                return@onDrawBehind
                            }
                            val ratio = animatedIncomeRatio.value.coerceIn(0f, 1f)
                            val gapPx = if ((ratio > RATIO_EDGE_EPSILON) && (ratio < (1f - RATIO_EDGE_EPSILON))) {
                                maxGapPx
                            } else {
                                0f
                            }
                            val usableWidth = (size.width - gapPx).coerceAtLeast(0f)
                            val incomeWidth = usableWidth * ratio
                            val expenseWidth = usableWidth - incomeWidth

                            if (incomeWidth > 0f) {
                                drawRoundRect(
                                    color = incomeColor,
                                    topLeft = Offset.Zero,
                                    size = Size(width = incomeWidth, height = size.height),
                                    cornerRadius = radius,
                                )
                            }
                            if (expenseWidth > 0f) {
                                drawRoundRect(
                                    color = expenseColor,
                                    topLeft = Offset(x = incomeWidth + gapPx, y = 0f),
                                    size = Size(width = expenseWidth, height = size.height),
                                    cornerRadius = radius,
                                )
                            }
                        }
                    },
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(spacing.inlineGap),
            ) {
                SummaryFlowTile(
                    label = stringResource(R.string.transactions_summary_income_label),
                    formattedAmount = formattedIncome,
                    iconRes = R.drawable.ic_income,
                    containerColor = extendedColors.incomeContainer.copy(alpha = 0.55f),
                    accentColor = extendedColors.income,
                    onContainerColor = extendedColors.onIncomeContainer,
                    modifier = Modifier.weight(1f),
                )

                SummaryFlowTile(
                    label = stringResource(R.string.transactions_summary_expense_label),
                    formattedAmount = formattedExpense,
                    iconRes = R.drawable.ic_expense,
                    containerColor = extendedColors.expenseContainer.copy(alpha = 0.55f),
                    accentColor = extendedColors.expense,
                    onContainerColor = extendedColors.onExpenseContainer,
                    modifier = Modifier.weight(1f),
                )
            }

            if (summary.transferVolume > BigDecimal.ZERO) {
                val formattedTransfers = remember(summary.transferVolume, locale) {
                    formatCurrency(amount = summary.transferVolume, locale = locale)
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(spacing.compactGap),
                ) {
                    Icon(
                        painter = painterResource(R.drawable.ic_swap_horiz),
                        contentDescription = null,
                        tint = extendedColors.transfer,
                        modifier = Modifier.size(16.dp),
                    )
                    Text(
                        text = stringResource(
                            R.string.transactions_summary_transfers_label,
                            formattedTransfers,
                        ),
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontFeatureSettings = "tnum",
                        ),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }
}

@Composable
private fun SummaryFlowTile(
    label: String,
    formattedAmount: String,
    iconRes: Int,
    containerColor: Color,
    accentColor: Color,
    onContainerColor: Color,
    modifier: Modifier = Modifier,
) {
    val spacing = ChremaThemeDefaults.spacing
    Surface(
        modifier = modifier,
        shape = MaterialTheme.shapes.medium,
        color = containerColor,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = spacing.md, vertical = spacing.md),
            verticalArrangement = Arrangement.spacedBy(spacing.microGap),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(spacing.microGap),
            ) {
                Icon(
                    painter = painterResource(iconRes),
                    contentDescription = null,
                    tint = accentColor,
                    modifier = Modifier.size(15.dp),
                )
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelMedium,
                    color = onContainerColor.copy(alpha = 0.85f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }

            Text(
                text = formattedAmount,
                style = MaterialTheme.typography.titleMediumEmphasized.copy(
                    fontFeatureSettings = "tnum",
                ),
                color = onContainerColor,
                maxLines = 1,
                autoSize = TextAutoSize.StepBased(
                    minFontSize = 12.sp,
                    maxFontSize = 16.sp,
                ),
            )
        }
    }
}
