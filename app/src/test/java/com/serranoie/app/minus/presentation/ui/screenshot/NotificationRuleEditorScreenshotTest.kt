package com.serranoie.app.minus.presentation.ui.screenshot

import app.cash.paparazzi.DeviceConfig
import app.cash.paparazzi.Paparazzi
import com.android.ide.common.rendering.api.SessionParams
import com.serranoie.app.minus.domain.notification.RuleAction
import com.serranoie.app.minus.presentation.ui.settings.features.EditingRule
import com.serranoie.app.minus.presentation.ui.settings.features.NotificationRuleDraft
import com.serranoie.app.minus.presentation.ui.settings.features.NotificationRuleBottomSheetContent
import com.serranoie.app.minus.presentation.ui.settings.features.ScannableApp
import com.serranoie.app.minus.presentation.ui.theme.MinusTheme
import org.junit.Rule
import org.junit.Test
import java.util.Locale

class NotificationRuleEditorScreenshotTest {
    @get:Rule
    val paparazzi = Paparazzi(
        deviceConfig = DeviceConfig.PIXEL_5,
        renderingMode = SessionParams.RenderingMode.SHRINK,
        maxPercentDifference = 10.0,
    )

    @Test
    fun notificationRuleEditorFilled() {
        Locale.setDefault(Locale.US)

        paparazzi.snapshot {
            MinusTheme {
                NotificationRuleBottomSheetContent(
                    editing = EditingRule(
                        id = null,
                        draft = NotificationRuleDraft(
                            sourcePackage = "com.paypal.android.p2pmobile",
                            containsText = "payment sent",
                            action = RuleAction.AUTO_SAVE,
                        ),
                    ),
                    apps = listOf(ScannableApp("com.paypal.android.p2pmobile", "PayPal")),
                    onSave = {},
                    initialSample = "Compra con TDC Oro 9197 de \$1234 hoy a las 4",
                )
            }
        }
    }

    @Test
    fun notificationRuleEditorTooBroad() {
        Locale.setDefault(Locale.US)

        paparazzi.snapshot {
            MinusTheme {
                NotificationRuleBottomSheetContent(
                    editing = EditingRule(id = null, draft = NotificationRuleDraft()),
                    apps = emptyList(),
                    onSave = {},
                )
            }
        }
    }
}
