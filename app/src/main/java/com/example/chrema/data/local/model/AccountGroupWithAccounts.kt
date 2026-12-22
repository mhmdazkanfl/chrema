package com.example.chrema.data.local.model

import androidx.room3.Embedded
import androidx.room3.Relation
import com.example.chrema.data.local.entity.AccountEntity
import com.example.chrema.data.local.entity.AccountGroupEntity

data class AccountGroupWithAccounts(
    @Embedded
    val group: AccountGroupEntity,
    @Relation(
        parentColumns = ["id"],
        entityColumns = ["group_id"],
    )
    val accounts: List<AccountEntity>,
)
