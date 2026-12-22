package com.example.chrema.data.local.model

import androidx.room3.Embedded
import androidx.room3.Relation
import com.example.chrema.data.local.entity.AccountEntity
import com.example.chrema.data.local.entity.AccountGroupEntity

data class AccountWithGroup(
    @Embedded
    val account: AccountEntity,
    @Relation(
        parentColumns = ["group_id"],
        entityColumns = ["id"],
    )
    val group: AccountGroupEntity?,
)
