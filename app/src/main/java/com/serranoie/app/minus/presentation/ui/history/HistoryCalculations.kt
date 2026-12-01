package com.serranoie.app.minus.presentation.ui.history

import com.serranoie.app.minus.presentation.ui.theme.component.budget.splitIncomeAndExpenses
import com.serranoie.app.minus.domain.model.PaidRecurrentOccurrence
import com.serranoie.app.minus.domain.model.RecurrentFrequency
import com.serranoie.app.minus.domain.model.Transaction
import com.serranoie.app.minus.domain.time.CalendarSystem
import com.serranoie.app.minus.presentation.ui.theme.component.expense.UpcomingRecurrentItem
import java.math.BigDecimal
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime

internal fun buildDisplayTransactions(
    transactions: List<Transaction>,
    pendingRemovedTransactions: Map<Long, Transaction>,
): List<Transaction> = transactions + pendingRemovedTransactions.values.filterNot { pending ->
    transactions.any { it.id == pending.id }
}

internal fun splitPeriodTransactions(
    transactions: List<Transaction>,
    budgetStartDate: LocalDate,
    budgetEndDate: LocalDate,
    currentPeriodStartedAtMillis: Long,
    currentPeriodId: Long,
): Pair<List<Transaction>, List<Transaction>> {
    val sorted = transactions.sortedByDescending { it.date }
    val current = sorted.filter { transaction ->
        if (currentPeriodId > 0L && transaction.periodId > 0L) {
            return@filter transaction.periodId == currentPeriodId
        }
        val txDate = transaction.date?.toLocalDate() ?: return@filter false
        if (txDate.isBefore(budgetStartDate) || txDate.isAfter(budgetEndDate)) {
            return@filter false
        }
        if (txDate.isEqual(budgetStartDate) && currentPeriodStartedAtMillis > 0L) {
            return@filter transaction.createdAt >= currentPeriodStartedAtMillis
        }
        true
    }
    val past = sorted.filter { transaction ->
        if (currentPeriodId > 0L && transaction.periodId > 0L) {
            return@filter transaction.periodId != currentPeriodId
        }
        val txDate = transaction.date?.toLocalDate() ?: return@filter false
        txDate.isBefore(budgetStartDate) || (txDate.isEqual(budgetStartDate) && currentPeriodStartedAtMillis > 0L && transaction.createdAt < currentPeriodStartedAtMillis)
    }
    return current to past
}

internal fun buildUpcomingRecurrentItems(
    transactions: List<Transaction>,
    budgetStartDate: LocalDate,
    budgetEndDate: LocalDate,
    today: LocalDate,
    paidOccurrences: Set<PaidRecurrentOccurrence> = emptySet(),
): Pair<List<UpcomingRecurrentItem>, List<UpcomingRecurrentItem>> {
    val recurrentTransactions = transactions.filter { it.isRecurrent }

    val upcomingInPeriod = recurrentTransactions.mapNotNull { transaction ->
        val savedDate = transaction.date?.toLocalDate()
        val nextDate = nextUnresolvedChargeDate(transaction, today, paidOccurrences) ?: savedDate?.takeIf { date ->
            date.isAfter(today)
        }
        nextDate?.let { date ->
            if (!date.isBefore(budgetStartDate) && !date.isAfter(budgetEndDate) &&
                !paidOccurrences.contains(PaidRecurrentOccurrence(transaction.id, date))
            ) {
                UpcomingRecurrentItem(
                    transaction = transaction,
                    nextChargeDate = date,
                    isInCurrentPeriod = true,
                )
            } else {
                null
            }
        }
    }.distinctBy { it.transaction.id }.sortedBy { it.nextChargeDate }

    val futureOutOfPeriod = recurrentTransactions.mapNotNull { transaction ->
        nextUnresolvedChargeDate(transaction, today, paidOccurrences)?.let { nextDate ->
            if (nextDate.isAfter(budgetEndDate)) {
                UpcomingRecurrentItem(
                    transaction = transaction,
                    nextChargeDate = nextDate,
                    isInCurrentPeriod = false,
                )
            } else {
                null
            }
        }
    }.filter { item -> !upcomingInPeriod.any { it.transaction.id == item.transaction.id } }
        .sortedBy { it.nextChargeDate }

    return upcomingInPeriod to futureOutOfPeriod
}

