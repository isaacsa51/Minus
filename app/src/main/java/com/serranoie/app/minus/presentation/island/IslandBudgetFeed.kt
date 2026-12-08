package com.serranoie.app.minus.presentation.island

import com.serranoie.app.minus.data.repository.BudgetRepository
import com.serranoie.app.minus.data.repository.SettingsRepository
import com.serranoie.app.minus.domain.model.BudgetSettings
import com.serranoie.app.minus.domain.model.PaidRecurrentOccurrence
import com.serranoie.app.minus.domain.model.Transaction
import com.serranoie.app.minus.domain.model.UserSettings
import com.serranoie.app.minus.domain.model.resolveViewPeriod
import com.serranoie.app.minus.presentation.ui.budget.BudgetStateCalculator
import com.serranoie.app.minus.presentation.ui.theme.component.budget.pill.calculateBudgetMetrics
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import java.math.BigDecimal
import java.time.LocalDate
import javax.inject.Inject

class IslandBudgetFeed @Inject constructor(
    private val budgetRepository: BudgetRepository,
    private val settingsRepository: SettingsRepository,
    private val calculator: BudgetStateCalculator,
) {

    fun snapshots(days: Flow<LocalDate>): Flow<IslandBudgetSnapshot?> = combine(
        combine(
            budgetRepository.getBudgetSettings(),
            settingsRepository.observeCurrentPeriodBoundary(),
            settingsRepository.observeCurrentPeriodRollover(),
            settingsRepository.observeSettings(),
            ::PeriodInputs,
        ),
        budgetRepository.getTransactions(),
        budgetRepository.getPaidRecurrentOccurrences(),
        days,
    ) { inputs, transactions, paid, today -> snapshot(inputs, transactions, paid, today) }
        .distinctUntilChanged()

    private fun snapshot(
        inputs: PeriodInputs,
        transactions: List<Transaction>,
        paid: Set<PaidRecurrentOccurrence>,
        today: LocalDate,
    ): IslandBudgetSnapshot? {
        val (rolloverAmount, carryForward) = inputs.rollover
        val settings = inputs.settings?.copy(
            rollOverLimit = rolloverAmount.takeIf { it > BigDecimal.ZERO },
            rollOverCarryForward = carryForward,
        ) ?: return null
        val (startedAtMillis, periodId) = inputs.boundary
        val state = calculator.calculateBudgetState(
            settings = settings,
            transactions = calculator.filterPeriodTransactions(transactions, settings, periodId, startedAtMillis),
            currentDate = today,
            paidOccurrences = paid,
            allTransactions = transactions,
            reserveUpcomingCharges = inputs.user.reserveUpcomingChargesEnabled,
            leftoverChoices = inputs.user.leftoverChoices,
        )
        val viewPeriod = settings.resolveViewPeriod(inputs.user.budgetSplitViewPeriod, today)
        val metrics = calculateBudgetMetrics(state = state, period = viewPeriod, splitMode = settings.effectiveSplitMode)
        return IslandBudgetSnapshot(
            date = today,
            currency = settings.currencyCode,
            viewPeriod = viewPeriod,
            splitRemaining = metrics.periodRemaining,
            splitSpent = metrics.periodSpent,
            splitBudget = metrics.periodBudget,
            spendProgress = metrics.spendProgress,
            isOverBudget = metrics.isCurrentPeriodOverBudget,
            isOverSplit = metrics.isOverCurrentSubPeriod,
            periodLeft = state.totalBudget - state.totalSpentInPeriod,
            daysLeft = state.daysRemaining,
            creditOwed = transactions.filter { it.isCredit && !it.isDeleted && !it.isCreditPaid }.sumOf { it.amount },
            nextCharge = nextIslandCharge(transactions, paid, today),
            startDate = settings.startDate,
            finishDate = settings.getPeriodEndDate(today),
        )
    }

    private data class PeriodInputs(
        val settings: BudgetSettings?,
        val boundary: Pair<Long, Long>,
        val rollover: Pair<BigDecimal, Boolean>,
        val user: UserSettings,
    )
}
