package com.example.chrema.feature.budgets

import android.content.res.Configuration
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ButtonGroup
import androidx.compose.material3.ButtonGroupDefaults
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilledTonalToggleButton
import androidx.compose.material3.FilledTonalToggleButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.SegmentedListItem
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderState
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextFieldLabelPosition
import androidx.compose.material3.ToggleButtonSize
import androidx.compose.material3.getSelectedDate
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation3.runtime.EntryProviderScope
import androidx.navigation3.runtime.NavKey
import com.example.chrema.R
import com.example.chrema.core.format.LocaleCurrencyFormatSpec
import com.example.chrema.core.format.LocaleCurrencyOutputTransformation
import com.example.chrema.core.format.formatCurrency
import com.example.chrema.data.local.entity.BudgetAccentTone
import com.example.chrema.data.local.entity.BudgetPeriod
import com.example.chrema.data.repository.TransactionCategory
import com.example.chrema.data.repository.TransactionType
import com.example.chrema.feature.transactions.ManageCategoryNameError
import com.example.chrema.navigation.AddBudgetNavKey
import com.example.chrema.navigation.EditBudgetNavKey
import com.example.chrema.ui.ChremaTopAppBar
import com.example.chrema.ui.theme.ChremaTheme
import com.example.chrema.ui.theme.ChremaThemeDefaults
import java.math.BigDecimal
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.Year
import java.time.YearMonth
import java.time.format.TextStyle
import java.util.Locale
import kotlin.math.roundToInt

fun EntryProviderScope<NavKey>.addBudgetEntry(
    onNavigateBack: () -> Unit,
) {
    entry<AddBudgetNavKey> { (initialCategoryId, initialAmountText) ->
        BudgetFormRoute(
            editingBudgetId = null,
            initialCategoryId = initialCategoryId,
            initialAmountText = initialAmountText,
            onNavigateBack = onNavigateBack,
        )
    }
}

fun EntryProviderScope<NavKey>.editBudgetEntry(
    onNavigateBack: () -> Unit,
) {
    entry<EditBudgetNavKey> { (budgetId) ->
        BudgetFormRoute(
            editingBudgetId = budgetId,
            initialCategoryId = null,
            initialAmountText = null,
            onNavigateBack = onNavigateBack,
        )
    }
}

