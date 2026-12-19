@file:OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)

package com.serranoie.app.minus.presentation.ui.settings.features

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.composed
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.core.graphics.drawable.toBitmap
import com.serranoie.app.minus.R
import com.serranoie.app.minus.presentation.ui.theme.component.PaddedListItemPosition
import com.serranoie.app.minus.presentation.ui.theme.component.toShape
import com.serranoie.app.minus.domain.notification.NotificationRuleTester
import com.serranoie.app.minus.domain.notification.RuleAction
import com.serranoie.app.minus.domain.notification.RuleKind
import com.serranoie.app.minus.domain.notification.RuleTestResult
import com.serranoie.app.minus.presentation.ui.theme.MinusTheme
import com.serranoie.app.minus.presentation.ui.theme.labelMediumCondensed
import com.serranoie.app.minus.presentation.ui.theme.labelSmallCondensed
import com.serranoie.app.minus.presentation.util.font.format.formatCurrencySymbolOnly
import com.serranoie.app.minus.presentation.util.haptic.HapticUtil
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext

internal data class EditingRule(
    val id: String?,
    val draft: NotificationRuleDraft,
)

private enum class RuleToken { APP, ACTION }

private const val BANNER_ENTRY_DELAY_MS = 400L

private const val BANNER_ENTRY_STEP_MS = 90L

private fun Modifier.staggeredEntry(index: Int): Modifier = composed {
    val progress = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        delay(BANNER_ENTRY_DELAY_MS + index * BANNER_ENTRY_STEP_MS)
        progress.animateTo(1f, tween(durationMillis = 450, easing = FastOutSlowInEasing))
    }
    graphicsLayer {
        alpha = progress.value
        transformOrigin = TransformOrigin(0f, 0.5f)
        scaleX = 0.85f + 0.15f * progress.value
        translationX = (progress.value - 1f) * 48.dp.toPx()
    }
}

