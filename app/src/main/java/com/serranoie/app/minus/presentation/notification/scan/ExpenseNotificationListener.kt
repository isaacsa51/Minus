package com.serranoie.app.minus.presentation.notification.scan

import android.app.Notification
import android.content.ComponentName
import android.content.Context
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import com.serranoie.app.minus.R
import com.serranoie.app.minus.data.repository.BudgetRepository
import com.serranoie.app.minus.data.repository.NotificationRuleRepository
import com.serranoie.app.minus.data.repository.SettingsRepository
import com.serranoie.app.minus.domain.notification.ExpenseNotificationParser
import com.serranoie.app.minus.domain.notification.NotificationRuleMatcher
import com.serranoie.app.minus.domain.notification.RuleAction
import com.serranoie.app.minus.domain.notification.RuleKind
import java.util.concurrent.ConcurrentHashMap
import com.serranoie.app.minus.domain.notification.markedAs
import com.serranoie.app.minus.domain.usecase.GetCurrentPeriodIdUseCase
import com.serranoie.app.minus.presentation.notification.NotificationHelper
import com.serranoie.app.minus.presentation.ui.budget.ApplyTransactionResult
import com.serranoie.app.minus.presentation.ui.budget.BudgetTransactionHandler
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import logcat.asLog
import logcat.logcat
import java.math.BigDecimal
import javax.inject.Inject

@AndroidEntryPoint
class ExpenseNotificationListener : NotificationListenerService() {

    companion object {
        private const val DEDUP_WINDOW_MS = 60_000L
        private const val RATE_WINDOW_MS = 60 * 60_000L
        private const val MAX_PER_RATE_WINDOW = 10

        @Volatile
        private var connected: ExpenseNotificationListener? = null
        private val lastSeenAt = ConcurrentHashMap<String, Long>()

        fun lastSeenTimes(): Map<String, Long> = lastSeenAt.toMap()

        fun activeNotificationTexts(): List<Pair<String, String>>? {
            val listener = connected ?: return null
            return runCatching { listener.activeTexts() }.getOrNull()
        }

        fun requestRebindIfGranted(context: Context) {
            val component = ComponentName(context, ExpenseNotificationListener::class.java)
            runCatching { requestRebind(component) }
                .onFailure { logcat { "Could not request listener rebind: ${it.asLog()}" } }
        }
    }

    @Inject
    lateinit var settingsRepository: SettingsRepository

    @Inject
    lateinit var budgetRepository: BudgetRepository

    @Inject
    lateinit var notificationHelper: NotificationHelper

    @Inject
    lateinit var notificationRuleRepository: NotificationRuleRepository

    @Inject
    lateinit var budgetTransactionHandler: BudgetTransactionHandler

    @Inject
    lateinit var getCurrentPeriodIdUseCase: GetCurrentPeriodIdUseCase

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val seen = ArrayDeque<Pair<String, Long>>()
    private val autoSaved = ArrayDeque<Pair<String, Long>>()

    @Volatile
    private var connectedAt = Long.MAX_VALUE

    @Volatile
    private var enabled = false

    @Volatile
    private var watchedPackages: Set<String> = emptySet()

    private var settingsJob: Job? = null

    override fun onListenerConnected() {
        super.onListenerConnected()
        connectedAt = System.currentTimeMillis()
        connected = this
        settingsJob?.cancel()
        settingsJob = scope.launch {
            settingsRepository.observeSettings().collect { settings ->
                enabled = settings.notificationScanEnabled
                watchedPackages = settings.notificationScanPackages
                if (!settings.notificationScanEnabled) requestUnbind()
            }
        }
        logcat { "Expense notification listener connected" }
    }

    override fun onListenerDisconnected() {
        super.onListenerDisconnected()
        connectedAt = Long.MAX_VALUE
        connected = null
        settingsJob?.cancel()
        settingsJob = null
    }

    override fun onDestroy() {
        connected = null
        scope.cancel()
        super.onDestroy()
    }

