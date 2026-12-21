package com.serranoie.app.minus.presentation.ui.screenshot

import app.cash.paparazzi.DeviceConfig
import app.cash.paparazzi.Paparazzi
import com.android.ide.common.rendering.api.SessionParams
import com.serranoie.app.minus.presentation.ui.editor.dialogs.CreditCutoffDayDialog
import com.serranoie.app.minus.presentation.ui.theme.MinusTheme
import org.junit.Rule
import org.junit.Test
import java.util.Locale

class CreditCutoffDayDialogScreenshotTest {
    @get:Rule
    val paparazzi = Paparazzi(
        deviceConfig = DeviceConfig.PIXEL_5,
        renderingMode = SessionParams.RenderingMode.SHRINK,
        maxPercentDifference = 0.1,
    )

    private fun snap(initialDay: Int) {
        Locale.setDefault(Locale.US)
        paparazzi.snapshot {
            MinusTheme {
                CreditCutoffDayDialog(initialDay = initialDay, onDismiss = {}, onConfirm = {})
            }
        }
    }

    @Test
    fun creditCutoffDayDialog() = snap(15)

    @Test
    fun creditCutoffDayDialogInvalidDay() = snap(45)
}
