package com.serranoie.app.minus.domain.model

import com.google.common.truth.Truth.assertThat
import org.junit.Test
import java.math.BigDecimal
import java.time.LocalDate

class OpenPeriodSettingsTest {

    private fun open(start: LocalDate, end: LocalDate?) = BudgetSettings(
        totalBudget = BigDecimal("1000"),
        period = BudgetPeriod.OPEN,
        startDate = start,
        endDate = end,
    )

    @Test
    fun `open period without horizon ends today`() {
        val settings = open(LocalDate.of(2099, 6, 1), null)

        assertThat(settings.getDaysForPeriod()).isEqualTo(1)
        assertThat(settings.getPeriodEndDate(LocalDate.of(2099, 6, 20))).isEqualTo(LocalDate.of(2099, 6, 20))
    }

    @Test
    fun `open period past its horizon ends today and a future horizon is kept`() {
        val settings = open(LocalDate.of(2099, 6, 1), LocalDate.of(2099, 6, 10))

        assertThat(settings.getPeriodEndDate(LocalDate.of(2099, 6, 20))).isEqualTo(LocalDate.of(2099, 6, 20))
        assertThat(settings.getPeriodEndDate(LocalDate.of(2099, 6, 5))).isEqualTo(LocalDate.of(2099, 6, 10))
    }

    @Test
    fun `rolling an open period without horizon pins it to today`() {
        val rolled = open(LocalDate.of(2099, 6, 1), null).rollOpenHorizon(LocalDate.of(2099, 6, 20))

        assertThat(rolled.endDate).isEqualTo(LocalDate.of(2099, 6, 20))
    }

    @Test
    fun `whole balance shows as its own view period, a live horizon splits daily`() {
        val today = LocalDate.of(2099, 6, 20)

        assertThat(open(LocalDate.of(2099, 6, 1), null).viewPeriod(today)).isEqualTo(BudgetPeriod.OPEN)
        assertThat(open(LocalDate.of(2099, 6, 1), today).viewPeriod(today)).isEqualTo(BudgetPeriod.OPEN)
        assertThat(open(LocalDate.of(2099, 6, 1), LocalDate.of(2099, 6, 10)).viewPeriod(today)).isEqualTo(BudgetPeriod.OPEN)
        assertThat(open(LocalDate.of(2099, 6, 1), LocalDate.of(2099, 6, 30)).viewPeriod(today)).isEqualTo(BudgetPeriod.DAILY)
        assertThat(open(LocalDate.of(2099, 6, 1), null).copy(period = BudgetPeriod.MONTHLY).viewPeriod(today))
            .isEqualTo(BudgetPeriod.MONTHLY)
    }

    @Test
    fun `open period days span start to horizon`() {
        val settings = open(LocalDate.of(2099, 6, 1), LocalDate.of(2099, 6, 10))

        assertThat(settings.getDaysForPeriod()).isEqualTo(10)
    }

    @Test
    fun `expired open horizon rolls to today`() {
        val settings = open(LocalDate.of(2099, 6, 1), LocalDate.of(2099, 6, 10))

        val rolled = settings.rollOpenHorizon(LocalDate.of(2099, 6, 15))

        assertThat(rolled.endDate).isEqualTo(LocalDate.of(2099, 6, 15))
        assertThat(rolled.startDate).isEqualTo(LocalDate.of(2099, 6, 1))
    }

    @Test
    fun `future open horizon is kept`() {
        val settings = open(LocalDate.of(2099, 6, 1), LocalDate.of(2099, 6, 10))

        assertThat(settings.rollOpenHorizon(LocalDate.of(2099, 6, 5))).isEqualTo(settings)
    }

    @Test
    fun `open period never ends while a fixed one does`() {
        val open = open(LocalDate.of(2099, 6, 1), LocalDate.of(2099, 6, 10))
        val afterHorizon = LocalDate.of(2099, 7, 1)

        assertThat(open.hasEnded(afterHorizon)).isFalse()
        assertThat(open.copy(period = BudgetPeriod.MONTHLY).hasEnded(afterHorizon)).isTrue()
        assertThat(open.copy(period = BudgetPeriod.MONTHLY).hasEnded(LocalDate.of(2099, 6, 10))).isFalse()
    }

