package com.serranoie.app.minus.presentation.ui.theme.component.budget

import android.content.Context
import android.content.res.Configuration
import android.util.Log
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.basicMarquee
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.SwapVert
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.BaselineShift
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.serranoie.app.minus.R
import com.serranoie.app.minus.domain.model.SupportedCurrency
import com.serranoie.app.minus.domain.model.SymbolPosition
import com.serranoie.app.minus.presentation.ui.theme.MinusTheme
import com.serranoie.app.minus.presentation.ui.theme.bodySmallCondensed
import com.serranoie.app.minus.presentation.ui.theme.labelMediumCondensed
import com.serranoie.app.minus.presentation.ui.theme.titleSmallCondensed
import com.serranoie.app.minus.presentation.util.censor
import com.serranoie.app.minus.presentation.util.combineColors
import com.serranoie.app.minus.presentation.util.harmonizeWithColor
import com.serranoie.app.minus.presentation.util.font.format.numberFormat
import com.serranoie.app.minus.presentation.util.toPaletteWithTheme
import java.math.BigDecimal
import java.math.RoundingMode
import java.text.NumberFormat
import java.util.Locale

private val GoodColor = Color(0xFF81C784)
private val NotGoodColor = Color(0xFFFFB74D)
private val BadColor = Color(0xFFE57373)

private fun DrawScope.drawWavyPattern(
    color: Color,
    percent: Float,
    shift: Float,
    periodPx: Float = 60f,
    amplitudePx: Float = 8f,
) {
    if (size.height <= 0f || size.width <= 0f) {
        Log.w("drawWavyPattern", "skipping draw: invalid size $size")
        return
    }

    val clampedPercent = percent.coerceIn(0f, 1f)
    val edgeX = size.width * clampedPercent
    val height = size.height

    if (clampedPercent <= 0f) return

    if (clampedPercent >= 1f || edgeX >= size.width) {
        drawRect(color = color, size = size)
        return
    }

    val halfPeriod = periodPx / 2

    val wavyPath = Path().apply {
        moveTo(x = 0f, y = 0f)
        lineTo(x = edgeX, y = 0f)

        val phaseOffset = shift * halfPeriod
        val wavesNeeded = kotlin.math.ceil(height / halfPeriod + 2).toInt()

        for (i in 0 until wavesNeeded) {
            val baseY = i * halfPeriod - phaseOffset
            if (baseY > height + halfPeriod) break
            if (baseY < -halfPeriod) continue

            val direction = if (i % 2 == 0) 1 else -1
            val waveX = edgeX + amplitudePx * direction

            val startY = (baseY).coerceAtLeast(0f)
            val endY = (baseY + halfPeriod).coerceAtMost(height)

            if (startY < height && endY > startY) {
                val midY = (startY + endY) / 2
                quadraticTo(
                    x1 = waveX,
                    y1 = midY,
                    x2 = edgeX,
                    y2 = endY
                )
            }
        }

        lineTo(x = 0f, y = height)
        close()
    }

    drawPath(path = wavyPath, color = color)
}

internal fun spendBudgetCardAmount(budget: BigDecimal, spend: BigDecimal, showAvailable: Boolean): BigDecimal =
    if (showAvailable) budget - spend else spend

