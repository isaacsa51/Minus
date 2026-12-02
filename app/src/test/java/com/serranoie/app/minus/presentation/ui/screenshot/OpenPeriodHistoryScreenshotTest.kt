package com.serranoie.app.minus.presentation.ui.screenshot

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.background
import androidx.compose.material3.Surface
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import app.cash.paparazzi.DeviceConfig
import app.cash.paparazzi.Paparazzi
import com.android.ide.common.rendering.api.SessionParams
import com.serranoie.app.minus.domain.model.BudgetPeriod
import com.serranoie.app.minus.domain.model.BudgetSettings
import com.serranoie.app.minus.domain.model.Transaction
import com.serranoie.app.minus.domain.time.CalendarSystem
import com.serranoie.app.minus.presentation.ui.history.groupTransactionsByDate
import com.serranoie.app.minus.presentation.ui.history.monthTotals
import com.serranoie.app.minus.presentation.ui.history.splitOpenPeriodByMonth
import com.serranoie.app.minus.presentation.ui.history.sections.budgetDisplaySection
import com.serranoie.app.minus.presentation.ui.history.sections.pastTransactionDateSections
import com.serranoie.app.minus.presentation.ui.history.sections.transactionDateSections
import com.serranoie.app.minus.presentation.ui.theme.MinusTheme
import com.serranoie.app.minus.presentation.ui.theme.colorButton
import com.serranoie.app.minus.presentation.util.font.format.symbolOnlyCurrencyFormat
import org.junit.After
import org.junit.Rule
import org.junit.Test
import java.math.BigDecimal
import java.time.LocalDate
import java.util.Locale

class OpenPeriodHistoryScreenshotTest {
    @get:Rule
    val paparazzi = Paparazzi(
        deviceConfig = DeviceConfig.PIXEL_5.copy(screenHeight = 5600),
        renderingMode = SessionParams.RenderingMode.NORMAL,
        maxPercentDifference = 5.0,
    )

    private val previousLocale = Locale.getDefault()

    @After
    fun restoreLocale() {
        Locale.setDefault(previousLocale)
    }

    private var nextId = 1L
    private fun tx(amount: String, comment: String, month: Int, day: Int, hour: Int = 12) = Transaction(
        id = nextId++,
        amount = BigDecimal(amount),
        comment = comment,
        date = LocalDate.of(2099, month, day).atTime(hour, 0),
        periodId = 1L,
    )

    @Test
    fun fullMonthWithCardAndEarlierMonths() {
        Locale.setDefault(Locale.US)
        val today = LocalDate.of(2099, 12, 28)
        val transactions = listOf(
            tx("-32000", "Salary", 12, 1, 9),
            tx("9500", "Rent", 12, 2),
            tx("1240", "Groceries", 12, 4),
            tx("199", "Spotify", 12, 6),
            tx("350", "Uber", 12, 9),
            tx("-4500", "Freelance", 12, 15, 10),
            tx("2100", "Gifts", 12, 15, 18),
            tx("860", "Dinner", 12, 20),
            tx("85", "Coffee", 12, 28, 8),
            tx("420", "Pharmacy", 12, 28, 17),
            tx("-30000", "Salary", 11, 1, 9),
            tx("9500", "Rent", 11, 2),
            tx("8258", "Laptop repair", 11, 12),
            tx("-1801.24", "Interest", 11, 30, 10),
            tx("350", "Uber", 11, 30, 19),
            tx("-12000", "Freelance", 10, 3),
            tx("9500", "Rent", 10, 4),
            tx("80", "Coffee", 10, 21),
        )
        val (current, past) = splitOpenPeriodByMonth(transactions, today, CalendarSystem.GREGORIAN)
        val format = symbolOnlyCurrencyFormat("USD")
        val expanded = setOf(LocalDate.of(2099, 12, 28), LocalDate.of(2099, 12, 15), LocalDate.of(2099, 11, 30))
        val settings = BudgetSettings(
            totalBudget = BigDecimal.ZERO,
            period = BudgetPeriod.OPEN,
            startDate = LocalDate.of(2099, 10, 1),
            endDate = LocalDate.of(2100, 3, 31),
            currencyCode = "USD",
            daysInPeriod = 182,
        )
        paparazzi.snapshot {
            MinusTheme {
                Surface(Modifier.fillMaxSize()) {
                    LazyColumn(Modifier.fillMaxSize().background(colorButton).padding(horizontal = 16.dp)) {
                        budgetDisplaySection(
                            budgetState = null,
                            budgetSettings = settings,
                            currencyCode = "USD",
                            transactions = transactions,
                            today = today,
                        )
                        transactionDateSections(
                            groupedTransactions = groupTransactionsByDate(current),
                            expandedDates = expanded,
                            expandedTransactionId = null,
                            deletingTransactionIds = emptySet(),
                            currencyCode = "USD",
                            currencyFormat = format,
                            readOnly = true,
                            keyPrefix = "date",
                            onToggleDate = {},
                            onDelete = {},
                            onEdit = {},
                            onClick = {},
                            disableAnimations = true,
                        )
                        pastTransactionDateSections(
                            showPastPeriod = true,
                            groupedPastTransactions = groupTransactionsByDate(past),
                            monthTotals = monthTotals(past, CalendarSystem.GREGORIAN),
                            expandedDates = expanded,
                            expandedTransactionId = null,
                            deletingTransactionIds = emptySet(),
                            currencyCode = "USD",
                            currencyFormat = format,
                            readOnly = true,
                            onToggleDate = {},
                            onDelete = {},
                            onEdit = {},
                            onClick = {},
                        )
                    }
                }
            }
        }
    }
}
