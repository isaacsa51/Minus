package com.serranoie.app.minus.domain.notification

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class NotificationRuleMatcherTest {

    private val paypal = "com.paypal.android.p2pmobile"
    private val bank = "com.bank.app"

    private fun rule(
        sourcePackage: String? = null,
        containsText: String = "",
        cardEnding: String = "",
        enabled: Boolean = true,
    ) = NotificationRule(
        id = "r1",
        sourcePackage = sourcePackage,
        containsText = containsText,
        cardEnding = cardEnding,
        action = RuleAction.AUTO_SAVE,
        enabled = enabled,
    )

    @Test
    fun any_app_rule_matches_notifications_from_every_package() {
        assertTrue(NotificationRuleMatcher.matches(rule(), paypal, "anything"))
        assertTrue(NotificationRuleMatcher.matches(rule(), bank, "anything"))
    }

    @Test
    fun app_rule_ignores_other_packages() {
        assertTrue(NotificationRuleMatcher.matches(rule(sourcePackage = paypal), paypal, "x"))
        assertFalse(NotificationRuleMatcher.matches(rule(sourcePackage = paypal), bank, "x"))
    }

    @Test
    fun disabled_rule_never_matches() {
        assertFalse(NotificationRuleMatcher.matches(rule(enabled = false), paypal, "x"))
    }

    @Test
    fun blank_contains_text_matches_anything() {
        assertTrue(NotificationRuleMatcher.matches(rule(containsText = "  "), paypal, "x"))
    }

    @Test
    fun contains_text_is_case_insensitive_substring() {
        val r = rule(containsText = "Payment sent")
        assertTrue(NotificationRuleMatcher.matches(r, paypal, "You made a PAYMENT SENT to Shop"))
        assertFalse(NotificationRuleMatcher.matches(r, paypal, "You received money"))
    }

    @Test
    fun card_ending_matches_star_prefixed_digits_with_a_boundary() {
        val r = rule(cardEnding = "2561")
        assertTrue(NotificationRuleMatcher.matches(r, bank, "Card *2561 charged 12.00"))
        assertFalse(NotificationRuleMatcher.matches(r, bank, "Card *25613 charged 12.00"))
        assertTrue(NotificationRuleMatcher.matches(r, bank, "Card 2561 charged 12.00"))
    }

    @Test
    fun card_ending_matches_the_common_bank_formats() {
        val r = rule(cardEnding = "2561")
        assertTrue(NotificationRuleMatcher.matches(r, bank, "Compra con tarjeta terminación 2561 por $12.00"))
        assertTrue(NotificationRuleMatcher.matches(r, bank, "Tarjeta •••• 2561 cargo aprobado"))
        assertTrue(NotificationRuleMatcher.matches(r, bank, "Card **** 2561 charged 12.00"))
        assertFalse(NotificationRuleMatcher.matches(r, bank, "Charged $2561.00 to your card"))
    }

    @Test
    fun card_ending_accepts_a_typed_star() {
        assertTrue(NotificationRuleMatcher.matches(rule(cardEnding = "*2561"), bank, "Card *2561"))
    }

    @Test
    fun all_conditions_must_hold() {
        val r = rule(sourcePackage = bank, containsText = "charged", cardEnding = "2561")
        assertTrue(NotificationRuleMatcher.matches(r, bank, "Card *2561 charged 12.00"))
        assertFalse(NotificationRuleMatcher.matches(r, paypal, "Card *2561 charged 12.00"))
        assertFalse(NotificationRuleMatcher.matches(r, bank, "Card *9999 charged 12.00"))
    }
}