    override fun onNotificationPosted(sbn: StatusBarNotification) {
        if (sbn.packageName == packageName) return
        lastSeenAt[sbn.packageName] = sbn.postTime
        if (sbn.postTime < connectedAt) return
        if (!enabled) return

        val flags = sbn.notification?.flags ?: return
        if (flags and Notification.FLAG_GROUP_SUMMARY != 0) return
        if (flags and Notification.FLAG_ONGOING_EVENT != 0) return

        val text = readText(sbn)
        if (text.isBlank()) return

        scope.launch {
            try {
                val currencyCode = budgetRepository.getBudgetSettingsSync()?.currencyCode ?: "USD"

                val matchingRules = notificationRuleRepository.getRules().filter {
                    NotificationRuleMatcher.matches(it, sbn.packageName, text)
                }
                val autoSaveRequested = matchingRules.any { it.action == RuleAction.AUTO_SAVE }
                val autoSaveKind = matchingRules.firstOrNull { it.action == RuleAction.AUTO_SAVE }?.kind
                if (autoSaveRequested && autoSave(sbn, text, currencyCode, autoSaveKind ?: RuleKind.EXPENSE)) return@launch

                val remindRequested = matchingRules.any { it.action == RuleAction.REMIND_TO_DEDUCT }
                if (sbn.packageName !in watchedPackages && !remindRequested) return@launch

                val amount = ExpenseNotificationParser.parse(
                    text = text,
                    currencyCode = currencyCode,
                    denyWords = getString(R.string.notification_scan_deny_words).split(","),
                ) ?: return@launch

                // Checked before admit() so a dropped notification does not burn this spend's
                // dedup/rate budget: nothing is counted that cannot be shown.
                if (!notificationHelper.canPostNotifications(NotificationHelper.CHANNEL_SPEND_DETECTED)) {
                    logcat { "Skipping scanned spend: cannot post notifications" }
                    return@launch
                }

                if (!admit(sbn.packageName, amount)) return@launch

                notificationHelper.showSpendDetectedNotification(
                    amount = amount,
                    currency = currencyCode,
                    sourceLabel = appLabel(sbn.packageName),
                )
            } catch (e: Exception) {
                logcat { "Error handling scanned notification\n${e.asLog()}" }
            }
        }
    }

    private suspend fun autoSave(
        sbn: StatusBarNotification,
        text: String,
        currencyCode: String,
        kind: RuleKind,
    ): Boolean {
        val signed = ExpenseNotificationParser.parseSigned(
            text = text,
            currencyCode = currencyCode,
            denyWords = if (kind == RuleKind.INCOME) emptyList() else getString(R.string.notification_scan_deny_words).split(","),
            allowIncome = true,
        )?.markedAs(kind) ?: return false

        if (!admitAutoSave("${sbn.key}|${text.hashCode()}")) return true

        val input = if (signed.isIncome) {
            "+${signed.amount.toPlainString()}"
        } else {
            signed.amount.toPlainString()
        }
        val budgetSettings = budgetRepository.getBudgetSettingsSync()
        val result = budgetTransactionHandler.applyTransaction(
            input = input,
            isCalculation = false,
            isRecurrentEnabled = false,
            isCreditEnabled = false,
            comment = appLabel(sbn.packageName),
            note = getString(R.string.notification_auto_save_note),
            budgetSettings = budgetSettings,
            resolveActivePeriodId = { getCurrentPeriodIdUseCase() },
        )

        when (result) {
            is ApplyTransactionResult.Added -> notificationHelper.showSpendSavedNotification(
                notificationId = sbn.key.hashCode(),
                amount = signed.amount.toPlainString(),
                currency = currencyCode,
                transactionId = result.transactionId,
                queuedForNextPeriod = false,
            )

            is ApplyTransactionResult.QueuedForNextPeriod -> notificationHelper.showSpendSavedNotification(
                notificationId = sbn.key.hashCode(),
                amount = signed.amount.toPlainString(),
                currency = currencyCode,
                transactionId = 0L,
                queuedForNextPeriod = true,
            )

            else -> logcat { "Auto-save from notification rejected: $result" }
        }
        return true
    }

    private fun admitAutoSave(key: String): Boolean = synchronized(autoSaved) {
        val now = System.currentTimeMillis()
        while (autoSaved.isNotEmpty() && now - autoSaved.first().second > RATE_WINDOW_MS) {
            autoSaved.removeFirst()
        }
        if (autoSaved.any { it.first == key }) return false
        autoSaved.addLast(key to now)
        true
    }

    private fun activeTexts(): List<Pair<String, String>> = activeNotifications.orEmpty().map { it.packageName to readText(it) }

    private fun readText(sbn: StatusBarNotification): String {
        val extras = sbn.notification?.extras ?: return ""
        return listOf(
            Notification.EXTRA_TITLE,
            Notification.EXTRA_TEXT,
            Notification.EXTRA_BIG_TEXT,
            Notification.EXTRA_SUB_TEXT,
        ).mapNotNull { key ->
            runCatching { extras.getCharSequence(key)?.toString() }.getOrNull()
        }.filter { it.isNotBlank() }.joinToString(separator = " ")
    }

    private fun admit(sourcePackage: String, amount: BigDecimal): Boolean = synchronized(seen) {
        val now = System.currentTimeMillis()
        while (seen.isNotEmpty() && now - seen.first().second > RATE_WINDOW_MS) {
            seen.removeFirst()
        }
        val key = "$sourcePackage|${amount.toPlainString()}"
        if (seen.any { it.first == key && now - it.second <= DEDUP_WINDOW_MS }) return false
        if (seen.size >= MAX_PER_RATE_WINDOW) return false
        seen.addLast(key to now)
        true
    }

    private fun appLabel(sourcePackage: String): String = runCatching {
        packageManager.getApplicationLabel(
            packageManager.getApplicationInfo(sourcePackage, 0),
        ).toString()
    }.getOrDefault(sourcePackage)
}
