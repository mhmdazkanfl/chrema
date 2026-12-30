package com.example.chrema.feature.recurring.form

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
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
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.dp
import com.example.chrema.R
import com.example.chrema.core.format.formatCurrency
import com.example.chrema.data.local.entity.RecurringKind
import com.example.chrema.data.repository.Account
import com.example.chrema.ui.DropdownOptionsScrollColumn
import com.example.chrema.ui.theme.ChremaThemeDefaults
import java.util.Locale

@Composable
internal fun RecurringAccountMenuSection(
    kind: RecurringKind,
    accounts: List<Account>,
    selectedAccount: Account?,
    selectedDestinationAccount: Account?,
    hasTransferAccountError: Boolean,
    locale: Locale,
    onAccountSelected: (Long?) -> Unit,
    onDestinationAccountSelected: (Long?) -> Unit,
    onSwapTransferAccounts: () -> Unit,
    modifier: Modifier = Modifier,
) {
    if (accounts.isEmpty()) return

    val spacing = ChremaThemeDefaults.spacing
    val motionScheme = MaterialTheme.motionScheme
    val haptic = LocalHapticFeedback.current
    val primaryLabel = stringResource(
        when (kind) {
            RecurringKind.BILL, RecurringKind.SUBSCRIPTION -> R.string.recurring_form_pay_from_account
            RecurringKind.INCOME -> R.string.recurring_form_deposit_account
            RecurringKind.TRANSFER -> R.string.add_transaction_from_account_label
        },
    )

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(spacing.formSectionGap),
    ) {
        RecurringAccountDropdownField(
            label = primaryLabel,
            supportingText = stringResource(R.string.recurring_form_optional_supporting),
            errorText = null,
            accounts = accounts,
            selectedAccount = selectedAccount,
            locale = locale,
            onSelectAccount = onAccountSelected,
        )

        AnimatedVisibility(
            visible = kind == RecurringKind.TRANSFER,
            enter = expandVertically(motionScheme.defaultSpatialSpec()) +
                fadeIn(motionScheme.fastEffectsSpec()),
            exit = shrinkVertically(motionScheme.fastSpatialSpec()) +
                fadeOut(motionScheme.fastEffectsSpec()),
        ) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(spacing.formSectionGap),
            ) {
                Box(
                    modifier = Modifier.fillMaxWidth(),
                    contentAlignment = Alignment.Center,
                ) {
                    FilledTonalIconButton(
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onSwapTransferAccounts()
                        },
                        enabled = (selectedAccount != null) || (selectedDestinationAccount != null),
                        shapes = IconButtonDefaults.shapes(),
                    ) {
                        Icon(
                            painter = painterResource(R.drawable.ic_swap_horiz),
                            contentDescription = stringResource(R.string.add_transaction_swap_accounts),
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }

                RecurringAccountDropdownField(
                    label = stringResource(R.string.add_transaction_to_account_label),
                    supportingText = stringResource(R.string.recurring_form_optional_supporting),
                    errorText = if (hasTransferAccountError) {
                        stringResource(R.string.recurring_form_transfer_accounts_error)
                    } else {
                        null
                    },
                    accounts = accounts,
                    selectedAccount = selectedDestinationAccount,
                    locale = locale,
                    onSelectAccount = onDestinationAccountSelected,
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun RecurringAccountDropdownField(
    label: String,
    supportingText: String,
    errorText: String?,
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

    val noneLabel = stringResource(R.string.recurring_form_account_none)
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
        label = "recurringAccountMenuChevron",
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
            isError = errorText != null,
            supportingText = { Text(text = errorText ?: supportingText) },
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
