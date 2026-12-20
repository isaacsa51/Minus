package com.serranoie.app.minus.presentation.ui.settings.appearance

import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CreditCard
import androidx.compose.material.icons.rounded.EditCalendar
import androidx.compose.material.icons.rounded.ManageHistory
import androidx.compose.material.icons.rounded.Savings
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.LocalMinimumInteractiveComponentSize
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.serranoie.app.minus.R
import com.serranoie.app.minus.domain.model.PillAction
import com.serranoie.app.minus.domain.model.PillLayout
import com.serranoie.app.minus.presentation.ui.editor.PillActionRow
import com.serranoie.app.minus.presentation.ui.history.edit.TransactionDateTimeRow
import com.serranoie.app.minus.presentation.ui.settings.SettingsUiState
import com.serranoie.app.minus.presentation.ui.theme.component.FlexibleListGroup
import com.serranoie.app.minus.presentation.ui.theme.component.PaddedListGroup
import com.serranoie.app.minus.presentation.ui.theme.component.PaddedListItemPosition
import com.serranoie.app.minus.presentation.ui.theme.component.SettingsToggleItem
import java.text.NumberFormat
import java.time.LocalDate
import java.time.LocalTime
import java.util.Locale

@Composable
internal fun PillPreview(state: SettingsUiState) {
    val layout = state.pillLayout
        .let { if (state.isCreditQuickToggleEnabled) it else it.without(PillAction.CREDIT) }
        .let { if (state.hasSavingsPockets) it else it.without(PillAction.SAVINGS) }
    var setAside by remember { mutableStateOf(false) }
    var credit by remember { mutableStateOf(true) }
    var recurring by remember { mutableStateOf(false) }
    val pillAmount =
        remember { NumberFormat.getCurrencyInstance(Locale.US).format(MOCK_PILL_AMOUNT) }

    Column(Modifier
        .animateContentSize()
        .testTag("PillLayoutPreview")) {
        Row(Modifier.height(48.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .padding(end = 8.dp)
                    .animateContentSize()
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primaryContainer),
                contentAlignment = Alignment.Center,
            ) {
                Box(
                    Modifier
                        .align(Alignment.CenterStart)
                        .fillMaxHeight()
                        .fillMaxWidth(MOCK_PILL_PROGRESS)
                        .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.35f))
                )
                Text(
                    text = pillAmount,
                    style = MaterialTheme.typography.titleMediumEmphasized,
                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                    maxLines = 1,
                )
            }
            PillActionRow(
                layout = layout,
                isSetAsideEnabled = setAside,
                isCreditEnabled = credit,
                isRecurrentEnabled = recurring,
                onSetAsideToggle = { setAside = it },
                onCreditToggle = { credit = it },
                onRecurrentToggle = { recurring = it },
            )
        }
        if (state.isEntryDateTimePickerEnabled) {
            TransactionDateTimeRow(
                date = PREVIEW_DATE,
                time = PREVIEW_TIME,
                onDateClick = {},
                onTimeClick = {},
                today = PREVIEW_DATE,
                fillWidth = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 12.dp),
            )
        }
    }
}

