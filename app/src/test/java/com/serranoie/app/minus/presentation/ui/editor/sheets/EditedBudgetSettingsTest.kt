package com.serranoie.app.minus.presentation.ui.editor.sheets

import com.google.common.truth.Truth.assertThat
import com.serranoie.app.minus.domain.model.BudgetPeriod
import com.serranoie.app.minus.domain.model.BudgetSettings
import com.serranoie.app.minus.domain.model.BudgetSplitMode
import com.serranoie.app.minus.domain.model.RemainingBudgetStrategy
import org.junit.Test
import java.math.BigDecimal
import java.time.LocalDate

class EditedBudgetSettingsTest {

    private fun edited(end: LocalDate?, open: Boolean) = editedBudgetSettings(
        base = BudgetSettings.DEFAULT,
        totalBudget = BigDecimal("900"),
        start = LocalDate.of(2099, 6, 1),
        end = end,
        currencyCode = "MXN",
        strategy = RemainingBudgetStrategy.ASK_ALWAYS,
        splitMode = BudgetSplitMode.STATIC,
        open = open,
    )

    @Test
    fun `a fixed period resolves its block from the length`() {
        val settings = edited(LocalDate.of(2099, 6, 14), open = false)

        assertThat(settings.period).isEqualTo(BudgetPeriod.BIWEEKLY)
        assertThat(settings.daysInPeriod).isEqualTo(14)
        assertThat(settings.splitMode).isEqualTo(BudgetSplitMode.STATIC)
    }

    @Test
    fun `an open period without horizon is saved with no end and dynamic split`() {
        val settings = edited(null, open = true)

        assertThat(settings.period).isEqualTo(BudgetPeriod.OPEN)
        assertThat(settings.endDate).isNull()
        assertThat(settings.daysInPeriod).isEqualTo(1)
        assertThat(settings.splitMode).isEqualTo(BudgetSplitMode.DYNAMIC)
    }

    @Test
    fun `an open period keeps its horizon`() {
        val settings = edited(LocalDate.of(2099, 6, 20), open = true)

        assertThat(settings.period).isEqualTo(BudgetPeriod.OPEN)
        assertThat(settings.endDate).isEqualTo(LocalDate.of(2099, 6, 20))
        assertThat(settings.daysInPeriod).isEqualTo(1)
        assertThat(settings.getDaysForPeriod()).isEqualTo(20)
    }
}
