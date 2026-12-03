package com.example.margin.domain.usecase

import com.example.margin.domain.model.RecurrenceType
import java.time.LocalDate

object RecurrenceCalculator {

    fun nextDueDate(
        currentDueDate: LocalDate,
        recurrence: RecurrenceType,
        customIntervalDays: Int?,
        endDate: LocalDate?,
    ): LocalDate? {
        if (recurrence == RecurrenceType.NONE) return null

        val candidate = when (recurrence) {
            RecurrenceType.NONE -> return null
            RecurrenceType.DAILY -> currentDueDate.plusDays(1)
            RecurrenceType.WEEKLY -> currentDueDate.plusWeeks(1)
            RecurrenceType.MONTHLY -> currentDueDate.plusMonths(1)
            RecurrenceType.YEARLY -> currentDueDate.plusYears(1)
            RecurrenceType.CUSTOM -> {
                val days = (customIntervalDays ?: 1).coerceAtLeast(1).toLong()
                currentDueDate.plusDays(days)
            }
        }

        if (endDate != null && candidate.isAfter(endDate)) {
            return null
        }
        return candidate
    }
}
