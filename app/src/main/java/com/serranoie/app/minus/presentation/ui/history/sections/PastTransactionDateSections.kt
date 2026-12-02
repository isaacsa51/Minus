package com.serranoie.app.minus.presentation.ui.history.sections

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.AnimatedVisibilityScope
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.SharedTransitionScope
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.serranoie.app.minus.R
import com.serranoie.app.minus.domain.model.Transaction
import com.serranoie.app.minus.domain.time.CalendarSystem
import com.serranoie.app.minus.presentation.ui.history.MonthTotals
import com.serranoie.app.minus.presentation.ui.theme.component.date.HistoryMonthDivider
import com.serranoie.app.minus.presentation.ui.theme.component.date.HistoryDateDivider
import com.serranoie.app.minus.presentation.ui.theme.component.expense.SwipeableExpenseItem
import com.serranoie.app.minus.presentation.ui.theme.labelLargeCondensed
import com.serranoie.app.minus.presentation.ui.theme.labelMediumCondensed
import java.text.NumberFormat
import java.time.LocalDate

@OptIn(ExperimentalSharedTransitionApi::class)
internal fun LazyListScope.pastTransactionDateSections(
    showPastPeriod: Boolean,
    groupedPastTransactions: Map<LocalDate?, List<Transaction>>,
    expandedDates: Set<LocalDate>,
    expandedTransactionId: Long?,
    deletingTransactionIds: Set<Long>,
    currencyCode: String,
    currencyFormat: NumberFormat,
    readOnly: Boolean,
    onToggleDate: (LocalDate) -> Unit,
    onDelete: (Transaction) -> Unit,
    onEdit: (Transaction) -> Unit,
    onMarkAsPaid: (Transaction) -> Unit = {},
    onClick: (Transaction) -> Unit,
    sharedTransitionScope: SharedTransitionScope? = null,
    animatedVisibilityScope: AnimatedVisibilityScope? = null,
    creditCardCutoffDay: Int? = null,
    monthTotals: Map<LocalDate, MonthTotals> = emptyMap(),
) {
    if (!showPastPeriod) return

    val calendar = CalendarSystem.current()
    var previousMonth: LocalDate? = null
    groupedPastTransactions.forEach { (date, transactions) ->
        val isExpanded = date?.let { expandedDates.contains(it) } ?: false
        val dayTotal = transactions.sumOf { it.amount }

        val month = date?.let(calendar::firstDayOfMonth)
        val totals = month?.let(monthTotals::get)
        if (month != previousMonth && totals != null) {
            item(key = "past-month-$month", contentType = "month-divider") {
                HistoryMonthDivider(
                    monthStart = month,
                    totals = totals,
                    currency = currencyCode,
                )
            }
        }
        previousMonth = month

        item(key = "past-date-$date", contentType = "date-divider") {
            HistoryDateDivider(
                date = date,
                isExpanded = isExpanded,
                onToggleClick = {
                    date?.let(onToggleDate)
                },
                totalAmount = dayTotal,
                currencyCode = currencyCode,
            )
        }

        if (!isExpanded) return@forEach
        transactions.forEachIndexed { index, transaction ->
            item(key = "past-tx-$date-${transaction.id}", contentType = "transaction") {
                val isBeingDeleted = transaction.id in deletingTransactionIds
                AnimatedVisibility(
                    visible = !isBeingDeleted,
                    modifier = Modifier
                        .historyItemAnimation(this, disableAnimations = false)
                        .padding(top = if (index > 0) 2.dp else 0.dp),
                    enter = EnterTransition.None,
                    exit = slideOutHorizontally(
                        animationSpec = tween(durationMillis = 280),
                        targetOffsetX = { fullWidth -> fullWidth },
                    ) + fadeOut(animationSpec = tween(durationMillis = 280)),
                ) {
                    SwipeableExpenseItem(
                        transaction = transaction,
                        currencyFormat = currencyFormat,
                        sharedTransitionScope = sharedTransitionScope,
                        animatedVisibilityScope = animatedVisibilityScope,
                        position = paddedListItemPosition(index, transactions.lastIndex, transactions.size),
                        isBeingDeleted = isBeingDeleted,
                        isExpanded = expandedTransactionId == transaction.id,
                        onDelete = { onDelete(transaction) },
                        onEdit = { onEdit(transaction) },
                        onMarkAsPaid = { onMarkAsPaid(transaction) },
                        readOnly = readOnly,
                        onClick = { onClick(transaction) },
                        creditCardCutoffDay = creditCardCutoffDay,
                    )
                }
            }
        }

        item(key = "past-date-total-$date", contentType = "day-total") {
            Row(
                modifier = Modifier
                    .historyItemAnimation(this, disableAnimations = false)
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.End,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = stringResource(id = R.string.day_total_format, ""),
                    style = MaterialTheme.typography.labelMediumCondensed,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Text(
                    text = currencyFormat.format(dayTotal),
                    style = MaterialTheme.typography.labelLargeCondensed,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.Bold,
                )
            }
        }
    }
}
