package com.serranoie.app.minus.domain.notification

data class NotificationAppGroup(
    val sourcePackage: String?,
    val rules: List<NotificationRule>,
) {
    val enabled: Boolean get() = rules.any { it.enabled }
}

object NotificationAppGroups {

    fun build(rules: List<NotificationRule>): List<NotificationAppGroup> =
        rules.groupBy { it.sourcePackage }.map { (sourcePackage, group) ->
            NotificationAppGroup(sourcePackage, group)
        }

    fun withEnabled(
        rules: List<NotificationRule>,
        sourcePackage: String?,
        enabled: Boolean,
    ): List<NotificationRule> = rules.map {
        if (it.sourcePackage == sourcePackage) it.copy(enabled = enabled) else it
    }

    fun ofKind(rules: List<NotificationRule>, kind: RuleKind): List<NotificationRule> =
        rules.filter { it.kind == kind }
}
