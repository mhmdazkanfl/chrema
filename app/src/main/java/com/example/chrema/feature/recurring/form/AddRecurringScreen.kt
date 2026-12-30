package com.example.chrema.feature.recurring.form

import android.content.res.Configuration
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextFieldLabelPosition
import androidx.compose.material3.getSelectedDate
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.tooling.preview.Preview
import com.example.chrema.R
import com.example.chrema.core.format.rememberAppLocale
import com.example.chrema.core.format.rememberCurrencyInputFormatters
import com.example.chrema.data.local.entity.RecurringFrequencyUnit
import com.example.chrema.data.local.entity.RecurringKind
import com.example.chrema.data.repository.Account
import com.example.chrema.data.repository.TransactionCategory
import com.example.chrema.data.repository.TransactionType
import com.example.chrema.ui.ChremaTopAppBar
import com.example.chrema.ui.components.ChremaNameEditorDialog
import com.example.chrema.ui.components.NameValidationError
import com.example.chrema.ui.components.rememberIsScrolledState
import com.example.chrema.ui.theme.ChremaTheme
import com.example.chrema.ui.theme.ChremaThemeDefaults
import java.math.BigDecimal
import java.time.LocalDate

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun AddRecurringScreen(
    uiState: AddRecurringUiState,
    titleState: TextFieldState,
    amountState: TextFieldState,
    noteState: TextFieldState,
    endCountState: TextFieldState,
    newCategoryNameState: TextFieldState,
    onNavigateBack: () -> Unit,
    onTransactionTypeSelected: (TransactionType) -> Unit,
    onKindSelected: (RecurringKind) -> Unit,
    onVariableAmountChanged: (Boolean) -> Unit,
    onCadencePresetSelected: (CadencePreset) -> Unit,
    onWeeklyDaySelected: (Int) -> Unit,
    onMonthlyDaySelected: (Int) -> Unit,
    onYearlyDateSelected: (Int, Int) -> Unit,
    onStartDateSelected: (LocalDate) -> Unit,
    onEndModeSelected: (RecurringEndMode) -> Unit,
    onEndDateSelected: (LocalDate) -> Unit,
    onAccountSelected: (Long?) -> Unit,
    onDestinationAccountSelected: (Long?) -> Unit,
    onSwapTransferAccounts: () -> Unit,
    onCategorySelected: (Long?) -> Unit,
    onOpenCreateCategoryDialog: () -> Unit,
    onDismissCreateCategoryDialog: () -> Unit,
    onConfirmCreateCategory: () -> Unit,
    onAutoPayChanged: (Boolean) -> Unit,
    onSave: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val spacing = ChremaThemeDefaults.spacing
    val motionScheme = MaterialTheme.motionScheme
    val scrollState = rememberScrollState()
    val isScrolled by scrollState.rememberIsScrolledState()
    val locale = rememberAppLocale()
    val currencyFormatters = rememberCurrencyInputFormatters(
        locale = locale,
        allowNegative = false,
        includeAffixes = false,
    )

    var isMonthlyDaySheetOpen by rememberSaveable { mutableStateOf(false) }
    var isYearlyDateSheetOpen by rememberSaveable { mutableStateOf(false) }
    var isStartDatePickerOpen by rememberSaveable { mutableStateOf(false) }
    var isEndDatePickerOpen by rememberSaveable { mutableStateOf(false) }
    var isEndConditionSheetOpen by rememberSaveable { mutableStateOf(false) }

    val saveButtonLabel = stringResource(
        if (uiState.isEditMode) {
            R.string.recurring_form_save_edit
        } else {
            when (uiState.kind) {
                RecurringKind.BILL -> R.string.recurring_form_save_bill
                RecurringKind.SUBSCRIPTION -> R.string.recurring_form_save_subscription
                RecurringKind.INCOME -> R.string.recurring_form_save_income
                RecurringKind.TRANSFER -> R.string.recurring_form_save_transfer
            }
        },
    )

    val titlePlaceholder = stringResource(
        when (uiState.kind) {
            RecurringKind.BILL -> R.string.recurring_form_title_placeholder_bill
            RecurringKind.SUBSCRIPTION -> R.string.recurring_form_title_placeholder_subscription
            RecurringKind.INCOME -> R.string.recurring_form_title_placeholder_income
            RecurringKind.TRANSFER -> R.string.recurring_form_title_placeholder_transfer
        },
    )

    Column(modifier = modifier.fillMaxSize()) {
        ChremaTopAppBar(
            title = stringResource(
                if (uiState.isEditMode) R.string.recurring_form_edit_title else R.string.recurring_form_add_title,
            ),
            isScrolled = isScrolled,
            onNavigateBack = onNavigateBack,
        )

        if (uiState.isLoading) {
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
                verticalArrangement = Arrangement.spacedBy(spacing.formFieldGap),
            ) {
                RecurringTransactionTypeBar(
                    selectedKind = uiState.kind,
                    onSelectTransactionType = onTransactionTypeSelected,
                )

                RecurringComposerHeroCard(
                    kind = uiState.kind,
                    isVariableAmount = uiState.isVariableAmount,
                    frequencyUnit = uiState.frequencyUnit,
                    intervalCount = uiState.intervalCount,
                    amountState = amountState,
                    currencyFormatters = currencyFormatters,
                    hasAmountError = uiState.hasAmountError,
                    locale = locale,
                    onSelectKind = onKindSelected,
                    onVariableAmountChanged = onVariableAmountChanged,
                )

                OutlinedTextField(
                    state = titleState,
                    labelPosition = TextFieldLabelPosition.Inside(),
                    label = { Text(text = stringResource(R.string.recurring_form_title_label)) },
                    placeholder = { Text(text = titlePlaceholder) },
                    isError = uiState.hasTitleError,
                    supportingText = if (uiState.hasTitleError) {
                        { Text(text = stringResource(R.string.recurring_form_title_error)) }
                    } else {
                        null
                    },
                    lineLimits = TextFieldLineLimits.SingleLine,
                    shape = OutlinedTextFieldDefaults.roundedShape,
                    colors = OutlinedTextFieldDefaults.tonalColors(),
                    keyboardOptions = KeyboardOptions(
                        capitalization = KeyboardCapitalization.Words,
                        imeAction = ImeAction.Next,
                    ),
                    modifier = Modifier.fillMaxWidth(),
                )

                RecurringScheduleSection(
                    uiState = uiState,
                    locale = locale,
                    onCadencePresetSelected = onCadencePresetSelected,
                    onWeeklyDaySelected = onWeeklyDaySelected,
                    onOpenMonthlyPicker = { isMonthlyDaySheetOpen = true },
                    onOpenYearlyPicker = { isYearlyDateSheetOpen = true },
                    onOpenStartDatePicker = { isStartDatePickerOpen = true },
                )

                RecurringAccountMenuSection(
                    kind = uiState.kind,
                    accounts = uiState.availableAccounts,
                    selectedAccount = uiState.selectedAccount,
                    selectedDestinationAccount = uiState.selectedDestinationAccount,
                    hasTransferAccountError = uiState.hasTransferAccountError,
                    locale = locale,
                    onAccountSelected = onAccountSelected,
                    onDestinationAccountSelected = onDestinationAccountSelected,
                    onSwapTransferAccounts = onSwapTransferAccounts,
                )

                AnimatedVisibility(
                    visible = uiState.kind != RecurringKind.TRANSFER,
                    enter = expandVertically(motionScheme.defaultSpatialSpec()) +
                        fadeIn(motionScheme.fastEffectsSpec()),
                    exit = shrinkVertically(motionScheme.fastSpatialSpec()) +
                        fadeOut(motionScheme.fastEffectsSpec()),
                ) {
                    RecurringCategoryFlowSection(
                        kind = uiState.kind,
                        categories = uiState.availableCategories,
                        selectedCategoryId = uiState.selectedCategoryId,
                        onSelectCategory = onCategorySelected,
                        onCreateNewCategory = onOpenCreateCategoryDialog,
                    )
                }

                RecurringAutomationAndBoundsStack(
                    uiState = uiState,
                    endCountState = endCountState,
                    locale = locale,
                    onAutoPayChanged = onAutoPayChanged,
                    onOpenEndSheet = { isEndConditionSheetOpen = true },
                )

                OutlinedTextField(
                    state = noteState,
                    labelPosition = TextFieldLabelPosition.Inside(),
                    label = { Text(text = stringResource(R.string.recurring_form_note_label)) },
                    placeholder = { Text(text = stringResource(R.string.recurring_form_note_placeholder)) },
                    supportingText = {
                        Text(text = stringResource(R.string.recurring_form_optional_supporting))
                    },
                    lineLimits = TextFieldLineLimits.MultiLine(minHeightInLines = 2, maxHeightInLines = 4),
                    shape = OutlinedTextFieldDefaults.roundedShape,
                    colors = OutlinedTextFieldDefaults.tonalColors(),
                    keyboardOptions = KeyboardOptions(
                        capitalization = KeyboardCapitalization.Sentences,
                        imeAction = ImeAction.Done,
                    ),
                    modifier = Modifier.fillMaxWidth(),
                )

                Spacer(modifier = Modifier.height(spacing.xs))
            }

            RecurringExpressiveSaveBar(
                kind = uiState.kind,
                label = saveButtonLabel,
                enabled = !uiState.isSaving,
                onClick = onSave,
            )
        }
    }

    if (isMonthlyDaySheetOpen) {
        MonthlyDueDayPickerBottomSheet(
            selectedDay = uiState.monthlyDayOfMonth,
            locale = locale,
            onSelectDay = { day ->
                onMonthlyDaySelected(day)
                isMonthlyDaySheetOpen = false
            },
            onDismissRequest = { isMonthlyDaySheetOpen = false },
        )
    }

    if (isYearlyDateSheetOpen) {
        YearlyDueDatePickerBottomSheet(
            selectedMonth = uiState.yearlyMonth,
            selectedDay = uiState.yearlyDay,
            locale = locale,
            onSelectDate = { month, day ->
                onYearlyDateSelected(month, day)
                isYearlyDateSheetOpen = false
            },
            onDismissRequest = { isYearlyDateSheetOpen = false },
        )
    }

    if (isEndConditionSheetOpen) {
        EndConditionBottomSheet(
            endMode = uiState.endMode,
            endDate = uiState.endDate,
            endCountState = endCountState,
            hasEndCountError = uiState.hasEndCountError,
            locale = locale,
            onEndModeSelected = onEndModeSelected,
            onOpenEndDatePicker = { isEndDatePickerOpen = true },
            onDismissRequest = { isEndConditionSheetOpen = false },
        )
    }

    if (isStartDatePickerOpen) {
        val datePickerState = rememberDatePickerState(initialSelectedDate = uiState.nextDueDate)
        val picked = datePickerState.getSelectedDate()
        DatePickerDialog(
            onDismissRequest = { isStartDatePickerOpen = false },
            confirmButton = {
                TextButton(
                    enabled = picked != null,
                    onClick = {
                        picked?.let(onStartDateSelected)
                        isStartDatePickerOpen = false
                    },
                    shapes = ButtonDefaults.shapes(),
                ) {
                    Text(text = stringResource(R.string.action_apply))
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { isStartDatePickerOpen = false },
                    shapes = ButtonDefaults.shapes(),
                ) {
                    Text(text = stringResource(R.string.action_cancel))
                }
            },
        ) {
            DatePicker(state = datePickerState)
        }
    }

    if (isEndDatePickerOpen) {
        val initialEnd = uiState.endDate ?: uiState.nextDueDate.plusYears(1)
        val datePickerState = rememberDatePickerState(initialSelectedDate = initialEnd)
        val picked = datePickerState.getSelectedDate()
        DatePickerDialog(
            onDismissRequest = { isEndDatePickerOpen = false },
            confirmButton = {
                TextButton(
                    enabled = picked != null,
                    onClick = {
                        picked?.let(onEndDateSelected)
                        isEndDatePickerOpen = false
                    },
                    shapes = ButtonDefaults.shapes(),
                ) {
                    Text(text = stringResource(R.string.action_apply))
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { isEndDatePickerOpen = false },
                    shapes = ButtonDefaults.shapes(),
                ) {
                    Text(text = stringResource(R.string.action_cancel))
                }
            },
        ) {
            DatePicker(state = datePickerState)
        }
    }

    if (uiState.isCreateCategoryDialogOpen) {
        val isIncome = uiState.kind == RecurringKind.INCOME
        ChremaNameEditorDialog(
            title = stringResource(
                if (isIncome) R.string.create_income_category_dialog_title else R.string.create_expense_category_dialog_title,
            ),
            subtitle = stringResource(R.string.create_category_dialog_subtitle),
            fieldLabel = stringResource(R.string.create_category_name_label),
            placeholder = stringResource(
                if (isIncome) R.string.create_income_category_placeholder else R.string.create_expense_category_placeholder,
            ),
            confirmLabel = stringResource(R.string.action_create),
            nameState = newCategoryNameState,
            errorText = uiState.createCategoryError?.let { error ->
                when (error) {
                    NameValidationError.BLANK -> stringResource(R.string.create_category_error_blank)
                    NameValidationError.DUPLICATE -> stringResource(R.string.create_category_error_duplicate)
                }
            },
            isSubmitting = uiState.isCreatingCategory,
            onDismissRequest = onDismissCreateCategoryDialog,
            onConfirm = onConfirmCreateCategory,
        )
    }
}

