package com.example.chrema.data.local.model

import androidx.room3.Embedded
import androidx.room3.Relation
import com.example.chrema.data.local.entity.DebtEntryEntity
import com.example.chrema.data.local.entity.DebtRecordEntity

data class DebtWithEntries(
    @Embedded
    val debt: DebtRecordEntity,
    @Relation(
        parentColumns = ["id"],
        entityColumns = ["debt_id"],
    )
    val entries: List<DebtEntryEntity>,
)
