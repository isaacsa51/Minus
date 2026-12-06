package com.serranoie.app.minus.presentation.ui.screenshot

import app.cash.paparazzi.DeviceConfig
import app.cash.paparazzi.Paparazzi
import com.android.ide.common.rendering.api.SessionParams
import com.serranoie.app.minus.presentation.ui.editor.category.CategoryEditDialog
import com.serranoie.app.minus.presentation.ui.theme.MinusTheme
import org.junit.Rule
import org.junit.Test
import java.util.Locale

class CategoryEditDialogScreenshotTest {
    @get:Rule
    val paparazzi = Paparazzi(
        deviceConfig = DeviceConfig.PIXEL_5,
        renderingMode = SessionParams.RenderingMode.SHRINK,
        maxPercentDifference = 10.0,
    )

    private fun snap(takenNames: Set<String>) {
        Locale.setDefault(Locale.US)
        paparazzi.snapshot {
            MinusTheme {
                CategoryEditDialog(
                    categoryName = "Coffee",
                    takenNames = takenNames,
                    onDismiss = {},
                    onRename = {},
                    onDelete = {},
                )
            }
        }
    }

    @Test
    fun categoryEditDialog() = snap(emptySet())
}
