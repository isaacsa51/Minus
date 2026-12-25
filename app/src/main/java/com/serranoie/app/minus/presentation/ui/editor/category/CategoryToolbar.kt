@file:OptIn(ExperimentalMaterial3ExpressiveApi::class)

package com.serranoie.app.minus.presentation.ui.editor.category

import android.content.res.Configuration
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.EaseInOutQuad
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.selection.LocalTextSelectionColors
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntRect
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.PopupPositionProvider
import com.serranoie.app.minus.presentation.ui.editor.note.EditableNoteTag
import com.serranoie.app.minus.presentation.ui.theme.MinusTheme
import com.serranoie.app.minus.presentation.ui.theme.component.numpad.EditStage
import com.serranoie.app.minus.presentation.util.haptic.HapticUtil.performConfirmHaptic

class FocusController {
    var onFocus: MutableState<(() -> Unit)?> = mutableStateOf(null)
    var onBlur: MutableState<(() -> Unit)?> = mutableStateOf(null)

    fun focus() {
        onFocus.value?.let { it() }
    }

    fun blur() {
        onBlur.value?.let { it() }
    }
}


internal fun shouldShowCategoryTagOnlyIcon(
    tagsCount: Int,
    hasBudgetSignToggle: Boolean,
): Boolean = hasBudgetSignToggle && tagsCount > 3

@Composable
fun CategoryToolbar(
    tags: List<String>,
    currentComment: String,
    stage: EditStage,
    onCommentUpdate: (String) -> Unit,
    editorFocusController: FocusController,
    currentNote: String = "",
    onNoteUpdate: (String) -> Unit = {},
    extraNoteEnabled: Boolean = false,
    onDeleteTag: (String) -> Unit = {},
    directCategoryPopupEnabled: Boolean = false,
    categoryGridModeEnabled: Boolean = false,
    isCategoryGridVisible: Boolean = false,
    isCalculation: Boolean = false,
    onShowCategoryGrid: () -> Unit = {},
    onHideCategoryGrid: () -> Unit = {},
    onDisableCalculationMode: () -> Unit = {},
    onEditingChanged: (Boolean) -> Unit = {},
    limits: CategoryLimitsUi? = null,
    splitInput: String = "",
    currencyCode: String = "USD",
    modifier: Modifier = Modifier,
    startCategoryEdit: Boolean = false,
    categoryTagOnlyIcon: Boolean = false,
) {
    val localDensity = LocalDensity.current

    val scrollState = rememberScrollState()

    var showAddComment by remember { mutableStateOf(stage == EditStage.EDIT_SPENT) }
    var isCategoryEdit by remember { mutableStateOf(false) }
    var isNoteEdit by remember { mutableStateOf(false) }
    val isEdit = isCategoryEdit || isNoteEdit

    LaunchedEffect(stage, isEdit) {
        showAddComment = stage == EditStage.EDIT_SPENT || isEdit
    }

    BoxWithConstraints(
        modifier = modifier.fillMaxWidth()
    ) {
        val toolbarWidth = maxWidth - 48.dp
        val chipFadeSpec = MaterialTheme.motionScheme.defaultEffectsSpec<Float>()
        val chipSizeSpec = MaterialTheme.motionScheme.defaultSpatialSpec<IntSize>()

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(44.dp)
                .horizontalScroll(
                    state = scrollState,
                    enabled = !isEdit,
                    reverseScrolling = true,
                )
                .padding(horizontal = 24.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.End,
        ) {
            val visibleTagCount = if (tags.take(5).contains(currentComment)) 6 else 5
            tags.take(visibleTagCount).reversed().forEach { tag ->
                key(tag) {
                    AnimatedVisibility(
                        visible = showAddComment && !isNoteEdit,
                        enter = fadeIn(
                            tween(
                                durationMillis = 150,
                                easing = EaseInOutQuad,
                            )
                        ) + slideInHorizontally(
                            tween(
                                durationMillis = 150,
                                easing = EaseInOutQuad,
                            )
                        ) { with(localDensity) { 24.dp.toPx().toInt() } },
                        exit = fadeOut(
                            tween(
                                durationMillis = 150,
                                easing = EaseInOutQuad,
                            )
                        ) + slideOutHorizontally(
                            tween(
                                durationMillis = 150,
                                easing = EaseInOutQuad,
                            )
                        ) { with(localDensity) { 24.dp.toPx().toInt() } },
                    ) {
                        AnimatedVisibility(
                            visible = tag != currentComment,
                            enter = fadeIn(chipFadeSpec) +
                                expandHorizontally(chipSizeSpec) +
                                scaleIn(
                                    animationSpec = chipFadeSpec,
                                    initialScale = 0.85f,
                                    transformOrigin = TransformOrigin(1f, 0.5f),
                                ),
                            exit = fadeOut(chipFadeSpec) +
                                shrinkHorizontally(chipSizeSpec) +
                                scaleOut(
                                    animationSpec = chipFadeSpec,
                                    targetScale = 0.85f,
                                    transformOrigin = TransformOrigin(1f, 0.5f),
                                ),
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                CategoryTag(value = tag, onClick = {
                                    onCommentUpdate(tag)
                                }, onDelete = {
                                    onDeleteTag(tag)
                                })
                                Spacer(modifier = Modifier.width(8.dp))
                            }
                        }
                    }
                }
            }

            AnimatedVisibility(
                visible = showAddComment && extraNoteEnabled && !isCategoryEdit,
                enter = fadeIn(tween(durationMillis = 220, easing = EaseInOutQuad)) +
                    expandHorizontally(tween(durationMillis = 220, easing = EaseInOutQuad)),
                exit = fadeOut(tween(durationMillis = 220, easing = EaseInOutQuad)) +
                    shrinkHorizontally(tween(durationMillis = 220, easing = EaseInOutQuad)),
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    EditableNoteTag(
                        currentNote = currentNote,
                        onNoteUpdate = onNoteUpdate,
                        editorFocusController = editorFocusController,
                        extendWidth = toolbarWidth,
                        onlyIcon = false,
                        onEdit = { editing ->
                            isNoteEdit = editing
                            onEditingChanged(editing || isCategoryEdit)
                        },
                    )
                    AnimatedVisibility(
                        visible = !isNoteEdit,
                        enter = expandHorizontally(tween(durationMillis = 220, easing = EaseInOutQuad)),
                        exit = shrinkHorizontally(tween(durationMillis = 220, easing = EaseInOutQuad)),
                    ) {
                        Spacer(modifier = Modifier.width(8.dp))
                    }
                }
            }

            AnimatedVisibility(
                visible = showAddComment && !isNoteEdit,
                enter = fadeIn(tween(durationMillis = 220, easing = EaseInOutQuad)) +
                    expandHorizontally(tween(durationMillis = 220, easing = EaseInOutQuad)),
                exit = fadeOut(tween(durationMillis = 220, easing = EaseInOutQuad)) +
                    shrinkHorizontally(tween(durationMillis = 220, easing = EaseInOutQuad)),
            ) {
                EditableCategoryTag(
                    currentComment = currentComment,
                    tags = tags,
                    onCommentUpdate = onCommentUpdate,
                    editorFocusController = editorFocusController,
                    extendWidth = toolbarWidth,
                    onlyIcon = categoryTagOnlyIcon,
                    onEdit = { editing ->
                        isCategoryEdit = editing
                        onEditingChanged(editing || isNoteEdit)
                    },
                    onDeleteTag = onDeleteTag,
                    directCategoryPopupEnabled = directCategoryPopupEnabled,
                    startInEditMode = startCategoryEdit,
                    categoryGridModeEnabled = categoryGridModeEnabled,
                    isCategoryGridVisible = isCategoryGridVisible,
                    isCalculation = isCalculation,
                    onShowCategoryGrid = onShowCategoryGrid,
                    onHideCategoryGrid = onHideCategoryGrid,
                    onDisableCalculationMode = onDisableCalculationMode,
                    limits = limits,
                    splitInput = splitInput,
                    currencyCode = currencyCode,
                )
            }
        }
    }
}