@Composable
private fun BudgetFormRoute(
    editingBudgetId: Long?,
    initialCategoryId: Long?,
    initialAmountText: String?,
    onNavigateBack: () -> Unit,
) {
    val formViewModel: AddBudgetViewModel = viewModel(
        factory = AddBudgetViewModel.factory(
            editingBudgetId = editingBudgetId,
            initialCategoryId = initialCategoryId,
            initialAmountText = initialAmountText,
        ),
    )
    val uiState by formViewModel.uiState.collectAsStateWithLifecycle()

    LaunchedEffect(uiState.isSaved) {
        if (uiState.isSaved) {
            onNavigateBack()
        }
    }

    AddBudgetScreen(
        uiState = uiState,
        nameState = formViewModel.nameState,
        amountState = formViewModel.amountState,
        noteState = formViewModel.noteState,
        newCategoryNameState = formViewModel.newCategoryNameState,
        onNavigateBack = onNavigateBack,
        onPeriodSelected = formViewModel::onPeriodSelected,
        onWeeklyResetDaySelected = formViewModel::onWeeklyResetDaySelected,
        onMonthlyResetDaySelected = formViewModel::onMonthlyResetDaySelected,
        onYearlyResetDateSelected = formViewModel::onYearlyResetDateSelected,
        onScopeModeSelected = formViewModel::onScopeModeSelected,
        onToggleCategory = formViewModel::onToggleCategory,
        onApplySuggestedAmount = formViewModel::onApplySuggestedAmount,
        onRolloverChanged = formViewModel::onRolloverChanged,
        onAlertThresholdChanged = formViewModel::onAlertThresholdChanged,
        onAccentToneSelected = formViewModel::onAccentToneSelected,
        onCustomAccentColorSelected = formViewModel::onCustomAccentColorSelected,
        onOpenCreateCategoryDialog = formViewModel::onOpenCreateCategoryDialog,
        onDismissCreateCategoryDialog = formViewModel::onDismissCreateCategoryDialog,
        onConfirmCreateCategory = formViewModel::onConfirmCreateCategory,
        onSaveBudget = formViewModel::onSaveBudget,
    )
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun AddBudgetScreen(
    uiState: AddBudgetUiState,
    nameState: TextFieldState,
    amountState: TextFieldState,
    noteState: TextFieldState,
    newCategoryNameState: TextFieldState,
    onNavigateBack: () -> Unit,
    onPeriodSelected: (BudgetPeriod) -> Unit,
    onWeeklyResetDaySelected: (Int) -> Unit,
    onMonthlyResetDaySelected: (Int) -> Unit,
    onYearlyResetDateSelected: (Int, Int) -> Unit,
    onScopeModeSelected: (Boolean) -> Unit,
    onToggleCategory: (TransactionCategory) -> Unit,
    onApplySuggestedAmount: (BigDecimal) -> Unit,
    onRolloverChanged: (Boolean) -> Unit,
    onAlertThresholdChanged: (Int) -> Unit,
    onAccentToneSelected: (BudgetAccentTone) -> Unit,
    onCustomAccentColorSelected: (Int) -> Unit,
    onOpenCreateCategoryDialog: () -> Unit,
    onDismissCreateCategoryDialog: () -> Unit,
    onConfirmCreateCategory: () -> Unit,
    onSaveBudget: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val spacing = ChremaThemeDefaults.spacing
    val scrollState = rememberScrollState()
    val isScrolled by remember { derivedStateOf { scrollState.value > 0 } }
    var isMonthlyResetSheetOpen by rememberSaveable { mutableStateOf(value = false) }
    var isYearlyResetSheetOpen by rememberSaveable { mutableStateOf(value = false) }
    var isColorPickerOpen by rememberSaveable { mutableStateOf(value = false) }

    val configuration = LocalConfiguration.current
    val locale = remember(configuration) {
        val configLocale = configuration.locales[0]
        if ((configLocale != null) && configLocale.country.isNotEmpty()) {
            configLocale
        } else {
            Locale.getDefault()
        }
    }
    val currencySpec = remember(locale) { LocaleCurrencyFormatSpec.forLocale(locale) }
    val currencyInputTransformation = remember(currencySpec) {
        BudgetPositiveCurrencyInputTransformation(currencySpec)
    }
    val currencyOutputTransformation = remember(currencySpec) {
        LocaleCurrencyOutputTransformation(
            spec = currencySpec,
            includeAffixes = false,
        )
    }
    val zeroPlaceholder = remember(currencySpec) {
        if (currencySpec.maxFractionDigits > 0) {
            "0${currencySpec.decimalSeparator}${"0".repeat(currencySpec.maxFractionDigits)}"
        } else {
            "0"
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .imePadding(),
    ) {
        ChremaTopAppBar(
            title = stringResource(
                if (uiState.isEditMode) R.string.edit_budget_title else R.string.add_budget_title,
            ),
            isScrolled = isScrolled,
            onNavigateBack = onNavigateBack,
        )

        if (uiState.isLoadingBudget) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentAlignment = Alignment.Center,
            ) {
                LoadingIndicator()
            }
        } else {
            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .verticalScroll(scrollState)
                    .padding(
                        horizontal = spacing.screenHorizontal,
                        vertical = spacing.screenTop,
                    ),
                verticalArrangement = Arrangement.spacedBy(spacing.sectionGap),
            ) {
                // Amount input hero section
                Column(verticalArrangement = Arrangement.spacedBy(spacing.sm)) {
                    OutlinedTextField(
                        state = amountState,
                        modifier = Modifier.fillMaxWidth(),
                        labelPosition = TextFieldLabelPosition.Inside(),
                        label = { Text(text = stringResource(R.string.budget_form_amount_label)) },
                        placeholder = {
                            Text(
                                text = zeroPlaceholder,
                                style = MaterialTheme.typography.headlineSmall.copy(
                                    fontFeatureSettings = "tnum",
                                ),
                            )
                        },
                        prefix = if (currencySpec.currencySymbol.isNotEmpty()) {
                            {
                                Text(
                                    text = currencySpec.currencySymbol,
                                    style = MaterialTheme.typography.headlineSmallEmphasized,
                                    modifier = Modifier.padding(end = spacing.compactGap),
                                )
                            }
                        } else {
                            null
                        },
                        isError = uiState.amountError != null,
                        supportingText = uiState.amountError?.let {
                            { Text(text = stringResource(R.string.budget_form_amount_error_invalid)) }
                        },
                        textStyle = MaterialTheme.typography.headlineSmallEmphasized.copy(
                            fontFeatureSettings = "tnum",
                        ),
                        lineLimits = TextFieldLineLimits.SingleLine,
                        inputTransformation = currencyInputTransformation,
                        outputTransformation = currencyOutputTransformation,
                        keyboardOptions = KeyboardOptions(
                            keyboardType = KeyboardType.Decimal,
                            imeAction = ImeAction.Next,
                        ),
                        shape = OutlinedTextFieldDefaults.roundedShape,
                        colors = OutlinedTextFieldDefaults.tonalColors(),
                    )

                    if (uiState.suggestedAmounts.isNotEmpty()) {
                        Text(
                            text = uiState.recentSpendEstimate?.let { recent ->
                                stringResource(
                                    R.string.budget_form_suggested_recent,
                                    formatCurrency(amount = recent, locale = locale),
                                )
                            } ?: stringResource(R.string.budget_form_suggested_amounts),
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontFeatureSettings = "tnum",
                            ),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )

                        ButtonGroup(
                            overflowIndicator = { menuState ->
                                ButtonGroupDefaults.OverflowIndicator(menuState = menuState)
                            },
                            horizontalArrangement = Arrangement.spacedBy(spacing.sm),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            uiState.suggestedAmounts.forEach { suggested ->
                                val formatted = formatCurrency(amount = suggested, locale = locale)
                                customItem(
                                    buttonGroupContent = {
                                        val interactionSource = remember { MutableInteractionSource() }
                                        FilledTonalButton(
                                            onClick = { onApplySuggestedAmount(suggested) },
                                            shapes = ButtonDefaults.shapesFor(
                                                ButtonDefaults.ExtraSmallContainerHeight,
                                            ),
                                            contentPadding = PaddingValues(
                                                horizontal = spacing.md,
                                                vertical = spacing.xs,
                                            ),
                                            interactionSource = interactionSource,
                                            modifier = Modifier
                                                .weight(1f)
                                                .heightIn(min = ButtonDefaults.ExtraSmallContainerHeight)
                                                .animateWidth(
                                                    interactionSource = interactionSource,
                                                    compressionLimit = spacing.sm,
                                                ),
                                        ) {
                                            Text(
                                                text = formatted,
                                                style = MaterialTheme.typography.labelMediumEmphasized.copy(
                                                    fontFeatureSettings = "tnum",
                                                ),
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                            )
                                        }
                                    },
                                    menuContent = { state ->
                                        DropdownMenuItem(
                                            text = { Text(text = formatted) },
                                            onClick = {
                                                onApplySuggestedAmount(suggested)
                                                state.dismiss()
                                            },
                                        )
                                    },
                                )
                            }
                        }
                    }
                }

                // Budget Name
                OutlinedTextField(
                    state = nameState,
                    modifier = Modifier.fillMaxWidth(),
                    labelPosition = TextFieldLabelPosition.Inside(),
                    label = { Text(text = stringResource(R.string.budget_form_name_label)) },
                    placeholder = { Text(text = stringResource(R.string.budget_form_name_placeholder)) },
                    isError = uiState.nameError != null,
                    supportingText = uiState.nameError?.let {
                        { Text(text = stringResource(R.string.budget_form_name_error_blank)) }
                    },
                    lineLimits = TextFieldLineLimits.SingleLine,
                    keyboardOptions = KeyboardOptions(
                        capitalization = KeyboardCapitalization.Words,
                        imeAction = ImeAction.Next,
                    ),
                    shape = OutlinedTextFieldDefaults.roundedShape,
                    colors = OutlinedTextFieldDefaults.tonalColors(),
                )

                // Period Cadence expressive connected ButtonGroup
                Column(verticalArrangement = Arrangement.spacedBy(spacing.formLabelGap)) {
                    Text(
                        text = stringResource(R.string.budget_form_period_label),
                        style = MaterialTheme.typography.titleSmallEmphasized,
                        color = MaterialTheme.colorScheme.onSurface,
                    )

                    val periods = BudgetPeriod.entries
                    ButtonGroup(
                        overflowIndicator = { menuState ->
                            ButtonGroupDefaults.OverflowIndicator(menuState = menuState)
                        },
                        horizontalArrangement = Arrangement.spacedBy(
                            ButtonGroupDefaults.ConnectedSpaceBetween,
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .selectableGroup(),
                    ) {
                        periods.forEachIndexed { index, period ->
                            val isSelected = uiState.period == period
                            customItem(
                                buttonGroupContent = {
                                    val interactionSource = remember { MutableInteractionSource() }
                                    val shapes = when (index) {
                                        0 -> ButtonGroupDefaults.connectedLeadingButtonShapes()
                                        periods.lastIndex -> ButtonGroupDefaults.connectedTrailingButtonShapes()
                                        else -> ButtonGroupDefaults.connectedMiddleButtonShapes()
                                    }
                                    FilledTonalToggleButton(
                                        checked = isSelected,
                                        onCheckedChange = { checked ->
                                            if (checked) onPeriodSelected(period)
                                        },
                                        buttonSize = ToggleButtonSize.Small,
                                        shapes = shapes,
                                        contentPadding = PaddingValues(
                                            horizontal = spacing.xs,
                                            vertical = spacing.none,
                                        ),
                                        interactionSource = interactionSource,
                                        modifier = Modifier
                                            .weight(1f)
                                            .animateWidth(
                                                interactionSource = interactionSource,
                                                compressionLimit = spacing.xs,
                                            )
                                            .semantics { role = Role.RadioButton },
                                    ) {
                                        Text(
                                            text = stringResource(period.labelRes()),
                                            style = MaterialTheme.typography.labelMediumEmphasized,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }
                                },
                                menuContent = { state ->
                                    DropdownMenuItem(
                                        text = { Text(text = stringResource(period.labelRes())) },
                                        onClick = {
                                            onPeriodSelected(period)
                                            state.dismiss()
                                        },
                                    )
                                },
                            )
                        }
                    }

                    AnimatedVisibility(
                        visible = uiState.period != BudgetPeriod.DAILY,
                        enter = expandVertically(
                            animationSpec = MaterialTheme.motionScheme.defaultSpatialSpec(),
                        ) + fadeIn(
                            animationSpec = MaterialTheme.motionScheme.defaultEffectsSpec(),
                        ),
                        exit = shrinkVertically(
                            animationSpec = MaterialTheme.motionScheme.fastSpatialSpec(),
                        ) + fadeOut(
                            animationSpec = MaterialTheme.motionScheme.fastEffectsSpec(),
                        ),
                    ) {
                        val contentFadeSpec = MaterialTheme.motionScheme.fastEffectsSpec<Float>()
                        AnimatedContent(
                            targetState = uiState.period,
                            transitionSpec = {
                                fadeIn(animationSpec = contentFadeSpec) togetherWith
                                    fadeOut(animationSpec = contentFadeSpec)
                            },
                            label = "budgetResetDateSelector",
                            modifier = Modifier.padding(top = spacing.sm),
                        ) { period ->
                            when (period) {
                                BudgetPeriod.DAILY -> Unit

                                BudgetPeriod.WEEKLY -> WeeklyResetDayPicker(
                                    selectedDayOfWeek = uiState.weeklyResetDayOfWeek,
                                    locale = locale,
                                    onSelectDayOfWeek = onWeeklyResetDaySelected,
                                )

                                BudgetPeriod.MONTHLY -> MonthlyResetDateRow(
                                    selectedDay = uiState.monthlyResetDay,
                                    onClick = { isMonthlyResetSheetOpen = true },
                                )

                                BudgetPeriod.YEARLY -> YearlyResetDateRow(
                                    selectedMonth = uiState.yearlyResetMonth,
                                    selectedDay = uiState.yearlyResetDay,
                                    locale = locale,
                                    onClick = { isYearlyResetSheetOpen = true },
                                )
                            }
                        }
                    }
                }

                // Scope Selection: All Expenses vs Selected Categories
                Column(verticalArrangement = Arrangement.spacedBy(spacing.sm)) {
                    Text(
                        text = stringResource(R.string.budget_form_scope_label),
                        style = MaterialTheme.typography.titleSmallEmphasized,
                        color = MaterialTheme.colorScheme.onSurface,
                    )

                    Column(verticalArrangement = Arrangement.spacedBy(spacing.segmentedItemGap)) {
                        SegmentedListItem(
                            selected = !uiState.isAllExpenses,
                            onClick = { onScopeModeSelected(false) },
                            shapes = ListItemDefaults.segmentedShapes(index = 0, count = 2),
                            colors = ListItemDefaults.segmentedColors(
                                containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                                selectedContainerColor = MaterialTheme.colorScheme.secondaryContainer,
                                selectedContentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                                selectedSupportingContentColor = MaterialTheme.colorScheme.onSecondaryContainer.copy(
                                    alpha = 0.8f,
                                ),
                            ),
                            contentPadding = spacing.listItemContentPadding,
                            supportingContent = {
                                Text(
                                    text = stringResource(R.string.budget_form_scope_categories_subtitle),
                                    style = MaterialTheme.typography.bodySmall,
                                )
                            },
                            trailingContent = {
                                if (!uiState.isAllExpenses) {
                                    Icon(
                                        painter = painterResource(R.drawable.ic_check),
                                        contentDescription = null,
                                        modifier = Modifier.size(20.dp),
                                    )
                                }
                            },
                        ) {
                            Text(
                                text = stringResource(R.string.budget_form_scope_categories),
                                style = MaterialTheme.typography.titleSmallEmphasized,
                            )
                        }

                        SegmentedListItem(
                            selected = uiState.isAllExpenses,
                            onClick = { onScopeModeSelected(true) },
                            shapes = ListItemDefaults.segmentedShapes(index = 1, count = 2),
                            colors = ListItemDefaults.segmentedColors(
                                containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                                selectedContainerColor = MaterialTheme.colorScheme.secondaryContainer,
                                selectedContentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                                selectedSupportingContentColor = MaterialTheme.colorScheme.onSecondaryContainer.copy(
                                    alpha = 0.8f,
                                ),
                            ),
                            contentPadding = spacing.listItemContentPadding,
                            supportingContent = {
                                Text(
                                    text = stringResource(R.string.budget_form_scope_all_expenses_subtitle),
                                    style = MaterialTheme.typography.bodySmall,
                                )
                            },
                            trailingContent = {
                                if (uiState.isAllExpenses) {
                                    Icon(
                                        painter = painterResource(R.drawable.ic_check),
                                        contentDescription = null,
                                        modifier = Modifier.size(20.dp),
                                    )
                                }
                            },
                        ) {
                            Text(
                                text = stringResource(R.string.budget_form_scope_all_expenses),
                                style = MaterialTheme.typography.titleSmallEmphasized,
                            )
                        }
                    }

                    if (!uiState.isAllExpenses) {
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(spacing.sm),
                            verticalArrangement = Arrangement.spacedBy(spacing.xs),
                            modifier = Modifier.padding(top = spacing.xs),
                        ) {
                            uiState.availableCategories.forEach { category ->
                                val selected = category.id in uiState.selectedCategoryIds
                                FilterChip(
                                    selected = selected,
                                    onClick = { onToggleCategory(category) },
                                    label = { Text(text = category.name) },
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
                                )
                            }

                            FilledTonalButton(
                                onClick = onOpenCreateCategoryDialog,
                                shapes = ButtonDefaults.shapesFor(ButtonDefaults.ExtraSmallContainerHeight),
                                contentPadding = PaddingValues(
                                    horizontal = spacing.md,
                                    vertical = spacing.xs,
                                ),
                                modifier = Modifier.heightIn(min = ButtonDefaults.ExtraSmallContainerHeight),
                            ) {
                                Text(
                                    text = stringResource(R.string.budget_form_categories_new),
                                    style = MaterialTheme.typography.labelMediumEmphasized,
                                )
                            }
                        }

                        if (uiState.scopeError != null) {
                            Text(
                                text = stringResource(R.string.budget_form_categories_error_required),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.error,
                                modifier = Modifier.padding(start = spacing.xs),
                            )
                        }
                    }
                }

                // Smart Rules (Rollover + Alert Threshold)
                Column(verticalArrangement = Arrangement.spacedBy(spacing.sm)) {
                    Text(
                        text = stringResource(R.string.budget_form_smart_rules_label),
                        style = MaterialTheme.typography.titleSmallEmphasized,
                        color = MaterialTheme.colorScheme.onSurface,
                    )

                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(22.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(spacing.cardContentPadding),
                            verticalArrangement = Arrangement.spacedBy(spacing.lg),
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(spacing.md),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Icon(
                                    painter = painterResource(R.drawable.ic_autorenew),
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                )
                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(spacing.xxs),
                                ) {
                                    Text(
                                        text = stringResource(R.string.budget_form_rollover_title),
                                        style = MaterialTheme.typography.titleSmallEmphasized,
                                        color = MaterialTheme.colorScheme.onSurface,
                                    )
                                    Text(
                                        text = stringResource(R.string.budget_form_rollover_subtitle),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                                Switch(
                                    checked = uiState.rolloverEnabled,
                                    onCheckedChange = onRolloverChanged,
                                    thumbContent = {
                                        Icon(
                                            painter = painterResource(
                                                if (uiState.rolloverEnabled) {
                                                    R.drawable.ic_check
                                                } else {
                                                    R.drawable.ic_close
                                                },
                                            ),
                                            contentDescription = null,
                                            modifier = Modifier.size(SwitchDefaults.IconSize),
                                        )
                                    },
                                )
                            }

                            HorizontalDivider(
                                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f),
                            )

                            Column(verticalArrangement = Arrangement.spacedBy(spacing.xs)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Row(
                                        horizontalArrangement = Arrangement.spacedBy(spacing.sm),
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Icon(
                                            painter = painterResource(R.drawable.ic_notifications),
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.tertiary,
                                        )
                                        Text(
                                            text = stringResource(R.string.budget_form_threshold_title),
                                            style = MaterialTheme.typography.titleSmallEmphasized,
                                            color = MaterialTheme.colorScheme.onSurface,
                                        )
                                    }

                                    Surface(
                                        shape = CircleShape,
                                        color = MaterialTheme.colorScheme.tertiaryContainer,
                                    ) {
                                        Text(
                                            text = "${uiState.alertThresholdPercent}%",
                                            style = MaterialTheme.typography.labelMediumEmphasized.copy(
                                                fontFeatureSettings = "tnum",
                                            ),
                                            color = MaterialTheme.colorScheme.onTertiaryContainer,
                                            modifier = Modifier.padding(
                                                horizontal = spacing.badgeHorizontal,
                                                vertical = spacing.xs,
                                            ),
                                        )
                                    }
                                }

                                Text(
                                    text = stringResource(
                                        R.string.budget_form_threshold_subtitle,
                                        uiState.alertThresholdPercent,
                                    ),
                                    style = MaterialTheme.typography.bodySmall.copy(
                                        fontFeatureSettings = "tnum",
                                    ),
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )

                                val thresholdSliderState = remember {
                                    SliderState(
                                        value = uiState.alertThresholdPercent.toFloat(),
                                        steps = 8,
                                        trackRange = 50f..95f,
                                    )
                                }
                                LaunchedEffect(uiState.alertThresholdPercent) {
                                    val target = uiState.alertThresholdPercent.toFloat()
                                    if (thresholdSliderState.value != target) {
                                        thresholdSliderState.value = target
                                    }
                                }
                                Slider(
                                    state = thresholdSliderState,
                                    onValueChange = { value ->
                                        val snapped = ((value / 5f).roundToInt() * 5).coerceIn(50, 95)
                                        thresholdSliderState.value = snapped.toFloat()
                                        onAlertThresholdChanged(snapped)
                                    },
                                    modifier = Modifier.fillMaxWidth(),
                                )
                            }
                        }
                    }
                }

                // Accent Tone Picker using Expressive FilledTonalToggleButton
                Column(verticalArrangement = Arrangement.spacedBy(spacing.sm)) {
                    Text(
                        text = stringResource(R.string.budget_form_accent_label),
                        style = MaterialTheme.typography.titleSmallEmphasized,
                        color = MaterialTheme.colorScheme.onSurface,
                    )

                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(spacing.sm),
                        verticalArrangement = Arrangement.spacedBy(spacing.xs),
                        modifier = Modifier.selectableGroup(),
                    ) {
                        val presetTones = remember {
                            BudgetAccentTone.entries.filter { it != BudgetAccentTone.CUSTOM }
                        }
                        presetTones.forEach { tone ->
                            val (accentColor, containerColor, onContainerColor) = budgetTonePalette(tone)
                            val isSelected = uiState.accentTone == tone
                            FilledTonalToggleButton(
                                checked = isSelected,
                                onCheckedChange = { checked ->
                                    if (checked) onAccentToneSelected(tone)
                                },
                                buttonSize = ToggleButtonSize.ExtraSmall,
                                colors = FilledTonalToggleButtonDefaults.colors(
                                    containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                                    contentColor = MaterialTheme.colorScheme.onSurface,
                                    checkedContainerColor = containerColor,
                                    checkedContentColor = onContainerColor,
                                ),
                                contentPadding = PaddingValues(
                                    horizontal = spacing.md,
                                    vertical = spacing.xs,
                                ),
                                modifier = Modifier.semantics { role = Role.RadioButton },
                            ) {
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(spacing.sm),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Surface(
                                        modifier = Modifier.size(12.dp),
                                        shape = CircleShape,
                                        color = accentColor,
                                        content = {},
                                    )
                                    Text(
                                        text = stringResource(tone.labelRes()),
                                        style = MaterialTheme.typography.labelLargeEmphasized,
                                    )
                                }
                            }
                        }

                        val isCustomSelected = uiState.accentTone == BudgetAccentTone.CUSTOM
                        val customSeedArgb = uiState.customAccentColorArgb ?: DEFAULT_CUSTOM_ACCENT_COLOR_ARGB
                        val (_, customContainerColor, customOnContainerColor) = budgetTonePalette(
                            tone = BudgetAccentTone.CUSTOM,
                            customColorArgb = customSeedArgb,
                        )
                        FilledTonalToggleButton(
                            checked = isCustomSelected,
                            onCheckedChange = { isColorPickerOpen = true },
                            buttonSize = ToggleButtonSize.ExtraSmall,
                            colors = FilledTonalToggleButtonDefaults.colors(
                                containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                                contentColor = MaterialTheme.colorScheme.onSurface,
                                checkedContainerColor = customContainerColor,
                                checkedContentColor = customOnContainerColor,
                            ),
                            contentPadding = PaddingValues(
                                horizontal = spacing.md,
                                vertical = spacing.xs,
                            ),
                            modifier = Modifier.semantics { role = Role.RadioButton },
                        ) {
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(spacing.sm),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                if (isCustomSelected) {
                                    Surface(
                                        modifier = Modifier.size(12.dp),
                                        shape = CircleShape,
                                        color = Color(customSeedArgb),
                                        content = {},
                                    )
                                } else {
                                    ColorWheelDot()
                                }
                                Text(
                                    text = stringResource(R.string.budget_form_accent_custom),
                                    style = MaterialTheme.typography.labelLargeEmphasized,
                                )
                                if (isCustomSelected) {
                                    Icon(
                                        painter = painterResource(R.drawable.ic_edit),
                                        contentDescription = null,
                                        modifier = Modifier.size(14.dp),
                                    )
                                }
                            }
                        }
                    }
                }

                // Optional Note
                OutlinedTextField(
                    state = noteState,
                    modifier = Modifier.fillMaxWidth(),
                    labelPosition = TextFieldLabelPosition.Inside(),
                    label = { Text(text = stringResource(R.string.budget_form_note_label)) },
                    placeholder = { Text(text = stringResource(R.string.budget_form_note_placeholder)) },
                    lineLimits = TextFieldLineLimits.MultiLine(minHeightInLines = 2, maxHeightInLines = 4),
                    keyboardOptions = KeyboardOptions(
                        capitalization = KeyboardCapitalization.Sentences,
                        imeAction = ImeAction.Done,
                    ),
                    shape = OutlinedTextFieldDefaults.roundedShape,
                    colors = OutlinedTextFieldDefaults.tonalColors(),
                )

                Spacer(modifier = Modifier.height(spacing.sm))
            }

            // Sticky bottom expressive primary CTA
            Surface(
                modifier = Modifier.fillMaxWidth(),
                color = MaterialTheme.colorScheme.surface,
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(
                                horizontal = spacing.screenHorizontal,
                                vertical = spacing.formFooterVertical,
                            ),
                    ) {
                        Button(
                            enabled = !uiState.isSaving,
                            onClick = onSaveBudget,
                            shapes = ButtonDefaults.shapesFor(ButtonDefaults.MediumContainerHeight),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = ButtonDefaults.MediumContainerHeight),
                        ) {
                            Text(
                                text = stringResource(
                                    if (uiState.isEditMode) {
                                        R.string.budget_form_save_changes_button
                                    } else {
                                        R.string.budget_form_save_button
                                    },
                                ),
                                style = MaterialTheme.typography.titleSmallEmphasized,
                            )
                        }
                    }
                }
            }
        }
    }

    if (isMonthlyResetSheetOpen) {
        MonthlyResetDatePickerDialog(
            selectedDay = uiState.monthlyResetDay,
            onSelectDay = { day ->
                onMonthlyResetDaySelected(day)
                isMonthlyResetSheetOpen = false
            },
            onDismissRequest = { isMonthlyResetSheetOpen = false },
        )
    }

    if (isYearlyResetSheetOpen) {
        YearlyResetDatePickerDialog(
            selectedMonth = uiState.yearlyResetMonth,
            selectedDay = uiState.yearlyResetDay,
            locale = locale,
            onSelectDate = { month, day ->
                onYearlyResetDateSelected(month, day)
                isYearlyResetSheetOpen = false
            },
            onDismissRequest = { isYearlyResetSheetOpen = false },
        )
    }

    if (isColorPickerOpen) {
        BudgetColorPickerSheet(
            initialColorArgb = uiState.customAccentColorArgb ?: DEFAULT_CUSTOM_ACCENT_COLOR_ARGB,
            budgetName = nameState.text.toString(),
            onApplyColor = { colorArgb ->
                onCustomAccentColorSelected(colorArgb)
                isColorPickerOpen = false
            },
            onDismissRequest = { isColorPickerOpen = false },
        )
    }

    if (uiState.isCreateCategoryDialogOpen) {
        AlertDialog(
            onDismissRequest = onDismissCreateCategoryDialog,
            title = {
                Text(text = stringResource(R.string.create_expense_category_dialog_title))
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(spacing.md)) {
                    Text(
                        text = stringResource(R.string.create_category_dialog_subtitle),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    OutlinedTextField(
                        state = newCategoryNameState,
                        modifier = Modifier.fillMaxWidth(),
                        labelPosition = TextFieldLabelPosition.Inside(),
                        label = { Text(text = stringResource(R.string.create_category_name_label)) },
                        placeholder = {
                            Text(text = stringResource(R.string.create_expense_category_placeholder))
                        },
                        isError = uiState.createCategoryError != null,
                        supportingText = uiState.createCategoryError?.let { error ->
                            {
                                Text(
                                    text = stringResource(
                                        when (error) {
                                            ManageCategoryNameError.BLANK -> R.string.create_category_error_blank
                                            ManageCategoryNameError.DUPLICATE -> R.string.create_category_error_duplicate
                                        },
                                    ),
                                )
                            }
                        },
                        lineLimits = TextFieldLineLimits.SingleLine,
                        keyboardOptions = KeyboardOptions(
                            capitalization = KeyboardCapitalization.Words,
                            imeAction = ImeAction.Done,
                        ),
                        shape = OutlinedTextFieldDefaults.roundedShape,
                        colors = OutlinedTextFieldDefaults.tonalColors(),
                    )
                }
            },
            confirmButton = {
                TextButton(
                    enabled = !uiState.isCreatingCategory,
                    onClick = onConfirmCreateCategory,
                    shapes = ButtonDefaults.shapes(),
                ) {
                    Text(text = stringResource(R.string.action_create))
                }
            },
            dismissButton = {
                TextButton(
                    enabled = !uiState.isCreatingCategory,
                    onClick = onDismissCreateCategoryDialog,
                    shapes = ButtonDefaults.shapes(),
                ) {
                    Text(text = stringResource(R.string.action_cancel))
                }
            },
        )
    }
}

