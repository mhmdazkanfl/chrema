package com.example.chrema.data.repository

import com.example.chrema.data.local.dao.AssetDao
import com.example.chrema.data.local.entity.AssetCategory
import com.example.chrema.data.local.entity.AssetEntity
import com.example.chrema.data.local.entity.AssetLiquidity
import com.example.chrema.data.local.entity.AssetValuationEntity
import com.example.chrema.data.local.model.AssetWithValuations
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.math.BigDecimal
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

interface AssetsRepository {
    fun observeAssets(): Flow<List<Asset>>
    fun observeAsset(assetId: Long): Flow<Asset?>
    suspend fun getAsset(assetId: Long): Asset?
    suspend fun createAsset(
        name: String,
        category: AssetCategory,
        liquidity: AssetLiquidity,
        currentValue: BigDecimal,
        purchaseValue: BigDecimal?,
        acquiredAt: Long,
        includeInNetWorth: Boolean,
        note: String,
    ): Long

    suspend fun updateAsset(
        assetId: Long,
        name: String,
        category: AssetCategory,
        liquidity: AssetLiquidity,
        currentValue: BigDecimal,
        purchaseValue: BigDecimal?,
        acquiredAt: Long,
        includeInNetWorth: Boolean,
        note: String,
    )

    suspend fun recordValuation(
        assetId: Long,
        value: BigDecimal,
        recordedAt: Long,
        note: String,
    ): Long

    suspend fun deleteValuation(assetId: Long, valuationId: Long)
    suspend fun setIncludeInNetWorth(assetId: Long, includeInNetWorth: Boolean)
    suspend fun deleteAsset(assetId: Long)
}

class OfflineAssetsRepository(
    private val assetDao: AssetDao,
) : AssetsRepository {

    override fun observeAssets(): Flow<List<Asset>> =
        assetDao.observeAllWithValuations().map { rows ->
            rows.map { it.toDomain() }
        }

    override fun observeAsset(assetId: Long): Flow<Asset?> =
        assetDao.observeWithValuationsById(assetId).map { row ->
            row?.toDomain()
        }

    override suspend fun getAsset(assetId: Long): Asset? =
        assetDao.getWithValuationsById(assetId)?.toDomain()

    override suspend fun createAsset(
        name: String,
        category: AssetCategory,
        liquidity: AssetLiquidity,
        currentValue: BigDecimal,
        purchaseValue: BigDecimal?,
        acquiredAt: Long,
        includeInNetWorth: Boolean,
        note: String,
    ): Long {
        val now = System.currentTimeMillis()
        val zoneId = ZoneId.systemDefault()
        val acquiredDate = Instant.ofEpochMilli(acquiredAt).atZone(zoneId).toLocalDate()
        val today = LocalDate.now(zoneId)
        val effectiveValuedAt = if (acquiredDate.isAfter(today)) acquiredAt else now

        val entity = AssetEntity(
            name = name.trim(),
            category = category,
            liquidity = liquidity,
            currentValue = currentValue,
            purchaseValue = purchaseValue,
            acquiredAt = acquiredAt,
            includeInNetWorth = includeInNetWorth,
            note = note.trim(),
            valuedAt = effectiveValuedAt,
            createdAt = now,
        )

        val initialValuations = buildList {
            if ((purchaseValue != null) && acquiredDate.isBefore(today)) {
                add(
                    AssetValuationEntity(
                        assetId = 0L,
                        value = purchaseValue,
                        recordedAt = acquiredAt,
                        note = "",
                        createdAt = now - 1L,
                    ),
                )
                add(
                    AssetValuationEntity(
                        assetId = 0L,
                        value = currentValue,
                        recordedAt = effectiveValuedAt,
                        note = "",
                        createdAt = now,
                    ),
                )
            } else {
                add(
                    AssetValuationEntity(
                        assetId = 0L,
                        value = currentValue,
                        recordedAt = effectiveValuedAt,
                        note = "",
                        createdAt = now,
                    ),
                )
            }
        }

        return assetDao.insertAssetWithInitialValuations(
            entity = entity,
            initialValuations = initialValuations,
        )
    }

    override suspend fun updateAsset(
        assetId: Long,
        name: String,
        category: AssetCategory,
        liquidity: AssetLiquidity,
        currentValue: BigDecimal,
        purchaseValue: BigDecimal?,
        acquiredAt: Long,
        includeInNetWorth: Boolean,
        note: String,
    ) {
        val existing = assetDao.getById(assetId) ?: return
        val now = System.currentTimeMillis()
        val valueChanged = existing.currentValue.compareTo(currentValue) != 0
        val newValuation = if (valueChanged) {
            AssetValuationEntity(
                assetId = assetId,
                value = currentValue,
                recordedAt = now,
                note = "",
                createdAt = now,
            )
        } else {
            null
        }

        assetDao.updateAssetAndOptionallyRecordValuation(
            entity = existing.copy(
                name = name.trim(),
                category = category,
                liquidity = liquidity,
                currentValue = currentValue,
                purchaseValue = purchaseValue,
                acquiredAt = acquiredAt,
                includeInNetWorth = includeInNetWorth,
                note = note.trim(),
                valuedAt = if (valueChanged) now else existing.valuedAt,
            ),
            newValuation = newValuation,
        )
    }

    override suspend fun recordValuation(
        assetId: Long,
        value: BigDecimal,
        recordedAt: Long,
        note: String,
    ): Long = assetDao.recordValuationAndSyncAsset(
        valuation = AssetValuationEntity(
            assetId = assetId,
            value = value,
            recordedAt = recordedAt,
            note = note.trim(),
            createdAt = System.currentTimeMillis(),
        ),
    )

    override suspend fun deleteValuation(assetId: Long, valuationId: Long) {
        assetDao.deleteValuationAndSyncAsset(assetId = assetId, valuationId = valuationId)
    }

    override suspend fun setIncludeInNetWorth(assetId: Long, includeInNetWorth: Boolean) {
        assetDao.updateIncludeInNetWorth(assetId = assetId, includeInNetWorth = includeInNetWorth)
    }

    override suspend fun deleteAsset(assetId: Long) {
        assetDao.deleteById(assetId)
    }
}

private fun AssetWithValuations.toDomain(): Asset = Asset(
    id = asset.id,
    name = asset.name,
    category = asset.category,
    liquidity = asset.liquidity,
    currentValue = asset.currentValue,
    purchaseValue = asset.purchaseValue,
    acquiredAt = asset.acquiredAt,
    includeInNetWorth = asset.includeInNetWorth,
    note = asset.note,
    valuedAt = asset.valuedAt,
    createdAt = asset.createdAt,
    valuations = valuations
        .sortedWith(
            compareBy<AssetValuationEntity>(
                { it.recordedAt },
                { it.createdAt },
                { it.id },
            ),
        )
        .map { it.toDomain() },
)

private fun AssetValuationEntity.toDomain(): AssetValuation = AssetValuation(
    id = id,
    assetId = assetId,
    value = value,
    recordedAt = recordedAt,
    note = note,
    createdAt = createdAt,
)