internal data class DropdownMenuPositionProvider(
    val contentOffset: DpOffset,
    val density: Density,
    val topBarHeight: Dp,
    val onPositionCalculated: (IntRect, IntRect) -> Unit = { _, _ -> }
) : PopupPositionProvider {
    override fun calculatePosition(
        anchorBounds: IntRect,
        windowSize: IntSize,
        layoutDirection: LayoutDirection,
        popupContentSize: IntSize
    ): IntOffset {
        val topBarHeightPx = with(density) { topBarHeight.roundToPx() }
        val contentOffsetX = with(density) { contentOffset.x.roundToPx() }
        val contentOffsetY = with(density) { contentOffset.y.roundToPx() }

        val toRight = anchorBounds.left + contentOffsetX
        val toLeft = anchorBounds.right - contentOffsetX - popupContentSize.width
        val toDisplayRight = windowSize.width - popupContentSize.width
        val toDisplayLeft = 0
        val x = if (layoutDirection == LayoutDirection.Ltr) {
            sequenceOf(
                toRight,
                toLeft,
                if (anchorBounds.left >= 0) toDisplayRight else toDisplayLeft
            )
        } else {
            sequenceOf(
                toLeft,
                toRight,
                if (anchorBounds.right <= windowSize.width) toDisplayLeft else toDisplayRight
            )
        }.firstOrNull {
            it >= 0 && it + popupContentSize.width <= windowSize.width
        } ?: toLeft

        val yBottom = anchorBounds.top - contentOffsetY

        onPositionCalculated(
            anchorBounds,
            IntRect(x, topBarHeightPx, x + popupContentSize.width, yBottom)
        )
        return IntOffset(x, topBarHeightPx)
    }
}