internal fun buildGroupedCurrentTransactions(
    currentPeriodTransactions: List<Transaction>,
    displayTransactions: List<Transaction>,
    budgetStartDate: LocalDate,
    budgetEndDate: LocalDate,
    today: LocalDate,
    paidOccurrences: Set<PaidRecurrentOccurrence> = emptySet(),
): Map<LocalDate?, List<Transaction>> {
    val regularTransactions = currentPeriodTransactions.filterNot { it.isRecurrent }
    val recurrentCharges = displayTransactions.filter { it.isRecurrent && !it.isDeleted }
        .flatMap { transaction ->
            getRecurringChargesInPeriod(transaction, budgetStartDate, budgetEndDate, today, paidOccurrences)
        }

    return groupTransactionsByDate(regularTransactions + recurrentCharges)
}

internal fun groupTransactionsByDate(
    transactions: List<Transaction>,
): Map<LocalDate?, List<Transaction>> = transactions.groupBy { it.date?.toLocalDate() }
    .toSortedMap(compareByDescending { it })

private fun nextUnresolvedChargeDate(
    transaction: Transaction,
    today: LocalDate,
    paidOccurrences: Set<PaidRecurrentOccurrence>,
): LocalDate? = generateSequence(calculateNextChargeDate(transaction, today)) {
    calculateNextChargeDate(transaction, it)
}.firstOrNull { !paidOccurrences.contains(PaidRecurrentOccurrence(transaction.id, it)) }

internal fun calculateNextChargeDate(
    transaction: Transaction,
    today: LocalDate,
    calendar: CalendarSystem = CalendarSystem.current(),
): LocalDate? {
    if (!transaction.isRecurrent) {
        return null
    }

    val frequency = transaction.recurrentFrequency ?: return null
    val startDate = transaction.date?.toLocalDate() ?: return null
    val endDate = transaction.recurrentEndDate?.toLocalDate()

    if (endDate != null && today.isAfter(endDate)) {
        return null
    }

    return when (frequency) {
        RecurrentFrequency.ONCE -> startDate.takeIf { it.isAfter(today) }

        RecurrentFrequency.WEEKLY -> {
            var nextDate = startDate
            while (!nextDate.isAfter(today)) {
                nextDate = nextDate.plusWeeks(1)
            }
            if (endDate == null || !nextDate.isAfter(endDate)) nextDate else null
        }

        RecurrentFrequency.BIWEEKLY -> {
            var nextDate = startDate
            while (!nextDate.isAfter(today)) {
                nextDate = nextDate.plusWeeks(2)
            }
            if (endDate == null || !nextDate.isAfter(endDate)) nextDate else null
        }

        RecurrentFrequency.MONTHLY -> {
            val billingDay = transaction.subscriptionDay ?: calendar.dayOfMonth(startDate)
            var nextDate = calendar.withDayOfMonth(today, billingDay)

            if (!nextDate.isAfter(today)) {
                nextDate = calendar.withDayOfMonth(calendar.plusMonths(nextDate, 1), billingDay)
            }

            if (endDate != null && nextDate.isAfter(endDate)) null else nextDate
        }
    }
}

internal fun getRecurringChargesInPeriod(
    transaction: Transaction,
    periodStart: LocalDate,
    periodEnd: LocalDate,
    today: LocalDate,
    paidOccurrences: Set<PaidRecurrentOccurrence> = emptySet(),
    billedThrough: LocalDateTime? = null,
    calendar: CalendarSystem = CalendarSystem.current(),
): List<Transaction> {
    val frequency = transaction.recurrentFrequency ?: return emptyList()
    val originalDateTime = transaction.date ?: return emptyList()
    val startDate = originalDateTime.toLocalDate()
    val originalTime = originalDateTime.toLocalTime()
    val subscriptionEnd = transaction.recurrentEndDate?.toLocalDate() ?: periodEnd.plusMonths(1)

    val virtualTransactions = mutableListOf<Transaction>()
    var chargeDate = startDate

    while (!chargeDate.isAfter(subscriptionEnd)) {
        val chargedAt = chargeDate.atTime(originalTime)
        val hasBeenCharged = if (billedThrough != null) {
            !chargedAt.isAfter(billedThrough)
        } else {
            !chargeDate.isAfter(today)
        }
        if (!chargeDate.isBefore(periodStart) && !chargeDate.isAfter(periodEnd) &&
            hasBeenCharged &&
            !paidOccurrences.contains(PaidRecurrentOccurrence(transaction.id, chargeDate))
        ) {
            virtualTransactions.add(
                transaction.copy(
                    date = chargeDate.atTime(originalTime),
                    id = transaction.id * 1000000 + chargeDate.toEpochDay(),
                    sourceTransactionId = transaction.sourceTransactionId ?: transaction.id,
                )
            )
        }

        chargeDate = when (frequency) {
            RecurrentFrequency.ONCE -> LocalDate.MAX
            RecurrentFrequency.WEEKLY -> chargeDate.plusWeeks(1)
            RecurrentFrequency.BIWEEKLY -> chargeDate.plusWeeks(2)
            RecurrentFrequency.MONTHLY -> {
                val billingDay = transaction.subscriptionDay ?: calendar.dayOfMonth(startDate)
                calendar.withDayOfMonth(calendar.plusMonths(chargeDate, 1), billingDay)
            }
        }
    }

    return virtualTransactions
}

