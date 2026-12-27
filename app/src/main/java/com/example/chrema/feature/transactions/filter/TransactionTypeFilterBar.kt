package com.example.chrema.feature.transactions.filter

import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.ButtonGroup
import androidx.compose.material3.ButtonGroupDefaults
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilledTonalToggleButton
import androidx.compose.material3.FilledTonalToggleButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.ToggleButtonSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import com.example.chrema.R
import com.example.chrema.data.repository.TransactionType
import com.example.chrema.ui.components.labelRes
import com.example.chrema.ui.components.transactionTypeContainerColor
import com.example.chrema.ui.components.transactionTypeOnContainerColor
import com.example.chrema.ui.theme.ChremaThemeDefaults

private val TypeFilterOptions: List<TransactionType?> = listOf(
    null,
    TransactionType.EXPENSE,
    TransactionType.INCOME,
    TransactionType.TRANSFER,
)

@Composable
fun TransactionTypeFilterBar(
    selectedType: TransactionType?,
    onSelectType: (TransactionType?) -> Unit,
    modifier: Modifier = Modifier,
) {
    val spacing = ChremaThemeDefaults.spacing
    val labels = TypeFilterOptions.map { type ->
        type?.let { stringResource(it.labelRes()) }
            ?: stringResource(R.string.transactions_filter_all)
    }
    val containerColors = TypeFilterOptions.map { type ->
        type?.let { transactionTypeContainerColor(it) }
            ?: MaterialTheme.colorScheme.primaryContainer
    }
    val contentColors = TypeFilterOptions.map { type ->
        type?.let { transactionTypeOnContainerColor(it) }
            ?: MaterialTheme.colorScheme.onPrimaryContainer
    }

    ButtonGroup(
        overflowIndicator = { menuState ->
            ButtonGroupDefaults.OverflowIndicator(menuState = menuState)
        },
        horizontalArrangement = Arrangement.spacedBy(ButtonGroupDefaults.ConnectedSpaceBetween),
        modifier = modifier
            .fillMaxWidth()
            .selectableGroup(),
    ) {
        TypeFilterOptions.forEachIndexed { index, type ->
            val isSelected = selectedType == type
            val labelText = labels[index]
            val checkedContainer = containerColors[index]
            val checkedContent = contentColors[index]
            val segmentWeight = when (type) {
                null -> 0.72f
                TransactionType.INCOME -> 1.04f
                TransactionType.EXPENSE -> 1.12f
                TransactionType.TRANSFER -> 1.12f
            }

            customItem(
                buttonGroupContent = {
                    val interactionSource = remember { MutableInteractionSource() }
                    val shapes = when (index) {
                        0 -> ButtonGroupDefaults.connectedLeadingButtonShapes()
                        TypeFilterOptions.lastIndex -> ButtonGroupDefaults.connectedTrailingButtonShapes()
                        else -> ButtonGroupDefaults.connectedMiddleButtonShapes()
                    }
                    FilledTonalToggleButton(
                        checked = isSelected,
                        onCheckedChange = { checked ->
                            if (checked) {
                                onSelectType(type)
                            } else if (type != null) {
                                onSelectType(null)
                            }
                        },
                        buttonSize = ToggleButtonSize.ExtraSmall,
                        shapes = shapes,
                        colors = FilledTonalToggleButtonDefaults.colors(
                            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                            contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                            checkedContainerColor = checkedContainer,
                            checkedContentColor = checkedContent,
                        ),
                        contentPadding = PaddingValues(
                            horizontal = spacing.compactGap,
                            vertical = spacing.none,
                        ),
                        interactionSource = interactionSource,
                        modifier = Modifier
                            .weight(segmentWeight)
                            .animateWidth(
                                interactionSource = interactionSource,
                                compressionLimit = spacing.xxs,
                            )
                            .semantics { role = Role.RadioButton },
                    ) {
                        Text(
                            text = labelText,
                            style = if (isSelected) {
                                MaterialTheme.typography.labelLargeEmphasized
                            } else {
                                MaterialTheme.typography.labelLarge
                            },
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                },
                menuContent = { state ->
                    DropdownMenuItem(
                        text = { Text(text = labelText) },
                        onClick = {
                            onSelectType(type)
                            state.dismiss()
                        },
                    )
                },
            )
        }
    }
}
