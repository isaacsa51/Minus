package com.serranoie.app.minus.presentation.ui.settings.features

import android.text.format.DateUtils
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FabPosition
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MediumExtendedFloatingActionButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.serranoie.app.minus.R
import com.serranoie.app.minus.domain.notification.NotificationAppGroup
import com.serranoie.app.minus.domain.notification.NotificationAppGroups
import com.serranoie.app.minus.domain.notification.NotificationRule
import com.serranoie.app.minus.domain.notification.RuleAction
import com.serranoie.app.minus.domain.notification.RuleKind
import com.serranoie.app.minus.presentation.ui.theme.MinusTheme
import com.serranoie.app.minus.presentation.ui.theme.component.CustomPaddedListItem
import com.serranoie.app.minus.presentation.ui.theme.component.PaddedListItemPosition

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun NotificationAppRulesScreen(
    sourcePackage: String?,
    state: NotificationRulesUiState,
    onSave: (NotificationRuleDraft, String?) -> Unit,
    onToggleRule: (String, Boolean) -> Unit,
    onDeleteRule: (String) -> Unit,
    onSetAppEnabled: (String?, Boolean) -> Unit,
    initiallyExpanded: Boolean = true,
) {
    val haptic = LocalHapticFeedback.current
    var editing by remember { mutableStateOf<EditingRule?>(null) }

    val current = editing
    if (current != null) {
        NotificationRuleBottomSheet(
            editing = current,
            apps = state.apps,
            onSave = { draft ->
                onSave(draft, current.id)
                editing = null
            },
            onCancel = { editing = null },
            currencyCode = state.currencyCode,
            denyWords = state.denyWords,
        )
    }

    val appRules = remember(state.rules, sourcePackage) {
        state.rules.filter { it.sourcePackage == sourcePackage }
    }
    val appName = appLabel(sourcePackage, state.apps)

    Scaffold(
        floatingActionButtonPosition = FabPosition.Center,
        floatingActionButton = {
            MediumExtendedFloatingActionButton(
                onClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    editing = EditingRule(
                        id = null,
                        draft = NotificationRuleDraft(sourcePackage = sourcePackage)
                    )
                },
                icon = { Icon(Icons.Rounded.Add, contentDescription = null) },
                text = {
                    Text(
                        stringResource(R.string.notification_rules_create),
                        style = MaterialTheme.typography.titleMediumEmphasized
                    )
                },
            )
        },
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 96.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            item {
                AppHeader(sourcePackage = sourcePackage, name = appName)
            }
            item {
                AllNotificationsRow(
                    appName = appName,
                    checked = appRules.any { it.enabled },
                    onToggle = {
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        onSetAppEnabled(sourcePackage, it)
                    },
                )
            }
            item {
                Text(
                    text = stringResource(R.string.notification_rules_categories),
                    style = MaterialTheme.typography.labelLargeEmphasized,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(start = 4.dp, top = 16.dp, bottom = 4.dp),
                )
            }
            item {
                RuleKindSection(
                    title = stringResource(R.string.notification_rules_expenses),
                    rules = NotificationAppGroups.ofKind(appRules, RuleKind.EXPENSE),
                    initiallyExpanded = initiallyExpanded,
                    onEdit = { rule ->
                        editing = EditingRule(id = rule.id, draft = rule.toDraft())
                    },
                    onToggle = { id, enabled ->
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        onToggleRule(id, enabled)
                    },
                    onDelete = onDeleteRule,
                )
            }
            item {
                RuleKindSection(
                    title = stringResource(R.string.notification_rules_incomes),
                    rules = NotificationAppGroups.ofKind(appRules, RuleKind.INCOME),
                    initiallyExpanded = initiallyExpanded,
                    onEdit = { rule ->
                        editing = EditingRule(id = rule.id, draft = rule.toDraft())
                    },
                    onToggle = { id, enabled ->
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        onToggleRule(id, enabled)
                    },
                    onDelete = onDeleteRule,
                )
            }
        }
    }
}

