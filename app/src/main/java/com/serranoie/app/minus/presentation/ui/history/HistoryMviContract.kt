package com.serranoie.app.minus.presentation.ui.history

import com.serranoie.app.minus.domain.model.BudgetSettings
import com.serranoie.app.minus.domain.model.BudgetState
import com.serranoie.app.minus.domain.model.Category
import com.serranoie.app.minus.domain.model.Transaction
import com.serranoie.app.minus.presentation.ui.theme.component.expense.UpcomingRecurrentItem
import java.math.BigDecimal
import java.time.LocalDate

sealed interface HistoryUiIntent {
    data class ToggleExpandedDate(val date: LocalDate) : HistoryUiIntent
    data class SetEditingTransaction(val transaction: Transaction?) : HistoryUiIntent
    data class SetRecurrentToDelete(val transaction: Transaction?) : HistoryUiIntent
    data class SetRecurrentToEdit(val transaction: Transaction?) : HistoryUiIntent
    data object DismissDeleteRecurrentDialog : HistoryUiIntent
    data class TogglePastPeriod(val visible: Boolean) : HistoryUiIntent
    data class ToggleOutOfPeriodSubscriptions(val visible: Boolean) : HistoryUiIntent
    data class ToggleUpcomingRecurrentInPeriod(val visible: Boolean) : HistoryUiIntent
    data class ToggleExpandedTransaction(val transactionId: Long?) : HistoryUiIntent

    data class DeleteTransaction(val transaction: Transaction) : HistoryUiIntent
    data class SaveEditedTransaction(val transaction: Transaction) : HistoryUiIntent
    data class ConfirmDeleteRecurrent(val transaction: Transaction) : HistoryUiIntent
    data class MarkTransactionAsPaid(val transaction: Transaction) : HistoryUiIntent

    data class SetLockSwipeable(val locked: Boolean) : HistoryUiIntent

    data class UpdateCreditCutoffDay(val day: Int) : HistoryUiIntent

    data class SetSearchQuery(val query: String) : HistoryUiIntent
    data class SetSearchFilter(val filter: HistorySearchFilter) : HistoryUiIntent
    data object ClearSearch : HistoryUiIntent
}

enum class HistoryTransactionKind { ALL, EXPENSE, INCOME }

data class HistorySearchFilter(
    val searchDescriptions: Boolean = true,
    val searchCategoryNames: Boolean = true,
    val categoryIds: Set<Long> = emptySet(),
    val kind: HistoryTransactionKind = HistoryTransactionKind.ALL,
    val minAmount: BigDecimal? = null,
    val maxAmount: BigDecimal? = null,
    val startDate: LocalDate? = null,
    val endDate: LocalDate? = null,
    val recurringOnly: Boolean = false,
    val creditOnly: Boolean = false,
) {
    val isActive: Boolean get() = this != HistorySearchFilter()
}

sealed interface HistoryUiEffect {
    data class ShowSnackbar(val message: String) : HistoryUiEffect
}

data class HistoryUiState(
    val budgetSettings: BudgetSettings? = null,
    val budgetState: BudgetState? = null,
    val currentPeriodId: Long = 0L,
    val currentPeriodStartedAtMillis: Long = 0L,

    val isCreditQuickToggleEnabled: Boolean = false,
    val isExtraNoteEnabled: Boolean = false,
    val showPastTransactionsSetting: Boolean = true,
    val invertList: Boolean = false,

    val showTutorial: Boolean = false,

    val tags: List<String> = emptyList(),

    val transactions: List<Transaction> = emptyList(),

    val editingTransaction: Transaction? = null,
    val pendingRemovedTransactions: Map<Long, Transaction> = emptyMap(),
    val recurrentToDelete: Transaction? = null,
    val recurrentToEdit: Transaction? = null,
    val showDeleteRecurrentDialog: Boolean = false,
    val expandedTransactionId: Long? = null,

    val expandedDates: Set<LocalDate> = emptySet(),
    val showPastPeriod: Boolean = false,
    val showOutOfPeriodSubscriptions: Boolean = false,
    val showUpcomingRecurrentInPeriod: Boolean = true,
    val lockSwipeable: Boolean = true,
    val searchQuery: String = "",
    val searchResultCount: Int = 0,
    val searchResultTotal: BigDecimal = BigDecimal.ZERO,
    val searchFilter: HistorySearchFilter = HistorySearchFilter(),
    val searchFilterCategories: List<Category> = emptyList(),
    val isSearchPending: Boolean = false,
    val listRevealKey: Int = 0,

    val displayTransactions: List<Transaction> = emptyList(),
    val groupedCurrentTransactions: Map<LocalDate?, List<Transaction>> = emptyMap(),
    val groupedPastTransactions: Map<LocalDate?, List<Transaction>> = emptyMap(),
    val pastMonthTotals: Map<LocalDate, MonthTotals> = emptyMap(),
    val upcomingRecurrentInPeriod: List<UpcomingRecurrentItem> = emptyList(),
    val futureRecurrentOutOfPeriod: List<UpcomingRecurrentItem> = emptyList(),
    val creditOwed: BigDecimal = BigDecimal.ZERO,
    val debtAdjustedBalance: BigDecimal = BigDecimal.ZERO,
)
