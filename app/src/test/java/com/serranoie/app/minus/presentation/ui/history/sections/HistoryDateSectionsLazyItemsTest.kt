package com.serranoie.app.minus.presentation.ui.history.sections

import androidx.compose.foundation.lazy.LazyItemScope
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.runtime.Composable
import com.google.common.truth.Truth.assertThat
import com.serranoie.app.minus.domain.model.Transaction
import org.junit.Test
import java.math.BigDecimal
import java.text.NumberFormat
import java.time.LocalDate
import java.util.Locale

class HistoryDateSectionsLazyItemsTest {

    private class RecordingScope : LazyListScope {
        val keys = mutableListOf<Any?>()

        override fun item(key: Any?, contentType: Any?, content: @Composable LazyItemScope.() -> Unit) {
            keys += key
        }

        override fun items(
            count: Int,
            key: ((index: Int) -> Any)?,
            contentType: (index: Int) -> Any?,
            itemContent: @Composable LazyItemScope.(index: Int) -> Unit,
        ) {
            repeat(count) { keys += key?.invoke(it) }
        }
    }

    private val day = LocalDate.of(2099, 12, 20)
    private val rows = listOf(
        Transaction(id = 1L, amount = BigDecimal("10"), date = day.atTime(9, 0), comment = "Coffee"),
        Transaction(id = 2L, amount = BigDecimal("20"), date = day.atTime(13, 0), comment = "Lunch"),
    )
    private val format = NumberFormat.getCurrencyInstance(Locale.US)

    private fun RecordingScope.current(expanded: Set<LocalDate>) = transactionDateSections(
        groupedTransactions = mapOf(day to rows),
        expandedDates = expanded,
        expandedTransactionId = null,
        deletingTransactionIds = emptySet(),
        currencyCode = "USD",
        currencyFormat = format,
        readOnly = false,
        keyPrefix = "current",
        onToggleDate = {},
        onDelete = {},
        onEdit = {},
        onClick = {},
    )

    private fun RecordingScope.past(expanded: Set<LocalDate>) = pastTransactionDateSections(
        showPastPeriod = true,
        groupedPastTransactions = mapOf(day to rows),
        expandedDates = expanded,
        expandedTransactionId = null,
        deletingTransactionIds = emptySet(),
        currencyCode = "USD",
        currencyFormat = format,
        readOnly = false,
        onToggleDate = {},
        onDelete = {},
        onEdit = {},
        onClick = {},
    )

    @Test
    fun `each transaction of an expanded day is its own lazy item`() {
        val current = RecordingScope().apply { current(setOf(day)) }.keys
        val past = RecordingScope().apply { past(setOf(day)) }.keys

        assertThat(current).containsAtLeast("current-tx-$day-1", "current-tx-$day-2")
        assertThat(past).containsAtLeast("past-tx-$day-1", "past-tx-$day-2")
    }

    @Test
    fun `a collapsed day only emits its divider`() {
        assertThat(RecordingScope().apply { current(emptySet()) }.keys).containsExactly("current-date-$day")
        assertThat(RecordingScope().apply { past(emptySet()) }.keys).containsExactly("past-date-$day")
    }
}
