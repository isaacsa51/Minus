package com.serranoie.app.minus.presentation.ui.budget.controller

import com.google.common.truth.Truth.assertThat
import com.serranoie.app.minus.presentation.ui.budget.controller.NumpadController.NumpadChange
import org.junit.Test

class NumpadControllerTest {

    private fun newController() = NumpadController()

    @Test
    fun `when_controller_is_created_then_input_is_empty_and_calculation_is_false`() {
        val controller = newController()

        assertThat(controller.input.value).isEqualTo("")
        assertThat(controller.isCalculation.value).isFalse()
        assertThat(controller.dragProgress.value).isEqualTo(0f)
    }

    @Test
    fun `when_number_tapped_then_input_appends_digit_and_change_is_emitted`() {
        val controller = newController()

        val changes = controller.process(NumpadIntent.NumberTapped("1"), currentIsCalculation = false)

        assertThat(controller.input.value).isEqualTo("1")
        assertThat(changes).containsExactly(NumpadChange.InputChanged("1"))
    }

    @Test
    fun `when_number_tapped_twice_then_input_is_two_chars_and_two_changes_are_emitted`() {
        val controller = newController()

        controller.process(NumpadIntent.NumberTapped("1"), currentIsCalculation = false)
        val changes = controller.process(NumpadIntent.NumberTapped("2"), currentIsCalculation = false)

        assertThat(controller.input.value).isEqualTo("12")
        assertThat(changes).containsExactly(NumpadChange.InputChanged("12"))
    }

    @Test
    fun `when_dot_tapped_on_empty_input_then_input_becomes_zero_dot`() {
        val controller = newController()

        val changes = controller.process(NumpadIntent.DotTapped, currentIsCalculation = false)

        assertThat(controller.input.value).isEqualTo("0.")
        assertThat(changes).containsExactly(NumpadChange.InputChanged("0."))
    }

    @Test
    fun `when_dot_tapped_after_digit_then_input_gains_a_dot`() {
        val controller = newController()
        controller.process(NumpadIntent.NumberTapped("5"), currentIsCalculation = false)

        val changes = controller.process(NumpadIntent.DotTapped, currentIsCalculation = false)

        assertThat(controller.input.value).isEqualTo("5.")
        assertThat(changes).containsExactly(NumpadChange.InputChanged("5."))
    }

    @Test
    fun `when_dot_tapped_twice_in_same_segment_then_second_dot_is_ignored`() {
        val controller = newController()
        controller.process(NumpadIntent.NumberTapped("5"), currentIsCalculation = false)
        controller.process(NumpadIntent.DotTapped, currentIsCalculation = false)

        val changes = controller.process(NumpadIntent.DotTapped, currentIsCalculation = false)

        assertThat(controller.input.value).isEqualTo("5.")
        assertThat(changes).isEmpty()
    }

    @Test
    fun `when_dot_tapped_after_operator_then_input_becomes_operator_zero_dot`() {
        val controller = newController()
        controller.process(NumpadIntent.NumberTapped("5"), currentIsCalculation = false)
        controller.process(NumpadIntent.OperatorTapped('+'), currentIsCalculation = false)

        val changes = controller.process(NumpadIntent.DotTapped, currentIsCalculation = true)

        assertThat(controller.input.value).isEqualTo("5+0.")
    }

    @Test
    fun `when_backspace_tapped_then_last_char_is_removed_and_change_is_emitted`() {
        val controller = newController()
        controller.process(NumpadIntent.NumberTapped("1"), currentIsCalculation = false)
        controller.process(NumpadIntent.NumberTapped("2"), currentIsCalculation = false)

        val changes = controller.process(NumpadIntent.BackspaceTapped, currentIsCalculation = false)

        assertThat(controller.input.value).isEqualTo("1")
        assertThat(changes).containsExactly(NumpadChange.InputChanged("1"))
    }

    @Test
    fun `when_backspace_clears_input_and_is_calculation_then_calculation_flag_is_cleared`() {
        val controller = newController()
        controller.process(NumpadIntent.NumberTapped("1"), currentIsCalculation = false)
        controller.process(NumpadIntent.OperatorTapped('+'), currentIsCalculation = false)
        controller.process(NumpadIntent.BackspaceTapped, currentIsCalculation = true)

        val changes = controller.process(NumpadIntent.BackspaceTapped, currentIsCalculation = true)

        assertThat(controller.input.value).isEqualTo("")
        assertThat(changes).containsExactly(
            NumpadChange.InputChanged(""),
            NumpadChange.CalculationModeChanged(false),
        )
    }

