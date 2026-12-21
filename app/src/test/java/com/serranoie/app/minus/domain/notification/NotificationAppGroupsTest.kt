package com.serranoie.app.minus.domain.notification

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class NotificationAppGroupsTest {

    private val paypal = "com.paypal.android.p2pmobile"
    private val bank = "com.bank.app"

    private val rules = listOf(
        NotificationRule(id = "1", sourcePackage = paypal, containsText = "sent"),
        NotificationRule(id = "2", sourcePackage = bank, cardEnding = "2561", kind = RuleKind.INCOME),
        NotificationRule(id = "3", sourcePackage = paypal, containsText = "received", kind = RuleKind.INCOME, enabled = false),
        NotificationRule(id = "4", sourcePackage = null, containsText = "payment"),
    )

    @Test
    fun groups_rules_by_app_in_first_seen_order() {
        val groups = NotificationAppGroups.build(rules)
        assertEquals(listOf(paypal, bank, null), groups.map { it.sourcePackage })
        assertEquals(listOf("1", "3"), groups.first().rules.map { it.id })
    }

    @Test
    fun a_group_is_enabled_when_any_of_its_rules_is_enabled() {
        val groups = NotificationAppGroups.build(rules)
        assertTrue(groups.first { it.sourcePackage == paypal }.enabled)
        assertFalse(
            NotificationAppGroups.build(rules.filter { it.sourcePackage == paypal }.map { it.copy(enabled = false) })
                .single().enabled,
        )
    }

    @Test
    fun setting_an_app_enabled_changes_only_that_app() {
        val next = NotificationAppGroups.withEnabled(rules, paypal, enabled = false)
        assertEquals(listOf(false, true, false, true), next.map { it.enabled })
        assertEquals(rules[1], next[1])
    }

    @Test
    fun any_app_rules_are_addressed_by_null() {
        val next = NotificationAppGroups.withEnabled(rules, null, enabled = false)
        assertEquals(listOf(true, true, false, false), next.map { it.enabled })
    }

    @Test
    fun rules_of_one_kind_keep_their_order() {
        assertEquals(listOf("3"), NotificationAppGroups.ofKind(rules.filter { it.sourcePackage == paypal }, RuleKind.INCOME).map { it.id })
        assertEquals(listOf("1"), NotificationAppGroups.ofKind(rules.filter { it.sourcePackage == paypal }, RuleKind.EXPENSE).map { it.id })
    }
}
