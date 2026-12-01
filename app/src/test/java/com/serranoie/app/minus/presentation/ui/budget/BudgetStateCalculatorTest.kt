package com.serranoie.app.minus.presentation.ui.budget

import com.google.common.truth.Truth.assertThat
import com.serranoie.app.minus.domain.model.BudgetPeriod
import com.serranoie.app.minus.domain.model.BudgetSettings
import com.serranoie.app.minus.domain.model.BudgetSplitMode
import com.serranoie.app.minus.domain.model.LeftoverChoice
import com.serranoie.app.minus.domain.model.PaidRecurrentOccurrence
import com.serranoie.app.minus.domain.model.RecurrentFrequency
import com.serranoie.app.minus.domain.model.Transaction
import com.serranoie.app.minus.presentation.ui.history.getRecurringChargesInPeriod
import com.serranoie.app.minus.presentation.ui.editor.sheets.split.carryOverRemaining
import org.junit.Test
import java.math.BigDecimal
import java.time.LocalDate

class BudgetStateCalculatorTest {

    private val calculator = BudgetStateCalculator()

    private fun settings(
        totalBudget: BigDecimal,
        start: LocalDate,
        end: LocalDate?,
        splitMode: BudgetSplitMode = BudgetSplitMode.STATIC,
        carryForward: Boolean = false,
        rolloverLimit: BigDecimal? = null,
    ): BudgetSettings = BudgetSettings(
        totalBudget = totalBudget,
        period = BudgetPeriod.DAILY,
        startDate = start,
        endDate = end,
        currencyCode = "USD",
        daysInPeriod = 1,
        rollOverEnabled = carryForward,
        rollOverLimit = rolloverLimit,
        rollOverCarryForward = carryForward,
        splitMode = splitMode,
    )

    @Test
    fun `static split - daily budget is totalBudget divided by period days`() {
        val result = calculator.calculateBudgetState(
            settings = settings(
                totalBudget = BigDecimal("1000"),
                start = LocalDate.of(2026, 7, 1),
                end = LocalDate.of(2026, 7, 10),
                splitMode = BudgetSplitMode.STATIC,
            ),
            transactions = emptyList(),
            currentDate = LocalDate.of(2026, 7, 1),
        )
        assertThat(result.dailyBudget).isEqualTo(BigDecimal("100.00"))
    }

    @Test
    fun `static split - daily budget ignores how much was spent and how many days are left`() {
        val baseSettings = settings(
            totalBudget = BigDecimal("2000"),
            start = LocalDate.of(2026, 7, 1),
            end = LocalDate.of(2026, 7, 20),
            splitMode = BudgetSplitMode.STATIC,
        )
        val early = calculator.calculateBudgetState(
            settings = baseSettings,
            transactions = emptyList(),
            currentDate = LocalDate.of(2026, 7, 1),
        )
        val later = calculator.calculateBudgetState(
            settings = baseSettings,
            transactions = listOf(
                transaction(amount = BigDecimal("1500"), date = LocalDate.of(2026, 7, 5)),
            ),
            currentDate = LocalDate.of(2026, 7, 10),
        )
        assertThat(early.dailyBudget).isEqualTo(BigDecimal("100.00"))
        assertThat(later.dailyBudget).isEqualTo(BigDecimal("100.00"))
    }

    @Test
    fun `dynamic split - daily budget is remaining divided by days remaining`() {
        val result = calculator.calculateBudgetState(
            settings = settings(
                totalBudget = BigDecimal("2000"),
                start = LocalDate.of(2026, 7, 1),
                end = LocalDate.of(2026, 7, 20),
                splitMode = BudgetSplitMode.DYNAMIC,
            ),
            transactions = listOf(
                transaction(amount = BigDecimal("500"), date = LocalDate.of(2026, 7, 2)),
            ),
            currentDate = LocalDate.of(2026, 7, 16),
        )
        assertThat(result.dailyBudget).isEqualTo(BigDecimal("300.00"))
    }

