package com.serranoie.app.minus.domain.notification

object NotificationRuleMatcher {

    fun matches(rule: NotificationRule, sourcePackage: String, text: String): Boolean {
        if (!rule.enabled) return false
        if (rule.sourcePackage != null && rule.sourcePackage != sourcePackage) return false
        val phrase = normalizeSpaces(rule.containsText).trim()
        if (phrase.isNotEmpty() && !normalizeSpaces(text).contains(phrase, ignoreCase = true)) return false
        val ending = rule.cardEnding.trim().trimStart('*')
        if (ending.isNotEmpty() && !cardRegex(ending).containsMatchIn(text)) return false
        return true
    }

    private fun normalizeSpaces(value: String): String = value.replace(SPACES, " ")

    private val SPACES = Regex("[\\s\\u00A0\\u2007\\u202F]+")

    private fun cardRegex(ending: String) = Regex("(?<![\\d.,])${Regex.escape(ending)}(?!\\d|[.,]\\d)")
}