internal fun splitRecurringAndOneTime(
    allTransactions: List<Transaction>,
    filteredTransactions: List<Transaction>,
    periodStart: LocalDate,
    periodEnd: LocalDate,
    today: LocalDate,
    paidOccurrences: Set<PaidRecurrentOccurrence> = emptySet(),
    billedThrough: LocalDateTime? = null,
    calendar: CalendarSystem = CalendarSystem.current(),
): Triple<List<Transaction>, List<Transaction>, List<Transaction>> {
    val oneTimeSpends =
        filteredTransactions.filterNot { it.isDeleted }.filterNot { it.isRecurrent }

    val paidRecurringInPeriod =
        filteredTransactions.filterNot { it.isDeleted }.filter { it.isRecurrent }

    val recurringParents = (paidRecurringInPeriod + allTransactions.filterNot { it.isDeleted }
        .filter { it.isRecurrent }).distinctBy { it.id }

    val paidCharges = recurringParents.flatMap { parent ->
        getRecurringChargesInPeriod(
            parent, periodStart, periodEnd, today, paidOccurrences, billedThrough, calendar,
        )
    }

    val upcomingCharges = recurringParents.mapNotNull { parent ->
        val date = calculateNextChargeDate(parent, today) ?: parent.date?.toLocalDate()
            ?.takeIf { it.isAfter(today) } ?: return@mapNotNull null

        if (date.isBefore(periodStart) || date.isAfter(periodEnd)) {
            return@mapNotNull null
        }
        val chargeId = parent.id * 1_000_000L + date.toEpochDay()
        parent.copy(
            date = date.atTime(parent.date?.toLocalTime() ?: LocalTime.MIDNIGHT),
            id = chargeId,
        )
    }

    return Triple(paidCharges, upcomingCharges, oneTimeSpends)
}

data class MonthTotals(val income: BigDecimal, val spent: BigDecimal) {
    val net: BigDecimal get() = income - spent
    val incomeShare: Float
        get() = (income + spent).takeIf { it.signum() > 0 }?.let { income.toFloat() / it.toFloat() } ?: 0f
}

internal fun openCardSince(startDate: LocalDate, today: LocalDate, calendar: CalendarSystem): LocalDate =
    maxOf(startDate, calendar.firstDayOfMonth(today))

internal fun splitOpenPeriodByMonth(
    transactions: List<Transaction>,
    today: LocalDate,
    calendar: CalendarSystem,
): Pair<List<Transaction>, List<Transaction>> {
    val monthStart = calendar.firstDayOfMonth(today)
    return transactions.partition { transaction ->
        transaction.date?.toLocalDate()?.isBefore(monthStart) != true
    }
}

internal fun monthTotals(
    transactions: List<Transaction>,
    calendar: CalendarSystem,
): Map<LocalDate, MonthTotals> = transactions
    .mapNotNull { transaction -> transaction.date?.let { calendar.firstDayOfMonth(it.toLocalDate()) to transaction } }
    .groupBy({ it.first }, { it.second })
    .toSortedMap(compareByDescending { it })
    .mapValues { (_, monthTransactions) ->
        splitIncomeAndExpenses(monthTransactions).let { MonthTotals(income = it.totalIncome, spent = it.totalExpenses) }
    }
