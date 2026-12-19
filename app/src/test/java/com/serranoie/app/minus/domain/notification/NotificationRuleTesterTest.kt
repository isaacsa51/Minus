package com.serranoie.app.minus.domain.notification

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.math.BigDecimal

class NotificationRuleTesterTest {

    private val deny = listOf("refund", "otp")
    private val paypal = "com.paypal.android.p2pmobile"

    private fun rule(containsText: String = "") = NotificationRule(
        id = "t",
        sourcePackage = paypal,
        containsText = containsText,
        action = RuleAction.AUTO_SAVE,
    )

    @Test
    fun reports_a_match_and_the_amount_it_would_save() {
        val result = NotificationRuleTester.test(
            rule = rule("payment"),
            text = "Payment sent $12.00 to Shop",
            currencyCode = "USD",
            denyWords = deny,
        )

        assertTrue(result.matches)
        assertEquals(SignedAmount(BigDecimal("12.00"), isIncome = false), result.amount)
    }

    @Test
    fun reports_no_match_and_no_amount_when_the_text_does_not_fit() {
        val result = NotificationRuleTester.test(
            rule = rule("payment"),
            text = "You received $12.00",
            currencyCode = "USD",
            denyWords = deny,
        )

        assertFalse(result.matches)
        assertNull(result.amount)
    }

    @Test
    fun reports_a_match_without_amount_when_no_amount_is_found() {
        val result = NotificationRuleTester.test(
            rule = rule("payment"),
            text = "Payment sent to Shop",
            currencyCode = "USD",
            denyWords = deny,
        )

        assertTrue(result.matches)
        assertNull(result.amount)
    }

    @Test
    fun a_plus_amount_is_reported_as_income_because_auto_save_allows_it() {
        val result = NotificationRuleTester.test(
            rule = rule(""),
            text = "Payment received +$50.00 from Maria",
            currencyCode = "USD",
            denyWords = deny,
        )

        assertEquals(SignedAmount(BigDecimal("50.00"), isIncome = true), result.amount)
    }

    @Test
    fun an_income_rule_marks_the_amount_as_income_without_a_plus_sign() {
        val result = NotificationRuleTester.test(
            rule = rule("payment").copy(kind = RuleKind.INCOME),
            text = "Payment received $20.00 from Shop",
            currencyCode = "USD",
            denyWords = deny,
        )
        assertEquals(true, result.amount?.isIncome)
    }

    @Test
    fun an_expense_rule_keeps_the_sign_found_in_the_text() {
        val result = NotificationRuleTester.test(
            rule = rule("payment").copy(kind = RuleKind.EXPENSE),
            text = "Payment +$20.00 from Shop",
            currencyCode = "USD",
            denyWords = deny,
        )
        assertEquals(true, result.amount?.isIncome)
    }
}
