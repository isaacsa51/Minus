package com.serranoie.app.minus.domain.notification

import kotlinx.serialization.Serializable

@Serializable
enum class RuleAction {
    REMIND_TO_DEDUCT,
    AUTO_SAVE,
}

@Serializable
data class NotificationRule(
    val id: String,
    val sourcePackage: String? = null,
    val containsText: String = "",
    val cardEnding: String = "",
    val action: RuleAction = RuleAction.REMIND_TO_DEDUCT,
    val enabled: Boolean = true,
)
