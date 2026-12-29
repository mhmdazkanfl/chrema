package com.example.chrema.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ButtonGroup
import androidx.compose.material3.ButtonGroupDefaults
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ShapeDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.example.chrema.R
import com.example.chrema.ui.theme.ChremaThemeDefaults
import java.time.YearMonth

@Composable
fun ChremaPeriodPickerBar(
    periodLabel: String,
    periodContentDescription: String,
    previousLabel: String,
    nextLabel: String,
    showSteppers: Boolean,
    onPrevious: () -> Unit,
    onNext: () -> Unit,
    onOpenPicker: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val spacing = ChremaThemeDefaults.spacing
    val hapticFeedback = LocalHapticFeedback.current
    val buttonColors = ButtonDefaults.filledTonalButtonColors(
        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
        contentColor = MaterialTheme.colorScheme.onSurface,
    )

    Box(
        modifier = modifier.fillMaxWidth(),
        contentAlignment = Alignment.Center,
    ) {
        ButtonGroup(
            overflowIndicator = { menuState ->
                ButtonGroupDefaults.OverflowIndicator(menuState = menuState)
            },
            horizontalArrangement = Arrangement.spacedBy(ButtonGroupDefaults.ConnectedSpaceBetween),
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.widthIn(max = 420.dp),
        ) {
            if (showSteppers) {
                customItem(
                    buttonGroupContent = {
                        val interactionSource = remember { MutableInteractionSource() }
                        FilledTonalButton(
                            onClick = {
                                hapticFeedback.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onPrevious()
                            },
                            shapes = ButtonDefaults.shapes(
                                shape = ButtonGroupDefaults.connectedLeadingButtonShape,
                                pressedShape = ButtonGroupDefaults.connectedLeadingButtonPressShape,
                            ),
                            colors = buttonColors,
                            contentPadding = PaddingValues(horizontal = spacing.md, vertical = spacing.sm),
                            interactionSource = interactionSource,
                            modifier = Modifier.animateWidth(
                                interactionSource = interactionSource,
                                compressionLimit = spacing.xs,
                            ),
                        ) {
                            Icon(
                                painter = painterResource(R.drawable.ic_chevron_left),
                                contentDescription = previousLabel,
                                modifier = Modifier.size(20.dp),
                            )
                        }
                    },
                    menuContent = { state ->
                        DropdownMenuItem(
                            text = { Text(text = previousLabel) },
                            onClick = {
                                onPrevious()
                                state.dismiss()
                            },
                        )
                    },
                )
            }

            customItem(
                buttonGroupContent = {
                    val interactionSource = remember { MutableInteractionSource() }
                    FilledTonalButton(
                        onClick = {
                            hapticFeedback.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onOpenPicker()
                        },
                        shapes = if (showSteppers) {
                            ButtonDefaults.shapes(
                                shape = ShapeDefaults.Small,
                                pressedShape = ButtonGroupDefaults.connectedMiddleButtonPressShape,
                            )
                        } else {
                            ButtonDefaults.shapes()
                        },
                        colors = buttonColors,
                        contentPadding = PaddingValues(
                            horizontal = spacing.buttonHorizontal,
                            vertical = spacing.none,
                        ),
                        interactionSource = interactionSource,
                        modifier = Modifier
                            .weight(1f)
                            .widthIn(max = 312.dp)
                            .animateWidth(
                                interactionSource = interactionSource,
                                compressionLimit = spacing.sm,
                            )
                            .semantics { contentDescription = periodContentDescription },
                    ) {
                        Icon(
                            painter = painterResource(R.drawable.ic_calendar_today),
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(16.dp),
                        )
                        Spacer(modifier = Modifier.width(spacing.inlineGap))
                        Text(
                            text = periodLabel,
                            style = MaterialTheme.typography.titleSmallEmphasized,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Spacer(modifier = Modifier.width(spacing.microGap))
                        Icon(
                            painter = painterResource(R.drawable.ic_keyboard_arrow_down),
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                },
                menuContent = { state ->
                    DropdownMenuItem(
                        text = { Text(text = periodLabel) },
                        onClick = {
                            onOpenPicker()
                            state.dismiss()
                        },
                    )
                },
            )

            if (showSteppers) {
                customItem(
                    buttonGroupContent = {
                        val interactionSource = remember { MutableInteractionSource() }
                        FilledTonalButton(
                            onClick = {
                                hapticFeedback.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onNext()
                            },
                            shapes = ButtonDefaults.shapes(
                                shape = ButtonGroupDefaults.connectedTrailingButtonShape,
                                pressedShape = ButtonGroupDefaults.connectedTrailingButtonPressShape,
                            ),
                            colors = buttonColors,
                            contentPadding = PaddingValues(horizontal = spacing.md, vertical = spacing.sm),
                            interactionSource = interactionSource,
                            modifier = Modifier.animateWidth(
                                interactionSource = interactionSource,
                                compressionLimit = spacing.xs,
                            ),
                        ) {
                            Icon(
                                painter = painterResource(R.drawable.ic_chevron_right),
                                contentDescription = nextLabel,
                                modifier = Modifier.size(20.dp),
                            )
                        }
                    },
                    menuContent = { state ->
                        DropdownMenuItem(
                            text = { Text(text = nextLabel) },
                            onClick = {
                                onNext()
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
fun ChremaMonthStepperHeader(
    selectedMonth: YearMonth,
    monthLabelProvider: (YearMonth) -> String,
    relativeLabelProvider: @Composable (YearMonth) -> String,
    isCurrentMonth: (YearMonth) -> Boolean,
    previousLabel: String,
    nextLabel: String,
    onPreviousMonth: () -> Unit,
    onNextMonth: () -> Unit,
    modifier: Modifier = Modifier,
) {
    ChremaPeriodStepperHeader(
        selectedPeriod = selectedMonth,
        periodLabelProvider = monthLabelProvider,
        relativeLabelProvider = relativeLabelProvider,
        isCurrentPeriod = isCurrentMonth,
        previousLabel = previousLabel,
        nextLabel = nextLabel,
        onPrevious = onPreviousMonth,
        onNext = onNextMonth,
        modifier = modifier,
    )
}

@Composable
fun <T : Comparable<T>> ChremaPeriodStepperHeader(
    selectedPeriod: T,
    periodLabelProvider: (T) -> String,
    relativeLabelProvider: @Composable (T) -> String,
    isCurrentPeriod: (T) -> Boolean,
    previousLabel: String,
    nextLabel: String,
    onPrevious: () -> Unit,
    onNext: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val spacing = ChremaThemeDefaults.spacing
    val hapticFeedback = LocalHapticFeedback.current
    val motionScheme = MaterialTheme.motionScheme
    val buttonColors = ButtonDefaults.filledTonalButtonColors(
        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
        contentColor = MaterialTheme.colorScheme.onSurface,
    )

    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(spacing.md),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        AnimatedContent(
            targetState = selectedPeriod,
            transitionSpec = {
                val isForward = targetState > initialState
                val spatial = motionScheme.fastSpatialSpec<IntOffset>()
                val effects = motionScheme.fastEffectsSpec<Float>()
                val enterOffset: (Int) -> Int = { width -> if (isForward) width / 4 else -width / 4 }
                val exitOffset: (Int) -> Int = { width -> if (isForward) -width / 4 else width / 4 }
                (slideInHorizontally(animationSpec = spatial, initialOffsetX = enterOffset) +
                    fadeIn(animationSpec = effects))
                    .togetherWith(
                        slideOutHorizontally(animationSpec = spatial, targetOffsetX = exitOffset) +
                            fadeOut(animationSpec = effects),
                    )
                    .using(SizeTransform(clip = false))
            },
            label = "periodStepperDisplay",
            modifier = Modifier
                .weight(1f)
                .padding(start = spacing.sectionHeaderInset),
        ) { period ->
            val isCurrent = isCurrentPeriod(period)
            Column(
                modifier = Modifier.semantics(mergeDescendants = true) {},
                verticalArrangement = Arrangement.spacedBy(spacing.xxs),
            ) {
                Text(
                    text = periodLabelProvider(period),
                    style = MaterialTheme.typography.titleLargeEmphasized,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(spacing.compactGap),
                ) {
                    if (isCurrent) {
                        Spacer(
                            modifier = Modifier
                                .size(6.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.primary),
                        )
                    }
                    Text(
                        text = relativeLabelProvider(period),
                        style = if (isCurrent) {
                            MaterialTheme.typography.labelMediumEmphasized
                        } else {
                            MaterialTheme.typography.labelMedium.copy(
                                fontFeatureSettings = "tnum",
                            )
                        },
                        color = if (isCurrent) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }

        ButtonGroup(
            overflowIndicator = { menuState ->
                ButtonGroupDefaults.OverflowIndicator(menuState = menuState)
            },
            horizontalArrangement = Arrangement.spacedBy(ButtonGroupDefaults.ConnectedSpaceBetween),
        ) {
            customItem(
                buttonGroupContent = {
                    val interactionSource = remember { MutableInteractionSource() }
                    FilledTonalButton(
                        onClick = {
                            hapticFeedback.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onPrevious()
                        },
                        shapes = ButtonDefaults.shapes(
                            shape = ButtonGroupDefaults.connectedLeadingButtonShape,
                            pressedShape = ButtonGroupDefaults.connectedLeadingButtonPressShape,
                        ),
                        colors = buttonColors,
                        contentPadding = PaddingValues(horizontal = spacing.md, vertical = spacing.sm),
                        interactionSource = interactionSource,
                        modifier = Modifier.animateWidth(
                            interactionSource = interactionSource,
                            compressionLimit = spacing.xs,
                        ),
                    ) {
                        Icon(
                            painter = painterResource(R.drawable.ic_chevron_left),
                            contentDescription = previousLabel,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                },
                menuContent = { state ->
                    DropdownMenuItem(
                        text = { Text(text = previousLabel) },
                        onClick = {
                            onPrevious()
                            state.dismiss()
                        },
                    )
                },
            )

            customItem(
                buttonGroupContent = {
                    val interactionSource = remember { MutableInteractionSource() }
                    FilledTonalButton(
                        onClick = {
                            hapticFeedback.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onNext()
                        },
                        shapes = ButtonDefaults.shapes(
                            shape = ButtonGroupDefaults.connectedTrailingButtonShape,
                            pressedShape = ButtonGroupDefaults.connectedTrailingButtonPressShape,
                        ),
                        colors = buttonColors,
                        contentPadding = PaddingValues(horizontal = spacing.md, vertical = spacing.sm),
                        interactionSource = interactionSource,
                        modifier = Modifier.animateWidth(
                            interactionSource = interactionSource,
                            compressionLimit = spacing.xs,
                        ),
                    ) {
                        Icon(
                            painter = painterResource(R.drawable.ic_chevron_right),
                            contentDescription = nextLabel,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                },
                menuContent = { state ->
                    DropdownMenuItem(
                        text = { Text(text = nextLabel) },
                        onClick = {
                            onNext()
                            state.dismiss()
                        },
                    )
                },
            )
        }
    }
}