@Composable
private fun rememberAmountText(amount: BigDecimal, currency: String): AnnotatedString {
    val context: Context = LocalContext.current
    val valueFontSize = MaterialTheme.typography.titleLargeEmphasized.fontSize
    val symbolStyle = MaterialTheme.typography.titleSmallCondensed.toSpanStyle()
    val formattedAmountValue = numberFormat(context, amount, currency)
    return remember(formattedAmountValue, currency, valueFontSize, symbolStyle) {
        val currencySymbol = SupportedCurrency.findByCode(currency)?.symbol ?: ""
        val isSymbolAtEnd = SupportedCurrency.findByCode(currency)?.symbolPosition == SymbolPosition.END
        val trimmedSymbol = currencySymbol.trim()
        if (currencySymbol.length > 2) {
            if (isSymbolAtEnd) {
                val amountText = formattedAmountValue.removeSuffix(trimmedSymbol).removeSuffix(currencySymbol).trim()
                AnnotatedString.Builder().apply {
                    pushStyle(SpanStyle(fontSize = valueFontSize, fontWeight = FontWeight.Light))
                    append(amountText)
                    pop()
                    pushStyle(
                        symbolStyle.copy(
                            fontSize = valueFontSize * 0.65f,
                            fontWeight = FontWeight.Bold,
                            baselineShift = BaselineShift(0f)
                        )
                    )
                    append(" $trimmedSymbol")
                    pop()
                }.toAnnotatedString()
            } else if (formattedAmountValue.startsWith(currencySymbol)) {
                val amountText = formattedAmountValue.removePrefix(currencySymbol).trim()
                AnnotatedString.Builder().apply {
                    pushStyle(
                        symbolStyle.copy(
                            fontSize = valueFontSize * 0.65f,
                            fontWeight = FontWeight.Bold,
                            baselineShift = BaselineShift(0f)
                        )
                    )
                    append(currencySymbol)
                    pop()
                    pushStyle(SpanStyle(fontSize = valueFontSize, fontWeight = FontWeight.Light))
                    append(amountText)
                    pop()
                }.toAnnotatedString()
            } else {
                AnnotatedString(formattedAmountValue)
            }
        } else {
            AnnotatedString(formattedAmountValue)
        }
    }
}

@Composable
fun SpendBudgetCard(
    modifier: Modifier = Modifier,
    budget: BigDecimal,
    spend: BigDecimal,
    currency: String = "USD",
    initiallyShowAvailable: Boolean = false,
) {
    var showAvailable by rememberSaveable { mutableStateOf(initiallyShowAvailable) }
    val haptic = LocalHapticFeedback.current
    val toggleLabel = stringResource(R.string.spend_budget_card_toggle_action)

    val percentSpent = remember(budget, spend) {
        if (budget > BigDecimal.ZERO) {
            spend.divide(budget, 4, RoundingMode.HALF_UP)
        } else {
            BigDecimal.ZERO
        }
    }

    val percentRemaining = remember(percentSpent) {
        BigDecimal(1).minus(percentSpent).coerceAtLeast(BigDecimal.ZERO)
    }

    val percentFormatted = remember(percentRemaining) {
        val formatter = NumberFormat.getNumberInstance(Locale.getDefault())
        formatter.maximumFractionDigits = 0
        formatter.minimumFractionDigits = 0
        formatter.format(percentRemaining.multiply(BigDecimal(100)))
    }

    val primaryColor = MaterialTheme.colorScheme.primary
    val isDarkTheme = isSystemInDarkTheme()

    val combinedColor = remember(percentSpent) {
        combineColors(
            listOf(GoodColor, NotGoodColor, BadColor),
            percentSpent.coerceIn(BigDecimal.ZERO, BigDecimal.ONE).toFloat()
        )
    }

    val harmonizedColor = remember(combinedColor, primaryColor, isDarkTheme) {
        val harmonized = harmonizeWithColor(combinedColor, primaryColor)
        toPaletteWithTheme(harmonized, isDarkTheme)
    }

    val density = LocalDensity.current
    val periodPx = remember { with(density) { 42.dp.toPx() } }
    val amplitudePx = remember { with(density) { 6.dp.toPx() } }

    Card(
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.extraLarge,
        colors = CardDefaults.cardColors(
            containerColor = harmonizedColor.container,
            contentColor = harmonizedColor.onContainer,
        ),
    ) {
        val textColor = LocalContentColor.current

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .fillMaxHeight()
                .clickable(onClickLabel = toggleLabel) {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    showAvailable = !showAvailable
                }
                .drawBehind {
                    drawWavyPattern(
                        color = harmonizedColor.main,
                        percent = percentSpent.coerceIn(BigDecimal.ZERO, BigDecimal.ONE)
                            .toFloat(),
                        shift = 0f,
                        periodPx = periodPx,
                        amplitudePx = amplitudePx,
                    )
                }
        ) {
            Column(
                modifier = Modifier
                    .align(Alignment.CenterStart)
                    .fillMaxWidth()
                    .padding(vertical = 16.dp, horizontal = 24.dp),
            ) {
                val valueFontSize = MaterialTheme.typography.titleLargeEmphasized.fontSize
                AnimatedContent(
                    targetState = showAvailable,
                    transitionSpec = {
                        (slideInVertically { it / 2 } + fadeIn()) togetherWith
                            (slideOutVertically { -it / 2 } + fadeOut())
                    },
                    label = "spendBudgetCardAmount",
                ) { available ->
                    Column {
                        Text(
                            text = rememberAmountText(spendBudgetCardAmount(budget, spend, available), currency),
                            style = MaterialTheme.typography.displaySmallEmphasized,
                            fontSize = valueFontSize,
                            overflow = TextOverflow.Ellipsis,
                            softWrap = false,
                            modifier = Modifier.censor()
                        )

                        Text(
                            text = stringResource(
                                if (available) R.string.spend_budget_card_available_label
                                else R.string.spend_budget_card_spent_label
                            ),
                            style = MaterialTheme.typography.labelMediumCondensed,
                            color = textColor.copy(alpha = 0.6f),
                            overflow = TextOverflow.Ellipsis,
                            softWrap = false,
                            modifier = Modifier
                                .fillMaxWidth()
                                .basicMarquee(),
                            textAlign = TextAlign.Start,
                        )
                    }
                }

                Spacer(modifier = Modifier.height(6.dp))

                CompositionLocalProvider(
                    LocalContentColor provides textColor,
                ) {
                    Text(
                        text = stringResource(
                            R.string.spend_budget_card_available_percent_format,
                            percentFormatted
                        ),
                        style = MaterialTheme.typography.bodySmallCondensed.copy(fontWeight = FontWeight.Light),
                        modifier = Modifier.censor()
                    )
                }
            }

            Icon(
                imageVector = Icons.Rounded.SwapVert,
                contentDescription = null,
                tint = textColor.copy(alpha = 0.6f),
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(top = 14.dp, end = 16.dp)
                    .size(18.dp)
                    .rotate(45f),
            )
        }
    }
}

