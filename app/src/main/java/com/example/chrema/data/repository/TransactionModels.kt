package com.example.chrema.data.repository

import androidx.compose.runtime.Immutable
import java.math.BigDecimal
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

enum class TransactionType {
    EXPENSE,
    INCOME,
    TRANSFER,
}

@Immutable
data class TransactionCategory(
    val id: Long,
    val name: String,
    val type: TransactionType,
)

@Immutable
data class TransactionCategoryWithCount(
    val category: TransactionCategory,
    val transactionCount: Int,
)

sealed interface CreateTransactionCategoryResult {
    data class Success(val category: TransactionCategory) : CreateTransactionCategoryResult
    data object BlankName : CreateTransactionCategoryResult
    data object DuplicateName : CreateTransactionCategoryResult
}

sealed interface RenameTransactionCategoryResult {
    data object Success : RenameTransactionCategoryResult
    data object BlankName : RenameTransactionCategoryResult
    data object DuplicateName : RenameTransactionCategoryResult
}

@Immutable
data class TransactionAccountRef(
    val id: Long,
    val name: String,
)

@Immutable
data class TransactionRecord(
    val id: Long,
    val type: TransactionType,
    val amount: BigDecimal,
    val title: String,
    val note: String,
    val category: TransactionCategory?,
    val account: TransactionAccountRef,
    val destinationAccount: TransactionAccountRef?,
    val occurredAt: Long,
    val createdAt: Long,
)

fun TransactionRecord.localDate(zoneId: ZoneId = ZoneId.systemDefault()): LocalDate =
    Instant.ofEpochMilli(occurredAt).atZone(zoneId).toLocalDate()

@Immutable
data class TransactionDraft(
    val type: TransactionType,
    val amount: BigDecimal,
    val title: String,
    val note: String,
    val categoryId: Long?,
    val accountId: Long,
    val destinationAccountId: Long?,
    val occurredAt: Long,
)

@Immutable
data class DeletedTransactionSnapshot(
    val id: Long,
    val type: TransactionType,
    val amount: BigDecimal,
    val title: String,
    val note: String,
    val categoryId: Long?,
    val accountId: Long,
    val destinationAccountId: Long?,
    val occurredAt: Long,
    val createdAt: Long,
)