    @Test
    fun `when_backspace_clears_input_but_not_in_calculation_mode_then_calculation_flag_is_not_changed`() {
        val controller = newController()
        controller.process(NumpadIntent.NumberTapped("1"), currentIsCalculation = false)

        val changes = controller.process(NumpadIntent.BackspaceTapped, currentIsCalculation = false)

        assertThat(controller.input.value).isEqualTo("")
        assertThat(changes).containsExactly(NumpadChange.InputChanged(""))
    }

    private fun NumpadController.type(vararg keys: Any) = keys.forEach { key ->
        val intent = when (key) {
            is Int -> NumpadIntent.NumberTapped(key.toString())
            '.' -> NumpadIntent.DotTapped
            else -> NumpadIntent.OperatorTapped(key as Char)
        }
        process(intent, currentIsCalculation = isCalculation.value)
    }

    @Test
    fun `parentheses key opens on empty input and turns calculation mode on`() {
        val controller = newController()
        controller.type('(')
        assertThat(controller.input.value).isEqualTo("(")
        assertThat(controller.isCalculation.value).isTrue()
    }

    @Test
    fun `parentheses key closes an open group after a number`() {
        val controller = newController()
        controller.type('(', 2, '+', 3, '(')
        assertThat(controller.input.value).isEqualTo("(2+3)")
    }

    @Test
    fun `parentheses key after a closed group or number multiplies a new group`() {
        val controller = newController()
        controller.type(5, '(')
        assertThat(controller.input.value).isEqualTo("5×(")
        controller.type(2, '(', '(')
        assertThat(controller.input.value).isEqualTo("5×(2)×(")
    }

    @Test
    fun `parentheses key after an operator opens a group`() {
        val controller = newController()
        controller.type(5, '+', '(')
        assertThat(controller.input.value).isEqualTo("5+(")
    }

    @Test
    fun `percent only follows a number or closed group`() {
        val controller = newController()
        controller.type('%')
        assertThat(controller.input.value).isEqualTo("")
        controller.type(2, '+', '%')
        assertThat(controller.input.value).isEqualTo("2+")
    }

    @Test
    fun `percent is appended after a number and a digit after it multiplies`() {
        val controller = newController()
        controller.type(2, 0, '%')
        assertThat(controller.input.value).isEqualTo("20%")
        controller.type('%')
        assertThat(controller.input.value).isEqualTo("20%")
        controller.type(3)
        assertThat(controller.input.value).isEqualTo("20%×3")
    }

    @Test
    fun `multiply and divide cannot open a group but minus can`() {
        val controller = newController()
        controller.type('(', '×')
        assertThat(controller.input.value).isEqualTo("(")
        controller.type('-', 4)
        assertThat(controller.input.value).isEqualTo("(-4")
    }

    @Test
    fun `dot after a closing parenthesis or percent is ignored and after opening starts zero`() {
        val controller = newController()
        controller.type('(', '.')
        assertThat(controller.input.value).isEqualTo("(0.")
        controller.type(5, '(', '.')
        assertThat(controller.input.value).isEqualTo("(0.5)")
    }

    @Test
    fun `equals evaluates percent and parentheses`() {
        val controller = newController()
        controller.type(2, 0, 0, '+', 1, 0, '%')
        controller.process(NumpadIntent.EqualsTapped, currentIsCalculation = true)
        assertThat(controller.input.value).isEqualTo("220")
    }

    @Test
    fun `when_operator_tapped_on_non_empty_input_then_operator_is_appended_and_calculation_mode_is_set`() {
        val controller = newController()
        controller.process(NumpadIntent.NumberTapped("5"), currentIsCalculation = false)

        val changes = controller.process(NumpadIntent.OperatorTapped('+'), currentIsCalculation = false)

        assertThat(controller.input.value).isEqualTo("5+")
        assertThat(changes).containsExactly(
            NumpadChange.InputChanged("5+"),
            NumpadChange.CalculationModeChanged(true),
        )
    }

