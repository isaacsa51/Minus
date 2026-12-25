package com.serranoie.app.minus.presentation.ui.theme.component.numpad

import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Backspace
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Done
import androidx.compose.material3.ButtonGroupDefaults
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.ToggleButton
import androidx.compose.material3.ToggleButtonDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.serranoie.app.minus.R
import com.serranoie.app.minus.presentation.ui.theme.MinusTheme
import com.serranoie.app.minus.presentation.util.font.format.getFloatDivider
import com.serranoie.app.minus.presentation.util.font.format.join
import com.serranoie.app.minus.presentation.util.font.format.tryConvertStringToNumber

fun restingNumpadRows(calculatorLayout: Boolean, hasHardKeyboard: Boolean): Int =
    if (calculatorLayout && !hasHardKeyboard) 5 else 4

fun isAddingToBudget(input: String): Boolean = input.startsWith('+')

fun withBudgetSign(input: String, adding: Boolean): String {
    val body = input.removePrefix("+").removePrefix("-")
    return if (adding) "+$body" else body
}

@Composable
internal fun ColumnScope.CalculatorNumpadLayout(
    editorState: EditorState,
    isCalculation: Boolean,
    backspaceIcon: ImageVector,
    onNumberInput: (Int) -> Unit,
    onDotInput: () -> Unit,
    onOperatorInput: (Char) -> Unit,
    onEqualsInput: () -> Unit,
    onBackspace: () -> Unit,
    onBackspaceLongPress: () -> Unit,
    onDelete: () -> Unit,
    onApply: () -> Unit,
    onApplyLongPress: (() -> Unit)?,
    numberHintAnchorModifier: Modifier,
    applyHintAnchorModifier: Modifier,
) {
    val haptic = LocalHapticFeedback.current
    val tap = HapticFeedbackType.TextHandleMove
    val scanReceiptLabel = stringResource(R.string.receipt_scan_button)
    val targetIsDelete = remember(editorState.rawSpentValue, editorState.mode, isCalculation) {
        !isCalculation && editorState.mode == EditMode.EDIT &&
                tryConvertStringToNumber(editorState.rawSpentValue).join(third = false).let {
                    it == "0" || it == "0." || it == "0.0"
                }
    }

    Column(Modifier.fillMaxWidth().weight(1f).padding(top = BUTTON_GAP)) {
        ExpandableRow(
            itemCount = 4,
            modifier = Modifier.fillMaxWidth().weight(1f),
        ) { index, source ->
            when (index) {
                0 -> NumpadButton(
                    modifier = Modifier.padding(BUTTON_GAP),
                    type = NumpadButtonType.OPERATOR,
                    text = "=",
                    interactionSource = source,
                    onClick = { onEqualsInput(); haptic.performHapticFeedback(tap) },
                )

                1 -> OperatorButton('(', source, onOperatorInput, label = "( )")
                2 -> OperatorButton('%', source, onOperatorInput)
                else -> OperatorButton('÷', source, onOperatorInput)
            }
        }

        listOf(listOf(7, 8, 9) to '×', listOf(4, 5, 6) to '-', listOf(1, 2, 3) to '+').forEach { (digits, operator) ->
            ExpandableRow(
                itemCount = 4,
                modifier = Modifier.fillMaxWidth().weight(1f),
            ) { index, source ->
                if (index == 3) {
                    OperatorButton(operator, source, onOperatorInput)
                } else {
                    val digit = digits[index]
                    NumpadButton(
                        modifier = Modifier
                            .padding(BUTTON_GAP)
                            .then(if (digit == 5) numberHintAnchorModifier else Modifier),
                        text = digit.toString(),
                        interactionSource = source,
                        onClick = { onNumberInput(digit); haptic.performHapticFeedback(tap) },
                    )
                }
            }
        }

        val bottomKeys = "0.<="
        ExpandableRow(
            itemCount = bottomKeys.length,
            modifier = Modifier.fillMaxWidth().weight(1f),
        ) { index, source ->
            when (bottomKeys[index]) {
                '0' -> NumpadButton(
                    modifier = Modifier.padding(BUTTON_GAP),
                    text = "0",
                    interactionSource = source,
                    onClick = { onNumberInput(0); haptic.performHapticFeedback(tap) },
                )

                '.' -> NumpadButton(
                    modifier = Modifier.padding(BUTTON_GAP),
                    text = getFloatDivider(),
                    interactionSource = source,
                    onClick = { onDotInput(); haptic.performHapticFeedback(tap) },
                )

                '<' -> NumpadButton(
                    modifier = Modifier.padding(BUTTON_GAP),
                    type = NumpadButtonType.TERTIARY,
                    icon = backspaceIcon,
                    interactionSource = source,
                    onClick = { onBackspace(); haptic.performHapticFeedback(tap) },
                    onLongClick = {
                        onBackspaceLongPress()
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    },
                )

                else -> NumpadButton(
                    modifier = Modifier
                        .padding(BUTTON_GAP)
                        .then(if (!targetIsDelete) applyHintAnchorModifier else Modifier),
                    type = if (targetIsDelete) NumpadButtonType.DELETE else NumpadButtonType.PRIMARY,
                    icon = when {
                        targetIsDelete -> Icons.Default.Delete
                        isCalculation -> Icons.Default.Done
                        else -> Icons.Default.Check
                    },
                    interactionSource = source,
                    onClick = {
                        if (targetIsDelete) onDelete() else onApply()
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    },
                    onLongClick = onApplyLongPress?.takeUnless { targetIsDelete }?.let { scan ->
                        {
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            scan()
                        }
                    },
                    onLongClickLabel = scanReceiptLabel.takeUnless { targetIsDelete || onApplyLongPress == null },
                )
            }
        }
    }
}

