package com.example.chrema.data.local.model

import androidx.room3.Embedded
import androidx.room3.Relation
import com.example.chrema.data.local.entity.LiabilityEntity
import com.example.chrema.data.local.entity.LiabilityEntryEntity

data class LiabilityWithEntries(
    @Embedded
    val liability: LiabilityEntity,
    @Relation(
        parentColumns = ["id"],
        entityColumns = ["liability_id"],
    )
    val entries: List<LiabilityEntryEntity>,
)
