package com.serranoie.app.minus.presentation.ui.theme.component.budget

import androidx.compose.ui.unit.em
import com.google.common.truth.Truth.assertThat
import org.junit.Test
import java.math.BigDecimal

class FlowAmountTextTest {

    @Test
    fun `interpolating keeps the endpoints exact`() {
        assertThat(interpolateAmount(BigDecimal("8000"), BigDecimal("5500"), 0f)).isEqualTo(BigDecimal("8000"))
        assertThat(interpolateAmount(BigDecimal("8000"), BigDecimal("5500"), 1f)).isEqualTo(BigDecimal("5500"))
    }

    @Test
    fun `interpolating moves toward the target at the scale of the wider endpoint`() {
        assertThat(interpolateAmount(BigDecimal("8000"), BigDecimal("5500"), 0.5f)).isEqualTo(BigDecimal("6750"))
        assertThat(interpolateAmount(BigDecimal("-10"), BigDecimal("5.25"), 0.5f)).isEqualTo(BigDecimal("-2.38"))
    }

    @Test
    fun `a currency code of three or more characters is drawn smaller`() {
        val text = flowAmountText("+MAD8,000", "MAD")

        assertThat(text.text).isEqualTo("+MAD8,000")
        val span = text.spanStyles.single()
        assertThat(span.start to span.end).isEqualTo(1 to 4)
        assertThat(span.item.fontSize).isEqualTo(0.65.em)
    }

    @Test
    fun `short symbols and missing symbols are left alone`() {
        assertThat(flowAmountText("+$8,000", "$").spanStyles).isEmpty()
        assertThat(flowAmountText("−8,000 QAR", "MAD").spanStyles).isEmpty()
    }
}