@Composable
private fun WeeklyResetDayPicker(
    selectedDayOfWeek: Int,
    locale: Locale,
    onSelectDayOfWeek: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val spacing = ChremaThemeDefaults.spacing
    val daysWithLabels = remember(locale) {
        DayOfWeek.entries.map { day ->
            Triple(
                day,
                day.getDisplayName(TextStyle.SHORT_STANDALONE, locale),
                day.getDisplayName(TextStyle.FULL_STANDALONE, locale),
            )
        }
    }
    val selectedDayName = remember(selectedDayOfWeek, locale) {
        DayOfWeek.of(selectedDayOfWeek.coerceIn(1, 7))
            .getDisplayName(TextStyle.FULL_STANDALONE, locale)
    }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(spacing.xs),
    ) {
        Text(
            text = stringResource(R.string.budget_form_reset_day_of_week_label),
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )

        ButtonGroup(
            overflowIndicator = { menuState ->
                ButtonGroupDefaults.OverflowIndicator(menuState = menuState)
            },
            horizontalArrangement = Arrangement.spacedBy(ButtonGroupDefaults.ConnectedSpaceBetween),
            modifier = Modifier
                .fillMaxWidth()
                .selectableGroup(),
        ) {
            daysWithLabels.forEachIndexed { index, (dayOfWeek, shortLabel, fullLabel) ->
                val isSelected = selectedDayOfWeek == dayOfWeek.value

                customItem(
                    buttonGroupContent = {
                        val interactionSource = remember { MutableInteractionSource() }
                        val shapes = when (index) {
                            0 -> ButtonGroupDefaults.connectedLeadingButtonShapes()
                            daysWithLabels.lastIndex -> ButtonGroupDefaults.connectedTrailingButtonShapes()
                            else -> ButtonGroupDefaults.connectedMiddleButtonShapes()
                        }
                        FilledTonalToggleButton(
                            checked = isSelected,
                            onCheckedChange = { checked ->
                                if (checked) onSelectDayOfWeek(dayOfWeek.value)
                            },
                            buttonSize = ToggleButtonSize.ExtraSmall,
                            shapes = shapes,
                            contentPadding = PaddingValues(
                                horizontal = spacing.xxs,
                                vertical = spacing.none,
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
                                    contentDescription = fullLabel
                                },
                        ) {
                            Text(
                                text = shortLabel,
                                style = MaterialTheme.typography.labelSmallEmphasized,
                                maxLines = 1,
                                overflow = TextOverflow.Clip,
                            )
                        }
                    },
                    menuContent = { state ->
                        DropdownMenuItem(
                            text = { Text(text = fullLabel) },
                            onClick = {
                                onSelectDayOfWeek(dayOfWeek.value)
                                state.dismiss()
                            },
                        )
                    },
                )
            }
        }

        Text(
            text = stringResource(R.string.budgets_reset_weekly_summary, selectedDayName),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(start = spacing.xs),
        )
    }
}

