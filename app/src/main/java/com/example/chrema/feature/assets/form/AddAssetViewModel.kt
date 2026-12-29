package com.example.chrema.feature.assets.form

import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.setTextAndPlaceCursorAtEnd
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.chrema.chremaViewModelFactory
import com.example.chrema.core.format.LocaleCurrencyFormatSpec
import com.example.chrema.core.format.parseCurrencyInput
import com.example.chrema.core.format.toCurrencyInputString
import com.example.chrema.data.local.entity.AssetCategory
import com.example.chrema.data.local.entity.AssetLiquidity
import com.example.chrema.data.repository.AssetsRepository
import com.example.chrema.data.repository.acquiredDate
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.math.BigDecimal
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.util.Locale

class AddAssetViewModel(
    private val editingAssetId: Long?,
    private val assetsRepository: AssetsRepository,
) : ViewModel() {

    val nameState: TextFieldState = TextFieldState()
    val currentValueState: TextFieldState = TextFieldState()
    val purchaseValueState: TextFieldState = TextFieldState()
    val noteState: TextFieldState = TextFieldState()

    private var hasManuallySelectedLiquidity: Boolean = editingAssetId != null

    private val _uiState = MutableStateFlow(
        AddAssetUiState(
            isEditMode = editingAssetId != null,
            isLoadingAsset = editingAssetId != null,
        ),
    )
    val uiState: StateFlow<AddAssetUiState> = _uiState.asStateFlow()

    init {
        if (editingAssetId != null) {
            loadExistingAsset(editingAssetId)
        }
    }

    private fun loadExistingAsset(assetId: Long) {
        viewModelScope.launch {
            val asset = assetsRepository.getAsset(assetId)
            if (asset == null) {
                _uiState.update { it.copy(isLoadingAsset = false) }
                return@launch
            }
            val spec = LocaleCurrencyFormatSpec.forLocale(Locale.getDefault())
            nameState.setTextAndPlaceCursorAtEnd(asset.name)
            currentValueState.setTextAndPlaceCursorAtEnd(asset.currentValue.toCurrencyInputString(spec))
            asset.purchaseValue?.let { cost ->
                purchaseValueState.setTextAndPlaceCursorAtEnd(cost.toCurrencyInputString(spec))
            }
            noteState.setTextAndPlaceCursorAtEnd(asset.note)

            _uiState.update {
                it.copy(
                    isLoadingAsset = false,
                    selectedCategory = asset.category,
                    selectedLiquidity = asset.liquidity,
                    acquiredDate = asset.acquiredDate(),
                    includeInNetWorth = asset.includeInNetWorth,
                )
            }
        }
    }

    fun onCategorySelected(category: AssetCategory) {
        _uiState.update { current ->
            current.copy(
                selectedCategory = category,
                selectedLiquidity = if (hasManuallySelectedLiquidity) {
                    current.selectedLiquidity
                } else {
                    category.defaultLiquidity
                },
            )
        }
    }

    fun onLiquiditySelected(liquidity: AssetLiquidity) {
        hasManuallySelectedLiquidity = true
        _uiState.update { it.copy(selectedLiquidity = liquidity) }
    }

    fun onAcquiredDateSelected(date: LocalDate) {
        _uiState.update { it.copy(acquiredDate = date) }
    }

    fun onIncludeInNetWorthChanged(include: Boolean) {
        _uiState.update { it.copy(includeInNetWorth = include) }
    }

    fun onSaveAsset() {
        if (_uiState.value.isSaving || _uiState.value.isLoadingAsset) return

        val trimmedName = nameState.text.toString().trim()
        val nameError = if (trimmedName.isEmpty()) AssetNameError.BLANK else null

        val parsedCurrentValue = parseCurrencyInput(currentValueState.text.toString())
        val currentValueError = if ((parsedCurrentValue == null) || (parsedCurrentValue < BigDecimal.ZERO)) {
            AssetValueError.INVALID
        } else {
            null
        }

        val purchaseRaw = purchaseValueState.text.toString().trim()
        val parsedPurchaseValue: BigDecimal?
        val purchaseValueError: AssetValueError?
        if (purchaseRaw.isEmpty()) {
            parsedPurchaseValue = null
            purchaseValueError = null
        } else {
            val parsed = parseCurrencyInput(purchaseRaw)
            if ((parsed == null) || (parsed < BigDecimal.ZERO)) {
                parsedPurchaseValue = null
                purchaseValueError = AssetValueError.INVALID
            } else {
                parsedPurchaseValue = parsed
                purchaseValueError = null
            }
        }

        if ((nameError != null) || (currentValueError != null) || (purchaseValueError != null)) {
            _uiState.update {
                it.copy(
                    nameError = nameError,
                    currentValueError = currentValueError,
                    purchaseValueError = purchaseValueError,
                )
            }
            return
        }

        val snapshot = _uiState.value
        val validCurrentValue = checkNotNull(parsedCurrentValue)
        val zoneId = ZoneId.systemDefault()
        val acquiredAtMillis = snapshot.acquiredDate
            .atTime(LocalTime.NOON)
            .atZone(zoneId)
            .toInstant()
            .toEpochMilli()
        val trimmedNote = noteState.text.toString().trim()

        _uiState.update {
            it.copy(
                nameError = null,
                currentValueError = null,
                purchaseValueError = null,
                isSaving = true,
            )
        }

        viewModelScope.launch {
            if (editingAssetId == null) {
                assetsRepository.createAsset(
                    name = trimmedName,
                    category = snapshot.selectedCategory,
                    liquidity = snapshot.selectedLiquidity,
                    currentValue = validCurrentValue,
                    purchaseValue = parsedPurchaseValue,
                    acquiredAt = acquiredAtMillis,
                    includeInNetWorth = snapshot.includeInNetWorth,
                    note = trimmedNote,
                )
            } else {
                assetsRepository.updateAsset(
                    assetId = editingAssetId,
                    name = trimmedName,
                    category = snapshot.selectedCategory,
                    liquidity = snapshot.selectedLiquidity,
                    currentValue = validCurrentValue,
                    purchaseValue = parsedPurchaseValue,
                    acquiredAt = acquiredAtMillis,
                    includeInNetWorth = snapshot.includeInNetWorth,
                    note = trimmedNote,
                )
            }
            _uiState.update { it.copy(isSaving = false, isSaved = true) }
        }
    }

    companion object {
        fun factory(editingAssetId: Long?): ViewModelProvider.Factory = chremaViewModelFactory { container ->
            AddAssetViewModel(
                editingAssetId = editingAssetId,
                assetsRepository = container.assetsRepository,
            )
        }
    }
}