    @Test
    fun `dynamic split - daily budget goes up when the day rolls over and nothing is spent`() {
        val totalBudget = BigDecimal("16773.63")
        val totalSpent = BigDecimal("2204.50")
        val start = LocalDate.of(2026, 7, 7)
        val end = LocalDate.of(2026, 7, 31)

        val day1 = calculator.calculateBudgetState(
            settings = settings(
                totalBudget = totalBudget,
                start = start,
                end = end,
                splitMode = BudgetSplitMode.DYNAMIC,
            ),
            transactions = listOf(
                transaction(amount = totalSpent, date = LocalDate.of(2026, 7, 7)),
            ),
            currentDate = LocalDate.of(2026, 7, 10),
        )
        assertThat(day1.dailyBudget).isEqualTo(BigDecimal("662.23"))

        val day2 = calculator.calculateBudgetState(
            settings = settings(
                totalBudget = totalBudget,
                start = start,
                end = end,
                splitMode = BudgetSplitMode.DYNAMIC,
            ),
            transactions = listOf(
                transaction(amount = totalSpent, date = LocalDate.of(2026, 7, 7)),
            ),
            currentDate = LocalDate.of(2026, 7, 11),
        )
        assertThat(day2.dailyBudget).isEqualTo(BigDecimal("693.77"))

        assertThat(day2.dailyBudget).isGreaterThan(day1.dailyBudget)
    }

    @Test
    fun `dynamic split - daily budget is zero when no days remain`() {
        val result = calculator.calculateBudgetState(
            settings = settings(
                totalBudget = BigDecimal("1000"),
                start = LocalDate.of(2026, 7, 1),
                end = LocalDate.of(2026, 7, 10),
                splitMode = BudgetSplitMode.DYNAMIC,
            ),
            transactions = emptyList(),
            currentDate = LocalDate.of(2026, 7, 15),
        )
        assertThat(result.dailyBudget).isEqualTo(BigDecimal.ZERO)
    }

    @Test
    fun `dynamic split - daily budget is zero when the remaining balance is non-positive`() {
        val result = calculator.calculateBudgetState(
            settings = settings(
                totalBudget = BigDecimal("1000"),
                start = LocalDate.of(2026, 7, 1),
                end = LocalDate.of(2026, 7, 10),
                splitMode = BudgetSplitMode.DYNAMIC,
            ),
            transactions = listOf(
                transaction(amount = BigDecimal("1500"), date = LocalDate.of(2026, 7, 2)),
            ),
            currentDate = LocalDate.of(2026, 7, 3),
        )
        assertThat(result.dailyBudget).isEqualTo(BigDecimal.ZERO)
    }

    @Test
    fun `static and dynamic produce different daily budgets for the same data`() {
        val s = settings(
            totalBudget = BigDecimal("2000"),
            start = LocalDate.of(2026, 7, 1),
            end = LocalDate.of(2026, 7, 20),
        )
        val txs = listOf(
            transaction(amount = BigDecimal("500"), date = LocalDate.of(2026, 7, 2)),
        )
        val today = LocalDate.of(2026, 7, 10)

        val static = calculator.calculateBudgetState(
            settings = s.copy(splitMode = BudgetSplitMode.STATIC),
            transactions = txs,
            currentDate = today,
        )
        val dynamic = calculator.calculateBudgetState(
            settings = s.copy(splitMode = BudgetSplitMode.DYNAMIC),
            transactions = txs,
            currentDate = today,
        )
        assertThat(static.dailyBudget).isEqualTo(BigDecimal("100.00"))
        assertThat(dynamic.dailyBudget).isEqualTo(BigDecimal("136.36"))
        assertThat(static.dailyBudget).isNotEqualTo(dynamic.dailyBudget)
    }

    private fun transaction(amount: BigDecimal, date: LocalDate): Transaction = Transaction(
        id = 1L,
        amount = amount,
        date = date.atTime(12, 0),
        periodId = 1L,
    )

    @Test
    fun `marking a recurring occurrence paid on its due date does not double-count todays spend`() {
        val today = LocalDate.of(2026, 3, 15)
        val recurringTemplate = Transaction(
            id = 1L,
            amount = BigDecimal("15.00"),
            comment = "Netflix",
            date = LocalDate.of(2026, 2, 15).atStartOfDay(),
            periodId = 5L,
            isRecurrent = true,
            recurrentFrequency = RecurrentFrequency.MONTHLY,
            subscriptionDay = 15,
        )
        val materializedFromMarkAsPaid = Transaction(
            id = 2L,
            amount = BigDecimal("15.00"),
            comment = "Netflix",
            date = today.atStartOfDay(),
            periodId = 5L,
            isRecurrent = false,
        )

        val result = calculator.calculateBudgetState(
            settings = settings(
                totalBudget = BigDecimal("1000"),
                start = LocalDate.of(2026, 3, 1),
                end = LocalDate.of(2026, 3, 31),
            ),
            transactions = listOf(recurringTemplate, materializedFromMarkAsPaid),
            currentDate = today,
            paidOccurrences = setOf(PaidRecurrentOccurrence(transactionId = 1L, occurrenceDate = today)),
        )

        assertThat(result.totalSpentToday).isEqualTo(BigDecimal("15.00"))
        assertThat(result.totalSpentInPeriod).isEqualTo(BigDecimal("15.00"))
    }

