package com.example.chrema.feature.home

import androidx.annotation.DrawableRes
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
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
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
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
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.chrema.R
import com.example.chrema.ui.theme.ChremaThemeDefaults
import com.example.chrema.ui.theme.ChremaTileShapes
import java.math.BigDecimal

private val RATIO_BAR_HEIGHT = 8.dp
private const val RATIO_EPSILON = 0.002f
private const val HIDDEN_AMOUNT_KEY = "__hidden__"

@Immutable
private data class CashFlowAmountDisplayState(
    val isVisible: Boolean,
    val amount: BigDecimal,
    val formattedAmount: String,
)

@Immutable
private data class CashFlowSupportingDisplayState(
    val shareRatio: Float,
    val text: String,
)

@Composable
internal fun CashFlowMetricCard(
    label: String,
    amount: BigDecimal,
    formattedAmount: String,
    shareRatio: Float,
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
    val motionScheme = MaterialTheme.motionScheme
    val amountStyle = MaterialTheme.typography.titleLargeEmphasized.copy(
        fontFeatureSettings = "tnum",
    )
    val supportingStyle = MaterialTheme.typography.bodySmall.copy(
        fontFeatureSettings = "tnum",
    )
    val supportingState = remember(shareRatio, supportingText) {
        CashFlowSupportingDisplayState(
            shareRatio = shareRatio,
            text = supportingText,
        )
    }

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
                AnimatedCashFlowAmountText(
                    isVisible = isBalanceVisible,
                    amount = amount,
                    formattedAmount = formattedAmount,
                    style = amountStyle,
                    color = MaterialTheme.colorScheme.onSurface,
                    label = "cashFlowMetricAmount",
                    autoSize = TextAutoSize.StepBased(
                        minFontSize = 12.sp,
                        maxFontSize = 22.sp,
                        stepSize = 0.5.sp,
                    ),
                    modifier = Modifier.fillMaxWidth(),
                )

                AnimatedContent(
                    targetState = supportingState,
                    contentKey = { it.text },
                    transitionSpec = {
                        val isIncreasing = targetState.shareRatio >= initialState.shareRatio
                        val spatial = motionScheme.fastSpatialSpec<IntOffset>()
                        val effects = motionScheme.fastEffectsSpec<Float>()
                        val enterOffset: (Int) -> Int = { height ->
                            if (isIncreasing) height / 2 else -height / 2
                        }
                        val exitOffset: (Int) -> Int = { height ->
                            if (isIncreasing) -height / 2 else height / 2
                        }
                        (slideInVertically(animationSpec = spatial, initialOffsetY = enterOffset) +
                            fadeIn(animationSpec = effects))
                            .togetherWith(
                                slideOutVertically(animationSpec = spatial, targetOffsetY = exitOffset) +
                                    fadeOut(animationSpec = effects),
                            )
                            .using(SizeTransform(clip = true))
                    },
                    contentAlignment = Alignment.CenterStart,
                    label = "cashFlowMetricSupportingText",
                    modifier = Modifier.fillMaxWidth(),
                ) { state ->
                    Text(
                        text = state.text,
                        style = supportingStyle,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}

@Composable
internal fun NetCashFlowFooterCard(
    netFlow: BigDecimal,
    formattedNetFlow: String,
    netFlowSign: Int,
    hasActivity: Boolean,
    expenseRatio: Float,
    isBalanceVisible: Boolean,
    accessibilityDescription: String,
    modifier: Modifier = Modifier,
) {
    val spacing = ChremaThemeDefaults.spacing
    val motionScheme = MaterialTheme.motionScheme
    val targetNetValueColor = when {
        !isBalanceVisible -> MaterialTheme.colorScheme.onSurfaceVariant
        netFlowSign > 0 -> ChremaThemeDefaults.extendedColors.income
        netFlowSign < 0 -> ChremaThemeDefaults.extendedColors.expense
        else -> MaterialTheme.colorScheme.onSurfaceVariant
    }
    val animatedNetValueColor = animateColorAsState(
        targetValue = targetNetValueColor,
        animationSpec = motionScheme.defaultEffectsSpec(),
        label = "netCashFlowValueColor",
    )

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

                AnimatedCashFlowAmountText(
                    isVisible = isBalanceVisible,
                    amount = netFlow,
                    formattedAmount = formattedNetFlow,
                    style = MaterialTheme.typography.labelLargeEmphasized.copy(
                        fontFeatureSettings = "tnum",
                    ),
                    color = animatedNetValueColor.value,
                    contentAlignment = Alignment.CenterEnd,
                    label = "netCashFlowAmount",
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
private fun AnimatedCashFlowAmountText(
    isVisible: Boolean,
    amount: BigDecimal,
    formattedAmount: String,
    style: TextStyle,
    color: Color,
    label: String,
    modifier: Modifier = Modifier,
    contentAlignment: Alignment = Alignment.CenterStart,
    autoSize: TextAutoSize? = null,
) {
    val hiddenText = stringResource(R.string.home_balance_hidden)
    val motionScheme = MaterialTheme.motionScheme
    val displayState = remember(isVisible, amount, formattedAmount) {
        CashFlowAmountDisplayState(
            isVisible = isVisible,
            amount = amount,
            formattedAmount = formattedAmount,
        )
    }

    AnimatedContent(
        targetState = displayState,
        contentKey = { state -> if (state.isVisible) state.formattedAmount else HIDDEN_AMOUNT_KEY },
        transitionSpec = {
            val effects = motionScheme.fastEffectsSpec<Float>()
            if (initialState.isVisible != targetState.isVisible) {
                fadeIn(animationSpec = effects)
                    .togetherWith(fadeOut(animationSpec = effects))
                    .using(SizeTransform(clip = false))
            } else {
                val isIncreasing = targetState.amount >= initialState.amount
                val spatial = motionScheme.defaultSpatialSpec<IntOffset>()
                val enterOffset: (Int) -> Int = { height ->
                    if (isIncreasing) height / 2 else -height / 2
                }
                val exitOffset: (Int) -> Int = { height ->
                    if (isIncreasing) -height / 2 else height / 2
                }
                (slideInVertically(animationSpec = spatial, initialOffsetY = enterOffset) +
                    fadeIn(animationSpec = effects))
                    .togetherWith(
                        slideOutVertically(animationSpec = spatial, targetOffsetY = exitOffset) +
                            fadeOut(animationSpec = effects),
                    )
                    .using(
                        SizeTransform(
                            clip = true,
                            sizeAnimationSpec = { _, _ -> motionScheme.defaultSpatialSpec() },
                        ),
                    )
            }
        },
        contentAlignment = contentAlignment,
        label = label,
        modifier = modifier,
    ) { state ->
        Text(
            text = if (state.isVisible) state.formattedAmount else hiddenText,
            style = style,
            color = if (state.isVisible) color else MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis,
            autoSize = autoSize,
        )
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
    val motionScheme = MaterialTheme.motionScheme
    val ratioSpatialSpec = remember(motionScheme) { motionScheme.defaultSpatialSpec<Float>() }
    val activityAlpha = animateFloatAsState(
        targetValue = if (hasActivity) 1f else 0f,
        animationSpec = motionScheme.defaultEffectsSpec(),
        label = "cashFlowRatioActivityAlpha",
    )
    val ratioAnimatable = remember {
        Animatable(initialValue = if (hasActivity) expenseRatio.coerceIn(0f, 1f) else 0.5f)
    }
    var wasActive by remember { mutableStateOf(hasActivity) }

    LaunchedEffect(hasActivity, expenseRatio) {
        val previouslyActive = wasActive
        wasActive = hasActivity
        if (hasActivity) {
            val targetRatio = expenseRatio.coerceIn(0f, 1f)
            if (!previouslyActive && (activityAlpha.value <= RATIO_EPSILON)) {
                ratioAnimatable.snapTo(targetRatio)
            } else {
                ratioAnimatable.animateTo(
                    targetValue = targetRatio,
                    animationSpec = ratioSpatialSpec,
                )
            }
        }
    }

    Spacer(
        modifier = modifier
            .fillMaxWidth()
            .height(RATIO_BAR_HEIGHT)
            .drawWithCache {
                val radius = CornerRadius(size.height / 2f, size.height / 2f)
                val gapPx = segmentGap.toPx()

                onDrawBehind {
                    val alpha = activityAlpha.value.coerceIn(0f, 1f)
                    if (alpha < 1f) {
                        drawRoundRect(
                            color = emptyTrackColor,
                            topLeft = Offset.Zero,
                            size = size,
                            cornerRadius = radius,
                        )
                    }
                    if (alpha <= RATIO_EPSILON) {
                        return@onDrawBehind
                    }

                    val ratio = ratioAnimatable.value.coerceIn(0f, 1f)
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
                                alpha = alpha,
                            )
                            drawRoundRect(
                                color = incomeColor,
                                topLeft = Offset(x = incomeStart, y = 0f),
                                size = Size(width = incomeWidth, height = size.height),
                                cornerRadius = radius,
                                alpha = alpha,
                            )
                        }
                        ratio >= (1f - RATIO_EPSILON) -> drawRoundRect(
                            color = expenseColor,
                            topLeft = Offset.Zero,
                            size = size,
                            cornerRadius = radius,
                            alpha = alpha,
                        )
                        else -> drawRoundRect(
                            color = incomeColor,
                            topLeft = Offset.Zero,
                            size = size,
                            cornerRadius = radius,
                            alpha = alpha,
                        )
                    }
                }
            },
    )
}
