package com.serranoie.app.minus.data.repository

import androidx.room.withTransaction
import com.serranoie.app.minus.data.local.AppDatabase
import com.serranoie.app.minus.data.local.dao.ArchivedBudgetDao
import com.serranoie.app.minus.data.local.dao.BudgetSettingsDao
import com.serranoie.app.minus.data.local.dao.CategoryDao
import com.serranoie.app.minus.data.local.dao.PaidRecurrentOccurrenceDao
import com.serranoie.app.minus.data.local.dao.QueuedTransactionDao
import com.serranoie.app.minus.data.local.dao.SavingsPocketDao
import com.serranoie.app.minus.data.local.dao.TransactionDao
import com.serranoie.app.minus.data.local.entity.ArchivedBudgetEntity
import com.serranoie.app.minus.data.local.entity.BudgetSettingsEntity
import com.serranoie.app.minus.data.local.entity.CategoryEntity
import com.serranoie.app.minus.data.local.entity.PaidRecurrentOccurrenceEntity
import com.serranoie.app.minus.data.local.entity.QueuedTransactionEntity
import com.serranoie.app.minus.data.local.entity.SavingsPocketEntity
import com.serranoie.app.minus.data.local.entity.TransactionEntity
import com.serranoie.app.minus.domain.model.ArchivedBudget
import com.serranoie.app.minus.domain.model.BudgetPeriod
import com.serranoie.app.minus.domain.model.BudgetSettings
import com.serranoie.app.minus.domain.model.BudgetSplitMode
import com.serranoie.app.minus.domain.model.BudgetState
import com.serranoie.app.minus.domain.model.Category
import com.serranoie.app.minus.domain.model.CategoryLimit
import com.serranoie.app.minus.domain.model.CategoryLimitUnit
import com.serranoie.app.minus.domain.model.PaidRecurrentOccurrence
import com.serranoie.app.minus.domain.model.RecurrentFrequency
import com.serranoie.app.minus.domain.model.RecurrentOccurrenceStatus
import com.serranoie.app.minus.domain.model.RemainingBudgetStrategy
import com.serranoie.app.minus.domain.model.SavingsPocket
import com.serranoie.app.minus.domain.model.Transaction
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import logcat.logcat
import java.math.BigDecimal
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneOffset
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class BudgetRepositoryImpl @Inject constructor(
    private val appDatabase: AppDatabase,
    private val transactionDao: TransactionDao,
    private val settingsDao: BudgetSettingsDao,
    private val archivedBudgetDao: ArchivedBudgetDao,
    private val categoryDao: CategoryDao,
    private val queuedTransactionDao: QueuedTransactionDao,
    private val paidRecurrentOccurrenceDao: PaidRecurrentOccurrenceDao,
    private val savingsPocketDao: SavingsPocketDao,
) : BudgetRepository {
    private fun TransactionEntity.toDomain(): Transaction = Transaction(
        id = this.id,
        amount = BigDecimal(this.amount),
        comment = this.comment,
        note = this.note,
        date = LocalDateTime.ofEpochSecond(this.date / 1000, 0, ZoneOffset.UTC),
        createdAt = this.createdAt,
        clientGeneratedId = this.clientGeneratedId,
        periodId = this.periodId,
        isDeleted = false,
        isRecurrent = this.isRecurrent,
        recurrentFrequency = this.recurrentFrequency?.let {
            try {
                RecurrentFrequency.valueOf(it)
            } catch (_: Exception) {
                null
            }
        },
        recurrentEndDate = this.recurrentEndDate?.let {
            LocalDateTime.ofEpochSecond(it / 1000, 0, ZoneOffset.UTC)
        },
        subscriptionDay = this.subscriptionDay,
        categoryId = this.categoryId,
        isCredit = this.isCredit,
        isCreditPaid = this.isCreditPaid,
        isAdjustment = this.isAdjustment,
        pocketId = this.pocketId,
    )

    private fun Transaction.toEntity(): TransactionEntity = TransactionEntity(
        id = if (this.id == 0L) 0 else this.id,
        amount = this.amount.toPlainString(),
        comment = this.comment,
        note = this.note,
        date = this.date!!.toEpochSecond(ZoneOffset.UTC) * 1000,
        createdAt = this.createdAt,
        clientGeneratedId = this.clientGeneratedId,
        periodId = this.periodId,
        isRecurrent = this.isRecurrent,
        recurrentFrequency = this.recurrentFrequency?.name,
        recurrentEndDate = this.recurrentEndDate?.toEpochSecond(ZoneOffset.UTC)?.times(1000),
        subscriptionDay = this.subscriptionDay,
        categoryId = this.categoryId,
        isCredit = this.isCredit,
        isCreditPaid = this.isCreditPaid,
        isAdjustment = this.isAdjustment,
        pocketId = this.pocketId,
    )

    private fun QueuedTransactionEntity.toDomain(): Transaction = Transaction(
        id = this.id,
        amount = BigDecimal(this.amount),
        comment = this.comment,
        note = this.note,
        date = LocalDateTime.ofEpochSecond(this.date / 1000, 0, ZoneOffset.UTC),
        createdAt = this.createdAt,
        clientGeneratedId = null,
        periodId = 0L,
        isDeleted = false,
        isRecurrent = false,
        recurrentFrequency = null,
        recurrentEndDate = null,
        subscriptionDay = null,
        categoryId = this.categoryId,
        isCredit = this.isCredit,
        isCreditPaid = this.isCreditPaid,
        isAdjustment = this.isAdjustment
    )

    private fun Transaction.toQueuedEntity(): QueuedTransactionEntity = QueuedTransactionEntity(
        id = if (this.id == 0L) 0 else this.id,
        amount = this.amount.toPlainString(),
        comment = this.comment,
        note = this.note,
        date = this.date!!.toEpochSecond(ZoneOffset.UTC) * 1000,
        createdAt = this.createdAt,
        categoryId = this.categoryId,
        isCredit = this.isCredit,
        isCreditPaid = this.isCreditPaid,
        isAdjustment = this.isAdjustment
    )

    private fun BudgetSettingsEntity.toDomain(): BudgetSettings {
        val domain = BudgetSettings(
            totalBudget = BigDecimal(this.totalBudget),
            period = BudgetPeriod.valueOf(this.period),
            startDate = LocalDate.ofEpochDay(this.startDate / 86400000),
            endDate = this.endDate?.let { LocalDate.ofEpochDay(it / 86400000) },
            currencyCode = this.currencyCode,
            daysInPeriod = this.daysInPeriod,
            rollOverEnabled = this.rollOverEnabled,
            rollOverCarryForward = this.rollOverCarryForward,
            rollOverLimit = this.rollOverLimit?.let { BigDecimal(it) },
            remainingBudgetStrategy = try {
                RemainingBudgetStrategy.valueOf(this.remainingBudgetStrategy)
            } catch (_: Exception) {
                RemainingBudgetStrategy.ASK_ALWAYS
            },
            creditCardCutoffDay = this.creditCardCutoffDay,
            splitMode = try {
                BudgetSplitMode.valueOf(this.splitMode)
            } catch (_: Exception) {
                BudgetSplitMode.DYNAMIC
            },
            rollOverAppliedDate = this.rollOverAppliedDate?.let { LocalDate.ofEpochDay(it / 86400000) },
        )
        logcat { "toDomain: entity=$this -> domain=$domain" }
        return domain
    }

    private fun BudgetSettings.toEntity(): BudgetSettingsEntity {
        val entity = BudgetSettingsEntity(
            id = 1,
            totalBudget = this.totalBudget.toPlainString(),
            period = this.period.name,
            startDate = this.startDate.toEpochDay() * 86400000,
            endDate = this.endDate?.toEpochDay()?.times(86400000),
            currencyCode = this.currencyCode,
            daysInPeriod = this.daysInPeriod,
            rollOverEnabled = this.rollOverEnabled,
            rollOverCarryForward = this.rollOverCarryForward,
            rollOverLimit = this.rollOverLimit?.toPlainString(),
            remainingBudgetStrategy = this.remainingBudgetStrategy.name,
            creditCardCutoffDay = this.creditCardCutoffDay,
            splitMode = this.splitMode.name,
            rollOverAppliedDate = this.rollOverAppliedDate?.toEpochDay()?.times(86400000),
        )
        logcat { "toEntity: domain=$this -> entity=$entity" }
        return entity
    }

    private fun CategoryEntity.toDomain(): Category = Category(
        id = this.id,
        name = this.name,
        isHidden = this.isHidden,
        usageCount = this.usageCount,
        lastUsedAt = this.lastUsedAt,
        createdAt = this.createdAt,
        limit = this.limitAmount?.toBigDecimalOrNull()?.let {
            CategoryLimit(it, CategoryLimitUnit.from(this.limitUnit))
        },
    )

    private fun Category.toEntity(): CategoryEntity = CategoryEntity(
        id = if (this.id == 0L) 0 else this.id,
        name = this.name,
        isHidden = this.isHidden,
        usageCount = this.usageCount,
        lastUsedAt = this.lastUsedAt,
        createdAt = this.createdAt,
        limitAmount = this.limit?.amount?.toPlainString(),
        limitUnit = this.limit?.unit?.name,
    )

    private fun ArchivedBudgetEntity.toDomain(): ArchivedBudget = ArchivedBudget(
        periodId = this.periodId,
        totalBudget = BigDecimal(this.totalBudget),
        spentAmount = BigDecimal(this.spentAmount),
        startDate = LocalDate.ofEpochDay(this.startDate / 86400000),
        endDate = LocalDate.ofEpochDay(this.endDate / 86400000),
        currencyCode = this.currencyCode,
        periodType = BudgetPeriod.valueOf(this.periodType),
        createdAt = this.createdAt
    )

    private fun ArchivedBudget.toEntity(): ArchivedBudgetEntity = ArchivedBudgetEntity(
        periodId = periodId,
        totalBudget = totalBudget.toPlainString(),
        spentAmount = spentAmount.toPlainString(),
        startDate = startDate.toEpochDay() * 86400000,
        endDate = endDate.toEpochDay() * 86400000,
        currencyCode = currencyCode,
        periodType = periodType.name,
        createdAt = createdAt
    )

    override fun getTransactions(): Flow<List<Transaction>> {
        return transactionDao.getAllTransactions()
            .map { entities -> entities.map { it.toDomain() } }
    }

    override fun getQueuedTransactions(): Flow<List<Transaction>> {
        return queuedTransactionDao.getAllQueuedTransactions()
            .map { entities -> entities.map { it.toDomain() } }
    }

    override fun getTransactionsForPeriod(
        start: LocalDate,
        end: LocalDate
    ): Flow<List<Transaction>> {
        val startMillis = start.toEpochDay() * 86400000
        val endMillis = end.toEpochDay() * 86400000
        return transactionDao.getTransactionsForDateRange(startMillis, endMillis)
            .map { entities -> entities.map { it.toDomain() } }
    }

    override suspend fun addTransaction(transaction: Transaction): Long =
        transactionDao.insert(transaction.toEntity())

    override suspend fun addTransactions(transactions: List<Transaction>): List<Long> =
        appDatabase.withTransaction { transactions.map { transactionDao.insert(it.toEntity()) } }

    override suspend fun addQueuedTransaction(transaction: Transaction) {
        queuedTransactionDao.insert(transaction.toQueuedEntity())
    }

    override suspend fun addTransactionIfAbsent(transaction: Transaction): Boolean {
        val rowId = transactionDao.insertIgnore(transaction.toEntity())
        return rowId != -1L
    }

    override suspend fun addPocketWithdrawal(transaction: Transaction): Boolean {
        val pocketId = transaction.pocketId ?: return false
        return appDatabase.withTransaction {
            if (!savingsPocketDao.exists(pocketId) || transaction.amount.abs() > pocketBalance(pocketId)) {
                false
            } else {
                transactionDao.insert(transaction.toEntity())
                true
            }
        }
    }

    override suspend fun addPocketDeposit(transaction: Transaction): Boolean {
        val pocketId = transaction.pocketId ?: return false
        return appDatabase.withTransaction {
            when {
                !savingsPocketDao.exists(pocketId) -> false
                transactionDao.insertIgnore(transaction.toEntity()) != -1L -> true
                else -> transaction.clientGeneratedId
                    ?.let { transactionDao.getByClientGeneratedId(it) }
                    ?.let { it.pocketId == pocketId && BigDecimal(it.amount).compareTo(transaction.amount) == 0 }
                    ?: false
            }
        }
    }

    private suspend fun pocketBalance(pocketId: Long): BigDecimal =
        transactionDao.getByPocketId(pocketId).sumOf { BigDecimal(it.amount) }

    override suspend fun updateTransaction(transaction: Transaction) {
        transactionDao.update(transaction.toEntity())
    }

    override suspend fun assignQueuedTransactionsToPeriod(periodId: Long) {
        appDatabase.withTransaction {
            val queuedTransactions = queuedTransactionDao.getAllQueuedTransactionsSync()
            if (queuedTransactions.isEmpty()) return@withTransaction

            val transactions = queuedTransactions.map { queued ->
                queued.toDomain().copy(
                    id = 0L,
                    periodId = periodId
                )
            }

            transactionDao.insertAllOrReplace(transactions.map { it.toEntity() })
            queuedTransactionDao.clearAll()
        }
    }

    override suspend fun upsertTransactions(transactions: List<Transaction>) {
        val entities = transactions.map { it.toEntity() }
        transactionDao.insertAllOrReplace(entities)
    }

    override suspend fun replaceAllTransactions(
        transactions: List<Transaction>,
        paidOccurrences: List<PaidRecurrentOccurrence>,
        pockets: List<SavingsPocket>,
    ) {
        appDatabase.withTransaction {
            transactionDao.deleteAll()
            paidRecurrentOccurrenceDao.deleteAll()
            savingsPocketDao.deleteAll()
            pockets.forEach { savingsPocketDao.upsert(it.toEntity()) }
            val (fresh, reusable) = transactions.partition { it.id == 0L }
            transactionDao.insertAllOrReplace(reusable.map { it.toEntity() })
            val restoredIds = reusable.associate { it.id to it.id }.toMutableMap()
            fresh.forEach { transaction ->
                val generatedId = transactionDao.insertOrReplace(transaction.toEntity())
                // Multiple fresh rows share id 0, so an occurrence cannot identify one of them.
                if (fresh.size == 1) restoredIds[0L] = generatedId
            }
            val occurrenceEntities = paidOccurrences.map {
                val transactionId = requireNotNull(restoredIds[it.transactionId]) {
                    "Paid occurrence references a missing or ambiguous transaction: ${it.transactionId}"
                }
                require(transactionId > 0L) { "Paid occurrence requires a persisted transaction ID" }
                PaidRecurrentOccurrenceEntity(
                    transactionId = transactionId,
                    occurrenceDateEpochDay = it.occurrenceDate.toEpochDay(),
                    status = it.status.name,
                )
            }
            paidRecurrentOccurrenceDao.insertAll(occurrenceEntities)
        }
    }

    override suspend fun existsTransactionByClientGeneratedId(clientGeneratedId: String): Boolean {
        return transactionDao.existsByClientGeneratedId(clientGeneratedId)
    }

    override suspend fun getRecentTransactions(limit: Int): List<Transaction> {
        return transactionDao.getRecentTransactions(limit).map { it.toDomain() }
    }

    override suspend fun deleteTransaction(transaction: Transaction) {
        transactionDao.delete(transaction.toEntity())
        paidRecurrentOccurrenceDao.deleteAllForTransaction(transaction.id)
    }

    override fun getSpentForDate(date: LocalDate): Flow<BigDecimal> {
        val startOfDay = date.toEpochDay() * 86400000
        val endOfDay = (date.plusDays(1)).toEpochDay() * 86400000
        return transactionDao.getTotalSpentForDay(startOfDay, endOfDay)
            .map { it?.let { BigDecimal(it) } ?: BigDecimal.ZERO }
    }

    override fun getSpentForPeriod(start: LocalDate, end: LocalDate): Flow<BigDecimal> {
        val startMillis = start.toEpochDay() * 86400000
        val endMillis = end.toEpochDay() * 86400000
        return transactionDao.getTotalSpentForPeriod(startMillis, endMillis)
            .map { it?.let { BigDecimal(it) } ?: BigDecimal.ZERO }
    }

    override fun getBudgetSettings(): Flow<BudgetSettings?> {
        return settingsDao.getSettings().map { it?.toDomain() }
    }

    override suspend fun saveBudgetSettings(settings: BudgetSettings) {
        logcat { "saveBudgetSettings: settings=$settings" }
        val entity = settings.toEntity()
        logcat { "saveBudgetSettings: inserting entity with endDate=${entity.endDate}" }
        settingsDao.insert(entity)
        logcat { "saveBudgetSettings: insert complete" }
    }

    override suspend fun getBudgetSettingsSync(): BudgetSettings? {
        return settingsDao.getSettingsSync()?.toDomain()
    }

    override suspend fun getTransactionById(transactionId: Long): Transaction? {
        return transactionDao.getTransactionById(transactionId)?.toDomain()
    }

    override fun getActiveCategories(): Flow<List<Category>> {
        return categoryDao.getActiveCategories().map { entities -> entities.map { it.toDomain() } }
    }

    override fun getAllCategories(): Flow<List<Category>> {
        return categoryDao.getAllCategories().map { entities -> entities.map { it.toDomain() } }
    }

    override suspend fun findOrCreateCategory(name: String): Category {
        val existing = categoryDao.getCategoryByName(name)
        return if (existing != null) {
            // If hidden, unhide it
            if (existing.isHidden) {
                categoryDao.unhideCategory(name)
            }
            // Increment usage count
            categoryDao.incrementUsage(name)
            // Return updated category
            categoryDao.getCategoryByName(name)?.toDomain() ?: existing.toDomain()
                .copy(usageCount = existing.usageCount + 1)
        } else {
            val newCategory = CategoryEntity(
                name = name,
                isHidden = false,
                usageCount = 1,
                lastUsedAt = System.currentTimeMillis(),
                createdAt = System.currentTimeMillis()
            )
            val id = categoryDao.insertCategory(newCategory)
            newCategory.copy(id = id).toDomain()
        }
    }

    override suspend fun createCategory(name: String) {
        val existing = categoryDao.getCategoryByName(name)
        if (existing == null) {
            categoryDao.insertCategory(CategoryEntity(name = name, usageCount = 0))
        } else if (existing.isHidden) {
            categoryDao.unhideCategory(name)
        }
    }

    override suspend fun hideCategory(name: String) {
        categoryDao.hideCategory(name)
    }

    override suspend fun renameCategory(oldName: String, newName: String) {
        val name = newName.trim()
        if (name.isEmpty() || name == oldName) return
        appDatabase.withTransaction {
            val source = categoryDao.getCategoryByName(oldName) ?: return@withTransaction
            val target = categoryDao.getCategoryByName(name)
            if (target == null || target.id == source.id) {
                categoryDao.updateCategory(source.copy(name = name))
                transactionDao.reassignCategory(source.id, source.id, name)
            } else {
                val mergedUsage = target.usageCount + source.usageCount
                val mergedLastUsed = listOfNotNull(source.lastUsedAt, target.lastUsedAt).maxOrNull()
                val mergedLimitAmount = target.limitAmount ?: source.limitAmount
                val mergedLimitUnit = if (target.limitAmount != null) {
                    target.limitUnit
                } else {
                    source.limitUnit ?: target.limitUnit
                }

                categoryDao.updateCategory(
                    target.copy(
                        name = name,
                        isHidden = false,
                        usageCount = mergedUsage,
                        lastUsedAt = mergedLastUsed,
                        limitAmount = mergedLimitAmount,
                        limitUnit = mergedLimitUnit,
                    )
                )
                categoryDao.deleteCategoryById(source.id)
                transactionDao.reassignCategory(source.id, target.id, name)
            }
        }
    }

    override suspend fun deleteCategory(name: String) {
        categoryDao.hideCategory(name)
        categoryDao.setLimit(name, null, null)
    }

    override suspend fun incrementCategoryUsage(name: String) {
        categoryDao.incrementUsage(name)
    }

    override suspend fun setCategoryLimit(name: String, limit: CategoryLimit?) {
        categoryDao.setLimit(name, limit?.amount?.toPlainString(), limit?.unit?.name)
    }

    override suspend fun getPeriodCount(): Int {
        return transactionDao.countDistinctPeriods()
    }

    override suspend fun markCreditTransactionsAsPaid(start: LocalDate, end: LocalDate) {
        val startMillis = start.toEpochDay() * 86400000
        val endMillis = end.toEpochDay() * 86400000
        transactionDao.markCreditAsPaidInRange(startMillis, endMillis)
    }

    override suspend fun markAllCreditTransactionsAsPaid() {
        transactionDao.markAllCreditAsPaid()
    }

    override suspend fun markTransactionAsPaid(transactionId: Long) {
        transactionDao.markTransactionAsPaid(transactionId)
    }

    override fun getPaidRecurrentOccurrences(): Flow<Set<PaidRecurrentOccurrence>> {
        return paidRecurrentOccurrenceDao.getAllPaidOccurrences().map { entities ->
            entities.map {
                PaidRecurrentOccurrence(
                    transactionId = it.transactionId,
                    occurrenceDate = LocalDate.ofEpochDay(it.occurrenceDateEpochDay),
                    status = runCatching { RecurrentOccurrenceStatus.valueOf(it.status) }
                        .getOrDefault(RecurrentOccurrenceStatus.PAID),
                )
            }.toSet()
        }
    }

    override suspend fun markRecurrentOccurrencePaid(
        transactionId: Long,
        occurrenceDate: LocalDate,
        status: RecurrentOccurrenceStatus,
    ) {
        paidRecurrentOccurrenceDao.markPaid(
            PaidRecurrentOccurrenceEntity(
                transactionId = transactionId,
                occurrenceDateEpochDay = occurrenceDate.toEpochDay(),
                status = status.name,
            )
        )
    }

    override suspend fun getPaidOccurrenceDatesFor(transactionId: Long): Set<LocalDate> {
        return paidRecurrentOccurrenceDao.getPaidOccurrenceDatesFor(transactionId)
            .map { LocalDate.ofEpochDay(it) }
            .toSet()
    }

    override fun getArchivedBudgets(): Flow<List<ArchivedBudget>> {
        return archivedBudgetDao.getAllArchivedBudgets().map { entities ->
            entities.map { it.toDomain() }
        }
    }

    override suspend fun upsertArchivedBudgets(archivedBudgets: List<ArchivedBudget>) {
        val entities = archivedBudgets.map { it.toEntity() }
        archivedBudgetDao.insertAll(entities)
    }

    override suspend fun replaceAllArchivedBudgets(archivedBudgets: List<ArchivedBudget>) {
        appDatabase.withTransaction {
            archivedBudgetDao.deleteAll()
            archivedBudgetDao.insertAll(archivedBudgets.map { it.toEntity() })
        }
    }

    override suspend fun archiveCurrentPeriod(
        periodId: Long,
        settings: BudgetSettings,
        spentAmount: BigDecimal
    ) {
        val entity = ArchivedBudgetEntity(
            periodId = periodId,
            totalBudget = settings.totalBudget.toPlainString(),
            spentAmount = spentAmount.toPlainString(),
            startDate = settings.startDate.toEpochDay() * 86400000,
            endDate = settings.archiveEndDate.toEpochDay() * 86400000,
            currencyCode = settings.currencyCode,
            periodType = settings.period.name
        )
        archivedBudgetDao.insert(entity)
        logcat { "Archived period $periodId: total=${settings.totalBudget}, spent=$spentAmount" }
    }

    override suspend fun deleteArchivedBudget(periodId: Long) {
        appDatabase.withTransaction {
            transactionDao.deleteOneTimeByPeriodId(periodId)
            archivedBudgetDao.deleteById(periodId)
        }
    }

    override fun getSavingsPockets(): Flow<List<SavingsPocket>> =
        savingsPocketDao.getAll().map { entities ->
            entities.map { entity ->
                SavingsPocket(
                    id = entity.id,
                    name = entity.name,
                    target = entity.targetAmount?.toBigDecimalOrNull(),
                    targetDate = entity.targetEpochDay?.let(LocalDate::ofEpochDay),
                    createdAt = entity.createdAt,
                )
            }
        }

    override suspend fun saveSavingsPocket(pocket: SavingsPocket): Long =
        savingsPocketDao.upsert(pocket.toEntity())

    private fun SavingsPocket.toEntity() = SavingsPocketEntity(
        id = id,
        name = name,
        targetAmount = target?.toPlainString(),
        targetEpochDay = targetDate?.toEpochDay(),
        createdAt = createdAt,
    )

    override suspend fun deleteSavingsPocket(pocketId: Long): Boolean =
        appDatabase.withTransaction {
            if (pocketBalance(pocketId).signum() != 0) {
                false
            } else {
                savingsPocketDao.deleteById(pocketId)
                true
            }
        }
}