    @Test
    fun `a recurring templates own row never counts toward period totals, only its projection or a materialized transaction does`() {
        val today = LocalDate.of(2026, 3, 15)
        val recurringTemplate = Transaction(
            id = 1L,
            amount = BigDecimal("15.00"),
            comment = "Netflix",
            date = LocalDate.of(2026, 2, 15).atStartOfDay(),
            periodId = 5L,
            isRecurrent = true,
            recurrentFrequency = RecurrentFrequency.MONTHLY,
            subscriptionDay = 15,
        )

        val result = calculator.calculateBudgetState(
            settings = settings(
                totalBudget = BigDecimal("1000"),
                start = LocalDate.of(2026, 3, 1),
                end = LocalDate.of(2026, 3, 31),
            ),
            transactions = listOf(recurringTemplate),
            currentDate = today,
        )

        assertThat(result.totalSpentInPeriod).isEqualTo(BigDecimal("15.00"))
        assertThat(result.totalSpentToday).isEqualTo(BigDecimal("15.00"))
    }

    @Test
    fun `an unpaid recurring occurrence still counts as projected spend today`() {
        val today = LocalDate.of(2026, 3, 15)
        val recurringTemplate = Transaction(
            id = 1L,
            amount = BigDecimal("15.00"),
            comment = "Netflix",
            date = LocalDate.of(2026, 2, 15).atStartOfDay(),
            periodId = 5L,
            isRecurrent = true,
            recurrentFrequency = RecurrentFrequency.MONTHLY,
            subscriptionDay = 15,
        )

        val result = calculator.calculateBudgetState(
            settings = settings(
                totalBudget = BigDecimal("1000"),
                start = LocalDate.of(2026, 3, 1),
                end = LocalDate.of(2026, 3, 31),
            ),
            transactions = listOf(recurringTemplate),
            currentDate = today,
            paidOccurrences = emptySet(),
        )

        assertThat(result.totalSpentToday).isEqualTo(BigDecimal("15.00"))
    }

    @Test
    fun `rollOverLimit via rollOverAppliedDate is added to remainingToday only on its target date, not on startDate`() {
        val withoutRollover = settings(
            totalBudget = BigDecimal("2000"),
            start = LocalDate.of(2026, 7, 1),
            end = LocalDate.of(2026, 7, 20),
            splitMode = BudgetSplitMode.DYNAMIC,
        )
        val withRollover = withoutRollover.copy(
            totalBudget = BigDecimal("2100.00"),
            rollOverCarryForward = true,
            rollOverLimit = BigDecimal("100.00"),
            rollOverAppliedDate = LocalDate.of(2026, 7, 11),
        )

        val baselineOnAppliedDate = calculator.calculateBudgetState(
            settings = withoutRollover, transactions = emptyList(), currentDate = LocalDate.of(2026, 7, 11),
        )
        val onAppliedDate = calculator.calculateBudgetState(
            settings = withRollover, transactions = emptyList(), currentDate = LocalDate.of(2026, 7, 11),
        )
        val onStartDate = calculator.calculateBudgetState(
            settings = withRollover, transactions = emptyList(), currentDate = LocalDate.of(2026, 7, 1),
        )
        val baselineOnStartDate = calculator.calculateBudgetState(
            settings = withoutRollover, transactions = emptyList(), currentDate = LocalDate.of(2026, 7, 1),
        )

        assertThat(onAppliedDate.remainingToday)
            .isEqualTo(baselineOnAppliedDate.remainingToday.add(BigDecimal("100.00")))
        assertThat(onStartDate.remainingToday).isEqualTo(onStartDate.dailyBudget)
        assertThat(onStartDate.totalBudget).isEqualTo(baselineOnStartDate.totalBudget.add(BigDecimal("100.00")))
    }

