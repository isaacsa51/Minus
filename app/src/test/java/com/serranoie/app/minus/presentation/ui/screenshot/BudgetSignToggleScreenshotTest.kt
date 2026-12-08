package com.serranoie.app.minus.presentation.ui.screenshot

import androidx.compose.foundation.layout.Column
import androidx.compose.material3.Surface
import app.cash.paparazzi.DeviceConfig
import app.cash.paparazzi.Paparazzi
import com.android.ide.common.rendering.api.SessionParams
import com.serranoie.app.minus.presentation.ui.theme.MinusTheme
import com.serranoie.app.minus.presentation.ui.theme.component.numpad.BudgetSignToggle
import org.junit.Rule
import org.junit.Test

class BudgetSignToggleScreenshotTest {
    @get:Rule
    val paparazzi = Paparazzi(
        deviceConfig = DeviceConfig.PIXEL_5,
        renderingMode = SessionParams.RenderingMode.SHRINK,
        maxPercentDifference = 0.1,
    )

    @Test
    fun budgetSignToggle() {
        paparazzi.snapshot {
            MinusTheme(darkTheme = true) {
                Surface {
                    Column {
                        BudgetSignToggle(adding = false, onSelected = {})
                        BudgetSignToggle(adding = true, onSelected = {})
                    }
                }
            }
        }
    }
}
