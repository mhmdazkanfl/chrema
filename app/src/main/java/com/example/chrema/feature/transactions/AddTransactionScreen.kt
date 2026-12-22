package com.example.chrema.feature.transactions

import android.content.res.Configuration
import android.text.format.DateFormat
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenu
import androidx.compose.material3.ExposedDropdownMenuAnchorType
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextFieldColors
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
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
import com.example.chrema.core.format.LocaleCurrencyVisualTransformation
import com.example.chrema.core.format.formatCurrency
import com.example.chrema.core.format.sanitizeCurrencyInput
import com.example.chrema.data.repository.Account
import com.example.chrema.data.repository.TransactionCategory
import com.example.chrema.data.repository.TransactionType
import com.example.chrema.navigation.AddTransactionNavKey
import com.example.chrema.navigation.EditTransactionNavKey
import com.example.chrema.ui.theme.ChremaTheme
import java.math.BigDecimal
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

private val FORM_HORIZONTAL_PADDING = 20.dp

fun EntryProviderScope<NavKey>.addTransactionEntry(
    onNavigateBack: () -> Unit,
    onAddAccount: () -> Unit,
) {
    entry<AddTransactionNavKey> { (initialAccountId, duplicateFromTransactionId) ->
        TransactionFormRoute(
            editingTransactionId = null,
            duplicateFromTransactionId = duplicateFromTransactionId,
            initialAccountId = initialAccountId,
            onNavigateBack = onNavigateBack,
            onAddAccount = onAddAccount,
        )
    }
}

fun EntryProviderScope<NavKey>.editTransactionEntry(
    onNavigateBack: () -> Unit,
    onAddAccount: () -> Unit,
) {
    entry<EditTransactionNavKey> { (transactionId) ->
        TransactionFormRoute(
            editingTransactionId = transactionId,
            duplicateFromTransactionId = null,
            initialAccountId = null,
            onNavigateBack = onNavigateBack,
            onAddAccount = onAddAccount,
        )
    }
}

@Composable
private fun TransactionFormRoute(
    editingTransactionId: Long?,
    duplicateFromTransactionId: Long?,
    initialAccountId: Long?,
    onNavigateBack: () -> Unit,
    onAddAccount: () -> Unit,
) {
    val formViewModel: AddTransactionViewModel = viewModel(
        factory = AddTransactionViewModel.factory(
            editingTransactionId = editingTransactionId,
            duplicateFromTransactionId = duplicateFromTransactionId,
            initialAccountId = initialAccountId,
        ),
    )
    val uiState by formViewModel.uiState.collectAsStateWithLifecycle()

    LaunchedEffect(uiState.isSaved) {
        if (uiState.isSaved) {
            onNavigateBack()
        }
    }

    AddTransactionScreen(
        uiState = uiState,
        onNavigateBack = onNavigateBack,
        onAddAccount = onAddAccount,
        onTypeSelected = formViewModel::onTypeSelected,
        onAmountInputChange = formViewModel::onAmountInputChange,
        onCategorySelected = formViewModel::onCategorySelected,
        onOpenCreateCategoryDialog = formViewModel::onOpenCreateCategoryDialog,
        onDismissCreateCategoryDialog = formViewModel::onDismissCreateCategoryDialog,
        onNewCategoryNameChange = formViewModel::onNewCategoryNameChange,
        onConfirmCreateCategory = formViewModel::onConfirmCreateCategory,
        onAccountSelected = formViewModel::onAccountSelected,
        onDestinationAccountSelected = formViewModel::onDestinationAccountSelected,
        onSwapTransferAccounts = formViewModel::onSwapTransferAccounts,
        onTitleChange = formViewModel::onTitleChange,
        onNoteChange = formViewModel::onNoteChange,
        onDateSelected = formViewModel::onDateSelected,
        onSaveTransaction = formViewModel::onSaveTransaction,
    )
}