@Composable
private fun MonthlyResetDateRow(
    selectedDay: Int,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val spacing = ChremaThemeDefaults.spacing
    val safeDay = selectedDay.coerceIn(1, 31)

    SegmentedListItem(
        onClick = onClick,
        shapes = ListItemDefaults.segmentedShapes(index = 0, count = 1),
        colors = ListItemDefaults.segmentedColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        ),
        contentPadding = spacing.listItemChevronContentPadding,
        verticalAlignment = Alignment.CenterVertically,
        leadingContent = {
            Icon(
                painter = painterResource(R.drawable.ic_calendar_today),
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(20.dp),
            )
        },
        overlineContent = {
            Text(
                text = stringResource(R.string.budget_form_reset_monthly_label),
                style = MaterialTheme.typography.labelMedium,
            )
        },
        supportingContent = if (safeDay >= 29) {
            {
                Text(
                    text = stringResource(R.string.budget_form_reset_monthly_short_month_hint),
                    style = MaterialTheme.typography.bodySmall,
                )
            }
        } else {
            null
        },
        trailingContent = {
            Icon(
                painter = painterResource(R.drawable.ic_chevron_right),
                contentDescription = null,
                modifier = Modifier.size(20.dp),
            )
        },
        modifier = modifier.fillMaxWidth(),
    ) {
        Text(
            text = stringResource(R.string.budget_form_reset_monthly_value, safeDay),
            style = MaterialTheme.typography.titleSmallEmphasized.copy(
                fontFeatureSettings = "tnum",
            ),
        )
    }
}

