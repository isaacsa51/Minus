package com.serranoie.app.minus.presentation.ui.settings.appearance

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ViewList
import androidx.compose.material.icons.rounded.Calculate
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.Exposure
import androidx.compose.material.icons.rounded.NewLabel
import androidx.compose.material.icons.rounded.Sell
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.unit.Velocity
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringArrayResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import com.serranoie.app.minus.R
import com.serranoie.app.minus.domain.model.PillAction
import com.serranoie.app.minus.presentation.ui.editor.category.CategoryToolbar
import com.serranoie.app.minus.presentation.ui.editor.category.shouldShowCategoryTagOnlyIcon
import com.serranoie.app.minus.presentation.ui.editor.category.FocusController
import com.serranoie.app.minus.presentation.ui.editor.category.NewCategoryTag
import com.serranoie.app.minus.presentation.ui.settings.SettingsUiState
import com.serranoie.app.minus.presentation.ui.theme.MinusTheme
import com.serranoie.app.minus.presentation.ui.theme.component.PaddedListGroup
import com.serranoie.app.minus.presentation.ui.theme.component.PaddedListItemPosition
import com.serranoie.app.minus.presentation.ui.theme.component.SettingsToggleItem
import com.serranoie.app.minus.presentation.ui.theme.component.numpad.BudgetSignToggle
import com.serranoie.app.minus.presentation.ui.theme.component.numpad.EditMode
import com.serranoie.app.minus.presentation.ui.theme.component.numpad.EditStage
import com.serranoie.app.minus.presentation.ui.theme.component.numpad.EditorState
import com.serranoie.app.minus.presentation.ui.theme.component.numpad.Numpad
import com.serranoie.app.minus.presentation.ui.theme.component.numpad.SavedCategoriesGrid
import com.serranoie.app.minus.presentation.ui.theme.titleMediumCondensed
import com.serranoie.app.minus.presentation.ui.theme.titleSmallCondensed

private val PAGE_TITLES = listOf(
    R.string.settings_pill_layout_title,
    R.string.settings_layout_page_numpad,
    R.string.settings_layout_page_categories,
)

