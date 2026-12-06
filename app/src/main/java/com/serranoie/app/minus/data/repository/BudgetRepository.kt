package com.serranoie.app.minus.data.repository

import com.serranoie.app.minus.domain.model.ArchivedBudget
import com.serranoie.app.minus.domain.model.BudgetSettings
import com.serranoie.app.minus.domain.model.Category
import com.serranoie.app.minus.domain.model.CategoryLimit
import com.serranoie.app.minus.domain.model.PaidRecurrentOccurrence
import com.serranoie.app.minus.domain.model.RecurrentOccurrenceStatus
import com.serranoie.app.minus.domain.model.SavingsPocket
import com.serranoie.app.minus.domain.model.Transaction
import kotlinx.coroutines.flow.Flow
import java.math.BigDecimal
import java.time.LocalDate

interface BudgetRepository {

    fun getTransactions(): Flow<List<Transaction>>

    fun getQueuedTransactions(): Flow<List<Transaction>>

    fun getTransactionsForPeriod(start: LocalDate, end: LocalDate): Flow<List<Transaction>>

    suspend fun addTransaction(transaction: Transaction): Long

    suspend fun addTransactions(transactions: List<Transaction>): List<Long>

    suspend fun addQueuedTransaction(transaction: Transaction)

    suspend fun addTransactionIfAbsent(transaction: Transaction): Boolean

    suspend fun addPocketWithdrawal(transaction: Transaction): Boolean

    suspend fun addPocketDeposit(transaction: Transaction): Boolean

    suspend fun updateTransaction(transaction: Transaction)

    suspend fun assignQueuedTransactionsToPeriod(periodId: Long)

    suspend fun upsertTransactions(transactions: List<Transaction>)

    suspend fun replaceAllTransactions(
        transactions: List<Transaction>,
        paidOccurrences: List<PaidRecurrentOccurrence>,
        pockets: List<SavingsPocket> = emptyList(),
    )

    suspend fun existsTransactionByClientGeneratedId(clientGeneratedId: String): Boolean

    suspend fun getRecentTransactions(limit: Int): List<Transaction>

    suspend fun deleteTransaction(transaction: Transaction)

    fun getSpentForDate(date: LocalDate): Flow<BigDecimal>

    fun getSpentForPeriod(start: LocalDate, end: LocalDate): Flow<BigDecimal>

    fun getBudgetSettings(): Flow<BudgetSettings?>

    suspend fun saveBudgetSettings(settings: BudgetSettings)

    suspend fun getBudgetSettingsSync(): BudgetSettings?

    suspend fun getTransactionById(transactionId: Long): Transaction?

    fun getActiveCategories(): Flow<List<Category>>

    fun getAllCategories(): Flow<List<Category>>

    suspend fun findOrCreateCategory(name: String): Category

    suspend fun createCategory(name: String)

    suspend fun hideCategory(name: String)

    suspend fun incrementCategoryUsage(name: String)

    suspend fun renameCategory(oldName: String, newName: String)

    suspend fun deleteCategory(name: String)

    suspend fun setCategoryLimit(name: String, limit: CategoryLimit?)

    suspend fun getPeriodCount(): Int

    suspend fun markCreditTransactionsAsPaid(start: LocalDate, end: LocalDate)

    suspend fun markAllCreditTransactionsAsPaid()

    suspend fun markTransactionAsPaid(transactionId: Long)

    fun getPaidRecurrentOccurrences(): Flow<Set<PaidRecurrentOccurrence>>

    suspend fun markRecurrentOccurrencePaid(
        transactionId: Long,
        occurrenceDate: LocalDate,
        status: RecurrentOccurrenceStatus = RecurrentOccurrenceStatus.PAID,
    )

    suspend fun getPaidOccurrenceDatesFor(transactionId: Long): Set<LocalDate>

    fun getArchivedBudgets(): Flow<List<ArchivedBudget>>

    suspend fun upsertArchivedBudgets(archivedBudgets: List<ArchivedBudget>)

    suspend fun replaceAllArchivedBudgets(archivedBudgets: List<ArchivedBudget>)

    suspend fun archiveCurrentPeriod(
        periodId: Long,
        settings: BudgetSettings,
        spentAmount: BigDecimal
    )

    suspend fun deleteArchivedBudget(periodId: Long)

    fun getSavingsPockets(): Flow<List<SavingsPocket>>

    suspend fun saveSavingsPocket(pocket: SavingsPocket): Long

    suspend fun deleteSavingsPocket(pocketId: Long): Boolean
}
