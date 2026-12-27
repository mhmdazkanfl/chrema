package com.example.chrema.feature.home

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
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import com.example.chrema.ui.chart.ChartAxisTick
import com.example.chrema.ui.theme.ChremaThemeDefaults

@Composable
internal fun NetWorthAxisTickRow(
    axisTicks: List<ChartAxisTick>,
    selectedIndexProvider: () -> Int,
    lineColorProvider: () -> Color,
    labelStyle: TextStyle,
    modifier: Modifier = Modifier,
) {
    val activeIndex = selectedIndexProvider()
    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        axisTicks.forEach { (index, label) ->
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

@Composable
internal fun NetWorthRangeSelector(
    selectedRange: NetWorthRange,
    onSelectRange: (NetWorthRange) -> Unit,
    modifier: Modifier = Modifier,
) {
    val spacing = ChremaThemeDefaults.spacing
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
                            if (isChecked) onSelectRange(range)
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
                            onSelectRange(range)
                            state.dismiss()
                        },
                    )
                },
            )
        }
    }
}
