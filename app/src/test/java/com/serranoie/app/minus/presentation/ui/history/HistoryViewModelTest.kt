package com.serranoie.app.minus.presentation.ui.history

import android.content.Context
import app.cash.turbine.ReceiveTurbine
import app.cash.turbine.test
import com.google.common.truth.Truth.assertThat
import com.serranoie.app.minus.data.repository.BudgetRepository
import com.serranoie.app.minus.data.repository.SettingsRepository
import com.serranoie.app.minus.domain.model.BudgetPeriod
import com.serranoie.app.minus.domain.model.BudgetSettings
import com.serranoie.app.minus.domain.model.BudgetState
import com.serranoie.app.minus.domain.model.Category
import com.serranoie.app.minus.domain.model.RecurrentFrequency
import com.serranoie.app.minus.domain.model.Transaction
import com.serranoie.app.minus.domain.model.UserSettings
import com.serranoie.app.minus.domain.usecase.GetCurrentPeriodIdUseCase
import com.serranoie.app.minus.domain.usecase.ObserveCurrentPeriodBoundaryUseCase
import com.serranoie.app.minus.domain.usecase.PersistBudgetSettingsUseCase
import com.serranoie.app.minus.presentation.ui.budget.BudgetStateCalculator
import com.serranoie.app.minus.presentation.ui.budget.BudgetTransactionHandler
import io.mockk.clearMocks
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.CoroutineDispatcher
import kotlin.coroutines.CoroutineContext
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Before
import org.junit.Test
import java.math.BigDecimal
import java.time.LocalDate
import java.time.LocalDateTime
import java.util.Locale
import kotlin.time.Duration.Companion.milliseconds

@OptIn(ExperimentalCoroutinesApi::class)
class HistoryViewModelTest {

    private val budgetTransactionHandler: BudgetTransactionHandler = mockk()
    private val budgetRepository: BudgetRepository = mockk(relaxed = true)
    private val settingsRepository: SettingsRepository = mockk(relaxed = true)
    private val budgetStateCalculator: BudgetStateCalculator = mockk(relaxed = true)
    private val observeCurrentPeriodBoundaryUseCase: ObserveCurrentPeriodBoundaryUseCase = mockk()
    private val persistBudgetSettingsUseCase: PersistBudgetSettingsUseCase = mockk(relaxed = true)
    private val getCurrentPeriodIdUseCase: GetCurrentPeriodIdUseCase = mockk()
    private val context: Context = mockk(relaxed = true)

    @Before
    fun setUp() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
        every { budgetTransactionHandler.budgetRepository } returns budgetRepository
        every { budgetRepository.getTransactions() } returns flowOf(emptyList())
        every { budgetRepository.getBudgetSettings() } returns flowOf(null)
        every { budgetRepository.getActiveCategories() } returns flowOf(emptyList())
        every { budgetRepository.getAllCategories() } returns flowOf(emptyList())
        every { budgetRepository.getPaidRecurrentOccurrences() } returns flowOf(emptySet())
        every { observeCurrentPeriodBoundaryUseCase.invoke() } returns flowOf(0L to 0L)
        every { settingsRepository.observeSettings() } returns flowOf(UserSettings.DEFAULT)
        every { context.getString(any()) } returns "error"
        coEvery { getCurrentPeriodIdUseCase.invoke() } returns 1L
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private fun newViewModel(calculationDispatcher: CoroutineDispatcher = Dispatchers.Main) = HistoryViewModel(
        budgetTransactionHandler = budgetTransactionHandler,
        settingsRepository = settingsRepository,
        budgetStateCalculator = budgetStateCalculator,
        observeCurrentPeriodBoundaryUseCase = observeCurrentPeriodBoundaryUseCase,
        persistBudgetSettingsUseCase = persistBudgetSettingsUseCase,
        getCurrentPeriodIdUseCase = getCurrentPeriodIdUseCase,
        context = context,
        calculationDispatcher = calculationDispatcher,
    )

    private fun txn(id: Long = 1L) = Transaction(
        id = id,
        amount = BigDecimal("10.00"),
        comment = "Coffee",
        date = LocalDateTime.of(2026, 1, 10, 9, 0),
    )

    private fun budgetSettings() = BudgetSettings(
        totalBudget = BigDecimal("1000.00"),
        period = BudgetPeriod.MONTHLY,
        startDate = LocalDate.of(2026, 1, 1),
    )

    private suspend fun <T> ReceiveTurbine<T>.awaitCondition(predicate: (T) -> Boolean): T {
        while (true) {
            val item = awaitItem()
            if (predicate(item)) return item
        }
    }

    private class RecordingDispatcher(private val delegate: CoroutineDispatcher) : CoroutineDispatcher() {
        var used = false

        override fun dispatch(context: CoroutineContext, block: Runnable) {
            used = true
            delegate.dispatch(context, block)
        }
    }

