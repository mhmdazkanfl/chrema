package com.example.chrema.feature.debts.detail

import android.content.res.Configuration
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.clearText
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ButtonGroup
import androidx.compose.material3.ButtonGroupDefaults
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.DropdownMenuGroup
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.DropdownMenuPopup
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.FilledTonalToggleButton
import androidx.compose.material3.FilledTonalToggleButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.ListItemShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorPosition
import androidx.compose.material3.MenuDefaults
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.SegmentedListItem
import androidx.compose.material3.SelectableDropdownMenuItem
import androidx.compose.material3.SheetValue
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextFieldLabelPosition
import androidx.compose.material3.ToggleButtonSize
import androidx.compose.material3.rememberBottomSheetState
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.chrema.R
import com.example.chrema.core.format.CurrencyInputFormatters
import com.example.chrema.core.format.formatCurrency
import com.example.chrema.core.format.formatDateSkeleton
import com.example.chrema.core.format.parseCurrencyInput
import com.example.chrema.core.format.rememberCurrencyInputFormatters
import com.example.chrema.data.local.entity.DebtDirection
import com.example.chrema.data.repository.Account
import com.example.chrema.feature.debts.components.DebtDirectionPalette
import com.example.chrema.feature.debts.components.debtDirectionPalette
import com.example.chrema.feature.debts.components.iconRes
import com.example.chrema.ui.DropdownOptionsScrollColumn
import com.example.chrema.ui.theme.ChremaTheme
import com.example.chrema.ui.theme.ChremaThemeDefaults
import java.math.BigDecimal
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset
import java.util.Locale

private enum class AdjustDeltaKind {
    UNCHANGED,
    ADDING,
    INCREASING,
    REDUCING,
    CLEARING,
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun AdjustDebtBottomSheet(
    direction: DebtDirection,
    counterpartyName: String,
    title: String,
    currentRemaining: BigDecimal,
    mode: AdjustDebtMode,
    amountState: TextFieldState,
    noteState: TextFieldState,
    adjustDate: LocalDate,
    availableAccounts: List<Account>,
    selectedAccountId: Long?,
    hasAmountError: Boolean,
    isSaving: Boolean,
    locale: Locale,
    onModeSelected: (AdjustDebtMode) -> Unit,
    onDateSelected: (LocalDate) -> Unit,
    onAccountSelected: (Long?) -> Unit,
    onConfirm: () -> Unit,
    onDismissRequest: () -> Unit,
) {
    val sheetState = rememberBottomSheetState(
        initialValue = SheetValue.Hidden,
        enabledValues = setOf(SheetValue.Hidden, SheetValue.Expanded),
    )
    var isDatePickerOpen by rememberSaveable { mutableStateOf(false) }

    ModalBottomSheet(
        onDismissRequest = onDismissRequest,
        sheetState = sheetState,
    ) {
        AdjustDebtSheetContent(
            direction = direction,
            counterpartyName = counterpartyName,
            title = title,
            currentRemaining = currentRemaining,
            mode = mode,
            amountState = amountState,
            noteState = noteState,
            adjustDate = adjustDate,
            availableAccounts = availableAccounts,
            selectedAccountId = selectedAccountId,
            hasAmountError = hasAmountError,
            isSaving = isSaving,
            locale = locale,
            onModeSelected = onModeSelected,
            onOpenDatePicker = { isDatePickerOpen = true },
            onAccountSelected = onAccountSelected,
            onConfirm = onConfirm,
            onDismissRequest = onDismissRequest,
        )
    }

    if (isDatePickerOpen) {
        val initialMillis = remember(adjustDate) {
            adjustDate.atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()
        }
        val datePickerState = rememberDatePickerState(initialSelectedDateMillis = initialMillis)
        DatePickerDialog(
            onDismissRequest = { isDatePickerOpen = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        datePickerState.selectedDateMillis?.let { millis ->
                            val picked = Instant.ofEpochMilli(millis)
                                .atZone(ZoneOffset.UTC)
                                .toLocalDate()
                            onDateSelected(picked)
                        }
                        isDatePickerOpen = false
                    },
                    shapes = ButtonDefaults.shapes(),
                ) {
                    Text(text = stringResource(R.string.action_apply))
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { isDatePickerOpen = false },
                    shapes = ButtonDefaults.shapes(),
                ) {
                    Text(text = stringResource(R.string.action_cancel))
                }
            },
        ) {
            DatePicker(state = datePickerState)
        }
    }
}

