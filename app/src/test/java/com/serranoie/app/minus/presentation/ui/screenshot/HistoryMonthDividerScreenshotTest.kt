package com.serranoie.app.minus.presentation.ui.screenshot

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.Surface
import androidx.compose.ui.Modifier
import app.cash.paparazzi.DeviceConfig
import app.cash.paparazzi.Paparazzi
import com.android.ide.common.rendering.api.SessionParams
import com.serranoie.app.minus.domain.model.Transaction
import com.serranoie.app.minus.presentation.ui.history.MonthTotals
import com.serranoie.app.minus.presentation.ui.history.groupTransactionsByDate
import com.serranoie.app.minus.presentation.ui.history.monthTotals
import com.serranoie.app.minus.presentation.ui.history.sections.pastTransactionDateSections
import com.serranoie.app.minus.domain.time.CalendarSystem
import com.serranoie.app.minus.presentation.ui.theme.MinusTheme
import com.serranoie.app.minus.presentation.ui.theme.component.date.HistoryMonthDivider
import com.serranoie.app.minus.presentation.util.font.format.symbolOnlyCurrencyFormat
import org.junit.After
import org.junit.Rule
import org.junit.Test
import java.math.BigDecimal
import java.time.LocalDate
import java.util.Locale

class HistoryMonthDividerScreenshotTest {
    @get:Rule
    val paparazzi = Paparazzi(
        deviceConfig = DeviceConfig.PIXEL_5,
        renderingMode = SessionParams.RenderingMode.SHRINK,
        maxPercentDifference = 5.0,
    )

    private val previousLocale = Locale.getDefault()

    @After
    fun restoreLocale() {
        Locale.setDefault(previousLocale)
    }

    @Test
    fun monthWithIncomeAndSpending() {
        Locale.setDefault(Locale.US)
        paparazzi.snapshot {
            MinusTheme {
                HistoryMonthDivider(
                    monthStart = LocalDate.of(2099, 11, 1),
                    totals = MonthTotals(income = BigDecimal("1801.24"), spent = BigDecimal("12118.00")),
                    currency = "USD",
                )
            }
        }
    }

    @Test
    fun openPeriodPastMonthsGetAHeaderEach() {
        Locale.setDefault(Locale.US)
        val past = listOf(
            Transaction(id = 1L, amount = BigDecimal("350"), comment = "Uber", date = LocalDate.of(2099, 11, 30).atTime(9, 0)),
            Transaction(id = 2L, amount = BigDecimal("-1801.24"), comment = "BOC", note = "Interest", date = LocalDate.of(2099, 11, 30).atTime(10, 0)),
            Transaction(id = 3L, amount = BigDecimal("3510"), comment = "Daraz", date = LocalDate.of(2099, 11, 12).atTime(9, 0)),
            Transaction(id = 4L, amount = BigDecimal("80"), comment = "Coffee", date = LocalDate.of(2099, 10, 2).atTime(9, 0)),
        )
        val grouped = groupTransactionsByDate(past)
        paparazzi.snapshot {
            MinusTheme {
                Surface(modifier = Modifier.fillMaxSize()) {
                    LazyColumn {
                        pastTransactionDateSections(
                            showPastPeriod = true,
                            groupedPastTransactions = grouped,
                            expandedDates = grouped.keys.filterNotNull().toSet(),
                            expandedTransactionId = null,
                            deletingTransactionIds = emptySet(),
                            currencyCode = "USD",
                            currencyFormat = symbolOnlyCurrencyFormat("USD"),
                            readOnly = true,
                            onToggleDate = {},
                            onDelete = {},
                            onEdit = {},
                            onClick = {},
                            monthTotals = monthTotals(past, CalendarSystem.GREGORIAN),
                        )
                    }
                }
            }
        }
    }

    @Test
    fun monthWithoutIncome() {
        Locale.setDefault(Locale.US)
        paparazzi.snapshot {
            MinusTheme {
                HistoryMonthDivider(
                    monthStart = LocalDate.of(2099, 10, 1),
                    totals = MonthTotals(income = BigDecimal.ZERO, spent = BigDecimal("80.00")),
                    currency = "USD",
                )
            }
        }
    }
}
