package com.serranoie.app.minus.presentation.ui.theme.component.date

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.serranoie.app.minus.presentation.ui.history.MonthTotals
import com.serranoie.app.minus.presentation.ui.theme.component.WavyDivider
import com.serranoie.app.minus.presentation.ui.theme.component.budget.MonthFlowTiles
import com.serranoie.app.minus.presentation.util.font.format.prettyMonth
import java.time.LocalDate

@Composable
fun HistoryMonthDivider(
    monthStart: LocalDate,
    totals: MonthTotals,
    currency: String,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(top = 16.dp, bottom = 8.dp),
    ) {
        WavyDivider(text = prettyMonth(monthStart), horizontalPadding = 0.dp)
        MonthFlowTiles(
            totals = totals,
            currency = currency,
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 8.dp),
        )
    }
}
