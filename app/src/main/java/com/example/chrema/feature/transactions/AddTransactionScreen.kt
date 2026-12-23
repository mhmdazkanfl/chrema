package com.example.chrema.feature.transactions

import android.content.res.Configuration
import android.text.format.DateFormat
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.InputTransformation
import androidx.compose.foundation.text.input.TextFieldBuffer
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.foundation.text.input.setTextAndPlaceCursorAtEnd
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ButtonGroupDefaults
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.DropdownMenuGroup
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.DropdownMenuPopup
import androidx.compose.material3.ExposedDropdownMenuAnchorType
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.FilledTonalToggleButton
import androidx.compose.material3.FilledTonalToggleButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorPosition
import androidx.compose.material3.MenuDefaults
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.SelectableDropdownMenuItem
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextFieldColors
import androidx.compose.material3.TextFieldLabelPosition
import androidx.compose.material3.ToggleButtonSize
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.getSelectedDate
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation3.runtime.EntryProviderScope
import androidx.navigation3.runtime.NavKey
import com.example.chrema.R
import com.example.chrema.core.format.LocaleCurrencyFormatSpec
import com.example.chrema.core.format.LocaleCurrencyOutputTransformation
import com.example.chrema.core.format.formatCurrency
import com.example.chrema.core.format.sanitizeCurrencyInput
import com.example.chrema.data.repository.Account
import com.example.chrema.data.repository.TransactionCategory
import com.example.chrema.data.repository.TransactionType
import com.example.chrema.navigation.AddTransactionNavKey
import com.example.chrema.navigation.EditTransactionNavKey
import com.example.chrema.ui.DropdownOptionsScrollColumn
import com.example.chrema.ui.theme.ChremaTheme
import java.math.BigDecimal
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

