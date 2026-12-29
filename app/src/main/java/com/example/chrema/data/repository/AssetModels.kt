package com.example.chrema.data.repository

import androidx.compose.runtime.Immutable
import com.example.chrema.data.local.entity.AssetCategory
import com.example.chrema.data.local.entity.AssetLiquidity
import java.math.BigDecimal
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

@Immutable
data class AssetValuation(
    val id: Long,
    val assetId: Long,
    val value: BigDecimal,
    val recordedAt: Long,
    val note: String,
    val createdAt: Long,
)

@Immutable
data class Asset(
    val id: Long,
    val name: String,
    val category: AssetCategory,
    val liquidity: AssetLiquidity,
    val currentValue: BigDecimal,
    val purchaseValue: BigDecimal?,
    val acquiredAt: Long,
    val includeInNetWorth: Boolean,
    val note: String,
    val valuedAt: Long,
    val createdAt: Long,
    val valuations: List<AssetValuation> = emptyList(),
)

fun AssetValuation.localDate(zoneId: ZoneId = ZoneId.systemDefault()): LocalDate =
    Instant.ofEpochMilli(recordedAt).atZone(zoneId).toLocalDate()

fun Asset.acquiredDate(zoneId: ZoneId = ZoneId.systemDefault()): LocalDate =
    Instant.ofEpochMilli(acquiredAt).atZone(zoneId).toLocalDate()

fun Asset.valuedDate(zoneId: ZoneId = ZoneId.systemDefault()): LocalDate =
    Instant.ofEpochMilli(valuedAt).atZone(zoneId).toLocalDate()