    @Test
    fun `rollOverAppliedDate falls back to startDate when not set, matching the previous behavior`() {
        val settingsWithRollover = settings(
            totalBudget = BigDecimal("2050"),
            start = LocalDate.of(2026, 7, 1),
            end = LocalDate.of(2026, 7, 20),
            splitMode = BudgetSplitMode.STATIC,
            carryForward = true,
            rolloverLimit = BigDecimal("50.00"),
        )

        val onStartDate = calculator.calculateBudgetState(
            settings = settingsWithRollover, transactions = emptyList(), currentDate = LocalDate.of(2026, 7, 1),
        )
        val onOtherDay = calculator.calculateBudgetState(
            settings = settingsWithRollover, transactions = emptyList(), currentDate = LocalDate.of(2026, 7, 2),
        )

        assertThat(onStartDate.remainingToday).isEqualTo(onStartDate.dailyBudget.add(BigDecimal("50.00")))
        assertThat(onOtherDay.remainingToday).isEqualTo(onOtherDay.dailyBudget)
        assertThat(onOtherDay.dailyBudget).isEqualTo(BigDecimal("100.00"))
    }

    @Test
    fun `spending the day-one carry does not put the rest of the period over budget, and an unspent carry stays in the total`() {
        val carried = settings(
            totalBudget = BigDecimal("1200"),
            start = LocalDate.of(2026, 7, 1),
            end = LocalDate.of(2026, 7, 10),
            splitMode = BudgetSplitMode.STATIC,
            carryForward = true,
            rolloverLimit = BigDecimal("200.00"),
        )
        val spentItAll = listOf(transaction(amount = BigDecimal("300.00"), date = LocalDate.of(2026, 7, 1)))

        val dayOne = calculator.calculateBudgetState(carried, spentItAll, LocalDate.of(2026, 7, 1))
        val dayTwo = calculator.calculateBudgetState(carried, spentItAll, LocalDate.of(2026, 7, 2))
        val dayTwoUntouched = calculator.calculateBudgetState(carried, emptyList(), LocalDate.of(2026, 7, 2))

        assertThat(dayOne.remainingToday).isEqualTo(BigDecimal("0.00"))
        assertThat(dayOne.isOverBudget).isFalse()
        assertThat(dayTwo.dailyBudget).isEqualTo(BigDecimal("100.00"))
        assertThat(dayTwo.remainingToday).isEqualTo(BigDecimal("100.00"))
        assertThat(dayTwo.isOverBudget).isFalse()
        assertThat(dayTwo.totalBudget.subtract(dayTwo.totalSpentInPeriod)).isEqualTo(BigDecimal("900.00"))
        assertThat(dayTwoUntouched.dailyBudget).isEqualTo(BigDecimal("100.00"))
        assertThat(dayTwoUntouched.totalBudget.subtract(dayTwoUntouched.totalSpentInPeriod)).isEqualTo(BigDecimal("1200"))
    }

    @Test
    fun `an unpaid subscription charge due earlier in the period counts as spent, even when its template belongs to an older period`() {
        val today = LocalDate.of(2026, 3, 20)
        val netflix = Transaction(
            id = 1L,
            amount = BigDecimal("15.00"),
            comment = "Netflix",
            date = LocalDate.of(2026, 1, 15).atStartOfDay(),
            periodId = 3L,
            isRecurrent = true,
            recurrentFrequency = RecurrentFrequency.MONTHLY,
            subscriptionDay = 15,
        )
        val coffee = Transaction(
            id = 2L,
            amount = BigDecimal("5.00"),
            comment = "Coffee",
            date = today.atStartOfDay(),
            periodId = 5L,
        )

        val result = calculator.calculateBudgetState(
            settings = settings(
                totalBudget = BigDecimal("1000"),
                start = LocalDate.of(2026, 3, 1),
                end = LocalDate.of(2026, 3, 31),
                splitMode = BudgetSplitMode.DYNAMIC,
            ),
            transactions = listOf(coffee),
            currentDate = today,
            allTransactions = listOf(netflix, coffee),
        )

        assertThat(result.totalSpentInPeriod).isEqualTo(BigDecimal("20.00"))
        assertThat(result.totalSpentToday).isEqualTo(BigDecimal("5.00"))
        assertThat(result.remainingToday).isEqualTo(BigDecimal("77.08"))
    }

