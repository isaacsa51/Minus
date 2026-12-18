package com.serranoie.app.minus.data.repository

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import com.serranoie.app.minus.domain.notification.NotificationRule
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.json.Json
import javax.inject.Inject

private val NOTIFICATION_RULES = stringPreferencesKey("notification_rules_json")
private val rulesJson = Json { ignoreUnknownKeys = true }

class NotificationRuleRepositoryImpl @Inject constructor(
    private val dataStore: DataStore<Preferences>,
) : NotificationRuleRepository {

    override fun observeRules(): Flow<List<NotificationRule>> =
        dataStore.data.map { decode(it[NOTIFICATION_RULES]) }

    override suspend fun getRules(): List<NotificationRule> =
        observeRules().first()

    override suspend fun saveRules(rules: List<NotificationRule>) {
        dataStore.edit { it[NOTIFICATION_RULES] = rulesJson.encodeToString(ListSerializer(NotificationRule.serializer()), rules) }
    }

    private fun decode(raw: String?): List<NotificationRule> =
        raw?.let { runCatching { rulesJson.decodeFromString<List<NotificationRule>>(it) }.getOrNull() }
            ?: emptyList()
}