@Composable
fun AddTransactionScreen(
    uiState: AddTransactionUiState,
    onNavigateBack: () -> Unit,
    onAddAccount: () -> Unit,
    onTypeSelected: (TransactionType) -> Unit,
    onAmountInputChange: (String) -> Unit,
    onCategorySelected: (Long?) -> Unit,
    onOpenCreateCategoryDialog: () -> Unit,
    onDismissCreateCategoryDialog: () -> Unit,
    onNewCategoryNameChange: (String) -> Unit,
    onConfirmCreateCategory: () -> Unit,
    onAccountSelected: (Long) -> Unit,
    onDestinationAccountSelected: (Long) -> Unit,
    onSwapTransferAccounts: () -> Unit,
    onTitleChange: (String) -> Unit,
    onNoteChange: (String) -> Unit,
    onDateSelected: (LocalDate) -> Unit,
    onSaveTransaction: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val scrollState = rememberScrollState()
    val isScrolled by remember { derivedStateOf { scrollState.value > 0 } }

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
    val currencyVisualTransformation = remember(currencySpec) {
        LocaleCurrencyVisualTransformation(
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

    val today = remember { LocalDate.now() }
    val yesterday = remember(today) { today.minusDays(1) }
    val textFieldColors = transactionOutlinedTextFieldColors(type = uiState.type)

    var isDatePickerOpen by rememberSaveable { mutableStateOf(value = false) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .imePadding(),
    ) {
        AddTransactionTopBar(
            title = stringResource(
                if (uiState.isEditMode) {
                    R.string.edit_transaction_title
                } else {
                    R.string.add_transaction_title
                },
            ),
            isScrolled = isScrolled,
            onNavigateBack = onNavigateBack,
        )

        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(scrollState)
                .padding(horizontal = FORM_HORIZONTAL_PADDING, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp),
        ) {
            TransactionTypeSegmentedBar(
                selectedType = uiState.type,
                onSelectType = onTypeSelected,
                modifier = Modifier.fillMaxWidth(),
            )

            HeroAmountCard(
                type = uiState.type,
                amountInput = uiState.amountInput,
                currencySymbol = currencySpec.currencySymbol,
                zeroPlaceholder = zeroPlaceholder,
                currencyVisualTransformation = currencyVisualTransformation,
                textFieldColors = textFieldColors,
                error = uiState.amountError,
                onAmountChange = { raw ->
                    onAmountInputChange(sanitizeCurrencyInput(raw = raw, spec = currencySpec))
                },
                modifier = Modifier.fillMaxWidth(),
            )

            // Account Selection (Single or From/To Transfer)
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                AccountPickerField(
                    label = stringResource(
                        if (uiState.type == TransactionType.TRANSFER) {
                            R.string.add_transaction_from_account_label
                        } else {
                            R.string.add_transaction_account_label
                        },
                    ),
                    accounts = uiState.accounts,
                    selectedAccount = uiState.selectedAccount,
                    locale = locale,
                    textFieldColors = textFieldColors,
                    errorText = uiState.accountError?.let {
                        stringResource(R.string.add_transaction_account_error_required)
                    },
                    onSelectAccount = onAccountSelected,
                    modifier = Modifier.fillMaxWidth(),
                )

                if (uiState.type == TransactionType.TRANSFER) {
                    if (!uiState.canRecordTransfer) {
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.6f),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                Text(
                                    text = stringResource(
                                        R.string.add_transaction_transfer_need_two_accounts,
                                    ),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                                    modifier = Modifier.weight(1f),
                                )
                                TextButton(onClick = onAddAccount) {
                                    Text(text = stringResource(R.string.accounts_add_button))
                                }
                            }
                        }
                    } else {
                        Box(
                            modifier = Modifier.fillMaxWidth(),
                            contentAlignment = Alignment.Center,
                        ) {
                            FilledTonalIconButton(
                                onClick = onSwapTransferAccounts,
                                modifier = Modifier.size(36.dp),
                            ) {
                                Icon(
                                    painter = painterResource(R.drawable.ic_sort),
                                    contentDescription = stringResource(
                                        R.string.add_transaction_swap_accounts,
                                    ),
                                    modifier = Modifier.size(18.dp),
                                )
                            }
                        }

                        AccountPickerField(
                            label = stringResource(R.string.add_transaction_to_account_label),
                            accounts = uiState.accounts,
                            selectedAccount = uiState.selectedDestinationAccount,
                            locale = locale,
                            textFieldColors = textFieldColors,
                            errorText = uiState.destinationAccountError?.let { error ->
                                when (error) {
                                    TransactionDestinationAccountError.REQUIRED ->
                                        stringResource(R.string.add_transaction_destination_error_required)

                                    TransactionDestinationAccountError.SAME_AS_SOURCE ->
                                        stringResource(R.string.add_transaction_destination_error_same)
                                }
                            },
                            onSelectAccount = onDestinationAccountSelected,
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                }
            }

            // Category Selection (Text-only dropdown like Account Group)
            if (uiState.type != TransactionType.TRANSFER) {
                TransactionCategoryDropdownField(
                    categories = uiState.availableCategories,
                    selectedCategory = uiState.selectedCategory,
                    textFieldColors = textFieldColors,
                    onSelectCategory = onCategorySelected,
                    onCreateNewCategory = onOpenCreateCategoryDialog,
                    modifier = Modifier.fillMaxWidth(),
                )
            }

            // Date Selection
            TransactionDateSelector(
                selectedDate = uiState.selectedDate,
                today = today,
                yesterday = yesterday,
                locale = locale,
                onSelectDate = onDateSelected,
                onOpenDatePicker = { isDatePickerOpen = true },
                modifier = Modifier.fillMaxWidth(),
            )

            // Title / Merchant
            OutlinedTextField(
                value = uiState.title,
                onValueChange = onTitleChange,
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
                colors = textFieldColors,
                singleLine = true,
                shape = MaterialTheme.shapes.medium,
                keyboardOptions = KeyboardOptions(
                    capitalization = KeyboardCapitalization.Words,
                    imeAction = ImeAction.Next,
                ),
                modifier = Modifier.fillMaxWidth(),
            )

            // Optional Note
            OutlinedTextField(
                value = uiState.note,
                onValueChange = onNoteChange,
                label = { Text(text = stringResource(R.string.add_transaction_note_label)) },
                placeholder = { Text(text = stringResource(R.string.add_transaction_note_placeholder)) },
                colors = textFieldColors,
                minLines = 2,
                maxLines = 4,
                shape = MaterialTheme.shapes.medium,
                keyboardOptions = KeyboardOptions(
                    capitalization = KeyboardCapitalization.Sentences,
                    imeAction = ImeAction.Default,
                ),
                modifier = Modifier.fillMaxWidth(),
            )
        }

        // Docked Save Bar
        Surface(
            modifier = Modifier.fillMaxWidth(),
            color = MaterialTheme.colorScheme.surface,
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                Button(
                    onClick = onSaveTransaction,
                    enabled = !uiState.isSaving &&
                        !uiState.isLoadingTransaction &&
                        uiState.accounts.isNotEmpty() &&
                        ((uiState.type != TransactionType.TRANSFER) || uiState.canRecordTransfer),
                    shape = MaterialTheme.shapes.large,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = FORM_HORIZONTAL_PADDING, vertical = 14.dp)
                        .heightIn(min = 52.dp),
                ) {
                    Text(
                        text = stringResource(
                            if (uiState.isEditMode) {
                                R.string.edit_transaction_save_button
                            } else {
                                R.string.add_transaction_save_button
                            },
                        ),
                        style = MaterialTheme.typography.titleSmallEmphasized,
                    )
                }
            }
        }
    }

    if (isDatePickerOpen) {
        val datePickerState = rememberDatePickerState(
            initialSelectedDate = uiState.selectedDate,
        )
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
                ) {
                    Text(text = stringResource(R.string.action_apply))
                }
            },
            dismissButton = {
                TextButton(onClick = { isDatePickerOpen = false }) {
                    Text(text = stringResource(R.string.action_cancel))
                }
            },
        ) {
            DatePicker(state = datePickerState)
        }
    }

    if (uiState.isCreateCategoryDialogOpen) {
        CategoryNameEditorDialog(
            title = stringResource(
                if (uiState.type == TransactionType.INCOME) {
                    R.string.create_income_category_dialog_title
                } else {
                    R.string.create_expense_category_dialog_title
                },
            ),
            subtitle = stringResource(R.string.create_category_dialog_subtitle),
            placeholder = stringResource(
                if (uiState.type == TransactionType.INCOME) {
                    R.string.create_income_category_placeholder
                } else {
                    R.string.create_expense_category_placeholder
                },
            ),
            confirmLabel = stringResource(R.string.action_create),
            categoryName = uiState.newCategoryName,
            error = uiState.createCategoryError,
            isSubmitting = uiState.isCreatingCategory,
            onCategoryNameChange = onNewCategoryNameChange,
            onDismissRequest = onDismissCreateCategoryDialog,
            onConfirm = onConfirmCreateCategory,
        )
    }
}

