@file:OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)

package com.serranoie.app.minus.presentation.ui.settings.features

import android.text.format.DateUtils
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FabPosition
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LargeTopAppBar
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MediumExtendedFloatingActionButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.TopAppBarScrollBehavior
import androidx.compose.material3.rememberTopAppBarState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import com.serranoie.app.minus.R
import com.serranoie.app.minus.domain.notification.ActiveRuleMatch
import com.serranoie.app.minus.domain.notification.NotificationAppGroups
import com.serranoie.app.minus.domain.notification.NotificationRule
import com.serranoie.app.minus.domain.notification.RuleTestResult
import com.serranoie.app.minus.domain.notification.SignedAmount
import com.serranoie.app.minus.presentation.ui.theme.MinusTheme
import com.serranoie.app.minus.presentation.ui.theme.component.CustomPaddedListItem
import com.serranoie.app.minus.presentation.ui.theme.component.PaddedListGroup
import com.serranoie.app.minus.presentation.ui.theme.component.PaddedListItemPosition
import com.serranoie.app.minus.presentation.ui.theme.component.SettingsToggleItem
import java.math.BigDecimal

@Composable
fun NotificationScanScreen(
    state: NotificationScanUiState,
    onEnabledToggle: () -> Unit,
    onAppToggle: (String) -> Unit,
    onQueryChange: (String) -> Unit,
    onOpenAccessSettings: () -> Unit,
    rules: NotificationRulesUiState = NotificationRulesUiState(),
    onSaveRule: (NotificationRuleDraft, String?) -> Unit = { _, _ -> },
    onOpenApp: (String?) -> Unit = {},
    onSetAppEnabled: (String?, Boolean) -> Unit = { _, _ -> },
    onRefreshRules: () -> Unit = {},
    onBack: () -> Unit,
) {
    val scrollBehavior = TopAppBarDefaults.exitUntilCollapsedScrollBehavior(
        rememberTopAppBarState()
    )
    val haptic = LocalHapticFeedback.current
    var editing by remember { mutableStateOf<EditingRule?>(null) }

    val current = editing
    if (current != null) {
        NotificationRuleBottomSheet(
            editing = current,
            apps = rules.apps,
            onSave = { draft ->
                onSaveRule(draft, current.id)
                editing = null
            },
            onCancel = { editing = null },
            currencyCode = rules.currencyCode,
            denyWords = rules.denyWords,
        )
    }

    Scaffold(
        modifier = Modifier.nestedScroll(scrollBehavior.nestedScrollConnection),
        topBar = { NotificationScanTopBar(onBack, scrollBehavior) },
        floatingActionButtonPosition = FabPosition.Center,
        floatingActionButton = {
            MediumExtendedFloatingActionButton(
                onClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    editing = EditingRule(id = null, draft = NotificationRuleDraft())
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
        ) {
            if (!state.accessGranted) {
                item {
                    PaddedListGroup(
                        title = stringResource(R.string.notification_scan_access_title)
                    ) {
                        CustomPaddedListItem(position = PaddedListItemPosition.Single) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = stringResource(R.string.notification_scan_access_missing),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                                Spacer(modifier = Modifier.height(12.dp))
                                Button(
                                    onClick = onOpenAccessSettings,
                                    modifier = Modifier.testTag("NotificationScanAccessButton"),
                                ) {
                                    Text(
                                        text = stringResource(R.string.notification_scan_access_button)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            item {
                PaddedListGroup {
                    SettingsToggleItem(
                        icon = Icons.Rounded.NotificationsActive,
                        title = stringResource(R.string.notification_scan_enable_title),
                        description = stringResource(R.string.notification_scan_enable_description),
                        checked = state.enabled,
                        onToggle = {
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            onEnabledToggle()
                        },
                        position = PaddedListItemPosition.Single,
                        label = stringResource(R.string.settings_feature_experimental_label),
                        modifier = Modifier.testTag("NotificationScanEnable"),
                    )
                }
            }

            item {
                Text(
                    text = stringResource(R.string.notification_rules_title),
                    style = MaterialTheme.typography.labelLargeEmphasized,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(start = 20.dp, top = 16.dp, bottom = 4.dp),
                )
            }

            notificationAppGroupItems(
                groups = NotificationAppGroups.build(rules.rules),
                apps = rules.apps,
                lastSeen = rules.lastSeen,
                onOpenApp = {
                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    onOpenApp(it)
                },
                onSetAppEnabled = { pkg, enabled ->
                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    onSetAppEnabled(pkg, enabled)
                },
            )

            item {
                Button(
                    onClick = onRefreshRules,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.secondary,
                        contentColor = MaterialTheme.colorScheme.onSecondary,
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 8.dp),
                ) {
                    Text(
                        text = stringResource(R.string.notification_rules_refresh),
                        style = MaterialTheme.typography.labelSmallEmphasized
                    )
                }
            }

            currentNotificationCheckItems(
                check = rules.currentCheck,
                apps = rules.apps,
                currencyCode = rules.currencyCode,
            )


            item { Spacer(modifier = Modifier.height(24.dp)) }
        }
    }
}

@Composable
private fun NotificationScanTopBar(
    onBack: () -> Unit,
    scrollBehavior: TopAppBarScrollBehavior,
) {
    LargeTopAppBar(
        title = {
            Text(
                text = stringResource(R.string.notification_scan_screen_title),
                style = MaterialTheme.typography.titleLargeEmphasized,
            )
        },
        navigationIcon = {
            IconButton(onClick = onBack) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = stringResource(R.string.back),
                )
            }
        },
        colors = TopAppBarDefaults.topAppBarColors(
            containerColor = MaterialTheme.colorScheme.surface,
            titleContentColor = MaterialTheme.colorScheme.onSurface,
        ),
        scrollBehavior = scrollBehavior,
    )
}


internal fun LazyListScope.currentNotificationCheckItems(
    check: CurrentNotificationCheck?,
    apps: List<ScannableApp>,
    currencyCode: String,
) {
    if (check == null) return
    if (!check.listenerConnected) {
        item { CheckMessage(stringResource(R.string.notification_rules_refresh_disconnected)) }
        return
    }

    items(check.matches, key = { "${it.ruleId}|${it.sourcePackage}" }) { match ->
        val isFirst = match == check.matches.first()
        val isLast = match == check.matches.last()

        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 1.dp),
            shape = when {
                isFirst && isLast -> MaterialTheme.shapes.extraLarge
                isFirst -> RoundedCornerShape(
                    topStart = 18.dp,
                    topEnd = 18.dp,
                    bottomStart = 4.dp,
                    bottomEnd = 4.dp
                )

                isLast -> RoundedCornerShape(
                    topStart = 4.dp,
                    topEnd = 4.dp,
                    bottomStart = 18.dp,
                    bottomEnd = 18.dp
                )

                else -> RoundedCornerShape(4.dp)
            },
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (match.sourcePackage != null) {
                    AppIcon(packageName = match.sourcePackage, size = 32.dp)
                } else {
                    Box(modifier = Modifier.size(32.dp), contentAlignment = Alignment.Center) {
                        Icon(Icons.Rounded.Apps, contentDescription = null)
                    }
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = appLabel(match.sourcePackage, apps),
                            style = MaterialTheme.typography.bodyMediumEmphasized,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Text(
                        text = testResultText(
                            RuleTestResult(matches = true, amount = match.amount),
                            currencyCode,
                            match.amount?.isIncome == true
                        ),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}

@PreviewLightDark
@Composable
private fun NotificationScanScreenPreview() {
    val now = System.currentTimeMillis()
    val apps = listOf(
        "com.android.vending" to "Google Play Store",
        "com.samsung.android.app.essentials" to "Essentials",
        "com.facebook.katana" to "Facebook",
    )
    MinusTheme {
        NotificationScanScreen(
            state = NotificationScanUiState(
                accessGranted = true,
                enabled = true,
                apps = apps.map { (pkg, label) -> ScannableApp(pkg, label) },
                loadingApps = false,
            ),
            rules = NotificationRulesUiState(
                rules = apps.mapIndexed { index, (pkg, _) ->
                    NotificationRule(
                        id = pkg,
                        sourcePackage = pkg,
                        containsText = "payment",
                        enabled = index % 3 != 2,
                    )
                },
                apps = apps.map { (pkg, label) -> ScannableApp(pkg, label) },
                loadingApps = false,
                lastSeen = apps.mapIndexed { index, (pkg, _) ->
                    pkg to now - (index + 1) * 7 * DateUtils.MINUTE_IN_MILLIS
                }.toMap(),
                currentCheck = CurrentNotificationCheck(
                    listenerConnected = true,
                    matches = listOf(
                        ActiveRuleMatch(
                            ruleId = apps[0].first,
                            sourcePackage = apps[0].first,
                            amount = SignedAmount(BigDecimal("9.99"), isIncome = false),
                        ),
                        ActiveRuleMatch(
                            ruleId = apps[1].first,
                            sourcePackage = apps[1].first,
                            amount = SignedAmount(BigDecimal("250.00"), isIncome = true),
                        ),
                        ActiveRuleMatch(
                            ruleId = apps[2].first,
                            sourcePackage = apps[2].first,
                            amount = null,
                        ),
                    ),
                ),
            ),
            onEnabledToggle = {},
            onAppToggle = {},
            onQueryChange = {},
            onOpenAccessSettings = {},
            onBack = {},
        )
    }
}
