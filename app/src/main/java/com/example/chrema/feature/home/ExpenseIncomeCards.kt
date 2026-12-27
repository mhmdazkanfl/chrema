package com.example.chrema.feature.home

import androidx.annotation.DrawableRes
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.chrema.R
import com.example.chrema.ui.theme.ChremaThemeDefaults
import com.example.chrema.ui.theme.ChremaTileShapes

private val RATIO_BAR_HEIGHT = 8.dp
private const val RATIO_EPSILON = 0.002f

@Composable
internal fun CashFlowMetricCard(
    label: String,
    formattedAmount: String,
    supportingText: String,
    isBalanceVisible: Boolean,
    @DrawableRes iconRes: Int,
    badgeContainerColor: Color,
    badgeContentColor: Color,
    shape: Shape,
    accessibilityDescription: String,
    modifier: Modifier = Modifier,
) {
    val spacing = ChremaThemeDefaults.spacing
    val amountStyle = MaterialTheme.typography.titleLargeEmphasized.copy(
        fontFeatureSettings = "tnum",
    )
    val supportingStyle = MaterialTheme.typography.bodySmall.copy(
        fontFeatureSettings = "tnum",
    )

    Surface(
        modifier = modifier.semantics(mergeDescendants = true) {
            contentDescription = accessibilityDescription
        },
        shape = shape,
        color = MaterialTheme.colorScheme.surfaceContainer,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(spacing.cardContentPadding),
            verticalArrangement = Arrangement.spacedBy(spacing.cardContentGap),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(spacing.cardHeaderGap),
            ) {
                Surface(
                    shape = CircleShape,
                    color = badgeContainerColor,
                    modifier = Modifier.size(32.dp),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            painter = painterResource(iconRes),
                            contentDescription = null,
                            tint = badgeContentColor,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }

                Text(
                    text = label,
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }

            Column(verticalArrangement = Arrangement.spacedBy(spacing.listItemTextGap)) {
                SensitiveAmountText(
                    isVisible = isBalanceVisible,
                    formattedAmount = formattedAmount,
                    style = amountStyle,
                    color = MaterialTheme.colorScheme.onSurface,
                    label = "cashFlowMetricAmountVisibility",
                    autoSize = TextAutoSize.StepBased(
                        minFontSize = 12.sp,
                        maxFontSize = 22.sp,
                        stepSize = 0.5.sp,
                    ),
                )

                Text(
                    text = supportingText,
                    style = supportingStyle,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@Composable
internal fun NetCashFlowFooterCard(
    formattedNetFlow: String,
    netFlowSign: Int,
    hasActivity: Boolean,
    expenseRatio: Float,
    isBalanceVisible: Boolean,
    accessibilityDescription: String,
    modifier: Modifier = Modifier,
) {
    val spacing = ChremaThemeDefaults.spacing
    val netValueColor = when {
        !isBalanceVisible -> MaterialTheme.colorScheme.onSurfaceVariant
        netFlowSign > 0 -> ChremaThemeDefaults.extendedColors.income
        netFlowSign < 0 -> ChremaThemeDefaults.extendedColors.expense
        else -> MaterialTheme.colorScheme.onSurfaceVariant
    }

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .semantics(mergeDescendants = true) {
                contentDescription = accessibilityDescription
            },
        shape = ChremaTileShapes.CashFlowNetFooter,
        color = MaterialTheme.colorScheme.surfaceContainer,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(spacing.cardContentPadding),
            verticalArrangement = Arrangement.spacedBy(spacing.cardContentGap),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(spacing.cardContentGap),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = stringResource(R.string.home_net_cash_flow_label),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )

                SensitiveAmountText(
                    isVisible = isBalanceVisible,
                    formattedAmount = formattedNetFlow,
                    style = MaterialTheme.typography.labelLargeEmphasized.copy(
                        fontFeatureSettings = "tnum",
                    ),
                    color = netValueColor,
                    contentAlignment = Alignment.CenterEnd,
                    label = "netCashFlowVisibility",
                )
            }

            CashFlowRatioBar(
                hasActivity = hasActivity,
                expenseRatio = expenseRatio,
                expenseColor = ChremaThemeDefaults.extendedColors.expense,
                incomeColor = ChremaThemeDefaults.extendedColors.income,
                emptyTrackColor = MaterialTheme.colorScheme.surfaceContainerHighest,
            )
        }
    }
}

@Composable
private fun CashFlowRatioBar(
    hasActivity: Boolean,
    expenseRatio: Float,
    expenseColor: Color,
    incomeColor: Color,
    emptyTrackColor: Color,
    modifier: Modifier = Modifier,
) {
    val segmentGap = ChremaThemeDefaults.spacing.connectedCardGap
    val animatedExpenseRatio = animateFloatAsState(
        targetValue = if (hasActivity) expenseRatio else 0f,
        animationSpec = MaterialTheme.motionScheme.defaultSpatialSpec(),
        label = "cashFlowExpenseRatio",
    )

    Spacer(
        modifier = modifier
            .fillMaxWidth()
            .height(RATIO_BAR_HEIGHT)
            .drawWithCache {
                val radius = CornerRadius(size.height / 2f, size.height / 2f)
                val gapPx = segmentGap.toPx()

                onDrawBehind {
                    if (!hasActivity) {
                        drawRoundRect(
                            color = emptyTrackColor,
                            topLeft = Offset.Zero,
                            size = size,
                            cornerRadius = radius,
                        )
                        return@onDrawBehind
                    }

                    val ratio = animatedExpenseRatio.value.coerceIn(0f, 1f)
                    when {
                        (ratio > RATIO_EPSILON) && (ratio < (1f - RATIO_EPSILON)) -> {
                            val usableWidth = (size.width - gapPx).coerceAtLeast(0f)
                            val minSegmentWidth = size.height.coerceAtMost(usableWidth / 2f)
                            val expenseWidth = (usableWidth * ratio).coerceIn(
                                minSegmentWidth,
                                (usableWidth - minSegmentWidth).coerceAtLeast(minSegmentWidth),
                            )
                            val incomeStart = expenseWidth + gapPx
                            val incomeWidth = (size.width - incomeStart).coerceAtLeast(0f)

                            drawRoundRect(
                                color = expenseColor,
                                topLeft = Offset.Zero,
                                size = Size(width = expenseWidth, height = size.height),
                                cornerRadius = radius,
                            )
                            drawRoundRect(
                                color = incomeColor,
                                topLeft = Offset(x = incomeStart, y = 0f),
                                size = Size(width = incomeWidth, height = size.height),
                                cornerRadius = radius,
                            )
                        }
                        ratio >= (1f - RATIO_EPSILON) -> drawRoundRect(
                            color = expenseColor,
                            topLeft = Offset.Zero,
                            size = size,
                            cornerRadius = radius,
                        )
                        else -> drawRoundRect(
                            color = incomeColor,
                            topLeft = Offset.Zero,
                            size = size,
                            cornerRadius = radius,
                        )
                    }
                }
            },
    )
}