@Composable
private fun YearlyResetDateRow(
    selectedMonth: Int,
    selectedDay: Int,
    locale: Locale,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val spacing = ChremaThemeDefaults.spacing
    val formattedDate = formatYearlyResetDate(
        resetMonth = selectedMonth,
        resetDay = selectedDay,
        locale = locale,
    )

    SegmentedListItem(
        onClick = onClick,
        shapes = ListItemDefaults.segmentedShapes(index = 0, count = 1),
        colors = ListItemDefaults.segmentedColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        ),
        contentPadding = spacing.listItemChevronContentPadding,
        verticalAlignment = Alignment.CenterVertically,
        leadingContent = {
            Icon(
                painter = painterResource(R.drawable.ic_date_range),
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(20.dp),
            )
        },
        overlineContent = {
            Text(
                text = stringResource(R.string.budget_form_reset_yearly_label),
                style = MaterialTheme.typography.labelMedium,
            )
        },
        trailingContent = {
            Icon(
                painter = painterResource(R.drawable.ic_chevron_right),
                contentDescription = null,
                modifier = Modifier.size(20.dp),
            )
        },
        modifier = modifier.fillMaxWidth(),
    ) {
        Text(
            text = formattedDate,
            style = MaterialTheme.typography.titleSmallEmphasized.copy(
                fontFeatureSettings = "tnum",
            ),
        )
    }
}