@Composable
internal fun NotificationRuleBottomSheetContent(
    editing: EditingRule,
    apps: List<ScannableApp>,
    onSave: (NotificationRuleDraft) -> Unit,
    currencyCode: String = "USD",
    denyWords: List<String> = emptyList(),
    initialSample: String = "",
) {
    var draft by remember { mutableStateOf(editing.draft) }
    var openToken by remember { mutableStateOf<RuleToken?>(null) }
    var sample by remember { mutableStateOf(initialSample) }
    var testing by remember { mutableStateOf(false) }
    val phraseFocus = remember { FocusRequester() }
    var filterOpen by remember {
        mutableStateOf(draft.containsText.isNotBlank() || draft.cardEnding.isNotBlank())
    }
    LaunchedEffect(filterOpen) {
        if (filterOpen && draft.containsText.isBlank()) {
            runCatching { phraseFocus.requestFocus() }
        }
    }
    val testResult = remember(draft, sample, currencyCode, denyWords) {
        sample.takeIf { it.isNotBlank() }?.let {
            NotificationRuleTester.test(
                rule = draft.toNotificationRule(id = "test"),
                text = it,
                currencyCode = currencyCode,
                denyWords = denyWords,
            )
        }
    }

    val appText = appLabel(draft.sourcePackage, apps)
    val containsText = containsLabel(draft.containsText, draft.cardEnding)
    val actionText = actionLabel(draft.action)

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 24.dp, vertical = 16.dp),
    ) {
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Text(
                text = stringResource(R.string.notification_rules_sentence_when),
                style = MaterialTheme.typography.titleLarge,
            )
            WavyToken(text = appText) { openToken = RuleToken.APP }
            Text(
                text = stringResource(R.string.notification_rules_sentence_that_contains),
                style = MaterialTheme.typography.titleLarge,
            )
            WavyToken(text = containsText) { filterOpen = !filterOpen }
            Text(
                text = stringResource(R.string.notification_rules_sentence_mark_as),
                style = MaterialTheme.typography.titleLarge,
            )
            WavyToken(text = kindLabel(draft.kind)) {
                draft = draft.copy(
                    kind = if (draft.kind == RuleKind.EXPENSE) RuleKind.INCOME else RuleKind.EXPENSE
                )
            }
            Text(
                text = stringResource(R.string.notification_rules_sentence_then),
                style = MaterialTheme.typography.titleLarge,
            )
            WavyToken(text = actionText) { openToken = RuleToken.ACTION }
        }
        AnimatedVisibility(
            visible = filterOpen,
            enter = fadeIn() + expandVertically(),
            exit = fadeOut() + shrinkVertically(),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 16.dp),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                FilterFieldCard(
                    value = draft.containsText,
                    onValueChange = { draft = draft.copy(containsText = it) },
                    label = stringResource(R.string.notification_rules_contains_label),
                    singleLine = false,
                    isFirst = true,
                    isLast = false,
                    modifier = Modifier.focusRequester(phraseFocus),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                )
                FilterFieldCard(
                    value = draft.cardEnding,
                    onValueChange = { draft = draft.copy(cardEnding = sanitizeCardEnding(it)) },
                    label = stringResource(R.string.notification_rules_card_label),
                    singleLine = true,
                    isFirst = false,
                    isLast = true,
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Number,
                        imeAction = ImeAction.Done,
                    ),
                )
            }
        }

        Spacer(modifier = Modifier.height(32.dp))
        TestBanner(
            appName = appText,
            income = testResult?.amount?.isIncome ?: (draft.kind == RuleKind.INCOME),
            filter = draft.containsText,
            cardEnding = draft.cardEnding,
            position = if (sample.isBlank()) PaddedListItemPosition.Single else PaddedListItemPosition.First,
            result = testResult?.let {
                testResultText(
                    it,
                    currencyCode,
                    draft.kind == RuleKind.INCOME
                )
            },
        )
        if (sample.isNotBlank()) {
            Spacer(modifier = Modifier.height(3.dp))
            Surface(
                onClick = { testing = true },
                modifier = Modifier.fillMaxWidth(),
                shape = PaddedListItemPosition.Last.toShape(),
                color = MaterialTheme.colorScheme.tertiaryContainer,
                contentColor = MaterialTheme.colorScheme.onTertiaryContainer,
            ) {
                Text(
                    text = sample,
                    style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier.padding(16.dp),
                )
            }
        }
        Surface(
            onClick = { testing = true },
            shape = RoundedCornerShape(percent = 50),
            color = MaterialTheme.colorScheme.tertiaryContainer,
            contentColor = MaterialTheme.colorScheme.onTertiaryContainer,
        ) {
            Text(
                text = stringResource(R.string.notification_rules_test_filter),
                style = MaterialTheme.typography.labelSmallCondensed,
                modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp),
            )
        }

        Spacer(modifier = Modifier.height(8.dp))

        val isTooBroad = draft.isTooBroad()
        if (isTooBroad) {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 16.dp),
                shape = MaterialTheme.shapes.large,
                color = MaterialTheme.colorScheme.errorContainer,
                contentColor = MaterialTheme.colorScheme.onErrorContainer,
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(16.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Warning,
                        contentDescription = null
                    )
                    Text(
                        text = stringResource(R.string.notification_rules_too_broad),
                        style = MaterialTheme.typography.bodyMedium,
                    )
                }
            }
        }

        Button(
            onClick = { onSave(draft) },
            enabled = !isTooBroad,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Text(
                stringResource(R.string.notification_rules_save),
                style = MaterialTheme.typography.labelLargeEmphasized
            )
        }
    }

    if (testing) {
        TestFilterDialog(
            initial = sample,
            onConfirm = {
                sample = it
                testing = false
            },
            onDismiss = { testing = false },
        )
    }

    when (openToken) {
        RuleToken.APP -> AppPickerDialog(
            apps = apps,
            selected = draft.sourcePackage,
            onPick = {
                draft = draft.copy(sourcePackage = it)
                openToken = null
            },
            onDismiss = { openToken = null },
        )

        RuleToken.ACTION -> ActionDialog(
            selected = draft.action,
            onPick = {
                draft = draft.copy(action = it)
                openToken = null
            },
            onDismiss = { openToken = null },
        )

        null -> Unit
    }
}

