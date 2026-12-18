package com.serranoie.app.minus.data.repository

import com.serranoie.app.minus.domain.notification.NotificationRule
import kotlinx.coroutines.flow.Flow

interface NotificationRuleRepository {
    fun observeRules(): Flow<List<NotificationRule>>
    suspend fun getRules(): List<NotificationRule>
    suspend fun saveRules(rules: List<NotificationRule>)
}