    @Test
    fun `reserveUpcomingCharges counts a subscription due later in the period from day one`() {
        val netflix = Transaction(
            id = 1L,
            amount = BigDecimal("15.00"),
            comment = "Netflix",
            date = LocalDate.of(2026, 1, 25).atStartOfDay(),
            periodId = 3L,
            isRecurrent = true,
            recurrentFrequency = RecurrentFrequency.MONTHLY,
            subscriptionDay = 25,
        )
        val settings = settings(
            totalBudget = BigDecimal("1000"),
            start = LocalDate.of(2026, 3, 1),
            end = LocalDate.of(2026, 3, 31),
            splitMode = BudgetSplitMode.DYNAMIC,
        )

        val deferred = calculator.calculateBudgetState(
            settings = settings,
            transactions = emptyList(),
            currentDate = LocalDate.of(2026, 3, 10),
            allTransactions = listOf(netflix),
        )
        val reserved = calculator.calculateBudgetState(
            settings = settings,
            transactions = emptyList(),
            currentDate = LocalDate.of(2026, 3, 10),
            allTransactions = listOf(netflix),
            reserveUpcomingCharges = true,
        )

        assertThat(deferred.totalSpentInPeriod).isEqualTo(BigDecimal.ZERO)
        assertThat(reserved.totalSpentInPeriod).isEqualTo(BigDecimal("15.00"))
        assertThat(reserved.totalSpentToday).isEqualTo(BigDecimal.ZERO)
        assertThat(reserved.dailyBudget).isLessThan(deferred.dailyBudget)
    }

    @Test
    fun `carry over - unspent days add up and overspending comes out of the next day`() {
        val carryOver = settings(
            totalBudget = BigDecimal("1000"),
            start = LocalDate.of(2026, 7, 1),
            end = LocalDate.of(2026, 7, 10),
            splitMode = BudgetSplitMode.CARRY_OVER,
        )
        fun onDay(day: Int, spentOnDayOne: String) = calculator.calculateBudgetState(
            settings = carryOver,
            transactions = listOf(transaction(BigDecimal(spentOnDayOne), LocalDate.of(2026, 7, 1))),
            currentDate = LocalDate.of(2026, 7, day),
        )

        assertThat(onDay(1, "80").remainingToday).isEqualTo(BigDecimal("20.00"))
        assertThat(onDay(2, "80").remainingToday).isEqualTo(BigDecimal("120.00"))
        assertThat(onDay(3, "80").remainingToday).isEqualTo(BigDecimal("220.00"))
        assertThat(onDay(3, "80").dailyBudget).isEqualTo(BigDecimal("100.00"))
        assertThat(onDay(2, "150").remainingToday).isEqualTo(BigDecimal("50.00"))
        assertThat(onDay(10, "80").remainingToday).isEqualTo(BigDecimal("920.00"))
    }

    @Test
    fun `carry over - an unspent first-day surplus keeps carrying`() {
        val result = calculator.calculateBudgetState(
            settings = settings(
                totalBudget = BigDecimal("1050"),
                start = LocalDate.of(2026, 7, 1),
                end = LocalDate.of(2026, 7, 10),
                splitMode = BudgetSplitMode.CARRY_OVER,
                carryForward = true,
                rolloverLimit = BigDecimal("50"),
            ),
            transactions = emptyList(),
            currentDate = LocalDate.of(2026, 7, 2),
        )

        assertThat(result.dailyBudget).isEqualTo(BigDecimal("100.00"))
        assertThat(result.remainingToday).isEqualTo(BigDecimal("250.00"))
    }

    private fun askMe(
        day: Int,
        choices: Map<LocalDate, LeftoverChoice> = emptyMap(),
        vararg spends: Pair<Int, String>,
    ) = calculator.calculateBudgetState(
        settings = settings(
            totalBudget = BigDecimal("1000"),
            start = LocalDate.of(2026, 7, 1),
            end = LocalDate.of(2026, 7, 10),
            splitMode = BudgetSplitMode.ASK_ME,
        ),
        transactions = spends.map { (spentOn, amount) -> transaction(BigDecimal(amount), LocalDate.of(2026, 7, spentOn)) },
        currentDate = LocalDate.of(2026, 7, day),
        leftoverChoices = choices,
    )

