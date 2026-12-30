package com.example.chrema.feature.recurring.form

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.clearText
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import com.example.chrema.R
import com.example.chrema.core.format.CurrencyInputFormatters
import com.example.chrema.core.format.formatCurrency
import com.example.chrema.core.format.parseCurrencyInput
import com.example.chrema.data.local.entity.RecurringFrequencyUnit
import com.example.chrema.data.local.entity.RecurringKind
import com.example.chrema.data.repository.annualEquivalent
import com.example.chrema.data.repository.monthlyEquivalent
import com.example.chrema.feature.recurring.components.iconRes
import com.example.chrema.feature.recurring.components.recurringKindPalette
import com.example.chrema.feature.recurring.components.singleLabelRes
import com.example.chrema.ui.theme.ChremaThemeDefaults
import java.math.BigDecimal
import java.util.Locale

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
internal fun RecurringComposerHeroCard(
    kind: RecurringKind,
    isVariableAmount: Boolean,
    frequencyUnit: RecurringFrequencyUnit,
    intervalCount: Int,
    amountState: TextFieldState,
    currencyFormatters: CurrencyInputFormatters,
    hasAmountError: Boolean,
    locale: Locale,
    onSelectKind: (RecurringKind) -> Unit,
    onVariableAmountChanged: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    val spacing = ChremaThemeDefaults.spacing
    val colorScheme = MaterialTheme.colorScheme
    val motionScheme = MaterialTheme.motionScheme
    val haptic = LocalHapticFeedback.current
    val isDark = colorScheme.surface.luminance() < 0.5f
    val palette = recurringKindPalette(kind)

    var isAmountFocused by remember { mutableStateOf(false) }

    val baseSurface = colorScheme.surfaceContainerLow
    val targetCardColor = when {
        hasAmountError -> lerp(baseSurface, colorScheme.errorContainer, 0.35f)
        isDark -> lerp(colorScheme.surfaceContainerLow, palette.container, 0.14f)
        else -> lerp(colorScheme.surfaceContainerLow, palette.container, 0.22f)
    }
    val cardColor by animateColorAsState(
        targetValue = targetCardColor,
        animationSpec = motionScheme.defaultEffectsSpec(),
        label = "composerCardBg",
    )

    val targetBorderColor = when {
        hasAmountError -> colorScheme.error
        isAmountFocused -> palette.accent
        else -> colorScheme.outlineVariant.copy(alpha = 0.4f)
    }
    val borderColor by animateColorAsState(
        targetValue = targetBorderColor,
        animationSpec = motionScheme.fastEffectsSpec(),
        label = "composerCardBorder",
    )
    val accentColor by animateColorAsState(
        targetValue = palette.accent,
        animationSpec = motionScheme.defaultEffectsSpec(),
        label = "composerAccent",
    )

    val rawAmount = amountState.text.toString()
    val parsedAmount = parseCurrencyInput(rawAmount)?.takeIf { it > BigDecimal.ZERO }
    val isMonthlySingle = (frequencyUnit == RecurringFrequencyUnit.MONTH) && (intervalCount == 1)
    val rateHint = parsedAmount?.let { amount ->
        if (isMonthlySingle) {
            val annual = annualEquivalent(amount, frequencyUnit, intervalCount)
            stringResource(R.string.recurring_form_rate_yearly, formatCurrency(annual, locale))
        } else {
            val monthly = monthlyEquivalent(amount, frequencyUnit, intervalCount)
            stringResource(R.string.recurring_form_rate_monthly, formatCurrency(monthly, locale))
        }
    }

    val amountLength = rawAmount.length
    val baseAmountStyle = when {
        amountLength <= 8 -> MaterialTheme.typography.displaySmallEmphasized
        amountLength <= 12 -> MaterialTheme.typography.headlineMediumEmphasized
        amountLength <= 16 -> MaterialTheme.typography.headlineSmallEmphasized
        else -> MaterialTheme.typography.titleLargeEmphasized
    }
    val resolvedAmountStyle = baseAmountStyle.copy(
        fontFeatureSettings = "tnum",
        color = if (hasAmountError) colorScheme.error else colorScheme.onSurface,
    )
    val symbolColor by animateColorAsState(
        targetValue = when {
            hasAmountError -> colorScheme.error
            parsedAmount != null -> palette.accent
            else -> colorScheme.onSurfaceVariant
        },
        animationSpec = motionScheme.fastEffectsSpec(),
        label = "composerCurrencySymbol",
    )

    val hasRawAmount = rawAmount.isNotEmpty()
    val clearScale by animateFloatAsState(
        targetValue = if (hasRawAmount) 1f else 0.7f,
        animationSpec = motionScheme.fastSpatialSpec(),
        label = "composerClearScale",
    )
    val clearAlpha by animateFloatAsState(
        targetValue = if (hasRawAmount) 1f else 0f,
        animationSpec = motionScheme.fastEffectsSpec(),
        label = "composerClearAlpha",
    )

    val spec = currencyFormatters.spec
    val symbol = spec.currencySymbol
    val isPrefix = spec.isPrefixCurrency
    val spatialSpec = motionScheme.defaultSpatialSpec<IntSize>()
    val fadeSpec = motionScheme.fastEffectsSpec<Float>()

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.extraLarge,
        color = cardColor,
        border = BorderStroke(
            width = if (isAmountFocused || hasAmountError) 1.5.dp else 1.dp,
            color = borderColor,
        ),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(
                    horizontal = spacing.heroCardPadding,
                    vertical = spacing.lg,
                ),
            verticalArrangement = Arrangement.spacedBy(spacing.md),
        ) {
            // Top control bar inside the hero card: Kind badge/toggle + Fixed/Estimate toggle
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                AnimatedContent(
                    targetState = kind.isOutflow,
                    transitionSpec = {
                        (fadeIn(fadeSpec) + scaleIn(
                            initialScale = 0.94f,
                            animationSpec = motionScheme.fastSpatialSpec(),
                        )) togetherWith (fadeOut(fadeSpec) + scaleOut(
                            targetScale = 0.94f,
                            animationSpec = motionScheme.fastSpatialSpec(),
                        )) using SizeTransform(clip = false)
                    },
                    label = "composerKindHeader",
                ) { isOutflow ->
                    if (isOutflow) {
                        ExpenseKindCapsuleSwitch(
                            selectedKind = kind,
                            isDark = isDark,
                            onSelectKind = { target ->
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onSelectKind(target)
                            },
                        )
                    } else {
                        Surface(
                            shape = CircleShape,
                            color = palette.container,
                        ) {
                            Row(
                                modifier = Modifier.padding(
                                    horizontal = spacing.md,
                                    vertical = spacing.xs + spacing.xxs,
                                ),
                                horizontalArrangement = Arrangement.spacedBy(spacing.xs),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Icon(
                                    painter = painterResource(kind.iconRes()),
                                    contentDescription = null,
                                    tint = palette.onContainer,
                                    modifier = Modifier.size(15.dp),
                                )
                                Text(
                                    text = stringResource(kind.singleLabelRes()),
                                    style = MaterialTheme.typography.labelMediumEmphasized,
                                    color = palette.onContainer,
                                )
                            }
                        }
                    }
                }

                // Compact Fixed / Estimate morphing pill
                val modeBg by animateColorAsState(
                    targetValue = if (isVariableAmount) {
                        palette.container
                    } else if (isDark) {
                        colorScheme.surfaceContainerHigh
                    } else {
                        colorScheme.surface.copy(alpha = 0.85f)
                    },
                    animationSpec = motionScheme.fastEffectsSpec(),
                    label = "composerVariablePillBg",
                )
                val modeFg by animateColorAsState(
                    targetValue = if (isVariableAmount) {
                        palette.onContainer
                    } else {
                        colorScheme.onSurfaceVariant
                    },
                    animationSpec = motionScheme.fastEffectsSpec(),
                    label = "composerVariablePillFg",
                )

                Box(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(modeBg)
                        .clickable(role = Role.Switch) {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onVariableAmountChanged(!isVariableAmount)
                        }
                        .padding(
                            horizontal = spacing.md,
                            vertical = spacing.xs + spacing.xxs,
                        ),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = stringResource(
                            if (isVariableAmount) {
                                R.string.recurring_form_mode_variable
                            } else {
                                R.string.recurring_form_mode_fixed
                            },
                        ),
                        style = MaterialTheme.typography.labelSmallEmphasized,
                        color = modeFg,
                        maxLines = 1,
                    )
                }
            }

            // Borderless Display Amount input
            val clearLabel = stringResource(R.string.recurring_form_clear_amount)
            BasicTextField(
                state = amountState,
                inputTransformation = currencyFormatters.inputTransformation,
                outputTransformation = currencyFormatters.outputTransformation,
                textStyle = resolvedAmountStyle,
                cursorBrush = SolidColor(accentColor),
                lineLimits = TextFieldLineLimits.SingleLine,
                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.Decimal,
                    imeAction = ImeAction.Next,
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .onFocusChanged { isAmountFocused = it.isFocused },
                decorator = { innerTextField ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(spacing.xs),
                    ) {
                        if (symbol.isNotEmpty() && isPrefix) {
                            Text(
                                text = symbol,
                                style = resolvedAmountStyle,
                                color = symbolColor,
                            )
                        }
                        Box(
                            modifier = Modifier.weight(1f),
                            contentAlignment = Alignment.CenterStart,
                        ) {
                            if (!hasRawAmount) {
                                Text(
                                    text = currencyFormatters.zeroPlaceholder,
                                    style = resolvedAmountStyle,
                                    color = colorScheme.onSurfaceVariant.copy(alpha = 0.42f),
                                )
                            }
                            innerTextField()
                        }
                        if (symbol.isNotEmpty() && !isPrefix) {
                            Text(
                                text = symbol,
                                style = resolvedAmountStyle,
                                color = symbolColor,
                            )
                        }
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(32.dp)
                                .graphicsLayer {
                                    scaleX = clearScale
                                    scaleY = clearScale
                                    alpha = clearAlpha
                                }
                                .clip(CircleShape)
                                .background(colorScheme.surfaceContainerHighest.copy(alpha = 0.85f))
                                .clickable(enabled = hasRawAmount) {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    amountState.clearText()
                                }
                                .semantics {
                                    role = Role.Button
                                    contentDescription = clearLabel
                                },
                        ) {
                            Icon(
                                painter = painterResource(R.drawable.ic_close),
                                contentDescription = null,
                                tint = colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(16.dp),
                            )
                        }
                    }
                },
            )

            // Live rate impact OR amount error
            AnimatedVisibility(
                visible = hasAmountError || (rateHint != null) || isVariableAmount,
                enter = fadeIn(fadeSpec) + expandVertically(spatialSpec),
                exit = fadeOut(fadeSpec) + shrinkVertically(spatialSpec),
            ) {
                if (hasAmountError) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(spacing.xs),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            painter = painterResource(R.drawable.ic_warning),
                            contentDescription = null,
                            tint = colorScheme.error,
                            modifier = Modifier.size(15.dp),
                        )
                        Text(
                            text = stringResource(R.string.recurring_form_amount_error),
                            style = MaterialTheme.typography.labelMediumEmphasized,
                            color = colorScheme.error,
                        )
                    }
                } else {
                    val subtitle = buildString {
                        if (rateHint != null) append(rateHint)
                        if (isVariableAmount) {
                            if (isNotEmpty()) append(" · ")
                            append(stringResource(R.string.recurring_form_variable_hint_short))
                        }
                    }
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.labelMediumEmphasized.copy(
                            fontFeatureSettings = "tnum",
                        ),
                        color = palette.accent,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}

