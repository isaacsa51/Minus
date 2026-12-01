package com.serranoie.app.minus.presentation.ui.onboarding

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.scaleIn
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Button
import androidx.compose.material3.DatePickerDefaults
import androidx.compose.material3.DateRangePicker
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberDateRangePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Devices
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.serranoie.app.minus.R
import com.serranoie.app.minus.domain.model.BudgetPeriod
import com.serranoie.app.minus.domain.time.CalendarSystem
import com.serranoie.app.minus.presentation.ui.editor.sheets.split.availablePeriodsFor
import com.serranoie.app.minus.presentation.ui.editor.sheets.split.staticBlockBudget
import com.serranoie.app.minus.presentation.ui.theme.MinusTheme
import com.serranoie.app.minus.presentation.ui.theme.component.date.JalaliDateRangePicker
import com.serranoie.app.minus.presentation.util.font.format.localizedFormatter
import java.math.BigDecimal
import java.time.LocalDate
import java.time.temporal.ChronoUnit
import java.util.Date

@Composable
@ReadOnlyComposable
fun BudgetPeriod.label(): String = when (this) {
    BudgetPeriod.DAILY -> stringResource(R.string.budget_period_daily)
    BudgetPeriod.WEEKLY -> stringResource(R.string.budget_period_weekly)
    BudgetPeriod.BIWEEKLY -> stringResource(R.string.budget_period_biweekly)
    BudgetPeriod.MONTHLY -> stringResource(R.string.budget_period_monthly)
    BudgetPeriod.OPEN -> stringResource(R.string.budget_period_open)
}

@Composable
@ReadOnlyComposable
fun BudgetPeriod.periodLabel(): String = when (this) {
    BudgetPeriod.DAILY -> stringResource(R.string.budget_period_label_today)
    BudgetPeriod.OPEN -> stringResource(R.string.budget_period_label_balance)
    BudgetPeriod.WEEKLY -> stringResource(R.string.budget_period_label_this_week)
    BudgetPeriod.BIWEEKLY -> stringResource(R.string.budget_period_label_this_biweek)
    BudgetPeriod.MONTHLY -> stringResource(R.string.budget_period_label_this_month)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FinishDateSelector(
    selectDate: Date? = null,
    totalBudget: BigDecimal = BigDecimal.ZERO,
    currencyCode: String = "USD",
    onBackPressed: () -> Unit,
    onApply: (startDate: LocalDate, endDate: LocalDate, period: BudgetPeriod) -> Unit,
) {
    val dateFormatter = remember { localizedFormatter("dd MMM") }

    val dateRangePickerState = rememberDateRangePickerState()
    val usePersianPicker = CalendarSystem.current() == CalendarSystem.PERSIAN
    var persianRange by remember { mutableStateOf<Pair<LocalDate?, LocalDate?>>(null to null) }

    val startDate: LocalDate? = if (usePersianPicker) {
        persianRange.first
    } else {
        remember(dateRangePickerState.selectedStartDateMillis) {
            dateRangePickerState.selectedStartDateMillis?.let { LocalDate.ofEpochDay(it / 86_400_000) }
        }
    }
    val endDate: LocalDate? = if (usePersianPicker) {
        persianRange.second
    } else {
        remember(dateRangePickerState.selectedEndDateMillis) {
            dateRangePickerState.selectedEndDateMillis?.let { LocalDate.ofEpochDay(it / 86_400_000) }
        }
    }
    val hasRange = startDate != null && endDate != null
    val totalDays = if (hasRange) ChronoUnit.DAYS.between(startDate, endDate).toInt() + 1 else 0
    val available = if (totalDays > 0) availablePeriodsFor(totalDays) else emptyList()

    var selectedPeriod by remember { mutableStateOf<BudgetPeriod?>(null) }

    LaunchedEffect(startDate, endDate, available) {
        if (selectedPeriod == null && available.isNotEmpty()) {
            selectedPeriod = available.first()
        } else if (selectedPeriod !in available) {
            selectedPeriod = available.firstOrNull()
        }
    }

    var pickerVisible by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        pickerVisible = true
    }

    Surface(
        modifier = Modifier
            .fillMaxSize()
            .systemBarsPadding(),
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconButton(onClick = onBackPressed) {
                    Icon(Icons.Default.Close, contentDescription = stringResource(R.string.close))
                }
                Spacer(Modifier.weight(1f))
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = stringResource(R.string.onboarding_finish_date_selector_title),
                        style = MaterialTheme.typography.titleSmallEmphasized,
                    )
                    if (totalDays > 0) {
                        Text(
                            text = stringResource(
                                R.string.onboarding_finish_date_selector_days_range,
                                totalDays,
                                startDate?.let(dateFormatter).orEmpty(),
                                endDate?.let(dateFormatter).orEmpty(),
                            ),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f),
                        )
                    }
                }
                Spacer(Modifier.weight(1f))
                Button(
                    onClick = {
                        if (selectedPeriod != null && startDate != null && endDate != null) {
                            onApply(startDate, endDate, selectedPeriod!!)
                        }
                    },
                    enabled = hasRange && selectedPeriod != null,
                ) {
                    Text(
                        stringResource(R.string.apply),
                        style = MaterialTheme.typography.labelMediumEmphasized
                    )
                }
            }

            AnimatedVisibility(
                visible = pickerVisible,
                enter = fadeIn(animationSpec = tween(300, delayMillis = 50)) +
                        scaleIn(initialScale = 0.95f, animationSpec = tween(300, delayMillis = 50)),
            ) {
                if (usePersianPicker) {
                    JalaliDateRangePicker(
                        startDate = startDate,
                        endDate = endDate,
                        onSelectionChange = { start, end -> persianRange = start to end },
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f),
                    )
                } else DateRangePicker(
                    state = dateRangePickerState,
                    colors = DatePickerDefaults.colors(
                        titleContentColor = MaterialTheme.colorScheme.onSurface,
                        headlineContentColor = MaterialTheme.colorScheme.onSurface,
                        containerColor = MaterialTheme.colorScheme.surface,
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    title = null,
                    headline = null,
                    showModeToggle = false,
                )
            }

            if (hasRange && available.isNotEmpty()) {
                HorizontalDivider()
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                ) {
                    Text(
                        text = stringResource(R.string.onboarding_finish_date_selector_budget_view_question),
                        style = MaterialTheme.typography.titleSmall,
                        modifier = Modifier.padding(bottom = 10.dp),
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        available.forEach { period ->
                            val preview = if (totalBudget > BigDecimal.ZERO) {
                                staticBlockBudget(
                                    totalBudget = totalBudget,
                                    totalDays = totalDays,
                                    daysRemaining = totalDays,
                                    period = period,
                                )
                            } else null
                        }
                    }
                }
            }
        }
    }
}

@Preview(
    showBackground = true,
    device = Devices.NEXUS_5X,
    widthDp = 412,
    heightDp = 860,
)
@Composable
private fun FinishDateSelectorPreview() {
    MinusTheme {
        Surface(
            modifier = Modifier.fillMaxSize(),
            color = MaterialTheme.colorScheme.background,
        ) {
            FinishDateSelector(
                totalBudget = BigDecimal("5000"),
                currencyCode = "USD",
                onBackPressed = {},
                onApply = { start, end, period ->
                    println("Apply: start=$start, end=$end, period=$period")
                },
            )
        }
    }
}
