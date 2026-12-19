package com.serranoie.app.minus.domain.notification

data class RuleTestResult(
    val matches: Boolean,
    val amount: SignedAmount?,
)

object NotificationRuleTester {

    fun test(
        rule: NotificationRule,
        text: String,
        currencyCode: String,
        denyWords: List<String>,
    ): RuleTestResult {
        val packageName = rule.sourcePackage.orEmpty()
        if (!NotificationRuleMatcher.matches(rule, packageName, text)) {
            return RuleTestResult(matches = false, amount = null)
        }
        val amount = ExpenseNotificationParser.parseSigned(
            text = text,
            currencyCode = currencyCode,
            denyWords = if (rule.kind == RuleKind.INCOME) emptyList() else denyWords,
            allowIncome = true,
        )
        return RuleTestResult(matches = true, amount = amount?.markedAs(rule.kind))
    }
}
