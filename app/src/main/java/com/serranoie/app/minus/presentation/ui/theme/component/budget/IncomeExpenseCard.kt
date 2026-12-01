package com.serranoie.app.minus.presentation.ui.theme.component.budget

import androidx.compose.foundation.basicMarquee
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.serranoie.app.minus.R
import com.serranoie.app.minus.domain.model.Transaction
import com.serranoie.app.minus.presentation.ui.theme.MinusTheme
import com.serranoie.app.minus.presentation.ui.theme.colorMax
import com.serranoie.app.minus.presentation.ui.theme.colorMin
import com.serranoie.app.minus.presentation.ui.theme.component.charts.SpendsChart
import com.serranoie.app.minus.presentation.util.font.format.numberFormat
import com.serranoie.app.minus.presentation.util.harmonize
import com.serranoie.app.minus.presentation.util.toPalette
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.material3.Card
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.LineHeightStyle
import com.serranoie.app.minus.presentation.ui.theme.googleSansFlex
import com.serranoie.app.minus.presentation.util.censor
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.Constraints
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Balance
import androidx.compose.material.icons.rounded.NorthEast
import androidx.compose.ui.graphics.vector.ImageVector
import com.serranoie.app.minus.presentation.ui.history.MonthTotals
import androidx.compose.material.icons.rounded.SouthWest
import androidx.compose.material3.Icon
import androidx.compose.ui.Alignment
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntSize
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import java.math.BigDecimal
import java.time.LocalDate
import java.time.LocalDateTime

internal data class IncomeExpenseSplit(
    val income: List<Transaction>,
    val expenses: List<Transaction>,
) {
    val totalIncome: BigDecimal get() = income.sumOf { it.amount }
    val totalExpenses: BigDecimal get() = expenses.sumOf { it.amount }
}

internal fun splitIncomeAndExpenses(
    transactions: List<Transaction>,
    since: LocalDate? = null,
): IncomeExpenseSplit {
    val inRange = transactions
        .filter { !it.isDeleted && it.pocketId == null }
        .filter { since == null || it.date?.toLocalDate()?.isBefore(since) != true }
        .sortedBy { it.date }
    return IncomeExpenseSplit(
        income = inRange.filter { it.amount.signum() < 0 }.map { it.copy(amount = it.amount.abs()) },
        expenses = inRange.filter { it.amount.signum() > 0 && !it.isAdjustment },
    )
}

@Composable
fun IncomeExpenseCard(
    transactions: List<Transaction>,
    currency: String,
    modifier: Modifier = Modifier,
    since: LocalDate? = null,
) {
    val split = remember(transactions, since) { splitIncomeAndExpenses(transactions, since) }
    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        FlowTotalTile(
            kind = FlowKind.INCOME,
            total = split.totalIncome,
            currency = currency,
            entries = split.income,
            modifier = Modifier.weight(1f),
        )
        FlowTotalTile(
            kind = FlowKind.EXPENSES,
            total = split.totalExpenses.negate(),
            currency = currency,
            entries = split.expenses,
            modifier = Modifier.weight(1f),
        )
    }
}

@Composable
fun MonthFlowTiles(
    totals: MonthTotals,
    currency: String,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FlowTotalTile(
                kind = FlowKind.INCOME,
                total = totals.income,
                currency = currency,
                compact = true,
                modifier = Modifier.weight(1f),
            )
            FlowTotalTile(
                kind = FlowKind.EXPENSES,
                total = totals.spent.negate(),
                currency = currency,
                compact = true,
                modifier = Modifier.weight(1f),
            )
        }
        FlowTotalTile(
            kind = FlowKind.NET,
            total = totals.net,
            currency = currency,
            compact = true,
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

private enum class FlowKind(val label: Int, val icon: ImageVector) {
    INCOME(R.string.income_expense_income_label, Icons.Rounded.SouthWest),
    EXPENSES(R.string.income_expense_expenses_label, Icons.Rounded.NorthEast),
    NET(R.string.income_expense_net_label, Icons.Rounded.Balance),
}

private const val AMOUNT_WDTH = 25f
private const val AMOUNT_WEIGHT = 700

private const val MIN_AMOUNT_SP = 28
private const val MAX_AMOUNT_SP = 160

private fun amountStyle(sizeSp: Int) = TextStyle(
    fontFamily = googleSansFlex(AMOUNT_WEIGHT, AMOUNT_WDTH),
    fontSize = sizeSp.sp,
    lineHeight = sizeSp.sp,
    letterSpacing = (-0.5).sp,
    lineHeightStyle = LineHeightStyle(
        alignment = LineHeightStyle.Alignment.Center,
        trim = LineHeightStyle.Trim.Both,
    ),
)

private class TileMetrics(
    val height: Dp,
    val horizontalPadding: Dp,
    val verticalPadding: Dp,
    val amountPadding: Dp,
)

private val CompactTile = TileMetrics(height = 52.dp, horizontalPadding = 14.dp, verticalPadding = 6.dp, amountPadding = 0.dp)
private val FullTile = TileMetrics(height = 176.dp, horizontalPadding = 18.dp, verticalPadding = 16.dp, amountPadding = 6.dp)

private fun signedPrefix(total: BigDecimal): String = when (total.signum()) {
    1 -> "+"
    -1 -> "−"
    else -> ""
}

@Composable
private fun flowColors(kind: FlowKind): Pair<Color, Color> {
    if (kind == FlowKind.NET) {
        return MaterialTheme.colorScheme.primaryContainer to MaterialTheme.colorScheme.onPrimaryContainer
    }
    val palette = toPalette(harmonize(if (kind == FlowKind.EXPENSES) colorMax else colorMin))
    return palette.container to palette.onContainer
}

@Composable
private fun FlowTotalTile(
    kind: FlowKind,
    total: BigDecimal,
    currency: String,
    modifier: Modifier = Modifier,
    entries: List<Transaction> = emptyList(),
    compact: Boolean = false,
) {
    val context = LocalContext.current
    val (containerColor, contentColor) = flowColors(kind)
    val formattedTotal = signedPrefix(total) + numberFormat(context, total.abs(), currency = currency)
    val label = stringResource(kind.label)
    val count = if (compact) null else pluralStringResource(R.plurals.income_expense_transaction_count, entries.size, entries.size)
    val metrics = if (compact) CompactTile else FullTile

    Card(
        modifier = modifier
            .clearAndSetSemantics { contentDescription = listOfNotNull(label, formattedTotal, count).joinToString(", ") },
        shape = if (compact) MaterialTheme.shapes.large else MaterialTheme.shapes.extraLarge,
        colors = CardDefaults.cardColors(
            containerColor = containerColor,
            contentColor = contentColor,
        ),
    ) {
        Box(Modifier.fillMaxWidth()) {
            FlowChart(entries)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(metrics.height)
                    .padding(horizontal = metrics.horizontalPadding, vertical = metrics.verticalPadding),
            ) {
                if (!compact) FlowTileHeader(kind, label)
                FittedAmount(
                    text = formattedTotal,
                    modifier = Modifier
                        .weight(1f)
                        .padding(vertical = metrics.amountPadding),
                )
                count?.let { FlowTileCount(it) }
            }
        }
    }
}

