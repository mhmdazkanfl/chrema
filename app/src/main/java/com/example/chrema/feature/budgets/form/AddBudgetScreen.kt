package com.example.chrema.feature.budgets.form

import android.content.res.Configuration
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ButtonGroup
import androidx.compose.material3.ButtonGroupDefaults
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalToggleButton
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextFieldLabelPosition
import androidx.compose.material3.ToggleButtonSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import com.example.chrema.R
import com.example.chrema.core.format.rememberAppLocale
import com.example.chrema.core.format.rememberCurrencyInputFormatters
import com.example.chrema.data.local.entity.BudgetPeriod
import com.example.chrema.data.repository.TransactionCategory
import com.example.chrema.data.repository.TransactionType
import com.example.chrema.feature.budgets.components.labelRes
import com.example.chrema.ui.ChremaTopAppBar
import com.example.chrema.ui.components.ChremaCurrencyTextField
import com.example.chrema.ui.components.ChremaDockedSaveBar
import com.example.chrema.ui.components.ChremaNameEditorDialog
import com.example.chrema.ui.components.NameValidationError
import com.example.chrema.ui.components.rememberIsScrolledState
import com.example.chrema.ui.theme.ChremaTheme
import com.example.chrema.ui.theme.ChremaThemeDefaults
import java.math.BigDecimal
import java.time.LocalDate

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
    onStartDateSelected: (LocalDate) -> Unit,
    onScopeModeSelected: (Boolean) -> Unit,
    onToggleCategory: (TransactionCategory) -> Unit,
    onApplySuggestedAmount: (BigDecimal) -> Unit,
    onRolloverChanged: (Boolean) -> Unit,
    onAlertThresholdChanged: (Int) -> Unit,
    onOpenCreateCategoryDialog: () -> Unit,
    onDismissCreateCategoryDialog: () -> Unit,
    onConfirmCreateCategory: () -> Unit,
    onSaveBudget: (defaultAllExpensesName: String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val spacing = ChremaThemeDefaults.spacing
    val scrollState = rememberScrollState()
    val isScrolled by scrollState.rememberIsScrolledState()
    var isMonthlyResetSheetOpen by rememberSaveable { mutableStateOf(false) }
    var isYearlyResetSheetOpen by rememberSaveable { mutableStateOf(false) }
    var isStartDateDialogOpen by rememberSaveable { mutableStateOf(false) }

    val locale = rememberAppLocale()
    val currencyFormatters = rememberCurrencyInputFormatters(
        locale = locale,
        allowNegative = false,
        includeAffixes = false,
    )
    val defaultAllExpensesName = stringResource(R.string.budget_default_all_expenses_name)

    Column(modifier = modifier.fillMaxSize()) {
        ChremaTopAppBar(
            title = stringResource(if (uiState.isEditMode) R.string.edit_budget_title else R.string.add_budget_title),
            isScrolled = isScrolled,
            onNavigateBack = onNavigateBack,
        )

        if (uiState.isLoadingBudget) {
            Box(modifier = Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                LoadingIndicator()
            }
        } else {
            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .verticalScroll(scrollState)
                    .padding(horizontal = spacing.screenHorizontal, vertical = spacing.screenTop),
                verticalArrangement = Arrangement.spacedBy(spacing.sectionGap),
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(spacing.sm)) {
                    ChremaCurrencyTextField(
                        state = amountState,
                        formatters = currencyFormatters,
                        label = { Text(text = stringResource(R.string.budget_form_amount_label)) },
                        errorText = uiState.amountError?.let { stringResource(R.string.budget_form_amount_error_invalid) },
                        textStyle = MaterialTheme.typography.headlineSmallEmphasized,
                        imeAction = ImeAction.Next,
                    )
                    if (uiState.suggestedAmounts.isNotEmpty()) {
                        SuggestedAmountsRow(
                            recentSpendEstimate = uiState.recentSpendEstimate,
                            suggestedAmounts = uiState.suggestedAmounts,
                            locale = locale,
                            onApplySuggestedAmount = onApplySuggestedAmount,
                        )
                    }
                }

                OutlinedTextField(
                    state = nameState,
                    modifier = Modifier.fillMaxWidth(),
                    labelPosition = TextFieldLabelPosition.Inside(),
                    label = { Text(text = stringResource(R.string.budget_form_name_label)) },
                    placeholder = {
                        Text(
                            text = if (uiState.isAllExpenses) {
                                defaultAllExpensesName
                            } else {
                                stringResource(R.string.budget_form_name_placeholder)
                            },
                        )
                    },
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

                BudgetPeriodSection(
                    uiState = uiState,
                    locale = locale,
                    onPeriodSelected = onPeriodSelected,
                    onWeeklyResetDaySelected = onWeeklyResetDaySelected,
                    onOpenMonthlyPicker = { isMonthlyResetSheetOpen = true },
                    onOpenYearlyPicker = { isYearlyResetSheetOpen = true },
                    onOpenStartDatePicker = { isStartDateDialogOpen = true },
                )

                BudgetScopeSection(
                    isAllExpenses = uiState.isAllExpenses,
                    availableCategories = uiState.availableCategories,
                    selectedCategoryIds = uiState.selectedCategoryIds,
                    scopeError = uiState.scopeError,
                    onScopeModeSelected = onScopeModeSelected,
                    onToggleCategory = onToggleCategory,
                    onOpenCreateCategoryDialog = onOpenCreateCategoryDialog,
                )

                BudgetSmartRulesSection(
                    rolloverEnabled = uiState.rolloverEnabled,
                    alertThresholdPercent = uiState.alertThresholdPercent,
                    onRolloverChanged = onRolloverChanged,
                    onAlertThresholdChanged = onAlertThresholdChanged,
                )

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

            ChremaDockedSaveBar(
                label = stringResource(
                    if (uiState.isEditMode) R.string.budget_form_save_changes_button else R.string.budget_form_save_button,
                ),
                enabled = !uiState.isSaving,
                onClick = { onSaveBudget(defaultAllExpensesName) },
            )
        }
    }

    if (isMonthlyResetSheetOpen) {
        MonthlyResetPickerBottomSheet(
            selectedDay = uiState.monthlyResetDay,
            locale = locale,
            onSelectDay = { day ->
                onMonthlyResetDaySelected(day)
                isMonthlyResetSheetOpen = false
            },
            onDismissRequest = { isMonthlyResetSheetOpen = false },
        )
    }

    if (isYearlyResetSheetOpen) {
        YearlyResetPickerBottomSheet(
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

    if (isStartDateDialogOpen) {
        BudgetStartDatePickerDialog(
            selectedDate = uiState.startDate,
            locale = locale,
            onSelectDate = { date ->
                onStartDateSelected(date)
                isStartDateDialogOpen = false
            },
            onDismissRequest = { isStartDateDialogOpen = false },
        )
    }

    if (uiState.isCreateCategoryDialogOpen) {
        ChremaNameEditorDialog(
            title = stringResource(R.string.create_expense_category_dialog_title),
            subtitle = stringResource(R.string.create_category_dialog_subtitle),
            fieldLabel = stringResource(R.string.create_category_name_label),
            placeholder = stringResource(R.string.create_expense_category_placeholder),
            confirmLabel = stringResource(R.string.action_create),
            nameState = newCategoryNameState,
            errorText = uiState.createCategoryError?.let { error ->
                stringResource(
                    when (error) {
                        NameValidationError.BLANK -> R.string.create_category_error_blank
                        NameValidationError.DUPLICATE -> R.string.create_category_error_duplicate
                    },
                )
            },
            isSubmitting = uiState.isCreatingCategory,
            onDismissRequest = onDismissCreateCategoryDialog,
            onConfirm = onConfirmCreateCategory,
        )
    }
}

@Composable
private fun BudgetPeriodSection(
    uiState: AddBudgetUiState,
    locale: java.util.Locale,
    onPeriodSelected: (BudgetPeriod) -> Unit,
    onWeeklyResetDaySelected: (Int) -> Unit,
    onOpenMonthlyPicker: () -> Unit,
    onOpenYearlyPicker: () -> Unit,
    onOpenStartDatePicker: () -> Unit,
) {
    val spacing = ChremaThemeDefaults.spacing
    val periods = BudgetPeriod.entries
    val periodLabels = periods.map { stringResource(it.labelRes()) }
    val hasSegmentedResetRow = (uiState.period == BudgetPeriod.MONTHLY) || (uiState.period == BudgetPeriod.YEARLY)
    val startDateTopPadding by animateDpAsState(
        targetValue = if (hasSegmentedResetRow) ListItemDefaults.SegmentedGap else spacing.sm,
        animationSpec = MaterialTheme.motionScheme.fastSpatialSpec(),
        label = "budgetStartDateTopPadding",
    )

    Column {
        Text(
            text = stringResource(R.string.budget_form_period_label),
            style = MaterialTheme.typography.titleSmallEmphasized,
            color = MaterialTheme.colorScheme.onSurface,
        )

        Spacer(modifier = Modifier.height(spacing.formLabelGap))

        ButtonGroup(
            overflowIndicator = { menuState -> ButtonGroupDefaults.OverflowIndicator(menuState = menuState) },
            horizontalArrangement = Arrangement.spacedBy(ButtonGroupDefaults.ConnectedSpaceBetween),
            modifier = Modifier.fillMaxWidth().selectableGroup(),
        ) {
            periods.forEachIndexed { index, period ->
                val isSelected = uiState.period == period
                val label = periodLabels[index]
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
                            onCheckedChange = { checked -> if (checked) onPeriodSelected(period) },
                            buttonSize = ToggleButtonSize.Small,
                            shapes = shapes,
                            contentPadding = PaddingValues(horizontal = spacing.xs, vertical = spacing.none),
                            interactionSource = interactionSource,
                            modifier = Modifier
                                .weight(1f)
                                .animateWidth(interactionSource = interactionSource, compressionLimit = spacing.xs)
                                .semantics { role = Role.RadioButton },
                        ) {
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelMediumEmphasized,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    },
                    menuContent = { state ->
                        DropdownMenuItem(
                            text = { Text(text = label) },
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
            enter = expandVertically(animationSpec = MaterialTheme.motionScheme.defaultSpatialSpec()) +
                fadeIn(animationSpec = MaterialTheme.motionScheme.defaultEffectsSpec()),
            exit = shrinkVertically(animationSpec = MaterialTheme.motionScheme.fastSpatialSpec()) +
                fadeOut(animationSpec = MaterialTheme.motionScheme.fastEffectsSpec()),
        ) {
            val contentFadeSpec = MaterialTheme.motionScheme.fastEffectsSpec<Float>()
            AnimatedContent(
                targetState = uiState.period,
                transitionSpec = { fadeIn(animationSpec = contentFadeSpec) togetherWith fadeOut(animationSpec = contentFadeSpec) },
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
                    BudgetPeriod.MONTHLY -> MonthlyResetDateRow(selectedDay = uiState.monthlyResetDay, onClick = onOpenMonthlyPicker)
                    BudgetPeriod.YEARLY -> YearlyResetDateRow(
                        selectedMonth = uiState.yearlyResetMonth,
                        selectedDay = uiState.yearlyResetDay,
                        locale = locale,
                        onClick = onOpenYearlyPicker,
                    )
                }
            }
        }

        BudgetStartDateRow(
            startDate = uiState.startDate,
            locale = locale,
            shapes = ListItemDefaults.segmentedShapes(
                index = if (hasSegmentedResetRow) 1 else 0,
                count = if (hasSegmentedResetRow) 2 else 1,
            ),
            onClick = onOpenStartDatePicker,
            modifier = Modifier.padding(top = startDateTopPadding),
        )
    }
}

@Preview(name = "Add Budget - Light", showBackground = true)
@Preview(name = "Add Budget - Dark", showBackground = true, uiMode = Configuration.UI_MODE_NIGHT_YES)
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
                    startDate = LocalDate.of(2026, 11, 29),
                    monthlyResetDay = 29,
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
                onStartDateSelected = {},
                onScopeModeSelected = {},
                onToggleCategory = {},
                onApplySuggestedAmount = {},
                onRolloverChanged = {},
                onAlertThresholdChanged = {},
                onOpenCreateCategoryDialog = {},
                onDismissCreateCategoryDialog = {},
                onConfirmCreateCategory = {},
                onSaveBudget = {},
            )
        }
    }
}