@Composable
fun CommentEditor(
    modifier: Modifier = Modifier,
    value: TextFieldValue,
    onChange: (comment: TextFieldValue) -> Unit,
    onApply: () -> Unit,
    placeholder: String? = null,
    visualTransformation: VisualTransformation = VisualTransformation.None,
    highlightTags: List<String> = emptyList(),
) {
    var focusIsTracking by remember { mutableStateOf(false) }
    val focusRequester = remember { FocusRequester() }
    val keyboardController = LocalSoftwareKeyboardController.current
    val configuration = LocalConfiguration.current
    val hasHardKeyboard = configuration.keyboard == Configuration.KEYBOARD_QWERTY
    val view = LocalView.current
    val interactionSource = remember { MutableInteractionSource() }
    var textLayout by remember { mutableStateOf<TextLayoutResult?>(null) }
    val pillColor = MaterialTheme.colorScheme.secondaryContainer
    val colors = TextFieldDefaults.colors(
        focusedContainerColor = MaterialTheme.colorScheme.surface,
        unfocusedContainerColor = MaterialTheme.colorScheme.surface,
        disabledContainerColor = MaterialTheme.colorScheme.surface,
        focusedIndicatorColor = Color.Transparent,
        unfocusedIndicatorColor = Color.Transparent,
        disabledIndicatorColor = Color.Transparent,
        errorIndicatorColor = Color.Transparent,
    )
    val placeholderContent: (@Composable () -> Unit)? = placeholder?.let {
        {
            Text(
                text = it,
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
    val applyButton: @Composable () -> Unit = {
        IconButton(
            modifier = Modifier.padding(end = 4.dp),
            colors = IconButtonDefaults.filledIconButtonColors(
                containerColor = MaterialTheme.colorScheme.primaryContainer,
                contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
            ),
            onClick = {
                performConfirmHaptic(view)
                onApply()
            },
        ) {
            Icon(
                imageVector = Icons.Default.Check,
                contentDescription = null,
            )
        }
    }

    CompositionLocalProvider(LocalTextSelectionColors provides colors.textSelectionColors) {
        BasicTextField(
            modifier = modifier
                .fillMaxWidth()
                .defaultMinSize(minWidth = TextFieldDefaults.MinWidth, minHeight = TextFieldDefaults.MinHeight)
                .focusRequester(focusRequester)
                .onFocusChanged { focusState ->
                    if (focusState.isFocused && hasHardKeyboard) {
                        keyboardController?.hide()
                    }
                    if (!focusState.hasFocus && focusIsTracking) {
                        onApply()
                    }
                },
            value = value,
            onValueChange = onChange,
            textStyle = MaterialTheme.typography.bodyLarge.copy(color = MaterialTheme.colorScheme.onSurface),
            cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
            visualTransformation = visualTransformation,
            singleLine = true,
            keyboardOptions = KeyboardOptions(
                capitalization = KeyboardCapitalization.Sentences,
                imeAction = ImeAction.Done,
            ),
            keyboardActions = KeyboardActions(
                onDone = {
                    performConfirmHaptic(view)
                    onApply()
                }
            ),
            interactionSource = interactionSource,
            onTextLayout = { textLayout = it },
            decorationBox = { innerTextField ->
                TextFieldDefaults.DecorationBox(
                    value = value.text,
                    innerTextField = {
                        Box(Modifier.categoryPills(value.text, highlightTags, { textLayout }, pillColor)) {
                            innerTextField()
                        }
                    },
                    enabled = true,
                    singleLine = true,
                    visualTransformation = visualTransformation,
                    interactionSource = interactionSource,
                    placeholder = placeholderContent,
                    trailingIcon = applyButton,
                    shape = RoundedCornerShape(24.dp),
                    colors = colors,
                )
            },
        )
    }

    LaunchedEffect(Unit) {
        focusRequester.requestFocus()
        focusIsTracking = true
    }
}

@Preview(name = "Tagging Toolbar", showSystemUi = false, showBackground = false)
@Composable
private fun CategoryToolbarPreview() {
    MinusTheme {
        CategoryToolbar(
            tags = listOf("Food", "Transport", "Shopping", "Entertainment"),
            currentComment = "Groceries",
            stage = EditStage.EDIT_SPENT,
            onCommentUpdate = {},
            editorFocusController = remember { FocusController() },
            modifier = Modifier.padding(vertical = 16.dp)
        )
    }
}


@Preview(name = "Empty with suggestion")
@Composable
private fun CategoryToolbarPreviewEmpty() {
    MinusTheme {
        CategoryToolbar(
            tags = listOf("Food", "Transport", "Shopping", "Entertainment"),
            currentComment = "",
            stage = EditStage.EDIT_SPENT,
            onCommentUpdate = {},
            editorFocusController = remember { FocusController() },
            modifier = Modifier.padding(vertical = 16.dp)
        )
    }
}