@Composable
private fun MonthlyResetDatePickerDialog(
    selectedDay: Int,
    onSelectDay: (Int) -> Unit,
    onDismissRequest: () -> Unit,
) {
    val spacing = ChremaThemeDefaults.spacing
    val initialDate = remember(selectedDay) {
        val today = LocalDate.now()
        val safeDay = selectedDay.coerceIn(1, 31)
        if (safeDay <= today.lengthOfMonth()) {
            today.withDayOfMonth(safeDay)
        } else {
            // Use a 31-day month so day 29/30/31 is immediately selectable on the calendar
            LocalDate.of(today.year, 12, safeDay)
        }
    }
    val datePickerState = rememberDatePickerState(
        initialSelectedDate = initialDate,
    )
    val pickedDate = datePickerState.getSelectedDate()

    DatePickerDialog(
        onDismissRequest = onDismissRequest,
        confirmButton = {
            TextButton(
                enabled = pickedDate != null,
                onClick = {
                    pickedDate?.let { onSelectDay(it.dayOfMonth) }
                },
                shapes = ButtonDefaults.shapes(),
            ) {
                Text(text = stringResource(R.string.action_apply))
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismissRequest,
                shapes = ButtonDefaults.shapes(),
            ) {
                Text(text = stringResource(R.string.action_cancel))
            }
        },
    ) {
        DatePicker(
            state = datePickerState,
            title = {
                Text(
                    text = stringResource(R.string.budget_form_reset_monthly_sheet_title),
                    style = MaterialTheme.typography.labelLarge,
                    modifier = Modifier.padding(
                        start = spacing.dialogPadding,
                        end = spacing.md,
                        top = spacing.lg,
                    ),
                )
            },
            headline = {
                Text(
                    text = pickedDate?.let {
                        stringResource(R.string.budget_form_reset_monthly_value, it.dayOfMonth)
                    } ?: stringResource(R.string.budget_form_reset_monthly_label),
                    style = MaterialTheme.typography.headlineSmallEmphasized.copy(
                        fontFeatureSettings = "tnum",
                    ),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(
                        start = spacing.dialogPadding,
                        end = spacing.md,
                        bottom = spacing.md,
                    ),
                )
            },
        )
    }
}

