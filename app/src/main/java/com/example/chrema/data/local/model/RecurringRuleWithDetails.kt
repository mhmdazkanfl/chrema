package com.example.chrema.data.local.model

import androidx.room3.Embedded
import androidx.room3.Relation
import com.example.chrema.data.local.entity.AccountEntity
import com.example.chrema.data.local.entity.RecurringOccurrenceEntity
import com.example.chrema.data.local.entity.RecurringRuleEntity
import com.example.chrema.data.local.entity.TransactionCategoryEntity

data class RecurringRuleWithDetails(
    @Embedded
    val rule: RecurringRuleEntity,
    @Relation(
        parentColumns = ["id"],
        entityColumns = ["recurring_id"],
    )
    val occurrences: List<RecurringOccurrenceEntity>,
    @Relation(
        parentColumns = ["category_id"],
        entityColumns = ["id"],
    )
    val category: TransactionCategoryEntity?,
    @Relation(
        parentColumns = ["account_id"],
        entityColumns = ["id"],
    )
    val account: AccountEntity?,
    @Relation(
        parentColumns = ["destination_account_id"],
        entityColumns = ["id"],
    )
    val destinationAccount: AccountEntity?,
)
