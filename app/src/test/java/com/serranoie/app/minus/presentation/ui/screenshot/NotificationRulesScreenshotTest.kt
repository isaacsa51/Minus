package com.serranoie.app.minus.presentation.ui.screenshot

import app.cash.paparazzi.DeviceConfig
import app.cash.paparazzi.Paparazzi
import com.android.ide.common.rendering.api.SessionParams
import com.serranoie.app.minus.domain.notification.NotificationRule
import com.serranoie.app.minus.domain.notification.RuleAction
import com.serranoie.app.minus.presentation.ui.settings.features.NotificationRulesUiState
import com.serranoie.app.minus.presentation.ui.settings.features.NotificationScanScreen
import com.serranoie.app.minus.presentation.ui.settings.features.NotificationScanUiState
import com.serranoie.app.minus.presentation.ui.settings.features.ScannableApp
import com.serranoie.app.minus.presentation.ui.theme.MinusTheme
import org.junit.Rule
import org.junit.Test
import java.util.Locale

class NotificationRulesScreenshotTest {
    @get:Rule
    val paparazzi = Paparazzi(
        deviceConfig = DeviceConfig.PIXEL_5,
        renderingMode = SessionParams.RenderingMode.SHRINK,
        maxPercentDifference = 10.0,
    )

    private val apps = listOf(
        ScannableApp("com.paypal.android.p2pmobile", "PayPal"),
        ScannableApp("com.bank.app", "My Bank"),
    )

    @Test
    fun notificationRulesWithRules() {
        Locale.setDefault(Locale.US)

        paparazzi.snapshot {
            MinusTheme {
                NotificationScanScreen(
                    state = NotificationScanUiState(accessGranted = true, enabled = true, apps = apps, loadingApps = false),
                    onEnabledToggle = {},
                    onAppToggle = {},
                    onQueryChange = {},
                    onOpenAccessSettings = {},
                    rules = NotificationRulesUiState(
                        rules = listOf(
                            NotificationRule(
                                id = "1",
                                sourcePackage = "com.paypal.android.p2pmobile",
                                containsText = "payment sent",
                                action = RuleAction.AUTO_SAVE,
                            ),
                            NotificationRule(
                                id = "2",
                                sourcePackage = "com.bank.app",
                                cardEnding = "2561",
                                action = RuleAction.REMIND_TO_DEDUCT,
                            ),
                        ),
                        apps = apps,
                        loadingApps = false,
                    ),
                    onBack = {},
                )
            }
        }
    }

    @Test
    fun notificationRulesEmpty() {
        Locale.setDefault(Locale.US)

        paparazzi.snapshot {
            MinusTheme(darkTheme = true) {
                NotificationScanScreen(
                    state = NotificationScanUiState(accessGranted = true, enabled = true, loadingApps = false),
                    onEnabledToggle = {},
                    onAppToggle = {},
                    onQueryChange = {},
                    onOpenAccessSettings = {},
                    rules = NotificationRulesUiState(loadingApps = false),
                    onBack = {},
                )
            }
        }
    }
}