@Composable
private fun AdjustDebtSheetContent(
    direction: DebtDirection,
    counterpartyName: String,
    title: String,
    currentRemaining: BigDecimal,
    mode: AdjustDebtMode,
    amountState: TextFieldState,
    noteState: TextFieldState,
    adjustDate: LocalDate,
    availableAccounts: List<Account>,
    selectedAccountId: Long?,
    hasAmountError: Boolean,
    isSaving: Boolean,
    locale: Locale,
    onModeSelected: (AdjustDebtMode) -> Unit,
    onOpenDatePicker: () -> Unit,
    onAccountSelected: (Long?) -> Unit,
    onConfirm: () -> Unit,
    onDismissRequest: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val spacing = ChremaThemeDefaults.spacing
    val extended = ChremaThemeDefaults.extendedColors
    val palette = debtDirectionPalette(direction = direction)

    val currencyFormatters = rememberCurrencyInputFormatters(
        locale = locale,
        allowNegative = false,
        includeAffixes = false,
    )
    val formattedDate = remember(adjustDate, locale) {
        formatDateSkeleton(adjustDate, "yMMMd", locale)
    }
    val formattedCurrentRemaining = remember(currentRemaining, locale) {
        formatCurrency(currentRemaining, locale)
    }
    val formattedZero = remember(locale) {
        formatCurrency(BigDecimal.ZERO, locale)
    }

    val rawInputText = amountState.text.toString()
    val parsedAmount = parseCurrencyInput(rawInputText)
    val resultingBalance = when (mode) {
        AdjustDebtMode.ADD_MORE -> currentRemaining.add(parsedAmount ?: BigDecimal.ZERO)
        AdjustDebtMode.SET_BALANCE -> (parsedAmount ?: currentRemaining).coerceAtLeast(BigDecimal.ZERO)
        AdjustDebtMode.FORGIVE -> BigDecimal.ZERO
    }
    val formattedResulting = remember(resultingBalance, locale) {
        formatCurrency(resultingBalance, locale)
    }
    val deltaComparison = resultingBalance.compareTo(currentRemaining)
    val deltaKind = when {
        (mode == AdjustDebtMode.ADD_MORE) && (deltaComparison > 0) -> AdjustDeltaKind.ADDING
        (mode == AdjustDebtMode.SET_BALANCE) &&
            (parsedAmount != null) &&
            (resultingBalance.compareTo(BigDecimal.ZERO) == 0) &&
            (currentRemaining > BigDecimal.ZERO) -> AdjustDeltaKind.CLEARING
        (mode == AdjustDebtMode.SET_BALANCE) && (deltaComparison > 0) -> AdjustDeltaKind.INCREASING
        (mode == AdjustDebtMode.SET_BALANCE) && (deltaComparison < 0) -> AdjustDeltaKind.REDUCING
        else -> AdjustDeltaKind.UNCHANGED
    }

    val selectedAccount = remember(availableAccounts, selectedAccountId) {
        availableAccounts.firstOrNull { it.id == selectedAccountId }
    }
    val modes = remember(currentRemaining) {
        if (currentRemaining > BigDecimal.ZERO) {
            listOf(AdjustDebtMode.ADD_MORE, AdjustDebtMode.SET_BALANCE, AdjustDebtMode.FORGIVE)
        } else {
            listOf(AdjustDebtMode.ADD_MORE, AdjustDebtMode.SET_BALANCE)
        }
    }

    val activeAccent by animateColorAsState(
        targetValue = if (mode == AdjustDebtMode.FORGIVE) extended.warning else palette.accent,
        animationSpec = MaterialTheme.motionScheme.defaultEffectsSpec(),
        label = "adjustActiveAccent",
    )

    Column(
        modifier = modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = spacing.sheetHorizontal)
            .padding(bottom = spacing.sheetBottom),
        verticalArrangement = Arrangement.spacedBy(spacing.sheetSectionGap),
    ) {
        AdjustSheetHeader(
            direction = direction,
            counterpartyName = counterpartyName,
            title = title,
            palette = palette,
            isSaving = isSaving,
            onDismissRequest = onDismissRequest,
        )

        AdjustModeGroup(
            modes = modes,
            selectedMode = mode,
            palette = palette,
            onModeSelected = onModeSelected,
        )

        AdjustHeroCard(
            mode = mode,
            amountState = amountState,
            currencyFormatters = currencyFormatters,
            palette = palette,
            formattedCurrentRemaining = formattedCurrentRemaining,
            formattedResulting = formattedResulting,
            formattedZero = formattedZero,
            deltaKind = deltaKind,
            hasEnteredAmount = (parsedAmount != null) && (parsedAmount > BigDecimal.ZERO),
            hasAmountError = hasAmountError,
            onConfirm = onConfirm,
        )

        AdjustDetailsGroup(
            direction = direction,
            mode = mode,
            activeAccent = activeAccent,
            formattedDate = formattedDate,
            availableAccounts = availableAccounts,
            selectedAccount = selectedAccount,
            noteState = noteState,
            locale = locale,
            onOpenDatePicker = onOpenDatePicker,
            onAccountSelected = onAccountSelected,
        )

        AdjustConfirmButton(
            mode = mode,
            palette = palette,
            isSaving = isSaving,
            onConfirm = onConfirm,
        )
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun AdjustSheetHeader(
    direction: DebtDirection,
    counterpartyName: String,
    title: String,
    palette: DebtDirectionPalette,
    isSaving: Boolean,
    onDismissRequest: () -> Unit,
) {
    val spacing = ChremaThemeDefaults.spacing
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(spacing.md),
        verticalAlignment = Alignment.Top,
    ) {
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(spacing.sm),
        ) {
            Surface(
                shape = CircleShape,
                color = palette.container,
            ) {
                Row(
                    modifier = Modifier.padding(
                        horizontal = spacing.md,
                        vertical = spacing.xs,
                    ),
                    horizontalArrangement = Arrangement.spacedBy(spacing.xs),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(
                        painter = painterResource(direction.iconRes()),
                        contentDescription = null,
                        tint = palette.onContainer,
                        modifier = Modifier.size(16.dp),
                    )
                    Text(
                        text = stringResource(
                            if (direction == DebtDirection.RECEIVABLE) {
                                R.string.debt_settlement_context_receivable
                            } else {
                                R.string.debt_settlement_context_payable
                            },
                            counterpartyName,
                            title,
                        ),
                        style = MaterialTheme.typography.labelMediumEmphasized,
                        color = palette.onContainer,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }

            Text(
                text = stringResource(R.string.debt_adjust_sheet_title),
                style = MaterialTheme.typography.headlineSmallEmphasized,
                color = MaterialTheme.colorScheme.onSurface,
            )
        }

        FilledTonalIconButton(
            onClick = onDismissRequest,
            enabled = !isSaving,
            shapes = IconButtonDefaults.shapes(),
            colors = IconButtonDefaults.filledTonalIconButtonColors(
                containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
            ),
        ) {
            Icon(
                painter = painterResource(R.drawable.ic_close),
                contentDescription = stringResource(R.string.debt_settlement_dismiss),
                modifier = Modifier.size(20.dp),
            )
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun AdjustModeGroup(
    modes: List<AdjustDebtMode>,
    selectedMode: AdjustDebtMode,
    palette: DebtDirectionPalette,
    onModeSelected: (AdjustDebtMode) -> Unit,
) {
    val spacing = ChremaThemeDefaults.spacing
    val extended = ChremaThemeDefaults.extendedColors
    val modeLabels = modes.map { item ->
        stringResource(
            when (item) {
                AdjustDebtMode.ADD_MORE -> R.string.debt_adjust_mode_add
                AdjustDebtMode.SET_BALANCE -> R.string.debt_adjust_mode_set
                AdjustDebtMode.FORGIVE -> R.string.debt_adjust_mode_forgive
            },
        )
    }
    val leadingShapes = ButtonGroupDefaults.connectedLeadingButtonShapes()
    val middleShapes = ButtonGroupDefaults.connectedMiddleButtonShapes()
    val trailingShapes = ButtonGroupDefaults.connectedTrailingButtonShapes()

    ButtonGroup(
        overflowIndicator = { menuState ->
            ButtonGroupDefaults.OverflowIndicator(menuState = menuState)
        },
        horizontalArrangement = Arrangement.spacedBy(ButtonGroupDefaults.ConnectedSpaceBetween),
        modifier = Modifier
            .fillMaxWidth()
            .selectableGroup(),
    ) {
        modes.forEachIndexed { index, item ->
            val label = modeLabels[index]
            val isSelected = selectedMode == item
            val shapes = when (index) {
                0 -> leadingShapes
                modes.lastIndex -> trailingShapes
                else -> middleShapes
            }
            val checkedContainer = if (item == AdjustDebtMode.FORGIVE) {
                extended.warningContainer
            } else {
                palette.container
            }
            val checkedContent = if (item == AdjustDebtMode.FORGIVE) {
                extended.onWarningContainer
            } else {
                palette.onContainer
            }

            customItem(
                buttonGroupContent = {
                    val interactionSource = remember { MutableInteractionSource() }
                    FilledTonalToggleButton(
                        checked = isSelected,
                        onCheckedChange = { onModeSelected(item) },
                        buttonSize = ToggleButtonSize.Small,
                        shapes = shapes,
                        colors = FilledTonalToggleButtonDefaults.colors(
                            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                            contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                            checkedContainerColor = checkedContainer,
                            checkedContentColor = checkedContent,
                        ),
                        contentPadding = PaddingValues(
                            horizontal = spacing.sm,
                            vertical = spacing.none,
                        ),
                        interactionSource = interactionSource,
                        modifier = Modifier
                            .weight(1f)
                            .animateWidth(
                                interactionSource = interactionSource,
                                compressionLimit = spacing.xxs,
                            ),
                    ) {
                        Text(
                            text = label,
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
                        text = { Text(text = label) },
                        onClick = {
                            onModeSelected(item)
                            state.dismiss()
                        },
                    )
                },
            )
        }
    }
}

@Composable
private fun AdjustHeroCard(
    mode: AdjustDebtMode,
    amountState: TextFieldState,
    currencyFormatters: CurrencyInputFormatters,
    palette: DebtDirectionPalette,
    formattedCurrentRemaining: String,
    formattedResulting: String,
    formattedZero: String,
    deltaKind: AdjustDeltaKind,
    hasEnteredAmount: Boolean,
    hasAmountError: Boolean,
    onConfirm: () -> Unit,
) {
    val colorScheme = MaterialTheme.colorScheme
    val extended = ChremaThemeDefaults.extendedColors
    val motionScheme = MaterialTheme.motionScheme
    var isAmountFocused by remember { mutableStateOf(false) }

    val isForgive = mode == AdjustDebtMode.FORGIVE
    val isClearing = deltaKind == AdjustDeltaKind.CLEARING
    val showError = hasAmountError && !isForgive

    val baseSurface = colorScheme.surfaceContainerHigh
    val targetContainerColor = when {
        showError -> lerp(baseSurface, colorScheme.errorContainer, 0.45f)
        isForgive -> lerp(baseSurface, extended.warningContainer, 0.35f)
        isClearing -> lerp(baseSurface, palette.container, 0.30f)
        else -> baseSurface
    }
    val containerColor by animateColorAsState(
        targetValue = targetContainerColor,
        animationSpec = motionScheme.defaultEffectsSpec(),
        label = "adjustHeroContainer",
    )

    val targetBorderColor = when {
        showError -> colorScheme.error
        isForgive -> extended.warning.copy(alpha = 0.55f)
        isAmountFocused -> palette.accent
        isClearing -> palette.accent.copy(alpha = 0.55f)
        else -> colorScheme.outlineVariant.copy(alpha = 0.45f)
    }
    val borderColor by animateColorAsState(
        targetValue = targetBorderColor,
        animationSpec = motionScheme.fastEffectsSpec(),
        label = "adjustHeroBorder",
    )

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.extraLarge,
        color = containerColor,
        border = BorderStroke(
            width = if ((!isForgive && isAmountFocused) || showError) 1.5.dp else 1.dp,
            color = borderColor,
        ),
    ) {
        AnimatedContent(
            targetState = isForgive,
            transitionSpec = {
                (fadeIn(motionScheme.fastEffectsSpec()) togetherWith fadeOut(motionScheme.fastEffectsSpec()))
                    .using(
                        SizeTransform(clip = true) { _, _ ->
                            motionScheme.defaultSpatialSpec()
                        },
                    )
            },
            label = "adjustHeroModeMorph",
        ) { forgiving ->
            if (forgiving) {
                AdjustForgiveCardContent(
                    formattedCurrentRemaining = formattedCurrentRemaining,
                    formattedZero = formattedZero,
                )
            } else {
                AdjustAmountCardContent(
                    mode = mode,
                    amountState = amountState,
                    currencyFormatters = currencyFormatters,
                    palette = palette,
                    formattedCurrentRemaining = formattedCurrentRemaining,
                    formattedResulting = formattedResulting,
                    deltaKind = deltaKind,
                    hasEnteredAmount = hasEnteredAmount,
                    hasAmountError = hasAmountError,
                    onFocusChanged = { isAmountFocused = it },
                    onConfirm = onConfirm,
                )
            }
        }
    }
}

@Composable
private fun AdjustAmountCardContent(
    mode: AdjustDebtMode,
    amountState: TextFieldState,
    currencyFormatters: CurrencyInputFormatters,
    palette: DebtDirectionPalette,
    formattedCurrentRemaining: String,
    formattedResulting: String,
    deltaKind: AdjustDeltaKind,
    hasEnteredAmount: Boolean,
    hasAmountError: Boolean,
    onFocusChanged: (Boolean) -> Unit,
    onConfirm: () -> Unit,
) {
    val spacing = ChremaThemeDefaults.spacing
    val colorScheme = MaterialTheme.colorScheme
    val motionScheme = MaterialTheme.motionScheme

    val hasRawAmountText = amountState.text.isNotEmpty()
    val clearButtonScale by animateFloatAsState(
        targetValue = if (hasRawAmountText) 1f else 0.72f,
        animationSpec = motionScheme.fastSpatialSpec(),
        label = "adjustClearScale",
    )
    val clearButtonAlpha by animateFloatAsState(
        targetValue = if (hasRawAmountText) 1f else 0f,
        animationSpec = motionScheme.fastEffectsSpec(),
        label = "adjustClearAlpha",
    )
    val clearAmountLabel = stringResource(R.string.debt_settlement_clear_amount)

    val textLength = amountState.text.length
    val baseAmountStyle = when {
        textLength <= 8 -> MaterialTheme.typography.displaySmallEmphasized
        textLength <= 12 -> MaterialTheme.typography.headlineMediumEmphasized
        textLength <= 16 -> MaterialTheme.typography.headlineSmallEmphasized
        else -> MaterialTheme.typography.titleLargeEmphasized
    }
    val resolvedAmountStyle = baseAmountStyle.copy(
        fontFeatureSettings = "tnum",
        color = if (hasAmountError) colorScheme.error else colorScheme.onSurface,
    )
    val symbolColor by animateColorAsState(
        targetValue = when {
            hasAmountError -> colorScheme.error
            hasEnteredAmount -> palette.accent
            else -> colorScheme.onSurfaceVariant
        },
        animationSpec = motionScheme.fastEffectsSpec(),
        label = "adjustSymbolColor",
    )

    val spec = currencyFormatters.spec
    val symbol = spec.currencySymbol
    val isPrefix = spec.isPrefixCurrency

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(spacing.heroCardPadding),
        verticalArrangement = Arrangement.spacedBy(spacing.cardContentGap),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(spacing.inlineGap),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            AnimatedContent(
                targetState = mode,
                transitionSpec = {
                    fadeIn(motionScheme.fastEffectsSpec()) togetherWith fadeOut(motionScheme.fastEffectsSpec())
                },
                label = "adjustAmountLabel",
            ) { currentMode ->
                Text(
                    text = stringResource(
                        if (currentMode == AdjustDebtMode.ADD_MORE) {
                            R.string.debt_adjust_amount_add_label
                        } else {
                            R.string.debt_adjust_amount_set_label
                        },
                    ),
                    style = MaterialTheme.typography.labelLargeEmphasized,
                    color = if (hasAmountError) colorScheme.error else colorScheme.onSurfaceVariant,
                    maxLines = 1,
                )
            }

            Text(
                text = stringResource(
                    R.string.debt_adjust_current_balance,
                    formattedCurrentRemaining,
                ),
                style = MaterialTheme.typography.labelMedium.copy(
                    fontFeatureSettings = "tnum",
                ),
                color = colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.End,
                modifier = Modifier.weight(1f),
            )
        }

        BasicTextField(
            state = amountState,
            textStyle = resolvedAmountStyle,
            cursorBrush = SolidColor(palette.accent),
            inputTransformation = currencyFormatters.inputTransformation,
            outputTransformation = currencyFormatters.outputTransformation,
            lineLimits = TextFieldLineLimits.SingleLine,
            keyboardOptions = KeyboardOptions(
                keyboardType = KeyboardType.Decimal,
                imeAction = ImeAction.Done,
            ),
            onKeyboardAction = { onConfirm() },
            modifier = Modifier
                .fillMaxWidth()
                .onFocusChanged { focusState -> onFocusChanged(focusState.isFocused) },
            decorator = { innerTextField ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 44.dp),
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
                        if (amountState.text.isEmpty()) {
                            Text(
                                text = currencyFormatters.zeroPlaceholder,
                                style = resolvedAmountStyle,
                                color = colorScheme.onSurfaceVariant.copy(alpha = 0.42f),
                                maxLines = 1,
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
                            .size(28.dp)
                            .graphicsLayer {
                                alpha = clearButtonAlpha
                                scaleX = clearButtonScale
                                scaleY = clearButtonScale
                            }
                            .clip(CircleShape)
                            .background(colorScheme.surfaceContainerHighest)
                            .clickable(
                                enabled = hasRawAmountText,
                                role = Role.Button,
                                onClickLabel = clearAmountLabel,
                                onClick = { amountState.clearText() },
                            )
                            .semantics {
                                contentDescription = clearAmountLabel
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

        AnimatedVisibility(
            visible = hasAmountError,
            enter = expandVertically(motionScheme.defaultSpatialSpec()) + fadeIn(motionScheme.fastEffectsSpec()),
            exit = shrinkVertically(motionScheme.defaultSpatialSpec()) + fadeOut(motionScheme.fastEffectsSpec()),
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(spacing.xs),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(
                    painter = painterResource(R.drawable.ic_warning),
                    contentDescription = null,
                    tint = colorScheme.error,
                    modifier = Modifier.size(16.dp),
                )
                Text(
                    text = stringResource(R.string.debt_adjust_amount_error),
                    style = MaterialTheme.typography.bodySmallEmphasized,
                    color = colorScheme.error,
                )
            }
        }

        HorizontalDivider(
            color = colorScheme.outlineVariant.copy(alpha = 0.35f),
        )

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(24.dp),
            horizontalArrangement = Arrangement.spacedBy(spacing.inlineGap),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            AnimatedContent(
                targetState = deltaKind,
                transitionSpec = {
                    (fadeIn(motionScheme.fastEffectsSpec()) + scaleIn(
                        initialScale = 0.94f,
                        animationSpec = motionScheme.fastSpatialSpec(),
                    )) togetherWith fadeOut(motionScheme.fastEffectsSpec())
                },
                contentAlignment = Alignment.CenterStart,
                modifier = Modifier.height(24.dp),
                label = "adjustDeltaStatus",
            ) { kind ->
                when (kind) {
                    AdjustDeltaKind.CLEARING -> {
                        Surface(
                            shape = CircleShape,
                            color = palette.container,
                            modifier = Modifier.height(24.dp),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = spacing.sm),
                                horizontalArrangement = Arrangement.spacedBy(spacing.xs),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Icon(
                                    painter = painterResource(R.drawable.ic_check),
                                    contentDescription = null,
                                    tint = palette.onContainer,
                                    modifier = Modifier.size(14.dp),
                                )
                                Text(
                                    text = stringResource(R.string.debt_adjust_delta_clearing),
                                    style = MaterialTheme.typography.labelSmallEmphasized,
                                    color = palette.onContainer,
                                    maxLines = 1,
                                )
                            }
                        }
                    }

                    AdjustDeltaKind.ADDING,
                    AdjustDeltaKind.INCREASING,
                    AdjustDeltaKind.REDUCING,
                    AdjustDeltaKind.UNCHANGED,
                    -> {
                        val badgeLabelRes = when (kind) {
                            AdjustDeltaKind.ADDING -> R.string.debt_adjust_delta_adding
                            AdjustDeltaKind.INCREASING -> R.string.debt_adjust_delta_increasing
                            AdjustDeltaKind.REDUCING -> R.string.debt_adjust_delta_reducing
                            AdjustDeltaKind.UNCHANGED -> R.string.debt_adjust_delta_unchanged
                        }
                        val badgeTextColor = if (kind == AdjustDeltaKind.UNCHANGED) {
                            colorScheme.onSurfaceVariant
                        } else {
                            palette.accent
                        }
                        Surface(
                            shape = CircleShape,
                            color = colorScheme.surfaceContainerHighest,
                            modifier = Modifier.height(24.dp),
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier.padding(horizontal = spacing.sm),
                            ) {
                                Text(
                                    text = stringResource(badgeLabelRes),
                                    style = MaterialTheme.typography.labelSmallEmphasized,
                                    color = badgeTextColor,
                                    maxLines = 1,
                                )
                            }
                        }
                    }
                }
            }

            Text(
                text = stringResource(
                    R.string.debt_adjust_new_balance_short,
                    formattedResulting,
                ),
                style = MaterialTheme.typography.titleSmallEmphasized.copy(
                    fontFeatureSettings = "tnum",
                ),
                color = if (deltaKind == AdjustDeltaKind.CLEARING) {
                    palette.accent
                } else {
                    colorScheme.onSurface
                },
                maxLines = 1,
                autoSize = TextAutoSize.StepBased(
                    minFontSize = 11.sp,
                    maxFontSize = 14.sp,
                ),
                textAlign = TextAlign.End,
                modifier = Modifier.weight(1f),
            )
        }
    }
}

@Composable
private fun AdjustForgiveCardContent(
    formattedCurrentRemaining: String,
    formattedZero: String,
) {
    val spacing = ChremaThemeDefaults.spacing
    val colorScheme = MaterialTheme.colorScheme
    val extended = ChremaThemeDefaults.extendedColors

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(spacing.heroCardPadding),
        verticalArrangement = Arrangement.spacedBy(spacing.cardContentGap),
    ) {
        Surface(
            shape = CircleShape,
            color = extended.warningContainer,
            modifier = Modifier.height(26.dp),
        ) {
            Row(
                modifier = Modifier.padding(horizontal = spacing.sm),
                horizontalArrangement = Arrangement.spacedBy(spacing.xs),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(
                    painter = painterResource(R.drawable.ic_warning),
                    contentDescription = null,
                    tint = extended.onWarningContainer,
                    modifier = Modifier.size(14.dp),
                )
                Text(
                    text = stringResource(R.string.debt_adjust_forgive_badge),
                    style = MaterialTheme.typography.labelSmallEmphasized,
                    color = extended.onWarningContainer,
                    maxLines = 1,
                )
            }
        }

        Text(
            text = formattedCurrentRemaining,
            style = MaterialTheme.typography.displaySmallEmphasized.copy(
                fontFeatureSettings = "tnum",
            ),
            color = colorScheme.onSurface,
            maxLines = 1,
            autoSize = TextAutoSize.StepBased(
                minFontSize = 20.sp,
                maxFontSize = 36.sp,
            ),
            modifier = Modifier.fillMaxWidth(),
        )

        Text(
            text = stringResource(R.string.debt_adjust_forgive_summary),
            style = MaterialTheme.typography.bodySmall,
            color = colorScheme.onSurfaceVariant,
        )

        HorizontalDivider(
            color = colorScheme.outlineVariant.copy(alpha = 0.35f),
        )

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(24.dp),
            horizontalArrangement = Arrangement.spacedBy(spacing.inlineGap),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Surface(
                shape = CircleShape,
                color = extended.warningContainer,
                modifier = Modifier.height(24.dp),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = spacing.sm),
                    horizontalArrangement = Arrangement.spacedBy(spacing.xs),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(
                        painter = painterResource(R.drawable.ic_check),
                        contentDescription = null,
                        tint = extended.onWarningContainer,
                        modifier = Modifier.size(14.dp),
                    )
                    Text(
                        text = stringResource(R.string.debt_adjust_forgive_impact_badge),
                        style = MaterialTheme.typography.labelSmallEmphasized,
                        color = extended.onWarningContainer,
                        maxLines = 1,
                    )
                }
            }

            Text(
                text = stringResource(
                    R.string.debt_settlement_remaining_left,
                    formattedZero,
                ),
                style = MaterialTheme.typography.titleSmallEmphasized.copy(
                    fontFeatureSettings = "tnum",
                ),
                color = extended.warning,
                maxLines = 1,
                textAlign = TextAlign.End,
                modifier = Modifier.weight(1f),
            )
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun AdjustDetailsGroup(
    direction: DebtDirection,
    mode: AdjustDebtMode,
    activeAccent: Color,
    formattedDate: String,
    availableAccounts: List<Account>,
    selectedAccount: Account?,
    noteState: TextFieldState,
    locale: Locale,
    onOpenDatePicker: () -> Unit,
    onAccountSelected: (Long?) -> Unit,
) {
    val spacing = ChremaThemeDefaults.spacing
    val motionScheme = MaterialTheme.motionScheme
    val showAccountRow = (mode == AdjustDebtMode.ADD_MORE) && availableAccounts.isNotEmpty()
    val segmentedCount = if (showAccountRow) 2 else 1

    Column(
        verticalArrangement = Arrangement.spacedBy(spacing.sheetSectionGap),
    ) {
        Column {
            SegmentedListItem(
                onClick = onOpenDatePicker,
                shapes = ListItemDefaults.segmentedShapes(index = 0, count = segmentedCount),
                verticalAlignment = Alignment.CenterVertically,
                colors = ListItemDefaults.segmentedColors(
                    containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                ),
                contentPadding = spacing.listItemContentPadding,
                leadingContent = {
                    Icon(
                        painter = painterResource(R.drawable.ic_calendar_today),
                        contentDescription = null,
                        modifier = Modifier.size(20.dp),
                    )
                },
                trailingContent = {
                    Text(
                        text = formattedDate,
                        style = MaterialTheme.typography.titleSmallEmphasized.copy(
                            fontFeatureSettings = "tnum",
                        ),
                        color = activeAccent,
                    )
                },
            ) {
                Text(
                    text = stringResource(R.string.debt_adjust_date_label),
                    style = MaterialTheme.typography.titleSmallEmphasized,
                )
            }

            AnimatedVisibility(
                visible = showAccountRow,
                enter = expandVertically(motionScheme.defaultSpatialSpec()) + fadeIn(motionScheme.fastEffectsSpec()),
                exit = shrinkVertically(motionScheme.defaultSpatialSpec()) + fadeOut(motionScheme.fastEffectsSpec()),
            ) {
                Column {
                    Spacer(modifier = Modifier.height(ListItemDefaults.SegmentedGap))
                    AdjustAccountRow(
                        direction = direction,
                        activeAccent = activeAccent,
                        accounts = availableAccounts,
                        selectedAccount = selectedAccount,
                        locale = locale,
                        shapes = ListItemDefaults.segmentedShapes(index = 1, count = 2),
                        onAccountSelected = onAccountSelected,
                    )
                }
            }
        }

        OutlinedTextField(
            state = noteState,
            labelPosition = TextFieldLabelPosition.Inside(),
            label = { Text(text = stringResource(R.string.debt_adjust_note_label)) },
            placeholder = { Text(text = stringResource(R.string.debt_adjust_note_placeholder)) },
            supportingText = {
                Text(text = stringResource(R.string.debt_form_optional_supporting))
            },
            lineLimits = TextFieldLineLimits.MultiLine(minHeightInLines = 1, maxHeightInLines = 3),
            shape = OutlinedTextFieldDefaults.roundedShape,
            colors = OutlinedTextFieldDefaults.tonalColors(),
            keyboardOptions = KeyboardOptions(
                capitalization = KeyboardCapitalization.Sentences,
                imeAction = ImeAction.Done,
            ),
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun AdjustAccountRow(
    direction: DebtDirection,
    activeAccent: Color,
    accounts: List<Account>,
    selectedAccount: Account?,
    locale: Locale,
    shapes: ListItemShapes,
    onAccountSelected: (Long?) -> Unit,
) {
    val spacing = ChremaThemeDefaults.spacing
    val density = LocalDensity.current
    var anchorWidthPx by remember { mutableIntStateOf(0) }
    var expanded by remember { mutableStateOf(false) }

    val noneLabel = stringResource(R.string.debt_form_account_none)
    val noneShortLabel = stringResource(R.string.debt_settlement_account_none_short)
    val chevronRotation by animateFloatAsState(
        targetValue = if (expanded) 180f else 0f,
        animationSpec = MaterialTheme.motionScheme.fastSpatialSpec(),
        label = "adjustAccountChevron",
    )
    val totalOptions = accounts.size + 1

    Box(modifier = Modifier.fillMaxWidth()) {
        SegmentedListItem(
            onClick = { expanded = !expanded },
            shapes = shapes,
            verticalAlignment = Alignment.CenterVertically,
            colors = ListItemDefaults.segmentedColors(
                containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
            ),
            contentPadding = spacing.listItemContentPadding,
            leadingContent = {
                Icon(
                    painter = painterResource(R.drawable.ic_accounts_outlined),
                    contentDescription = null,
                    modifier = Modifier.size(20.dp),
                )
            },
            supportingContent = {
                Text(
                    text = if (selectedAccount != null) {
                        stringResource(
                            if (direction == DebtDirection.RECEIVABLE) {
                                R.string.debt_adjust_account_linked_receivable
                            } else {
                                R.string.debt_adjust_account_linked_payable
                            },
                        )
                    } else {
                        stringResource(R.string.debt_settlement_account_optional_hint)
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = if (selectedAccount != null) {
                        activeAccent
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    },
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            },
            trailingContent = {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(spacing.xs),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = selectedAccount?.name ?: noneShortLabel,
                        style = MaterialTheme.typography.titleSmallEmphasized,
                        color = if (selectedAccount != null) {
                            MaterialTheme.colorScheme.onSurface
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Icon(
                        painter = painterResource(R.drawable.ic_keyboard_arrow_down),
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier
                            .size(20.dp)
                            .graphicsLayer { rotationZ = chevronRotation },
                    )
                }
            },
            modifier = Modifier
                .fillMaxWidth()
                .onSizeChanged { size -> anchorWidthPx = size.width },
        ) {
            Text(
                text = stringResource(R.string.debt_form_account_label),
                style = MaterialTheme.typography.titleSmallEmphasized,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }

        DropdownMenuPopup(
            expanded = expanded,
            onDismissRequest = { expanded = false },
            popupPositionProvider = MenuDefaults.rememberDropdownMenuPopupPositionProvider(
                dropdownMenuAnchorPosition = MenuAnchorPosition.Below,
                offset = DpOffset(x = -spacing.dropdownMenuShadowHorizontal, y = spacing.xs),
            ),
            modifier = Modifier.padding(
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
                            onAccountSelected(null)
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
                                onAccountSelected(account.id)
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

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun AdjustConfirmButton(
    mode: AdjustDebtMode,
    palette: DebtDirectionPalette,
    isSaving: Boolean,
    onConfirm: () -> Unit,
) {
    val spacing = ChremaThemeDefaults.spacing
    val extended = ChremaThemeDefaults.extendedColors
    val motionScheme = MaterialTheme.motionScheme
    val isForgive = mode == AdjustDebtMode.FORGIVE

    val containerColor by animateColorAsState(
        targetValue = if (isForgive) extended.warning else palette.accent,
        animationSpec = motionScheme.defaultEffectsSpec(),
        label = "adjustConfirmBg",
    )
    val contentColor by animateColorAsState(
        targetValue = if (isForgive) extended.onWarning else palette.onAccent,
        animationSpec = motionScheme.defaultEffectsSpec(),
        label = "adjustConfirmFg",
    )

    Button(
        onClick = onConfirm,
        enabled = !isSaving,
        shapes = ButtonDefaults.shapesFor(ButtonDefaults.MediumContainerHeight),
        colors = ButtonDefaults.buttonColors(
            containerColor = containerColor,
            contentColor = contentColor,
        ),
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = ButtonDefaults.MediumContainerHeight),
    ) {
        AnimatedContent(
            targetState = mode,
            transitionSpec = {
                fadeIn(motionScheme.fastEffectsSpec()) togetherWith fadeOut(motionScheme.fastEffectsSpec())
            },
            label = "adjustConfirmLabel",
        ) { activeMode ->
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center,
            ) {
                Icon(
                    painter = painterResource(
                        when (activeMode) {
                            AdjustDebtMode.ADD_MORE -> R.drawable.ic_add
                            AdjustDebtMode.SET_BALANCE -> R.drawable.ic_check
                            AdjustDebtMode.FORGIVE -> R.drawable.ic_warning
                        },
                    ),
                    contentDescription = null,
                    modifier = Modifier.size(20.dp),
                )
                Spacer(modifier = Modifier.width(spacing.inlineGap))
                Text(
                    text = stringResource(
                        if (activeMode == AdjustDebtMode.FORGIVE) {
                            R.string.debt_adjust_save_forgive
                        } else {
                            R.string.debt_adjust_save
                        },
                    ),
                    style = MaterialTheme.typography.titleSmallEmphasized,
                )
            }
        }
    }
}

@Preview(
    name = "Adjust Debt Dark (Add More Large)",
    uiMode = Configuration.UI_MODE_NIGHT_YES,
)
@Composable
private fun AdjustDebtAddMoreDarkPreview() {
    ChremaTheme(darkTheme = true) {
        Surface(color = MaterialTheme.colorScheme.surfaceContainerLow) {
            AdjustDebtSheetContent(
                direction = DebtDirection.RECEIVABLE,
                counterpartyName = "Budi",
                title = "Rumah",
                currentRemaining = BigDecimal("999999999999999.00"),
                mode = AdjustDebtMode.ADD_MORE,
                amountState = rememberTextFieldState("500000.00"),
                noteState = rememberTextFieldState(),
                adjustDate = LocalDate.of(2026, 12, 30),
                availableAccounts = listOf(
                    Account(
                        id = 1L,
                        groupId = null,
                        name = "Main Checking",
                        description = "",
                        balance = BigDecimal("4250.00"),
                    ),
                ),
                selectedAccountId = null,
                hasAmountError = false,
                isSaving = false,
                locale = Locale.US,
                onModeSelected = {},
                onOpenDatePicker = {},
                onAccountSelected = {},
                onConfirm = {},
                onDismissRequest = {},
                modifier = Modifier.padding(top = 16.dp),
            )
        }
    }
}

@Preview(name = "Adjust Debt Light (Set Balance)")
@Composable
private fun AdjustDebtSetBalanceLightPreview() {
    ChremaTheme(darkTheme = false) {
        Surface(color = MaterialTheme.colorScheme.surfaceContainerLow) {
            AdjustDebtSheetContent(
                direction = DebtDirection.PAYABLE,
                counterpartyName = "Maya Chen",
                title = "Concert Tickets",
                currentRemaining = BigDecimal("180.00"),
                mode = AdjustDebtMode.SET_BALANCE,
                amountState = rememberTextFieldState("120.00"),
                noteState = rememberTextFieldState(),
                adjustDate = LocalDate.of(2026, 12, 30),
                availableAccounts = listOf(
                    Account(
                        id = 1L,
                        groupId = null,
                        name = "Savings",
                        description = "",
                        balance = BigDecimal("9200.00"),
                    ),
                ),
                selectedAccountId = null,
                hasAmountError = false,
                isSaving = false,
                locale = Locale.US,
                onModeSelected = {},
                onOpenDatePicker = {},
                onAccountSelected = {},
                onConfirm = {},
                onDismissRequest = {},
                modifier = Modifier.padding(top = 16.dp),
            )
        }
    }
}

@Preview(
    name = "Adjust Debt Dark (Forgive)",
    uiMode = Configuration.UI_MODE_NIGHT_YES,
)
@Composable
private fun AdjustDebtForgiveDarkPreview() {
    ChremaTheme(darkTheme = true) {
        Surface(color = MaterialTheme.colorScheme.surfaceContainerLow) {
            AdjustDebtSheetContent(
                direction = DebtDirection.RECEIVABLE,
                counterpartyName = "Budi",
                title = "Rumah",
                currentRemaining = BigDecimal("999999999999999.00"),
                mode = AdjustDebtMode.FORGIVE,
                amountState = rememberTextFieldState(),
                noteState = rememberTextFieldState(),
                adjustDate = LocalDate.of(2026, 12, 30),
                availableAccounts = listOf(
                    Account(
                        id = 1L,
                        groupId = null,
                        name = "Main Checking",
                        description = "",
                        balance = BigDecimal("4250.00"),
                    ),
                ),
                selectedAccountId = null,
                hasAmountError = false,
                isSaving = false,
                locale = Locale.US,
                onModeSelected = {},
                onOpenDatePicker = {},
                onAccountSelected = {},
                onConfirm = {},
                onDismissRequest = {},
                modifier = Modifier.padding(top = 16.dp),
            )
        }
    }
}