@Composable
private fun BoxScope.FlowChart(entries: List<Transaction>) {
    if (entries.isEmpty()) return
    SpendsChart(
        modifier = Modifier.matchParentSize(),
        spends = entries,
        markedTransaction = entries.last(),
        chartPadding = PaddingValues(vertical = 16.dp, horizontal = 24.dp),
        showBeforeMarked = 4,
        showAfterMarked = 1,
    )
}

@Composable
private fun FlowTileHeader(kind: FlowKind, label: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(
            imageVector = kind.icon,
            contentDescription = null,
            modifier = Modifier.size(18.dp),
        )
        Spacer(Modifier.width(8.dp))
        Text(
            text = label.uppercase(),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            style = MaterialTheme.typography.labelLarge.copy(
                fontWeight = FontWeight.Bold,
                letterSpacing = 0.8.sp,
            ),
        )
    }
}

@Composable
private fun FlowTileCount(count: String) {
    Text(
        text = count,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        style = MaterialTheme.typography.bodyMedium,
        color = LocalContentColor.current.copy(alpha = 0.8f),
    )
}

@Composable
private fun FittedAmount(
    text: String,
    modifier: Modifier = Modifier,
) {
    val measurer = rememberTextMeasurer()
    BoxWithConstraints(modifier.fillMaxWidth(), contentAlignment = Alignment.CenterStart) {
        val maxW = constraints.maxWidth
        val maxH = constraints.maxHeight
        val sizeSp = remember(text, maxW, maxH) {
            if (maxW == Constraints.Infinity || maxH == Constraints.Infinity) {
                MIN_AMOUNT_SP
            } else {
                fitAmount(maxW, maxH) { size ->
                    measurer.measure(text, amountStyle(size), maxLines = 1, softWrap = false).size
                }
            }
        }
        val style = remember(sizeSp) { amountStyle(sizeSp) }
        Text(
            text = text,
            maxLines = 1,
            softWrap = false,
            modifier = Modifier
                .fillMaxWidth()
                .basicMarquee(iterations = Int.MAX_VALUE)
                .censor(),
            style = style,
        )
    }
}

internal fun fitAmount(
    maxW: Int,
    maxH: Int,
    measure: (sizeSp: Int) -> IntSize,
): Int {
    fun fits(size: Int) = measure(size).let { it.width <= maxW && it.height <= maxH }
    if (!fits(MIN_AMOUNT_SP)) return MIN_AMOUNT_SP
    if (fits(MAX_AMOUNT_SP)) return MAX_AMOUNT_SP
    var lo = MIN_AMOUNT_SP
    var hi = MAX_AMOUNT_SP
    while (hi - lo > 1) {
        val mid = (lo + hi) / 2
        if (fits(mid)) lo = mid else hi = mid
    }
    return lo
}

@Preview(name = "IncomeExpenseCard", widthDp = 360)
@Composable
private fun PreviewIncomeExpenseCard() {
    val now = LocalDateTime.now()
    MinusTheme {
        Surface {
            IncomeExpenseCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(8.dp),
                currency = "MXN",
                transactions = listOf(
                    Transaction(amount = BigDecimal(-8000), date = now.minusDays(9), comment = "Freelance"),
                    Transaction(amount = BigDecimal(420), date = now.minusDays(7), comment = "Groceries"),
                    Transaction(amount = BigDecimal(-2500), date = now.minusDays(4), comment = "Refund"),
                    Transaction(amount = BigDecimal(199), date = now.minusDays(2), comment = "Spotify"),
                    Transaction(amount = BigDecimal(85), date = now, comment = "Coffee"),
                ),
            )
        }
    }
}
