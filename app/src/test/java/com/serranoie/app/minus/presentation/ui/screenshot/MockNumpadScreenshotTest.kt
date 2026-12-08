package com.serranoie.app.minus.presentation.ui.screenshot

import app.cash.paparazzi.DeviceConfig
import app.cash.paparazzi.Paparazzi
import com.android.ide.common.rendering.api.SessionParams
import com.serranoie.app.minus.presentation.ui.settings.SettingsUiState
import com.serranoie.app.minus.presentation.ui.settings.appearance.MockNumpadScreen
import org.junit.Rule
import org.junit.Test
import java.util.Locale

class MockNumpadScreenshotTest {
    @get:Rule
    val paparazzi = Paparazzi(
        deviceConfig = DeviceConfig.PIXEL_5,
        renderingMode = SessionParams.RenderingMode.SHRINK,
        maxPercentDifference = 0.1,
    )

    @Test
    fun mockNumpadClassic() {
        Locale.setDefault(Locale.US)
        paparazzi.snapshot { MockNumpadScreen(SettingsUiState(currentTheme = "Dark")) }
    }

    @Test
    fun mockNumpadCalculatorLayout() {
        Locale.setDefault(Locale.US)
        paparazzi.snapshot {
            MockNumpadScreen(SettingsUiState(currentTheme = "Dark", isCalculatorNumpadLayoutEnabled = true))
        }
    }
}
