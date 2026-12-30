package com.example.chrema.feature.debts.detail

import android.content.res.Configuration
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.material3.LinearWavyProgressIndicator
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
import androidx.compose.runtime.Immutable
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
import com.example.chrema.core.format.formatWholePercent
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
import java.math.RoundingMode
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset
import java.util.Locale

@Immutable
private data class SettlementImpactState(
    val isSettlingInFull: Boolean,
    val hasEnteredAmount: Boolean,
    val coveringPercent: String,
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun RecordSettlementBottomSheet(
    direction: DebtDirection,
    counterpartyName: String,
    title: String,
    remainingAmount: BigDecimal,
    amountState: TextFieldState,
    noteState: TextFieldState,
    settlementDate: LocalDate,
    availableAccounts: List<Account>,
    selectedAccountId: Long?,
    hasAmountError: Boolean,
    isSaving: Boolean,
    locale: Locale,
    onApplyPreset: (SettlementPreset) -> Unit,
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
        RecordSettlementSheetContent(
            direction = direction,
            counterpartyName = counterpartyName,
            title = title,
            remainingAmount = remainingAmount,
            amountState = amountState,
            noteState = noteState,
            settlementDate = settlementDate,
            availableAccounts = availableAccounts,
            selectedAccountId = selectedAccountId,
            hasAmountError = hasAmountError,
            isSaving = isSaving,
            locale = locale,
            onApplyPreset = onApplyPreset,
            onOpenDatePicker = { isDatePickerOpen = true },
            onAccountSelected = onAccountSelected,
            onConfirm = onConfirm,
            onDismissRequest = onDismissRequest,
        )
    }

    if (isDatePickerOpen) {
        val initialMillis = remember(settlementDate) {
            settlementDate.atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()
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
private fun RecordSettlementSheetContent(
    direction: DebtDirection,
    counterpartyName: String,
    title: String,
    remainingAmount: BigDecimal,
    amountState: TextFieldState,
    noteState: TextFieldState,
    settlementDate: LocalDate,
    availableAccounts: List<Account>,
    selectedAccountId: Long?,
    hasAmountError: Boolean,
    isSaving: Boolean,
    locale: Locale,
    onApplyPreset: (SettlementPreset) -> Unit,
    onOpenDatePicker: () -> Unit,
    onAccountSelected: (Long?) -> Unit,
    onConfirm: () -> Unit,
    onDismissRequest: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val spacing = ChremaThemeDefaults.spacing
    val palette = debtDirectionPalette(direction = direction)

    val currencyFormatters = rememberCurrencyInputFormatters(
        locale = locale,
        allowNegative = false,
        includeAffixes = false,
    )
    val formattedDate = remember(settlementDate, locale) {
        formatDateSkeleton(settlementDate, "yMMMd", locale)
    }
    val formattedOriginalRemaining = remember(remainingAmount, locale) {
        formatCurrency(remainingAmount, locale)
    }

    val rawInputText = amountState.text.toString()
    val parsedAmount = parseCurrencyInput(rawInputText) ?: BigDecimal.ZERO
    val remainingAfter = remainingAmount.subtract(parsedAmount).coerceAtLeast(BigDecimal.ZERO)
    val formattedRemainingAfter = remember(remainingAfter, locale) {
        formatCurrency(remainingAfter, locale)
    }

    val settlementFraction = remember(parsedAmount, remainingAmount) {
        if (remainingAmount > BigDecimal.ZERO) {
            parsedAmount.divide(remainingAmount, 4, RoundingMode.HALF_UP)
                .toFloat()
                .coerceIn(0f, 1f)
        } else {
            0f
        }
    }
    val formattedCoveringPercent = remember(settlementFraction, locale) {
        formatWholePercent(settlementFraction, locale)
    }
    val isSettlingInFull = (parsedAmount > BigDecimal.ZERO) &&
        (remainingAfter.compareTo(BigDecimal.ZERO) == 0)

    val quarterTarget = remember(remainingAmount) {
        remainingAmount.multiply(BigDecimal("0.25")).setScale(2, RoundingMode.HALF_UP)
    }
    val halfTarget = remember(remainingAmount) {
        remainingAmount.multiply(BigDecimal("0.50")).setScale(2, RoundingMode.HALF_UP)
    }
    val activePreset = when {
        parsedAmount <= BigDecimal.ZERO -> null
        parsedAmount.compareTo(remainingAmount) == 0 -> SettlementPreset.FULL
        parsedAmount.compareTo(halfTarget) == 0 -> SettlementPreset.HALF
        parsedAmount.compareTo(quarterTarget) == 0 -> SettlementPreset.QUARTER
        else -> null
    }

    val selectedAccount = remember(availableAccounts, selectedAccountId) {
        availableAccounts.firstOrNull { it.id == selectedAccountId }
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = spacing.sheetHorizontal)
            .padding(bottom = spacing.sheetBottom),
        verticalArrangement = Arrangement.spacedBy(spacing.sheetSectionGap),
    ) {
        SettlementSheetHeader(
            direction = direction,
            counterpartyName = counterpartyName,
            title = title,
            palette = palette,
            isSaving = isSaving,
            onDismissRequest = onDismissRequest,
        )

        SettlementHeroAmountCard(
            amountState = amountState,
            currencyFormatters = currencyFormatters,
            palette = palette,
            formattedOriginalRemaining = formattedOriginalRemaining,
            formattedRemainingAfter = formattedRemainingAfter,
            formattedCoveringPercent = formattedCoveringPercent,
            settlementFraction = settlementFraction,
            hasEnteredAmount = parsedAmount > BigDecimal.ZERO,
            isSettlingInFull = isSettlingInFull,
            hasAmountError = hasAmountError,
            onConfirm = onConfirm,
        )

        SettlementPresetGroup(
            activePreset = activePreset,
            palette = palette,
            onApplyPreset = onApplyPreset,
        )

        SettlementDetailsGroup(
            direction = direction,
            palette = palette,
            formattedDate = formattedDate,
            availableAccounts = availableAccounts,
            selectedAccount = selectedAccount,
            noteState = noteState,
            locale = locale,
            onOpenDatePicker = onOpenDatePicker,
            onAccountSelected = onAccountSelected,
        )

        SettlementConfirmButton(
            direction = direction,
            palette = palette,
            isSettlingInFull = isSettlingInFull,
            isSaving = isSaving,
            onConfirm = onConfirm,
        )
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun SettlementSheetHeader(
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
                text = stringResource(
                    if (direction == DebtDirection.RECEIVABLE) {
                        R.string.debt_settlement_sheet_title_receivable
                    } else {
                        R.string.debt_settlement_sheet_title_payable
                    },
                ),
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
private fun SettlementHeroAmountCard(
    amountState: TextFieldState,
    currencyFormatters: CurrencyInputFormatters,
    palette: DebtDirectionPalette,
    formattedOriginalRemaining: String,
    formattedRemainingAfter: String,
    formattedCoveringPercent: String,
    settlementFraction: Float,
    hasEnteredAmount: Boolean,
    isSettlingInFull: Boolean,
    hasAmountError: Boolean,
    onConfirm: () -> Unit,
) {
    val spacing = ChremaThemeDefaults.spacing
    val colorScheme = MaterialTheme.colorScheme
    val motionScheme = MaterialTheme.motionScheme
    var isAmountFocused by remember { mutableStateOf(false) }

    val baseSurface = colorScheme.surfaceContainerHigh
    val targetContainerColor = when {
        hasAmountError -> lerp(baseSurface, colorScheme.errorContainer, 0.45f)
        isSettlingInFull -> lerp(baseSurface, palette.container, 0.35f)
        else -> baseSurface
    }
    val containerColor by animateColorAsState(
        targetValue = targetContainerColor,
        animationSpec = motionScheme.defaultEffectsSpec(),
        label = "settlementHeroContainer",
    )

    val targetBorderColor = when {
        hasAmountError -> colorScheme.error
        isAmountFocused -> palette.accent
        isSettlingInFull -> palette.accent.copy(alpha = 0.55f)
        else -> colorScheme.outlineVariant.copy(alpha = 0.45f)
    }
    val borderColor by animateColorAsState(
        targetValue = targetBorderColor,
        animationSpec = motionScheme.fastEffectsSpec(),
        label = "settlementHeroBorder",
    )

    val animatedFraction by animateFloatAsState(
        targetValue = settlementFraction,
        animationSpec = motionScheme.defaultSpatialSpec(),
        label = "settlementProgressFraction",
    )
    val isWaveActive = (settlementFraction > 0f) && (settlementFraction < 1f)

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
        label = "settlementSymbolColor",
    )

    val spec = currencyFormatters.spec
    val symbol = spec.currencySymbol
    val isPrefix = spec.isPrefixCurrency

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.extraLarge,
        color = containerColor,
        border = BorderStroke(
            width = if (isAmountFocused || hasAmountError) 1.5.dp else 1.dp,
            color = borderColor,
        ),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(spacing.heroCardPadding),
            verticalArrangement = Arrangement.spacedBy(spacing.cardContentGap),
        ) {
            val hasRawAmountText = amountState.text.isNotEmpty()
            val clearButtonScale by animateFloatAsState(
                targetValue = if (hasRawAmountText) 1f else 0.72f,
                animationSpec = motionScheme.fastSpatialSpec(),
                label = "settlementClearScale",
            )
            val clearButtonAlpha by animateFloatAsState(
                targetValue = if (hasRawAmountText) 1f else 0f,
                animationSpec = motionScheme.fastEffectsSpec(),
                label = "settlementClearAlpha",
            )
            val clearAmountLabel = stringResource(R.string.debt_settlement_clear_amount)

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(spacing.inlineGap),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = stringResource(R.string.debt_settlement_amount_label),
                    style = MaterialTheme.typography.labelLargeEmphasized,
                    color = if (hasAmountError) colorScheme.error else colorScheme.onSurfaceVariant,
                )

                Text(
                    text = stringResource(
                        R.string.debt_settlement_of_remaining,
                        formattedOriginalRemaining,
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
                    .onFocusChanged { focusState -> isAmountFocused = focusState.isFocused },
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
                        text = stringResource(R.string.debt_settlement_amount_error),
                        style = MaterialTheme.typography.bodySmallEmphasized,
                        color = colorScheme.error,
                    )
                }
            }

            HorizontalDivider(
                color = colorScheme.outlineVariant.copy(alpha = 0.35f),
            )

            Column(
                verticalArrangement = Arrangement.spacedBy(spacing.sm),
            ) {
                LinearWavyProgressIndicator(
                    progress = { animatedFraction },
                    color = palette.accent,
                    trackColor = colorScheme.surfaceContainerHighest,
                    waveSpeed = if (isWaveActive) 10.dp else 0.dp,
                    modifier = Modifier.fillMaxWidth(),
                )

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(24.dp),
                    horizontalArrangement = Arrangement.spacedBy(spacing.inlineGap),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    AnimatedContent(
                        targetState = SettlementImpactState(
                            isSettlingInFull = isSettlingInFull,
                            hasEnteredAmount = hasEnteredAmount,
                            coveringPercent = formattedCoveringPercent,
                        ),
                        transitionSpec = {
                            (fadeIn(motionScheme.fastEffectsSpec()) + scaleIn(
                                initialScale = 0.94f,
                                animationSpec = motionScheme.fastSpatialSpec(),
                            )) togetherWith fadeOut(motionScheme.fastEffectsSpec())
                        },
                        contentAlignment = Alignment.CenterStart,
                        modifier = Modifier.height(24.dp),
                        label = "settlementImpactStatus",
                    ) { impact ->
                        when {
                            impact.isSettlingInFull -> {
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
                                            text = stringResource(R.string.debt_settlement_settled_badge),
                                            style = MaterialTheme.typography.labelSmallEmphasized,
                                            color = palette.onContainer,
                                            maxLines = 1,
                                        )
                                    }
                                }
                            }

                            impact.hasEnteredAmount -> {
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
                                            text = stringResource(
                                                R.string.debt_settlement_covering_percent,
                                                impact.coveringPercent,
                                            ),
                                            style = MaterialTheme.typography.labelSmallEmphasized.copy(
                                                fontFeatureSettings = "tnum",
                                            ),
                                            color = palette.accent,
                                            maxLines = 1,
                                        )
                                    }
                                }
                            }

                            else -> {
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
                                            text = stringResource(R.string.debt_settlement_remaining_after_label),
                                            style = MaterialTheme.typography.labelSmallEmphasized,
                                            color = colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                        )
                                    }
                                }
                            }
                        }
                    }

                    Text(
                        text = stringResource(
                            R.string.debt_settlement_remaining_left,
                            formattedRemainingAfter,
                        ),
                        style = MaterialTheme.typography.titleSmallEmphasized.copy(
                            fontFeatureSettings = "tnum",
                        ),
                        color = if (isSettlingInFull) palette.accent else colorScheme.onSurface,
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
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun SettlementPresetGroup(
    activePreset: SettlementPreset?,
    palette: DebtDirectionPalette,
    onApplyPreset: (SettlementPreset) -> Unit,
) {
    val spacing = ChremaThemeDefaults.spacing
    val presets = remember { SettlementPreset.entries }
    val presetLabels = presets.map { preset ->
        stringResource(
            when (preset) {
                SettlementPreset.QUARTER -> R.string.debt_settlement_preset_25
                SettlementPreset.HALF -> R.string.debt_settlement_preset_50
                SettlementPreset.FULL -> R.string.debt_settlement_preset_full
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
        modifier = Modifier.fillMaxWidth(),
    ) {
        presets.forEachIndexed { index, preset ->
            val label = presetLabels[index]
            val isChecked = activePreset == preset
            val shapes = when (index) {
                0 -> leadingShapes
                presets.lastIndex -> trailingShapes
                else -> middleShapes
            }
            customItem(
                buttonGroupContent = {
                    val interactionSource = remember { MutableInteractionSource() }
                    FilledTonalToggleButton(
                        checked = isChecked,
                        onCheckedChange = { onApplyPreset(preset) },
                        buttonSize = ToggleButtonSize.Small,
                        shapes = shapes,
                        colors = FilledTonalToggleButtonDefaults.colors(
                            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                            contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                            checkedContainerColor = palette.container,
                            checkedContentColor = palette.onContainer,
                        ),
                        contentPadding = PaddingValues(
                            horizontal = spacing.sm,
                            vertical = spacing.none,
                        ),
                        icon = if (isChecked && (preset == SettlementPreset.FULL)) {
                            {
                                Icon(
                                    painter = painterResource(R.drawable.ic_check),
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp),
                                )
                            }
                        } else {
                            null
                        },
                        interactionSource = interactionSource,
                        modifier = Modifier
                            .weight(if (preset == SettlementPreset.FULL) 1.6f else 1f)
                            .animateWidth(
                                interactionSource = interactionSource,
                                compressionLimit = spacing.xxs,
                            ),
                    ) {
                        Text(
                            text = label,
                            style = if (isChecked) {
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
                            onApplyPreset(preset)
                            state.dismiss()
                        },
                    )
                },
            )
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun SettlementDetailsGroup(
    direction: DebtDirection,
    palette: DebtDirectionPalette,
    formattedDate: String,
    availableAccounts: List<Account>,
    selectedAccount: Account?,
    noteState: TextFieldState,
    locale: Locale,
    onOpenDatePicker: () -> Unit,
    onAccountSelected: (Long?) -> Unit,
) {
    val spacing = ChremaThemeDefaults.spacing
    val hasAccounts = availableAccounts.isNotEmpty()
    val segmentedCount = if (hasAccounts) 2 else 1

    Column(
        verticalArrangement = Arrangement.spacedBy(spacing.sheetSectionGap),
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(ListItemDefaults.SegmentedGap),
        ) {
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
                        color = palette.accent,
                    )
                },
            ) {
                Text(
                    text = stringResource(R.string.debt_settlement_date_label),
                    style = MaterialTheme.typography.titleSmallEmphasized,
                )
            }

            if (hasAccounts) {
                SettlementAccountRow(
                    direction = direction,
                    palette = palette,
                    accounts = availableAccounts,
                    selectedAccount = selectedAccount,
                    locale = locale,
                    shapes = ListItemDefaults.segmentedShapes(index = 1, count = segmentedCount),
                    onAccountSelected = onAccountSelected,
                )
            }
        }

        OutlinedTextField(
            state = noteState,
            labelPosition = TextFieldLabelPosition.Inside(),
            label = { Text(text = stringResource(R.string.debt_settlement_note_label)) },
            placeholder = { Text(text = stringResource(R.string.debt_settlement_note_placeholder)) },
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
private fun SettlementAccountRow(
    direction: DebtDirection,
    palette: DebtDirectionPalette,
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
        label = "settlementAccountChevron",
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
                                R.string.debt_settlement_account_linked_receivable
                            } else {
                                R.string.debt_settlement_account_linked_payable
                            },
                        )
                    } else {
                        stringResource(R.string.debt_settlement_account_optional_hint)
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = if (selectedAccount != null) {
                        palette.accent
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
                text = stringResource(
                    if (direction == DebtDirection.RECEIVABLE) {
                        R.string.debt_settlement_account_label_receivable
                    } else {
                        R.string.debt_settlement_account_label_payable
                    },
                ),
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
private fun SettlementConfirmButton(
    direction: DebtDirection,
    palette: DebtDirectionPalette,
    isSettlingInFull: Boolean,
    isSaving: Boolean,
    onConfirm: () -> Unit,
) {
    val spacing = ChremaThemeDefaults.spacing
    val motionScheme = MaterialTheme.motionScheme
    val containerColor by animateColorAsState(
        targetValue = palette.accent,
        animationSpec = motionScheme.defaultEffectsSpec(),
        label = "settlementConfirmBg",
    )
    val contentColor by animateColorAsState(
        targetValue = palette.onAccent,
        animationSpec = motionScheme.defaultEffectsSpec(),
        label = "settlementConfirmFg",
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
            targetState = isSettlingInFull,
            transitionSpec = {
                fadeIn(motionScheme.fastEffectsSpec()) togetherWith fadeOut(motionScheme.fastEffectsSpec())
            },
            label = "settlementConfirmLabel",
        ) { full ->
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center,
            ) {
                Icon(
                    painter = painterResource(
                        if (full) R.drawable.ic_check else direction.iconRes(),
                    ),
                    contentDescription = null,
                    modifier = Modifier.size(20.dp),
                )
                Spacer(modifier = Modifier.width(spacing.inlineGap))
                Text(
                    text = stringResource(
                        when {
                            full -> R.string.debt_settlement_preset_full
                            direction == DebtDirection.RECEIVABLE -> R.string.debt_settlement_save_receivable
                            else -> R.string.debt_settlement_save_payable
                        },
                    ),
                    style = MaterialTheme.typography.titleSmallEmphasized,
                )
            }
        }
    }
}

@Preview(
    name = "Record Collection Dark (Large Amount)",
    uiMode = Configuration.UI_MODE_NIGHT_YES,
)
@Composable
private fun RecordCollectionLargeDarkPreview() {
    ChremaTheme(darkTheme = true) {
        Surface(color = MaterialTheme.colorScheme.surfaceContainerLow) {
            RecordSettlementSheetContent(
                direction = DebtDirection.RECEIVABLE,
                counterpartyName = "Budi",
                title = "Rumah",
                remainingAmount = BigDecimal("999999999999999.00"),
                amountState = rememberTextFieldState("249999999999999.75"),
                noteState = rememberTextFieldState(),
                settlementDate = LocalDate.of(2026, 12, 30),
                availableAccounts = listOf(
                    Account(
                        id = 1L,
                        groupId = null,
                        name = "Main Checking",
                        description = "",
                        balance = BigDecimal("4250.00"),
                    ),
                ),
                selectedAccountId = 1L,
                hasAmountError = false,
                isSaving = false,
                locale = Locale.US,
                onApplyPreset = {},
                onOpenDatePicker = {},
                onAccountSelected = {},
                onConfirm = {},
                onDismissRequest = {},
                modifier = Modifier.padding(top = 16.dp),
            )
        }
    }
}

@Preview(name = "Record Collection Light (Full Settlement)")
@Composable
private fun RecordCollectionFullLightPreview() {
    ChremaTheme(darkTheme = false) {
        Surface(color = MaterialTheme.colorScheme.surfaceContainerLow) {
            RecordSettlementSheetContent(
                direction = DebtDirection.RECEIVABLE,
                counterpartyName = "Alex Rivera",
                title = "Tokyo Flight Split",
                remainingAmount = BigDecimal("320.00"),
                amountState = rememberTextFieldState("320.00"),
                noteState = rememberTextFieldState(),
                settlementDate = LocalDate.of(2026, 12, 30),
                availableAccounts = listOf(
                    Account(
                        id = 1L,
                        groupId = null,
                        name = "Checking",
                        description = "",
                        balance = BigDecimal("1840.50"),
                    ),
                ),
                selectedAccountId = null,
                hasAmountError = false,
                isSaving = false,
                locale = Locale.US,
                onApplyPreset = {},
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
    name = "Record Repayment Dark",
    uiMode = Configuration.UI_MODE_NIGHT_YES,
)
@Composable
private fun RecordRepaymentDarkPreview() {
    ChremaTheme(darkTheme = true) {
        Surface(color = MaterialTheme.colorScheme.surfaceContainerLow) {
            RecordSettlementSheetContent(
                direction = DebtDirection.PAYABLE,
                counterpartyName = "Maya Chen",
                title = "Concert Tickets",
                remainingAmount = BigDecimal("180.00"),
                amountState = rememberTextFieldState("90.00"),
                noteState = rememberTextFieldState("Sent via instant transfer"),
                settlementDate = LocalDate.of(2026, 12, 30),
                availableAccounts = listOf(
                    Account(
                        id = 1L,
                        groupId = null,
                        name = "Savings",
                        description = "",
                        balance = BigDecimal("9200.00"),
                    ),
                ),
                selectedAccountId = 1L,
                hasAmountError = false,
                isSaving = false,
                locale = Locale.US,
                onApplyPreset = {},
                onOpenDatePicker = {},
                onAccountSelected = {},
                onConfirm = {},
                onDismissRequest = {},
                modifier = Modifier.padding(top = 16.dp),
            )
        }
    }
}
