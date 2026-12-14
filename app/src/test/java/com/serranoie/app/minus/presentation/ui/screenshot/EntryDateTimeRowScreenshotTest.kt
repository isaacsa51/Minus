package com.serranoie.app.minus.presentation.ui.screenshot

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Surface
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import app.cash.paparazzi.DeviceConfig
import app.cash.paparazzi.Paparazzi
import com.android.ide.common.rendering.api.SessionParams
import com.serranoie.app.minus.presentation.ui.history.edit.TransactionDateTimeRow
import com.serranoie.app.minus.presentation.ui.theme.MinusTheme
import org.junit.Rule
import org.junit.Test
import java.time.LocalDate
import java.time.LocalTime
import java.util.Locale

class EntryDateTimeRowScreenshotTest {
    @get:Rule
    val paparazzi = Paparazzi(
        deviceConfig = DeviceConfig.PIXEL_5,
        renderingMode = SessionParams.RenderingMode.SHRINK,
        maxPercentDifference = 0.1,
    )

    @Test
    fun entryDateTimeRowFullWidth() {
        Locale.setDefault(Locale.US)
        val today = LocalDate.of(2026, 12, 14)

        paparazzi.snapshot {
            MinusTheme(darkTheme = true) {
                Surface {
                    Column(
                        modifier = Modifier.padding(24.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        TransactionDateTimeRow(
                            date = today,
                            time = LocalTime.of(13, 0),
                            onDateClick = {},
                            onTimeClick = {},
                            today = today,
                            fillWidth = true,
                            modifier = Modifier.fillMaxWidth(),
                        )
                        TransactionDateTimeRow(
                            date = today.minusDays(4),
                            time = LocalTime.of(9, 5),
                            onDateClick = {},
                            onTimeClick = {},
                            today = today,
                            fillWidth = true,
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                }
            }
        }
    }
}
