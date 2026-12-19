package com.serranoie.app.minus.presentation.ui.settings.features

import com.serranoie.app.minus.domain.notification.RuleAction
import com.serranoie.app.minus.domain.notification.RuleKind
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Assert.assertNull
import org.junit.Test

class NotificationRuleDraftTest {

    @Test
    fun blank_app_means_any_app() {
        val rule = NotificationRuleDraft(sourcePackage = null).toNotificationRule(id = "r1")

        assertNull(rule.sourcePackage)
    }

    @Test
    fun draft_trims_text_fields_and_keeps_the_action() {
        val rule = NotificationRuleDraft(
            sourcePackage = "com.paypal.android.p2pmobile",
            containsText = "  payment sent ",
            cardEnding = " 2561 ",
            action = RuleAction.AUTO_SAVE,
        ).toNotificationRule(id = "r1")

        assertEquals("payment sent", rule.containsText)
        assertEquals("2561", rule.cardEnding)
        assertEquals(RuleAction.AUTO_SAVE, rule.action)
        assertEquals("com.paypal.android.p2pmobile", rule.sourcePackage)
    }

    @Test
    fun new_rules_start_enabled_with_the_given_id() {
        val rule = NotificationRuleDraft().toNotificationRule(id = "abc")

        assertEquals("abc", rule.id)
        assertEquals(true, rule.enabled)
    }

    @Test
    fun a_draft_with_no_app_no_text_and_no_card_is_too_broad() {
        assertTrue(NotificationRuleDraft().isTooBroad())
    }

    @Test
    fun a_draft_narrowed_by_app_text_or_card_is_not_too_broad() {
        assertFalse(NotificationRuleDraft(sourcePackage = "com.bank.app").isTooBroad())
        assertFalse(NotificationRuleDraft(containsText = "payment").isTooBroad())
        assertFalse(NotificationRuleDraft(cardEnding = "2561").isTooBroad())
    }

    @Test
    fun the_draft_keeps_its_kind_when_it_becomes_a_rule() {
        val rule = NotificationRuleDraft(kind = RuleKind.INCOME).toNotificationRule(id = "x")
        assertEquals(RuleKind.INCOME, rule.kind)
    }
}
