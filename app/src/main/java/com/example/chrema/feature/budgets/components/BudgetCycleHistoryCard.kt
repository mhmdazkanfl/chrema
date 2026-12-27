package com.example.chrema.feature.budgets.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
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
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.chrema.R
import com.example.chrema.data.local.entity.BudgetPeriod
import com.example.chrema.feature.budgets.analytics.BudgetCycleHistoryEntry
import com.example.chrema.ui.theme.ChremaThemeDefaults
import java.math.BigDecimal
import java.util.Locale
import kotlin.math.max

private val HISTORY_BAR_HEIGHT = 104.dp

@Composable
fun BudgetCycleHistoryCard(
    period: BudgetPeriod,
    history: List<BudgetCycleHistoryEntry>,
    locale: Locale,
    modifier: Modifier = Modifier,
) {
    val spacing = ChremaThemeDefaults.spacing
    val onTrackCount = remember(history) { history.count { !it.isOverBudget } }
    val maxBarValue = remember(history) {
        history.maxOfOrNull { entry ->
            max(entry.spent.toFloat(), entry.effectiveLimit.toFloat())
        }?.coerceAtLeast(1f) ?: 1f
    }
    val labels = remember(history, period, locale) {
        history.map { entry -> formatShortHistoryLabel(period, entry.window, locale) }
    }
    val spentRatios = remember(history, maxBarValue) {
        FloatArray(history.size) { i -> (history[i].spent.toFloat() / maxBarValue).coerceIn(0f, 1f) }
    }
    val limitRatios = remember(history, maxBarValue) {
        FloatArray(history.size) { i -> (history[i].effectiveLimit.toFloat() / maxBarValue).coerceIn(0f, 1f) }
    }
    val hasPositiveSpend = remember(history) {
        BooleanArray(history.size) { i -> history[i].spent > BigDecimal.ZERO }
    }
    val incomeColor = ChremaThemeDefaults.extendedColors.income
    val expenseColor = ChremaThemeDefaults.extendedColors.expense
    val trackColor = MaterialTheme.colorScheme.surfaceContainerHighest
    val limitLineColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.7f)
    val barGap = spacing.sm

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.largeIncreased,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(spacing.cardContentPadding),
            verticalArrangement = Arrangement.spacedBy(spacing.cardContentGap),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = stringResource(R.string.budget_detail_history_title),
                    style = MaterialTheme.typography.titleMediumEmphasized,
                    color = MaterialTheme.colorScheme.onSurface,
                )

                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.secondaryContainer,
                ) {
                    Text(
                        text = pluralStringResource(
                            R.plurals.budget_detail_history_adherence,
                            history.size,
                            onTrackCount,
                            history.size,
                        ),
                        style = MaterialTheme.typography.labelSmallEmphasized.copy(
                            fontFeatureSettings = "tnum",
                        ),
                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                        modifier = Modifier.padding(
                            horizontal = spacing.badgeHorizontal,
                            vertical = spacing.xs,
                        ),
                    )
                }
            }

            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(spacing.xs),
            ) {
                Spacer(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(HISTORY_BAR_HEIGHT)
                        .drawWithCache {
                            val count = history.size
                            if (count == 0) return@drawWithCache onDrawBehind {}
                            val gapPx = barGap.toPx()
                            val slotWidth = ((size.width - (gapPx * (count - 1))) / count).coerceAtLeast(1f)
                            val barWidth = (slotWidth * 0.62f).coerceAtMost(28.dp.toPx())
                            val radius = CornerRadius(8.dp.toPx(), 8.dp.toPx())
                            val minFillPx = 6.dp.toPx()
                            val overhangPx = 3.dp.toPx()
                            val limitStrokePx = 1.5.dp.toPx()

                            onDrawBehind {
                                for (i in 0 until count) {
                                    val slotLeft = i * (slotWidth + gapPx)
                                    val left = slotLeft + ((slotWidth - barWidth) / 2f)
                                    val entry = history[i]
                                    val barColor = when {
                                        entry.isOverBudget -> expenseColor
                                        entry.isSelected -> incomeColor
                                        else -> incomeColor.copy(alpha = 0.62f)
                                    }

                                    drawRoundRect(
                                        color = trackColor,
                                        topLeft = Offset(left, 0f),
                                        size = Size(barWidth, size.height),
                                        cornerRadius = radius,
                                    )

                                    val fillHeight = (size.height * spentRatios[i]).coerceAtLeast(
                                        if (hasPositiveSpend[i]) minFillPx else 0f,
                                    )
                                    if (fillHeight > 0f) {
                                        drawRoundRect(
                                            color = barColor,
                                            topLeft = Offset(left, size.height - fillHeight),
                                            size = Size(barWidth, fillHeight),
                                            cornerRadius = radius,
                                        )
                                    }

                                    val limitY = size.height * (1f - limitRatios[i])
                                    drawLine(
                                        color = limitLineColor,
                                        start = Offset(left - overhangPx, limitY),
                                        end = Offset(left + barWidth + overhangPx, limitY),
                                        strokeWidth = limitStrokePx,
                                        cap = StrokeCap.Round,
                                    )
                                }
                            }
                        },
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(barGap),
                ) {
                    history.forEachIndexed { index, entry ->
                        Text(
                            text = labels[index],
                            style = (if (entry.isSelected) {
                                MaterialTheme.typography.labelSmallEmphasized
                            } else {
                                MaterialTheme.typography.labelSmall
                            }).copy(fontFeatureSettings = "tnum"),
                            color = if (entry.isSelected) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            },
                            textAlign = TextAlign.Center,
                            maxLines = 1,
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
            }
        }
    }
}
