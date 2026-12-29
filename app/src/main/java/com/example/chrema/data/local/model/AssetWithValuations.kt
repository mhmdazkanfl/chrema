package com.example.chrema.data.local.model

import androidx.room3.Embedded
import androidx.room3.Relation
import com.example.chrema.data.local.entity.AssetEntity
import com.example.chrema.data.local.entity.AssetValuationEntity

data class AssetWithValuations(
    @Embedded
    val asset: AssetEntity,
    @Relation(
        parentColumns = ["id"],
        entityColumns = ["asset_id"],
    )
    val valuations: List<AssetValuationEntity>,
)