    @Test
    fun `when_operator_tapped_on_empty_input_and_is_unary_then_operator_is_appended_and_calculation_mode_is_set`() {
        val controller = newController()

        val changesPlus = controller.process(NumpadIntent.OperatorTapped('+'), currentIsCalculation = false)
        assertThat(controller.input.value).isEqualTo("+")
        assertThat(changesPlus).containsExactly(
            NumpadChange.InputChanged("+"),
            NumpadChange.CalculationModeChanged(true),
        )

        controller.process(NumpadIntent.ResetInputTapped, currentIsCalculation = true)

        val changesMinus = controller.process(NumpadIntent.OperatorTapped('-'), currentIsCalculation = false)
        assertThat(controller.input.value).isEqualTo("-")
        assertThat(changesMinus).containsExactly(
            NumpadChange.InputChanged("-"),
            NumpadChange.CalculationModeChanged(true),
        )
    }

    @Test
    fun `when_non_unary_operator_tapped_on_empty_input_then_input_is_unchanged`() {
        val controller = newController()

        val changesMultiply = controller.process(NumpadIntent.OperatorTapped('×'), currentIsCalculation = false)
        assertThat(controller.input.value).isEqualTo("")
        assertThat(changesMultiply).isEmpty()

        val changesDivide = controller.process(NumpadIntent.OperatorTapped('÷'), currentIsCalculation = false)
        assertThat(controller.input.value).isEqualTo("")
        assertThat(changesDivide).isEmpty()
    }

    @Test
    fun `when_operator_tapped_after_another_operator_then_second_operator_is_ignored`() {
        val controller = newController()
        controller.process(NumpadIntent.NumberTapped("5"), currentIsCalculation = false)
        controller.process(NumpadIntent.OperatorTapped('+'), currentIsCalculation = false)

        val changes = controller.process(NumpadIntent.OperatorTapped('-'), currentIsCalculation = true)

        assertThat(controller.input.value).isEqualTo("5+")
        assertThat(changes).isEmpty()
    }

    @Test
    fun `when_operator_tapped_after_dot_then_operator_is_ignored`() {
        val controller = newController()
        controller.process(NumpadIntent.NumberTapped("5"), currentIsCalculation = false)
        controller.process(NumpadIntent.DotTapped, currentIsCalculation = false)

        val changes = controller.process(NumpadIntent.OperatorTapped('+'), currentIsCalculation = false)

        assertThat(controller.input.value).isEqualTo("5.")
        assertThat(changes).isEmpty()
    }

    @Test
    fun `when_operator_tapped_while_already_in_calculation_mode_then_calculation_flag_is_not_re_emitted`() {
        val controller = newController()
        controller.process(NumpadIntent.NumberTapped("5"), currentIsCalculation = false)
        controller.process(NumpadIntent.OperatorTapped('+'), currentIsCalculation = false)
        controller.process(NumpadIntent.NumberTapped("3"), currentIsCalculation = true)

        val changes = controller.process(NumpadIntent.OperatorTapped('-'), currentIsCalculation = true)

        assertThat(controller.input.value).isEqualTo("5+3-")
        assertThat(changes).containsExactly(NumpadChange.InputChanged("5+3-"))
    }

    @Test
    fun `when_equals_tapped_on_valid_expression_then_input_becomes_evaluation_result`() {
        val controller = newController()
        controller.process(NumpadIntent.NumberTapped("2"), currentIsCalculation = false)
        controller.process(NumpadIntent.OperatorTapped('+'), currentIsCalculation = false)
        controller.process(NumpadIntent.NumberTapped("3"), currentIsCalculation = true)

        val changes = controller.process(NumpadIntent.EqualsTapped, currentIsCalculation = true)

        assertThat(controller.input.value).isEqualTo("5")
        assertThat(changes).containsExactly(
            NumpadChange.InputChanged("5"),
            NumpadChange.CalculationModeChanged(false),
        )
    }

    @Test
    fun `when_equals_tapped_on_empty_input_then_input_is_unchanged`() {
        val controller = newController()

        val changes = controller.process(NumpadIntent.EqualsTapped, currentIsCalculation = false)

        assertThat(controller.input.value).isEqualTo("")
        assertThat(changes).isEmpty()
    }

    @Test
    fun `when_equals_tapped_on_invalid_expression_then_input_is_unchanged`() {
        val controller = newController()
        controller.process(NumpadIntent.NumberTapped("2"), currentIsCalculation = false)
        controller.process(NumpadIntent.OperatorTapped('+'), currentIsCalculation = false)

        val changes = controller.process(NumpadIntent.EqualsTapped, currentIsCalculation = true)

        assertThat(controller.input.value).isEqualTo("2+")
        assertThat(changes).isEmpty()
    }

