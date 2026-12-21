package com.serranoie.app.minus.presentation.ui.settings

import android.Manifest
import android.app.AlarmManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.DocumentsContract
import androidx.activity.result.ActivityResultLauncher
import androidx.appcompat.app.AppCompatDelegate
import androidx.core.content.ContextCompat
import androidx.core.net.toUri
import androidx.core.os.LocaleListCompat
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.serranoie.app.minus.data.csv.CsvImportPreview
import com.serranoie.app.minus.data.csv.CsvSyncWorker
import com.serranoie.app.minus.data.repository.BudgetRepository
import com.serranoie.app.minus.data.repository.SettingsRepository
import com.serranoie.app.minus.domain.model.AppColorScheme
import com.serranoie.app.minus.domain.model.ContrastMode
import com.serranoie.app.minus.domain.model.PeriodMappingMode
import com.serranoie.app.minus.domain.model.PillAction
import com.serranoie.app.minus.domain.model.PillLayout
import com.serranoie.app.minus.domain.model.Category
import com.serranoie.app.minus.domain.model.CategoryLimit
import com.serranoie.app.minus.domain.model.CategoryLimitUnit
import com.serranoie.app.minus.domain.model.SavingsPreferences
import com.serranoie.app.minus.domain.model.ThemeMode
import com.serranoie.app.minus.domain.model.TypographyMode
import com.serranoie.app.minus.domain.usecase.SyncGoalPocketUseCase
import com.serranoie.app.minus.domain.usecase.UpdatePeriodEndNotificationTimeUseCase
import com.serranoie.app.minus.presentation.appColorScheme
import com.serranoie.app.minus.presentation.appContrast
import com.serranoie.app.minus.presentation.appTheme
import com.serranoie.app.minus.presentation.appTypography
import com.serranoie.app.minus.presentation.dynamicColorEnabled
import com.serranoie.app.minus.presentation.isAmoledEnabled
import com.serranoie.app.minus.presentation.notification.NotificationScheduler
import com.serranoie.app.minus.presentation.ui.settings.csv.CsvTransferManager
import com.serranoie.app.minus.presentation.util.CensorManager
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import logcat.logcat
import java.math.BigDecimal
import javax.inject.Inject
import android.provider.Settings as AndroidSettings

data class SettingsUiState(
    val currentTheme: String = "System",
    val currentTypography: String = "Expressive",
    val currentContrast: String = "Normal",
    val currentColorScheme: AppColorScheme = AppColorScheme.BRAND,
    val currentLanguage: String = "English",
    val isMaterialYouEnabled: Boolean = false,
    val isRoundedFontEnabled: Boolean = true,
    val isAmoledEnabled: Boolean = false,
    val isCalculatorNumpadLayoutEnabled: Boolean = false,
    val isBudgetSignToggleEnabled: Boolean = true,
    val isEntryDateTimePickerEnabled: Boolean = false,
    val pillLayout: PillLayout = PillLayout.DEFAULT,
    val hasSavingsPockets: Boolean = false,
    val isCreditQuickToggleEnabled: Boolean = false,
    val showPastTransactions: Boolean = true,
    val isCategoryPickerDirectPopupEnabled: Boolean = false,
    val isCategoryGridModeEnabled: Boolean = false,
    val isExtraNoteEnabled: Boolean = false,
    val isReserveUpcomingChargesEnabled: Boolean = false,
    val isNewCategoryTagEnabled: Boolean = false,
    val isInvertHistoryListEnabled: Boolean = false,
    val notificationHour: Int = 9,
    val notificationMinute: Int = 0,
    val recurrentNotificationHour: Int = 8,
    val recurrentNotificationMinute: Int = 0,
    val exactAlarmEnabled: Boolean = true,
    val notificationPermissionGranted: Boolean = false,
    val isCensored: Boolean = false,
    val periodMappingMode: PeriodMappingMode = PeriodMappingMode.ACTIVE_BUDGET,
    val savingsPreferences: SavingsPreferences = SavingsPreferences.DEFAULT,
    val savingsReminderEnabled: Boolean = false,
    val categories: List<Category> = emptyList(),
    val currencyCode: String = "USD",
    val creditCardCutoffDay: Int? = null,
    val syncFolderName: String? = null,
    val syncStatus: SyncStatus? = null,
)

