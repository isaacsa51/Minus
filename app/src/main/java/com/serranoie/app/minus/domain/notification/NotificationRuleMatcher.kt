package com.serranoie.app.minus.domain.notification

object NotificationRuleMatcher {

    fun matches(rule: NotificationRule, sourcePackage: String, text: String): Boolean {
        if (!rule.enabled) return false
        if (rule.sourcePackage != null && rule.sourcePackage != sourcePackage) return false
        val phrase = rule.containsText.trim()
        if (phrase.isNotEmpty() && !text.contains(phrase, ignoreCase = true)) return false
        val ending = rule.cardEnding.trim().trimStart('*')
        if (ending.isNotEmpty() && !cardRegex(ending).containsMatchIn(text)) return false
        return true
    }

    private fun cardRegex(ending: String) = Regex("\\*${Regex.escape(ending)}(?!\\d)")
}
