package com.serranoie.app.minus.presentation.ui.theme.component.budget

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.style.BaselineShift
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.TextUnitType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.serranoie.app.minus.R
import com.serranoie.app.minus.domain.calculator.averageDailySpend
import com.serranoie.app.minus.domain.calculator.averageSpendDays
import com.serranoie.app.minus.domain.model.SupportedCurrency
import com.serranoie.app.minus.domain.model.Transaction
import com.serranoie.app.minus.presentation.ui.theme.MinusTheme
import com.serranoie.app.minus.presentation.ui.theme.component.StatCard
import com.serranoie.app.minus.presentation.util.combineColors
import com.serranoie.app.minus.presentation.util.font.format.numberFormat
import java.math.BigDecimal
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId
import java.util.Date

private fun Date.toLocalDate(): LocalDate = toInstant().atZone(ZoneId.systemDefault()).toLocalDate()

@Composable
fun AverageSpendCard(
    modifier: Modifier = Modifier,
    spends: List<Transaction>,
    startDate: Date? = null,
    finishDate: Date? = null,
    actualFinishDate: Date? = null,
    currency: String = "MXN",
) {
    val context = LocalContext.current

    val filteredSpends = remember(spends) {
        spends.filter { it.amount > BigDecimal.ZERO }
    }

    val days = remember(filteredSpends, startDate, finishDate, actualFinishDate) {
        if (startDate != null && finishDate != null) {
            val end = listOfNotNull(finishDate, actualFinishDate).min()
            averageSpendDays(startDate.toLocalDate(), end.toLocalDate())
        } else {
            val dates = filteredSpends.mapNotNull { it.date?.toLocalDate() }
            val minDate = dates.minOrNull()
            val maxDate = dates.maxOrNull()
            if (minDate != null && maxDate != null) {
                averageSpendDays(minDate, maxDate, today = maxDate)
            } else 1
        }
    }

    val averagePerDay = remember(filteredSpends, days) {
        averageDailySpend(filteredSpends.map { it.amount }, days)
    }

    val formattedAverage = if (averagePerDay != null) {
        numberFormat(context, averagePerDay, currency = currency)
    } else {
        null
    }
    val emptyLabel = stringResource(R.string.empty)
    val annotatedAverage = remember(formattedAverage, currency, emptyLabel) {
        if (formattedAverage != null) {
            val currencySymbol = SupportedCurrency.findByCode(currency)?.symbol ?: ""
            if (currencySymbol.length > 2 && formattedAverage.startsWith(currencySymbol)) {
                AnnotatedString.Builder().apply {
                    pushStyle(
                        SpanStyle(
                            fontSize = TextUnit(1f, TextUnitType.Em) * 0.5f,
                            baselineShift = BaselineShift(0f)
                        )
                    )
                    append(currencySymbol)
                    pop()
                    append(formattedAverage.removePrefix(currencySymbol))
                }.toAnnotatedString()
            } else {
                AnnotatedString(formattedAverage)
            }
        } else {
            AnnotatedString(emptyLabel)
        }
    }

    StatCard(
        modifier = modifier,
        value = formattedAverage ?: emptyLabel,
        valueFontStyle = MaterialTheme.typography.labelSmallEmphasized,
        valueAutoSize = TextAutoSize.StepBased(
            minFontSize = 12.sp,
            maxFontSize = MaterialTheme.typography.titleLargeEmphasized.fontSize,
        ),
        annotatedValue = annotatedAverage,
        colors = CardDefaults.cardColors(
            containerColor = combineColors(
                MaterialTheme.colorScheme.surface,
                MaterialTheme.colorScheme.surfaceVariant,
                t = 0.3f,
            ),
        ),
        label = stringResource(R.string.daily_average),
        contentPadding = PaddingValues(vertical = 8.dp, horizontal = 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    )
}


@Preview(
    device = "spec:width=500px,height=200px,dpi=440"
)
@Composable
private fun PreviewAverageSpendCard() {
    MinusTheme {
        AverageSpendCard(
            spends = listOf(
                Transaction(
                    amount = 100.toBigDecimal(),
                    date = LocalDateTime.now(),
                    comment = "Category",
                ),
            )
        )
    }
}
