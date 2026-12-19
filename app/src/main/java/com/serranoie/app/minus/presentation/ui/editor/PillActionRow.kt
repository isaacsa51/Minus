package com.serranoie.app.minus.presentation.ui.editor

import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.animateBounds
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CreditCard
import androidx.compose.material.icons.rounded.ManageHistory
import androidx.compose.material.icons.rounded.Savings
import androidx.compose.material3.ButtonGroupDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.PlainTooltip
import androidx.compose.material3.Text
import androidx.compose.material3.ToggleButton
import androidx.compose.material3.ToggleButtonDefaults
import androidx.compose.material3.ToggleButtonShapes
import androidx.compose.material3.TooltipAnchorPosition
import androidx.compose.material3.TooltipBox
import androidx.compose.material3.TooltipDefaults
import androidx.compose.material3.rememberTooltipState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.key
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.LookaheadScope
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.paneTitle
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.serranoie.app.minus.R
import com.serranoie.app.minus.domain.model.PillAction
import com.serranoie.app.minus.domain.model.PillLayout
import com.serranoie.app.minus.presentation.ui.tutorial.TutorialBoxState
import com.serranoie.app.minus.presentation.ui.tutorial.markForTutorial
import com.serranoie.app.minus.presentation.util.haptic.HapticUtil.performUIHaptic

private class PillActionSpec(
    val icon: ImageVector,
    val description: String,
    val checked: Boolean,
    val onCheckedChange: (Boolean) -> Unit,
    val tutorialIndex: Int?,
    val announced: Boolean,
)

@OptIn(ExperimentalSharedTransitionApi::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
internal fun PillActionRow(
    layout: PillLayout,
    isSetAsideEnabled: Boolean,
    isCreditEnabled: Boolean,
    isRecurrentEnabled: Boolean,
    onSetAsideToggle: (Boolean) -> Unit,
    onCreditToggle: (Boolean) -> Unit,
    onRecurrentToggle: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    tutorialBoxState: TutorialBoxState? = null,
) {
    val view = LocalView.current
    val setAsideDescription = stringResource(R.string.pockets_set_aside)
    val specOf: (PillAction) -> PillActionSpec? = { action ->
        when (action) {
            PillAction.SAVINGS -> PillActionSpec(
                icon = Icons.Rounded.Savings,
                description = setAsideDescription,
                checked = isSetAsideEnabled,
                onCheckedChange = { performUIHaptic(view); onSetAsideToggle(it) },
                tutorialIndex = null,
                announced = false,
            )
            PillAction.CREDIT -> PillActionSpec(
                icon = Icons.Rounded.CreditCard,
                description = "Credit card payment",
                checked = isCreditEnabled,
                onCheckedChange = { performUIHaptic(view); onCreditToggle(it) },
                tutorialIndex = 8,
                announced = true,
            )
            PillAction.RECURRING -> PillActionSpec(
                icon = Icons.Rounded.ManageHistory,
                description = "Recurrent payment",
                checked = isRecurrentEnabled,
                onCheckedChange = { performUIHaptic(view); onRecurrentToggle(it) },
                tutorialIndex = 4,
                announced = true,
            )
        }
    }

    val placed = layout.slots
        .map { slot -> slot.mapNotNull { action -> specOf(action)?.let { action to it } } }
        .filter { it.isNotEmpty() }

    LookaheadScope {
        Row(
            modifier = modifier.fillMaxHeight(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            placed.forEachIndexed { slotIndex, slot ->
                slot.forEachIndexed { index, (action, spec) ->
                    key(action) {
                        Box(
                            Modifier
                                .animateBounds(this@LookaheadScope)
                                .padding(
                                    start = when {
                                        index > 0 -> ButtonGroupDefaults.ConnectedSpaceBetween
                                        slotIndex > 0 -> 8.dp
                                        else -> 0.dp
                                    }
                                )
                                .fillMaxHeight()
                        ) {
                            PillActionButton(
                                spec = spec,
                                shapes = when {
                                    slot.size == 1 -> ToggleButtonDefaults.shapes()
                                    index == 0 -> ButtonGroupDefaults.connectedLeadingButtonShapes()
                                    index == slot.lastIndex -> ButtonGroupDefaults.connectedTrailingButtonShapes()
                                    else -> ButtonGroupDefaults.connectedMiddleButtonShapes()
                                },
                                tooltipAnchor = if (slot.size == 1) TooltipAnchorPosition.Below else TooltipAnchorPosition.Above,
                                tutorialBoxState = tutorialBoxState,
                            )
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun PillActionButton(
    spec: PillActionSpec,
    shapes: ToggleButtonShapes,
    tooltipAnchor: TooltipAnchorPosition,
    tutorialBoxState: TutorialBoxState?,
) {
    val button: @Composable () -> Unit = {
        ToggleButton(
            checked = spec.checked,
            onCheckedChange = spec.onCheckedChange,
            shapes = shapes,
            modifier = Modifier
                .fillMaxHeight()
                .let { m -> if (spec.announced) m.semantics { role = Role.RadioButton } else m }
                .let { m ->
                    if (tutorialBoxState != null && spec.tutorialIndex != null) {
                        m.markForTutorial(tutorialBoxState, index = spec.tutorialIndex)
                    } else {
                        m
                    }
                },
            colors = ToggleButtonDefaults.toggleButtonColors(
                containerColor = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.65f),
                checkedContainerColor = MaterialTheme.colorScheme.tertiary,
                contentColor = MaterialTheme.colorScheme.tertiary,
                checkedContentColor = MaterialTheme.colorScheme.onTertiary,
            ),
        ) {
            Icon(imageVector = spec.icon, contentDescription = spec.description)
        }
    }

    if (!spec.announced) {
        button()
        return
    }

    TooltipBox(
        positionProvider = TooltipDefaults.rememberTooltipPositionProvider(tooltipAnchor),
        tooltip = {
            PlainTooltip(
                modifier = Modifier.semantics {
                    liveRegion = LiveRegionMode.Assertive
                    paneTitle = spec.description
                }
            ) { Text(spec.description) }
        },
        state = rememberTooltipState(),
    ) {
        button()
    }
}
