package com.serranoie.app.minus.wearsync

import com.serranoie.app.minus.data.repository.BudgetRepository
import com.serranoie.app.minus.data.repository.SettingsRepository
import com.serranoie.app.minus.domain.model.BudgetPeriod
import com.serranoie.app.minus.domain.model.SupportedCurrency
import com.serranoie.app.minus.domain.model.SymbolPosition
import com.serranoie.app.minus.presentation.ui.budget.BudgetStateCalculator
import com.serranoie.app.minus.presentation.ui.theme.component.budget.pill.calculateBudgetMetrics
import com.serranoie.app.minus.sync.contract.BudgetStatePayload
import kotlinx.coroutines.flow.first
import java.math.BigDecimal
import java.time.LocalDate
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class WearBudgetStateProvider @Inject constructor(
    private val budgetRepository: BudgetRepository,
    private val settingsRepository: SettingsRepository,
    private val budgetStateCalculator: BudgetStateCalculator,
) {

    suspend fun currentState(today: LocalDate = LocalDate.now()): BudgetStatePayload {
        val settings = budgetRepository.getBudgetSettingsSync()
            ?: return BudgetStatePayload(hasBudget = false)

        val userSettings = settingsRepository.getSettings()
        val (rolloverAmount, carryForward) = settingsRepository.observeCurrentPeriodRollover().first()
        val settingsWithRollover = settings.copy(
            rollOverLimit = rolloverAmount.takeIf { it > BigDecimal.ZERO },
            rollOverCarryForward = carryForward,
        )
        val allTransactions = budgetRepository.getTransactions().first()
        val paidOccurrences = budgetRepository.getPaidRecurrentOccurrences().first()

        val periodTransactions = budgetStateCalculator.filterPeriodTransactions(
            transactions = allTransactions,
            settings = settingsWithRollover,
            currentPeriodId = userSettings.currentPeriodId,
            currentPeriodStartedAtMillis = userSettings.currentPeriodStartedAt,
        )

        val state = budgetStateCalculator.calculateBudgetState(
            settings = settingsWithRollover,
            transactions = periodTransactions,
            currentDate = today,
            paidOccurrences = paidOccurrences,
            allTransactions = allTransactions,
            reserveUpcomingCharges = userSettings.reserveUpcomingChargesEnabled,
            leftoverChoices = userSettings.leftoverChoices,
        )

        val metrics = calculateBudgetMetrics(
            state = state,
            period = BudgetPeriod.DAILY,
            splitMode = settingsWithRollover.effectiveSplitMode,
        )

        val currency = SupportedCurrency.findByCode(settingsWithRollover.currencyCode)
        val periodEnd = settingsWithRollover.getPeriodEndDate(today)
        val remainingInPeriod = state.totalBudget.subtract(state.totalSpentInPeriod)

        return BudgetStatePayload(
            hasBudget = true,
            currencyCode = settingsWithRollover.currencyCode,
            currencySymbol = currency?.symbol ?: "",
            symbolAtEnd = currency?.symbolPosition == SymbolPosition.END,
            period = settingsWithRollover.period.name,
            periodStartEpochDay = settingsWithRollover.startDate.toEpochDay(),
            periodEndEpochDay = periodEnd.toEpochDay(),
            daysRemaining = state.daysRemaining,
            periodTotalDays = state.periodTotalDays,
            totalBudget = state.totalBudget.toPlainString(),
            spentInPeriod = state.totalSpentInPeriod.toPlainString(),
            remainingInPeriod = remainingInPeriod.toPlainString(),
            spentToday = state.totalSpentToday.toPlainString(),
            remainingToday = metrics.periodRemaining.toPlainString(),
            dailyBudget = state.dailyBudget.toPlainString(),
            progress = metrics.spendProgress,
            isOverBudget = metrics.isCurrentPeriodOverBudget,
            generatedAtMillis = System.currentTimeMillis(),
        )
    }
}
