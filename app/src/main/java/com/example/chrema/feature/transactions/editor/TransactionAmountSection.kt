package com.example.chrema.feature.transactions.editor

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.material3.ButtonGroup
import androidx.compose.material3.ButtonGroupDefaults
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilledTonalToggleButton
import androidx.compose.material3.FilledTonalToggleButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.ToggleButtonSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.chrema.R
import com.example.chrema.core.format.CurrencyInputFormatters
import com.example.chrema.data.repository.TransactionType
import com.example.chrema.ui.components.ChremaCurrencyTextField
import com.example.chrema.ui.components.iconRes
import com.example.chrema.ui.components.labelRes
import com.example.chrema.ui.components.transactionTypeAccentColor
import com.example.chrema.ui.components.transactionTypeContainerColor
import com.example.chrema.ui.components.transactionTypeOnContainerColor
import com.example.chrema.ui.theme.ChremaThemeDefaults

@Composable
internal fun TransactionTypeSegmentedBar(
    selectedType: TransactionType,
    onSelectType: (TransactionType) -> Unit,
    modifier: Modifier = Modifier,
) {
    val spacing = ChremaThemeDefaults.spacing
    val types = TransactionType.entries
    val labels = types.map { stringResource(it.labelRes()) }
    val checkedContainers = types.map { transactionTypeContainerColor(it) }
    val checkedContents = types.map { transactionTypeOnContainerColor(it) }

    ButtonGroup(
        overflowIndicator = { menuState ->
            ButtonGroupDefaults.OverflowIndicator(menuState = menuState)
        },
        horizontalArrangement = Arrangement.spacedBy(ButtonGroupDefaults.ConnectedSpaceBetween),
        modifier = modifier
            .fillMaxWidth()
            .selectableGroup(),
    ) {
        types.forEachIndexed { index, type ->
            val isSelected = selectedType == type
            val label = labels[index]
            val containerColor = checkedContainers[index]
            val contentColor = checkedContents[index]

            customItem(
                buttonGroupContent = {
                    val interactionSource = remember { MutableInteractionSource() }
                    val shapes = when (index) {
                        0 -> ButtonGroupDefaults.connectedLeadingButtonShapes()
                        types.lastIndex -> ButtonGroupDefaults.connectedTrailingButtonShapes()
                        else -> ButtonGroupDefaults.connectedMiddleButtonShapes()
                    }
                    FilledTonalToggleButton(
                        checked = isSelected,
                        onCheckedChange = { checked -> if (checked) onSelectType(type) },
                        buttonSize = ToggleButtonSize.Small,
                        shapes = shapes,
                        colors = FilledTonalToggleButtonDefaults.colors(
                            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                            contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                            checkedContainerColor = containerColor,
                            checkedContentColor = contentColor,
                        ),
                        contentPadding = PaddingValues(all = spacing.sm),
                        icon = {
                            Icon(
                                painter = painterResource(type.iconRes()),
                                contentDescription = null,
                                modifier = Modifier.size(16.dp),
                            )
                        },
                        interactionSource = interactionSource,
                        modifier = Modifier
                            .weight(1f)
                            .animateWidth(
                                interactionSource = interactionSource,
                                compressionLimit = spacing.xxs,
                            )
                            .semantics { role = Role.RadioButton },
                    ) {
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelLargeEmphasized,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                },
                menuContent = { state ->
                    DropdownMenuItem(
                        text = { Text(text = label) },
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

@Composable
internal fun HeroAmountCard(
    type: TransactionType,
    amountState: TextFieldState,
    currencyFormatters: CurrencyInputFormatters,
    error: TransactionAmountError?,
    modifier: Modifier = Modifier,
) {
    val colorScheme = MaterialTheme.colorScheme
    val isDarkTheme = colorScheme.surface.luminance() < 0.5f
    val typeContainer = transactionTypeContainerColor(type)
    val targetAccent = transactionTypeAccentColor(type)

    val cardContainer by animateColorAsState(
        targetValue = if (isDarkTheme) {
            lerp(start = colorScheme.surfaceContainerHigh, stop = typeContainer, fraction = 0.26f)
        } else {
            typeContainer.copy(alpha = 0.35f)
        },
        animationSpec = MaterialTheme.motionScheme.defaultEffectsSpec(),
        label = "amountCardContainer",
    )
    val accentColor by animateColorAsState(
        targetValue = targetAccent,
        animationSpec = MaterialTheme.motionScheme.defaultEffectsSpec(),
        label = "amountCardAccent",
    )
    val unfocusedBorderColor by animateColorAsState(
        targetValue = lerp(
            start = colorScheme.outlineVariant,
            stop = targetAccent,
            fraction = if (isDarkTheme) 0.35f else 0.45f,
        ),
        animationSpec = MaterialTheme.motionScheme.defaultEffectsSpec(),
        label = "amountFieldUnfocusedBorder",
    )
    val fieldContainerColor by animateColorAsState(
        targetValue = if (isDarkTheme) {
            lerp(start = colorScheme.surfaceContainerLow, stop = typeContainer, fraction = 0.10f)
        } else {
            colorScheme.surfaceContainerLowest
        },
        animationSpec = MaterialTheme.motionScheme.defaultEffectsSpec(),
        label = "amountFieldContainer",
    )

    val fieldColors = OutlinedTextFieldDefaults.tonalColors().copy(
        focusedContainerColor = fieldContainerColor,
        unfocusedContainerColor = fieldContainerColor,
        disabledContainerColor = fieldContainerColor.copy(alpha = 0.38f),
        errorContainerColor = fieldContainerColor,
        focusedIndicatorColor = accentColor,
        unfocusedIndicatorColor = unfocusedBorderColor,
        focusedLabelColor = accentColor,
        cursorColor = accentColor,
    )

    val spacing = ChremaThemeDefaults.spacing
    Surface(
        modifier = modifier,
        shape = MaterialTheme.shapes.extraLarge,
        color = cardContainer,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(spacing.cardContentPadding),
            verticalArrangement = Arrangement.spacedBy(spacing.cardHeaderGap),
        ) {
            ChremaCurrencyTextField(
                state = amountState,
                formatters = currencyFormatters,
                label = { Text(text = stringResource(R.string.add_transaction_amount_label)) },
                errorText = error?.let { stringResource(R.string.add_transaction_amount_error_invalid) },
                textStyle = MaterialTheme.typography.headlineSmallEmphasized.copy(color = accentColor),
                prefixColor = accentColor.copy(alpha = 0.8f),
                colors = fieldColors,
                imeAction = ImeAction.Next,
            )
        }
    }
}
