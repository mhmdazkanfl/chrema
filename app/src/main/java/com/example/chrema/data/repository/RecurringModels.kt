package com.example.chrema.data.repository

import androidx.compose.runtime.Immutable
import com.example.chrema.data.local.entity.RecurringFrequencyUnit
import com.example.chrema.data.local.entity.RecurringKind
import com.example.chrema.data.local.entity.RecurringOccurrenceAction
import com.example.chrema.data.local.entity.RecurringStatus
import java.math.BigDecimal
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

@Immutable
data class RecurringOccurrence(
    val id: Long,
    val recurringId: Long,
    val action: RecurringOccurrenceAction,
    val scheduledAt: Long,
    val processedAt: Long,
    val amount: BigDecimal,
    val accountId: Long?,
    val destinationAccountId: Long?,
    val transactionId: Long?,
    val note: String,
    val createdAt: Long,
)

@Immutable
data class RecurringRule(
    val id: Long,
    val kind: RecurringKind,
    val title: String,
    val amount: BigDecimal,
    val isVariableAmount: Boolean,
    val frequencyUnit: RecurringFrequencyUnit,
    val intervalCount: Int,
    val anchorDayOfMonth: Int?,
    val startAt: Long,
    val nextDueAt: Long,
    val endAt: Long?,
    val totalOccurrences: Int?,
    val completedOccurrences: Int,
    val account: TransactionAccountRef?,
    val destinationAccount: TransactionAccountRef?,
    val category: TransactionCategory?,
    val autoPay: Boolean,
    val status: RecurringStatus,
    val note: String,
    val updatedAt: Long,
    val createdAt: Long,
    val occurrences: List<RecurringOccurrence> = emptyList(),
) {
    val canAutoPay: Boolean
        get() {
            if (isVariableAmount) return false
            return when (kind) {
                RecurringKind.TRANSFER -> (account != null) && (destinationAccount != null) &&
                    (account.id != destinationAccount.id)
                RecurringKind.BILL, RecurringKind.SUBSCRIPTION, RecurringKind.INCOME -> account != null
            }
        }
}

@Immutable
data class RecurringRuleDraft(
    val kind: RecurringKind,
    val title: String,
    val amount: BigDecimal,
    val isVariableAmount: Boolean,
    val frequencyUnit: RecurringFrequencyUnit,
    val intervalCount: Int,
    val anchorDayOfMonth: Int?,
    val startDate: LocalDate,
    val nextDueDate: LocalDate,
    val endDate: LocalDate?,
    val totalOccurrences: Int?,
    val accountId: Long?,
    val destinationAccountId: Long?,
    val categoryId: Long?,
    val autoPay: Boolean,
    val note: String,
)

fun RecurringRule.startDate(zoneId: ZoneId = ZoneId.systemDefault()): LocalDate =
    Instant.ofEpochMilli(startAt).atZone(zoneId).toLocalDate()

fun RecurringRule.nextDueDate(zoneId: ZoneId = ZoneId.systemDefault()): LocalDate =
    Instant.ofEpochMilli(nextDueAt).atZone(zoneId).toLocalDate()

fun RecurringRule.endDate(zoneId: ZoneId = ZoneId.systemDefault()): LocalDate? =
    endAt?.let { millis ->
        Instant.ofEpochMilli(millis).atZone(zoneId).toLocalDate()
    }

fun RecurringOccurrence.scheduledDate(zoneId: ZoneId = ZoneId.systemDefault()): LocalDate =
    Instant.ofEpochMilli(scheduledAt).atZone(zoneId).toLocalDate()

fun RecurringOccurrence.processedDate(zoneId: ZoneId = ZoneId.systemDefault()): LocalDate =
    Instant.ofEpochMilli(processedAt).atZone(zoneId).toLocalDate()

fun LocalDate.toStartOfDayEpochMillis(zoneId: ZoneId = ZoneId.systemDefault()): Long =
    atStartOfDay(zoneId).toInstant().toEpochMilli()