    @Test
    fun `ask me - unused money waits for a choice, then carries to today or spreads over the days left`() {
        val dayTwo = LocalDate.of(2026, 7, 2)

        val pending = askMe(2, emptyMap(), 1 to "80")
        assertThat(pending.remainingToday).isEqualTo(BigDecimal("100.00"))
        assertThat(pending.pendingLeftover).isEqualTo(BigDecimal("20.00"))

        val carried = askMe(2, mapOf(dayTwo to LeftoverChoice.CARRY), 1 to "80")
        assertThat(carried.remainingToday).isEqualTo(BigDecimal("120.00"))
        assertThat(carried.pendingLeftover).isEqualTo(BigDecimal("0.00"))

        val spread = askMe(2, mapOf(dayTwo to LeftoverChoice.SPREAD), 1 to "80")
        assertThat(spread.remainingToday).isEqualTo(BigDecimal("102.22"))
        assertThat(spread.dailyBudget).isEqualTo(BigDecimal("102.22"))
        assertThat(spread.pendingLeftover).isEqualTo(BigDecimal("0.00"))
        assertThat(spread.carryOverRemaining(BudgetPeriod.WEEKLY)).isEqualTo(BigDecimal("613.33"))

        assertThat(askMe(11, emptyMap(), 1 to "80").remainingToday).isEqualTo(BigDecimal("920.00"))
    }

    @Test
    fun `ask me - overspending first uses the waiting money, the rest is re-sliced over the days left`() {
        val absorbed = askMe(3, emptyMap(), 1 to "80", 2 to "110")
        assertThat(absorbed.remainingToday).isEqualTo(BigDecimal("100.00"))
        assertThat(absorbed.pendingLeftover).isEqualTo(BigDecimal("10.00"))

        val debt = askMe(3, emptyMap(), 1 to "80", 2 to "130")
        assertThat(debt.remainingToday).isEqualTo(BigDecimal("98.75"))
        assertThat(debt.dailyBudget).isEqualTo(BigDecimal("98.75"))
        assertThat(debt.pendingLeftover).isEqualTo(BigDecimal("0.00"))
    }

    @Test
    fun `a new period starts at zero spend, carrying nothing over from the period that just closed`() {
        val boundaryDay = LocalDate.of(2026, 9, 30)
        val closedPeriodSpend = Transaction.create(
            amount = BigDecimal("100.00"),
            comment = "Spent in the closed period",
            date = boundaryDay.atTime(10, 0),
            periodId = 500L,
        ).copy(id = 1L)

        val state = calculator.calculateBudgetState(
            settings = settings(
                totalBudget = BigDecimal("550.00"),
                start = boundaryDay,
                end = boundaryDay.plusDays(15),
            ),
            transactions = emptyList(),
            currentDate = boundaryDay,
            allTransactions = listOf(closedPeriodSpend),
        )

        assertThat(state.totalSpentInPeriod).isEqualTo(BigDecimal.ZERO)
        assertThat(state.progress).isEqualTo(0f)
    }

    @Test
    fun `a subscription billed later today is not charged to the period that closed this morning`() {
        val boundaryDay = LocalDate.of(2026, 9, 30)
        val closedAtNoon = boundaryDay.atTime(12, 0)
        val subscription = Transaction.create(
            amount = BigDecimal("100.00"),
            comment = "Netflix",
            date = boundaryDay.minusMonths(1).atTime(18, 0),
            isRecurrent = true,
            recurrentFrequency = RecurrentFrequency.MONTHLY,
            subscriptionDay = 30,
        ).copy(id = 7L)

        val charges = getRecurringChargesInPeriod(
            transaction = subscription,
            periodStart = boundaryDay.minusDays(11),
            periodEnd = boundaryDay,
            today = boundaryDay,
            billedThrough = closedAtNoon,
        )

        assertThat(charges).isEmpty()
    }