@Composable
internal fun LayoutEditor(
    state: SettingsUiState,
    initialPage: Int = 0,
    onPillPresetSelected: (Int) -> Unit = {},
    onPillActionToggle: (PillAction) -> Unit = {},
    onEntryDateTimePickerToggle: () -> Unit = {},
    onCreditQuickToggle: () -> Unit = {},
    onCreatePocketClick: () -> Unit = {},
    onCalculatorNumpadLayoutToggle: () -> Unit = {},
    onBudgetSignToggleToggle: () -> Unit = {},
    onExtraNoteToggle: () -> Unit = {},
    onNewCategoryTagToggle: () -> Unit = {},
    onCategoryPickerDirectPopupToggle: () -> Unit = {},
    onCategoryGridModeToggle: () -> Unit = {},
) {
    val pagerState = rememberPagerState(initialPage) { PAGE_TITLES.size }

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        HorizontalPager(
            state = pagerState,
            contentPadding = PaddingValues(horizontal = 16.dp),
            pageSpacing = 32.dp,
            verticalAlignment = Alignment.Top,
            modifier = Modifier
                .animateContentSize()
                .testTag("LayoutEditorPager"),
        ) { page ->
            PreviewCard(stringResource(PAGE_TITLES[page])) {
                when (page) {
                    0 -> PillPreview(state)
                    1 -> NumpadPreview(state)
                    else -> CategoriesPreview(state)
                }
            }
        }

        PagerDots(pagerState)

        AnimatedContent(
            targetState = pagerState.currentPage,
            transitionSpec = { fadeIn() togetherWith fadeOut() },
            label = "layoutEditorOptions",
        ) { page ->
            when (page) {
                0 -> PillOptions(
                    state,
                    onPillPresetSelected,
                    onPillActionToggle,
                    onEntryDateTimePickerToggle,
                    onCreditQuickToggle,
                    onCreatePocketClick,
                )

                1 -> NumpadOptions(state, onCalculatorNumpadLayoutToggle)
                else -> CategoriesOptions(
                    state,
                    onBudgetSignToggleToggle,
                    onExtraNoteToggle,
                    onNewCategoryTagToggle,
                    onCategoryPickerDirectPopupToggle,
                    onCategoryGridModeToggle,
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun PreviewCard(title: String, content: @Composable ColumnScope.() -> Unit) {
    Surface(
        shape = RoundedCornerShape(28.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHighest,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier
                .padding(16.dp)
                .animateContentSize(),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(title, style = MaterialTheme.typography.titleSmallCondensed)
            content()
        }
    }
}

@Composable
private fun NumpadPreview(state: SettingsUiState) {
    Box(
        Modifier
            .fillMaxWidth()
            .height(NUMPAD_PREVIEW_HEIGHT)
    ) {
        Numpad(
            editorState = PREVIEW_EDITOR_STATE,
            calculatorLayout = state.isCalculatorNumpadLayoutEnabled,
            enableCalculationMode = false,
        )
    }
}

@Composable
private fun NumpadOptions(
    state: SettingsUiState,
    onCalculatorNumpadLayoutToggle: () -> Unit,
) {
    PaddedListGroup {
        SettingsToggleItem(
            icon = Icons.Rounded.Calculate,
            title = stringResource(R.string.settings_calculator_numpad_title),
            description = stringResource(R.string.settings_calculator_numpad_subtitle),
            checked = state.isCalculatorNumpadLayoutEnabled,
            onToggle = onCalculatorNumpadLayoutToggle,
            position = PaddedListItemPosition.Single,
            modifier = Modifier.testTag("AppearanceCalculatorNumpadItem"),
            expandDescription = false,
        )
    }
}

@Composable
private fun CategoriesPreview(state: SettingsUiState) {
    val tags = stringArrayResource(R.array.settings_layout_preview_categories).toList()
    var comment by remember { mutableStateOf("") }
    var note by remember { mutableStateOf("") }
    var adding by remember { mutableStateOf(false) }
    var gridVisible by remember(state.isCategoryGridModeEnabled) { mutableStateOf(state.isCategoryGridModeEnabled) }
    val focusController = remember { FocusController() }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = CATEGORIES_PREVIEW_MIN_HEIGHT),
        verticalArrangement = Arrangement.spacedBy(12.dp, Alignment.Bottom),
    ) {
        if (state.isNewCategoryTagEnabled) {
            Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.CenterEnd) {
                NewCategoryTag(onCreateCategory = { true }, extendWidth = NEW_CATEGORY_TAG_WIDTH)
            }
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            if (state.isBudgetSignToggleEnabled) {
                BudgetSignToggle(
                    adding = adding,
                    onSelected = { adding = it },
                    modifier = Modifier.padding(end = 8.dp),
                )
            }
            key(state.isCategoryPickerDirectPopupEnabled) {
                CategoryToolbar(
                    tags = tags,
                    currentComment = comment,
                    stage = EditStage.EDIT_SPENT,
                    onCommentUpdate = { comment = it },
                    editorFocusController = focusController,
                    currentNote = note,
                    onNoteUpdate = { note = it },
                    extraNoteEnabled = state.isExtraNoteEnabled,
                    directCategoryPopupEnabled = state.isCategoryPickerDirectPopupEnabled,
                    categoryGridModeEnabled = state.isCategoryGridModeEnabled,
                    isCategoryGridVisible = gridVisible,
                    onShowCategoryGrid = { gridVisible = true },
                    onHideCategoryGrid = { gridVisible = false },
                    modifier = Modifier.weight(1f),
                    startCategoryEdit = state.isCategoryPickerDirectPopupEnabled,
                    categoryTagOnlyIcon = shouldShowCategoryTagOnlyIcon(
                        tagsCount = tags.size,
                        hasBudgetSignToggle = state.isBudgetSignToggleEnabled,
                    ),
                )
            }
        }
        AnimatedVisibility(state.isCategoryGridModeEnabled && gridVisible) {
            Box(
                Modifier
                    .fillMaxWidth()
                    .height(GRID_PREVIEW_HEIGHT)
                    .nestedScroll(KeepScrollInside)
            ) {
                SavedCategoriesGrid(
                    tags = tags,
                    onCategorySelected = {
                        comment = it
                        gridVisible = false
                    },
                    selectedCategory = comment,
                    applyWindowInsets = false,
                )
            }
        }
    }
}

@Composable
private fun CategoriesOptions(
    state: SettingsUiState,
    onBudgetSignToggleToggle: () -> Unit,
    onExtraNoteToggle: () -> Unit,
    onNewCategoryTagToggle: () -> Unit,
    onCategoryPickerDirectPopupToggle: () -> Unit,
    onCategoryGridModeToggle: () -> Unit,
) {
    PaddedListGroup {
        SettingsToggleItem(
            icon = Icons.Rounded.Exposure,
            title = stringResource(R.string.settings_budget_sign_toggle_title),
            description = stringResource(R.string.settings_budget_sign_toggle_subtitle),
            checked = state.isBudgetSignToggleEnabled,
            onToggle = onBudgetSignToggleToggle,
            position = PaddedListItemPosition.First,
            modifier = Modifier.testTag("AppearanceBudgetSignToggleItem"),
            expandDescription = false,
        )
        SettingsToggleItem(
            icon = Icons.AutoMirrored.Filled.ViewList,
            title = stringResource(R.string.settings_feature_category_grid_title),
            description = stringResource(R.string.settings_category_grid_mode_description),
            checked = state.isCategoryGridModeEnabled,
            onToggle = onCategoryGridModeToggle,
            position = PaddedListItemPosition.Middle,
            modifier = Modifier.testTag("FeatureLabCategoryGridMode"),
            label = stringResource(R.string.settings_feature_experimental),
            expandDescription = false,
        )
        SettingsToggleItem(
            icon = Icons.Rounded.EditNote,
            title = stringResource(R.string.settings_feature_extra_note_title),
            description = stringResource(R.string.settings_feature_extra_note_description),
            checked = state.isExtraNoteEnabled,
            onToggle = onExtraNoteToggle,
            position = PaddedListItemPosition.Middle,
            modifier = Modifier.testTag("FeatureLabExtraNote"),
            expandDescription = false,
        )
        SettingsToggleItem(
            icon = Icons.Rounded.NewLabel,
            title = stringResource(R.string.settings_feature_new_category_tag_title),
            description = stringResource(R.string.settings_feature_new_category_tag_description),
            checked = state.isNewCategoryTagEnabled,
            onToggle = onNewCategoryTagToggle,
            position = PaddedListItemPosition.Middle,
            modifier = Modifier.testTag("FeatureLabNewCategoryTag"),
            expandDescription = false,
        )
        SettingsToggleItem(
            icon = Icons.Rounded.Sell,
            title = stringResource(R.string.settings_feature_category_direct_popup_title),
            description = stringResource(R.string.settings_category_picker_direct_popup_description),
            checked = state.isCategoryPickerDirectPopupEnabled,
            onToggle = onCategoryPickerDirectPopupToggle,
            position = PaddedListItemPosition.Last,
            modifier = Modifier.testTag("FeatureLabCategoryDirectPopup"),
            expandDescription = false,
        )
    }
}

private val KeepScrollInside = object : NestedScrollConnection {
    override fun onPostScroll(
        consumed: Offset,
        available: Offset,
        source: NestedScrollSource
    ): Offset = available

    override suspend fun onPostFling(consumed: Velocity, available: Velocity): Velocity = available
}

private val NUMPAD_PREVIEW_HEIGHT = 380.dp
private val CATEGORIES_PREVIEW_MIN_HEIGHT = 380.dp
private val GRID_PREVIEW_HEIGHT = 200.dp
private val NEW_CATEGORY_TAG_WIDTH = 200.dp
private val PREVIEW_EDITOR_STATE = EditorState(
    mode = EditMode.ADD,
    rawSpentValue = "42",
    stage = EditStage.EDIT_SPENT,
    currentSpent = "42",
    currentComment = "",
    editedTransaction = null,
)

@PreviewLightDark
@Composable
private fun LayoutEditorPreview() {
    MinusTheme {
        Surface(color = MaterialTheme.colorScheme.surface) {
            LayoutEditor(
                state = SettingsUiState(
                    hasSavingsPockets = false,
                    isCreditQuickToggleEnabled = true,
                    isEntryDateTimePickerEnabled = true,
                ),
            )
        }
    }
}