@Preview
@Preview(
    name = "SpendBudgetCard",
    uiMode = Configuration.UI_MODE_NIGHT_YES or Configuration.UI_MODE_TYPE_NORMAL
)
@Composable
private fun PreviewSpendBudgetCard() {
    MinusTheme {
        Column(modifier = Modifier.padding(16.dp)) {
            SpendBudgetCard(
                modifier = Modifier.height(IntrinsicSize.Min),
                spend = BigDecimal(3740),
                budget = BigDecimal(60000),
                currency = "INR"
            )

            Spacer(modifier = Modifier.height(16.dp))

            SpendBudgetCard(
                modifier = Modifier.height(IntrinsicSize.Min),
                spend = BigDecimal(30740),
                budget = BigDecimal(60000),
                currency = "EUR"
            )

            Spacer(modifier = Modifier.height(16.dp))

            SpendBudgetCard(
                modifier = Modifier.height(IntrinsicSize.Min),
                spend = BigDecimal(45740),
                budget = BigDecimal(60000),
                currency = "QAR"
            )

            Spacer(modifier = Modifier.height(16.dp))

            SpendBudgetCard(
                modifier = Modifier.height(IntrinsicSize.Min),
                spend = BigDecimal(58000),
                budget = BigDecimal(60000),
                currency = "MXN"
            )

            Spacer(modifier = Modifier.height(16.dp))

            SpendBudgetCard(
                modifier = Modifier.height(IntrinsicSize.Min),
                spend = BigDecimal.ZERO,
                budget = BigDecimal(60000),
                currency = "VND"
            )
        }
    }
}
