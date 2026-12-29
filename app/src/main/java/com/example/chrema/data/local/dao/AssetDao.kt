package com.example.chrema.data.local.dao

import androidx.room3.Dao
import androidx.room3.Insert
import androidx.room3.OnConflictStrategy
import androidx.room3.Query
import androidx.room3.Transaction
import androidx.room3.Update
import com.example.chrema.data.local.entity.AssetEntity
import com.example.chrema.data.local.entity.AssetValuationEntity
import com.example.chrema.data.local.model.AssetWithValuations
import kotlinx.coroutines.flow.Flow
import java.math.BigDecimal

@Dao
abstract class AssetDao {

    @Transaction
    @Query("SELECT * FROM assets ORDER BY name COLLATE NOCASE ASC, id ASC")
    abstract fun observeAllWithValuations(): Flow<List<AssetWithValuations>>

    @Transaction
    @Query("SELECT * FROM assets WHERE id = :assetId LIMIT 1")
    abstract fun observeWithValuationsById(assetId: Long): Flow<AssetWithValuations?>

    @Transaction
    @Query("SELECT * FROM assets WHERE id = :assetId LIMIT 1")
    abstract suspend fun getWithValuationsById(assetId: Long): AssetWithValuations?

    @Query("SELECT * FROM assets WHERE id = :assetId LIMIT 1")
    abstract suspend fun getById(assetId: Long): AssetEntity?

    @Query(
        """
        SELECT * FROM asset_valuations
        WHERE asset_id = :assetId
        ORDER BY recorded_at DESC, created_at DESC, id DESC
        LIMIT 1
        """,
    )
    protected abstract suspend fun getLatestValuation(assetId: Long): AssetValuationEntity?

    @Query("SELECT COUNT(*) FROM asset_valuations WHERE asset_id = :assetId")
    protected abstract suspend fun getValuationCount(assetId: Long): Int

    @Insert(onConflict = OnConflictStrategy.ABORT)
    protected abstract suspend fun insertAssetRaw(asset: AssetEntity): Long

    @Update
    protected abstract suspend fun updateAssetRaw(asset: AssetEntity)

    @Insert(onConflict = OnConflictStrategy.ABORT)
    protected abstract suspend fun insertValuationRaw(valuation: AssetValuationEntity): Long

    @Insert(onConflict = OnConflictStrategy.ABORT)
    protected abstract suspend fun insertValuationsRaw(valuations: List<AssetValuationEntity>)

    @Query("UPDATE assets SET current_value = :value, valued_at = :valuedAt WHERE id = :assetId")
    protected abstract suspend fun updateCurrentValuation(
        assetId: Long,
        value: BigDecimal,
        valuedAt: Long,
    )

    @Query("UPDATE assets SET include_in_net_worth = :includeInNetWorth WHERE id = :assetId")
    abstract suspend fun updateIncludeInNetWorth(
        assetId: Long,
        includeInNetWorth: Boolean,
    )

    @Query("DELETE FROM asset_valuations WHERE id = :valuationId AND asset_id = :assetId")
    protected abstract suspend fun deleteValuationById(assetId: Long, valuationId: Long)

    @Query("DELETE FROM assets WHERE id = :assetId")
    abstract suspend fun deleteById(assetId: Long)

    @Transaction
    open suspend fun insertAssetWithInitialValuations(
        entity: AssetEntity,
        initialValuations: List<AssetValuationEntity>,
    ): Long {
        val insertedId = insertAssetRaw(entity)
        if (initialValuations.isNotEmpty()) {
            insertValuationsRaw(
                initialValuations.map { valuation -> valuation.copy(assetId = insertedId) },
            )
        }
        return insertedId
    }

    @Transaction
    open suspend fun updateAssetAndOptionallyRecordValuation(
        entity: AssetEntity,
        newValuation: AssetValuationEntity?,
    ) {
        updateAssetRaw(entity)
        if (newValuation != null) {
            insertValuationRaw(newValuation.copy(assetId = entity.id))
            syncLatestValuation(entity.id)
        }
    }

    @Transaction
    open suspend fun recordValuationAndSyncAsset(
        valuation: AssetValuationEntity,
    ): Long {
        val insertedId = insertValuationRaw(valuation)
        syncLatestValuation(valuation.assetId)
        return insertedId
    }

    @Transaction
    open suspend fun deleteValuationAndSyncAsset(
        assetId: Long,
        valuationId: Long,
    ) {
        if (getValuationCount(assetId) <= 1) return
        deleteValuationById(assetId = assetId, valuationId = valuationId)
        syncLatestValuation(assetId)
    }

    private suspend fun syncLatestValuation(assetId: Long) {
        val latest = getLatestValuation(assetId) ?: return
        updateCurrentValuation(
            assetId = assetId,
            value = latest.value,
            valuedAt = latest.recordedAt,
        )
    }
}
