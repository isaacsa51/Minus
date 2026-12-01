package com.serranoie.app.minus.presentation.ui.history

import com.google.common.truth.Truth.assertThat
import com.serranoie.app.minus.domain.model.Transaction
import com.serranoie.app.minus.domain.time.CalendarSystem
import org.junit.Test
import java.math.BigDecimal
import java.time.LocalDate

class OpenPeriodHistoryTest {

    private fun tx(
        id: Long,
        amount: String,
        date: LocalDate,
        isAdjustment: Boolean = false,
        pocketId: Long? = null,
    ) = Transaction(
        id = id,
        amount = BigDecimal(amount),
        date = date.atTime(12, 0),
        periodId = 1L,
        isAdjustment = isAdjustment,
        pocketId = pocketId,
    )

    @Test
    fun `open period keeps only the current month as current`() {
        val today = LocalDate.of(2026, 12, 3)
        val december = tx(1, "250", LocalDate.of(2026, 12, 1))
        val november = tx(2, "350", LocalDate.of(2026, 11, 30))
        val october = tx(3, "80", LocalDate.of(2026, 10, 2))

        val (current, past) = splitOpenPeriodByMonth(
            listOf(december, november, october),
            today,
            CalendarSystem.GREGORIAN,
        )

        assertThat(current).containsExactly(december)
        assertThat(past).containsExactly(november, october).inOrder()
    }

    @Test
    fun `persian months cut on their own first day`() {
        val today = LocalDate.of(2026, 9, 25)
        val mehr = tx(1, "10", LocalDate.of(2026, 9, 23))
        val shahrivar = tx(2, "20", LocalDate.of(2026, 9, 22))

        val (current, past) = splitOpenPeriodByMonth(listOf(mehr, shahrivar), today, CalendarSystem.PERSIAN)

        assertThat(current).containsExactly(mehr)
        assertThat(past).containsExactly(shahrivar)
    }

    @Test
    fun `month totals separate income from spending and skip adjustments`() {
        val totals = monthTotals(
            listOf(
                tx(1, "350", LocalDate.of(2026, 11, 30)),
                tx(2, "-1801.24", LocalDate.of(2026, 11, 30)),
                tx(3, "8258", LocalDate.of(2026, 11, 12)),
                tx(4, "500", LocalDate.of(2026, 11, 5), isAdjustment = true),
                tx(5, "80", LocalDate.of(2026, 10, 2)),
            ),
            CalendarSystem.GREGORIAN,
        )

        assertThat(totals.keys).containsExactly(LocalDate.of(2026, 11, 1), LocalDate.of(2026, 10, 1)).inOrder()
        assertThat(totals.getValue(LocalDate.of(2026, 11, 1)))
            .isEqualTo(MonthTotals(income = BigDecimal("1801.24"), spent = BigDecimal("8608")))
        assertThat(totals.getValue(LocalDate.of(2026, 10, 1)))
            .isEqualTo(MonthTotals(income = BigDecimal.ZERO, spent = BigDecimal("80")))
    }

    @Test
    fun `persian month totals use the persian month start as key`() {
        val totals = monthTotals(
            listOf(tx(1, "10", LocalDate.of(2026, 9, 23)), tx(2, "20", LocalDate.of(2026, 9, 22))),
            CalendarSystem.PERSIAN,
        )

        assertThat(totals.keys).containsExactly(LocalDate.of(2026, 9, 23), LocalDate.of(2026, 8, 23)).inOrder()
    }

    @Test
    fun `month totals ignore savings pocket moves like the card does`() {
        val totals = monthTotals(
            listOf(
                tx(1, "-2000", LocalDate.of(2026, 11, 3)),
                tx(2, "-700", LocalDate.of(2026, 11, 4), isAdjustment = true, pocketId = 9),
                tx(3, "400", LocalDate.of(2026, 11, 5), isAdjustment = true, pocketId = 9),
                tx(4, "150", LocalDate.of(2026, 11, 6)),
            ),
            CalendarSystem.GREGORIAN,
        )

        assertThat(totals.getValue(LocalDate.of(2026, 11, 1)))
            .isEqualTo(MonthTotals(income = BigDecimal("2000"), spent = BigDecimal("150")))
    }

    @Test
    fun `month totals expose net and the income share of the flow`() {
        val totals = MonthTotals(income = BigDecimal("300"), spent = BigDecimal("100"))

        assertThat(totals.net).isEqualTo(BigDecimal("200"))
        assertThat(totals.incomeShare).isEqualTo(0.75f)
        assertThat(MonthTotals(BigDecimal.ZERO, BigDecimal.ZERO).incomeShare).isEqualTo(0f)
    }

    @Test
    fun `open card counts from the current month start, or the period start when later`() {
        val today = LocalDate.of(2026, 12, 3)

        assertThat(openCardSince(LocalDate.of(2026, 10, 15), today, CalendarSystem.GREGORIAN))
            .isEqualTo(LocalDate.of(2026, 12, 1))
        assertThat(openCardSince(LocalDate.of(2026, 12, 2), today, CalendarSystem.GREGORIAN))
            .isEqualTo(LocalDate.of(2026, 12, 2))
    }
}
