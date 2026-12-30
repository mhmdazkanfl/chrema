package com.example.chrema.data.repository

import androidx.compose.runtime.Immutable
import com.example.chrema.data.local.entity.LiabilityCategory
import com.example.chrema.data.local.entity.LiabilityEntryType
import com.example.chrema.data.local.entity.LiabilityType
import java.math.BigDecimal
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

@Immutable
data class LiabilityEntry(
    val id: Long,
    val liabilityId: Long,
    val entryType: LiabilityEntryType,
    val amount: BigDecimal,
    val principalAmount: BigDecimal?,
    val interestAmount: BigDecimal?,
    val balanceAfter: BigDecimal,
    val recordedAt: Long,
    val accountId: Long?,
    val transactionId: Long?,
    val note: String,
    val createdAt: Long,
)

@Immutable
data class Liability(
    val id: Long,
    val name: String,
    val category: LiabilityCategory,
    val type: LiabilityType,
    val lender: String,
    val currentBalance: BigDecimal,
    val originalAmount: BigDecimal?,
    val creditLimit: BigDecimal?,
    val interestRateApr: BigDecimal?,
    val minimumPayment: BigDecimal?,
    val dueDayOfMonth: Int?,
    val startedAt: Long,
    val targetPayoffAt: Long?,
    val includeInNetWorth: Boolean,
    val note: String,
    val updatedAt: Long,
    val createdAt: Long,
    val entries: List<LiabilityEntry> = emptyList(),
)

fun LiabilityEntry.localDate(zoneId: ZoneId = ZoneId.systemDefault()): LocalDate =
    Instant.ofEpochMilli(recordedAt).atZone(zoneId).toLocalDate()

fun Liability.startedDate(zoneId: ZoneId = ZoneId.systemDefault()): LocalDate =
    Instant.ofEpochMilli(startedAt).atZone(zoneId).toLocalDate()

fun Liability.updatedDate(zoneId: ZoneId = ZoneId.systemDefault()): LocalDate =
    Instant.ofEpochMilli(updatedAt).atZone(zoneId).toLocalDate()

fun Liability.targetPayoffDate(zoneId: ZoneId = ZoneId.systemDefault()): LocalDate? =
    targetPayoffAt?.let { millis ->
        Instant.ofEpochMilli(millis).atZone(zoneId).toLocalDate()
    }
