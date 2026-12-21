package com.serranoie.app.minus.domain.notification

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.math.BigDecimal

class ActiveNotificationCheckerTest {

    private val paypal = "com.paypal.android.p2pmobile"
    private val bank = "com.bank.app"
    private val deny = listOf("refund")

    @Test
    fun reports_each_active_notification_that_matches_a_rule() {
        val rules = listOf(
            NotificationRule(id = "a", sourcePackage = paypal, containsText = "payment", action = RuleAction.AUTO_SAVE),
        )
        val active = listOf(
            paypal to "Payment sent $12.00 to Shop",
            bank to "Card *2561 charged $5.00",
        )

        val matches = ActiveNotificationChecker.check(rules, active, "USD", deny)

        assertEquals(1, matches.size)
        assertEquals("a", matches.single().ruleId)
        assertEquals(paypal, matches.single().sourcePackage)
        assertEquals(SignedAmount(BigDecimal("12.00"), isIncome = false), matches.single().amount)
    }

    @Test
    fun a_notification_matching_two_rules_is_reported_for_both() {
        val rules = listOf(
            NotificationRule(id = "a", containsText = "payment", action = RuleAction.AUTO_SAVE),
            NotificationRule(id = "b", containsText = "sent", action = RuleAction.REMIND_TO_DEDUCT),
        )

        val matches = ActiveNotificationChecker.check(rules, listOf(paypal to "Payment sent $3.00"), "USD", deny)

        assertEquals(listOf("a", "b"), matches.map { it.ruleId })
    }

    @Test
    fun disabled_rules_are_never_reported() {
        val rules = listOf(
            NotificationRule(id = "a", containsText = "payment", enabled = false),
        )

        val matches = ActiveNotificationChecker.check(rules, listOf(paypal to "Payment sent $3.00"), "USD", deny)

        assertTrue(matches.isEmpty())
    }

    @Test
    fun a_match_without_an_amount_is_still_reported() {
        val rules = listOf(NotificationRule(id = "a", containsText = "payment"))

        val matches = ActiveNotificationChecker.check(rules, listOf(paypal to "Payment sent to shop"), "USD", deny)

        assertEquals(1, matches.size)
        assertEquals(null, matches.single().amount)
    }
}
