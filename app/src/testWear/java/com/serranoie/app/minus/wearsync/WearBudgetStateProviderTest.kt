package com.serranoie.app.minus.wearsync

import com.serranoie.app.minus.data.repository.BudgetRepository
import com.serranoie.app.minus.data.repository.SettingsRepository
import com.serranoie.app.minus.domain.model.BudgetPeriod
import com.serranoie.app.minus.domain.model.BudgetSettings
import com.serranoie.app.minus.domain.model.BudgetSplitMode
import com.serranoie.app.minus.domain.model.LeftoverChoice
import com.serranoie.app.minus.domain.model.RecurrentFrequency
import com.serranoie.app.minus.domain.model.Transaction
import com.serranoie.app.minus.domain.model.UserSettings
import com.serranoie.app.minus.presentation.ui.budget.BudgetStateCalculator
import com.serranoie.app.minus.presentation.ui.theme.component.budget.pill.calculateBudgetMetrics
import io.mockk.coEvery
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Before
import org.junit.Test
import java.math.BigDecimal
import java.time.LocalDate
import java.time.LocalDateTime

class WearBudgetStateProviderTest {

    private lateinit var budgetRepository: BudgetRepository
    private lateinit var settingsRepository: SettingsRepository
    private lateinit var calculator: BudgetStateCalculator
    private lateinit var provider: WearBudgetStateProvider

    private val periodStart = LocalDate.of(2026, 5, 1)
    private val periodEnd = LocalDate.of(2026, 5, 10) // 10 days
    private val today = LocalDate.of(2026, 5, 1) // 10 days remaining

    @Before
    fun setup() {
        budgetRepository = mockk()
        settingsRepository = mockk()
        calculator = BudgetStateCalculator()
        provider = WearBudgetStateProvider(budgetRepository, settingsRepository, calculator)

        every { budgetRepository.getPaidRecurrentOccurrences() } returns flowOf(emptySet())
        every { settingsRepository.observeCurrentPeriodRollover() } returns flowOf(BigDecimal.ZERO to false)
    }

    @Test
    fun dynamicMode_incomeAddedToday_spreadsAcrossRemainingDaysLikePhone() = runTest {
        val settings = BudgetSettings(
            totalBudget = BigDecimal("100.00"),
            period = BudgetPeriod.MONTHLY,
            startDate = periodStart,
            endDate = periodEnd,
            daysInPeriod = 10,
            currencyCode = "USD",
            splitMode = BudgetSplitMode.DYNAMIC,
        )
        val incomeToday = Transaction(
            id = 1L,
            amount = BigDecimal("-20.00"),
            comment = "Refund",
            date = LocalDateTime.of(today, java.time.LocalTime.NOON),
            periodId = 1L,
        )

        coEvery { budgetRepository.getBudgetSettingsSync() } returns settings
        coEvery { settingsRepository.getSettings() } returns UserSettings(currentPeriodId = 1L)
        every { budgetRepository.getTransactions() } returns flowOf(listOf(incomeToday))

        val payload = provider.currentState(today)

        // Base $10/day + ($20 / 10 days remaining) = $12.00 (NOT $10 + $20 = $30 or $32)
        assertEquals("120.00", payload.totalBudget)
        assertEquals("12.00", payload.remainingToday)
        assertEquals(0f, payload.progress, 0.001f)
        assertFalse(payload.isOverBudget)
    }

    @Test
    fun dynamicMode_importedIncomeAndExpenseToday_subtractsExpenseFromDailyBudget() = runTest {
        val settings = BudgetSettings(
            totalBudget = BigDecimal("100.00"),
            period = BudgetPeriod.MONTHLY,
            startDate = periodStart,
            endDate = periodEnd,
            daysInPeriod = 10,
            currencyCode = "USD",
            splitMode = BudgetSplitMode.DYNAMIC,
        )
        val importedIncome = Transaction(
            id = 1L,
            amount = BigDecimal("-20.00"),
            comment = "Bonus",
            date = LocalDateTime.of(today, java.time.LocalTime.of(9, 0)),
            periodId = 1L,
        )
        val importedExpense = Transaction(
            id = 2L,
            amount = BigDecimal("5.00"),
            comment = "Coffee",
            date = LocalDateTime.of(today, java.time.LocalTime.of(10, 0)),
            periodId = 1L,
        )

        coEvery { budgetRepository.getBudgetSettingsSync() } returns settings
        coEvery { settingsRepository.getSettings() } returns UserSettings(currentPeriodId = 1L)
        every { budgetRepository.getTransactions() } returns flowOf(listOf(importedIncome, importedExpense))

        val payload = provider.currentState(today)

        // Total budget = $120, daily allocation = $12, minus $5 expense today = $7.00
        assertEquals("120.00", payload.totalBudget)
        assertEquals("5.00", payload.spentToday)
        assertEquals("7.00", payload.remainingToday)
    }

    @Test
    fun reserveUpcomingChargesAndRolloverAndLeftoverChoices_matchPhoneMetrics() = runTest {
        val settings = BudgetSettings(
            totalBudget = BigDecimal("100.00"),
            period = BudgetPeriod.MONTHLY,
            startDate = periodStart,
            endDate = periodEnd,
            daysInPeriod = 10,
            currencyCode = "USD",
            splitMode = BudgetSplitMode.ASK_ME,
        )
        val upcomingRecurring = Transaction(
            id = 3L,
            amount = BigDecimal("20.00"),
            comment = "Rent",
            date = LocalDateTime.of(LocalDate.of(2026, 5, 5), java.time.LocalTime.NOON),
            isRecurrent = true,
            recurrentFrequency = RecurrentFrequency.MONTHLY,
            subscriptionDay = 5,
            periodId = 1L,
        )
        val dayTwo = LocalDate.of(2026, 5, 2)
        val userSettings = UserSettings(
            currentPeriodId = 1L,
            reserveUpcomingChargesEnabled = true,
            leftoverChoices = mapOf(dayTwo to LeftoverChoice.CARRY),
        )

        coEvery { budgetRepository.getBudgetSettingsSync() } returns settings
        coEvery { settingsRepository.getSettings() } returns userSettings
        every { settingsRepository.observeCurrentPeriodRollover() } returns flowOf(BigDecimal("10.00") to true)
        every { budgetRepository.getTransactions() } returns flowOf(listOf(upcomingRecurring))

        val payload = provider.currentState(dayTwo)

        val expectedSettings = settings.copy(
            rollOverLimit = BigDecimal("10.00"),
            rollOverCarryForward = true,
        )
        val expectedState = calculator.calculateBudgetState(
            settings = expectedSettings,
            transactions = listOf(upcomingRecurring),
            currentDate = dayTwo,
            paidOccurrences = emptySet(),
            allTransactions = listOf(upcomingRecurring),
            reserveUpcomingCharges = true,
            leftoverChoices = userSettings.leftoverChoices,
        )
        val expectedMetrics = calculateBudgetMetrics(
            state = expectedState,
            period = BudgetPeriod.DAILY,
            splitMode = expectedSettings.effectiveSplitMode,
        )

        assertEquals(expectedMetrics.periodRemaining.toPlainString(), payload.remainingToday)
        assertEquals(expectedMetrics.spendProgress, payload.progress, 0.001f)
        assertEquals(expectedMetrics.isCurrentPeriodOverBudget, payload.isOverBudget)
    }
}