data class SyncStatus(
    val code: String,
    val atMillis: Long,
    val detail: String,
)

sealed interface CsvImportDialog {
    data class Preview(val uri: String, val summary: CsvImportPreview) : CsvImportDialog
    data object Unreadable : CsvImportDialog
}

sealed interface SettingsUiEffect {
    data object NavigateToBugReport : SettingsUiEffect
    data object NavigateBack : SettingsUiEffect
}

@HiltViewModel
class SettingsViewModel @Inject constructor(
    @ApplicationContext private val context: Context,
    private val settingsRepository: SettingsRepository,
    private val budgetRepository: BudgetRepository,
    private val updateNotificationTimeUseCase: UpdatePeriodEndNotificationTimeUseCase,
    private val censorManager: CensorManager,
    private val syncGoalPocket: SyncGoalPocketUseCase,
    private val notificationScheduler: NotificationScheduler,
) : ViewModel() {

    private val _notificationPermissionGranted = MutableStateFlow(false)
    private val syncFolderLabel = settingsRepository
        .observeString(CsvSyncWorker.SYNC_FOLDER_URI_KEY)
        .map { folderDisplayName(it) }

    private val syncStatus = settingsRepository
        .observeString(CsvSyncWorker.SYNC_STATUS_KEY)
        .map { raw -> raw?.ifBlank { null }?.let(::parseSyncStatus) }

    val uiState: StateFlow<SettingsUiState> = combine(
        settingsRepository.observeSettings(),
        combine(
            budgetRepository.getBudgetSettings(),
            budgetRepository.getActiveCategories(),
            budgetRepository.getSavingsPockets(),
        ) { budget, categories, pockets ->
            Triple(budget, categories, pockets.isNotEmpty())
        },
        censorManager.isCensored,
        _notificationPermissionGranted,
        combine(syncFolderLabel, syncStatus) { label, status -> label to status }
    ) { settings, (budgetSettings, categories, hasSavingsPockets), isCensored, permissionGranted, sync ->
        SettingsUiState(
            currentTheme = when (settings.themeMode) {
                ThemeMode.LIGHT -> "Light"
                ThemeMode.NIGHT -> "Dark"
                else -> "System"
            },
            currentTypography = when (settings.typographyMode) {
                TypographyMode.CONDENSED -> "Condensed"
                TypographyMode.SYSTEM -> "System"
                else -> "Expressive"
            },
            currentContrast = when (settings.contrastMode) {
                ContrastMode.MEDIUM -> "Medium"
                ContrastMode.HIGH -> "High"
                else -> "Normal"
            },
            currentColorScheme = settings.colorScheme,
            isMaterialYouEnabled = settings.dynamicColorEnabled,
            isRoundedFontEnabled = settings.isRoundedFontEnabled,
            isAmoledEnabled = settings.isAmoledEnabled,
            isCalculatorNumpadLayoutEnabled = settings.calculatorNumpadLayoutEnabled,
            isBudgetSignToggleEnabled = settings.budgetSignToggleEnabled,
            isEntryDateTimePickerEnabled = settings.entryDateTimePickerEnabled,
            pillLayout = settings.pillLayout,
            hasSavingsPockets = hasSavingsPockets,
            isCreditQuickToggleEnabled = settings.isCreditQuickToggleEnabled,
            showPastTransactions = settings.showPastTransactions,
            isCategoryPickerDirectPopupEnabled = settings.categoryPickerDirectPopupEnabled,
            isCategoryGridModeEnabled = settings.categoryGridModeEnabled,
            isExtraNoteEnabled = settings.extraNoteEnabled,
            isReserveUpcomingChargesEnabled = settings.reserveUpcomingChargesEnabled,
            isNewCategoryTagEnabled = settings.newCategoryTagEnabled,
            isInvertHistoryListEnabled = settings.invertHistoryListEnabled,
            currentLanguage = settings.language,
            notificationHour = settings.notificationHour,
            notificationMinute = settings.notificationMinute,
            recurrentNotificationHour = settings.recurrentNotificationHour,
            recurrentNotificationMinute = settings.recurrentNotificationMinute,
            exactAlarmEnabled = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                val alarmManager =
                    context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
                alarmManager.canScheduleExactAlarms()
            } else true,
            notificationPermissionGranted = permissionGranted,
            isCensored = isCensored,
            periodMappingMode = settings.periodMappingMode,
            savingsPreferences = settings.savingsPreferences,
            savingsReminderEnabled = settings.savingsReminderEnabled,
            categories = categories,
            currencyCode = budgetSettings?.currencyCode ?: "USD",
            creditCardCutoffDay = budgetSettings?.creditCardCutoffDay,
            syncFolderName = sync.first,
            syncStatus = sync.second
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = SettingsUiState()
    )

    private val _effects = MutableStateFlow<SettingsUiEffect?>(null)
    val effects: StateFlow<SettingsUiEffect?> = _effects.asStateFlow()

    private val _importDialog = MutableStateFlow<CsvImportDialog?>(null)
    val importDialog: StateFlow<CsvImportDialog?> = _importDialog.asStateFlow()

    private var csvTransferManager: CsvTransferManager? = null
    private var importLauncher: ActivityResultLauncher<Array<String>>? = null

    init {
        refreshNotificationPermission()
    }

    private fun parseSyncStatus(raw: String): SyncStatus? {
        val parts = raw.split(CsvSyncWorker.STATUS_SEPARATOR)
        val code = parts.getOrNull(0)?.ifBlank { null } ?: return null
        return SyncStatus(
            code = code,
            atMillis = parts.getOrNull(1)?.toLongOrNull() ?: 0L,
            detail = parts.drop(2).joinToString(CsvSyncWorker.STATUS_SEPARATOR),
        )
    }

    private suspend fun folderDisplayName(treeUri: String?): String? {
        val uri = treeUri?.ifBlank { null }?.toUri() ?: return null

        return withContext(Dispatchers.IO) {
            val fallback = uri.lastPathSegment
                ?.substringAfterLast(':')
                ?.substringAfterLast('/')
                ?.ifBlank { null }

            runCatching {
                val document = DocumentsContract.buildDocumentUriUsingTree(
                    uri,
                    DocumentsContract.getTreeDocumentId(uri)
                )
                context.contentResolver.query(
                    document,
                    arrayOf(DocumentsContract.Document.COLUMN_DISPLAY_NAME),
                    null,
                    null,
                    null
                )?.use { cursor ->
                    if (cursor.moveToFirst()) cursor.getString(0) else null
                }
            }.getOrNull()?.ifBlank { null } ?: fallback
        }
    }

    fun refreshNotificationPermission() {
        val granted = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS,
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            true
        }
        logcat("ISAAC:Settings") { "refreshNotificationPermission -> granted=$granted" }
        _notificationPermissionGranted.value = granted
    }

    fun onOpenAppSettings() {
        logcat("ISAAC:Settings") { "onOpenAppSettings" }
        val intent = Intent(AndroidSettings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
            data = "package:${context.packageName}".toUri()
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(intent)
    }

    fun setCsvTransferManager(manager: CsvTransferManager) {
        csvTransferManager = manager
    }

    fun setImportLauncher(launcher: ActivityResultLauncher<Array<String>>) {
        importLauncher = launcher
    }

    fun onThemeChange(themeMode: String) {
        val newMode = when (themeMode) {
            "Light" -> ThemeMode.LIGHT
            "Dark" -> ThemeMode.NIGHT
            else -> ThemeMode.SYSTEM
        }
        context.appTheme = newMode
        viewModelScope.launch {
            settingsRepository.setThemeMode(newMode)
        }
    }

    fun onTypographyChange(typographyMode: String) {
        val newMode = when (typographyMode) {
            "System" -> TypographyMode.SYSTEM
            "Default" -> TypographyMode.DEFAULT
            "Condensed" -> TypographyMode.CONDENSED
            else -> TypographyMode.EXPRESSIVE
        }
        context.appTypography = newMode
        viewModelScope.launch {
            settingsRepository.setTypographyMode(newMode)
        }
    }

    fun onContrastChange(contrastMode: String) {
        val newMode = when (contrastMode) {
            "Medium" -> ContrastMode.MEDIUM
            "High" -> ContrastMode.HIGH
            else -> ContrastMode.NORMAL
        }
        context.appContrast = newMode
        viewModelScope.launch {
            settingsRepository.setContrastMode(newMode)
        }
    }

    fun onColorSchemeChange(colorScheme: AppColorScheme) {
        context.appColorScheme = colorScheme
        viewModelScope.launch {
            settingsRepository.setAppColorScheme(colorScheme)
        }
    }

    fun onLanguageChange(language: String) {
        viewModelScope.launch {
            settingsRepository.setLanguage(language)
            val appLocale: LocaleListCompat = if (language == "system") {
                LocaleListCompat.getEmptyLocaleList()
            } else {
                LocaleListCompat.forLanguageTags(language)
            }
            AppCompatDelegate.setApplicationLocales(appLocale)
        }
    }

    fun onMaterialYouToggle() {
        val newValue = !uiState.value.isMaterialYouEnabled
        context.dynamicColorEnabled = newValue
        viewModelScope.launch {
            settingsRepository.setDynamicColorEnabled(newValue)
        }
    }

    fun onRoundedFontToggle() {
        val newValue = !uiState.value.isRoundedFontEnabled
        viewModelScope.launch {
            settingsRepository.setRoundedFontEnabled(newValue)
        }
    }

    fun onAmoledToggle() {
        val newValue = !uiState.value.isAmoledEnabled
        context.isAmoledEnabled = newValue
        viewModelScope.launch {
            settingsRepository.setAmoledEnabled(newValue)
        }
    }

    fun onCalculatorNumpadLayoutToggle() {
        val newValue = !uiState.value.isCalculatorNumpadLayoutEnabled
        viewModelScope.launch {
            settingsRepository.setCalculatorNumpadLayoutEnabled(newValue)
        }
    }

    fun onBudgetSignToggleToggle() {
        val newValue = !uiState.value.isBudgetSignToggleEnabled
        viewModelScope.launch {
            settingsRepository.setBudgetSignToggleEnabled(newValue)
        }
    }

    fun onEntryDateTimePickerToggle() {
        val newValue = !uiState.value.isEntryDateTimePickerEnabled
        viewModelScope.launch {
            settingsRepository.setEntryDateTimePickerEnabled(newValue)
        }
    }

    fun onPillPresetSelected(index: Int) {
        savePillLayout(uiState.value.pillLayout.withPreset(index))
    }

    fun onPillActionToggle(action: PillAction) {
        savePillLayout(uiState.value.pillLayout.toggle(action))
    }

    private fun savePillLayout(layout: PillLayout) {
        if (layout == uiState.value.pillLayout) return
        viewModelScope.launch {
            settingsRepository.setPillLayout(layout)
        }
    }

    fun onCensorModeToggle() {
        censorManager.setCensored(!uiState.value.isCensored)
    }

    fun onCreditQuickToggleFeatureToggle() {
        val newValue = !uiState.value.isCreditQuickToggleEnabled
        viewModelScope.launch {
            settingsRepository.setCreditQuickToggleEnabled(newValue)
        }
        // The feature toggle owns the CREDIT pill action: off removes it from the layout, on adds it back.
        val layout = uiState.value.pillLayout
        savePillLayout(
            when {
                !newValue -> layout.without(PillAction.CREDIT)
                PillAction.CREDIT in layout.actions -> layout
                else -> layout.toggle(PillAction.CREDIT)
            }
        )
    }

    fun onCutoffDayChange(day: Int) {
        viewModelScope.launch {
            val currentSettings = budgetRepository.getBudgetSettingsSync()
            if (currentSettings != null) {
                budgetRepository.saveBudgetSettings(currentSettings.copy(creditCardCutoffDay = day))
            }
        }
    }

    fun onShowPastTransactionsToggle() {
        val newValue = !uiState.value.showPastTransactions
        viewModelScope.launch {
            settingsRepository.setShowPastTransactions(newValue)
        }
    }

    fun onCategoryPickerDirectPopupFeatureToggle() {
        val newValue = !uiState.value.isCategoryPickerDirectPopupEnabled
        viewModelScope.launch {
            settingsRepository.setCategoryPickerDirectPopupEnabled(newValue)
        }
    }

    fun onCategoryGridModeToggle() {
        val newValue = !uiState.value.isCategoryGridModeEnabled
        viewModelScope.launch {
            settingsRepository.setCategoryGridModeEnabled(newValue)
        }
    }

    fun onExtraNoteToggle() {
        val newValue = !uiState.value.isExtraNoteEnabled
        viewModelScope.launch {
            settingsRepository.setExtraNoteEnabled(newValue)
        }
    }

    fun onReserveUpcomingChargesToggle() {
        val newValue = !uiState.value.isReserveUpcomingChargesEnabled
        viewModelScope.launch {
            settingsRepository.setReserveUpcomingChargesEnabled(newValue)
        }
    }

    fun onNewCategoryTagToggle() {
        val newValue = !uiState.value.isNewCategoryTagEnabled
        viewModelScope.launch {
            settingsRepository.setNewCategoryTagEnabled(newValue)
        }
    }

    fun onInvertHistoryListToggle() {
        val newValue = !uiState.value.isInvertHistoryListEnabled
        viewModelScope.launch {
            settingsRepository.setInvertHistoryListEnabled(newValue)
        }
    }

    fun onNotificationTimeChange(hour: Int, minute: Int) {
        viewModelScope.launch {
            settingsRepository.setNotificationTime(hour, minute)
            updateNotificationTimeUseCase(hour, minute)
        }
    }

    fun onRecurrentNotificationTimeChange(hour: Int, minute: Int) {
        viewModelScope.launch {
            settingsRepository.setRecurrentNotificationTime(hour, minute)
            updateNotificationTimeUseCase.updateRecurrentNotificationTime(hour, minute)
        }
    }

    fun onPeriodMappingModeChange(mode: PeriodMappingMode) {
        viewModelScope.launch {
            settingsRepository.setPeriodMappingMode(mode)
        }
    }

    fun onSavingsPreferencesChange(prefs: SavingsPreferences) {
        viewModelScope.launch {
            val previous = settingsRepository.observeSettings().first().savingsPreferences
            settingsRepository.setSavingsPreferences(prefs)
            syncGoalPocket(previous, prefs)
        }
    }

    fun onRenameCategory(oldName: String, newName: String) {
        viewModelScope.launch { budgetRepository.renameCategory(oldName, newName) }
    }

    fun onDeleteCategory(name: String) {
        viewModelScope.launch { budgetRepository.deleteCategory(name) }
    }

    fun onSetCategoryLimit(name: String, amount: BigDecimal?, unit: CategoryLimitUnit) {
        val limit = amount?.takeIf { it.signum() > 0 }?.let { CategoryLimit(it, unit) }
        viewModelScope.launch { budgetRepository.setCategoryLimit(name, limit) }
    }

    fun onSavingsReminderToggle(enabled: Boolean) {
        viewModelScope.launch {
            updateNotificationTimeUseCase.setSavingsReminderEnabled(enabled)
        }
    }

    fun onOpenExactAlarmSettings() {
        val intent = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            Intent(AndroidSettings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM).apply {
                data = "package:${context.packageName}".toUri()
            }
        } else {
            Intent(AndroidSettings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                data = "package:${context.packageName}".toUri()
            }
        }
        context.startActivity(intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    }

    fun onExportCsv() {
        viewModelScope.launch {
            csvTransferManager?.exportAndShareCsv()
        }
    }

    fun onImportCsv() {
        importLauncher?.launch(arrayOf("text/*", "text/csv", "application/csv"))
    }

    fun onSyncFolderResult(uri: Uri?) {
        uri ?: return
        viewModelScope.launch {
            runCatching {
                context.contentResolver.takePersistableUriPermission(
                    uri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION or
                            Intent.FLAG_GRANT_WRITE_URI_PERMISSION,
                )
            }.onFailure { return@launch }

            settingsRepository.setString(
                CsvSyncWorker.SYNC_FOLDER_URI_KEY,
                uri.toString()
            )
            CsvSyncWorker.syncNow(context)
        }
    }

    fun onImportResult(uri: Uri?) {
        uri ?: return
        viewModelScope.launch {
            runCatching {
                context.contentResolver.takePersistableUriPermission(
                    uri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION,
                )
            }
            val manager = csvTransferManager ?: return@launch
            val uriString = uri.toString()
            _importDialog.value = runCatching { manager.previewImport(uriString) }
                .fold(
                    onSuccess = { CsvImportDialog.Preview(uriString, it) },
                    onFailure = { CsvImportDialog.Unreadable },
                )
        }
    }

    fun onConfirmImport() {
        val preview = _importDialog.value as? CsvImportDialog.Preview ?: return
        _importDialog.value = null
        if (!preview.summary.blocked) csvTransferManager?.enqueueImport(preview.uri)
    }

    fun onDismissImport() {
        _importDialog.value = null
    }

    fun onResetTutorial() {
        viewModelScope.launch {
            settingsRepository.resetTutorials()
        }
    }

    fun onLoadDemoData() {
        viewModelScope.launch {
            val zone = java.time.ZoneId.systemDefault()
            val currency = budgetRepository.getBudgetSettingsSync()?.currencyCode ?: "USD"
            val demo = demoData(java.time.LocalDate.now(), currency)
            val periodId = demo.settings.startDate.atStartOfDay(zone).toInstant().toEpochMilli()
            val transactions = demo.transactions.map {
                it.copy(periodId = periodId, categoryId = budgetRepository.findOrCreateCategory(it.comment).id)
            }
            budgetRepository.replaceAllTransactions(transactions, emptyList())
            budgetRepository.replaceAllArchivedBudgets(emptyList())
            budgetRepository.saveBudgetSettings(demo.settings)
            settingsRepository.setCurrentPeriod(periodId, periodId)
            settingsRepository.setBudgetEndDate(
                demo.settings.getPeriodEndDate().atStartOfDay(zone).toInstant().toEpochMilli()
            )
            settingsRepository.setCurrentPeriodRollover(BigDecimal.ZERO, false)
            settingsRepository.clearPendingRollover()
            settingsRepository.clearLastPeriodSnapshot()
            settingsRepository.setPeriodEndAlreadyHandled(false)
            settingsRepository.clearEarlyFinish()
            notificationScheduler.rescheduleNotifications(demo.settings.getPeriodEndDate())
            notificationScheduler.rescheduleRecurrentExpenseNotifications()
            notificationScheduler.scheduleCreditCutoffReminder()
            notificationScheduler.scheduleSavingsReminder()
        }
    }

    fun onBugReportClick() {
        _effects.value = SettingsUiEffect.NavigateToBugReport
    }

    fun onBack() {
        _effects.value = SettingsUiEffect.NavigateBack
    }

    fun consumeEffect() {
        _effects.value = null
    }
}
