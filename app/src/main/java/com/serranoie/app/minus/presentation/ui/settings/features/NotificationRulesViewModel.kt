package com.serranoie.app.minus.presentation.ui.settings.features

import android.content.Context
import android.content.Intent
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.serranoie.app.minus.R
import com.serranoie.app.minus.data.repository.BudgetRepository
import com.serranoie.app.minus.data.repository.NotificationRuleRepository
import com.serranoie.app.minus.domain.notification.ActiveNotificationChecker
import com.serranoie.app.minus.domain.notification.ActiveRuleMatch
import com.serranoie.app.minus.domain.notification.NotificationAppGroups
import com.serranoie.app.minus.domain.notification.NotificationRule
import com.serranoie.app.minus.presentation.notification.scan.ExpenseNotificationListener
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.UUID
import javax.inject.Inject

data class NotificationRulesUiState(
    val rules: List<NotificationRule> = emptyList(),
    val apps: List<ScannableApp> = emptyList(),
    val loadingApps: Boolean = true,
    val currencyCode: String = "USD",
    val denyWords: List<String> = emptyList(),
    val currentCheck: CurrentNotificationCheck? = null,
    val lastSeen: Map<String, Long> = emptyMap(),
)

data class CurrentNotificationCheck(
    val listenerConnected: Boolean,
    val matches: List<ActiveRuleMatch>,
)

@HiltViewModel
class NotificationRulesViewModel @Inject constructor(
    @param:ApplicationContext private val context: Context,
    private val repository: NotificationRuleRepository,
    private val budgetRepository: BudgetRepository,
) : ViewModel() {

    private val apps = MutableStateFlow<List<ScannableApp>?>(null)
    private val currency = MutableStateFlow("USD")
    private val denyWords = MutableStateFlow<List<String>>(emptyList())
    private val currentCheck = MutableStateFlow<CurrentNotificationCheck?>(null)
    private val lastSeen = MutableStateFlow<Map<String, Long>>(emptyMap())
    private val settings = combine(currency, denyWords) { code, words -> code to words }

    val uiState: StateFlow<NotificationRulesUiState> = combine(
        repository.observeRules(),
        apps,
        settings,
        currentCheck,
        lastSeen,
    ) { rules, loadedApps, (currencyCode, words), check, seen ->
        NotificationRulesUiState(
            rules = rules,
            apps = loadedApps.orEmpty(),
            loadingApps = loadedApps == null,
            currencyCode = currencyCode,
            denyWords = words,
            currentCheck = check,
            lastSeen = seen,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = NotificationRulesUiState(),
    )

    init {
        loadApps()
        viewModelScope.launch {
            currency.value = budgetRepository.getBudgetSettingsSync()?.currencyCode ?: "USD"
            denyWords.value = context.getString(R.string.notification_scan_deny_words).split(",")
        }
    }

    fun saveRule(draft: NotificationRuleDraft, editingId: String?) {
        viewModelScope.launch {
            val current = repository.getRules()
            val id = editingId ?: UUID.randomUUID().toString()
            val existing = current.firstOrNull { it.id == id }
            val updated = draft.toNotificationRule(id = id, enabled = existing?.enabled ?: true)
            val next = if (existing == null) current + updated else current.map { if (it.id == id) updated else it }
            repository.saveRules(next)
        }
    }

    fun refreshLastSeen() {
        lastSeen.value = ExpenseNotificationListener.lastSeenTimes()
    }

    fun setAppEnabled(sourcePackage: String?, enabled: Boolean) {
        viewModelScope.launch {
            repository.saveRules(NotificationAppGroups.withEnabled(repository.getRules(), sourcePackage, enabled))
        }
    }

    fun refreshCurrentNotifications() {
        viewModelScope.launch {
            val active = withContext(Dispatchers.Default) { ExpenseNotificationListener.activeNotificationTexts() }
            val matches = if (active == null) {
                emptyList()
            } else {
                ActiveNotificationChecker.check(
                    rules = repository.getRules(),
                    active = active,
                    currencyCode = currency.value,
                    denyWords = denyWords.value,
                )
            }
            currentCheck.value = CurrentNotificationCheck(listenerConnected = active != null, matches = matches)
        }
    }

    fun setEnabled(id: String, enabled: Boolean) {
        viewModelScope.launch {
            repository.saveRules(
                repository.getRules().map { if (it.id == id) it.copy(enabled = enabled) else it },
            )
        }
    }

    fun deleteRule(id: String) {
        viewModelScope.launch {
            repository.saveRules(repository.getRules().filterNot { it.id == id })
        }
    }

    private fun loadApps() {
        viewModelScope.launch {
            val loaded = withContext(Dispatchers.IO) {
                val packageManager = context.packageManager
                val launchable = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
                packageManager.queryIntentActivities(launchable, 0)
                    .mapNotNull { it.activityInfo?.applicationInfo }
                    .filter { it.packageName != context.packageName }
                    .distinctBy { it.packageName }
                    .map {
                        ScannableApp(
                            packageName = it.packageName,
                            label = packageManager.getApplicationLabel(it).toString(),
                        )
                    }
                    .sortedBy { it.label.lowercase() }
            }
            apps.value = loaded
        }
    }
}