@Composable
private fun FilterFieldCard(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    singleLine: Boolean,
    isFirst: Boolean,
    isLast: Boolean,
    modifier: Modifier = Modifier,
    placeholder: String? = null,
    isError: Boolean = false,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
) {
    val shape = RoundedCornerShape(
        topStart = if (isFirst) 18.dp else 4.dp,
        topEnd = if (isFirst) 18.dp else 4.dp,
        bottomStart = if (isLast) 18.dp else 4.dp,
        bottomEnd = if (isLast) 18.dp else 4.dp,
    )

    Column(modifier = Modifier.fillMaxWidth()) {
        TextField(
            value = value,
            onValueChange = onValueChange,
            modifier = modifier
                .fillMaxWidth()
                .clip(shape),
            label = { Text(label, style = MaterialTheme.typography.labelMediumCondensed) },
            placeholder = placeholder?.let { { Text(it) } },
            isError = isError,
            singleLine = singleLine,
            minLines = if (singleLine) 1 else 2,
            maxLines = if (singleLine) 1 else 4,
            keyboardOptions = keyboardOptions,
            shape = shape,
            colors = TextFieldDefaults.colors(
                focusedContainerColor = MaterialTheme.colorScheme.surfaceContainer,
                unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainer,
                errorContainerColor = MaterialTheme.colorScheme.surfaceContainer,
                focusedIndicatorColor = Color.Transparent,
                unfocusedIndicatorColor = Color.Transparent,
                errorIndicatorColor = Color.Transparent,
            ),
        )
    }
}

@Composable
private fun WavyToken(text: String, onClick: () -> Unit) {
    val view = LocalView.current
    val color = MaterialTheme.colorScheme.primary
    val density = LocalDensity.current
    val amplitude = with(density) { 1.dp.toPx() }
    val stroke = with(density) { 2.dp.toPx() }
    val halfWave = with(density) { 6.dp.toPx() }
    val baselineOffset = with(density) { 6.dp.toPx() }
    var layout by remember { mutableStateOf<TextLayoutResult?>(null) }
    val infiniteTransition = rememberInfiniteTransition(label = "wave")
    val phaseOffset by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = halfWave * 2,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1200, easing = LinearEasing),
        ),
        label = "wavePhase"
    )

    Text(
        text = text,
        style = MaterialTheme.typography.titleMediumEmphasized.copy(fontWeight = FontWeight.Bold),
        color = color,
        onTextLayout = { layout = it },
        modifier = Modifier
            .clickable(role = Role.Button) {
                HapticUtil.performStrongHaptic(view)
                onClick()
            }
            .drawWithContent {
                drawContent()
                val result = layout ?: return@drawWithContent
                for (line in 0 until result.lineCount) {
                    val lineLeft = result.getLineLeft(line)
                    val lineRight = result.getLineRight(line)
                    val y = result.getLineBaseline(line) + baselineOffset

                    clipRect(
                        left = lineLeft,
                        right = lineRight,
                        top = result.getLineTop(line),
                        bottom = result.getLineBottom(line) + baselineOffset + amplitude * 3
                    ) {
                        val path = wavePath(
                            left = lineLeft - halfWave * 2 + phaseOffset,
                            right = lineRight + halfWave * 2,
                            y = y,
                            amplitude = amplitude,
                            halfWave = halfWave,
                        )
                        drawPath(
                            path = path,
                            color = color,
                            style = Stroke(width = stroke, cap = StrokeCap.Round),
                        )
                    }
                }
            },
    )
}

private fun wavePath(left: Float, right: Float, y: Float, amplitude: Float, halfWave: Float): Path =
    Path().apply {
        moveTo(left, y)
        var x = left
        var up = true
        while (x < right) {
            val nextX = x + halfWave
            val controlY = if (up) y - amplitude * 2 else y + amplitude * 2
            quadraticTo((x + nextX) / 2, controlY, nextX, y)
            x = nextX
            up = !up
        }
    }

@Composable
private fun AppPickerDialog(
    apps: List<ScannableApp>,
    selected: String?,
    onPick: (String?) -> Unit,
    onDismiss: () -> Unit,
) {
    var query by remember { mutableStateOf("") }
    val visible = remember(apps, query) {
        if (query.isBlank()) {
            apps
        } else {
            apps.filter {
                it.label.contains(query, ignoreCase = true) || it.packageName.contains(
                    query,
                    ignoreCase = true
                )
            }
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                stringResource(R.string.notification_rules_pick_app_title),
                style = MaterialTheme.typography.headlineSmallEmphasized,
            )
        },
        text = {
            Column {
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    singleLine = true,
                    label = { Text(stringResource(R.string.notification_scan_search_label)) },
                    leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                    modifier = Modifier.fillMaxWidth(),
                )
                Spacer(modifier = Modifier.height(8.dp))
                LazyColumn(modifier = Modifier.heightIn(max = 380.dp)) {
                    if (query.isBlank()) {
                        item {
                            AnyAppRow(selected = selected == null, onClick = { onPick(null) })
                        }
                    }
                    items(visible, key = { it.packageName }) { app ->
                        AppRow(
                            app = app,
                            selected = selected == app.packageName,
                            onClick = { onPick(app.packageName) },
                        )
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text(
                    stringResource(R.string.notification_rules_cancel),
                    style = MaterialTheme.typography.labelLargeEmphasized
                )
            }
        },
    )
}

