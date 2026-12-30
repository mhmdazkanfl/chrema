package com.example.chrema.feature.liabilities.form

import android.content.res.Configuration
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.InputTransformation
import androidx.compose.foundation.text.input.TextFieldBuffer
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextFieldLabelPosition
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
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.tooling.preview.Preview
import com.example.chrema.R
import com.example.chrema.core.format.rememberAppLocale
import com.example.chrema.core.format.rememberCurrencyInputFormatters
import com.example.chrema.data.local.entity.LiabilityCategory
import com.example.chrema.data.local.entity.LiabilityType
import com.example.chrema.ui.ChremaTopAppBar
import com.example.chrema.ui.components.ChremaCurrencyTextField
import com.example.chrema.ui.components.ChremaDockedSaveBar
import com.example.chrema.ui.components.rememberIsScrolledState
import com.example.chrema.ui.theme.ChremaTheme
import com.example.chrema.ui.theme.ChremaThemeDefaults
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset

@OptIn(ExperimentalMaterial3ExpressiveApi::class, ExperimentalMaterial3Api::class)
@Composable
fun AddLiabilityScreen(
    uiState: AddLiabilityUiState,
    nameState: TextFieldState,
    lenderState: TextFieldState,
    currentBalanceState: TextFieldState,
    originalAmountState: TextFieldState,
    creditLimitState: TextFieldState,
    aprState: TextFieldState,
    minPaymentState: TextFieldState,
    noteState: TextFieldState,
    onNavigateBack: () -> Unit,
    onCategorySelected: (LiabilityCategory) -> Unit,
    onTypeSelected: (LiabilityType) -> Unit,
    onDueDaySelected: (Int?) -> Unit,
    onStartedDateSelected: (LocalDate) -> Unit,
    onTargetPayoffDateSelected: (LocalDate?) -> Unit,
    onIncludeInNetWorthChanged: (Boolean) -> Unit,
    onSaveLiability: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val spacing = ChremaThemeDefaults.spacing
    val scrollState = rememberScrollState()
    val isScrolled by scrollState.rememberIsScrolledState()
    var isDueDaySheetOpen by rememberSaveable { mutableStateOf(false) }
    var isStartDatePickerOpen by rememberSaveable { mutableStateOf(false) }
    var isTargetDatePickerOpen by rememberSaveable { mutableStateOf(false) }

    val locale = rememberAppLocale()
    val currencyFormatters = rememberCurrencyInputFormatters(
        locale = locale,
        allowNegative = false,
        includeAffixes = false,
    )
    val fadeSpec = MaterialTheme.motionScheme.fastEffectsSpec<Float>()

    Column(modifier = modifier.fillMaxSize()) {
        ChremaTopAppBar(
            title = stringResource(
                if (uiState.isEditMode) {
                    R.string.edit_liability_title
                } else {
                    R.string.add_liability_title
                },
            ),
            isScrolled = isScrolled,
            onNavigateBack = onNavigateBack,
        )

        if (uiState.isLoadingLiability) {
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
                OutlinedTextField(
                    state = nameState,
                    labelPosition = TextFieldLabelPosition.Inside(),
                    label = { Text(text = stringResource(R.string.liability_form_name_label)) },
                    placeholder = { Text(text = stringResource(R.string.liability_form_name_placeholder)) },
                    isError = uiState.nameError != null,
                    supportingText = uiState.nameError?.let {
                        { Text(text = stringResource(R.string.liability_form_name_error_blank)) }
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

                LiabilityCategorySelectorSection(
                    selectedCategory = uiState.selectedCategory,
                    onCategorySelected = onCategorySelected,
                )

                LiabilityTypeSelectorSection(
                    selectedType = uiState.selectedType,
                    onTypeSelected = onTypeSelected,
                )

                OutlinedTextField(
                    state = lenderState,
                    labelPosition = TextFieldLabelPosition.Inside(),
                    label = { Text(text = stringResource(R.string.liability_form_lender_label)) },
                    placeholder = { Text(text = stringResource(R.string.liability_form_lender_placeholder)) },
                    lineLimits = TextFieldLineLimits.SingleLine,
                    shape = OutlinedTextFieldDefaults.roundedShape,
                    colors = OutlinedTextFieldDefaults.tonalColors(),
                    keyboardOptions = KeyboardOptions(
                        capitalization = KeyboardCapitalization.Words,
                        imeAction = ImeAction.Next,
                    ),
                    modifier = Modifier.fillMaxWidth(),
                )

                ChremaCurrencyTextField(
                    state = currentBalanceState,
                    formatters = currencyFormatters,
                    label = { Text(text = stringResource(R.string.liability_form_balance_label)) },
                    errorText = uiState.balanceError?.let {
                        stringResource(R.string.liability_form_balance_error_invalid)
                    },
                    textStyle = MaterialTheme.typography.headlineSmallEmphasized,
                    imeAction = ImeAction.Next,
                )

                AnimatedContent(
                    targetState = uiState.selectedType == LiabilityType.REVOLVING,
                    transitionSpec = {
                        fadeIn(animationSpec = fadeSpec) togetherWith fadeOut(animationSpec = fadeSpec)
                    },
                    label = "liabilityPrincipalOrLimitField",
                ) { isRevolving ->
                    if (isRevolving) {
                        ChremaCurrencyTextField(
                            state = creditLimitState,
                            formatters = currencyFormatters,
                            label = { Text(text = stringResource(R.string.liability_form_credit_limit_label)) },
                            errorText = uiState.creditLimitError?.let {
                                stringResource(R.string.liability_form_credit_limit_error_invalid)
                            },
                            supportingText = {
                                Text(text = stringResource(R.string.liability_form_credit_limit_supporting))
                            },
                            textStyle = MaterialTheme.typography.titleLargeEmphasized,
                            imeAction = ImeAction.Next,
                        )
                    } else {
                        ChremaCurrencyTextField(
                            state = originalAmountState,
                            formatters = currencyFormatters,
                            label = { Text(text = stringResource(R.string.liability_form_original_amount_label)) },
                            errorText = uiState.originalAmountError?.let {
                                stringResource(R.string.liability_form_original_amount_error_invalid)
                            },
                            supportingText = {
                                Text(text = stringResource(R.string.liability_form_original_amount_supporting))
                            },
                            textStyle = MaterialTheme.typography.titleLargeEmphasized,
                            imeAction = ImeAction.Next,
                        )
                    }
                }

                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(spacing.formLabelGap),
                ) {
                    Text(
                        text = stringResource(R.string.liability_form_terms_title),
                        style = MaterialTheme.typography.titleSmallEmphasized,
                        color = MaterialTheme.colorScheme.onSurface,
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(spacing.md),
                    ) {
                        OutlinedTextField(
                            state = aprState,
                            labelPosition = TextFieldLabelPosition.Inside(),
                            label = { Text(text = stringResource(R.string.liability_form_apr_label)) },
                            placeholder = { Text(text = stringResource(R.string.liability_form_apr_placeholder)) },
                            suffix = {
                                Text(
                                    text = "%",
                                    style = MaterialTheme.typography.titleMediumEmphasized,
                                )
                            },
                            isError = uiState.aprError != null,
                            supportingText = uiState.aprError?.let {
                                { Text(text = stringResource(R.string.liability_form_apr_error_invalid)) }
                            },
                            inputTransformation = AprInputTransformation,
                            lineLimits = TextFieldLineLimits.SingleLine,
                            textStyle = MaterialTheme.typography.titleMediumEmphasized.copy(
                                fontFeatureSettings = "tnum",
                            ),
                            shape = OutlinedTextFieldDefaults.roundedShape,
                            colors = OutlinedTextFieldDefaults.tonalColors(),
                            keyboardOptions = KeyboardOptions(
                                keyboardType = KeyboardType.Decimal,
                                imeAction = ImeAction.Next,
                            ),
                            modifier = Modifier.weight(0.9f),
                        )

                        ChremaCurrencyTextField(
                            state = minPaymentState,
                            formatters = currencyFormatters,
                            label = { Text(text = stringResource(R.string.liability_form_min_payment_label)) },
                            errorText = uiState.minPaymentError?.let {
                                stringResource(R.string.liability_form_min_payment_error_invalid)
                            },
                            textStyle = MaterialTheme.typography.titleMediumEmphasized,
                            imeAction = ImeAction.Next,
                            modifier = Modifier.weight(1.1f),
                        )
                    }
                }

                LiabilityScheduleAndNetWorthSection(
                    dueDayOfMonth = uiState.dueDayOfMonth,
                    startedDate = uiState.startedDate,
                    targetPayoffDate = uiState.targetPayoffDate,
                    includeInNetWorth = uiState.includeInNetWorth,
                    locale = locale,
                    onOpenDueDaySheet = { isDueDaySheetOpen = true },
                    onOpenStartDatePicker = { isStartDatePickerOpen = true },
                    onOpenTargetDatePicker = { isTargetDatePickerOpen = true },
                    onIncludeInNetWorthChanged = onIncludeInNetWorthChanged,
                )

                OutlinedTextField(
                    state = noteState,
                    labelPosition = TextFieldLabelPosition.Inside(),
                    label = { Text(text = stringResource(R.string.liability_form_note_label)) },
                    placeholder = { Text(text = stringResource(R.string.liability_form_note_placeholder)) },
                    lineLimits = TextFieldLineLimits.MultiLine(
                        minHeightInLines = 3,
                        maxHeightInLines = 5,
                    ),
                    shape = OutlinedTextFieldDefaults.roundedShape,
                    colors = OutlinedTextFieldDefaults.tonalColors(),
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
                if (uiState.isEditMode) {
                    R.string.liability_form_save_changes_button
                } else {
                    R.string.liability_form_save_button
                },
            ),
            enabled = !uiState.isSaving && !uiState.isLoadingLiability,
            onClick = onSaveLiability,
        )
    }

    if (isDueDaySheetOpen) {
        DueDayPickerBottomSheet(
            selectedDay = uiState.dueDayOfMonth,
            locale = locale,
            onSelectDay = onDueDaySelected,
            onDismissRequest = { isDueDaySheetOpen = false },
        )
    }

    if (isStartDatePickerOpen) {
        val initialMillis = remember(uiState.startedDate) {
            uiState.startedDate.atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()
        }
        val datePickerState = rememberDatePickerState(initialSelectedDateMillis = initialMillis)
        DatePickerDialog(
            onDismissRequest = { isStartDatePickerOpen = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        datePickerState.selectedDateMillis?.let { millis ->
                            val picked = Instant.ofEpochMilli(millis)
                                .atZone(ZoneOffset.UTC)
                                .toLocalDate()
                            onStartedDateSelected(picked)
                        }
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

    if (isTargetDatePickerOpen) {
        val initialDate = uiState.targetPayoffDate ?: LocalDate.now().plusYears(3)
        val initialMillis = remember(initialDate) {
            initialDate.atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()
        }
        val datePickerState = rememberDatePickerState(initialSelectedDateMillis = initialMillis)
        DatePickerDialog(
            onDismissRequest = { isTargetDatePickerOpen = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        datePickerState.selectedDateMillis?.let { millis ->
                            val picked = Instant.ofEpochMilli(millis)
                                .atZone(ZoneOffset.UTC)
                                .toLocalDate()
                            onTargetPayoffDateSelected(picked)
                        }
                        isTargetDatePickerOpen = false
                    },
                    shapes = ButtonDefaults.shapes(),
                ) {
                    Text(text = stringResource(R.string.action_apply))
                }
            },
            dismissButton = {
                Row {
                    if (uiState.targetPayoffDate != null) {
                        TextButton(
                            onClick = {
                                onTargetPayoffDateSelected(null)
                                isTargetDatePickerOpen = false
                            },
                            shapes = ButtonDefaults.shapes(),
                        ) {
                            Text(text = stringResource(R.string.liability_form_target_payoff_clear))
                        }
                    }
                    TextButton(
                        onClick = { isTargetDatePickerOpen = false },
                        shapes = ButtonDefaults.shapes(),
                    ) {
                        Text(text = stringResource(R.string.action_cancel))
                    }
                }
            },
        ) {
            DatePicker(state = datePickerState)
        }
    }
}

private object AprInputTransformation : InputTransformation {
    override fun TextFieldBuffer.transformInput() {
        val proposed = asCharSequence().toString()
        val sanitized = buildString(proposed.length) {
            var intDigits = 0
            var fracDigits = 0
            var seenDecimal = false
            for (ch in proposed) {
                when {
                    ch.isDigit() -> {
                        if (!seenDecimal && (intDigits < 3)) {
                            append(ch)
                            intDigits++
                        } else if (seenDecimal && (fracDigits < 2)) {
                            append(ch)
                            fracDigits++
                        }
                    }

                    ((ch == '.') || (ch == ',')) && !seenDecimal -> {
                        if (intDigits == 0) {
                            append('0')
                            intDigits = 1
                        }
                        append('.')
                        seenDecimal = true
                    }
                }
            }
        }
        if (sanitized == proposed) return
        if (sanitized == originalText.toString()) {
            revertAllChanges()
        } else {
            replace(start = 0, end = length, text = sanitized)
        }
    }
}

@Preview(name = "Add Liability - Light", showBackground = true, heightDp = 1100)
@Preview(
    name = "Add Liability - Dark",
    showBackground = true,
    heightDp = 1100,
    uiMode = Configuration.UI_MODE_NIGHT_YES,
)
@Composable
private fun AddLiabilityScreenPreview() {
    ChremaTheme {
        Surface {
            AddLiabilityScreen(
                uiState = AddLiabilityUiState(
                    selectedCategory = LiabilityCategory.AUTO_LOAN,
                    selectedType = LiabilityType.INSTALLMENT,
                    dueDayOfMonth = 15,
                    startedDate = LocalDate.of(2024, 6, 15),
                    targetPayoffDate = LocalDate.of(2029, 6, 15),
                    includeInNetWorth = true,
                ),
                nameState = rememberTextFieldState("Hybrid SUV Loan"),
                lenderState = rememberTextFieldState("Credit Union"),
                currentBalanceState = rememberTextFieldState("12400"),
                originalAmountState = rememberTextFieldState("28000"),
                creditLimitState = rememberTextFieldState(""),
                aprState = rememberTextFieldState("4.9"),
                minPaymentState = rememberTextFieldState("520"),
                noteState = rememberTextFieldState("Autopay from Main Checking"),
                onNavigateBack = {},
                onCategorySelected = {},
                onTypeSelected = {},
                onDueDaySelected = {},
                onStartedDateSelected = {},
                onTargetPayoffDateSelected = {},
                onIncludeInNetWorthChanged = {},
                onSaveLiability = {},
            )
        }
    }
}