    @Test
    fun `a subscription billed on the boundary day is charged to the new period`() {
        val boundaryDay = LocalDate.of(2026, 9, 30)
        val subscription = Transaction.create(
            amount = BigDecimal("100.00"),
            comment = "Netflix",
            date = boundaryDay.minusMonths(1).atTime(10, 0),
            periodId = 500L,
            isRecurrent = true,
            recurrentFrequency = RecurrentFrequency.MONTHLY,
            subscriptionDay = 30,
        ).copy(id = 7L)

        val state = calculator.calculateBudgetState(
            settings = settings(
                totalBudget = BigDecimal("550.00"),
                start = boundaryDay,
                end = boundaryDay.plusDays(15),
            ),
            transactions = emptyList(),
            currentDate = boundaryDay,
            allTransactions = listOf(subscription),
        )

        assertThat(state.totalSpentInPeriod).isEqualTo(BigDecimal("100.00"))
    }

    private fun planned(day: LocalDate, amount: String = "300.00") = Transaction(
        id = 70L,
        amount = BigDecimal(amount),
        comment = "Rent",
        date = day.atTime(8, 0),
        periodId = 1L,
        isRecurrent = true,
        recurrentFrequency = RecurrentFrequency.ONCE,
        recurrentEndDate = day.atTime(8, 0),
    )

    private fun plannedState(
        mode: BudgetSplitMode,
        today: LocalDate,
        plannedOn: LocalDate = LocalDate.of(2026, 7, 8),
        reserve: Boolean = false,
        paid: Set<PaidRecurrentOccurrence> = emptySet(),
    ) = calculator.calculateBudgetState(
        settings = settings(
            totalBudget = BigDecimal("1000"),
            start = LocalDate.of(2026, 7, 1),
            end = LocalDate.of(2026, 7, 10),
            splitMode = mode,
        ),
        transactions = emptyList(),
        currentDate = today,
        paidOccurrences = paid,
        allTransactions = listOf(planned(plannedOn)),
        reserveUpcomingCharges = reserve,
    )

    @Test
    fun `dynamic - a planned one-off later in the period is held from today without the reserve setting`() {
        val state = plannedState(BudgetSplitMode.DYNAMIC, LocalDate.of(2026, 7, 3))

        assertThat(state.dailyBudget).isEqualTo(BigDecimal("87.50"))
        assertThat(state.totalSpentInPeriod).isEqualTo(BigDecimal("300.00"))
        assertThat(state.totalSpentToday).isEqualTo(BigDecimal.ZERO)
        assertThat(state.reservedCharges.map { it.comment }).containsExactly("Rent")
    }

    @Test
    fun `dynamic - a planned one-off is held the same with the reserve setting on`() {
        val state = plannedState(BudgetSplitMode.DYNAMIC, LocalDate.of(2026, 7, 3), reserve = true)

        assertThat(state.dailyBudget).isEqualTo(BigDecimal("87.50"))
        assertThat(state.totalSpentInPeriod).isEqualTo(BigDecimal("300.00"))
    }

    @Test
    fun `a planned one-off counts as spent on its day and only once afterwards`() {
        val onTheDay = plannedState(BudgetSplitMode.DYNAMIC, LocalDate.of(2026, 7, 8))
        val dayAfter = plannedState(BudgetSplitMode.DYNAMIC, LocalDate.of(2026, 7, 9))

        assertThat(onTheDay.totalSpentToday).isEqualTo(BigDecimal("300.00"))
        assertThat(onTheDay.totalSpentInPeriod).isEqualTo(BigDecimal("300.00"))
        assertThat(dayAfter.totalSpentToday).isEqualTo(BigDecimal.ZERO)
        assertThat(dayAfter.totalSpentInPeriod).isEqualTo(BigDecimal("300.00"))
    }

    @Test
    fun `a skipped planned one-off gives the money back`() {
        val state = plannedState(
            BudgetSplitMode.DYNAMIC,
            LocalDate.of(2026, 7, 3),
            paid = setOf(PaidRecurrentOccurrence(70L, LocalDate.of(2026, 7, 8))),
        )

        assertThat(state.dailyBudget).isEqualTo(BigDecimal("125.00"))
        assertThat(state.totalSpentInPeriod).isEqualTo(BigDecimal.ZERO)
    }

    @Test
    fun `a planned one-off dated in the next period does not touch this one`() {
        val state = plannedState(
            BudgetSplitMode.DYNAMIC,
            LocalDate.of(2026, 7, 3),
            plannedOn = LocalDate.of(2026, 7, 15),
        )

        assertThat(state.dailyBudget).isEqualTo(BigDecimal("125.00"))
        assertThat(state.totalSpentInPeriod).isEqualTo(BigDecimal.ZERO)
    }