@Preview(name = "Add Bill - Light", showBackground = true)
@Preview(name = "Add Bill - Dark", showBackground = true, uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun AddRecurringScreenPreview() {
    ChremaTheme {
        Surface {
            AddRecurringScreen(
                uiState = AddRecurringUiState(
                    kind = RecurringKind.BILL,
                    cadencePreset = CadencePreset.MONTHLY,
                    frequencyUnit = RecurringFrequencyUnit.MONTH,
                    intervalCount = 1,
                    monthlyDayOfMonth = 30,
                    startDate = LocalDate.of(2026, 12, 30),
                    nextDueDate = LocalDate.of(2026, 12, 30),
                    availableAccounts = listOf(
                        Account(1L, null, "Main Checking", "", BigDecimal("4250.00")),
                        Account(2L, null, "Savings", "", BigDecimal("12400.00")),
                    ),
                    selectedAccountId = 1L,
                    availableCategories = listOf(
                        TransactionCategory(1L, "Housing", TransactionType.EXPENSE),
                        TransactionCategory(2L, "Bills & Utilities", TransactionType.EXPENSE),
                        TransactionCategory(3L, "Subscriptions", TransactionType.EXPENSE),
                        TransactionCategory(4L, "Groceries", TransactionType.EXPENSE),
                    ),
                    selectedCategoryId = 2L,
                ),
                titleState = rememberTextFieldState("Electricity"),
                amountState = rememberTextFieldState("118.50"),
                noteState = rememberTextFieldState(),
                endCountState = rememberTextFieldState("12"),
                newCategoryNameState = rememberTextFieldState(),
                onNavigateBack = {},
                onTransactionTypeSelected = {},
                onKindSelected = {},
                onVariableAmountChanged = {},
                onCadencePresetSelected = {},
                onWeeklyDaySelected = {},
                onMonthlyDaySelected = {},
                onYearlyDateSelected = { _, _ -> },
                onStartDateSelected = {},
                onEndModeSelected = {},
                onEndDateSelected = {},
                onAccountSelected = {},
                onDestinationAccountSelected = {},
                onSwapTransferAccounts = {},
                onCategorySelected = {},
                onOpenCreateCategoryDialog = {},
                onDismissCreateCategoryDialog = {},
                onConfirmCreateCategory = {},
                onAutoPayChanged = {},
                onSave = {},
            )
        }
    }
}

@Preview(name = "Add Subscription Weekly - Light", showBackground = true)
@Preview(name = "Add Subscription Weekly - Dark", showBackground = true, uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun AddRecurringSubscriptionPreview() {
    ChremaTheme {
        Surface {
            AddRecurringScreen(
                uiState = AddRecurringUiState(
                    kind = RecurringKind.SUBSCRIPTION,
                    cadencePreset = CadencePreset.WEEKLY,
                    frequencyUnit = RecurringFrequencyUnit.WEEK,
                    intervalCount = 1,
                    weeklyDayOfWeek = 3,
                    startDate = LocalDate.of(2026, 12, 30),
                    nextDueDate = LocalDate.of(2026, 12, 30),
                    availableAccounts = listOf(
                        Account(1L, null, "Main Checking", "", BigDecimal("4250.00")),
                    ),
                    selectedAccountId = 1L,
                    availableCategories = listOf(
                        TransactionCategory(3L, "Subscriptions", TransactionType.EXPENSE),
                        TransactionCategory(4L, "Entertainment", TransactionType.EXPENSE),
                        TransactionCategory(5L, "Health & Fitness", TransactionType.EXPENSE),
                    ),
                    selectedCategoryId = 3L,
                    autoPay = true,
                ),
                titleState = rememberTextFieldState("Cloud Storage 2TB"),
                amountState = rememberTextFieldState("9.99"),
                noteState = rememberTextFieldState(),
                endCountState = rememberTextFieldState("12"),
                newCategoryNameState = rememberTextFieldState(),
                onNavigateBack = {},
                onTransactionTypeSelected = {},
                onKindSelected = {},
                onVariableAmountChanged = {},
                onCadencePresetSelected = {},
                onWeeklyDaySelected = {},
                onMonthlyDaySelected = {},
                onYearlyDateSelected = { _, _ -> },
                onStartDateSelected = {},
                onEndModeSelected = {},
                onEndDateSelected = {},
                onAccountSelected = {},
                onDestinationAccountSelected = {},
                onSwapTransferAccounts = {},
                onCategorySelected = {},
                onOpenCreateCategoryDialog = {},
                onDismissCreateCategoryDialog = {},
                onConfirmCreateCategory = {},
                onAutoPayChanged = {},
                onSave = {},
            )
        }
    }
}
