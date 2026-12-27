package com.example.chrema.feature.home

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.ButtonGroup
import androidx.compose.material3.ButtonGroupDefaults
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilledTonalToggleButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.ToggleButtonSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.IntOffset
import com.example.chrema.ui.chart.ChartAxisTick
import com.example.chrema.ui.chart.NO_SCRUB_INDEX
import com.example.chrema.ui.theme.ChremaThemeDefaults

@Immutable
private data class NetWorthAxisTickSnapshot(
    val range: NetWorthRange,
    val ticks: List<ChartAxisTick>,
)

@Composable
internal fun NetWorthAxisTickRow(
    selectedRange: NetWorthRange,
    axisTicks: List<ChartAxisTick>,
    selectedIndexProvider: () -> Int,
    lineColorProvider: () -> Color,
    labelStyle: TextStyle,
    modifier: Modifier = Modifier,
) {
    val motionScheme = MaterialTheme.motionScheme
    val tickSnapshot = remember(selectedRange, axisTicks) {
        NetWorthAxisTickSnapshot(range = selectedRange, ticks = axisTicks)
    }

    AnimatedContent(
        targetState = tickSnapshot,
        contentKey = { it.range },
        transitionSpec = {
            val isExpanding = targetState.range.ordinal > initialState.range.ordinal
            val spatial = motionScheme.fastSpatialSpec<IntOffset>()
            val effects = motionScheme.fastEffectsSpec<Float>()
            val enterOffset: (Int) -> Int = { width -> if (isExpanding) width / 6 else -width / 6 }
            val exitOffset: (Int) -> Int = { width -> if (isExpanding) -width / 6 else width / 6 }
            (slideInHorizontally(animationSpec = spatial, initialOffsetX = enterOffset) +
                fadeIn(animationSpec = effects))
                .togetherWith(
                    slideOutHorizontally(animationSpec = spatial, targetOffsetX = exitOffset) +
                        fadeOut(animationSpec = effects),
                )
                .using(SizeTransform(clip = true))
        },
        label = "netWorthAxisTicks",
        modifier = modifier,
    ) { snapshot ->
        val activeIndex = if (snapshot.range == selectedRange) {
            selectedIndexProvider()
        } else {
            NO_SCRUB_INDEX
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            snapshot.ticks.forEach { (index, label) ->
                Text(
                    text = label,
                    style = labelStyle,
                    color = if (index == activeIndex) {
                        lineColorProvider()
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    },
                    maxLines = 1,
                )
            }
        }
    }
}

@Composable
internal fun NetWorthRangeSelector(
    selectedRange: NetWorthRange,
    onSelectRange: (NetWorthRange) -> Unit,
    modifier: Modifier = Modifier,
) {
    val spacing = ChremaThemeDefaults.spacing
    val hapticFeedback = LocalHapticFeedback.current
    val ranges = NetWorthRange.entries
    val rangeLabels = ranges.map { stringResource(it.labelRes) }
    val rangeDescriptions = ranges.map { stringResource(it.contentDescriptionRes) }
    val labelStyle = MaterialTheme.typography.labelMediumEmphasized.copy(
        fontFeatureSettings = "tnum",
    )

    ButtonGroup(
        overflowIndicator = { menuState ->
            ButtonGroupDefaults.OverflowIndicator(menuState = menuState)
        },
        horizontalArrangement = Arrangement.spacedBy(ButtonGroupDefaults.ConnectedSpaceBetween),
        modifier = modifier
            .fillMaxWidth()
            .selectableGroup(),
    ) {
        ranges.forEachIndexed { index, range ->
            val checked = range == selectedRange
            val label = rangeLabels[index]
            val description = rangeDescriptions[index]
            customItem(
                buttonGroupContent = {
                    val interactionSource = remember { MutableInteractionSource() }
                    val shapes = when (index) {
                        0 -> ButtonGroupDefaults.connectedLeadingButtonShapes()
                        ranges.lastIndex -> ButtonGroupDefaults.connectedTrailingButtonShapes()
                        else -> ButtonGroupDefaults.connectedMiddleButtonShapes()
                    }
                    FilledTonalToggleButton(
                        checked = checked,
                        onCheckedChange = { isChecked ->
                            if (isChecked && (range != selectedRange)) {
                                hapticFeedback.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onSelectRange(range)
                            }
                        },
                        buttonSize = ToggleButtonSize.ExtraSmall,
                        shapes = shapes,
                        contentPadding = PaddingValues(
                            horizontal = spacing.xs,
                            vertical = spacing.pillVertical,
                        ),
                        interactionSource = interactionSource,
                        modifier = Modifier
                            .weight(1f)
                            .animateWidth(
                                interactionSource = interactionSource,
                                compressionLimit = spacing.xxs,
                            )
                            .semantics {
                                role = Role.RadioButton
                                contentDescription = description
                            },
                    ) {
                        Text(
                            text = label,
                            style = labelStyle,
                            maxLines = 1,
                            softWrap = false,
                        )
                    }
                },
                menuContent = { state ->
                    DropdownMenuItem(
                        text = { Text(text = label) },
                        onClick = {
                            if (range != selectedRange) {
                                hapticFeedback.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onSelectRange(range)
                            }
                            state.dismiss()
                        },
                    )
                },
            )
        }
    }
}
