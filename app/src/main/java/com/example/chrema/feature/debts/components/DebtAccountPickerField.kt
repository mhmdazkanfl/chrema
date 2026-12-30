package com.example.chrema.feature.debts.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.foundation.text.input.setTextAndPlaceCursorAtEnd
import androidx.compose.material3.DropdownMenuGroup
import androidx.compose.material3.DropdownMenuPopup
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuAnchorType
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorPosition
import androidx.compose.material3.MenuDefaults
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.SelectableDropdownMenuItem
import androidx.compose.material3.Text
import androidx.compose.material3.TextFieldLabelPosition
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.DpOffset
import com.example.chrema.R
import com.example.chrema.core.format.formatCurrency
import com.example.chrema.data.repository.Account
import com.example.chrema.ui.DropdownOptionsScrollColumn
import com.example.chrema.ui.theme.ChremaThemeDefaults
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun DebtAccountPickerField(
    label: String,
    supportingText: String,
    accounts: List<Account>,
    selectedAccount: Account?,
    locale: Locale,
    onSelectAccount: (Long?) -> Unit,
    modifier: Modifier = Modifier,
) {
    val spacing = ChremaThemeDefaults.spacing
    val density = LocalDensity.current
    var anchorWidthPx by remember { mutableIntStateOf(0) }
    var expanded by remember { mutableStateOf(false) }

    val noneLabel = stringResource(R.string.debt_form_account_none)
    val displayedText = selectedAccount?.name ?: noneLabel
    val fieldState = rememberTextFieldState(initialText = displayedText)
    LaunchedEffect(displayedText) {
        if (fieldState.text.toString() != displayedText) {
            fieldState.setTextAndPlaceCursorAtEnd(displayedText)
        }
    }

    val chevronRotation = animateFloatAsState(
        targetValue = if (expanded) 180f else 0f,
        animationSpec = MaterialTheme.motionScheme.fastSpatialSpec(),
        label = "debtAccountPickerChevron",
    )
    val selectedBalanceText = selectedAccount?.let { account ->
        remember(account.balance, locale) {
            formatCurrency(amount = account.balance, locale = locale)
        }
    }
    val totalOptions = accounts.size + 1

    ExposedDropdownMenuBox(
        expanded = expanded,
        onExpandedChange = { expanded = it },
        modifier = modifier.fillMaxWidth(),
    ) {
        OutlinedTextField(
            state = fieldState,
            readOnly = true,
            labelPosition = TextFieldLabelPosition.Inside(),
            label = { Text(text = label) },
            supportingText = { Text(text = supportingText) },
            colors = OutlinedTextFieldDefaults.tonalColors(),
            trailingIcon = {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(spacing.inlineGap),
                    modifier = Modifier.padding(end = spacing.md),
                ) {
                    if (selectedBalanceText != null) {
                        Text(
                            text = selectedBalanceText,
                            style = MaterialTheme.typography.labelLarge.copy(
                                fontFeatureSettings = "tnum",
                            ),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                        )
                    }
                    Icon(
                        painter = painterResource(R.drawable.ic_keyboard_arrow_down),
                        contentDescription = null,
                        modifier = Modifier.graphicsLayer { rotationZ = chevronRotation.value },
                    )
                }
            },
            lineLimits = TextFieldLineLimits.SingleLine,
            shape = OutlinedTextFieldDefaults.roundedShape,
            modifier = Modifier
                .fillMaxWidth()
                .menuAnchor(type = ExposedDropdownMenuAnchorType.PrimaryNotEditable)
                .onSizeChanged { size -> anchorWidthPx = size.width },
        )

        DropdownMenuPopup(
            expanded = expanded,
            onDismissRequest = { expanded = false },
            popupPositionProvider = MenuDefaults.rememberDropdownMenuPopupPositionProvider(
                dropdownMenuAnchorPosition = MenuAnchorPosition.Below,
                offset = DpOffset(x = -spacing.dropdownMenuShadowHorizontal, y = spacing.none),
            ),
            modifier = Modifier
                .exposedDropdownSize(matchAnchorWidth = false)
                .padding(
                    start = spacing.dropdownMenuShadowHorizontal,
                    top = spacing.dropdownMenuShadowTop,
                    end = spacing.dropdownMenuShadowHorizontal,
                    bottom = spacing.dropdownMenuShadowBottom,
                ),
        ) {
            val groupModifier = if (anchorWidthPx > 0) {
                Modifier.width(with(density) { anchorWidthPx.toDp() })
            } else {
                Modifier.fillMaxWidth()
            }

            DropdownMenuGroup(
                shapes = MenuDefaults.groupShape(index = 0, count = 1),
                modifier = groupModifier,
            ) {
                DropdownOptionsScrollColumn(modifier = Modifier.fillMaxWidth()) {
                    SelectableDropdownMenuItem(
                        selected = selectedAccount == null,
                        onClick = {
                            expanded = false
                            onSelectAccount(null)
                        },
                        text = {
                            Text(
                                text = noneLabel,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        },
                        shapes = MenuDefaults.itemShape(index = 0, count = totalOptions),
                        selectedLeadingIcon = {
                            Icon(
                                painter = painterResource(R.drawable.ic_check),
                                contentDescription = null,
                                modifier = Modifier.size(MenuDefaults.LeadingIconSize),
                            )
                        },
                    )

                    accounts.forEachIndexed { index, account ->
                        val formattedBalance = remember(account.balance, locale) {
                            formatCurrency(amount = account.balance, locale = locale)
                        }
                        SelectableDropdownMenuItem(
                            selected = account.id == selectedAccount?.id,
                            onClick = {
                                expanded = false
                                onSelectAccount(account.id)
                            },
                            text = {
                                Text(
                                    text = account.name,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            },
                            shapes = MenuDefaults.itemShape(index = index + 1, count = totalOptions),
                            selectedLeadingIcon = {
                                Icon(
                                    painter = painterResource(R.drawable.ic_check),
                                    contentDescription = null,
                                    modifier = Modifier.size(MenuDefaults.LeadingIconSize),
                                )
                            },
                            trailingContent = {
                                Text(
                                    text = formattedBalance,
                                    style = MaterialTheme.typography.labelMedium.copy(
                                        fontFeatureSettings = "tnum",
                                    ),
                                    maxLines = 1,
                                )
                            },
                        )
                    }
                }
            }
        }
    }
}
