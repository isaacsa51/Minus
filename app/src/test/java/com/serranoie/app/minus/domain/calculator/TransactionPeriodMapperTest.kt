package com.serranoie.app.minus.domain.calculator

import com.serranoie.app.minus.domain.model.BudgetPeriod
import com.serranoie.app.minus.domain.model.BudgetSettings
import com.serranoie.app.minus.domain.model.PeriodMappingMode
import com.serranoie.app.minus.domain.model.RecurrentFrequency
import com.serranoie.app.minus.domain.model.Transaction
import org.junit.Assert.assertEquals
import org.junit.Test
import java.math.BigDecimal
import java.time.LocalDate

class TransactionPeriodMapperTest {

    private val settings = BudgetSettings(
        totalBudget = BigDecimal("1000"),
        period = BudgetPeriod.WEEKLY,
        startDate = LocalDate.of(2026, 1, 5)
    )

    @Test
    fun mapDate_activeBudget_usesBudgetAlignedWeek() {
        val key = TransactionPeriodMapper.mapDate(
            date = LocalDate.of(2026, 1, 10),
            budgetSettings = settings,
            mappingMode = PeriodMappingMode.ACTIVE_BUDGET
        )

        assertEquals(LocalDate.of(2026, 1, 5), key.startDate)
        assertEquals(LocalDate.of(2026, 1, 11), key.endDate)
    }

    @Test
    fun mapDate_calendarBucket_usesCalendarWeekStartMonday() {
        val key = TransactionPeriodMapper.mapDate(
            date = LocalDate.of(2026, 1, 10),
            budgetSettings = settings,
            mappingMode = PeriodMappingMode.CALENDAR_BUCKET
        )

        assertEquals(LocalDate.of(2026, 1, 5), key.startDate)
        assertEquals(LocalDate.of(2026, 1, 11), key.endDate)
    }

    @Test
    fun mapTransaction_openPeriodWithoutHorizon_resolvesOccurrencesThroughSuppliedToday() {
        val open = BudgetSettings(
            totalBudget = BigDecimal("1000"),
            period = BudgetPeriod.OPEN,
            startDate = LocalDate.of(2099, 11, 1),
        )
        val weekly = Transaction(
            amount = BigDecimal("10"),
            date = LocalDate.of(2099, 11, 24).atTime(9, 0),
            isRecurrent = true,
            recurrentFrequency = RecurrentFrequency.WEEKLY,
        )

        val keys = TransactionPeriodMapper.mapTransaction(
            transaction = weekly,
            budgetSettings = open,
            mappingMode = PeriodMappingMode.CALENDAR_BUCKET,
            today = LocalDate.of(2099, 12, 8),
        )

        assertEquals(3, keys.size)
    }
}
