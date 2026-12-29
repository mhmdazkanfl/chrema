package com.example.chrema.feature.assets.list

import android.content.res.Configuration
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.tooling.preview.Preview
import com.example.chrema.data.local.entity.AssetCategory
import com.example.chrema.data.local.entity.AssetLiquidity
import com.example.chrema.data.repository.Asset
import com.example.chrema.feature.assets.analytics.calculateAssetPortfolioAnalytics
import com.example.chrema.ui.theme.ChremaTheme
import java.math.BigDecimal
import java.time.LocalDate
import java.time.ZoneId

private fun sampleAssets(): List<Asset> {
    val zone = ZoneId.systemDefault()
    val today = LocalDate.now(zone)
    val todayMs = today.atStartOfDay(zone).toInstant().toEpochMilli()
    val lastMonthMs = today.minusDays(22).atStartOfDay(zone).toInstant().toEpochMilli()
    val staleMs = today.minusDays(120).atStartOfDay(zone).toInstant().toEpochMilli()
    val acquiredHomeMs = today.minusYears(3).atStartOfDay(zone).toInstant().toEpochMilli()
    val acquiredCarMs = today.minusYears(2).atStartOfDay(zone).toInstant().toEpochMilli()
    val acquiredGoldMs = today.minusYears(1).atStartOfDay(zone).toInstant().toEpochMilli()

    return listOf(
        Asset(
            id = 1L,
            name = "Primary Residence",
            category = AssetCategory.REAL_ESTATE,
            liquidity = AssetLiquidity.ILLIQUID,
            currentValue = BigDecimal("365000"),
            purchaseValue = BigDecimal("315000"),
            acquiredAt = acquiredHomeMs,
            includeInNetWorth = true,
            note = "3BR townhouse, annual county appraisal",
            valuedAt = todayMs,
            createdAt = acquiredHomeMs,
        ),
        Asset(
            id = 2L,
            name = "Fixed Term Deposit",
            category = AssetCategory.SAVINGS_DEPOSIT,
            liquidity = AssetLiquidity.LIQUID,
            currentValue = BigDecimal("42500"),
            purchaseValue = BigDecimal("40000"),
            acquiredAt = acquiredGoldMs,
            includeInNetWorth = true,
            note = "12-month CD at 4.8% APY",
            valuedAt = lastMonthMs,
            createdAt = acquiredGoldMs,
        ),
        Asset(
            id = 3L,
            name = "Gold Bullion 100g",
            category = AssetCategory.PRECIOUS_METALS,
            liquidity = AssetLiquidity.SEMI_LIQUID,
            currentValue = BigDecimal("11200"),
            purchaseValue = BigDecimal("8900"),
            acquiredAt = acquiredGoldMs,
            includeInNetWorth = true,
            note = "Vault-stored 24k bars",
            valuedAt = todayMs,
            createdAt = acquiredGoldMs,
        ),
        Asset(
            id = 4L,
            name = "Hybrid SUV",
            category = AssetCategory.VEHICLE,
            liquidity = AssetLiquidity.ILLIQUID,
            currentValue = BigDecimal("24800"),
            purchaseValue = BigDecimal("32000"),
            acquiredAt = acquiredCarMs,
            includeInNetWorth = true,
            note = "KBB private-party estimate",
            valuedAt = staleMs,
            createdAt = acquiredCarMs,
        ),
        Asset(
            id = 5L,
            name = "Vintage Chronograph",
            category = AssetCategory.COLLECTIBLES,
            liquidity = AssetLiquidity.SEMI_LIQUID,
            currentValue = BigDecimal("6400"),
            purchaseValue = null,
            acquiredAt = acquiredCarMs,
            includeInNetWorth = false,
            note = "Family heirloom",
            valuedAt = lastMonthMs,
            createdAt = acquiredCarMs,
        ),
    )
}

@Preview(name = "Assets Populated - Light", showBackground = true)
@Preview(
    name = "Assets Populated - Dark",
    showBackground = true,
    uiMode = Configuration.UI_MODE_NIGHT_YES,
)
@Composable
private fun AssetsScreenPopulatedPreview() {
    val analytics = calculateAssetPortfolioAnalytics(sampleAssets())
    ChremaTheme {
        Surface {
            AssetsScreen(
                uiState = AssetsUiState(
                    isLoading = false,
                    portfolio = analytics.portfolio,
                    visibleAssets = analytics.summaries,
                ),
                onAddAsset = {},
                onAssetClick = {},
                onToggleValuesVisibility = {},
                onSelectCategory = {},
                onSelectSortField = {},
                onToggleSortDirection = {},
            )
        }
    }
}

@Preview(name = "Assets Empty - Light", showBackground = true)
@Preview(
    name = "Assets Empty - Dark",
    showBackground = true,
    uiMode = Configuration.UI_MODE_NIGHT_YES,
)
@Composable
private fun AssetsScreenEmptyPreview() {
    ChremaTheme {
        Surface {
            AssetsScreen(
                uiState = AssetsUiState(isLoading = false),
                onAddAsset = {},
                onAssetClick = {},
                onToggleValuesVisibility = {},
                onSelectCategory = {},
                onSelectSortField = {},
                onToggleSortDirection = {},
            )
        }
    }
}