private val FORM_HORIZONTAL_PADDING = 20.dp
private val MENU_SHADOW_HORIZONTAL_PADDING = 8.dp
private val MENU_SHADOW_TOP_PADDING = 4.dp
private val MENU_SHADOW_BOTTOM_PADDING = 12.dp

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
        amountState = formViewModel.amountState,
        titleState = formViewModel.titleState,
        noteState = formViewModel.noteState,
        newCategoryNameState = formViewModel.newCategoryNameState,
        onNavigateBack = onNavigateBack,
        onAddAccount = onAddAccount,
        onTypeSelected = formViewModel::onTypeSelected,
        onCategorySelected = formViewModel::onCategorySelected,
        onOpenCreateCategoryDialog = formViewModel::onOpenCreateCategoryDialog,
        onDismissCreateCategoryDialog = formViewModel::onDismissCreateCategoryDialog,
        onConfirmCreateCategory = formViewModel::onConfirmCreateCategory,
        onAccountSelected = formViewModel::onAccountSelected,
        onDestinationAccountSelected = formViewModel::onDestinationAccountSelected,
        onSwapTransferAccounts = formViewModel::onSwapTransferAccounts,
        onDateSelected = formViewModel::onDateSelected,
        onSaveTransaction = formViewModel::onSaveTransaction,
    )
}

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
    val currencyInputTransformation = remember(currencySpec) {
        PositiveCurrencyInputTransformation(currencySpec)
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
                amountState = amountState,
                currencySymbol = currencySpec.currencySymbol,
                zeroPlaceholder = zeroPlaceholder,
                currencyInputTransformation = currencyInputTransformation,
                currencyOutputTransformation = currencyOutputTransformation,
                textFieldColors = textFieldColors,
                error = uiState.amountError,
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
                                TextButton(
                                    onClick = onAddAccount,
                                    shapes = ButtonDefaults.shapes(),
                                ) {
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
                                shapes = IconButtonDefaults.shapes(),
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
                colors = textFieldColors,
                lineLimits = TextFieldLineLimits.SingleLine,
                shape = OutlinedTextFieldDefaults.roundedShape,
                keyboardOptions = KeyboardOptions(
                    capitalization = KeyboardCapitalization.Words,
                    imeAction = ImeAction.Next,
                ),
                modifier = Modifier.fillMaxWidth(),
            )

            // Optional Note
            OutlinedTextField(
                state = noteState,
                labelPosition = TextFieldLabelPosition.Inside(),
                label = { Text(text = stringResource(R.string.add_transaction_note_label)) },
                placeholder = { Text(text = stringResource(R.string.add_transaction_note_placeholder)) },
                colors = textFieldColors,
                lineLimits = TextFieldLineLimits.MultiLine(
                    minHeightInLines = 2,
                    maxHeightInLines = 4,
                ),
                shape = OutlinedTextFieldDefaults.roundedShape,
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
                    shapes = ButtonDefaults.shapesFor(ButtonDefaults.MediumContainerHeight),
                    enabled = !uiState.isSaving &&
                        !uiState.isLoadingTransaction &&
                        uiState.accounts.isNotEmpty() &&
                        ((uiState.type != TransactionType.TRANSFER) || uiState.canRecordTransfer),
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
            categoryNameState = newCategoryNameState,
            error = uiState.createCategoryError,
            isSubmitting = uiState.isCreatingCategory,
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
            TopAppBar(
                title = {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleLargeEmphasized,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                },
                subtitle = {},
                navigationIcon = {
                    IconButton(
                        onClick = onNavigateBack,
                        shapes = IconButtonDefaults.shapes(),
                    ) {
                        Icon(
                            painter = painterResource(R.drawable.ic_arrow_back),
                            contentDescription = stringResource(R.string.action_back),
                        )
                    }
                },
                windowInsets = WindowInsets(0, 0, 0, 0),
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = Color.Transparent,
                ),
            )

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
    val types = TransactionType.entries

    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(ButtonGroupDefaults.ConnectedSpaceBetween),
    ) {
        types.forEachIndexed { index, type ->
            val isSelected = selectedType == type
            val shapes = when (index) {
                0 -> ButtonGroupDefaults.connectedLeadingButtonShapes()
                types.lastIndex -> ButtonGroupDefaults.connectedTrailingButtonShapes()
                else -> ButtonGroupDefaults.connectedMiddleButtonShapes()
            }

            FilledTonalToggleButton(
                checked = isSelected,
                onCheckedChange = { checked ->
                    if (checked) {
                        onSelectType(type)
                    }
                },
                buttonSize = ToggleButtonSize.Small,
                shapes = shapes,
                colors = FilledTonalToggleButtonDefaults.colors(
                    containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                    contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                    checkedContainerColor = transactionTypeContainerColor(type),
                    checkedContentColor = transactionTypeOnContainerColor(type),
                ),
                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 8.dp),
                icon = {
                    Icon(
                        painter = painterResource(type.iconRes()),
                        contentDescription = null,
                        modifier = Modifier.size(16.dp),
                    )
                },
                modifier = Modifier.weight(1f),
            ) {
                Text(
                    text = stringResource(type.labelRes()),
                    style = MaterialTheme.typography.labelLargeEmphasized,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

private class PositiveCurrencyInputTransformation(
    private val spec: LocaleCurrencyFormatSpec,
) : InputTransformation {
    override fun TextFieldBuffer.transformInput() {
        val proposed = asCharSequence().toString()
        val sanitized = sanitizeCurrencyInput(raw = proposed, spec = spec).removePrefix("-")
        if (sanitized == proposed) return

        if (sanitized == originalText.toString()) {
            revertAllChanges()
        } else {
            replace(start = 0, end = length, text = sanitized)
        }
    }

    override fun equals(other: Any?): Boolean =
        (this === other) || (
            (other is PositiveCurrencyInputTransformation) && (spec == other.spec)
            )

    override fun hashCode(): Int = spec.hashCode()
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
            start = MaterialTheme.colorScheme.outlineVariant,
            stop = targetAccent,
            fraction = 0.45f,
        ),
        animationSpec = MaterialTheme.motionScheme.defaultEffectsSpec(),
        label = "transactionFieldUnfocusedBorderColor",
    )

    return OutlinedTextFieldDefaults.tonalColors().copy(
        focusedIndicatorColor = accentColor,
        unfocusedIndicatorColor = unfocusedBorderColor,
        focusedLabelColor = accentColor,
        cursorColor = accentColor,
    )
}

@Composable
private fun HeroAmountCard(
    type: TransactionType,
    amountState: TextFieldState,
    currencySymbol: String,
    zeroPlaceholder: String,
    currencyInputTransformation: InputTransformation,
    currencyOutputTransformation: LocaleCurrencyOutputTransformation,
    textFieldColors: TextFieldColors,
    error: TransactionAmountError?,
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
                state = amountState,
                labelPosition = TextFieldLabelPosition.Inside(),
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
                inputTransformation = currencyInputTransformation,
                outputTransformation = currencyOutputTransformation,
                isError = error != null,
                supportingText = error?.let {
                    {
                        Text(text = stringResource(R.string.add_transaction_amount_error_invalid))
                    }
                },
                lineLimits = TextFieldLineLimits.SingleLine,
                shape = OutlinedTextFieldDefaults.roundedShape,
                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.Decimal,
                    imeAction = ImeAction.Next,
                ),
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

@Composable
private fun TransactionCategoryDropdownField(
    categories: List<TransactionCategory>,
    selectedCategory: TransactionCategory?,
    textFieldColors: TextFieldColors,
    onSelectCategory: (Long?) -> Unit,
    onCreateNewCategory: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val density = LocalDensity.current
    var anchorWidthPx by remember { mutableIntStateOf(value = 0) }
    var expanded by remember { mutableStateOf(value = false) }
    val selectedCategoryText = selectedCategory?.name.orEmpty()
    val categoryFieldState = rememberTextFieldState(initialText = selectedCategoryText)
    LaunchedEffect(selectedCategoryText) {
        if (categoryFieldState.text.toString() != selectedCategoryText) {
            categoryFieldState.setTextAndPlaceCursorAtEnd(selectedCategoryText)
        }
    }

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
            state = categoryFieldState,
            readOnly = true,
            labelPosition = TextFieldLabelPosition.Inside(),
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
            lineLimits = TextFieldLineLimits.SingleLine,
            shape = OutlinedTextFieldDefaults.roundedShape,
            modifier = Modifier
                .menuAnchor(ExposedDropdownMenuAnchorType.PrimaryNotEditable)
                .fillMaxWidth()
                .onSizeChanged { size -> anchorWidthPx = size.width },
        )

        DropdownMenuPopup(
            expanded = expanded,
            onDismissRequest = { expanded = false },
            popupPositionProvider = MenuDefaults.rememberDropdownMenuPopupPositionProvider(
                dropdownMenuAnchorPosition = MenuAnchorPosition.Below,
                offset = DpOffset(x = -MENU_SHADOW_HORIZONTAL_PADDING, y = 0.dp),
            ),
            modifier = Modifier
                .exposedDropdownSize(matchAnchorWidth = false)
                .padding(
                    start = MENU_SHADOW_HORIZONTAL_PADDING,
                    top = MENU_SHADOW_TOP_PADDING,
                    end = MENU_SHADOW_HORIZONTAL_PADDING,
                    bottom = MENU_SHADOW_BOTTOM_PADDING,
                ),
        ) {
            val optionCount = categories.size + 1
            val groupModifier = if (anchorWidthPx > 0) {
                Modifier.width(with(density) { anchorWidthPx.toDp() })
            } else {
                Modifier.fillMaxWidth()
            }

            DropdownMenuGroup(
                shapes = MenuDefaults.groupShape(index = 0, count = 2),
                modifier = groupModifier,
            ) {
                DropdownOptionsScrollColumn(
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    val isNoneSelected = selectedCategory == null
                    SelectableDropdownMenuItem(
                        selected = isNoneSelected,
                        onClick = {
                            expanded = false
                            onSelectCategory(null)
                        },
                        text = {
                            Text(
                                text = stringResource(R.string.add_transaction_category_none),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        },
                        shapes = MenuDefaults.itemShape(index = 0, count = optionCount),
                        selectedLeadingIcon = {
                            Icon(
                                painter = painterResource(R.drawable.ic_check),
                                contentDescription = null,
                                modifier = Modifier.size(MenuDefaults.LeadingIconSize),
                            )
                        },
                    )

                    categories.forEachIndexed { index, category ->
                        val isSelected = selectedCategory?.id == category.id
                        SelectableDropdownMenuItem(
                            selected = isSelected,
                            onClick = {
                                expanded = false
                                onSelectCategory(category.id)
                            },
                            text = {
                                Text(
                                    text = category.name,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            },
                            shapes = MenuDefaults.itemShape(index = index + 1, count = optionCount),
                            selectedLeadingIcon = {
                                Icon(
                                    painter = painterResource(R.drawable.ic_check),
                                    contentDescription = null,
                                    modifier = Modifier.size(MenuDefaults.LeadingIconSize),
                                )
                            },
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(MenuDefaults.GroupSpacing))

            DropdownMenuGroup(
                shapes = MenuDefaults.groupShape(index = 1, count = 2),
                modifier = groupModifier,
            ) {
                DropdownMenuItem(
                    onClick = {
                        expanded = false
                        onCreateNewCategory()
                    },
                    text = {
                        Text(
                            text = stringResource(R.string.add_transaction_category_create_action),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    },
                    shape = MenuDefaults.standaloneItemShape,
                    leadingIcon = {
                        Icon(
                            painter = painterResource(R.drawable.ic_add),
                            contentDescription = null,
                            modifier = Modifier.size(MenuDefaults.LeadingIconSize),
                        )
                    },
                    colors = MenuDefaults.itemColors(
                        textColor = MaterialTheme.colorScheme.primary,
                        leadingIconColor = MaterialTheme.colorScheme.primary,
                    ),
                )
            }
        }
    }
}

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
    val density = LocalDensity.current
    var anchorWidthPx by remember { mutableIntStateOf(value = 0) }
    var expanded by remember { mutableStateOf(value = false) }
    val selectedAccountText = selectedAccount?.name.orEmpty()
    val accountFieldState = rememberTextFieldState(initialText = selectedAccountText)
    LaunchedEffect(selectedAccountText) {
        if (accountFieldState.text.toString() != selectedAccountText) {
            accountFieldState.setTextAndPlaceCursorAtEnd(selectedAccountText)
        }
    }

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
            state = accountFieldState,
            readOnly = true,
            labelPosition = TextFieldLabelPosition.Inside(),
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
                offset = DpOffset(x = -MENU_SHADOW_HORIZONTAL_PADDING, y = 0.dp),
            ),
            modifier = Modifier
                .exposedDropdownSize(matchAnchorWidth = false)
                .padding(
                    start = MENU_SHADOW_HORIZONTAL_PADDING,
                    top = MENU_SHADOW_TOP_PADDING,
                    end = MENU_SHADOW_HORIZONTAL_PADDING,
                    bottom = MENU_SHADOW_BOTTOM_PADDING,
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
                DropdownOptionsScrollColumn(
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    accounts.forEachIndexed { index, account ->
                        val formattedBalance = remember(account.balance, locale) {
                            formatCurrency(amount = account.balance, locale = locale)
                        }
                        val isSelected = account.id == selectedAccount?.id
                        SelectableDropdownMenuItem(
                            selected = isSelected,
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
                            shapes = MenuDefaults.itemShape(index = index, count = accounts.size),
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
                shapes = FilterChipDefaults.shapes(),
                label = { Text(text = stringResource(R.string.transactions_date_today)) },
            )

            FilterChip(
                selected = selectedDate == yesterday,
                onClick = { onSelectDate(yesterday) },
                shapes = FilterChipDefaults.shapes(),
                label = { Text(text = stringResource(R.string.transactions_date_yesterday)) },
            )

            FilterChip(
                selected = customDateSelected,
                onClick = onOpenDatePicker,
                shapes = FilterChipDefaults.shapes(),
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
