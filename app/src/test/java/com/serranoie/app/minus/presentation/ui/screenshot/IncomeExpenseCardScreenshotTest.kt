package com.serranoie.app.minus.presentation.ui.screenshot

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Surface
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import app.cash.paparazzi.DeviceConfig
import app.cash.paparazzi.Paparazzi
import com.android.ide.common.rendering.api.SessionParams
import com.serranoie.app.minus.domain.model.Transaction
import com.serranoie.app.minus.presentation.ui.theme.MinusTheme
import com.serranoie.app.minus.presentation.ui.theme.component.budget.IncomeExpenseCard
import org.junit.Rule
import org.junit.Test
import java.math.BigDecimal
import java.time.LocalDateTime
import java.util.Locale

class IncomeExpenseCardScreenshotTest {
    @get:Rule
    val paparazzi = Paparazzi(
        deviceConfig = DeviceConfig.PIXEL_5,
        renderingMode = SessionParams.RenderingMode.SHRINK,
        maxPercentDifference = 10.0,
    )

    @Test
    fun longCurrencyCode() {
        Locale.setDefault(Locale.US)
        val day = LocalDateTime.of(2026, 11, 10, 12, 0)
        paparazzi.snapshot {
            MinusTheme {
                Surface {
                    IncomeExpenseCard(
                        transactions = listOf(
                            Transaction(amount = BigDecimal(-8000), date = day, comment = "Freelance"),
                            Transaction(amount = BigDecimal(420), date = day.plusDays(1), comment = "Groceries"),
                            Transaction(amount = BigDecimal(199), date = day.plusDays(2), comment = "Spotify"),
                        ),
                        currency = "MAD",
                        modifier = Modifier.fillMaxWidth().padding(8.dp),
                    )
                }
            }
        }
    }
}