    @Test
    fun `static - a planned one-off keeps the even daily split and lowers the period balance`() {
        val state = plannedState(BudgetSplitMode.STATIC, LocalDate.of(2026, 7, 3))

        assertThat(state.dailyBudget).isEqualTo(BigDecimal("100.00"))
        assertThat(state.remainingToday).isEqualTo(BigDecimal("100.00"))
        assertThat(state.totalSpentInPeriod).isEqualTo(BigDecimal("300.00"))
    }

    @Test
    fun `carry over - a planned one-off comes out of the carried balance from today`() {
        val state = plannedState(BudgetSplitMode.CARRY_OVER, LocalDate.of(2026, 7, 3))

        assertThat(state.remainingToday).isEqualTo(BigDecimal("0.00"))
    }

    @Test
    fun `ask me - a planned one-off is held in the period total but does not hit todays slice early`() {
        val state = plannedState(BudgetSplitMode.ASK_ME, LocalDate.of(2026, 7, 3))

        assertThat(state.totalSpentInPeriod).isEqualTo(BigDecimal("300.00"))
        assertThat(state.remainingToday).isEqualTo(BigDecimal("100.00"))
    }

    private fun openSettings(start: LocalDate, end: LocalDate?) = settings(
        totalBudget = BigDecimal("1000"),
        start = start,
        end = end,
        splitMode = BudgetSplitMode.STATIC,
    ).copy(period = BudgetPeriod.OPEN)

    @Test
    fun `open period with horizon always splits dynamically`() {
        val state = calculator.calculateBudgetState(
            settings = openSettings(LocalDate.of(2026, 7, 1), LocalDate.of(2026, 7, 10)),
            transactions = listOf(transaction(BigDecimal("300"), LocalDate.of(2026, 7, 2))),
            currentDate = LocalDate.of(2026, 7, 6),
        )

        assertThat(state.dailyBudget).isEqualTo(BigDecimal("140.00"))
        assertThat(state.daysRemaining).isEqualTo(5)
    }

    @Test
    fun `open period past its horizon shows the whole balance today`() {
        val state = calculator.calculateBudgetState(
            settings = openSettings(LocalDate.of(2026, 7, 1), LocalDate.of(2026, 7, 3)),
            transactions = listOf(transaction(BigDecimal("200"), LocalDate.of(2026, 7, 2))),
            currentDate = LocalDate.of(2026, 7, 20),
        )

        assertThat(state.daysRemaining).isEqualTo(1)
        assertThat(state.remainingToday).isEqualTo(BigDecimal("800.00"))
    }

    @Test
    fun `open period counts income received today once`() {
        val today = LocalDate.of(2026, 7, 5)
        val state = calculator.calculateBudgetState(
            settings = openSettings(LocalDate.of(2026, 7, 1), today),
            transactions = listOf(
                transaction(BigDecimal("-500"), today),
                transaction(BigDecimal("200"), today),
            ),
            currentDate = today,
        )

        assertThat(state.remainingToday).isEqualTo(BigDecimal("1300.00"))
    }

    @Test
    fun `dynamic slice does not add todays income a second time`() {
        val today = LocalDate.of(2026, 7, 5)
        val state = calculator.calculateBudgetState(
            settings = openSettings(LocalDate.of(2026, 7, 1), LocalDate.of(2026, 7, 9)),
            transactions = listOf(
                transaction(BigDecimal("-500"), today),
                transaction(BigDecimal("200"), today),
            ),
            currentDate = today,
        )

        assertThat(state.daysRemaining).isEqualTo(5)
        assertThat(state.dailyBudget).isEqualTo(BigDecimal("300.00"))
        assertThat(state.remainingToday).isEqualTo(BigDecimal("100.00"))
    }

    @Test
    fun `fixed dynamic period keeps todays income on top of the slice`() {
        val today = LocalDate.of(2026, 7, 5)
        val state = calculator.calculateBudgetState(
            settings = settings(BigDecimal("1000"), today, today, splitMode = BudgetSplitMode.DYNAMIC),
            transactions = listOf(
                transaction(BigDecimal("-500"), today),
                transaction(BigDecimal("200"), today),
            ),
            currentDate = today,
        )

        assertThat(state.remainingToday).isEqualTo(BigDecimal("1800.00"))
    }
}