@Composable
private fun ExpenseKindCapsuleSwitch(
    selectedKind: RecurringKind,
    isDark: Boolean,
    onSelectKind: (RecurringKind) -> Unit,
) {
    val spacing = ChremaThemeDefaults.spacing
    val colorScheme = MaterialTheme.colorScheme
    val motionScheme = MaterialTheme.motionScheme
    val options = listOf(RecurringKind.BILL, RecurringKind.SUBSCRIPTION)

    Surface(
        shape = CircleShape,
        color = if (isDark) {
            colorScheme.surfaceContainerHigh
        } else {
            colorScheme.surface.copy(alpha = 0.78f)
        },
    ) {
        Row(
            modifier = Modifier
                .padding(3.dp)
                .selectableGroup(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            options.forEach { kind ->
                val isSelected = selectedKind == kind
                val palette = recurringKindPalette(kind)
                val pillBg by animateColorAsState(
                    targetValue = if (isSelected) palette.container else Color.Transparent,
                    animationSpec = motionScheme.fastEffectsSpec(),
                    label = "miniKindPillBg_${kind.name}",
                )
                val pillFg by animateColorAsState(
                    targetValue = if (isSelected) palette.onContainer else colorScheme.onSurfaceVariant,
                    animationSpec = motionScheme.fastEffectsSpec(),
                    label = "miniKindPillFg_${kind.name}",
                )
                Row(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(pillBg)
                        .clickable(role = Role.RadioButton) { onSelectKind(kind) }
                        .padding(
                            horizontal = spacing.sm + spacing.xxs,
                            vertical = spacing.xs + spacing.xxs,
                        ),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(spacing.xs),
                ) {
                    CompositionLocalProvider(LocalContentColor provides pillFg) {
                        Icon(
                            painter = painterResource(kind.iconRes()),
                            contentDescription = null,
                            modifier = Modifier.size(14.dp),
                        )
                        Text(
                            text = stringResource(kind.singleLabelRes()),
                            style = if (isSelected) {
                                MaterialTheme.typography.labelSmallEmphasized
                            } else {
                                MaterialTheme.typography.labelSmall
                            },
                            maxLines = 1,
                        )
                    }
                }
            }
        }
    }
}
