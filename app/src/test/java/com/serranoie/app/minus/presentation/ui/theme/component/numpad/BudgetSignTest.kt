package com.serranoie.app.minus.presentation.ui.theme.component.numpad

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class BudgetSignTest {

    @Test
    fun `adding prefixes a plus and keeps the rest of the expression`() {
        assertEquals("+50", withBudgetSign("50", adding = true))
        assertEquals("+12+3", withBudgetSign("12+3", adding = true))
        assertEquals("+", withBudgetSign("", adding = true))
    }

    @Test
    fun `adding replaces a leading minus instead of stacking signs`() {
        assertEquals("+50", withBudgetSign("-50", adding = true))
        assertEquals("+50", withBudgetSign("+50", adding = true))
    }

    @Test
    fun `subtracting drops the leading sign so it saves as a plain expense`() {
        assertEquals("50", withBudgetSign("+50", adding = false))
        assertEquals("50×2", withBudgetSign("+50×2", adding = false))
        assertEquals("50", withBudgetSign("-50", adding = false))
        assertEquals("", withBudgetSign("+", adding = false))
        assertEquals("50-3", withBudgetSign("50-3", adding = false))
    }

    @Test
    fun `calculator layout rests at its full five rows so calculation mode never grows it`() {
        assertEquals(5, restingNumpadRows(calculatorLayout = true, hasHardKeyboard = false))
        assertEquals(4, restingNumpadRows(calculatorLayout = false, hasHardKeyboard = false))
        assertEquals(4, restingNumpadRows(calculatorLayout = true, hasHardKeyboard = true))
    }

    @Test
    fun `only a leading plus counts as adding to the budget`() {
        assertTrue(isAddingToBudget("+50"))
        assertFalse(isAddingToBudget("50+3"))
        assertFalse(isAddingToBudget("-50"))
        assertFalse(isAddingToBudget(""))
    }
}