@Composable
private fun AnyAppRow(selected: Boolean, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(role = Role.RadioButton, onClick = onClick)
            .padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier.size(40.dp),
            contentAlignment = Alignment.Center,
        ) {
            Icon(Icons.Rounded.Apps, contentDescription = null)
        }
        Spacer(modifier = Modifier.size(12.dp))
        Text(
            text = stringResource(R.string.notification_rules_any_app),
            style = MaterialTheme.typography.bodyLarge,
            modifier = Modifier.weight(1f),
        )
        RadioButton(selected = selected, onClick = null)
    }
}

@Composable
private fun AppRow(app: ScannableApp, selected: Boolean, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(role = Role.RadioButton, onClick = onClick)
            .padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        AppIcon(packageName = app.packageName)
        Spacer(modifier = Modifier.size(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = app.label,
                style = MaterialTheme.typography.bodyLarge,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = app.packageName,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        RadioButton(selected = selected, onClick = null)
    }
}

@Composable
internal fun AppIcon(packageName: String, size: Dp = 40.dp) {
    val context = LocalContext.current
    val icon by produceState<ImageBitmap?>(initialValue = null, packageName) {
        value = withContext(Dispatchers.IO) {
            runCatching {
                context.packageManager.getApplicationIcon(packageName)
                    .toBitmap(width = 96, height = 96).asImageBitmap()
            }.getOrNull()
        }
    }
    val loaded = icon
    if (loaded != null) {
        Image(
            bitmap = loaded,
            contentDescription = null,
            modifier = Modifier.size(size),
        )
    } else {
        Box(
            modifier = Modifier.size(size),
            contentAlignment = Alignment.Center,
        ) {
            Icon(Icons.Rounded.Apps, contentDescription = null)
        }
    }
}

@Composable
private fun ActionDialog(
    selected: RuleAction,
    onPick: (RuleAction) -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.notification_rules_action_title)) },
        text = {
            Column {
                RuleAction.entries.forEach { action ->
                    OptionRow(
                        label = actionLabel(action),
                        selected = selected == action,
                        onClick = { onPick(action) },
                    )
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text(
                    stringResource(R.string.notification_rules_cancel),
                    style = MaterialTheme.typography.labelLargeEmphasized
                )
            }
        },
    )
}

@Composable
internal fun OptionRow(label: String, selected: Boolean, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .selectable(selected = selected, onClick = onClick, role = Role.RadioButton)
            .padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        RadioButton(selected = selected, onClick = null)
        Spacer(modifier = Modifier.size(8.dp))
        Text(text = label, style = MaterialTheme.typography.bodyLarge)
    }
}

@Composable
internal fun appLabel(sourcePackage: String?, apps: List<ScannableApp>): String {
    if (sourcePackage == null) return stringResource(R.string.notification_rules_any_app)
    apps.firstOrNull { it.packageName == sourcePackage }?.let { return it.label }
    val packageManager = LocalContext.current.packageManager
    return runCatching {
        packageManager.getApplicationLabel(packageManager.getApplicationInfo(sourcePackage, 0))
            .toString()
    }.getOrDefault(sourcePackage)
}

@Composable
internal fun containsLabel(text: String, cardEnding: String): String {
    val phrase = text.trim().takeIf { it.isNotEmpty() }
        ?.let { "\"$it\"" }
        ?: stringResource(R.string.notification_rules_anything)
    return if (cardEnding.isBlank()) {
        phrase
    } else {
        stringResource(
            R.string.notification_rules_contains_card,
            phrase,
            cardEnding.trim().trimStart('*')
        )
    }
}