    @Test
    fun `when_reset_tapped_then_input_is_cleared_and_calculation_is_cleared_when_in_calculation_mode`() {
        val controller = newController()
        controller.process(NumpadIntent.NumberTapped("1"), currentIsCalculation = false)
        controller.process(NumpadIntent.NumberTapped("2"), currentIsCalculation = false)
        controller.process(NumpadIntent.OperatorTapped('+'), currentIsCalculation = false)

        val changes = controller.process(NumpadIntent.ResetInputTapped, currentIsCalculation = true)

        assertThat(controller.input.value).isEqualTo("")
        assertThat(changes).containsExactly(
            NumpadChange.InputChanged(""),
            NumpadChange.CalculationModeChanged(false),
        )
    }

    @Test
    fun `when_reset_tapped_not_in_calculation_mode_then_only_input_change_is_emitted`() {
        val controller = newController()
        controller.process(NumpadIntent.NumberTapped("1"), currentIsCalculation = false)

        val changes = controller.process(NumpadIntent.ResetInputTapped, currentIsCalculation = false)

        assertThat(controller.input.value).isEqualTo("")
        assertThat(changes).containsExactly(NumpadChange.InputChanged(""))
    }
    @Test
    fun `when_set_calculation_mode_enabled_then_calculation_flag_and_drag_progress_are_updated`() {
        val controller = newController()
        controller.process(NumpadIntent.SetDragProgress(0.5f), currentIsCalculation = false)

        val changes = controller.process(NumpadIntent.SetCalculationMode(true), currentIsCalculation = false)

        assertThat(controller.isCalculation.value).isTrue()
        assertThat(controller.dragProgress.value).isEqualTo(0f)
        assertThat(changes).containsExactly(
            NumpadChange.CalculationModeChanged(true),
            NumpadChange.DragProgressChanged(0f),
        )
    }

    @Test
    fun `when_set_calculation_mode_disabled_then_calculation_flag_is_false_and_drag_progress_is_reset`() {
        val controller = newController()
        controller.process(NumpadIntent.SetCalculationMode(true), currentIsCalculation = false)
        controller.process(NumpadIntent.SetDragProgress(0.8f), currentIsCalculation = false)

        val changes = controller.process(NumpadIntent.SetCalculationMode(false), currentIsCalculation = true)

        assertThat(controller.isCalculation.value).isFalse()
        assertThat(controller.dragProgress.value).isEqualTo(0f)
        assertThat(changes).containsExactly(
            NumpadChange.CalculationModeChanged(false),
            NumpadChange.DragProgressChanged(0f),
        )
    }
    @Test
    fun `when_set_drag_progress_is_processed_then_value_and_change_are_updated`() {
        val controller = newController()

        val changes = controller.process(NumpadIntent.SetDragProgress(0.42f), currentIsCalculation = false)

        assertThat(controller.dragProgress.value).isEqualTo(0.42f)
        assertThat(changes).containsExactly(NumpadChange.DragProgressChanged(0.42f))
    }
    @Test
    fun `when_clear_input_is_called_then_input_becomes_empty_and_change_is_returned`() {
        val controller = newController()
        controller.process(NumpadIntent.NumberTapped("1"), currentIsCalculation = false)
        controller.process(NumpadIntent.NumberTapped("2"), currentIsCalculation = false)

        val change = controller.clearInput()

        assertThat(controller.input.value).isEqualTo("")
        assertThat(change).isEqualTo(NumpadChange.InputChanged(""))
    }

    private fun NumpadController.tapAll(keys: String) {
        keys.forEach { key ->
            val intent = when (key) {
                '.' -> NumpadIntent.DotTapped
                '+', '-', '×', '÷' -> NumpadIntent.OperatorTapped(key)
                else -> NumpadIntent.NumberTapped(key.toString())
            }
            process(intent, currentIsCalculation = false)
        }
    }

    @Test
    fun `when_two_decimal_digits_entered_then_further_digits_are_ignored`() {
        val controller = newController()

        controller.tapAll("10.111111")

        assertThat(controller.input.value).isEqualTo("10.11")
    }

    @Test
    fun `when_one_decimal_digit_entered_then_a_zero_can_be_added_as_second_digit`() {
        val controller = newController()

        controller.tapAll("10.10")

        assertThat(controller.input.value).isEqualTo("10.10")
    }

    @Test
    fun `when_calculation_segment_has_two_decimals_then_further_digits_are_ignored`() {
        val controller = newController()

        controller.tapAll("5+3.14159")

        assertThat(controller.input.value).isEqualTo("5+3.14")
    }
}