    @Test
    fun `fixed periods never roll`() {
        val settings = open(LocalDate.of(2099, 6, 1), LocalDate.of(2099, 6, 10))
            .copy(period = BudgetPeriod.MONTHLY)

        assertThat(settings.rollOpenHorizon(LocalDate.of(2099, 7, 1))).isEqualTo(settings)
    }

    @Test
    fun `open period counts as configured without an end date, a fixed one does not`() {
        assertThat(open(LocalDate.of(2099, 6, 1), null).isConfigured).isTrue()
        assertThat(open(LocalDate.of(2099, 6, 1), null).copy(period = BudgetPeriod.MONTHLY).isConfigured).isFalse()
        assertThat(open(LocalDate.of(2099, 6, 1), LocalDate.of(2099, 6, 30)).copy(period = BudgetPeriod.MONTHLY).isConfigured)
            .isTrue()
    }

    @Test
    fun `open period ignores a split persisted from a fixed period`() {
        val today = LocalDate.of(2099, 6, 20)
        val noHorizon = open(LocalDate.of(2099, 6, 1), null)
        val liveHorizon = open(LocalDate.of(2099, 6, 1), LocalDate.of(2099, 6, 30))

        assertThat(noHorizon.resolveViewPeriod(BudgetPeriod.DAILY, today)).isEqualTo(BudgetPeriod.OPEN)
        assertThat(noHorizon.resolveViewPeriod(BudgetPeriod.MONTHLY, today)).isEqualTo(BudgetPeriod.OPEN)
        assertThat(liveHorizon.resolveViewPeriod(BudgetPeriod.WEEKLY, today)).isEqualTo(BudgetPeriod.DAILY)
    }

    @Test
    fun `fixed period keeps the selected split and falls back to its own`() {
        val today = LocalDate.of(2099, 6, 20)
        val monthly = open(LocalDate.of(2099, 6, 1), LocalDate.of(2099, 6, 30)).copy(period = BudgetPeriod.MONTHLY)
        val none: BudgetSettings? = null

        assertThat(monthly.resolveViewPeriod(BudgetPeriod.WEEKLY, today)).isEqualTo(BudgetPeriod.WEEKLY)
        assertThat(monthly.resolveViewPeriod(null, today)).isEqualTo(BudgetPeriod.MONTHLY)
        assertThat(none.resolveViewPeriod(null, today)).isEqualTo(BudgetPeriod.DAILY)
    }

    @Test
    fun `archived open period keeps its stored end instead of stretching to today`() {
        val archived = open(LocalDate.of(2099, 6, 1), LocalDate.of(2099, 6, 10)).copy(isArchived = true)
        val today = LocalDate.of(2099, 6, 20)

        assertThat(archived.getPeriodEndDate(today)).isEqualTo(LocalDate.of(2099, 6, 10))
        assertThat(archived.hasEnded(today)).isTrue()
    }

    @Test
    fun `archive boundary is the stored end date, falling back to the computed end`() {
        val finishedLongAgo = open(LocalDate.of(2020, 6, 1), LocalDate.of(2020, 6, 19))
        val fixed = BudgetSettings(
            totalBudget = BigDecimal("1000"),
            period = BudgetPeriod.WEEKLY,
            startDate = LocalDate.of(2099, 6, 1),
        )

        assertThat(finishedLongAgo.archiveEndDate).isEqualTo(LocalDate.of(2020, 6, 19))
        assertThat(fixed.archiveEndDate).isEqualTo(LocalDate.of(2099, 6, 7))
    }

    @Test
    fun `open periods always split dynamically, fixed periods keep the saved split`() {
        val open = open(LocalDate.of(2099, 6, 1), LocalDate.of(2099, 6, 10)).copy(splitMode = BudgetSplitMode.STATIC)
        val fixed = BudgetSettings(
            totalBudget = BigDecimal("1000"),
            period = BudgetPeriod.MONTHLY,
            startDate = LocalDate.of(2099, 6, 1),
            splitMode = BudgetSplitMode.STATIC,
        )

        assertThat(open.effectiveSplitMode).isEqualTo(BudgetSplitMode.DYNAMIC)
        assertThat(fixed.effectiveSplitMode).isEqualTo(BudgetSplitMode.STATIC)
    }
}
