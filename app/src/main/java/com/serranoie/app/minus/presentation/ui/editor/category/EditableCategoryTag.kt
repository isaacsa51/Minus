@file:OptIn(ExperimentalMaterial3ExpressiveApi::class)

package com.serranoie.app.minus.presentation.ui.editor.category

import android.content.Context
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.rounded.Sell
import androidx.compose.material.icons.rounded.SortByAlpha
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.input.pointer.PointerInputScope
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Popup
import com.serranoie.app.minus.R
import com.serranoie.app.minus.domain.calculator.lastCategoryQuery
import com.serranoie.app.minus.domain.calculator.pickSuggestion
import com.serranoie.app.minus.domain.calculator.previewSplit
import com.serranoie.app.minus.domain.calculator.removeCategoryAt
import com.serranoie.app.minus.domain.calculator.singlePlus
import com.serranoie.app.minus.domain.calculator.splitCategories
import com.serranoie.app.minus.presentation.LocalWindowInsets
import com.serranoie.app.minus.presentation.ui.theme.MinusTheme
import com.serranoie.app.minus.presentation.ui.theme.bodyMediumCondensed
import com.serranoie.app.minus.presentation.util.haptic.HapticUtil.performStrongHaptic
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EditableCategoryTag(
    currentComment: String,
    tags: List<String>,
    onCommentUpdate: (String) -> Unit,
    editorFocusController: FocusController,
    modifier: Modifier = Modifier,
    extendWidth: Dp = 0.dp,
    onlyIcon: Boolean = false,
    onEdit: (Boolean) -> Unit = {},
    onDeleteTag: (String) -> Unit = {},
    directCategoryPopupEnabled: Boolean = false,
    categoryGridModeEnabled: Boolean = false,
    isCategoryGridVisible: Boolean = false,
    isCalculation: Boolean = false,
    onShowCategoryGrid: () -> Unit = {},
    onHideCategoryGrid: () -> Unit = {},
    onDisableCalculationMode: () -> Unit = {},
    startInEditMode: Boolean = false,
    limits: CategoryLimitsUi? = null,
    splitInput: String = "",
    currencyCode: String = "USD",
) {
    var limitTarget by remember { mutableStateOf<String?>(null) }
    val focusManager = LocalFocusManager.current
    val localDensity = LocalDensity.current
    val scope = rememberCoroutineScope()
    val view = LocalView.current
    val context = LocalContext.current
    val categoryPrefs = remember(context) {
        context.getSharedPreferences("editable_category_tag_prefs", Context.MODE_PRIVATE)
    }
    var sortAlphabetically by remember {
        mutableStateOf(categoryPrefs.getBoolean("sort_alphabetically", false))
    }

    var isEdit by remember { mutableStateOf(startInEditMode) }
    var value by remember(currentComment) {
        mutableStateOf(
            TextFieldValue(
                currentComment,
                TextRange(currentComment.length),
            )
        )
    }
    var isShowSuggestions by remember { mutableStateOf(false) }
    var renderPopup by remember { mutableStateOf(false) }

    LaunchedEffect(currentComment) {
        if (currentComment.isBlank() && !(startInEditMode && isEdit)) {
            isEdit = false
            isShowSuggestions = false
            renderPopup = false
            onEdit(false)
            focusManager.clearFocus()
        }
    }

    val close = {
        isEdit = false
        isShowSuggestions = false
        renderPopup = false
        onEdit(false)
        onCommentUpdate(value.text.trim())
        focusManager.clearFocus()
    }

    val labelFadeSpec = MaterialTheme.motionScheme.defaultEffectsSpec<Float>()
    val labelSlideSpec = MaterialTheme.motionScheme.defaultSpatialSpec<IntOffset>()
    val labelSizeSpec = MaterialTheme.motionScheme.defaultSpatialSpec<IntSize>()
    val placeholderLabel = stringResource(
        if (isCategoryGridVisible) R.string.add_new_category_action
        else R.string.add_new_category
    )

    ExposedDropdownMenuBox(expanded = isShowSuggestions, onExpandedChange = {}) {
        Surface(
            shape = CircleShape,
            color = MaterialTheme.colorScheme.surface,
            contentColor = MaterialTheme.colorScheme.onSurface,
            modifier = modifier
                .menuAnchor()
                .clip(CircleShape)
                .then(
                    if (isEdit) {
                        Modifier
                    } else {
                        Modifier.clickable {
                            performStrongHaptic(view)
                            if (categoryGridModeEnabled) {
                                // First: ensure calc mode is off so the grid has full height.
                                if (isCalculation) {
                                    onDisableCalculationMode()
                                }
                                if (isCategoryGridVisible) {
                                    // Second tap while grid is open: close the grid
                                    // and open the inline editor (focus + keyboard).
                                    onHideCategoryGrid()
                                    scope.launch {
                                        delay(120)
                                        isEdit = true
                                        onEdit(true)
                                    }
                                } else {
                                    // First tap: reveal the categories list in the numpad area.
                                    onShowCategoryGrid()
                                }
                            } else {
                                editorFocusController.blur()
                                focusManager.clearFocus()
                                scope.launch {
                                    delay(120)
                                    isEdit = true
                                    onEdit(true)
                                }
                            }
                        }
                    })) {
            Row(
                modifier = Modifier
                    .widthIn(0.dp, extendWidth)
                    .heightIn(min = 44.dp)
                    .padding(start = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                AnimatedVisibility(
                    visible = isEdit,
                    enter = scaleIn(tween(durationMillis = 150)),
                    exit = scaleOut(tween(durationMillis = 150)),
                ) {
                    Spacer(Modifier.width(8.dp))
                }

                Icon(
                    modifier = Modifier.size(20.dp),
                    imageVector = Icons.Rounded.Sell,
                    contentDescription = if (onlyIcon && value.text.isEmpty()) placeholderLabel else null,
                )

                AnimatedVisibility(
                    visible = !isEdit,
                    enter = scaleIn(tween(durationMillis = 150)),
                    exit = scaleOut(tween(durationMillis = 150)),
                ) {
                    if (onlyIcon && value.text.isEmpty()) {
                        Spacer(Modifier.width(12.dp))
                    } else {
                        Spacer(Modifier.width(4.dp))
                    }
                }

                AnimatedContent(
                    label = "openCloseTaggingEditor",
                    targetState = if (isEdit) null else value.text,
                    transitionSpec = {
                        val transform = if (initialState != null && targetState != null) {
                            fadeIn(labelFadeSpec) +
                                slideInHorizontally(labelSlideSpec) { -it / 3 } togetherWith
                                fadeOut(labelFadeSpec) +
                                slideOutHorizontally(labelSlideSpec) { it / 3 }
                        } else {
                            fadeIn(tween(durationMillis = 250)) togetherWith
                                fadeOut(tween(durationMillis = 250))
                        }
                        transform.using(SizeTransform(clip = false) { _, _ -> labelSizeSpec })
                    }) { targetLabel ->
                    if (this.transition.currentState == this.transition.targetState && targetLabel == null) {
                        renderPopup = true
                    }

                    val splitPreview = remember(targetLabel, splitInput, tags) {
                        if (targetLabel == null || targetLabel.trim() in tags) {
                            emptyList()
                        } else {
                            previewSplit(splitInput, targetLabel)
                        }
                    }
                    if (targetLabel == null) {
                        CommentEditor(
                            value = value,
                            onChange = { changed ->
                                val cleaned = singlePlus(changed.text)
                                value = if (cleaned == changed.text) {
                                    changed
                                } else {
                                    TextFieldValue(cleaned, TextRange(cleaned.length))
                                }
                            },
                            onApply = { close() },
                            visualTransformation = rememberCategoryHighlight(tags),
                            highlightTags = tags,
                        )
                    } else if (splitPreview.isNotEmpty()) {
                        SplitCategoryPills(
                            preview = splitPreview,
                            currencyCode = currencyCode,
                            showErrors = splitInput.isNotBlank(),
                            onRemove = { index -> onCommentUpdate(removeCategoryAt(targetLabel, index)) },
                        )
                    } else if (!onlyIcon || targetLabel.isNotEmpty()) {
                        Text(
                            modifier = Modifier
                                .padding(
                                    start = 4.dp, top = 8.dp, bottom = 8.dp, end = 12.dp
                                )
                                .heightIn(min = 28.dp)
                                .wrapContentHeight(align = Alignment.CenterVertically),
                            text = targetLabel.ifEmpty { placeholderLabel },
                            style = MaterialTheme.typography.bodyMediumCondensed,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
        }

        val trimmedValue = value.text.trim()
        val filteredItems = remember(trimmedValue, tags, directCategoryPopupEnabled, sortAlphabetically) {
            val query = lastCategoryQuery(trimmedValue)
            val picked = splitCategories(trimmedValue.substringBeforeLast('+', ""))
            val baseFiltered = if (trimmedValue.isBlank()) {
                if (directCategoryPopupEnabled) tags else emptyList()
            } else if (query.isEmpty()) {
                emptyList()
            } else {
                tags.filter { tag ->
                    tag.contains(query, ignoreCase = true) && tag != query && tag !in picked
                }
            }
            if (sortAlphabetically) {
                baseFiltered.sortedWith(String.CASE_INSENSITIVE_ORDER)
            } else {
                baseFiltered
            }
        }

        LaunchedEffect(isEdit, directCategoryPopupEnabled) {
            if (isEdit && directCategoryPopupEnabled && filteredItems.isNotEmpty()) {
                isShowSuggestions = true
            }
        }

        LaunchedEffect(renderPopup, filteredItems.isNotEmpty()) {
            isShowSuggestions = filteredItems.isNotEmpty()
        }

        if ((renderPopup || (directCategoryPopupEnabled && isEdit)) && filteredItems.isNotEmpty()) {
            val topBarHeight = LocalWindowInsets.current.calculateTopPadding()

            val height = remember { mutableStateOf(1000.dp) }
            val popupPositionProvider = DropdownMenuPositionProvider(
                DpOffset(0.dp, 8.dp),
                localDensity,
                topBarHeight,
            ) { _, menuBounds ->
                height.value = with(localDensity) { menuBounds.height.toDp() }
            }

            Popup(
                popupPositionProvider = popupPositionProvider,
                onDismissRequest = { },
            ) {
                val dismissEvent = remember { mutableStateOf(false) }
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(height.value)
                        .pointerInput(Unit) {
                            detectTapGestures(
                                onTap = {
                                    if (!dismissEvent.value) close()
                                    dismissEvent.value = false
                                })
                        },
                    contentAlignment = Alignment.BottomCenter,
                ) {
                    AnimatedVisibility(
                        visible = isShowSuggestions,
                        enter = expandVertically(tween(150)),
                        exit = shrinkVertically(tween(150)),
                    ) {
                        val filteredSize = filteredItems.size
                        if (filteredSize > 0) {
                            Surface(
                                modifier = Modifier
                                    .width(extendWidth)
                                    .pointerInput(Unit) {
                                        detectTapGestures {
                                            dismissEvent.value = true
                                        }
                                    }, shape = RoundedCornerShape(16.dp)
                            ) {
                                Column {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(start = 16.dp, end = 8.dp, top = 6.dp, bottom = 2.dp),
                                    ) {
                                        IconButton(
                                            onClick = {
                                                dismissEvent.value = true
                                                val newSort = !sortAlphabetically
                                                sortAlphabetically = newSort
                                                categoryPrefs.edit()
                                                    .putBoolean("sort_alphabetically", newSort)
                                                    .apply()
                                            },
                                            modifier = Modifier
                                                .align(Alignment.CenterEnd)
                                                .size(32.dp),
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.SortByAlpha,
                                                contentDescription = stringResource(R.string.sort_alphabetically),
                                                tint = if (sortAlphabetically) {
                                                    MaterialTheme.colorScheme.primary
                                                } else {
                                                    MaterialTheme.colorScheme.onSurfaceVariant
                                                },
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }
                                    }

                                    LazyColumn(
                                        userScrollEnabled = true,
                                        contentPadding = PaddingValues(bottom = 8.dp),
                                    ) {
                                        filteredItems.forEach { item ->
                                            itemSuggest(
                                                name = item,
                                                limits = limits,
                                                onSetLimit = limits?.let {
                                                    {
                                                        dismissEvent.value = true
                                                        limitTarget = item
                                                    }
                                                },
                                                onClick = {
                                                    dismissEvent.value = true
                                                    val completed = pickSuggestion(value.text, item, splitInput)
                                                    value = TextFieldValue(
                                                        completed,
                                                        TextRange(completed.length),
                                                    )
                                                },
                                                onDelete = {
                                                    dismissEvent.value = true
                                                    onDeleteTag(item)
                                                }
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        DisposableEffect(Unit) {
                            onDispose {
                                renderPopup = false
                            }
                        }
                    }
                }
            }

        }
    }

    limitTarget?.let { target ->
        CategoryLimitDialog(
            categoryName = target,
            current = limits?.statuses?.get(target)?.limit,
            onDismiss = { limitTarget = null },
            onSave = { amount, unit ->
                limits?.onSetLimit?.invoke(target, amount, unit)
                limitTarget = null
            },
        )
    }
}

fun LazyListScope.itemSuggest(
    name: String,
    onClick: () -> Unit,
    onDelete: () -> Unit,
    limits: CategoryLimitsUi? = null,
    onSetLimit: (() -> Unit)? = null,
) {
    item(name) {
        var showDelete by remember { mutableStateOf(false) }

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier
                .combinedClickable(
                    onClick = {
                        if (!showDelete) {
                            onClick()
                        }
                    },
                    onLongClick = {
                        showDelete = true
                    }
                )
                .fillMaxWidth()
                .heightIn(42.dp)
                .padding(start = 24.dp, end = 16.dp, top = 8.dp, bottom = 8.dp),
        ) {
            val status = limits?.statuses?.get(name)
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = name,
                    overflow = TextOverflow.Ellipsis,
                    softWrap = false,
                )
                if (status != null) {
                    CategoryLimitBar(
                        status = status,
                        currencyCode = limits.currencyCode,
                        pendingAmount = limits.pendingAmount,
                        modifier = Modifier.padding(top = 4.dp, end = 8.dp),
                    )
                }
            }

            if (showDelete && onSetLimit != null) {
                IconButton(
                    onClick = {
                        onSetLimit()
                        showDelete = false
                    },
                    modifier = Modifier.size(28.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Speed,
                        contentDescription = stringResource(R.string.category_limit_set),
                        modifier = Modifier.size(16.dp),
                    )
                }
            }

            if (showDelete) {
                IconButton(
                    onClick = {
                        onDelete()
                        showDelete = false
                    },
                    modifier = Modifier.size(28.dp),
                    colors = IconButtonDefaults.iconButtonColors(
                        contentColor = MaterialTheme.colorScheme.error,
                    ),
                ) {
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = stringResource(R.string.delete),
                        modifier = Modifier.size(16.dp),
                    )
                }
            }
        }
    }
}

suspend fun PointerInputScope.detectTapUnconsumed(
    onTap: () -> Unit
) {
    awaitPointerEventScope {
        while (true) {
            val event = awaitPointerEvent()
            if (event.changes.all { !it.isConsumed }) {
                onTap()
            }
        }
    }
}

@Preview
@Composable
private fun EditableCategoryTagPreview() {
    MinusTheme {
        Box(modifier = Modifier.padding(8.dp)) {
            EditableCategoryTag(
                currentComment = "Groceries",
                tags = listOf("Food", "Transport", "Shopping", "Entertainment"),
                onCommentUpdate = {},
                editorFocusController = remember { FocusController() },
                extendWidth = 300.dp
            )
        }
    }
}

@Preview
@Composable
private fun EditableCategoryTagOnlyIconPreview() {
    MinusTheme {
        Box(modifier = Modifier.padding(8.dp)) {
            EditableCategoryTag(
                currentComment = "",
                tags = listOf("Food", "Transport", "Shopping", "Entertainment"),
                onCommentUpdate = {},
                editorFocusController = remember { FocusController() },
                extendWidth = 300.dp,
                onlyIcon = true
            )
        }
    }
}

@Preview
@Composable
private fun EditableCategoryTagFocusedPreview() {
    MinusTheme {
        Box(modifier = Modifier.padding(8.dp)) {
            EditableCategoryTag(
                currentComment = "Groceries",
                tags = listOf("Food", "Transport", "Shopping", "Entertainment"),
                onCommentUpdate = {},
                editorFocusController = remember { FocusController() },
                extendWidth = 300.dp,
                startInEditMode = true
            )
        }
    }
}
