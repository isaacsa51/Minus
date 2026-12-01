package com.serranoie.app.minus.domain.time

import com.serranoie.app.minus.data.repository.BudgetRepository
import com.serranoie.app.minus.data.repository.SettingsRepository
import com.serranoie.app.minus.domain.calculator.pocketEntry
import com.serranoie.app.minus.domain.model.BudgetPeriod
import com.serranoie.app.minus.domain.model.BudgetSettings
import com.serranoie.app.minus.domain.model.RemainingBudgetStrategy
import com.serranoie.app.minus.domain.model.SavingsPocket
import com.serranoie.app.minus.presentation.ui.history.splitRecurringAndOneTime
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import logcat.logcat
import java.math.BigDecimal
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneId
import java.time.temporal.ChronoUnit
import javax.inject.Inject
import javax.inject.Singleton

data class MidnightTransitionData(
    val periodStartDate: LocalDate,
    val periodEndDate: LocalDate,
    val totalBudget: BigDecimal,
    val remainingAmount: BigDecimal,
    val totalSpent: BigDecimal,
    val currencyCode: String,
    val shouldNavigateToAnalyticsOnly: Boolean = false,
    val isPersistedReopen: Boolean = false,
)

@Singleton
class MidnightPeriodChecker @Inject constructor(
    private val budgetRepository: BudgetRepository,
    private val settingsRepository: SettingsRepository,
) {
    data class EndingPeriodState(
        val shouldHandleEndingPeriod: Boolean,
        val transitionOccurred: Boolean,
        val periodEndDate: LocalDate?,
        val remainingAmount: BigDecimal,
    )

    private val _midnightTransitionData = MutableStateFlow<MidnightTransitionData?>(null)
    val midnightTransitionData: StateFlow<MidnightTransitionData?> =
        _midnightTransitionData.asStateFlow()

    private val _shouldShowTransitionDialog = MutableStateFlow(false)
    val shouldShowTransitionDialog: StateFlow<Boolean> = _shouldShowTransitionDialog.asStateFlow()

    private val _needsBudgetSetup = MutableStateFlow(false)

    private val settlementLock = Mutex()
    val needsBudgetSetup: StateFlow<Boolean> = _needsBudgetSetup.asStateFlow()

    suspend fun handleEndingPeriod() {
        val endingPeriodState = resolveEndingPeriodState()
        if (!endingPeriodState.shouldHandleEndingPeriod) {
            logcat { "No ending period to handle" }
            // Check if no budget is set - if so, signal UI to show budget setup
            val budgetSettings = budgetRepository.getBudgetSettingsSync()
            if (budgetSettings == null) {
                logcat { "No budget settings found, triggering budget setup prompt" }
                _needsBudgetSetup.value = true
            }
            return
        }

        settingsRepository.setMidnightTransitionOccurred(false)

        val lastPeriodEndDate = endingPeriodState.periodEndDate ?: run {
            logcat { "No period end date found" }
            return
        }
        persistLastPeriodSnapshot(
            periodEndDate = lastPeriodEndDate,
            remainingAmount = endingPeriodState.remainingAmount,
        )

        val settings = budgetRepository.getBudgetSettingsSync() ?: run {
            logcat { "No budget settings found" }
            return
        }

        settingsRepository.setPeriodEndAlreadyHandled(true)

        if (endingPeriodState.remainingAmount <= BigDecimal.ZERO) {
            val daysInPeriod =
                ChronoUnit.DAYS.between(settings.startDate, settings.getPeriodEndDate()) + 1
            val periodStartDate = lastPeriodEndDate.minusDays(daysInPeriod - 1)
            _midnightTransitionData.value = MidnightTransitionData(
                periodStartDate = periodStartDate,
                periodEndDate = lastPeriodEndDate,
                totalBudget = settings.totalBudget,
                remainingAmount = endingPeriodState.remainingAmount,
                totalSpent = settings.totalBudget.subtract(endingPeriodState.remainingAmount),
                currencyCode = settings.currencyCode,
                shouldNavigateToAnalyticsOnly = true,
            )
            _shouldShowTransitionDialog.value = true
            logcat { "Ending period detected without remaining budget, routing user to analytics" }
            return
        }

        val daysInPeriod =
            ChronoUnit.DAYS.between(settings.startDate, settings.getPeriodEndDate()) + 1
        val periodStartDate = lastPeriodEndDate.minusDays(daysInPeriod - 1)

        val totalSpent = settings.totalBudget.subtract(endingPeriodState.remainingAmount)

        when (settings.remainingBudgetStrategy) {
            RemainingBudgetStrategy.ASK_ALWAYS -> {
                markSurplusUnresolved(endingPeriodState.remainingAmount)
                _midnightTransitionData.value = MidnightTransitionData(
                    periodStartDate = periodStartDate,
                    periodEndDate = lastPeriodEndDate,
                    totalBudget = settings.totalBudget,
                    remainingAmount = endingPeriodState.remainingAmount,
                    totalSpent = totalSpent,
                    currencyCode = settings.currencyCode
                )
                _shouldShowTransitionDialog.value = true
                logcat { "Ending period detected, asking user for rollover strategy" }
            }

            RemainingBudgetStrategy.SPLIT_EQUALLY,
            RemainingBudgetStrategy.ADD_TO_FIRST_DAY -> {
                enqueuePendingRollover(
                    strategy = settings.remainingBudgetStrategy,
                    remainingAmount = endingPeriodState.remainingAmount,
                )
                _midnightTransitionData.value = MidnightTransitionData(
                    periodStartDate = periodStartDate,
                    periodEndDate = lastPeriodEndDate,
                    totalBudget = settings.totalBudget,
                    remainingAmount = endingPeriodState.remainingAmount,
                    totalSpent = totalSpent,
                    currencyCode = settings.currencyCode,
                    shouldNavigateToAnalyticsOnly = true,
                )
                _shouldShowTransitionDialog.value = true
                logcat { "Ending period detected, queued pending rollover and routing to analytics" }
            }
        }
    }

    suspend fun resolveEndingPeriodState(): EndingPeriodState {
        val transitionOccurred = settingsRepository.observeMidnightTransitionOccurred().first()
        val today = LocalDate.now()

        val userSettings = settingsRepository.getSettings()
        val settings = budgetRepository.getBudgetSettingsSync()

        if (userSettings.earlyFinishActive || userSettings.periodEndAlreadyHandled ||
            settings?.period == BudgetPeriod.OPEN
        ) {
            if (transitionOccurred) {
                settingsRepository.setMidnightTransitionOccurred(false)
            }
            return EndingPeriodState(
                shouldHandleEndingPeriod = false,
                transitionOccurred = false,
                periodEndDate = null,
                remainingAmount = BigDecimal.ZERO,
            )
        }

        val settingsEndDate = settings?.getPeriodEndDate()

        val endDateMillis = settingsRepository.observeBudgetEndDate().first()
        val dataStoreEndDate = endDateMillis?.let { millis ->
            Instant.ofEpochMilli(millis).atZone(ZoneId.systemDefault()).toLocalDate()
        }
        val dataStoreIsInFuture = dataStoreEndDate?.isAfter(today) ?: false
        val effectiveEndDate =
            if (dataStoreIsInFuture) {
                settingsEndDate ?: dataStoreEndDate
            } else {
                dataStoreEndDate
                    ?: settingsEndDate
            }
        val periodEndedBasedOnDate = effectiveEndDate?.let { today.isAfter(it) } ?: false

        val periodEndDate = if (transitionOccurred) {
            settingsRepository.getLastPeriodEnd()?.let {
                Instant.ofEpochMilli(it).atZone(ZoneId.systemDefault()).toLocalDate()
            } ?: effectiveEndDate
        } else {
            effectiveEndDate
        }

        val remaining = if (transitionOccurred) {
            settingsRepository.getRemainingFromLastPeriod()
        } else {
            computeRemainingFromCurrentPeriod(userSettings.currentPeriodId)
        }

        return EndingPeriodState(
            shouldHandleEndingPeriod = transitionOccurred || periodEndedBasedOnDate,
            transitionOccurred = transitionOccurred,
            periodEndDate = periodEndDate,
            remainingAmount = remaining
        )
    }

    private suspend fun computeRemainingFromCurrentPeriod(periodId: Long): BigDecimal {
        val settings = budgetRepository.getBudgetSettingsSync() ?: return BigDecimal.ZERO
        return settings.totalBudget.subtract(
            periodSpent(periodId, settings, settings.getPeriodEndDate())
        )
    }

    suspend fun periodSpent(
        periodId: Long,
        settings: BudgetSettings,
        periodEnd: LocalDate,
        billedThrough: LocalDateTime? = null,
    ): BigDecimal {
        val transactions = budgetRepository.getTransactions().firstOrNull() ?: emptyList()
        val paidOccurrences =
            budgetRepository.getPaidRecurrentOccurrences().firstOrNull() ?: emptySet()
        val (paidRecurring, _, oneTimeSpends) = splitRecurringAndOneTime(
            allTransactions = transactions,
            filteredTransactions = transactions.filter { it.periodId == periodId && !it.isDeleted },
            periodStart = settings.startDate,
            periodEnd = periodEnd,
            today = periodEnd,
            paidOccurrences = paidOccurrences,
            billedThrough = billedThrough,
        )
        return (oneTimeSpends + paidRecurring).distinctBy { it.id }.sumOf { it.amount }
    }

    fun onTransitionDialogConfirmed() {
        _shouldShowTransitionDialog.value = false
        _midnightTransitionData.value = null
    }

    fun onTransitionDialogDismissed() {
        _shouldShowTransitionDialog.value = false
        _midnightTransitionData.value = null
    }

    fun onBudgetSetupHandled() {
        _needsBudgetSetup.value = false
    }

    suspend fun handleEarlyFinish(settings: BudgetSettings, remainingAmount: BigDecimal) {
        if (remainingAmount <= BigDecimal.ZERO) return

        when (settings.remainingBudgetStrategy) {
            RemainingBudgetStrategy.ASK_ALWAYS -> {
                markSurplusUnresolved(remainingAmount)
                _midnightTransitionData.value = MidnightTransitionData(
                    periodStartDate = settings.startDate,
                    periodEndDate = LocalDate.now(),
                    totalBudget = settings.totalBudget,
                    remainingAmount = remainingAmount,
                    totalSpent = settings.totalBudget.subtract(remainingAmount),
                    currencyCode = settings.currencyCode,
                )
                _shouldShowTransitionDialog.value = true
                logcat { "Early finish detected, asking user for rollover strategy" }
            }

            RemainingBudgetStrategy.SPLIT_EQUALLY,
            RemainingBudgetStrategy.ADD_TO_FIRST_DAY -> {
                enqueuePendingRollover(
                    strategy = settings.remainingBudgetStrategy,
                    remainingAmount = remainingAmount,
                )
                logcat { "Early finish detected, queued pending rollover amount=$remainingAmount strategy=${settings.remainingBudgetStrategy}" }
            }
        }
    }

    val pendingRollover: Flow<Pair<BigDecimal, RemainingBudgetStrategy?>> =
        settingsRepository.observePendingRollover()

    suspend fun resolveUnresolvedSurplus(strategy: RemainingBudgetStrategy?) = settlementLock.withLock {
        val (pendingAmount, _) = settingsRepository.getPendingRollover()
        if (pendingAmount <= BigDecimal.ZERO) {
            onTransitionDialogConfirmed()
            return@withLock
        }
        if (alreadySwept()) {
            settingsRepository.clearPendingRollover()
            onTransitionDialogConfirmed()
            return@withLock
        }

        val currentSettings = budgetRepository.getBudgetSettingsSync()
        val periodIsActive = currentSettings != null &&
            !settingsRepository.getSettings().periodEndAlreadyHandled &&
            !LocalDate.now().isAfter(currentSettings.getPeriodEndDate())

        when {
            periodIsActive -> currentSettings?.let { settings ->
                when (strategy) {
                    RemainingBudgetStrategy.SPLIT_EQUALLY -> {
                        budgetRepository.saveBudgetSettings(
                            settings.copy(
                                totalBudget = settings.totalBudget.add(pendingAmount),
                                rollOverCarryForward = false,
                                rollOverLimit = pendingAmount,
                            ),
                        )
                        settingsRepository.setCurrentPeriodRollover(pendingAmount, false)
                    }

                    RemainingBudgetStrategy.ADD_TO_FIRST_DAY -> {
                        budgetRepository.saveBudgetSettings(
                            settings.copy(
                                totalBudget = settings.totalBudget.add(pendingAmount),
                                rollOverCarryForward = true,
                                rollOverLimit = pendingAmount,
                                rollOverAppliedDate = LocalDate.now(),
                            ),
                        )
                        settingsRepository.setCurrentPeriodRollover(pendingAmount, true)
                    }

                    null, RemainingBudgetStrategy.ASK_ALWAYS -> Unit
                }
                settingsRepository.clearPendingRollover()
                logcat { "Resolved unresolved surplus immediately: amount=$pendingAmount strategy=$strategy" }
            }

            strategy != null && strategy != RemainingBudgetStrategy.ASK_ALWAYS -> {
                settingsRepository.setPendingRollover(pendingAmount, strategy)
                logcat { "Queued unresolved surplus for next period boundary: amount=$pendingAmount strategy=$strategy" }
            }

            else -> {
                settingsRepository.clearPendingRollover()
                logcat { "Discarded unresolved surplus: amount=$pendingAmount" }
            }
        }
        onTransitionDialogConfirmed()
    }

    suspend fun sweepSurplusToPocket(pocket: SavingsPocket, label: String = pocket.name) = settlementLock.withLock {
        val (pendingAmount, _) = settingsRepository.getPendingRollover()
        if (pendingAmount > BigDecimal.ZERO) {
            val now = LocalDateTime.now()
            val periodEnd = budgetRepository.getBudgetSettingsSync()?.getPeriodEndDate()?.atTime(LocalTime.of(23, 59))
            val sourcePeriodId = settingsRepository.getPendingRolloverPeriodId()?.takeIf { it > 0L }
                ?: settingsRepository.getCurrentPeriodId()
            val saved = budgetRepository.addPocketDeposit(
                pocketEntry(
                    pocket = pocket,
                    amount = pendingAmount,
                    withdraw = false,
                    periodId = sourcePeriodId,
                    date = if (periodEnd != null && periodEnd.isBefore(now)) periodEnd else now,
                    label = label,
                    clientGeneratedId = sweepId(),
                ),
            )
            check(saved) { "Pocket ${pocket.id} no longer exists" }
            settingsRepository.clearPendingRollover()
            logcat { "Swept surplus into pocket ${pocket.id}: amount=$pendingAmount" }
        }
        onTransitionDialogConfirmed()
    }

    suspend fun reopenUnresolvedSurplusDialog() {
        val (pendingAmount, strategy) = settingsRepository.getPendingRollover()
        if (pendingAmount <= BigDecimal.ZERO || strategy != null) return

        val currencyCode = budgetRepository.getBudgetSettingsSync()?.currencyCode ?: "USD"
        val today = LocalDate.now()
        _midnightTransitionData.value = MidnightTransitionData(
            periodStartDate = today,
            periodEndDate = today,
            totalBudget = BigDecimal.ZERO,
            remainingAmount = pendingAmount,
            totalSpent = BigDecimal.ZERO,
            currencyCode = currencyCode,
            isPersistedReopen = true,
        )
        _shouldShowTransitionDialog.value = true
    }

    private suspend fun persistLastPeriodSnapshot(
        periodEndDate: LocalDate,
        remainingAmount: BigDecimal,
    ) {
        val millis = periodEndDate
            .atStartOfDay(ZoneId.systemDefault())
            .toInstant()
            .toEpochMilli()
        settingsRepository.persistLastPeriodSnapshot(millis, remainingAmount)
    }

    private suspend fun enqueuePendingRollover(
        strategy: RemainingBudgetStrategy,
        remainingAmount: BigDecimal,
    ) = settlementLock.withLock {
        settingsRepository.setPendingRollover(uncreditedEarlierSurplus().add(remainingAmount), strategy)
    }

    private suspend fun markSurplusUnresolved(amount: BigDecimal) = settlementLock.withLock {
        settingsRepository.markSurplusUnresolved(uncreditedEarlierSurplus().add(amount))
    }

    private suspend fun uncreditedEarlierSurplus(): BigDecimal {
        val (pendingAmount, _) = settingsRepository.getPendingRollover()
        if (pendingAmount <= BigDecimal.ZERO) return BigDecimal.ZERO
        if (alreadySwept()) {
            settingsRepository.clearPendingRollover()
            return BigDecimal.ZERO
        }
        val sourcePeriodId = settingsRepository.getPendingRolloverPeriodId() ?: return BigDecimal.ZERO
        return if (sourcePeriodId != settingsRepository.getCurrentPeriodId()) pendingAmount else BigDecimal.ZERO
    }

    private suspend fun sweepId() = "pocket-sweep-${settingsRepository.getOrCreatePendingRolloverId()}"

    private suspend fun alreadySwept() = budgetRepository.existsTransactionByClientGeneratedId(sweepId())
}
