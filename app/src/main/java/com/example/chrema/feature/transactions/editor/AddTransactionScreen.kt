package com.example.chrema.feature.transactions.editor

import android.content.res.Configuration
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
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
import androidx.compose.runtime.remember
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
import com.example.chrema.data.repository.Account
import com.example.chrema.data.repository.TransactionCategory
import com.example.chrema.data.repository.TransactionType
import com.example.chrema.ui.ChremaTopAppBar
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
fun AddTransactionScreen(
    uiState: AddTransactionUiState,
    amountState: TextFieldState,
    titleState: TextFieldState,
    noteState: TextFieldState,
    newCategoryNameState: TextFieldState,
    onNavigateBack: () -> Unit,
    onAddAccount: () -> Unit,
    onTypeSelected: (TransactionType) -> Unit,
    onCategorySelected: (Long?) -> Unit,
    onOpenCreateCategoryDialog: () -> Unit,
    onDismissCreateCategoryDialog: () -> Unit,
    onConfirmCreateCategory: () -> Unit,
    onAccountSelected: (Long) -> Unit,
    onDestinationAccountSelected: (Long) -> Unit,
    onSwapTransferAccounts: () -> Unit,
    onDateSelected: (LocalDate) -> Unit,
    onSaveTransaction: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val spacing = ChremaThemeDefaults.spacing
    val scrollState = rememberScrollState()
    val isScrolled by scrollState.rememberIsScrolledState()
    val locale = rememberAppLocale()
    val currencyFormatters = rememberCurrencyInputFormatters(
        locale = locale,
        allowNegative = false,
        includeAffixes = false,
    )
    val today = remember { LocalDate.now() }
    val yesterday = remember(today) { today.minusDays(1) }
    var isDatePickerOpen by rememberSaveable { mutableStateOf(false) }

    Column(modifier = modifier.fillMaxSize()) {
        ChremaTopAppBar(
            title = stringResource(
                if (uiState.isEditMode) R.string.edit_transaction_title else R.string.add_transaction_title,
            ),
            isScrolled = isScrolled,
            onNavigateBack = onNavigateBack,
        )

        if (uiState.isLoadingTransaction) {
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
                    .padding(horizontal = spacing.screenHorizontal, vertical = spacing.screenTop),
                verticalArrangement = Arrangement.spacedBy(spacing.formFieldGap),
            ) {
                TransactionTypeSegmentedBar(
                    selectedType = uiState.type,
                    onSelectType = onTypeSelected,
                    modifier = Modifier.fillMaxWidth(),
                )

                HeroAmountCard(
                    type = uiState.type,
                    amountState = amountState,
                    currencyFormatters = currencyFormatters,
                    error = uiState.amountError,
                    modifier = Modifier.fillMaxWidth(),
                )

                TransactionAccountSection(
                    type = uiState.type,
                    accounts = uiState.accounts,
                    selectedAccount = uiState.selectedAccount,
                    selectedDestinationAccount = uiState.selectedDestinationAccount,
                    canRecordTransfer = uiState.canRecordTransfer,
                    accountError = uiState.accountError,
                    destinationAccountError = uiState.destinationAccountError,
                    locale = locale,
                    onAddAccount = onAddAccount,
                    onAccountSelected = onAccountSelected,
                    onDestinationAccountSelected = onDestinationAccountSelected,
                    onSwapTransferAccounts = onSwapTransferAccounts,
                )

                if (uiState.type != TransactionType.TRANSFER) {
                    TransactionCategorySelector(
                        type = uiState.type,
                        categories = uiState.availableCategories,
                        selectedCategoryId = uiState.selectedCategoryId,
                        onSelectCategory = onCategorySelected,
                        onCreateNewCategory = onOpenCreateCategoryDialog,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }

                TransactionDateSelector(
                    selectedDate = uiState.selectedDate,
                    today = today,
                    yesterday = yesterday,
                    locale = locale,
                    onSelectDate = onDateSelected,
                    onOpenDatePicker = { isDatePickerOpen = true },
                    modifier = Modifier.fillMaxWidth(),
                )

                OutlinedTextField(
                    state = titleState,
                    labelPosition = TextFieldLabelPosition.Inside(),
                    label = { Text(text = stringResource(R.string.add_transaction_title_label)) },
                    placeholder = {
                        Text(
                            text = stringResource(
                                when (uiState.type) {
                                    TransactionType.EXPENSE -> R.string.add_transaction_title_placeholder_expense
                                    TransactionType.INCOME -> R.string.add_transaction_title_placeholder_income
                                    TransactionType.TRANSFER -> R.string.add_transaction_title_placeholder_transfer
                                },
                            ),
                        )
                    },
                    colors = OutlinedTextFieldDefaults.tonalColors(),
                    lineLimits = TextFieldLineLimits.SingleLine,
                    shape = OutlinedTextFieldDefaults.roundedShape,
                    keyboardOptions = KeyboardOptions(
                        capitalization = KeyboardCapitalization.Words,
                        imeAction = ImeAction.Next,
                    ),
                    modifier = Modifier.fillMaxWidth(),
                )

                OutlinedTextField(
                    state = noteState,
                    labelPosition = TextFieldLabelPosition.Inside(),
                    label = { Text(text = stringResource(R.string.add_transaction_note_label)) },
                    placeholder = { Text(text = stringResource(R.string.add_transaction_note_placeholder)) },
                    colors = OutlinedTextFieldDefaults.tonalColors(),
                    lineLimits = TextFieldLineLimits.MultiLine(minHeightInLines = 2, maxHeightInLines = 4),
                    shape = OutlinedTextFieldDefaults.roundedShape,
                    keyboardOptions = KeyboardOptions(
                        capitalization = KeyboardCapitalization.Sentences,
                        imeAction = ImeAction.Default,
                    ),
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }

        ChremaDockedSaveBar(
            label = stringResource(
                if (uiState.isEditMode) R.string.edit_transaction_save_button else R.string.add_transaction_save_button,
            ),
            enabled = uiState.canSave,
            onClick = onSaveTransaction,
        )
    }

    if (isDatePickerOpen) {
        val datePickerState = rememberDatePickerState(initialSelectedDate = uiState.selectedDate)
        val pickedDate = datePickerState.getSelectedDate()
        DatePickerDialog(
            onDismissRequest = { isDatePickerOpen = false },
            confirmButton = {
                TextButton(
                    enabled = pickedDate != null,
                    onClick = {
                        pickedDate?.let(onDateSelected)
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

    if (uiState.isCreateCategoryDialogOpen) {
        val isIncome = uiState.type == TransactionType.INCOME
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

@Preview(name = "Add Expense - Light", showBackground = true)
@Preview(
    name = "Add Expense - Dark",
    showBackground = true,
    uiMode = Configuration.UI_MODE_NIGHT_YES,
)
@Composable
private fun AddTransactionScreenPreview() {
    val checking = Account(1, null, "Main Checking", "", BigDecimal("5250.50"))
    val savings = Account(2, null, "Savings", "", BigDecimal("9200.00"))
    val food = TransactionCategory(1, "Food & Dining", TransactionType.EXPENSE)

    ChremaTheme {
        Surface {
            AddTransactionScreen(
                uiState = AddTransactionUiState(
                    type = TransactionType.EXPENSE,
                    selectedCategoryId = 1,
                    selectedAccountId = 1,
                    selectedCategory = food,
                    selectedAccount = checking,
                    accounts = listOf(checking, savings),
                    availableCategories = listOf(
                        food,
                        TransactionCategory(2, "Groceries", TransactionType.EXPENSE),
                        TransactionCategory(3, "Transport", TransactionType.EXPENSE),
                    ),
                    canRecordTransfer = true,
                    canSave = true,
                ),
                amountState = rememberTextFieldState(initialText = "24.50"),
                titleState = rememberTextFieldState(initialText = "Lunch with team"),
                noteState = rememberTextFieldState(),
                newCategoryNameState = rememberTextFieldState(),
                onNavigateBack = {},
                onAddAccount = {},
                onTypeSelected = {},
                onCategorySelected = {},
                onOpenCreateCategoryDialog = {},
                onDismissCreateCategoryDialog = {},
                onConfirmCreateCategory = {},
                onAccountSelected = {},
                onDestinationAccountSelected = {},
                onSwapTransferAccounts = {},
                onDateSelected = {},
                onSaveTransaction = {},
            )
        }
    }
}