    @Test
    fun `the history state is built on the calculation dispatcher`() = runTest {
        every { budgetRepository.getBudgetSettings() } returns flowOf(budgetSettings())
        val calculation = RecordingDispatcher(StandardTestDispatcher(testScheduler))
        val vm = newViewModel(calculation)
        vm.uiState.test {
            awaitItem()
            advanceUntilIdle()
            assertThat(calculation.used).isTrue()
            assertThat(awaitCondition { it.budgetSettings != null }.budgetSettings).isNotNull()
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `setting a recurrent transaction to delete opens the confirmation dialog`() = runTest {
        val vm = newViewModel()
        val t = txn()
        vm.uiState.test {
            vm.processIntent(HistoryUiIntent.SetRecurrentToDelete(t))
            val state = awaitCondition { it.recurrentToDelete != null && it.showDeleteRecurrentDialog }
            assertThat(state.recurrentToDelete).isEqualTo(t)
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `dismissing the delete-recurrent dialog clears its state`() = runTest {
        val vm = newViewModel()
        vm.uiState.test {
            vm.processIntent(HistoryUiIntent.SetRecurrentToDelete(txn()))
            awaitCondition { it.showDeleteRecurrentDialog }

            vm.processIntent(HistoryUiIntent.DismissDeleteRecurrentDialog)
            val state = awaitCondition { !it.showDeleteRecurrentDialog }
            assertThat(state.recurrentToDelete).isNull()
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `toggling the past period is reflected in the state`() = runTest {
        val vm = newViewModel()
        vm.uiState.test {
            vm.processIntent(HistoryUiIntent.TogglePastPeriod(visible = true))
            assertThat(awaitCondition { it.showPastPeriod }.showPastPeriod).isTrue()
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `locking swipeables is reflected in the state`() = runTest {
        val vm = newViewModel()
        vm.uiState.test {
            vm.processIntent(HistoryUiIntent.SetLockSwipeable(locked = false))
            assertThat(awaitCondition { !it.lockSwipeable }.lockSwipeable).isFalse()
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `expanding a transaction toggles it on and off`() = runTest {
        val vm = newViewModel()
        vm.uiState.test {
            vm.processIntent(HistoryUiIntent.ToggleExpandedTransaction(5L))
            assertThat(awaitCondition { it.expandedTransactionId == 5L }.expandedTransactionId)
                .isEqualTo(5L)

            vm.processIntent(HistoryUiIntent.ToggleExpandedTransaction(5L))
            assertThat(awaitCondition { it.expandedTransactionId == null }.expandedTransactionId)
                .isNull()

            vm.processIntent(HistoryUiIntent.ToggleExpandedTransaction(6L))
            assertThat(awaitCondition { it.expandedTransactionId == 6L }.expandedTransactionId)
                .isEqualTo(6L)
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `setting an editing transaction is reflected in the state`() = runTest {
        val vm = newViewModel()
        val t = txn()
        vm.uiState.test {
            vm.processIntent(HistoryUiIntent.SetEditingTransaction(t))
            assertThat(awaitCondition { it.editingTransaction != null }.editingTransaction)
                .isEqualTo(t)
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `deleting a transaction stages it for removal immediately then clears it on success`() = runTest {
        val t = txn(1L)
        coEvery { budgetTransactionHandler.deleteTransaction(t) } returns Result.success(Unit)
        val vm = newViewModel()

        vm.uiState.test {
            vm.processIntent(HistoryUiIntent.DeleteTransaction(t))
            assertThat(awaitCondition { it.pendingRemovedTransactions.containsKey(1L) }).isNotNull()

            advanceTimeBy(700.milliseconds)

            awaitCondition { !it.pendingRemovedTransactions.containsKey(1L) }
            cancelAndIgnoreRemainingEvents()
        }
        coVerify { budgetTransactionHandler.deleteTransaction(t) }
    }

    @Test
    fun `deleting several transactions in quick succession deletes all of them, not just the last`() = runTest {
        val t1 = txn(1L)
        val t2 = txn(2L)
        val t3 = txn(3L)
        coEvery { budgetTransactionHandler.deleteTransaction(any()) } returns Result.success(Unit)
        val vm = newViewModel()

        vm.uiState.test {
            vm.processIntent(HistoryUiIntent.DeleteTransaction(t1))
            advanceTimeBy(200.milliseconds)
            vm.processIntent(HistoryUiIntent.DeleteTransaction(t2))
            advanceTimeBy(200.milliseconds)
            vm.processIntent(HistoryUiIntent.DeleteTransaction(t3))

            advanceTimeBy(700.milliseconds)
            awaitCondition { it.pendingRemovedTransactions.isEmpty() }
            cancelAndIgnoreRemainingEvents()
        }

        coVerify { budgetTransactionHandler.deleteTransaction(t1) }
        coVerify { budgetTransactionHandler.deleteTransaction(t2) }
        coVerify { budgetTransactionHandler.deleteTransaction(t3) }
    }

    @Test
    fun `a failed delete surfaces a snackbar`() = runTest {
        val t = txn(2L)
        coEvery { budgetTransactionHandler.deleteTransaction(t) } returns
            Result.failure(RuntimeException("boom"))
        val vm = newViewModel()

        vm.effects.test {
            vm.processIntent(HistoryUiIntent.DeleteTransaction(t))
            advanceTimeBy(700.milliseconds)

            assertThat(awaitItem()).isEqualTo(HistoryUiEffect.ShowSnackbar("error"))
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `a successful edit clears the editing transaction`() = runTest {
        val t = txn(3L)
        coEvery { budgetTransactionHandler.editTransaction(t) } returns Result.success(Unit)
        val vm = newViewModel()

        vm.uiState.test {
            vm.processIntent(HistoryUiIntent.SetEditingTransaction(t))
            awaitCondition { it.editingTransaction == t }

            vm.processIntent(HistoryUiIntent.SaveEditedTransaction(t))
            awaitCondition { it.editingTransaction == null }
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `a failed edit surfaces a snackbar and keeps the editing transaction`() = runTest {
        val t = txn(4L)
        coEvery { budgetTransactionHandler.editTransaction(t) } returns Result.failure(RuntimeException("boom"))
        val vm = newViewModel()

        vm.effects.test {
            vm.processIntent(HistoryUiIntent.SaveEditedTransaction(t))
            assertThat(awaitItem()).isEqualTo(HistoryUiEffect.ShowSnackbar("error"))
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `confirming a recurrent delete closes the dialog and deletes the transaction`() = runTest {
        val t = txn(5L)
        coEvery { budgetTransactionHandler.deleteTransaction(t) } returns Result.success(Unit)
        val vm = newViewModel()

        vm.uiState.test {
            vm.processIntent(HistoryUiIntent.SetRecurrentToDelete(t))
            awaitCondition { it.showDeleteRecurrentDialog }

            vm.processIntent(HistoryUiIntent.ConfirmDeleteRecurrent(t))
            awaitCondition { !it.showDeleteRecurrentDialog && it.recurrentToDelete == null }
            cancelAndIgnoreRemainingEvents()
        }
        coVerify { budgetTransactionHandler.deleteTransaction(t) }
    }

    @Test
    fun `a failed mark-as-paid surfaces a snackbar`() = runTest {
        val t = txn(6L)
        coEvery { budgetTransactionHandler.markRecurrentOccurrencePaid(t, any()) } returns
            Result.failure(RuntimeException("nope"))
        val vm = newViewModel()

        vm.effects.test {
            vm.processIntent(HistoryUiIntent.MarkTransactionAsPaid(t))
            assertThat(awaitItem()).isEqualTo(HistoryUiEffect.ShowSnackbar("error"))
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `updating the credit cutoff day writes it onto the current budget settings`() = runTest {
        every { budgetRepository.getBudgetSettings() } returns flowOf(budgetSettings())
        every { budgetStateCalculator.filterPeriodTransactions(any(), any(), any(), any()) } returns emptyList()
        every { budgetStateCalculator.calculateBudgetState(any(), any(), any(), any()) } returns BudgetState.EMPTY
        val vm = newViewModel()

        vm.uiState.test {
            awaitCondition { it.budgetSettings != null }

            vm.processIntent(HistoryUiIntent.UpdateCreditCutoffDay(9))
            advanceUntilIdle()

            coVerify { persistBudgetSettingsUseCase.invoke(match { it.creditCardCutoffDay == 9 }, false) }
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `an out-of-range credit cutoff day is ignored`() = runTest {
        every { budgetRepository.getBudgetSettings() } returns flowOf(budgetSettings())
        every { budgetStateCalculator.filterPeriodTransactions(any(), any(), any(), any()) } returns emptyList()
        every { budgetStateCalculator.calculateBudgetState(any(), any(), any(), any()) } returns BudgetState.EMPTY
        val vm = newViewModel()

        vm.uiState.test {
            awaitCondition { it.budgetSettings != null }

            vm.processIntent(HistoryUiIntent.UpdateCreditCutoffDay(0))
            advanceUntilIdle()

            coVerify(exactly = 0) { persistBudgetSettingsUseCase.invoke(any(), any()) }
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `an open period shows the current month as current and earlier months with their totals as past`() = runTest {
        val previousLocale = Locale.getDefault()
        Locale.setDefault(Locale.US)
        try {
            val today = LocalDate.now()
            val monthStart = today.withDayOfMonth(1)
            val lastMonthEnd = monthStart.minusDays(1)
            val thisMonth = Transaction(id = 1L, amount = BigDecimal("250"), date = today.atTime(9, 0))
            val lastMonthSpend = Transaction(id = 2L, amount = BigDecimal("350"), date = lastMonthEnd.atTime(9, 0))
            val lastMonthIncome = Transaction(id = 3L, amount = BigDecimal("-1801.24"), date = lastMonthEnd.atTime(10, 0))
            every { budgetRepository.getBudgetSettings() } returns flowOf(
                BudgetSettings(
                    totalBudget = BigDecimal("1000"),
                    period = BudgetPeriod.OPEN,
                    startDate = monthStart.minusMonths(2),
                ),
            )
            every { budgetRepository.getTransactions() } returns flowOf(listOf(thisMonth, lastMonthSpend, lastMonthIncome))
            every { settingsRepository.observeSettings() } returns flowOf(UserSettings.DEFAULT.copy(showPastTransactions = true))
            val vm = newViewModel()

            vm.uiState.test {
                val state = awaitCondition { it.budgetSettings != null }

                assertThat(state.groupedCurrentTransactions.values.flatten().map { it.id }).containsExactly(1L)
                assertThat(state.groupedPastTransactions.values.flatten().map { it.id }).containsExactly(2L, 3L)
                assertThat(state.pastMonthTotals).containsExactly(
                    lastMonthEnd.withDayOfMonth(1),
                    MonthTotals(income = BigDecimal("1801.24"), spent = BigDecimal("350")),
                )
                cancelAndIgnoreRemainingEvents()
            }
        } finally {
            Locale.setDefault(previousLocale)
        }
    }

    @Test
    fun `an open period with past transactions turned off still shows its own earlier months`() = runTest {
        val today = LocalDate.now()
        val monthStart = today.withDayOfMonth(1)
        every { budgetRepository.getBudgetSettings() } returns flowOf(
            BudgetSettings(totalBudget = BigDecimal("1000"), period = BudgetPeriod.OPEN, startDate = monthStart.minusMonths(2)),
        )
        every { budgetRepository.getTransactions() } returns flowOf(
            listOf(
                Transaction(id = 1L, amount = BigDecimal("250"), date = today.atTime(9, 0)),
                Transaction(id = 2L, amount = BigDecimal("350"), date = monthStart.minusDays(1).atTime(9, 0)),
            ),
        )
        every { settingsRepository.observeSettings() } returns flowOf(UserSettings.DEFAULT.copy(showPastTransactions = false))
        val vm = newViewModel()

        vm.uiState.test {
            val state = awaitCondition { it.budgetSettings != null }

            assertThat(state.groupedCurrentTransactions.values.flatten().map { it.id }).containsExactly(1L)
            assertThat(state.groupedPastTransactions.values.flatten().map { it.id }).containsExactly(2L)
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `an open period lists each recurring occurrence once in the month it falls in`() = runTest {
        val today = LocalDate.now()
        val monthStart = today.withDayOfMonth(1)
        val lastMonthStart = monthStart.minusMonths(1)
        every { budgetRepository.getBudgetSettings() } returns flowOf(
            BudgetSettings(totalBudget = BigDecimal("1000"), period = BudgetPeriod.OPEN, startDate = monthStart.minusMonths(2)),
        )
        every { budgetRepository.getTransactions() } returns flowOf(
            listOf(
                Transaction(
                    id = 5L,
                    amount = BigDecimal("99"),
                    date = lastMonthStart.atTime(8, 0),
                    isRecurrent = true,
                    recurrentFrequency = RecurrentFrequency.MONTHLY,
                ),
            ),
        )
        every { settingsRepository.observeSettings() } returns flowOf(UserSettings.DEFAULT.copy(showPastTransactions = true))
        val vm = newViewModel()

        vm.uiState.test {
            val state = awaitCondition { it.budgetSettings != null }
            val pastDates = state.groupedPastTransactions.values.flatten().filter { (it.sourceTransactionId ?: it.id) == 5L }.map { it.date?.toLocalDate() }
            val currentDates = state.groupedCurrentTransactions.values.flatten().filter { (it.sourceTransactionId ?: it.id) == 5L }.map { it.date?.toLocalDate() }

            assertThat(pastDates).containsExactly(lastMonthStart)
            assertThat(currentDates).containsExactly(monthStart)
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `a fixed period has no month totals`() = runTest {
        every { budgetRepository.getBudgetSettings() } returns flowOf(budgetSettings())
        every { budgetRepository.getTransactions() } returns flowOf(searchFixture())
        val vm = newViewModel()

        vm.uiState.test {
            val state = awaitCondition { it.budgetSettings != null }

            assertThat(state.pastMonthTotals).isEmpty()
            cancelAndIgnoreRemainingEvents()
        }
    }

    private fun searchFixture() = listOf(
        Transaction(id = 1L, amount = BigDecimal("4.00"), comment = "Coffee", date = LocalDateTime.of(2026, 1, 10, 9, 0)),
        Transaction(
            id = 2L,
            amount = BigDecimal("12.00"),
            comment = "Lunch",
            note = "coffee with Ana",
            date = LocalDateTime.of(2026, 1, 12, 13, 0),
        ),
        Transaction(id = 3L, amount = BigDecimal("40.00"), comment = "Groceries", date = LocalDateTime.of(2026, 1, 12, 18, 0)),
        Transaction(id = 4L, amount = BigDecimal("9.00"), comment = "Coffee beans", date = LocalDateTime.of(2025, 12, 20, 10, 0)),
    )

    @Test
    fun `search matches description and note ignoring case across current and past periods`() = runTest {
        every { budgetRepository.getBudgetSettings() } returns flowOf(budgetSettings())
        every { settingsRepository.observeSettings() } returns flowOf(UserSettings.DEFAULT.copy(showPastTransactions = true))
        every { budgetRepository.getTransactions() } returns flowOf(searchFixture())
        val vm = newViewModel()

        vm.uiState.test {
            vm.processIntent(HistoryUiIntent.SetSearchQuery("COFFEE"))
            val state = awaitCondition { it.searchQuery == "COFFEE" && it.budgetSettings != null }

            assertThat(state.groupedCurrentTransactions.values.flatten().map { it.id })
                .containsExactly(1L, 2L, 4L)
            assertThat(state.groupedPastTransactions).isEmpty()
            assertThat(state.expandedDates).containsExactly(
                LocalDate.of(2026, 1, 10),
                LocalDate.of(2026, 1, 12),
                LocalDate.of(2025, 12, 20),
            )
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `search covers past periods even when they are hidden from the list`() = runTest {
        every { budgetRepository.getBudgetSettings() } returns flowOf(budgetSettings())
        every { settingsRepository.observeSettings() } returns flowOf(UserSettings.DEFAULT.copy(showPastTransactions = false))
        every { budgetRepository.getTransactions() } returns flowOf(searchFixture())
        val vm = newViewModel()

        vm.uiState.test {
            val list = awaitCondition { it.budgetSettings != null && it.groupedCurrentTransactions.isNotEmpty() }
            assertThat(list.groupedCurrentTransactions.values.flatten().map { it.id }).containsExactly(1L, 2L, 3L)
            assertThat(list.groupedPastTransactions).isEmpty()

            vm.processIntent(HistoryUiIntent.SetSearchQuery("coffee"))
            val state = awaitCondition { it.searchQuery == "coffee" && it.budgetSettings != null }

            assertThat(state.groupedCurrentTransactions.values.flatten().map { it.id }).containsExactly(1L, 2L, 4L)
            assertThat(state.searchResultCount).isEqualTo(3)
            assertThat(state.groupedPastTransactions).isEmpty()
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `search matches the category name of an expense, even a hidden category`() = runTest {
        every { budgetRepository.getBudgetSettings() } returns flowOf(budgetSettings())
        every { budgetRepository.getAllCategories() } returns flowOf(listOf(Category(id = 9L, name = "Dining")))
        every { budgetRepository.getTransactions() } returns flowOf(
            searchFixture().map { if (it.id == 2L) it.copy(categoryId = 9L) else it }
        )
        val vm = newViewModel()

        vm.uiState.test {
            vm.processIntent(HistoryUiIntent.SetSearchQuery("dining"))
            val state = awaitCondition { it.searchQuery == "dining" && it.budgetSettings != null }

            assertThat(state.groupedCurrentTransactions.values.flatten().map { it.id }).containsExactly(2L)
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `a search with no matches leaves the result list empty`() = runTest {
        every { budgetRepository.getBudgetSettings() } returns flowOf(budgetSettings())
        every { budgetRepository.getTransactions() } returns flowOf(searchFixture())
        val vm = newViewModel()

        vm.uiState.test {
            vm.processIntent(HistoryUiIntent.SetSearchQuery("rent"))
            val state = awaitCondition { it.searchQuery == "rent" && it.budgetSettings != null }

            assertThat(state.groupedCurrentTransactions).isEmpty()
            assertThat(state.groupedPastTransactions).isEmpty()
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `clearing the search restores the current and past groups`() = runTest {
        every { budgetRepository.getBudgetSettings() } returns flowOf(budgetSettings())
        every { settingsRepository.observeSettings() } returns flowOf(UserSettings.DEFAULT.copy(showPastTransactions = true))
        every { budgetRepository.getTransactions() } returns flowOf(searchFixture())
        val vm = newViewModel()

        vm.uiState.test {
            vm.processIntent(HistoryUiIntent.SetSearchQuery("rent"))
            awaitCondition { it.searchQuery == "rent" && it.budgetSettings != null }

            vm.processIntent(HistoryUiIntent.SetSearchQuery(""))
            val state = awaitCondition { it.searchQuery.isEmpty() && it.groupedCurrentTransactions.isNotEmpty() }

            assertThat(state.groupedCurrentTransactions.values.flatten().map { it.id })
                .containsExactly(1L, 2L, 3L)
            assertThat(state.groupedPastTransactions.values.flatten().map { it.id })
                .containsExactly(4L)
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `searching hides the upcoming recurring sections`() = runTest {
        val subscription = Transaction(
            id = 9L,
            amount = BigDecimal("15.00"),
            comment = "Coffee club",
            date = LocalDateTime.of(2026, 1, 5, 0, 0),
            isRecurrent = true,
            recurrentFrequency = RecurrentFrequency.MONTHLY,
            subscriptionDay = 5,
        )
        every { budgetRepository.getBudgetSettings() } returns flowOf(budgetSettings())
        every { budgetRepository.getTransactions() } returns flowOf(listOf(subscription))
        val vm = newViewModel()

        vm.uiState.test {
            awaitCondition { it.upcomingRecurrentInPeriod.isNotEmpty() || it.futureRecurrentOutOfPeriod.isNotEmpty() }

            vm.processIntent(HistoryUiIntent.SetSearchQuery("coffee"))
            val state = awaitCondition { it.searchQuery == "coffee" }

            assertThat(state.upcomingRecurrentInPeriod).isEmpty()
            assertThat(state.futureRecurrentOutOfPeriod).isEmpty()
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `toggling a date while searching does not change the expanded dates kept for the normal list`() = runTest {
        every { budgetRepository.getBudgetSettings() } returns flowOf(budgetSettings())
        every { budgetRepository.getTransactions() } returns flowOf(searchFixture())
        val vm = newViewModel()

        vm.uiState.test {
            val before = awaitCondition { it.groupedCurrentTransactions.isNotEmpty() }.expandedDates

            vm.processIntent(HistoryUiIntent.SetSearchQuery("coffee"))
            awaitCondition { it.searchQuery == "coffee" }
            vm.processIntent(HistoryUiIntent.ToggleExpandedDate(LocalDate.of(2026, 1, 10)))
            vm.processIntent(HistoryUiIntent.SetSearchQuery(""))
            val state = awaitCondition { it.searchQuery.isEmpty() && it.groupedCurrentTransactions.isNotEmpty() }

            assertThat(state.expandedDates).isEqualTo(before)
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `search by date finds every expense on that day`() = runTest {
        val previous = Locale.getDefault()
        Locale.setDefault(Locale.US)
        try {
            every { budgetRepository.getBudgetSettings() } returns flowOf(budgetSettings())
            every { budgetRepository.getTransactions() } returns flowOf(searchFixture())
            val vm = newViewModel()

            vm.uiState.test {
                vm.processIntent(HistoryUiIntent.SetSearchQuery("January 12"))
                val state = awaitCondition { it.searchQuery == "January 12" && it.budgetSettings != null }

                assertThat(state.groupedCurrentTransactions.values.flatten().map { it.id })
                    .containsExactly(2L, 3L)
                cancelAndIgnoreRemainingEvents()
            }
        } finally {
            Locale.setDefault(previous)
        }
    }

    @Test
    fun `search waits for typing to pause 225 ms before filtering`() = runTest {
        every { settingsRepository.observeSettings() } returns flowOf(UserSettings.DEFAULT.copy(showPastTransactions = true))
        every { budgetRepository.getBudgetSettings() } returns flowOf(budgetSettings())
        every { budgetRepository.getTransactions() } returns flowOf(searchFixture())
        val vm = newViewModel()

        vm.uiState.test {
            awaitCondition { it.groupedCurrentTransactions.isNotEmpty() }

            vm.processIntent(HistoryUiIntent.SetSearchQuery("cof"))
            advanceTimeBy(200.milliseconds)
            vm.processIntent(HistoryUiIntent.SetSearchQuery("coffee"))
            advanceTimeBy(224.milliseconds)
            assertThat(vm.uiState.value.searchQuery).isEmpty()
            assertThat(vm.uiState.value.groupedCurrentTransactions.values.flatten().map { it.id })
                .containsExactly(1L, 2L, 3L)

            advanceTimeBy(2.milliseconds)
            assertThat(vm.uiState.value.searchQuery).isEqualTo("coffee")
            assertThat(vm.uiState.value.groupedCurrentTransactions.values.flatten().map { it.id })
                .containsExactly(1L, 2L, 4L)
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `typing marks the search pending without recalculating the history until the debounce fires`() = runTest {
        every { budgetRepository.getBudgetSettings() } returns flowOf(budgetSettings())
        every { budgetRepository.getTransactions() } returns flowOf(searchFixture())
        val vm = newViewModel()

        vm.uiState.test {
            awaitCondition { it.budgetSettings != null && it.groupedCurrentTransactions.isNotEmpty() }
            clearMocks(budgetStateCalculator, answers = false)

            vm.processIntent(HistoryUiIntent.SetSearchQuery("c"))
            vm.processIntent(HistoryUiIntent.SetSearchQuery("co"))
            vm.processIntent(HistoryUiIntent.SetSearchQuery("cof"))
            runCurrent()
            assertThat(vm.uiState.value.isSearchPending).isTrue()
            verify(exactly = 0) { budgetStateCalculator.filterPeriodTransactions(any(), any(), any(), any()) }

            advanceTimeBy(226.milliseconds)
            assertThat(vm.uiState.value.isSearchPending).isFalse()
            assertThat(vm.uiState.value.searchQuery).isEqualTo("cof")
            verify(exactly = 1) { budgetStateCalculator.filterPeriodTransactions(any(), any(), any(), any()) }
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `clearing the search applies immediately without waiting`() = runTest {
        every { budgetRepository.getBudgetSettings() } returns flowOf(budgetSettings())
        every { budgetRepository.getTransactions() } returns flowOf(searchFixture())
        val vm = newViewModel()

        vm.uiState.test {
            vm.processIntent(HistoryUiIntent.SetSearchQuery("coffee"))
            awaitCondition { it.searchQuery == "coffee" && it.budgetSettings != null }

            vm.processIntent(HistoryUiIntent.SetSearchQuery(""))
            runCurrent()
            assertThat(vm.uiState.value.searchQuery).isEmpty()
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `search reports how many expenses matched and their total`() = runTest {
        every { settingsRepository.observeSettings() } returns flowOf(UserSettings.DEFAULT.copy(showPastTransactions = true))
        every { budgetRepository.getBudgetSettings() } returns flowOf(budgetSettings())
        every { budgetRepository.getTransactions() } returns flowOf(searchFixture())
        val vm = newViewModel()

        vm.uiState.test {
            vm.processIntent(HistoryUiIntent.SetSearchQuery("coffee"))
            val state = awaitCondition { it.searchQuery == "coffee" && it.budgetSettings != null }

            assertThat(state.searchResultCount).isEqualTo(3)
            assertThat(state.searchResultTotal).isEqualToIgnoringScale(BigDecimal("25.00"))
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `search total leaves out income adjustments like the day total`() = runTest {
        every { settingsRepository.observeSettings() } returns flowOf(UserSettings.DEFAULT.copy(showPastTransactions = true))
        val income = Transaction(
            id = 7L,
            amount = BigDecimal("-100.00"),
            comment = "Coffee refund",
            date = LocalDateTime.of(2026, 1, 11, 9, 0),
            isAdjustment = true,
        )
        every { budgetRepository.getBudgetSettings() } returns flowOf(budgetSettings())
        every { budgetRepository.getTransactions() } returns flowOf(searchFixture() + income)
        val vm = newViewModel()

        vm.uiState.test {
            vm.processIntent(HistoryUiIntent.SetSearchQuery("coffee"))
            val state = awaitCondition { it.searchQuery == "coffee" && it.budgetSettings != null }

            assertThat(state.searchResultCount).isEqualTo(4)
            assertThat(state.searchResultTotal).isEqualToIgnoringScale(BigDecimal("25.00"))
            cancelAndIgnoreRemainingEvents()
        }
    }

    private fun filterFixture() = searchFixture().map { if (it.id == 2L) it.copy(categoryId = 9L) else it } + listOf(
        Transaction(
            id = 7L,
            amount = BigDecimal("-100.00"),
            comment = "Coffee refund",
            date = LocalDateTime.of(2026, 1, 11, 9, 0),
            isAdjustment = true,
        ),
        Transaction(
            id = 8L,
            amount = BigDecimal("30.00"),
            comment = "Coffee plan",
            date = LocalDateTime.of(2026, 1, 3, 8, 0),
            isRecurrent = true,
            recurrentFrequency = RecurrentFrequency.ONCE,
            isCredit = true,
        ),
    )

    private suspend fun filteredIds(
        query: String,
        filter: HistorySearchFilter,
    ): List<Long> {
        every { settingsRepository.observeSettings() } returns flowOf(UserSettings.DEFAULT.copy(showPastTransactions = true))
        every { budgetRepository.getBudgetSettings() } returns flowOf(budgetSettings())
        every { budgetRepository.getAllCategories() } returns flowOf(listOf(Category(id = 9L, name = "Dining")))
        every { budgetRepository.getTransactions() } returns flowOf(filterFixture())
        val vm = newViewModel()
        var ids = emptyList<Long>()
        vm.uiState.test {
            awaitCondition { it.budgetSettings != null }
            vm.processIntent(HistoryUiIntent.SetSearchFilter(filter))
            vm.processIntent(HistoryUiIntent.SetSearchQuery(query))
            val state = awaitCondition { it.searchQuery == query && it.searchFilter == filter && !it.isSearchPending }
            ids = state.groupedCurrentTransactions.values.flatten().map { it.sourceTransactionId ?: it.id }
            cancelAndIgnoreRemainingEvents()
        }
        return ids
    }

    @Test
    fun `a filter with no query narrows the list to income only`() = runTest {
        assertThat(filteredIds("", HistorySearchFilter(kind = HistoryTransactionKind.INCOME)))
            .containsExactly(7L)
    }

    @Test
    fun `the expense filter leaves out income that matches the query`() = runTest {
        assertThat(filteredIds("coffee", HistorySearchFilter(kind = HistoryTransactionKind.EXPENSE)))
            .containsExactly(1L, 2L, 4L, 8L)
    }

    @Test
    fun `amount bounds keep only expenses between the minimum and maximum`() = runTest {
        val filter = HistorySearchFilter(minAmount = BigDecimal("5"), maxAmount = BigDecimal("30"))
        assertThat(filteredIds("coffee", filter)).containsExactly(2L, 4L, 8L)
    }

    @Test
    fun `a date range keeps only expenses inside it, both ends included`() = runTest {
        val filter = HistorySearchFilter(startDate = LocalDate.of(2026, 1, 10), endDate = LocalDate.of(2026, 1, 11))
        assertThat(filteredIds("", filter)).containsExactly(1L, 7L)
    }

    @Test
    fun `picking categories keeps only expenses in those categories`() = runTest {
        assertThat(filteredIds("", HistorySearchFilter(categoryIds = setOf(9L)))).containsExactly(2L)
    }

    @Test
    fun `turning off category names stops the query from matching them`() = runTest {
        assertThat(filteredIds("dining", HistorySearchFilter())).containsExactly(2L)
        assertThat(filteredIds("dining", HistorySearchFilter(searchCategoryNames = false))).isEmpty()
    }

    @Test
    fun `turning off descriptions and notes matches the query against category names only`() = runTest {
        assertThat(filteredIds("coffee", HistorySearchFilter(searchDescriptions = false))).isEmpty()
    }

    @Test
    fun `recurring and credit filters keep only those expenses`() = runTest {
        assertThat(filteredIds("", HistorySearchFilter(recurringOnly = true))).containsExactly(8L)
        assertThat(filteredIds("", HistorySearchFilter(creditOnly = true))).containsExactly(8L)
    }

    @Test
    fun `resetting the filter restores the normal list`() = runTest {
        every { settingsRepository.observeSettings() } returns flowOf(UserSettings.DEFAULT.copy(showPastTransactions = true))
        every { budgetRepository.getBudgetSettings() } returns flowOf(budgetSettings())
        every { budgetRepository.getTransactions() } returns flowOf(searchFixture())
        val vm = newViewModel()

        vm.uiState.test {
            vm.processIntent(HistoryUiIntent.SetSearchFilter(HistorySearchFilter(creditOnly = true)))
            val filtered = awaitCondition { it.searchFilter.isActive && it.budgetSettings != null }
            assertThat(filtered.groupedCurrentTransactions).isEmpty()
            assertThat(filtered.searchResultCount).isEqualTo(0)

            vm.processIntent(HistoryUiIntent.SetSearchFilter(HistorySearchFilter()))
            val state = awaitCondition { !it.searchFilter.isActive && it.groupedCurrentTransactions.isNotEmpty() }
            assertThat(state.groupedCurrentTransactions.values.flatten().map { it.id }).containsExactly(1L, 2L, 3L)
            assertThat(state.groupedPastTransactions.values.flatten().map { it.id }).containsExactly(4L)
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `the filter sheet offers the active categories`() = runTest {
        every { budgetRepository.getActiveCategories() } returns flowOf(listOf(Category(id = 9L, name = "Dining")))
        val vm = newViewModel()

        vm.uiState.test {
            val state = awaitCondition { it.searchFilterCategories.isNotEmpty() }
            assertThat(state.searchFilterCategories.map { it.id }).containsExactly(9L)
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `search is pending while typing and settles once the debounce applies the query`() = runTest {
        every { budgetRepository.getBudgetSettings() } returns flowOf(budgetSettings())
        every { budgetRepository.getTransactions() } returns flowOf(searchFixture())
        val vm = newViewModel()

        vm.uiState.test {
            awaitCondition { it.groupedCurrentTransactions.isNotEmpty() }
            assertThat(vm.uiState.value.isSearchPending).isFalse()

            vm.processIntent(HistoryUiIntent.SetSearchQuery("coffee"))
            runCurrent()
            assertThat(vm.uiState.value.isSearchPending).isTrue()

            advanceTimeBy(226.milliseconds)
            assertThat(vm.uiState.value.isSearchPending).isFalse()
            assertThat(vm.uiState.value.searchQuery).isEqualTo("coffee")
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `leaving search clears the query and the filters and restores the normal list`() = runTest {
        every { settingsRepository.observeSettings() } returns flowOf(UserSettings.DEFAULT.copy(showPastTransactions = true))
        every { budgetRepository.getBudgetSettings() } returns flowOf(budgetSettings())
        every { budgetRepository.getTransactions() } returns flowOf(searchFixture())
        val vm = newViewModel()

        vm.uiState.test {
            vm.processIntent(HistoryUiIntent.SetSearchFilter(HistorySearchFilter(minAmount = BigDecimal("10"))))
            vm.processIntent(HistoryUiIntent.SetSearchQuery("coffee"))
            awaitCondition { it.searchQuery == "coffee" && it.searchFilter.isActive && it.budgetSettings != null }

            vm.processIntent(HistoryUiIntent.ClearSearch)
            runCurrent()
            val state = vm.uiState.value

            assertThat(state.searchQuery).isEmpty()
            assertThat(state.searchFilter).isEqualTo(HistorySearchFilter())
            assertThat(state.isSearchPending).isFalse()
            assertThat(state.groupedCurrentTransactions.values.flatten().map { it.id }).containsExactly(1L, 2L, 3L)
            assertThat(state.groupedPastTransactions.values.flatten().map { it.id }).containsExactly(4L)
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `the list reveal key counts only switches from search results back to the list`() = runTest {
        every { budgetRepository.getBudgetSettings() } returns flowOf(budgetSettings())
        every { budgetRepository.getTransactions() } returns flowOf(searchFixture())
        val vm = newViewModel()

        vm.uiState.test {
            assertThat(awaitCondition { it.budgetSettings != null }.listRevealKey).isEqualTo(0)

            vm.processIntent(HistoryUiIntent.SetSearchQuery("cof"))
            advanceTimeBy(300.milliseconds)
            vm.processIntent(HistoryUiIntent.SetSearchQuery("coffee"))
            advanceTimeBy(300.milliseconds)
            assertThat(vm.uiState.value.searchQuery).isEqualTo("coffee")
            assertThat(vm.uiState.value.listRevealKey).isEqualTo(0)

            vm.processIntent(HistoryUiIntent.ClearSearch)
            runCurrent()
            assertThat(vm.uiState.value.listRevealKey).isEqualTo(1)

            vm.processIntent(HistoryUiIntent.SetSearchFilter(HistorySearchFilter(creditOnly = true)))
            runCurrent()
            assertThat(vm.uiState.value.listRevealKey).isEqualTo(1)
            vm.processIntent(HistoryUiIntent.SetSearchFilter(HistorySearchFilter()))
            runCurrent()
            assertThat(vm.uiState.value.listRevealKey).isEqualTo(2)
            cancelAndIgnoreRemainingEvents()
        }
    }
}