@Composable
internal fun testResultText(
    result: RuleTestResult,
    currencyCode: String,
    isIncomeRule: Boolean
): String {
    val amount = result.amount
    return when {
        !result.matches -> stringResource(R.string.notification_rules_test_no_match)
        amount == null -> stringResource(
            if (isIncomeRule) R.string.notification_rules_test_match_no_amount_income
            else R.string.notification_rules_test_match_no_amount_expense
        )

        amount.isIncome -> stringResource(
            R.string.notification_rules_test_match_income,
            formatCurrencySymbolOnly(amount.amount, currencyCode),
        )

        else -> stringResource(
            R.string.notification_rules_test_match_expense,
            formatCurrencySymbolOnly(amount.amount, currencyCode),
        )
    }
}

@Composable
internal fun actionLabel(action: RuleAction): String = when (action) {
    RuleAction.REMIND_TO_DEDUCT -> stringResource(R.string.notification_rules_action_remind)
    RuleAction.AUTO_SAVE -> stringResource(R.string.notification_rules_action_auto)
}

@Composable
fun CheckMessage(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(horizontal = 20.dp, vertical = 4.dp),
    )
}

@Preview(showBackground = true)
@Composable
private fun NotificationRuleBottomSheetPreview() {
    MinusTheme {
        NotificationRuleBottomSheetContent(
            editing = EditingRule(
                id = null,
                draft = NotificationRuleDraft(
                    sourcePackage = null,
                    containsText = "",
                    cardEnding = "",
                    action = RuleAction.AUTO_SAVE,
                    kind = RuleKind.EXPENSE,
                )
            ),
            apps = listOf(
                ScannableApp("com.paypal.android", "PayPal"),
                ScannableApp("com.google.android.apps.walletnfcrel", "Google Wallet")
            ),
            onSave = {}
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun NotificationRuleBottomSheetFilledPreview() {
    MinusTheme {
        NotificationRuleBottomSheetContent(
            editing = EditingRule(
                id = "mock_rule",
                draft = NotificationRuleDraft(
                    sourcePackage = "com.google.android.apps.walletnfcrel",
                    containsText = "Payment Sent",
                    cardEnding = "1234",
                    action = RuleAction.AUTO_SAVE,
                    kind = RuleKind.EXPENSE,
                )
            ),
            apps = listOf(
                ScannableApp("com.paypal.android", "PayPal"),
                ScannableApp("com.google.android.apps.walletnfcrel", "Google Wallet")
            ),
            onSave = {}
        )
    }
}


@Composable
internal fun kindLabel(kind: RuleKind): String = when (kind) {
    RuleKind.EXPENSE -> stringResource(R.string.notification_rules_kind_expense)
    RuleKind.INCOME -> stringResource(R.string.notification_rules_kind_income)
}

@Composable
private fun TestFilterDialog(
    initial: String,
    onConfirm: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    var text by remember { mutableStateOf(initial) }
    val focusRequester = remember { FocusRequester() }

    LaunchedEffect(Unit) {
        focusRequester.requestFocus()
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                stringResource(R.string.notification_rules_sample_label),
                style = MaterialTheme.typography.titleMediumEmphasized
            )
        },
        text = {
            OutlinedTextField(
                value = text,
                onValueChange = { text = it },
                minLines = 3,
                maxLines = 5,
                shape = MaterialTheme.shapes.large,
                placeholder = {
                    Text(
                        text = stringResource(R.string.notification_rules_banner_placeholder),
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f)
                    )
                },
                trailingIcon = {
                    if (text.isNotEmpty()) {
                        IconButton(onClick = { text = "" }) {
                            Icon(Icons.Rounded.Close, contentDescription = null)
                        }
                    }
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .focusRequester(focusRequester),
            )
        },
        confirmButton = {
            Button(onClick = { onConfirm(text) }) {
                Text(
                    stringResource(R.string.notification_rules_done),
                    style = MaterialTheme.typography.labelLargeEmphasized
                )
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(
                    stringResource(R.string.notification_rules_cancel),
                    style = MaterialTheme.typography.labelLargeEmphasized
                )
            }
        },
    )
}

@Composable
private fun MockNotificationBody(
    filter: String,
    cardEnding: String,
    variant: Int = remember { (0..4).random() },
    firstIndex: Int = 0,
) {
    val blobColor = LocalContentColor.current.copy(alpha = 0.5f)
    val shape = RoundedCornerShape(50)

    fun entry(row: Int, item: Int): Modifier = Modifier.staggeredEntry(firstIndex + row * 6 + item)

    @Composable
    fun Blob(width: Int, modifier: Modifier) {
        Box(
            modifier = modifier
                .width(width.dp)
                .height(6.dp)
                .background(blobColor, shape)
        )
    }

    @Composable
    fun RowScope.FilterText(modifier: Modifier) {
        if (filter.isNotBlank()) {
            Text(
                text = filter,
                style = MaterialTheme.typography.bodySmall,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = modifier.weight(1f, fill = false)
            )
        } else {
            Blob(48, modifier)
        }
    }

    @Composable
    fun RowScope.CardEndingText(modifier: Modifier) {
        if (cardEnding.isNotBlank()) {
            Text(
                text = cardEnding.trim().trimStart('*').let { "*$it" },
                style = MaterialTheme.typography.bodySmall,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = modifier.weight(1f, fill = false)
            )
        } else {
            Blob(32, modifier)
        }
    }

    Column(verticalArrangement = Arrangement.spacedBy(if (filter.isNotBlank() || cardEnding.isNotBlank()) 0.dp else 8.dp)) {
        when (variant % 4) {
            0 -> {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .then(entry(0, 0))
                ) {
                    Blob(32, entry(0, 1))
                    FilterText(entry(0, 2))
                    Blob(72, entry(0, 3))
                    CardEndingText(entry(0, 4))
                    Blob(24, entry(0, 5))
                }
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .then(entry(1, 0))
                ) {
                    Blob(48, entry(1, 1))
                    Blob(80, entry(1, 2))
                    Blob(32, entry(1, 3))
                }
            }

            1 -> {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .then(entry(0, 0))
                ) {
                    FilterText(entry(0, 1))
                    Blob(48, entry(0, 2))
                    Blob(64, entry(0, 3))
                }
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .then(entry(1, 0))
                ) {
                    CardEndingText(entry(1, 1))
                    Blob(80, entry(1, 2))
                    Blob(40, entry(1, 3))
                    Blob(24, entry(1, 4))
                }
            }

            2 -> {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .then(entry(0, 0))
                ) {
                    Blob(64, entry(0, 1))
                    Blob(32, entry(0, 2))
                    FilterText(entry(0, 3))
                }
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .then(entry(1, 0))
                ) {
                    Blob(80, entry(1, 1))
                    CardEndingText(entry(1, 2))
                    Blob(64, entry(1, 3))
                }
            }

            3 -> {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .then(entry(0, 0))
                ) {
                    CardEndingText(entry(0, 1))
                    Blob(24, entry(0, 2))
                    Blob(48, entry(0, 3))
                }
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .then(entry(1, 0))
                ) {
                    Blob(32, entry(1, 1))
                    FilterText(entry(1, 2))
                    Blob(64, entry(1, 3))
                }
            }
        }
    }
}

