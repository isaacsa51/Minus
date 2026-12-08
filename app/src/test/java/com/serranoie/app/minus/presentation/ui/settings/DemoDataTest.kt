package com.serranoie.app.minus.presentation.ui.settings

import com.google.common.truth.Truth.assertThat
import org.junit.Test
import java.time.LocalDate
import java.time.temporal.ChronoUnit

class DemoDataTest {

    private val today = LocalDate.of(2026, 12, 7)
    private val demo = demoData(today, "MXN")

    @Test
    fun `period is 18 days and started 4 days ago`() {
        val settings = demo.settings
        assertThat(settings.startDate).isEqualTo(today.minusDays(4))
        assertThat(ChronoUnit.DAYS.between(settings.startDate, settings.getPeriodEndDate()) + 1).isEqualTo(18)
        assertThat(settings.daysInPeriod).isEqualTo(18)
        assertThat(settings.totalBudget.signum()).isEqualTo(1)
        assertThat(settings.currencyCode).isEqualTo("MXN")
        assertThat(settings.creditCardCutoffDay).isNotNull()
    }

    @Test
    fun `logged expenses fall inside the elapsed part of the period`() {
        val logged = demo.transactions.filterNot { it.isRecurrent }
        assertThat(logged.size).isAtLeast(8)
        logged.forEach {
            val day = it.date!!.toLocalDate()
            assertThat(day).isAtLeast(demo.settings.startDate)
            assertThat(day).isAtMost(today)
        }
        assertThat(logged.map { it.comment }.toSet().size).isAtLeast(4)
        assertThat(logged.count { it.note.isNotBlank() }).isAtLeast(2)
        assertThat(logged.count { it.isCredit }).isAtLeast(2)
    }

    @Test
    fun `several recurring expenses are configured`() {
        val recurring = demo.transactions.filter { it.isRecurrent }
        assertThat(recurring.size).isAtLeast(3)
        recurring.forEach {
            assertThat(it.recurrentFrequency).isNotNull()
            assertThat(it.recurrentEndDate).isNotNull()
            assertThat(it.comment).isNotEmpty()
        }
    }
}
