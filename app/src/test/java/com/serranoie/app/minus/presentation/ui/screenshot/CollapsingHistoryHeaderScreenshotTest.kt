package com.serranoie.app.minus.presentation.ui.screenshot

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Surface
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import app.cash.paparazzi.DeviceConfig
import app.cash.paparazzi.Paparazzi
import com.android.ide.common.rendering.api.SessionParams
import com.serranoie.app.minus.domain.model.BudgetPeriod
import com.serranoie.app.minus.domain.model.BudgetSettings
import com.serranoie.app.minus.domain.model.Transaction
import com.serranoie.app.minus.presentation.ui.history.sections.CollapsingHeaderState
import com.serranoie.app.minus.presentation.ui.history.sections.CollapsingHistoryHeader
import com.serranoie.app.minus.presentation.ui.history.sections.HistoryBudgetHeader
import com.serranoie.app.minus.presentation.ui.history.sections.HistorySearchField
import com.serranoie.app.minus.presentation.ui.theme.MinusTheme
import org.junit.Rule
import org.junit.Test
import java.math.BigDecimal
import java.time.LocalDate
import java.util.Locale

class CollapsingHistoryHeaderScreenshotTest {
    @get:Rule
    val paparazzi = Paparazzi(
        deviceConfig = DeviceConfig.PIXEL_5,
        renderingMode = SessionParams.RenderingMode.SHRINK,
        maxPercentDifference = 5.0,
    )

    private val today = LocalDate.of(2099, 12, 20)

    private val settings = BudgetSettings(
        totalBudget = BigDecimal("1000.00"),
        period = BudgetPeriod.OPEN,
        startDate = LocalDate.of(2099, 12, 1),
        currencyCode = "USD",
    )

    private val monthly = settings.copy(period = BudgetPeriod.MONTHLY, endDate = LocalDate.of(2099, 12, 31))

    private val transactions = listOf(
        Transaction(id = 1L, amount = BigDecimal("-4500"), date = today.minusDays(9).atTime(10, 0), comment = "Freelance"),
        Transaction(id = 2L, amount = BigDecimal("85"), date = today.minusDays(5).atTime(8, 0), comment = "Coffee"),
        Transaction(id = 3L, amount = BigDecimal("420"), date = today.minusDays(2).atTime(17, 0), comment = "Pharmacy"),
    )

    private fun snapshotHeader(
        settings: BudgetSettings?,
        collapse: Float? = null,
        offset: Float = 0f,
        listHeight: Dp? = null,
    ) {
        Locale.setDefault(Locale.US)
        val state = CollapsingHeaderState().apply { this.offset = offset }
        paparazzi.snapshot {
            MinusTheme {
                Surface {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .then(if (listHeight != null) Modifier.height(720.dp) else Modifier)
                            .padding(16.dp),
                    ) {
                        CollapsingHistoryHeader(state = state) { progress ->
                            HistoryBudgetHeader(
                                budgetState = null,
                                budgetSettings = settings,
                                currencyCode = "USD",
                                transactions = transactions,
                                today = today,
                                collapse = collapse ?: progress,
                            )
                        }
                        HistorySearchField(
                            query = "",
                            onQueryChange = {},
                            modifier = Modifier.padding(top = 12.dp, bottom = 4.dp),
                        )
                        if (listHeight != null) Spacer(Modifier.fillMaxWidth().height(listHeight))
                    }
                }
            }
        }
    }

    @Test
    fun openCardWithoutMonthDivider() = snapshotHeader(settings)

    @Test
    fun openCardHalfSquashed() = snapshotHeader(settings, collapse = 0.5f)

    @Test
    fun openCardSquashedIntoCompactTiles() = snapshotHeader(settings, offset = -10_000f)

    @Test
    fun fixedCardHalfSquashed() = snapshotHeader(monthly, collapse = 0.5f)

    @Test
    fun fixedCardSquashedIntoSmallVariant() = snapshotHeader(monthly, offset = -10_000f)

    @Test
    fun fixedHeaderWrapsItsContentInsideABoundedColumn() = snapshotHeader(
        monthly,
        listHeight = 0.dp,
    )

    @Test
    fun unloadedSettingsShowOnlyTheSearchField() = snapshotHeader(null)
}
