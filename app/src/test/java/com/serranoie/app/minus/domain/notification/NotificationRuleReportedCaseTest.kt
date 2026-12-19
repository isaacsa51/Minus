package com.serranoie.app.minus.domain.notification

import org.junit.Assert.assertTrue
import org.junit.Test

class NotificationRuleReportedCaseTest {

    private val wallet = "com.google.android.apps.walletnfcrel"

    @Test
    fun google_wallet_tdc_oro_card_9197_matches_the_reported_notification() {
        val rule = NotificationRule(
            id = "r",
            sourcePackage = wallet,
            containsText = "TDC Oro",
            cardEnding = "*9197",
            action = RuleAction.REMIND_TO_DEDUCT,
        )

        assertTrue(
            NotificationRuleMatcher.matches(rule, wallet, "COPPEL INSURGENTES 675MAZ \$110.00 con TDC Oro ••9197"),
        )
    }
}

class NotificationRuleWhitespaceTest {

    private val wallet = "com.google.android.apps.walletnfcrel"

    @Test
    fun a_non_breaking_space_in_the_notification_still_matches_a_typed_space() {
        val rule = NotificationRule(
            id = "r",
            sourcePackage = wallet,
            containsText = "TDC Oro",
            cardEnding = "9197",
            action = RuleAction.REMIND_TO_DEDUCT,
        )

        assertTrue(
            NotificationRuleMatcher.matches(rule, wallet, "\$110.00 con TDC\u00A0Oro ••9197"),
        )
    }
}