@Composable
private fun YearlyResetDatePickerDialog(
    selectedMonth: Int,
    selectedDay: Int,
    locale: Locale,
    onSelectDate: (month: Int, dayOfMonth: Int) -> Unit,
    onDismissRequest: () -> Unit,
) {
    val spacing = ChremaThemeDefaults.spacing
    val initialDate = remember(selectedMonth, selectedDay) {
        val today = LocalDate.now()
        val safeMonth = selectedMonth.coerceIn(1, 12)
        val displayYear = if ((safeMonth == 2) && (selectedDay >= 29)) {
            var candidate = today.year
            while (!Year.isLeap(candidate.toLong())) {
                candidate += 1
            }
            candidate
        } else {
            today.year
        }
        val ym = YearMonth.of(displayYear, safeMonth)
        ym.atDay(selectedDay.coerceIn(1, ym.lengthOfMonth()))
    }
    val datePickerState = rememberDatePickerState(
        initialSelectedDate = initialDate,
    )
    val pickedDate = datePickerState.getSelectedDate()

    DatePickerDialog(
        onDismissRequest = onDismissRequest,
        confirmButton = {
            TextButton(
                enabled = pickedDate != null,
                onClick = {
                    pickedDate?.let { onSelectDate(it.monthValue, it.dayOfMonth) }
                },
                shapes = ButtonDefaults.shapes(),
            ) {
                Text(text = stringResource(R.string.action_apply))
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismissRequest,
                shapes = ButtonDefaults.shapes(),
            ) {
                Text(text = stringResource(R.string.action_cancel))
            }
        },
    ) {
        DatePicker(
            state = datePickerState,
            title = {
                Text(
                    text = stringResource(R.string.budget_form_reset_yearly_sheet_title),
                    style = MaterialTheme.typography.labelLarge,
                    modifier = Modifier.padding(
                        start = spacing.dialogPadding,
                        end = spacing.md,
                        top = spacing.lg,
                    ),
                )
            },
            headline = {
                Text(
                    text = pickedDate?.let {
                        formatYearlyResetDate(
                            resetMonth = it.monthValue,
                            resetDay = it.dayOfMonth,
                            locale = locale,
                        )
                    } ?: stringResource(R.string.budget_form_reset_yearly_label),
                    style = MaterialTheme.typography.headlineSmallEmphasized.copy(
                        fontFeatureSettings = "tnum",
                    ),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(
                        start = spacing.dialogPadding,
                        end = spacing.md,
                        bottom = spacing.md,
                    ),
                )
            },
        )
    }
}

