package com.serranoie.app.minus.presentation.ui.theme.component.budget

import com.google.common.truth.Truth.assertThat
import org.junit.Test
import java.math.BigDecimal

class SpendBudgetCardAmountTest {
    @Test
    fun `spent mode shows the spent amount`() {
        assertThat(spendBudgetCardAmount(BigDecimal("60000"), BigDecimal("30740"), showAvailable = false))
            .isEqualTo(BigDecimal("30740"))
    }

    @Test
    fun `available mode shows budget minus spent`() {
        assertThat(spendBudgetCardAmount(BigDecimal("60000"), BigDecimal("30740"), showAvailable = true))
            .isEqualTo(BigDecimal("29260"))
    }

    @Test
    fun `available mode goes negative when overspent`() {
        assertThat(spendBudgetCardAmount(BigDecimal("100"), BigDecimal("130"), showAvailable = true))
            .isEqualTo(BigDecimal("-30"))
    }
}
