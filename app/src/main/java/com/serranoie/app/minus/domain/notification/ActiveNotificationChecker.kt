package com.serranoie.app.minus.domain.notification

data class ActiveRuleMatch(
    val ruleId: String,
    val sourcePackage: String?,
    val amount: SignedAmount?,
)

object ActiveNotificationChecker {

    fun check(
        rules: List<NotificationRule>,
        active: List<Pair<String, String>>,
        currencyCode: String,
        denyWords: List<String>,
    ): List<ActiveRuleMatch> = active.flatMap { (packageName, text) ->
        rules.filter { NotificationRuleMatcher.matches(it, packageName, text) }.map { rule ->
            ActiveRuleMatch(
                ruleId = rule.id,
                sourcePackage = packageName,
                amount = ExpenseNotificationParser.parseSigned(
                    text = text,
                    currencyCode = currencyCode,
                    denyWords = if (rule.kind == RuleKind.INCOME) emptyList() else denyWords,
                    allowIncome = true,
                )?.markedAs(rule.kind),
            )
        }
    }
}