@Composable
private fun RowScope.OperatorButton(
    operator: Char,
    source: MutableInteractionSource,
    onOperatorInput: (Char) -> Unit,
    label: String = operator.toString(),
) {
    val haptic = LocalHapticFeedback.current
    NumpadButton(
        modifier = Modifier.padding(BUTTON_GAP),
        type = NumpadButtonType.OPERATOR,
        text = label,
        interactionSource = source,
        onClick = {
            onOperatorInput(operator)
            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        },
    )
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun BudgetSignToggle(
    adding: Boolean,
    onSelected: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    val haptic = LocalHapticFeedback.current
    val labels = listOf(
        false to stringResource(R.string.numpad_budget_subtract),
        true to stringResource(R.string.numpad_budget_add),
    )
    Row(modifier, horizontalArrangement = Arrangement.spacedBy(ButtonGroupDefaults.ConnectedSpaceBetween)) {
        labels.forEachIndexed { index, (value, description) ->
            ToggleButton(
                checked = adding == value,
                onCheckedChange = {
                    if (adding != value) {
                        onSelected(value)
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    }
                },
                modifier = Modifier
                    .height(40.dp)
                    .width(56.dp)
                    .semantics { contentDescription = description },
                colors = ToggleButtonDefaults.toggleButtonColors(
                    containerColor = MaterialTheme.colorScheme.surface,
                    contentColor = MaterialTheme.colorScheme.onSurface,
                ),
                shapes = if (index == 0) {
                    ButtonGroupDefaults.connectedLeadingButtonShapes()
                } else {
                    ButtonGroupDefaults.connectedTrailingButtonShapes()
                },
            ) {
                Icon(
                    imageVector = if (value) Icons.Rounded.Add else Icons.Rounded.Remove,
                    contentDescription = null,
                    modifier = Modifier.size(ToggleButtonDefaults.IconSize),
                )
            }
        }
    }
}

@Preview(showBackground = true, widthDp = 393, heightDp = 420)
@Composable
private fun CalculatorNumpadLayoutPreview() {
    MinusTheme {
        Surface(modifier = Modifier.fillMaxSize()) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 14.dp),
            ) {
                CalculatorNumpadLayout(
                    editorState = EditorState(
                        mode = EditMode.ADD,
                        rawSpentValue = "123",
                        stage = EditStage.EDIT_SPENT,
                        currentSpent = "123",
                        currentComment = "",
                        editedTransaction = null,
                    ),
                    isCalculation = false,
                    backspaceIcon = Icons.AutoMirrored.Rounded.Backspace,
                    onNumberInput = {},
                    onDotInput = {},
                    onOperatorInput = {},
                    onEqualsInput = {},
                    onBackspace = {},
                    onBackspaceLongPress = {},
                    onDelete = {},
                    onApply = {},
                    onApplyLongPress = null,
                    numberHintAnchorModifier = Modifier,
                    applyHintAnchorModifier = Modifier,
                )
            }
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun BudgetSignTogglePreview() {
    MinusTheme {
        Surface {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                BudgetSignToggle(adding = false, onSelected = {})
                BudgetSignToggle(adding = true, onSelected = {})
            }
        }
    }
}
