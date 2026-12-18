package com.serranoie.app.minus.data.repository

import com.serranoie.app.minus.domain.model.AppColorScheme
import com.serranoie.app.minus.domain.model.BudgetPeriod
import com.serranoie.app.minus.domain.model.ContrastMode
import com.serranoie.app.minus.domain.model.FirstLaunchTutorialStage
import com.serranoie.app.minus.domain.model.LeftoverChoice
import com.serranoie.app.minus.domain.model.PeriodMappingMode
import com.serranoie.app.minus.domain.model.PillLayout
import com.serranoie.app.minus.domain.model.RemainingBudgetStrategy
import com.serranoie.app.minus.domain.model.SavingsPreferences
import com.serranoie.app.minus.domain.model.ThemeMode
import com.serranoie.app.minus.domain.model.TypographyMode
import com.serranoie.app.minus.domain.model.UserSettings
import kotlinx.coroutines.flow.Flow
import java.math.BigDecimal
import java.time.LocalDate

interface SettingsRepository {

    fun observeSettings(): Flow<UserSettings>

    fun observeCurrentPeriodRollover(): Flow<Pair<BigDecimal, Boolean>>

    fun observeCurrentPeriodBoundary(): Flow<Pair<Long, Long>>

    suspend fun getCurrentPeriodId(): Long

    suspend fun getSettings(): UserSettings

    suspend fun setOnboardingCompleted(completed: Boolean)

    suspend fun setEarlyFinishActive(active: Boolean, actualDate: Long, originalEndDate: Long)

    suspend fun setPeriodEndAlreadyHandled(handled: Boolean)

    suspend fun setCurrentPeriod(periodId: Long, startedAt: Long)

    suspend fun setCurrentPeriodRollover(amount: BigDecimal, carryForward: Boolean)

    suspend fun setPendingRollover(amount: BigDecimal, strategy: RemainingBudgetStrategy)

    suspend fun clearPendingRollover()

    suspend fun setNotificationTime(hour: Int, minute: Int)

    suspend fun setRecurrentNotificationTime(hour: Int, minute: Int)

    suspend fun setThemeMode(mode: ThemeMode)

    suspend fun setTypographyMode(mode: TypographyMode)

    suspend fun setContrastMode(mode: ContrastMode)

    suspend fun setAppColorScheme(colorScheme: AppColorScheme)

    suspend fun setLanguage(language: String)

    suspend fun setDynamicColorEnabled(enabled: Boolean)

    suspend fun setRoundedFontEnabled(enabled: Boolean)

    suspend fun setAmoledEnabled(enabled: Boolean)

    suspend fun setCalculatorNumpadLayoutEnabled(enabled: Boolean)

    suspend fun setBudgetSignToggleEnabled(enabled: Boolean)
    suspend fun setEntryDateTimePickerEnabled(enabled: Boolean)
    suspend fun setPillLayout(layout: PillLayout)

    suspend fun setCreditQuickToggleEnabled(enabled: Boolean)

    suspend fun setShowPastTransactions(enabled: Boolean)

    suspend fun setCategoryPickerDirectPopupEnabled(enabled: Boolean)

    suspend fun setCategoryGridModeEnabled(enabled: Boolean)

    suspend fun setExtraNoteEnabled(enabled: Boolean)

    suspend fun setReserveUpcomingChargesEnabled(enabled: Boolean)

    suspend fun setNewCategoryTagEnabled(enabled: Boolean)

    suspend fun setInvertHistoryListEnabled(enabled: Boolean)

    suspend fun setNotificationScanEnabled(enabled: Boolean)

    suspend fun setNotificationScanPackages(packages: Set<String>)

    /**
     * Adds [packageName] to the scanned apps, or removes it if it is already there, reading and
     * writing the stored set in one atomic step so concurrent toggles cannot undo each other.
     */
    suspend fun toggleNotificationScanPackage(packageName: String)

    suspend fun setTutorialBoxCompleted(completed: Boolean)

    suspend fun setAnalyticsTutorialCompleted(completed: Boolean)

    suspend fun setHistoryTutorialCompleted(completed: Boolean)

    suspend fun setReceiptScanHintShown(shown: Boolean)

    suspend fun setSavingsReminderEnabled(enabled: Boolean)

    suspend fun setAnalyticsSpendsTutorialCompleted(completed: Boolean)

    suspend fun setPeriodMappingMode(mode: PeriodMappingMode)

    suspend fun setFirstLaunchTutorialStage(stage: FirstLaunchTutorialStage)


    suspend fun setBudgetSplitViewPeriod(period: BudgetPeriod)

    fun observeBudgetEndDate(): Flow<Long?>

    suspend fun setBudgetEndDate(millis: Long?)

    fun observeMidnightTransitionOccurred(): Flow<Boolean>

    suspend fun setMidnightTransitionOccurred(occurred: Boolean)

    suspend fun persistLastPeriodSnapshot(periodEndDateMillis: Long, remainingAmount: BigDecimal)

    suspend fun getLastPeriodEnd(): Long?

    suspend fun getRemainingFromLastPeriod(): BigDecimal

    suspend fun getPendingRollover(): Pair<BigDecimal, RemainingBudgetStrategy?>

    fun observePendingRollover(): Flow<Pair<BigDecimal, RemainingBudgetStrategy?>>

    suspend fun markSurplusUnresolved(amount: BigDecimal)

    suspend fun getPendingRolloverPeriodId(): Long?

    suspend fun getOrCreatePendingRolloverId(): String

    suspend fun setLeftoverChoice(date: LocalDate, choice: LeftoverChoice, keepFrom: LocalDate)

    suspend fun setSavingsPreferences(prefs: SavingsPreferences)

    suspend fun clearEarlyFinish()

    suspend fun resetTutorials()

    fun observeString(key: String): Flow<String?>

    suspend fun getString(key: String): String?

    suspend fun setString(key: String, value: String)

    suspend fun getLastSeenVersionCode(): Long?

    suspend fun setLastSeenVersionCode(code: Long)

    suspend fun resetLastSeenVersionCode()

    suspend fun clearLastPeriodSnapshot()
}
