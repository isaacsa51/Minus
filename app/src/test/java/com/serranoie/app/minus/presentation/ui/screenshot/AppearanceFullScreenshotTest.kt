package com.serranoie.app.minus.presentation.ui.screenshot

import app.cash.paparazzi.DeviceConfig
import app.cash.paparazzi.Paparazzi
import com.android.ide.common.rendering.api.SessionParams
import com.serranoie.app.minus.presentation.ui.settings.SettingsUiState
import com.serranoie.app.minus.presentation.ui.settings.appearance.AppearanceOptionsScreen
import com.serranoie.app.minus.presentation.ui.theme.MinusTheme
import org.junit.Rule
import org.junit.Test
import java.util.Locale

class AppearanceFullScreenshotTest {
    @get:Rule
    val paparazzi = Paparazzi(
        deviceConfig = DeviceConfig.PIXEL_5.copy(screenHeight = 2900),
        renderingMode = SessionParams.RenderingMode.NORMAL,
        maxPercentDifference = 0.1,
    )

    @Test
    fun appearanceShowsTheEditLayoutButtonUnderTheThemeSwitches() {
        Locale.setDefault(Locale.US)
        paparazzi.snapshot {
            MinusTheme(darkTheme = false) {
                AppearanceOptionsScreen(
                    state = SettingsUiState(currentTheme = "Light"),
                    onThemeChange = {},
                    onTypographyChange = {},
                    onContrastChange = {},
                    onMaterialYouToggle = {},
                    onRoundedFontToggle = {},
                    onAmoledToggle = {},
                    onBack = {},
                )
            }
        }
    }
}
