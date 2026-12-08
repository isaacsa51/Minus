package com.serranoie.app.minus.presentation.ui.settings

import com.serranoie.app.minus.domain.model.BudgetPeriod
import com.serranoie.app.minus.domain.model.BudgetSettings
import com.serranoie.app.minus.domain.model.RecurrentFrequency
import com.serranoie.app.minus.domain.model.Transaction
import java.math.BigDecimal
import java.time.LocalDate
import java.time.LocalTime

data class DemoData(
    val settings: BudgetSettings,
    val transactions: List<Transaction>,
)

private const val DEMO_PERIOD_DAYS = 18
private const val DEMO_DAYS_ELAPSED = 4L

fun demoData(today: LocalDate, currencyCode: String): DemoData {
    val start = today.minusDays(DEMO_DAYS_ELAPSED)
    val end = start.plusDays(DEMO_PERIOD_DAYS - 1L)
    val settings = BudgetSettings(
        totalBudget = BigDecimal("9000.00"),
        period = BudgetPeriod.BIWEEKLY,
        startDate = start,
        endDate = end,
        currencyCode = currencyCode,
        daysInPeriod = DEMO_PERIOD_DAYS,
        creditCardCutoffDay = 25,
    )

    fun spent(daysAgo: Long, time: String, amount: String, category: String, note: String = "", credit: Boolean = false) =
        Transaction.create(
            amount = BigDecimal(amount),
            comment = category,
            note = note,
            date = today.minusDays(daysAgo).atTime(LocalTime.parse(time)),
            isCredit = credit,
        )

    fun recurring(amount: String, category: String, frequency: RecurrentFrequency, firstCharge: LocalDate, credit: Boolean = false) =
        Transaction.create(
            amount = BigDecimal(amount),
            comment = category,
            date = firstCharge.atTime(9, 0),
            isRecurrent = true,
            recurrentFrequency = frequency,
            recurrentEndDate = firstCharge.plusYears(1).atTime(9, 0),
            subscriptionDay = if (frequency == RecurrentFrequency.MONTHLY) firstCharge.dayOfMonth else null,
            isCredit = credit,
        )

    val logged = listOf(
        spent(4, "08:15", "65", "Coffee"),
        spent(4, "13:40", "210", "Food", note = "Lunch with the team"),
        spent(4, "19:05", "890", "Groceries", credit = true),
        spent(3, "09:30", "120", "Uber"),
        spent(3, "21:10", "350", "Entertainment", note = "Movie night", credit = true),
        spent(2, "08:20", "58", "Coffee"),
        spent(2, "14:00", "185", "Food"),
        spent(2, "17:45", "1250", "Shopping", note = "New running shoes", credit = true),
        spent(1, "10:10", "300", "Health", note = "Pharmacy"),
        spent(1, "20:30", "145", "Uber"),
        spent(0, "08:05", "62", "Coffee"),
        spent(0, "12:50", "230", "Food", note = "Tacos", credit = true),
    )

    val planned = listOf(
        recurring("199", "Netflix", RecurrentFrequency.MONTHLY, today.plusDays(3), credit = true),
        recurring("129", "Spotify", RecurrentFrequency.MONTHLY, today.plusDays(8), credit = true),
        recurring("450", "Gym", RecurrentFrequency.MONTHLY, start.plusDays(1)),
        recurring("400", "Gas", RecurrentFrequency.WEEKLY, start.plusDays(2)),
        recurring("599", "Internet", RecurrentFrequency.MONTHLY, today.plusDays(10)),
    )

    return DemoData(settings, logged + planned)
}