private fun NotificationRule.toDraft(): NotificationRuleDraft = NotificationRuleDraft(
    sourcePackage = sourcePackage,
    containsText = containsText,
    cardEnding = cardEnding,
    action = action,
    kind = kind,
)

@Composable
private fun AppHeader(sourcePackage: String?, name: String) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 16.dp, bottom = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        if (sourcePackage != null) {
            AppIcon(packageName = sourcePackage, size = 96.dp)
        } else {
            Icon(Icons.Rounded.Apps, contentDescription = null, modifier = Modifier.size(96.dp))
        }
        Spacer(modifier = Modifier.height(12.dp))
        Text(
            text = name,
            style = MaterialTheme.typography.headlineSmallEmphasized,
            textAlign = TextAlign.Center,
        )

        Spacer(modifier = Modifier.height(16.dp))
    }
}

@Composable
private fun AllNotificationsRow(appName: String, checked: Boolean, onToggle: (Boolean) -> Unit) {
    CustomPaddedListItem(
        onClick = { onToggle(!checked) },
        position = PaddedListItemPosition.Single,
        rowModifier = Modifier.toggleable(
            value = checked,
            onValueChange = onToggle,
            role = Role.Switch
        ),
        background = if (checked) MaterialTheme.colorScheme.secondaryContainer else MaterialTheme.colorScheme.surfaceContainer,
        contentColor = if (checked) MaterialTheme.colorScheme.onSecondaryContainer else MaterialTheme.colorScheme.onSurfaceVariant,
        customShape = if (checked) RoundedCornerShape(percent = 50) else null,
    ) {
        Text(
            text = stringResource(R.string.notification_rules_all_from, appName),
            style = MaterialTheme.typography.bodyLarge.copy(lineHeight = 16.sp),
            fontWeight = FontWeight.Black,
            modifier = Modifier
                .padding(4.dp)
                .weight(1f),
        )
        Spacer(modifier = Modifier.width(12.dp))
        Switch(checked = checked, onCheckedChange = null)
    }
}

