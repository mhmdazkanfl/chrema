package com.example.chrema.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.KeyboardActionHandler
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonColors
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextFieldColors
import androidx.compose.material3.TextFieldLabelPosition
import androidx.compose.runtime.Composable
import androidx.compose.runtime.key
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.chrema.R
import com.example.chrema.core.format.CurrencyInputFormatters
import com.example.chrema.ui.theme.ChremaThemeDefaults

@Composable
fun ChremaDockedSaveBar(
    label: String,
    enabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val spacing = ChremaThemeDefaults.spacing
    Surface(
        modifier = modifier.fillMaxWidth(),
        color = MaterialTheme.colorScheme.surface,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .imePadding(),
        ) {
            HorizontalDivider(
                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f),
            )
            Button(
                enabled = enabled,
                onClick = onClick,
                shapes = ButtonDefaults.shapesFor(ButtonDefaults.MediumContainerHeight),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(
                        horizontal = spacing.screenHorizontal,
                        vertical = spacing.formFooterVertical,
                    )
                    .heightIn(min = ButtonDefaults.MediumContainerHeight),
            ) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.titleSmallEmphasized,
                )
            }
        }
    }
}

@Composable
fun ChremaCurrencyTextField(
    state: TextFieldState,
    formatters: CurrencyInputFormatters,
    modifier: Modifier = Modifier,
    label: (@Composable () -> Unit)? = null,
    errorText: String? = null,
    supportingText: (@Composable () -> Unit)? = null,
    textStyle: TextStyle = LocalTextStyle.current,
    prefixColor: Color = Color.Unspecified,
    colors: TextFieldColors = OutlinedTextFieldDefaults.tonalColors(),
    imeAction: ImeAction = ImeAction.Next,
    onKeyboardAction: KeyboardActionHandler? = null,
) {
    val spacing = ChremaThemeDefaults.spacing
    val spec = formatters.spec
    val symbol = spec.currencySymbol
    val isPrefix = spec.isPrefixCurrency
    val resolvedStyle = textStyle.copy(fontFeatureSettings = "tnum")

    OutlinedTextField(
        state = state,
        labelPosition = TextFieldLabelPosition.Inside(),
        label = label?.let { labelContent -> { labelContent() } },
        placeholder = {
            Text(
                text = formatters.zeroPlaceholder,
                style = resolvedStyle,
            )
        },
        prefix = if (symbol.isNotEmpty() && isPrefix) {
            {
                Text(
                    text = symbol,
                    style = resolvedStyle,
                    color = prefixColor,
                    modifier = Modifier.padding(end = spacing.microGap),
                )
            }
        } else {
            null
        },
        suffix = if (symbol.isNotEmpty() && !isPrefix) {
            {
                Text(
                    text = symbol,
                    style = resolvedStyle,
                    color = prefixColor,
                )
            }
        } else {
            null
        },
        isError = errorText != null,
        supportingText = errorText?.let { err -> { Text(text = err) } } ?: supportingText,
        inputTransformation = formatters.inputTransformation,
        outputTransformation = formatters.outputTransformation,
        lineLimits = TextFieldLineLimits.SingleLine,
        textStyle = resolvedStyle,
        shape = OutlinedTextFieldDefaults.roundedShape,
        colors = colors,
        keyboardOptions = KeyboardOptions(
            keyboardType = KeyboardType.Decimal,
            imeAction = imeAction,
        ),
        onKeyboardAction = onKeyboardAction,
        modifier = modifier.fillMaxWidth(),
    )
}

@Composable
fun <T> ChremaChipSelectorSection(
    items: List<T>,
    itemKey: (T) -> Any,
    itemLabel: (T) -> String,
    isSelected: (T) -> Boolean,
    onToggleItem: (T) -> Unit,
    createLabel: String,
    onCreateClick: () -> Unit,
    modifier: Modifier = Modifier,
    createButtonColors: ButtonColors = ButtonDefaults.filledTonalButtonColors(),
) {
    val spacing = ChremaThemeDefaults.spacing
    FlowRow(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(spacing.inlineGap),
        verticalArrangement = Arrangement.spacedBy(spacing.inlineGap),
        itemVerticalAlignment = Alignment.CenterVertically,
    ) {
        items.forEach { item ->
            key(itemKey(item)) {
                val selected = isSelected(item)
                val label = itemLabel(item)
                FilterChip(
                    selected = selected,
                    onClick = { onToggleItem(item) },
                    shapes = FilterChipDefaults.shapes(),
                    colors = FilterChipDefaults.tonalFilterChipColors(),
                    leadingIcon = if (selected) {
                        {
                            Icon(
                                painter = painterResource(R.drawable.ic_check),
                                contentDescription = null,
                                modifier = Modifier.size(FilterChipDefaults.IconSize),
                            )
                        }
                    } else {
                        null
                    },
                    label = {
                        Text(
                            text = label,
                            style = if (selected) {
                                MaterialTheme.typography.labelLargeEmphasized
                            } else {
                                MaterialTheme.typography.labelLarge
                            },
                            maxLines = 1,
                        )
                    },
                )
            }
        }

        FilledTonalButton(
            onClick = onCreateClick,
            shapes = ButtonDefaults.shapesFor(ButtonDefaults.ExtraSmallContainerHeight),
            colors = createButtonColors,
            contentPadding = PaddingValues(
                horizontal = spacing.compactButtonHorizontal,
                vertical = spacing.none,
            ),
            modifier = Modifier.height(ButtonDefaults.ExtraSmallContainerHeight),
        ) {
            Icon(
                painter = painterResource(R.drawable.ic_add),
                contentDescription = null,
                modifier = Modifier.size(ButtonDefaults.ExtraSmallIconSize),
            )
            Spacer(modifier = Modifier.width(spacing.microGap))
            Text(
                text = createLabel,
                style = MaterialTheme.typography.labelLarge,
                maxLines = 1,
            )
        }
    }
}