@Composable
private fun AddTransactionTopBar(
    title: String,
    isScrolled: Boolean,
    onNavigateBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val containerColor by animateColorAsState(
        targetValue = if (isScrolled) {
            MaterialTheme.colorScheme.surfaceContainer
        } else {
            MaterialTheme.colorScheme.surface
        },
        animationSpec = MaterialTheme.motionScheme.defaultEffectsSpec(),
        label = "addTransactionTopBarColor",
    )
    val dividerAlpha by animateFloatAsState(
        targetValue = if (isScrolled) 1f else 0f,
        animationSpec = MaterialTheme.motionScheme.fastEffectsSpec(),
        label = "addTransactionTopBarDividerAlpha",
    )

    Surface(
        modifier = modifier.fillMaxWidth(),
        color = containerColor,
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                IconButton(onClick = onNavigateBack) {
                    Icon(
                        painter = painterResource(R.drawable.ic_arrow_back),
                        contentDescription = stringResource(R.string.action_back),
                    )
                }

                Text(
                    text = title,
                    style = MaterialTheme.typography.titleLargeEmphasized,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
            }

            HorizontalDivider(
                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = dividerAlpha),
            )
        }
    }
}

@Composable
private fun TransactionTypeSegmentedBar(
    selectedType: TransactionType,
    onSelectType: (TransactionType) -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier,
        shape = CircleShape,
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(4.dp)
                .selectableGroup(),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            TransactionType.entries.forEach { type ->
                val isSelected = selectedType == type
                val containerColor by animateColorAsState(
                    targetValue = if (isSelected) {
                        transactionTypeContainerColor(type)
                    } else {
                        MaterialTheme.colorScheme.surfaceContainerHigh
                    },
                    animationSpec = MaterialTheme.motionScheme.defaultEffectsSpec(),
                    label = "typeSegmentContainer_${type.name}",
                )
                val contentColor by animateColorAsState(
                    targetValue = if (isSelected) {
                        transactionTypeOnContainerColor(type)
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    },
                    animationSpec = MaterialTheme.motionScheme.defaultEffectsSpec(),
                    label = "typeSegmentContent_${type.name}",
                )

                Surface(
                    shape = CircleShape,
                    color = containerColor,
                    modifier = Modifier
                        .weight(1f)
                        .clip(CircleShape)
                        .selectable(
                            selected = isSelected,
                            role = Role.Tab,
                            onClick = { onSelectType(type) },
                        ),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 10.dp, horizontal = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center,
                    ) {
                        Icon(
                            painter = painterResource(type.iconRes()),
                            contentDescription = null,
                            tint = contentColor,
                            modifier = Modifier.size(16.dp),
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = stringResource(type.labelRes()),
                            style = MaterialTheme.typography.labelLargeEmphasized,
                            color = contentColor,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun transactionOutlinedTextFieldColors(
    type: TransactionType,
): TextFieldColors {
    val targetAccent = transactionTypeAccentColor(type)
    val accentColor by animateColorAsState(
        targetValue = targetAccent,
        animationSpec = MaterialTheme.motionScheme.defaultEffectsSpec(),
        label = "transactionFieldAccentColor",
    )
    val unfocusedBorderColor by animateColorAsState(
        targetValue = lerp(
            start = MaterialTheme.colorScheme.outline,
            stop = targetAccent,
            fraction = 0.55f,
        ),
        animationSpec = MaterialTheme.motionScheme.defaultEffectsSpec(),
        label = "transactionFieldUnfocusedBorderColor",
    )

    return OutlinedTextFieldDefaults.colors(
        focusedBorderColor = accentColor,
        unfocusedBorderColor = unfocusedBorderColor,
        focusedLabelColor = accentColor,
        cursorColor = accentColor,
    )
}

@Composable
private fun HeroAmountCard(
    type: TransactionType,
    amountInput: String,
    currencySymbol: String,
    zeroPlaceholder: String,
    currencyVisualTransformation: LocaleCurrencyVisualTransformation,
    textFieldColors: TextFieldColors,
    error: TransactionAmountError?,
    onAmountChange: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val accentContainer by animateColorAsState(
        targetValue = transactionTypeContainerColor(type).copy(alpha = 0.35f),
        animationSpec = MaterialTheme.motionScheme.defaultEffectsSpec(),
        label = "amountCardContainer",
    )
    val accentColor by animateColorAsState(
        targetValue = transactionTypeAccentColor(type),
        animationSpec = MaterialTheme.motionScheme.defaultEffectsSpec(),
        label = "amountCardAccent",
    )

    Surface(
        modifier = modifier,
        shape = MaterialTheme.shapes.extraLarge,
        color = accentContainer,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            OutlinedTextField(
                value = amountInput,
                onValueChange = onAmountChange,
                label = { Text(text = stringResource(R.string.add_transaction_amount_label)) },
                prefix = if (currencySymbol.isNotEmpty()) {
                    {
                        Text(
                            text = currencySymbol,
                            style = MaterialTheme.typography.headlineSmallEmphasized,
                            color = accentColor.copy(alpha = 0.8f),
                            modifier = Modifier.padding(end = 6.dp),
                        )
                    }
                } else {
                    null
                },
                placeholder = {
                    Text(
                        text = zeroPlaceholder,
                        style = MaterialTheme.typography.headlineSmallEmphasized.copy(
                            fontFeatureSettings = "tnum",
                        ),
                    )
                },
                textStyle = MaterialTheme.typography.headlineSmallEmphasized.copy(
                    fontFeatureSettings = "tnum",
                    color = accentColor,
                ),
                colors = textFieldColors,
                visualTransformation = currencyVisualTransformation,
                isError = error != null,
                supportingText = error?.let {
                    {
                        Text(text = stringResource(R.string.add_transaction_amount_error_invalid))
                    }
                },
                singleLine = true,
                shape = MaterialTheme.shapes.large,
                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.Decimal,
                    imeAction = ImeAction.Next,
                ),
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun TransactionCategoryDropdownField(
    categories: List<TransactionCategory>,
    selectedCategory: TransactionCategory?,
    textFieldColors: TextFieldColors,
    onSelectCategory: (Long?) -> Unit,
    onCreateNewCategory: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var expanded by remember { mutableStateOf(value = false) }
    val chevronRotation by animateFloatAsState(
        targetValue = if (expanded) 180f else 0f,
        animationSpec = MaterialTheme.motionScheme.fastSpatialSpec(),
        label = "categoryDropdownChevronRotation",
    )

    ExposedDropdownMenuBox(
        expanded = expanded,
        onExpandedChange = { expanded = it },
        modifier = modifier,
    ) {
        OutlinedTextField(
            value = selectedCategory?.name.orEmpty(),
            onValueChange = {},
            readOnly = true,
            label = { Text(text = stringResource(R.string.add_transaction_category_label)) },
            placeholder = {
                Text(text = stringResource(R.string.add_transaction_category_placeholder))
            },
            colors = textFieldColors,
            trailingIcon = {
                Icon(
                    painter = painterResource(R.drawable.ic_keyboard_arrow_down),
                    contentDescription = null,
                    modifier = Modifier.rotate(chevronRotation),
                )
            },
            singleLine = true,
            shape = MaterialTheme.shapes.medium,
            modifier = Modifier
                .menuAnchor(ExposedDropdownMenuAnchorType.PrimaryNotEditable)
                .fillMaxWidth(),
        )

        ExposedDropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false },
            shape = MaterialTheme.shapes.large,
        ) {
            val isNoneSelected = selectedCategory == null
            DropdownMenuItem(
                text = {
                    Text(
                        text = stringResource(R.string.add_transaction_category_none),
                        style = if (isNoneSelected) {
                            MaterialTheme.typography.titleSmallEmphasized
                        } else {
                            MaterialTheme.typography.bodyLarge
                        },
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                },
                trailingIcon = if (isNoneSelected) {
                    {
                        Icon(
                            painter = painterResource(R.drawable.ic_check),
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                } else {
                    null
                },
                onClick = {
                    expanded = false
                    onSelectCategory(null)
                },
            )

            categories.forEach { category ->
                val isSelected = selectedCategory?.id == category.id
                DropdownMenuItem(
                    text = {
                        Text(
                            text = category.name,
                            style = if (isSelected) {
                                MaterialTheme.typography.titleSmallEmphasized
                            } else {
                                MaterialTheme.typography.bodyLarge
                            },
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    },
                    trailingIcon = if (isSelected) {
                        {
                            Icon(
                                painter = painterResource(R.drawable.ic_check),
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(18.dp),
                            )
                        }
                    } else {
                        null
                    },
                    onClick = {
                        expanded = false
                        onSelectCategory(category.id)
                    },
                )
            }

            HorizontalDivider(
                modifier = Modifier.padding(vertical = 4.dp),
                color = MaterialTheme.colorScheme.outlineVariant,
            )

            DropdownMenuItem(
                text = {
                    Text(
                        text = stringResource(R.string.add_transaction_category_create_action),
                        style = MaterialTheme.typography.titleSmallEmphasized,
                        color = MaterialTheme.colorScheme.primary,
                    )
                },
                leadingIcon = {
                    Icon(
                        painter = painterResource(R.drawable.ic_add),
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp),
                    )
                },
                onClick = {
                    expanded = false
                    onCreateNewCategory()
                },
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AccountPickerField(
    label: String,
    accounts: List<Account>,
    selectedAccount: Account?,
    locale: Locale,
    textFieldColors: TextFieldColors,
    errorText: String?,
    onSelectAccount: (Long) -> Unit,
    modifier: Modifier = Modifier,
) {
    var expanded by remember { mutableStateOf(value = false) }
    val chevronRotation by animateFloatAsState(
        targetValue = if (expanded) 180f else 0f,
        animationSpec = MaterialTheme.motionScheme.fastSpatialSpec(),
        label = "accountPickerChevron",
    )

    val selectedBalanceText = selectedAccount?.let { account ->
        remember(account.balance, locale) {
            formatCurrency(amount = account.balance, locale = locale)
        }
    }

    ExposedDropdownMenuBox(
        expanded = expanded,
        onExpandedChange = { expanded = it },
        modifier = modifier,
    ) {
        OutlinedTextField(
            value = selectedAccount?.name.orEmpty(),
            onValueChange = {},
            readOnly = true,
            label = { Text(text = label) },
            placeholder = { Text(text = stringResource(R.string.add_transaction_account_placeholder)) },
            colors = textFieldColors,
            isError = errorText != null,
            supportingText = errorText?.let { message -> { Text(text = message) } },
            trailingIcon = {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.padding(end = 12.dp),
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
                        modifier = Modifier.rotate(chevronRotation),
                    )
                }
            },
            singleLine = true,
            shape = MaterialTheme.shapes.medium,
            modifier = Modifier
                .fillMaxWidth()
                .menuAnchor(type = ExposedDropdownMenuAnchorType.PrimaryNotEditable),
        )

        ExposedDropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false },
        ) {
            accounts.forEach { account ->
                val formattedBalance = remember(account.balance, locale) {
                    formatCurrency(amount = account.balance, locale = locale)
                }
                val isSelected = account.id == selectedAccount?.id
                DropdownMenuItem(
                    text = {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            Text(
                                text = account.name,
                                style = MaterialTheme.typography.bodyLarge,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f),
                            )
                            Text(
                                text = formattedBalance,
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontFeatureSettings = "tnum",
                                ),
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                            )
                        }
                    },
                    trailingIcon = if (isSelected) {
                        {
                            Icon(
                                painter = painterResource(R.drawable.ic_check),
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(18.dp),
                            )
                        }
                    } else {
                        null
                    },
                    onClick = {
                        expanded = false
                        onSelectAccount(account.id)
                    },
                )
            }
        }
    }
}

@Composable
private fun TransactionDateSelector(
    selectedDate: LocalDate,
    today: LocalDate,
    yesterday: LocalDate,
    locale: Locale,
    onSelectDate: (LocalDate) -> Unit,
    onOpenDatePicker: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val dateFormatter = remember(locale) {
        DateTimeFormatter.ofPattern(DateFormat.getBestDateTimePattern(locale, "yMMMd"), locale)
    }
    val customDateSelected = (selectedDate != today) && (selectedDate != yesterday)
    val customLabel = if (customDateSelected) {
        remember(selectedDate, dateFormatter) { selectedDate.format(dateFormatter) }
    } else {
        stringResource(R.string.add_transaction_pick_date)
    }

    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text(
            text = stringResource(R.string.add_transaction_date_label),
            style = MaterialTheme.typography.titleSmallEmphasized,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.padding(horizontal = 2.dp),
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            FilterChip(
                selected = selectedDate == today,
                onClick = { onSelectDate(today) },
                label = { Text(text = stringResource(R.string.transactions_date_today)) },
            )

            FilterChip(
                selected = selectedDate == yesterday,
                onClick = { onSelectDate(yesterday) },
                label = { Text(text = stringResource(R.string.transactions_date_yesterday)) },
            )

            FilterChip(
                selected = customDateSelected,
                onClick = onOpenDatePicker,
                leadingIcon = {
                    Icon(
                        painter = painterResource(R.drawable.ic_calendar_today),
                        contentDescription = null,
                        modifier = Modifier.size(16.dp),
                    )
                },
                label = {
                    Text(
                        text = customLabel,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                },
            )
        }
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
    ChremaTheme {
        Surface {
            AddTransactionScreen(
                uiState = AddTransactionUiState(
                    type = TransactionType.EXPENSE,
                    amountInput = "24.50",
                    selectedCategoryId = 1,
                    selectedAccountId = 1,
                    accounts = listOf(
                        Account(1, null, "Main Checking", "", BigDecimal("5250.50")),
                        Account(2, null, "Savings", "", BigDecimal("9200.00")),
                    ),
                    availableCategories = listOf(
                        TransactionCategory(1, "Food & Dining", TransactionType.EXPENSE),
                        TransactionCategory(2, "Groceries", TransactionType.EXPENSE),
                    ),
                    title = "Lunch with team",
                ),
                onNavigateBack = {},
                onAddAccount = {},
                onTypeSelected = {},
                onAmountInputChange = {},
                onCategorySelected = {},
                onOpenCreateCategoryDialog = {},
                onDismissCreateCategoryDialog = {},
                onNewCategoryNameChange = {},
                onConfirmCreateCategory = {},
                onAccountSelected = {},
                onDestinationAccountSelected = {},
                onSwapTransferAccounts = {},
                onTitleChange = {},
                onNoteChange = {},
                onDateSelected = {},
                onSaveTransaction = {},
            )
        }
    }
}
