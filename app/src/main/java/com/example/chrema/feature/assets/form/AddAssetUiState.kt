package com.example.chrema.feature.assets.form

import androidx.compose.runtime.Immutable
import com.example.chrema.data.local.entity.AssetCategory
import com.example.chrema.data.local.entity.AssetLiquidity
import java.time.LocalDate

enum class AssetNameError {
    BLANK,
}

enum class AssetValueError {
    INVALID,
}

@Immutable
data class AddAssetUiState(
    val isEditMode: Boolean = false,
    val isLoadingAsset: Boolean = false,
    val selectedCategory: AssetCategory = AssetCategory.REAL_ESTATE,
    val selectedLiquidity: AssetLiquidity = AssetCategory.REAL_ESTATE.defaultLiquidity,
    val acquiredDate: LocalDate = LocalDate.now(),
    val includeInNetWorth: Boolean = true,
    val nameError: AssetNameError? = null,
    val currentValueError: AssetValueError? = null,
    val purchaseValueError: AssetValueError? = null,
    val isSaving: Boolean = false,
    val isSaved: Boolean = false,
)
