package com.example.chrema.feature.assets.form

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
import androidx.compose.ui.tooling.preview.Preview
import com.example.chrema.R
import com.example.chrema.core.format.rememberAppLocale
import com.example.chrema.core.format.rememberCurrencyInputFormatters
import com.example.chrema.data.local.entity.AssetCategory
import com.example.chrema.data.local.entity.AssetLiquidity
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
fun AddAssetScreen(
    uiState: AddAssetUiState,
    nameState: TextFieldState,
    currentValueState: TextFieldState,
    purchaseValueState: TextFieldState,
    noteState: TextFieldState,
    onNavigateBack: () -> Unit,
    onCategorySelected: (AssetCategory) -> Unit,
    onLiquiditySelected: (AssetLiquidity) -> Unit,
    onAcquiredDateSelected: (LocalDate) -> Unit,
    onIncludeInNetWorthChanged: (Boolean) -> Unit,
    onSaveAsset: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val spacing = ChremaThemeDefaults.spacing
    val scrollState = rememberScrollState()
    val isScrolled by scrollState.rememberIsScrolledState()
    var isDatePickerOpen by rememberSaveable { mutableStateOf(false) }

    val locale = rememberAppLocale()
    val currencyFormatters = rememberCurrencyInputFormatters(
        locale = locale,
        allowNegative = false,
        includeAffixes = false,
    )

    Column(modifier = modifier.fillMaxSize()) {
        ChremaTopAppBar(
            title = stringResource(
                if (uiState.isEditMode) {
                    R.string.edit_asset_title
                } else {
                    R.string.add_asset_title
                },
            ),
            isScrolled = isScrolled,
            onNavigateBack = onNavigateBack,
        )

        if (uiState.isLoadingAsset) {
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
                    label = { Text(text = stringResource(R.string.asset_form_name_label)) },
                    placeholder = { Text(text = stringResource(R.string.asset_form_name_placeholder)) },
                    isError = uiState.nameError != null,
                    supportingText = uiState.nameError?.let {
                        { Text(text = stringResource(R.string.asset_form_name_error_blank)) }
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

                AssetCategorySelectorSection(
                    selectedCategory = uiState.selectedCategory,
                    onCategorySelected = onCategorySelected,
                )

                ChremaCurrencyTextField(
                    state = currentValueState,
                    formatters = currencyFormatters,
                    label = { Text(text = stringResource(R.string.asset_form_current_value_label)) },
                    errorText = uiState.currentValueError?.let {
                        stringResource(R.string.asset_form_current_value_error_invalid)
                    },
                    textStyle = MaterialTheme.typography.headlineSmallEmphasized,
                    imeAction = ImeAction.Next,
                )

                ChremaCurrencyTextField(
                    state = purchaseValueState,
                    formatters = currencyFormatters,
                    label = { Text(text = stringResource(R.string.asset_form_purchase_value_label)) },
                    errorText = uiState.purchaseValueError?.let {
                        stringResource(R.string.asset_form_purchase_value_error_invalid)
                    },
                    supportingText = {
                        Text(text = stringResource(R.string.asset_form_purchase_value_supporting))
                    },
                    textStyle = MaterialTheme.typography.titleLargeEmphasized,
                    imeAction = ImeAction.Next,
                )

                AssetLiquiditySelectorSection(
                    selectedLiquidity = uiState.selectedLiquidity,
                    onLiquiditySelected = onLiquiditySelected,
                )

                AssetDateAndNetWorthSection(
                    acquiredDate = uiState.acquiredDate,
                    includeInNetWorth = uiState.includeInNetWorth,
                    locale = locale,
                    onOpenDatePicker = { isDatePickerOpen = true },
                    onIncludeInNetWorthChanged = onIncludeInNetWorthChanged,
                )

                OutlinedTextField(
                    state = noteState,
                    labelPosition = TextFieldLabelPosition.Inside(),
                    label = { Text(text = stringResource(R.string.asset_form_note_label)) },
                    placeholder = { Text(text = stringResource(R.string.asset_form_note_placeholder)) },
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
                    R.string.asset_form_save_changes_button
                } else {
                    R.string.asset_form_save_button
                },
            ),
            enabled = !uiState.isSaving && !uiState.isLoadingAsset,
            onClick = onSaveAsset,
        )
    }

    if (isDatePickerOpen) {
        val initialMillis = remember(uiState.acquiredDate) {
            uiState.acquiredDate.atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()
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
                            onAcquiredDateSelected(picked)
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

@Preview(name = "Add Asset - Light", showBackground = true)
@Preview(
    name = "Add Asset - Dark",
    showBackground = true,
    uiMode = Configuration.UI_MODE_NIGHT_YES,
)
@Composable
private fun AddAssetScreenPreview() {
    ChremaTheme {
        Surface {
            AddAssetScreen(
                uiState = AddAssetUiState(
                    selectedCategory = AssetCategory.REAL_ESTATE,
                    selectedLiquidity = AssetLiquidity.ILLIQUID,
                    acquiredDate = LocalDate.now().minusYears(2),
                    includeInNetWorth = true,
                ),
                nameState = rememberTextFieldState("Primary Residence"),
                currentValueState = rememberTextFieldState("365000"),
                purchaseValueState = rememberTextFieldState("315000"),
                noteState = rememberTextFieldState("Annual county appraisal"),
                onNavigateBack = {},
                onCategorySelected = {},
                onLiquiditySelected = {},
                onAcquiredDateSelected = {},
                onIncludeInNetWorthChanged = {},
                onSaveAsset = {},
            )
        }
    }
}