@Composable
private fun RuleKindSection(
    title: String,
    rules: List<NotificationRule>,
    onEdit: (NotificationRule) -> Unit,
    onToggle: (String, Boolean) -> Unit,
    onDelete: (String) -> Unit,
    initiallyExpanded: Boolean,
) {
    var expanded by rememberSaveable { mutableStateOf(initiallyExpanded) }
    val chevron by animateFloatAsState(if (expanded) 180f else 0f, label = "ruleKindChevron")

    Column {
        CustomPaddedListItem(
            onClick = { expanded = !expanded },
            position = if (expanded) PaddedListItemPosition.First else PaddedListItemPosition.Single,
        ) {
            Column(
                modifier = Modifier
                    .padding(4.dp)
                    .weight(1f)
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.bodyLargeEmphasized,
                )
            }
            Icon(
                Icons.Rounded.KeyboardArrowDown,
                contentDescription = null,
                modifier = Modifier.rotate(chevron),
            )
        }
        AnimatedVisibility(visible = expanded) {
            Column(
                verticalArrangement = Arrangement.spacedBy(3.dp),
                modifier = Modifier.padding(top = 3.dp),
            ) {
                if (rules.isEmpty()) {
                    CustomPaddedListItem(position = PaddedListItemPosition.Last) {
                        Text(
                            text = stringResource(R.string.notification_rules_section_empty),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.weight(1f),
                        )
                    }
                } else {
                    rules.forEachIndexed { index, rule ->
                        RuleSegment(
                            rule = rule,
                            position = if (index == rules.lastIndex) PaddedListItemPosition.Last else PaddedListItemPosition.Middle,
                            onEdit = { onEdit(rule) },
                            onToggle = { onToggle(rule.id, it) },
                            onDelete = { onDelete(rule.id) },
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun RuleSegment(
    rule: NotificationRule,
    position: PaddedListItemPosition,
    onEdit: () -> Unit,
    onToggle: (Boolean) -> Unit,
    onDelete: () -> Unit,
) {
    val background by animateColorAsState(
        if (rule.enabled) MaterialTheme.colorScheme.secondaryContainer else MaterialTheme.colorScheme.surfaceContainer,
        label = "ruleSegmentBackground",
    )
    val contentColor by animateColorAsState(
        if (rule.enabled) MaterialTheme.colorScheme.onSecondaryContainer else MaterialTheme.colorScheme.onSurfaceVariant,
        label = "ruleSegmentContent",
    )
    CustomPaddedListItem(
        onClick = { onToggle(!rule.enabled) },
        position = position,
        background = background,
        contentColor = contentColor,
    ) {
        RuleSegmentMenu(onEdit = onEdit, onDelete = onDelete)
        Text(
            text = ruleSummary(rule),
            style = MaterialTheme.typography.bodyLarge,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )
        Spacer(modifier = Modifier.width(12.dp))
        Switch(
            checked = rule.enabled,
            onCheckedChange = onToggle,
        )
    }
}

@Composable
private fun RuleSegmentMenu(onEdit: () -> Unit, onDelete: () -> Unit) {
    var open by remember { mutableStateOf(false) }
    val haptic = LocalHapticFeedback.current
    Box {
        IconButton(onClick = {
            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
            open = true
        }) {
            Icon(
                Icons.Rounded.MoreVert,
                contentDescription = stringResource(R.string.notification_rules_more),
            )
        }
        DropdownMenu(
            expanded = open,
            onDismissRequest = { open = false },
            containerColor = Color.Transparent,
            tonalElevation = 0.dp,
            shadowElevation = 0.dp,
        ) {
            RuleMenuItem(
                position = PaddedListItemPosition.First,
                icon = Icons.Rounded.Edit,
                label = stringResource(R.string.notification_rules_edit),
                onClick = {
                    open = false
                    onEdit()
                },
            )
            RuleMenuItem(
                position = PaddedListItemPosition.Last,
                icon = Icons.Rounded.Delete,
                label = stringResource(R.string.notification_rules_delete),
                onClick = {
                    open = false
                    onDelete()
                },
            )
        }
    }
}

@Composable
private fun RuleMenuItem(
    position: PaddedListItemPosition,
    icon: ImageVector,
    label: String,
    onClick: () -> Unit,
) {
    CustomPaddedListItem(
        onClick = onClick,
        position = position,
        modifier = Modifier.padding(vertical = 0.5.dp),
        background = MaterialTheme.colorScheme.surfaceContainerHigh,
        contentColor = MaterialTheme.colorScheme.onSurface,
    ) {
        Icon(icon, contentDescription = null)
        Spacer(modifier = Modifier.width(12.dp))
        Text(text = label, style = MaterialTheme.typography.bodyLarge)
    }
}

internal fun LazyListScope.notificationAppGroupItems(
    groups: List<NotificationAppGroup>,
    apps: List<ScannableApp>,
    lastSeen: Map<String, Long>,
    onOpenApp: (String?) -> Unit,
    onSetAppEnabled: (String?, Boolean) -> Unit,
) {
    if (groups.isEmpty()) {
        item {
            Text(
                text = stringResource(R.string.notification_rules_empty),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp),
            )
        }
        return
    }
    val sorted = groups.sortedByDescending { group ->
        group.sourcePackage?.let { lastSeen[it] } ?: 0L
    }
    items(sorted, key = { it.sourcePackage ?: "any" }) { group ->
        NotificationAppGroupRow(
            modifier = Modifier.padding(horizontal = 16.dp),
            group = group,
            appName = appLabel(group.sourcePackage, apps),
            lastSeenAt = group.sourcePackage?.let { lastSeen[it] },
            onOpen = { onOpenApp(group.sourcePackage) },
            onToggle = { onSetAppEnabled(group.sourcePackage, it) },
        )
    }
}

@Composable
private fun NotificationAppGroupRow(
    modifier: Modifier,
    group: NotificationAppGroup,
    appName: String,
    lastSeenAt: Long?,
    onOpen: () -> Unit,
    onToggle: (Boolean) -> Unit,
) {
    val time = lastSeenAt?.let {
        DateUtils.getRelativeTimeSpanString(
            it,
            System.currentTimeMillis(),
            DateUtils.MINUTE_IN_MILLIS
        ).toString()
    } ?: stringResource(R.string.notification_rules_never_seen)

    CustomPaddedListItem(
        modifier = Modifier.padding(horizontal = 16.dp, vertical = 3.dp),
        position = PaddedListItemPosition.Single,
        background = MaterialTheme.colorScheme.surfaceContainer,
        contentColor = MaterialTheme.colorScheme.onSurface,
    ) {
        Row(
            modifier = Modifier
                .weight(1f)
                .clickable(onClick = onOpen),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (group.sourcePackage != null) {
                AppIcon(packageName = group.sourcePackage)
            } else {
                Box(modifier = Modifier.size(40.dp), contentAlignment = Alignment.Center) {
                    Icon(Icons.Rounded.Apps, contentDescription = null)
                }
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = appName,
                    style = MaterialTheme.typography.bodyLargeEmphasized,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = time,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Icon(
                Icons.Rounded.ChevronRight,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        VerticalDivider(
            modifier = Modifier.size(width = 1.dp, height = 32.dp),
            color = MaterialTheme.colorScheme.outline.copy(alpha = 0.5f),
        )
        Row(
            modifier = Modifier
                .padding(start = 12.dp)
                .toggleable(value = group.enabled, onValueChange = onToggle, role = Role.Switch),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Switch(checked = group.enabled, onCheckedChange = null)
        }
    }
}

@Preview
@Composable
private fun NotificationAppRulesScreenPreview() {
    MinusTheme {
        NotificationAppRulesScreen(
            sourcePackage = "com.example.app",
            state = NotificationRulesUiState(
                rules = listOf(
                    NotificationRule(
                        id = "1",
                        sourcePackage = "com.example.app",
                        containsText = "Payment",
                        cardEnding = "1234",
                        action = RuleAction.REMIND_TO_DEDUCT,
                        kind = RuleKind.EXPENSE,
                        enabled = true,
                    ),
                    NotificationRule(
                        id = "2",
                        sourcePackage = "com.example.app",
                        containsText = "Salary",
                        cardEnding = "",
                        action = RuleAction.AUTO_SAVE,
                        kind = RuleKind.INCOME,
                        enabled = false,
                    )
                ),
                apps = listOf(
                    ScannableApp(
                        packageName = "com.example.app",
                        label = "Example App",
                    )
                ),
                loadingApps = false,
                currencyCode = "USD",
                denyWords = emptyList(),
            ),
            onSave = { _, _ -> },
            onToggleRule = { _, _ -> },
            onDeleteRule = {},
            onSetAppEnabled = { _, _ -> },
            initiallyExpanded = true,
        )
    }
}

@Composable
private fun ruleSummary(rule: NotificationRule): String {
    val filter =
        rule.containsText.trim().ifBlank { stringResource(R.string.notification_rules_anything) }
    val quoted = stringResource(R.string.notification_rules_summary_filter, filter)
    val head = if (rule.cardEnding.isBlank()) {
        quoted
    } else {
        "$quoted ${
            stringResource(
                R.string.notification_rules_summary_ending,
                rule.cardEnding.trim()
            )
        }"
    }
    val action = when (rule.action) {
        RuleAction.REMIND_TO_DEDUCT -> stringResource(R.string.notification_rules_summary_remind)
        RuleAction.AUTO_SAVE -> stringResource(R.string.notification_rules_summary_auto)
    }
    return "$head, $action"
}
