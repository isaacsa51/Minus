package com.serranoie.app.minus.presentation.ui.screenshot

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.InterceptPlatformTextInput
import app.cash.paparazzi.DeviceConfig
import app.cash.paparazzi.Paparazzi
import com.android.ide.common.rendering.api.SessionParams
import com.serranoie.app.minus.domain.model.PillLayout
import com.serranoie.app.minus.presentation.ui.settings.SettingsUiState
import com.serranoie.app.minus.presentation.ui.settings.appearance.LayoutEditor
import com.serranoie.app.minus.presentation.ui.theme.MinusTheme
import kotlinx.coroutines.awaitCancellation
import org.junit.Rule
import org.junit.Test
import java.util.Locale

class LayoutEditorScreenshotTest {
    @get:Rule
    val paparazzi = Paparazzi(
        deviceConfig = DeviceConfig.PIXEL_5,
        renderingMode = SessionParams.RenderingMode.NORMAL,
        maxPercentDifference = 0.1,
    )

    @Test
    fun topBarActionsWithoutPocketsOrCreditCard() = snapshot(SettingsUiState(), page = 0)

    @Test
    fun topBarActionsWithEverythingShown() = snapshot(
        SettingsUiState(
            pillLayout = PillLayout.decode("R,C|S")!!,
            hasSavingsPockets = true,
            isCreditQuickToggleEnabled = true,
            isEntryDateTimePickerEnabled = true,
        ),
        page = 0,
    )

    @Test
    fun numpadCalculatorLayout() = snapshot(
        SettingsUiState(isCalculatorNumpadLayoutEnabled = true),
        page = 1,
    )

    @Test
    fun categoriesInlineWithSignButtons() = snapshot(
        SettingsUiState(isBudgetSignToggleEnabled = true, isCategoryPickerDirectPopupEnabled = true),
        page = 2,
    )

    @Test
    fun categoriesWithEverythingOn() = snapshot(
        SettingsUiState(
            isBudgetSignToggleEnabled = true,
            isExtraNoteEnabled = true,
            isNewCategoryTagEnabled = true,
            isCategoryPickerDirectPopupEnabled = true,
            isCategoryGridModeEnabled = true,
        ),
        page = 2,
    )

    private fun snapshot(state: SettingsUiState, page: Int) {
        Locale.setDefault(Locale.US)
        paparazzi.snapshot { Screen { LayoutEditor(state = state, initialPage = page) } }
    }

    @OptIn(ExperimentalComposeUiApi::class)
    @Composable
    private fun Screen(content: @Composable () -> Unit) {
        InterceptPlatformTextInput(interceptor = { _, _ -> awaitCancellation() }) {
            MinusTheme(darkTheme = false) {
                Box(Modifier.background(MaterialTheme.colorScheme.surface)) { content() }
            }
        }
    }
}
