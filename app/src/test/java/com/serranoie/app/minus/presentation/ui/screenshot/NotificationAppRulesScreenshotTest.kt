package com.serranoie.app.minus.presentation.ui.screenshot

import app.cash.paparazzi.DeviceConfig
import app.cash.paparazzi.Paparazzi
import com.android.ide.common.rendering.api.SessionParams
import com.serranoie.app.minus.domain.notification.NotificationRule
import com.serranoie.app.minus.domain.notification.RuleAction
import com.serranoie.app.minus.domain.notification.RuleKind
import com.serranoie.app.minus.presentation.ui.settings.features.NotificationAppRulesScreen
import com.serranoie.app.minus.presentation.ui.settings.features.NotificationRulesUiState
import com.serranoie.app.minus.presentation.ui.settings.features.ScannableApp
import com.serranoie.app.minus.presentation.ui.theme.MinusTheme
import org.junit.Rule
import org.junit.Test
import java.util.Locale

class NotificationAppRulesScreenshotTest {
    @get:Rule
    val paparazzi = Paparazzi(
        deviceConfig = DeviceConfig.PIXEL_5,
        renderingMode = SessionParams.RenderingMode.SHRINK,
        maxPercentDifference = 10.0,
    )

    private val paypal = "com.paypal.android.p2pmobile"

    @Test
    fun notificationAppRulesPerApp() {
        Locale.setDefault(Locale.US)

        paparazzi.snapshot {
            MinusTheme {
                NotificationAppRulesScreen(
                    sourcePackage = paypal,
                    state = NotificationRulesUiState(
                        rules = listOf(
                            NotificationRule(id = "1", sourcePackage = paypal, containsText = "payment sent", action = RuleAction.AUTO_SAVE),
                            NotificationRule(id = "2", sourcePackage = paypal, containsText = "received", kind = RuleKind.INCOME, enabled = false),
                        ),
                        apps = listOf(ScannableApp(paypal, "PayPal")),
                        loadingApps = false,
                    ),
                    onSave = { _, _ -> },
                    onToggleRule = { _, _ -> },
                    onDeleteRule = {},
                    onSetAppEnabled = { _, _ -> },
                    initiallyExpanded = true,
                )
            }
        }
    }
}
