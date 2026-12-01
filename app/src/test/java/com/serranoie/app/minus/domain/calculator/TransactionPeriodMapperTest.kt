package com.serranoie.app.minus.domain.calculator

import org.junit.Assert.assertTrue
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

    @Test
    fun mapDate_openBudget_dayBeforeStartDayStaysInThePeriodThatHoldsIt() {
        val open = BudgetSettings(
            totalBudget = BigDecimal("1000"),
            period = BudgetPeriod.OPEN,
            startDate = LocalDate.of(2026, 3, 15),
        )

        val key = TransactionPeriodMapper.mapDate(LocalDate.of(2026, 4, 2), open, PeriodMappingMode.ACTIVE_BUDGET)

        assertEquals(LocalDate.of(2026, 3, 15), key.startDate)
        assertEquals(LocalDate.of(2026, 4, 14), key.endDate)
    }

    @Test
    fun mapDate_monthlyAndOpen_everyKeyContainsItsDate() {
        for (period in listOf(BudgetPeriod.MONTHLY, BudgetPeriod.OPEN)) {
            for (startDay in listOf(1, 15, 29, 30, 31)) {
                val budget = BudgetSettings(
                    totalBudget = BigDecimal("1000"),
                    period = period,
                    startDate = LocalDate.of(2026, 1, startDay),
                )
                var date = LocalDate.of(2025, 11, 1)
                while (date.isBefore(LocalDate.of(2028, 3, 1))) {
                    val key = TransactionPeriodMapper.mapDate(date, budget, PeriodMappingMode.ACTIVE_BUDGET)
                    assertTrue(
                        "$period start day $startDay: $date not in ${key.startDate}..${key.endDate}",
                        !key.startDate.isAfter(date) && !key.endDate.isBefore(date),
                    )
                    date = date.plusDays(1)
                }
            }
        }
    }
}
