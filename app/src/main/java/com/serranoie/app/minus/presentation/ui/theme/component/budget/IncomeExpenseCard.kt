package com.serranoie.app.minus.presentation.ui.theme.component.budget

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
import com.serranoie.app.minus.presentation.ui.theme.googleSansFlex
import com.serranoie.app.minus.presentation.util.censor
import androidx.compose.foundation.layout.height
import com.serranoie.app.minus.presentation.ui.history.MonthTotals
import androidx.compose.ui.Alignment
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import com.serranoie.app.minus.presentation.ui.theme.labelLargeCondensed
import androidx.compose.foundation.basicMarquee
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.LineHeightStyle
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.IntSize
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.unit.lerp
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.layout.layout
import kotlin.math.roundToInt
import androidx.compose.animation.core.Animatable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.unit.em
import com.serranoie.app.minus.domain.model.SupportedCurrency
import java.math.BigDecimal
import java.math.RoundingMode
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
    collapse: Float = 0f,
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
            collapse = collapse,
            modifier = Modifier.weight(1f),
        )
        FlowTotalTile(
            kind = FlowKind.EXPENSES,
            total = split.totalExpenses.negate(),
            currency = currency,
            entries = split.expenses,
            collapse = collapse,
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

private enum class FlowKind(val label: Int) {
    INCOME(R.string.income_expense_income_label),
    EXPENSES(R.string.income_expense_expenses_label),
    NET(R.string.income_expense_net_label),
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

private const val LABEL_ALPHA = 0.65f
private val FULL_CORNER = 28.dp
private val COMPACT_CORNER = 16.dp

private class TileMetrics(
    val amountHeight: Dp,
    val horizontalPadding: Dp,
    val verticalPadding: Dp,
    val amountPadding: Dp,
)

private val CompactTile = TileMetrics(amountHeight = 40.dp, horizontalPadding = 12.dp, verticalPadding = 4.dp, amountPadding = 0.dp)

private val FullTile = TileMetrics(amountHeight = 64.dp, horizontalPadding = 14.dp, verticalPadding = 10.dp, amountPadding = 2.dp)

private fun signedPrefix(total: BigDecimal): String = when (total.signum()) {
    1 -> "+"
    -1 -> "−"
    else -> ""
}

private fun flowTint(kind: FlowKind): Color = if (kind == FlowKind.EXPENSES) colorMax else colorMin

@Composable
private fun flowColors(kind: FlowKind): Pair<Color, Color> {
    if (kind == FlowKind.NET) {
        return MaterialTheme.colorScheme.primaryContainer to MaterialTheme.colorScheme.onPrimaryContainer
    }
    val palette = toPalette(harmonize(flowTint(kind)))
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
    collapse: Float = 0f,
) {
    val context = LocalContext.current
    val (containerColor, contentColor) = flowColors(kind)
    val format = { value: BigDecimal -> signedPrefix(value) + numberFormat(context, value.abs(), currency = currency) }
    val formattedTotal = format(total)
    val symbol = remember(currency) { SupportedCurrency.findByCode(currency)?.symbol?.trim() }
    val animation = animatedAmount(total)
    val fitTexts = remember(animation.from, animation.to, symbol) {
        listOf(flowAmountText(format(animation.from), symbol), flowAmountText(format(animation.to), symbol))
    }
    val label = stringResource(kind.label)
    val count = if (compact) null else pluralStringResource(R.plurals.income_expense_transaction_count, entries.size, entries.size)
    val squash = if (compact) 1f else collapse.coerceIn(0f, 1f)

    Card(
        modifier = modifier
            .clearAndSetSemantics { contentDescription = listOfNotNull(label, formattedTotal, count).joinToString(", ") },
        shape = RoundedCornerShape(lerp(FULL_CORNER, COMPACT_CORNER, squash)),
        colors = CardDefaults.cardColors(
            containerColor = containerColor,
            contentColor = contentColor,
        ),
    ) {
        Box(Modifier.fillMaxWidth()) {
            if (squash < 1f) FlowChart(entries, flowTint(kind), alpha = 1f - squash)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(
                        horizontal = lerp(FullTile.horizontalPadding, CompactTile.horizontalPadding, squash),
                        vertical = lerp(FullTile.verticalPadding, CompactTile.verticalPadding, squash),
                    ),
            ) {
                FittedAmount(
                    text = flowAmountText(format(animation.shown), symbol),
                    fitTexts = fitTexts,
                    modifier = Modifier
                        .padding(vertical = lerp(FullTile.amountPadding, CompactTile.amountPadding, squash))
                        .height(lerp(FullTile.amountHeight, CompactTile.amountHeight, squash)),
                )
                if (squash < 1f) FlowTileLabel(label, squash)
            }
        }
    }
}

@Composable
private fun BoxScope.FlowChart(entries: List<Transaction>, tint: Color, alpha: Float) {
    if (entries.isEmpty()) return
    SpendsChart(
        modifier = Modifier
            .matchParentSize()
            .graphicsLayer { this.alpha = alpha },
        spends = entries,
        markedTransaction = entries.last(),
        chartPadding = PaddingValues(vertical = 16.dp, horizontal = 24.dp),
        showBeforeMarked = 4,
        showAfterMarked = 1,
        tint = tint,
    )
}

@Composable
private fun FlowTileLabel(label: String, squash: Float) {
    Text(
        text = label,
        modifier = Modifier
            .clipToBounds()
            .layout { measurable, constraints ->
                val placeable = measurable.measure(constraints)
                layout(placeable.width, (placeable.height * (1f - squash)).roundToInt()) { placeable.place(0, 0) }
            }
            .graphicsLayer { alpha = LABEL_ALPHA * (1f - squash * 2f).coerceAtLeast(0f) },
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        style = MaterialTheme.typography.labelLargeCondensed.copy(
            fontWeight = FontWeight.Bold,
            letterSpacing = 0.8.sp,
        ),
    )
}

@Composable
private fun FittedAmount(
    text: AnnotatedString,
    fitTexts: List<AnnotatedString>,
    modifier: Modifier = Modifier,
) {
    val measurer = rememberTextMeasurer()
    BoxWithConstraints(modifier.fillMaxWidth(), contentAlignment = Alignment.CenterStart) {
        val maxW = constraints.maxWidth
        val maxH = constraints.maxHeight
        val sizeSp = remember(fitTexts, maxW, maxH) {
            if (maxW == Constraints.Infinity || maxH == Constraints.Infinity) {
                MIN_AMOUNT_SP
            } else {
                fitTexts.minOf { fitText ->
                    fitAmount(maxW, maxH) { size ->
                        measurer.measure(fitText, amountStyle(size), maxLines = 1, softWrap = false).size
                    }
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

private class AmountAnimation(val from: BigDecimal, val to: BigDecimal, val shown: BigDecimal)

@Composable
private fun animatedAmount(target: BigDecimal): AmountAnimation {
    var from by remember { mutableStateOf(target) }
    var to by remember { mutableStateOf(target) }
    val progress = remember { Animatable(1f) }
    val spec = MaterialTheme.motionScheme.slowEffectsSpec<Float>()
    LaunchedEffect(target) {
        if (target.compareTo(to) == 0) return@LaunchedEffect
        from = interpolateAmount(from, to, progress.value)
        to = target
        progress.snapTo(0f)
        progress.animateTo(1f, spec)
    }
    return AmountAnimation(from, to, interpolateAmount(from, to, progress.value))
}

internal fun interpolateAmount(from: BigDecimal, to: BigDecimal, fraction: Float): BigDecimal {
    if (fraction >= 1f) return to
    val scale = maxOf(from.scale(), to.scale(), 0)
    return from.add(to.subtract(from).multiply(BigDecimal(fraction.toDouble())))
        .setScale(scale, RoundingMode.HALF_UP)
}

private const val CURRENCY_CODE_MIN_LENGTH = 3
private val CURRENCY_CODE_SIZE = 0.65.em

internal fun flowAmountText(text: String, symbol: String?): AnnotatedString = buildAnnotatedString {
    append(text)
    if (symbol == null || symbol.length < CURRENCY_CODE_MIN_LENGTH) return@buildAnnotatedString
    val start = text.indexOf(symbol)
    if (start >= 0) addStyle(SpanStyle(fontSize = CURRENCY_CODE_SIZE), start, start + symbol.length)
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

@Preview
@Composable
private fun PreviewIncomeExpenseCardLarge() {
    val now = LocalDateTime.now()
    MinusTheme {
        Surface {
            IncomeExpenseCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(8.dp),
                currency = "MAD",
                transactions = listOf(
                    Transaction(amount = BigDecimal(-800000), date = now.minusDays(9), comment = "Freelance"),
                    Transaction(amount = BigDecimal(4200), date = now.minusDays(7), comment = "Groceries"),
                    Transaction(amount = BigDecimal(-250000), date = now.minusDays(4), comment = "Refund"),
                    Transaction(amount = BigDecimal(2612), date = now.minusDays(2), comment = "Spotify"),
                    Transaction(amount = BigDecimal(120), date = now, comment = "Coffee"),
                ),
            )
        }
    }
}
