package com.serranoie.app.minus.presentation.island

import app.cash.turbine.test
import com.google.common.truth.Truth.assertThat
import com.serranoie.app.minus.data.repository.BudgetRepository
import com.serranoie.app.minus.data.repository.SettingsRepository
import com.serranoie.app.minus.domain.model.BudgetPeriod
import com.serranoie.app.minus.domain.model.BudgetSettings
import com.serranoie.app.minus.domain.model.BudgetSplitMode
import com.serranoie.app.minus.domain.model.PaidRecurrentOccurrence
import com.serranoie.app.minus.domain.model.Transaction
import com.serranoie.app.minus.domain.model.UserSettings
import com.serranoie.app.minus.presentation.ui.budget.BudgetStateCalculator
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.runTest
import org.junit.Test
import java.math.BigDecimal
import java.time.LocalDate

class IslandBudgetFeedTest {

    private val start = LocalDate.of(2099, 6, 1)
    private val settings = MutableStateFlow<BudgetSettings?>(
        BudgetSettings(
            totalBudget = BigDecimal("300"),
            period = BudgetPeriod.DAILY,
            startDate = start,
            endDate = LocalDate.of(2099, 6, 30),
            currencyCode = "EUR",
            splitMode = BudgetSplitMode.STATIC,
        ),
    )
    private val transactions = MutableStateFlow<List<Transaction>>(emptyList())
    private val days = MutableStateFlow(LocalDate.of(2099, 6, 10))

    private val budgetRepository = mockk<BudgetRepository> {
        every { getBudgetSettings() } returns settings
        every { getTransactions() } returns transactions
        every { getPaidRecurrentOccurrences() } returns MutableStateFlow(emptySet<PaidRecurrentOccurrence>())
    }
    private val settingsRepository = mockk<SettingsRepository> {
        every { observeSettings() } returns MutableStateFlow(UserSettings.DEFAULT)
        every { observeCurrentPeriodBoundary() } returns MutableStateFlow(0L to 0L)
        every { observeCurrentPeriodRollover() } returns MutableStateFlow(BigDecimal.ZERO to false)
    }

    private val feed = IslandBudgetFeed(budgetRepository, settingsRepository, BudgetStateCalculator())

    @Test
    fun `a new day refreshes the snapshot without the app open`() = runTest {
        feed.snapshots(days).test {
            val first = awaitItem()!!
            assertThat(first.date).isEqualTo(LocalDate.of(2099, 6, 10))
            assertThat(first.currency).isEqualTo("EUR")

            days.value = LocalDate.of(2099, 6, 11)
            val next = awaitItem()!!

            assertThat(next.date).isEqualTo(LocalDate.of(2099, 6, 11))
            assertThat(next.daysLeft).isEqualTo(first.daysLeft - 1)
        }
    }

    @Test
    fun `an expense saved elsewhere lowers today's remaining`() = runTest {
        feed.snapshots(days).test {
            val before = awaitItem()!!

            transactions.value = listOf(
                Transaction(id = 1, amount = BigDecimal("4"), date = days.value.atTime(12, 0)),
            )
            val after = awaitItem()!!

            assertThat(after.splitRemaining).isEqualTo(before.splitRemaining - BigDecimal("4"))
            assertThat(after.periodLeft).isEqualTo(before.periodLeft - BigDecimal("4"))
        }
    }

    @Test
    fun `no budget publishes nothing`() = runTest {
        settings.value = null

        feed.snapshots(days).test {
            assertThat(awaitItem()).isNull()
        }
    }
}
