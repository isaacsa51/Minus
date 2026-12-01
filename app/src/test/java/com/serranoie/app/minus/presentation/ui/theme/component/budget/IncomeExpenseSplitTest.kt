package com.serranoie.app.minus.presentation.ui.theme.component.budget

import com.google.common.truth.Truth.assertThat
import com.serranoie.app.minus.domain.model.Transaction
import androidx.compose.ui.unit.IntSize
import org.junit.Test
import java.math.BigDecimal
import java.time.LocalDate
import java.time.LocalDateTime

class IncomeExpenseSplitTest {

    private fun tx(
        amount: String,
        day: Int,
        deleted: Boolean = false,
        adjustment: Boolean = false,
        pocketId: Long? = null,
    ) = Transaction(
        amount = BigDecimal(amount),
        date = LocalDateTime.of(2099, 6, day, 12, 0),
        isDeleted = deleted,
        isAdjustment = adjustment,
        pocketId = pocketId,
    )

    @Test
    fun `negative amounts are income, positive are expenses, both totalled as positive`() {
        val split = splitIncomeAndExpenses(
            listOf(tx("-1000", 3), tx("200", 4), tx("-500", 5), tx("50", 6)),
        )

        assertThat(split.totalIncome).isEqualTo(BigDecimal("1500"))
        assertThat(split.totalExpenses).isEqualTo(BigDecimal("250"))
        assertThat(split.income.map { it.amount }).containsExactly(BigDecimal("1000"), BigDecimal("500")).inOrder()
    }

    @Test
    fun `deleted, budget decreases and entries before the period start are skipped`() {
        val split = splitIncomeAndExpenses(
            listOf(
                tx("-900", 1),
                tx("80", 1),
                tx("-300", 10, deleted = true),
                tx("40", 10, adjustment = true),
                tx("-100", 10),
                tx("20", 10),
            ),
            since = LocalDate.of(2099, 6, 5),
        )

        assertThat(split.totalIncome).isEqualTo(BigDecimal("100"))
        assertThat(split.totalExpenses).isEqualTo(BigDecimal("20"))
    }

    @Test
    fun `numpad plus entries count as income, pocket moves count as neither`() {
        val split = splitIncomeAndExpenses(
            listOf(
                tx("-500", 3, adjustment = true),
                tx("-200", 4, adjustment = true, pocketId = 7),
                tx("300", 5, adjustment = true, pocketId = 7),
                tx("60", 6),
            ),
        )

        assertThat(split.totalIncome).isEqualTo(BigDecimal("500"))
        assertThat(split.totalExpenses).isEqualTo(BigDecimal("60"))
    }

    private val twoGlyphs = { size: Int -> IntSize(size * 2, size) }

    @Test
    fun `fitAmount takes the largest size that fits both height and width`() {
        assertThat(fitAmount(maxW = 400, maxH = 80, measure = twoGlyphs)).isEqualTo(80)
        assertThat(fitAmount(maxW = 100, maxH = 80, measure = twoGlyphs)).isEqualTo(50)
        assertThat(fitAmount(maxW = 10, maxH = 80, measure = twoGlyphs)).isEqualTo(28)
        assertThat(fitAmount(maxW = 1000, maxH = 1000, measure = twoGlyphs)).isEqualTo(160)
    }
}