@Composable
private fun TestBanner(
    appName: String,
    income: Boolean,
    filter: String,
    cardEnding: String,
    position: PaddedListItemPosition,
    result: String?,
    variant: Int = remember { (0..3).random() },
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = position.toShape(),
        color = MaterialTheme.colorScheme.tertiaryContainer,
        contentColor = MaterialTheme.colorScheme.onTertiaryContainer,
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .background(
                        MaterialTheme.colorScheme.onTertiaryContainer.copy(alpha = 0.5f),
                        androidx.compose.foundation.shape.CircleShape
                    )
            )
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                val typeRes =
                    if (income) R.string.notification_rules_banner_income else R.string.notification_rules_banner_expense
                Text(
                    text = "${stringResource(typeRes)} from $appName",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Black,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(modifier = Modifier.height(4.dp))
                MockNotificationBody(
                    filter = filter,
                    cardEnding = cardEnding,
                    variant = variant,
                    firstIndex = 2,
                )
                result?.let {
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = it,
                        style = MaterialTheme.typography.bodySmall,
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun NotificationRuleBottomSheet(
    editing: EditingRule,
    apps: List<ScannableApp>,
    onSave: (NotificationRuleDraft) -> Unit,
    onCancel: () -> Unit,
    currencyCode: String = "USD",
    denyWords: List<String> = emptyList(),
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        onDismissRequest = onCancel,
        sheetState = sheetState,
    ) {
        NotificationRuleBottomSheetContent(
            editing = editing,
            apps = apps,
            onSave = onSave,
            currencyCode = currencyCode,
            denyWords = denyWords,
        )
    }
}