@Preview(name = "Add Budget - Light", showBackground = true)
@Preview(
    name = "Add Budget - Dark",
    showBackground = true,
    uiMode = Configuration.UI_MODE_NIGHT_YES,
)
@Composable
private fun AddBudgetScreenPreview() {
    ChremaTheme {
        Surface {
            AddBudgetScreen(
                uiState = AddBudgetUiState(
                    availableCategories = listOf(
                        TransactionCategory(1, "Groceries", TransactionType.EXPENSE),
                        TransactionCategory(2, "Food & Dining", TransactionType.EXPENSE),
                        TransactionCategory(3, "Transport", TransactionType.EXPENSE),
                        TransactionCategory(4, "Shopping", TransactionType.EXPENSE),
                    ),
                    selectedCategoryIds = setOf(1L),
                    suggestedAmounts = listOf(BigDecimal("300"), BigDecimal("400"), BigDecimal("500")),
                ),
                nameState = rememberTextFieldState("Groceries"),
                amountState = rememberTextFieldState("400"),
                noteState = rememberTextFieldState(""),
                newCategoryNameState = rememberTextFieldState(""),
                onNavigateBack = {},
                onPeriodSelected = {},
                onWeeklyResetDaySelected = {},
                onMonthlyResetDaySelected = {},
                onYearlyResetDateSelected = { _, _ -> },
                onScopeModeSelected = {},
                onToggleCategory = {},
                onApplySuggestedAmount = {},
                onRolloverChanged = {},
                onAlertThresholdChanged = {},
                onAccentToneSelected = {},
                onCustomAccentColorSelected = {},
                onOpenCreateCategoryDialog = {},
                onDismissCreateCategoryDialog = {},
                onConfirmCreateCategory = {},
                onSaveBudget = {},
            )
        }
    }
}
