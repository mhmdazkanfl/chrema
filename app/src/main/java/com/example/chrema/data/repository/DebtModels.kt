package com.example.chrema.data.repository

import androidx.compose.runtime.Immutable
import com.example.chrema.data.local.entity.DebtCategory
import com.example.chrema.data.local.entity.DebtDirection
import com.example.chrema.data.local.entity.DebtEntryType
import com.example.chrema.data.local.entity.DebtStatus
import java.math.BigDecimal
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

@Immutable
data class DebtEntry(
    val id: Long,
    val debtId: Long,
    val entryType: DebtEntryType,
    val amount: BigDecimal,
    val balanceAfter: BigDecimal,
    val recordedAt: Long,
    val accountId: Long?,
    val transactionId: Long?,
    val note: String,
    val createdAt: Long,
)

@Immutable
data class DebtRecord(
    val id: Long,
    val direction: DebtDirection,
    val counterpartyName: String,
    val title: String,
    val category: DebtCategory,
    val originalAmount: BigDecimal,
    val remainingAmount: BigDecimal,
    val status: DebtStatus,
    val occurredAt: Long,
    val dueAt: Long?,
    val includeInNetWorth: Boolean,
    val note: String,
    val settledAt: Long?,
    val updatedAt: Long,
    val createdAt: Long,
    val entries: List<DebtEntry> = emptyList(),
)

fun DebtEntry.localDate(zoneId: ZoneId = ZoneId.systemDefault()): LocalDate =
    Instant.ofEpochMilli(recordedAt).atZone(zoneId).toLocalDate()

fun DebtRecord.occurredDate(zoneId: ZoneId = ZoneId.systemDefault()): LocalDate =
    Instant.ofEpochMilli(occurredAt).atZone(zoneId).toLocalDate()

fun DebtRecord.dueDate(zoneId: ZoneId = ZoneId.systemDefault()): LocalDate? =
    dueAt?.let { millis ->
        Instant.ofEpochMilli(millis).atZone(zoneId).toLocalDate()
    }

fun DebtRecord.updatedDate(zoneId: ZoneId = ZoneId.systemDefault()): LocalDate =
    Instant.ofEpochMilli(updatedAt).atZone(zoneId).toLocalDate()

fun DebtRecord.settledDate(zoneId: ZoneId = ZoneId.systemDefault()): LocalDate? =
    settledAt?.let { millis ->
        Instant.ofEpochMilli(millis).atZone(zoneId).toLocalDate()
    }
