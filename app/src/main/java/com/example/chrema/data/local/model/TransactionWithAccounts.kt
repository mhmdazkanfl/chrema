package com.example.chrema.data.local.model

import androidx.room3.Embedded
import androidx.room3.Relation
import com.example.chrema.data.local.entity.AccountEntity
import com.example.chrema.data.local.entity.TransactionCategoryEntity
import com.example.chrema.data.local.entity.TransactionEntity

data class TransactionWithAccounts(
    @Embedded
    val transaction: TransactionEntity,
    @Relation(
        parentColumns = ["account_id"],
        entityColumns = ["id"],
    )
    val account: AccountEntity,
    @Relation(
        parentColumns = ["destination_account_id"],
        entityColumns = ["id"],
    )
    val destinationAccount: AccountEntity?,
    @Relation(
        parentColumns = ["category_id"],
        entityColumns = ["id"],
    )
    val category: TransactionCategoryEntity?,
)