@Composable
internal fun PillOptions(
    state: SettingsUiState,
    onPresetSelected: (Int) -> Unit,
    onActionToggle: (PillAction) -> Unit,
    onEntryDateTimePickerToggle: () -> Unit,
    onCreditQuickToggle: () -> Unit = {},
    onCreatePocketClick: () -> Unit = {},
) {
    val layout = state.pillLayout
    Column {
        FlexibleListGroup {
            Column(Modifier
                .selectableGroup()
                .padding(vertical = 8.dp)) {
                PillLayout.PRESETS.forEachIndexed { index, preset ->
                    PresetRow(
                        index = index,
                        preview = preset.retain(layout.actions),
                        selected = layout.presetIndex == index,
                        onSelect = { onPresetSelected(index) },
                    )
                }
            }
        }

        PaddedListGroup(itemSpacing = 2.dp) {
            PillAction.entries.filter { it != PillAction.CREDIT }.forEachIndexed { index, action ->
                Column {
                    SettingsToggleItem(
                        icon = action.icon,
                        title = action.title(),
                        description = stringResource(action.descriptionFor(state)),
                        checked = action in layout.actions,
                        onToggle = { onActionToggle(action) },
                        position = if (index == 0) PaddedListItemPosition.First else PaddedListItemPosition.Middle,
                        modifier = Modifier.testTag("PillActionToggle_${action.name}"),
                        expandDescription = false,
                    )
                    if (action == PillAction.SAVINGS && !state.hasSavingsPockets) {
                        CompositionLocalProvider(LocalMinimumInteractiveComponentSize provides 0.dp) {
                            FilledTonalButton(
                                onClick = onCreatePocketClick,
                                shape = RoundedCornerShape(
                                    topStart = 4.dp,
                                    topEnd = 4.dp,
                                    bottomStart = 16.dp,
                                    bottomEnd = 16.dp,
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(top = 2.dp)
                                    .testTag("AppearanceCreatePocketButton"),
                            ) {
                                Text(
                                    text = stringResource(R.string.pockets_new),
                                    style = MaterialTheme.typography.labelLargeEmphasized,
                                )
                            }
                        }
                    }
                }
            }
            SettingsToggleItem(
                icon = Icons.Rounded.CreditCard,
                title = stringResource(R.string.settings_feature_credit_toggle_title),
                description = stringResource(R.string.settings_feature_credit_toggle_details),
                checked = state.isCreditQuickToggleEnabled,
                onToggle = onCreditQuickToggle,
                position = PaddedListItemPosition.Middle,
                modifier = Modifier.testTag("AppearanceCreditQuickToggleItem"),
                expandDescription = false,
            )
            SettingsToggleItem(
                icon = Icons.Rounded.EditCalendar,
                title = stringResource(R.string.settings_entry_date_time_title),
                description = stringResource(R.string.settings_entry_date_time_subtitle),
                checked = state.isEntryDateTimePickerEnabled,
                onToggle = onEntryDateTimePickerToggle,
                position = PaddedListItemPosition.Last,
                modifier = Modifier.testTag("AppearanceEntryDateTimeItem"),
                expandDescription = false,
            )
        }
    }
}

private fun PillAction.descriptionFor(state: SettingsUiState): Int = when {
    this == PillAction.SAVINGS && !state.hasSavingsPockets -> R.string.settings_pill_action_savings_needs_pocket
    else -> R.string.settings_pill_action_shown
}

private val PRESET_LABELS = listOf(
    R.string.settings_pill_layout_preset_payments_grouped,
    R.string.settings_pill_layout_preset_separate,
    R.string.settings_pill_layout_preset_payments_first,
    R.string.settings_pill_layout_preset_one_group,
)

private const val MOCK_PILL_AMOUNT = 14.28
private const val MOCK_PILL_PROGRESS = 0.35f
private val PREVIEW_DATE = LocalDate.of(2026, 1, 15)
private val PREVIEW_TIME = LocalTime.of(14, 30)

@Composable
private fun PresetRow(index: Int, preview: PillLayout, selected: Boolean, onSelect: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .selectable(selected = selected, role = Role.RadioButton, onClick = onSelect)
            .padding(horizontal = 16.dp, vertical = 8.dp)
            .testTag("PillLayoutPreset_$index"),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        RadioButton(selected = selected, onClick = null)
        Spacer(Modifier.width(12.dp))
        Text(
            text = stringResource(PRESET_LABELS[index]),
            style = MaterialTheme.typography.bodyLarge,
            modifier = Modifier.weight(1f),
        )
        Box(Modifier.height(40.dp)) {
            PillActionRow(
                layout = preview,
                isSetAsideEnabled = false,
                isCreditEnabled = false,
                isRecurrentEnabled = false,
                onSetAsideToggle = { onSelect() },
                onCreditToggle = { onSelect() },
                onRecurrentToggle = { onSelect() },
            )
        }
    }
}

private val PillAction.icon: ImageVector
    get() = when (this) {
        PillAction.SAVINGS -> Icons.Rounded.Savings
        PillAction.CREDIT -> Icons.Rounded.CreditCard
        PillAction.RECURRING -> Icons.Rounded.ManageHistory
    }

@Composable
private fun PillAction.title(): String = stringResource(
    when (this) {
        PillAction.SAVINGS -> R.string.pockets_set_aside
        PillAction.CREDIT -> R.string.settings_pill_action_credit
        PillAction.RECURRING -> R.string.settings_pill_action_recurring
    }
)
