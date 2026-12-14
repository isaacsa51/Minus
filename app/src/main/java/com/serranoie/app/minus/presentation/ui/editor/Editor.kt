@file:OptIn(ExperimentalMaterial3ExpressiveApi::class)

package com.serranoie.app.minus.presentation.ui.editor

import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.foundation.layout.heightIn
import com.serranoie.app.minus.presentation.ui.theme.component.numpad.BudgetSignToggle
import com.serranoie.app.minus.presentation.ui.theme.component.numpad.isAddingToBudget
import com.serranoie.app.minus.domain.calculator.EXPRESSION_SYMBOLS
import android.content.res.Configuration
import androidx.compose.animation.AnimatedContent
import androidx.compose.material3.Surface
import androidx.compose.ui.draw.clip
import androidx.compose.animation.core.EaseInOutQuad
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.ExperimentalAnimationApi
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.CreditCard
import androidx.compose.material.icons.rounded.EventRepeat
import androidx.compose.material.icons.rounded.Savings
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import com.serranoie.app.minus.domain.model.SavingsPocket
import com.serranoie.app.minus.presentation.ui.analytics.pocketDisplayName
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.ButtonGroupDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.PlainTooltip
import androidx.compose.material3.Text
import androidx.compose.material3.ToggleButton
import androidx.compose.material3.ToggleButtonDefaults
import androidx.compose.material3.TooltipAnchorPosition
import androidx.compose.material3.TooltipBox
import androidx.compose.material3.TooltipDefaults
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.material3.rememberTooltipState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.paneTitle
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.BaselineShift
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.serranoie.app.minus.R
import com.serranoie.app.minus.domain.model.BudgetPeriod
import com.serranoie.app.minus.domain.model.BudgetSettings
import com.serranoie.app.minus.domain.model.BudgetSplitMode
import com.serranoie.app.minus.domain.model.BudgetState
import com.serranoie.app.minus.domain.model.CategoryLimitUnit
import com.serranoie.app.minus.domain.model.RecurrentFrequency
import com.serranoie.app.minus.domain.model.SupportedCurrency
import com.serranoie.app.minus.domain.model.SymbolPosition
import com.serranoie.app.minus.presentation.ui.budget.BudgetUiState
import com.serranoie.app.minus.presentation.ui.editor.calculation.evaluateCalculation
import com.serranoie.app.minus.presentation.ui.editor.category.CategoryLimitsUi
import com.serranoie.app.minus.presentation.ui.editor.category.CategoryToolbar
import com.serranoie.app.minus.presentation.ui.editor.category.EditableCategoryTag
import com.serranoie.app.minus.presentation.ui.editor.category.FocusController
import com.serranoie.app.minus.presentation.ui.editor.category.NewCategoryTag
import com.serranoie.app.minus.presentation.ui.editor.category.PocketTag
import com.serranoie.app.minus.presentation.ui.editor.category.SelectedCategoryLimitCard
import com.serranoie.app.minus.presentation.ui.editor.dialogs.CreditCutoffDayDialog
import com.serranoie.app.minus.presentation.ui.editor.dialogs.RecurrentExpenseDialog
import com.serranoie.app.minus.presentation.ui.editor.note.EditableNoteTag
import com.serranoie.app.minus.presentation.ui.editor.sheets.BudgetPeriodSheet
import com.serranoie.app.minus.presentation.ui.theme.MinusTheme
import com.serranoie.app.minus.presentation.ui.theme.colorButton
import com.serranoie.app.minus.presentation.ui.theme.component.AutoResizeBasicTextField
import com.serranoie.app.minus.presentation.ui.theme.component.budget.formula.LocalBudgetFormulaHost
import com.serranoie.app.minus.presentation.ui.theme.component.budget.pill.BUDGET_PILL_FORMULA_KEY
import com.serranoie.app.minus.presentation.ui.theme.component.budget.pill.BudgetPill
import com.serranoie.app.minus.presentation.ui.theme.component.numpad.EditStage
import com.serranoie.app.minus.presentation.ui.theme.displayLargeCondensed
import com.serranoie.app.minus.presentation.ui.theme.titleSmallCondensed
import com.serranoie.app.minus.presentation.ui.tutorial.TutorialBoxState
import com.serranoie.app.minus.presentation.ui.tutorial.markForTutorial
import com.serranoie.app.minus.presentation.util.LocalCensorMode
import com.serranoie.app.minus.presentation.util.Utils.strongHapticFeedback
import com.serranoie.app.minus.presentation.util.Utils.weakHapticFeedback
import com.serranoie.app.minus.presentation.util.font.format.symbolOnlyCurrencyFormat
import com.serranoie.app.minus.presentation.util.haptic.HapticUtil.performUIHaptic
import java.math.BigDecimal
import java.time.LocalDate
import kotlin.time.Duration.Companion.milliseconds
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import com.serranoie.app.minus.presentation.ui.history.edit.TransactionDateTimeRow
import com.serranoie.app.minus.presentation.ui.history.edit.dialogs.EditDatePickerDialog
import com.serranoie.app.minus.presentation.ui.history.edit.dialogs.EditTimePickerDialog
import java.time.LocalDateTime

private val EditorFontSize = 96.sp
private const val EditorSymbolScale = 0.45f
private val EditorMinFontSize = 24.sp

private val CalcInputMinFontSize = 20.sp
private val CalcInputMaxFontSize = 57.sp
private val CalcResultMinFontSize = 16.sp
private val CalcResultMaxFontSize = 36.sp

@OptIn(ExperimentalAnimationApi::class, ExperimentalMaterial3Api::class)
@Composable
fun Editor(
    uiState: BudgetUiState,
    animState: AnimState,
    onInputChange: (String) -> Unit = {},
    onFocus: () -> Unit,
    onOpenHistory: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenAnalytics: () -> Unit = {},
    onOpenWallet: () -> Unit = {},
    onUnresolvedSurplusBannerClick: () -> Unit = {},
    onPendingLeftoverClick: () -> Unit = {},
    leftoverChoiceOpen: Boolean = false,
    openWalletOnStart: Boolean = false,
    showBudgetPeriodSheet: Boolean = false,
    forceBudgetPeriodSheetSetup: Boolean = false,
    selectedViewPeriod: BudgetPeriod? = null,
    onShowBudgetPeriodSheet: () -> Unit = {},
    onHideBudgetPeriodSheet: () -> Unit = {},
    onPeriodSelected: (BudgetPeriod) -> Unit = {},
    onCommentClick: () -> Unit,
    onBudgetPillClickForTutorial: () -> Unit = {},
    onAnalyticsClickForTutorial: () -> Unit = {},
    onChangePeriod: (BudgetPeriod) -> Unit = {},
    onFinishBudgetEarly: () -> Unit,
    onSaveBudget: (BudgetSettings) -> Unit = {},
    onCommentUpdate: (String) -> Unit = {},
    onNoteUpdate: (String) -> Unit = {},
    onDeleteTag: (String) -> Unit = {},
    onSetCategoryLimit: ((String, BigDecimal?, CategoryLimitUnit) -> Unit)?,
    onCreateCategory: suspend (String) -> Boolean = { true },
    onCategoryEditingChanged: (Boolean) -> Unit = {},
    onRecurrentToggle: (Boolean) -> Unit = {},
    onCreditToggle: (Boolean) -> Unit = {},
    onSetAsideToggle: (Boolean) -> Unit = {},
    onPocketSelected: (Long) -> Unit = {},
    onBudgetSignSelected: ((Boolean) -> Unit)? = null,
    onEntryDateTimeSelected: ((LocalDateTime) -> Unit)? = null,
    showCreditQuickToggleFeature: Boolean = false,
    extraNoteEnabled: Boolean = false,
    newCategoryTagEnabled: Boolean = false,
    directCategoryPopupEnabled: Boolean = false,
    categoryGridModeEnabled: Boolean = false,
    isCategoryGridVisible: Boolean = false,
    isCalculation: Boolean = false,
    onShowCategoryGrid: () -> Unit = {},
    onHideCategoryGrid: () -> Unit = {},
    onDisableCalculationMode: () -> Unit = {},
    onDismissRecurrentDialog: () -> Unit = {},
    onDismissCreditCutoffDialog: () -> Unit = {},
    onRecurrentExpenseConfirm: (RecurrentFrequency, LocalDate, Int?, String) -> Unit = { _, _, _, _ -> },
    onCreditCutoffConfirm: (Int) -> Unit = {},
    onApply: () -> Unit = {},
    showAnalyticsButton: Boolean = true,
    showSettingsButton: Boolean = true,
    budgetPillHintAnchorModifier: Modifier = Modifier,
    analyticsHintAnchorModifier: Modifier = Modifier,
    tutorialBoxState: TutorialBoxState? = null,
    modifier: Modifier = Modifier,
) {
    val view = LocalView.current
    val scope = rememberCoroutineScope()
    val configuration = LocalConfiguration.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    val budgetPillBounce = remember { Animatable(1f) }
    val activeTransactionCount = uiState.transactions.count { !it.isDeleted }
    val lastTransactionCount = remember { mutableStateOf(activeTransactionCount) }
    LaunchedEffect(activeTransactionCount) {
        val added = activeTransactionCount == lastTransactionCount.value + 1
        lastTransactionCount.value = activeTransactionCount
        if (added) {
            budgetPillBounce.animateTo(
                1.1f,
                tween(durationMillis = 90, easing = FastOutSlowInEasing)
            )
            budgetPillBounce.animateTo(
                1f,
                tween(durationMillis = 140, easing = FastOutSlowInEasing)
            )
            view.strongHapticFeedback()
        }
    }

    val isSquareScreen =
        configuration.screenWidthDp.toFloat() / configuration.screenHeightDp.toFloat() > 0.8f
    val topBarHeight = if (isSquareScreen) 54.dp else 66.dp

    val editorFocusController = remember { FocusController() }

    if (uiState.showRecurrentDialog) {
        RecurrentExpenseDialog(
            budgetSettings = uiState.budgetSettings,
            onDismiss = onDismissRecurrentDialog,
            onConfirm = onRecurrentExpenseConfirm,
            budgetState = uiState.budgetState,
            amount = uiState.pendingRecurrentAmount,
            fallbackComments = mapOf(
                RecurrentFrequency.ONCE to stringResource(R.string.recurrent_ticket_once_unnamed),
                RecurrentFrequency.WEEKLY to stringResource(R.string.recurrent_ticket_weekly_unnamed),
                RecurrentFrequency.BIWEEKLY to stringResource(R.string.recurrent_ticket_biweekly_unnamed),
                RecurrentFrequency.MONTHLY to stringResource(R.string.recurrent_ticket_monthly_unnamed),
            ),
        )
    }

    if (uiState.showCreditCutoffDialog) {
        CreditCutoffDayDialog(
            initialDay = uiState.budgetSettings?.creditCardCutoffDay ?: 15,
            onDismiss = onDismissCreditCutoffDialog,
            onConfirm = onCreditCutoffConfirm
        )
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(colorButton)
            .statusBarsPadding()
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null
            ) { onFocus() }
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(topBarHeight)
                .padding(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            val periodSurplus = uiState.hasUnresolvedRolloverSurplus
            val pendingLeftover = uiState.budgetState?.pendingLeftover?.takeIf { it.signum() > 0 }
            BudgetPill(
                budgetState = uiState.budgetState,
                budgetSettings = uiState.budgetSettings,
                viewPeriod = selectedViewPeriod ?: BudgetPeriod.DAILY,
                currencyCode = uiState.budgetSettings?.currencyCode ?: "USD",
                centerRemainingAmount = animState == AnimState.EDITING,
                splitMode = uiState.budgetSettings?.effectiveSplitMode ?: BudgetSplitMode.DYNAMIC,
                calculationPreview = uiState.calculationPreview,
                draftAmount = uiState.numpadDraftAmount,
                hasUnresolvedSurplus = periodSurplus || pendingLeftover != null,
                unresolvedSurplusAmount = if (periodSurplus) uiState.unresolvedSurplusAmount else pendingLeftover,
                onOpenBudgetSheet = {
                    view.weakHapticFeedback()
                    onShowBudgetPeriodSheet()
                },
                onUnresolvedSurplusClick = {
                    view.weakHapticFeedback()
                    if (periodSurplus) onUnresolvedSurplusBannerClick() else onPendingLeftoverClick()
                },
                pinSurplusFace = leftoverChoiceOpen,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .graphicsLayer {
                        scaleX = budgetPillBounce.value
                        scaleY = budgetPillBounce.value
                    }
                    .animateContentSize(animationSpec = tween(200))
                    .padding(end = 8.dp)
                    .then(budgetPillHintAnchorModifier)
            )

            AnimatedContent(
                targetState = animState == AnimState.EDITING,
                modifier = Modifier.fillMaxHeight(),
                transitionSpec = {
                    slideInHorizontally(animationSpec = tween(200)) { it } + fadeIn(tween(200)) togetherWith slideOutHorizontally(
                        animationSpec = tween(200)
                    ) { -it } + fadeOut(
                        tween(
                            200
                        )
                    )
                },
                label = "topBarTrailingSwitch"
            ) { isEditing ->
                if (isEditing) {
                    Row(
                        modifier = Modifier.fillMaxHeight(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (uiState.pockets.isNotEmpty()) {
                            SetAsideToggle(
                                checked = uiState.isSetAsideEnabled,
                                onCheckedChange = { checked ->
                                    performUIHaptic(view)
                                    onSetAsideToggle(checked)
                                },
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                        }
                        if (showCreditQuickToggleFeature) {
                            FlowRow(
                                modifier = Modifier.fillMaxHeight(),
                                horizontalArrangement = Arrangement.spacedBy(
                                    ButtonGroupDefaults.ConnectedSpaceBetween
                                ),
                                verticalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                val creditDescription = "Credit card payment"
                                TooltipBox(
                                    positionProvider = TooltipDefaults.rememberTooltipPositionProvider(
                                        TooltipAnchorPosition.Above
                                    ),
                                    tooltip = {
                                        PlainTooltip(
                                            modifier = Modifier.semantics {
                                                liveRegion = LiveRegionMode.Assertive
                                                paneTitle = creditDescription
                                            }
                                        ) { Text(creditDescription) }
                                    },
                                    state = rememberTooltipState(),
                                ) {
                                    ToggleButton(
                                        checked = uiState.isCreditEnabled,
                                        onCheckedChange = {
                                            performUIHaptic(view)
                                            onCreditToggle(it)
                                        },
                                        shapes = ButtonGroupDefaults.connectedLeadingButtonShapes(),
                                        modifier = Modifier
                                            .fillMaxHeight()
                                            .semantics { role = Role.RadioButton }
                                            .let { m ->
                                                if (tutorialBoxState != null) m.markForTutorial(
                                                    tutorialBoxState,
                                                    index = 8
                                                ) else m
                                            },
                                        colors = ToggleButtonDefaults.toggleButtonColors(
                                            containerColor = MaterialTheme.colorScheme.tertiaryContainer.copy(
                                                alpha = 0.65f
                                            ),
                                            checkedContainerColor = MaterialTheme.colorScheme.tertiary,
                                            contentColor = MaterialTheme.colorScheme.tertiary,
                                            checkedContentColor = MaterialTheme.colorScheme.onTertiary
                                        )
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.CreditCard,
                                            contentDescription = creditDescription
                                        )
                                    }
                                }

                                val recurrentDescription = "Recurrent payment"
                                TooltipBox(
                                    positionProvider = TooltipDefaults.rememberTooltipPositionProvider(
                                        TooltipAnchorPosition.Above
                                    ),
                                    tooltip = {
                                        PlainTooltip(
                                            modifier = Modifier.semantics {
                                                liveRegion = LiveRegionMode.Assertive
                                                paneTitle = recurrentDescription
                                            }
                                        ) { Text(recurrentDescription) }
                                    },
                                    state = rememberTooltipState(),
                                ) {
                                    ToggleButton(
                                        checked = uiState.isRecurrentEnabled,
                                        onCheckedChange = { checked ->
                                            performUIHaptic(view)
                                            onRecurrentToggle(checked)
                                        },
                                        shapes = ButtonGroupDefaults.connectedTrailingButtonShapes(),
                                        modifier = Modifier
                                            .fillMaxHeight()
                                            .semantics { role = Role.RadioButton }
                                            .let { m ->
                                                if (tutorialBoxState != null) m.markForTutorial(
                                                    tutorialBoxState,
                                                    index = 4
                                                ) else m
                                            },
                                        colors = ToggleButtonDefaults.toggleButtonColors(
                                            containerColor = MaterialTheme.colorScheme.tertiaryContainer.copy(
                                                alpha = 0.65f
                                            ),
                                            checkedContainerColor = MaterialTheme.colorScheme.tertiary,
                                            contentColor = MaterialTheme.colorScheme.tertiary,
                                            checkedContentColor = MaterialTheme.colorScheme.onTertiary
                                        )
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.EventRepeat,
                                            contentDescription = recurrentDescription
                                        )
                                    }
                                }
                            }
                        } else {
                            val recurrentDescription = "Recurrent payment"
                            TooltipBox(
                                positionProvider = TooltipDefaults.rememberTooltipPositionProvider(
                                    TooltipAnchorPosition.Below
                                ),
                                tooltip = {
                                    PlainTooltip(
                                        modifier = Modifier.semantics {
                                            liveRegion = LiveRegionMode.Assertive
                                            paneTitle = recurrentDescription
                                        }
                                    ) { Text(recurrentDescription) }
                                },
                                state = rememberTooltipState(),
                            ) {
                                ToggleButton(
                                    checked = uiState.isRecurrentEnabled,
                                    onCheckedChange = { checked ->
                                        performUIHaptic(view)
                                        onRecurrentToggle(checked)
                                    },
                                    shapes = ToggleButtonDefaults.shapes(),
                                    modifier = Modifier
                                        .fillMaxHeight()
                                        .semantics { role = Role.RadioButton }
                                        .let { m ->
                                            if (tutorialBoxState != null) m.markForTutorial(
                                                tutorialBoxState,
                                                index = 4
                                            ) else m
                                        },
                                    colors = ToggleButtonDefaults.toggleButtonColors(
                                        containerColor = MaterialTheme.colorScheme.tertiaryContainer.copy(
                                            alpha = 0.65f
                                        ),
                                        checkedContainerColor = MaterialTheme.colorScheme.tertiary,
                                        contentColor = MaterialTheme.colorScheme.tertiary,
                                        checkedContentColor = MaterialTheme.colorScheme.onTertiary
                                    )
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.EventRepeat,
                                        contentDescription = recurrentDescription
                                    )
                                }
                            }
                        }
                    }
                } else {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        if (showAnalyticsButton) {
                            IconButton(
                                onClick = {
                                    onAnalyticsClickForTutorial()
                                    view.weakHapticFeedback()
                                    onOpenAnalytics()
                                },
                                modifier = Modifier
                                    .size(48.dp)
                                    .then(analyticsHintAnchorModifier)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.BarChart,
                                    contentDescription = stringResource(R.string.analytics_title),
                                    tint = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.size(28.dp),
                                )
                            }
                        }

                        if (showSettingsButton) {
                            val isCensored = LocalCensorMode.current
                            IconButton(
                                onClick = {
                                    onOpenSettings()
                                    view.weakHapticFeedback()
                                },
                                modifier = Modifier
                                    .size(48.dp)
                                    .let { m ->
                                        if (tutorialBoxState != null) m.markForTutorial(
                                            tutorialBoxState,
                                            index = 2
                                        ) else m
                                    }
                            ) {
                                BadgedBox(
                                    badge = { if (isCensored) Badge() },
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Settings,
                                        contentDescription = stringResource(R.string.settings_title),
                                        tint = MaterialTheme.colorScheme.onSurface,
                                        modifier = Modifier.size(28.dp),
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        AnimatedContent(
            targetState = if (animState == AnimState.EDITING) AnimState.EDITING else AnimState.IDLE,
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            transitionSpec = {
                if (targetState == AnimState.EDITING) {
                    fadeIn(tween(200)) togetherWith fadeOut(tween(200))
                } else {
                    fadeIn(tween(300)) togetherWith fadeOut(tween(200))
                }
            },
            label = "editorContent"
        ) { state ->
            if (state == AnimState.EDITING) {
                EditingContent(
                    input = uiState.numpadInput,
                    currencyCode = uiState.budgetSettings?.currencyCode ?: "USD",
                    tags = uiState.tags,
                    currentComment = uiState.currentComment,
                    currentNote = uiState.currentNote,
                    extraNoteEnabled = extraNoteEnabled,
                    onCommentUpdate = onCommentUpdate,
                    onNoteUpdate = onNoteUpdate,
                    onDeleteTag = onDeleteTag,
                    limits = onSetCategoryLimit?.let { onSetLimit ->
                        CategoryLimitsUi(
                            statuses = uiState.categoryLimits,
                            pendingAmount = uiState.numpadInput.toBigDecimalOrNull(),
                            currencyCode = uiState.budgetSettings?.currencyCode ?: "USD",
                            onSetLimit = onSetLimit,
                        )
                    },
                    onCategoryEditingChanged = onCategoryEditingChanged,
                    editorFocusController = editorFocusController,
                    directCategoryPopupEnabled = directCategoryPopupEnabled,
                    categoryGridModeEnabled = categoryGridModeEnabled,
                    isCategoryGridVisible = isCategoryGridVisible,
                    isCalculation = isCalculation,
                    onShowCategoryGrid = onShowCategoryGrid,
                    onHideCategoryGrid = onHideCategoryGrid,
                    onDisableCalculationMode = onDisableCalculationMode,
                    onApply = onApply,
                    tutorialBoxState = tutorialBoxState,
                    onBudgetSignSelected = onBudgetSignSelected,
                    entryDateTimePicker = onEntryDateTimeSelected?.let { onSelected ->
                        val today = LocalDate.now()
                        EntryDateTimePicker(
                            dateTime = uiState.entryDateTime ?: LocalDateTime.now(),
                            minDate = uiState.budgetSettings?.startDate,
                            maxDate = uiState.budgetSettings?.let { minOf(today, it.getPeriodEndDate(today)) } ?: today,
                            onSelected = onSelected,
                        )
                    },
                    pocketPicker = if (uiState.isSetAsideEnabled) {
                        PocketPicker(uiState.pockets, uiState.selectedPocketId, onPocketSelected)
                    } else {
                        null
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                )
            } else {
                IdleContent(
                    onCreateCategory = onCreateCategory,
                    newCategoryTagEnabled = newCategoryTagEnabled,
                    onBudgetSignSelected = onBudgetSignSelected,
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                )
            }
        }
    }

    if (showBudgetPeriodSheet) {
        ModalBottomSheet(
            onDismissRequest = onHideBudgetPeriodSheet,
            sheetState = sheetState,
        ) {
            val formulaHost = LocalBudgetFormulaHost.current
            BudgetPeriodSheet(
                budgetSettings = uiState.budgetSettings,
                budgetState = uiState.budgetState,
                selectedPeriod = selectedViewPeriod,
                pendingExpensesCount = uiState.pendingExpensesForNextPeriod.size,
                currencyCode = uiState.budgetSettings?.currencyCode ?: "USD",
                startInEditMode = forceBudgetPeriodSheetSetup,
                transactions = uiState.transactions,
                onPeriodSelected = { newPeriod ->
                    onPeriodSelected(newPeriod)
                },
                onSaveBudget = { newSettings ->
                    onSaveBudget(newSettings)
                    scope.launch { sheetState.hide() }
                    onHideBudgetPeriodSheet()
                },
                onEditBudget = {
                    onShowBudgetPeriodSheet()
                    scope.launch { sheetState.hide() }
                },
                onFinishEarly = {
                    onFinishBudgetEarly()
                    onOpenAnalytics()
                    scope.launch { sheetState.hide() }
                    onHideBudgetPeriodSheet()
                },
                onShowFormula = formulaHost?.let { host ->
                    { request ->
                        scope.launch {
                            sheetState.hide()
                            onHideBudgetPeriodSheet()
                            host.show(BUDGET_PILL_FORMULA_KEY, request)
                        }
                    }
                },
            )
        }
    }
}

@Composable
private fun EditingContent(
    input: String,
    currencyCode: String,
    tags: List<String>,
    currentComment: String,
    currentNote: String = "",
    extraNoteEnabled: Boolean = false,
    onCommentUpdate: (String) -> Unit,
    onNoteUpdate: (String) -> Unit = {},
    onDeleteTag: (String) -> Unit,
    limits: CategoryLimitsUi?,
    onCategoryEditingChanged: (Boolean) -> Unit = {},
    editorFocusController: FocusController,
    directCategoryPopupEnabled: Boolean = false,
    categoryGridModeEnabled: Boolean = false,
    isCategoryGridVisible: Boolean = false,
    isCalculation: Boolean = false,
    onShowCategoryGrid: () -> Unit = {},
    onHideCategoryGrid: () -> Unit = {},
    onDisableCalculationMode: () -> Unit = {},
    onApply: () -> Unit = {},
    tutorialBoxState: TutorialBoxState? = null,
    onBudgetSignSelected: ((Boolean) -> Unit)? = null,
    entryDateTimePicker: EntryDateTimePicker? = null,
    pocketPicker: PocketPicker? = null,
    modifier: Modifier = Modifier
) {
    val currencyFormat = symbolOnlyCurrencyFormat(currencyCode)

    val hasExpressionOperators = remember(input) { input.any { it in EXPRESSION_SYMBOLS } }

    val isSimpleSignEntry = remember(input) {
        (input.startsWith("+") || input.startsWith("-")) &&
                input.substring(1).none { it in EXPRESSION_SYMBOLS }
    }

    val calculationResult = remember(input, hasExpressionOperators) {
        if (!hasExpressionOperators || input.isEmpty()) return@remember null

        val last = input.lastOrNull()
        if (last != null && (last in "+-×÷(" || last == '.')) {
            null
        } else {
            evaluateCalculation(input)
        }
    }

    val symbolStyle = MaterialTheme.typography.titleSmallCondensed.toSpanStyle()
    val annotatedDisplayContent =
        remember(input, currencyCode, hasExpressionOperators, symbolStyle) {
            val supportedCurrency = SupportedCurrency.findByCode(currencyCode)
            val currencySymbol = supportedCurrency?.symbol ?: "$"
            val isSymbolAtEnd = supportedCurrency?.symbolPosition == SymbolPosition.END

            if (hasExpressionOperators) {
                val leadingSign =
                    if (input.startsWith("+") || input.startsWith("-")) input[0].toString() else ""
                val remaining = if (leadingSign.isNotEmpty()) input.substring(1) else input
                val hasInnerOperators = remaining.any { it in EXPRESSION_SYMBOLS }

                val useLeadingSignOrder = leadingSign.isNotEmpty() && !hasInnerOperators

                val formattedRemaining = if (useLeadingSignOrder) {
                    val value = remaining.toBigDecimalOrNull() ?: BigDecimal.ZERO
                    val formatted = currencyFormat.format(value)
                    formatted.replace(currencySymbol, "").trim()
                } else {
                    remaining
                }

                AnnotatedString.Builder().apply {
                    if (useLeadingSignOrder) {
                        append(leadingSign)
                        if (isSymbolAtEnd) {
                            pushStyle(SpanStyle(fontWeight = FontWeight.Light))
                            append(formattedRemaining)
                            pop()
                            pushStyle(
                                symbolStyle.copy(
                                    fontSize = EditorFontSize * EditorSymbolScale,
                                    fontWeight = FontWeight.Bold,
                                    baselineShift = BaselineShift(0f)
                                )
                            )
                            append(currencySymbol)
                            pop()
                        } else {
                            pushStyle(
                                symbolStyle.copy(
                                    fontSize = EditorFontSize * EditorSymbolScale,
                                    fontWeight = FontWeight.Bold,
                                    baselineShift = BaselineShift(0f)
                                )
                            )
                            append(currencySymbol)
                            pop()
                            pushStyle(SpanStyle(fontWeight = FontWeight.Light))
                            append(formattedRemaining)
                            pop()
                        }
                    } else {
                        if (isSymbolAtEnd) {
                            pushStyle(SpanStyle(fontWeight = FontWeight.Light))
                            append(input)
                            pop()
                            pushStyle(
                                symbolStyle.copy(
                                    fontSize = EditorFontSize * EditorSymbolScale,
                                    fontWeight = FontWeight.Bold,
                                    baselineShift = BaselineShift(0f)
                                )
                            )
                            append(currencySymbol)
                            pop()
                        } else {
                            pushStyle(
                                symbolStyle.copy(
                                    fontSize = EditorFontSize * EditorSymbolScale,
                                    fontWeight = FontWeight.Bold,
                                    baselineShift = BaselineShift(0f)
                                )
                            )
                            append(currencySymbol)
                            pop()
                            pushStyle(SpanStyle(fontWeight = FontWeight.Light))
                            append(input)
                            pop()
                        }
                    }
                }.toAnnotatedString()
            } else {
                val value = input.toBigDecimalOrNull() ?: BigDecimal.ZERO
                val formatted = currencyFormat.format(value)
                val amount = formatted.replace(currencySymbol, "").trim()
                AnnotatedString.Builder().apply {
                    if (formatted.startsWith(currencySymbol)) {
                        pushStyle(
                            symbolStyle.copy(
                                fontSize = EditorFontSize * EditorSymbolScale,
                                fontWeight = FontWeight.Bold,
                                baselineShift = BaselineShift(0f)
                            )
                        )
                        append(currencySymbol)
                        pop()
                        pushStyle(SpanStyle(fontWeight = FontWeight.Light))
                        append(amount)
                        pop()
                    } else {
                        pushStyle(SpanStyle(fontWeight = FontWeight.Light))
                        append(amount)
                        pop()
                        pushStyle(
                            symbolStyle.copy(
                                fontSize = EditorFontSize * EditorSymbolScale,
                                fontWeight = FontWeight.Bold,
                                baselineShift = BaselineShift(0f)
                            )
                        )
                        append(currencySymbol)
                        pop()
                    }
                }.toAnnotatedString()
            }
        }

    val annotatedCalculationResult =
        remember(calculationResult, currencyCode, symbolStyle, isSimpleSignEntry) {
            if (calculationResult == null || isSimpleSignEntry) return@remember null
            val supportedCurrency = SupportedCurrency.findByCode(currencyCode)
            val currencySymbol = supportedCurrency?.symbol ?: "$"
            val isSymbolAtEnd = supportedCurrency?.symbolPosition == SymbolPosition.END

            val isNegative = calculationResult.startsWith("-")
            val sign = if (isNegative) "-" else ""
            val absValue = if (isNegative) calculationResult.substring(1) else calculationResult

            AnnotatedString.Builder().apply {
                append("= ")
                append(sign)
                if (isSymbolAtEnd) {
                    pushStyle(SpanStyle(fontWeight = FontWeight.Light))
                    append(absValue)
                    pop()
                    pushStyle(
                        symbolStyle.copy(
                            fontSize = CalcResultMaxFontSize * EditorSymbolScale,
                            fontWeight = FontWeight.Bold,
                            baselineShift = BaselineShift(0f)
                        )
                    )
                    append(currencySymbol)
                    pop()
                } else {
                    pushStyle(
                        symbolStyle.copy(
                            fontSize = CalcResultMaxFontSize * EditorSymbolScale,
                            fontWeight = FontWeight.Bold,
                            baselineShift = BaselineShift(0f)
                        )
                    )
                    append(currencySymbol)
                    pop()
                    pushStyle(SpanStyle(fontWeight = FontWeight.Light))
                    append(absValue)
                    pop()
                }
            }.toAnnotatedString()
        }

    val baseTextStyle = MaterialTheme.typography.displayLargeCondensed.copy(
        fontWeight = FontWeight.W500,
        fontSize = EditorFontSize,
    )

    BoxWithConstraints(
        modifier = modifier.fillMaxSize()
    ) {
        val density = LocalDensity.current
        val availableWidth = maxWidth - 32.dp
        val toolbarWidth = maxWidth - 48.dp
        val containerSizePx = remember(availableWidth, maxHeight, density) {
            with(density) {
                IntSize(
                    width = availableWidth.toPx().toInt(),
                    height = maxHeight.toPx().toInt()
                )
            }
        }

        Column(
            modifier = Modifier.fillMaxSize()
        ) {
            if (entryDateTimePicker != null) {
                EntryDateTimeRow(
                    picker = entryDateTimePicker,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 4.dp),
                )
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .padding(start = 16.dp, end = 16.dp),
                contentAlignment = Alignment.CenterEnd
            ) {
                AnimatedContent(
                    targetState = if (hasExpressionOperators && calculationResult != null && !isSimpleSignEntry) "result" else "input",
                    transitionSpec = {
                        (
                                fadeIn(animationSpec = tween(200)) + slideInHorizontally(
                                    animationSpec = tween(200)
                                ) { it / 4 }
                                ) togetherWith (
                                fadeOut(animationSpec = tween(200)) + slideOutHorizontally(
                                    animationSpec = tween(200)
                                ) { -it / 4 }
                                )
                    },
                    label = "EditorNumberTransition",
                    modifier = Modifier.fillMaxWidth()
                ) { state ->
                    if (state == "result" && hasExpressionOperators && calculationResult != null && !isSimpleSignEntry) {
                        Column(
                            horizontalAlignment = Alignment.End,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            AutoResizeBasicTextField(
                                value = input,
                                annotatedValue = annotatedDisplayContent,
                                onValueChange = {},
                                readOnly = true,
                                modifier = Modifier.wrapContentWidth(Alignment.End),
                                textStyle = baseTextStyle.copy(
                                    color = MaterialTheme.colorScheme.onSurface,
                                    textAlign = TextAlign.End
                                ),
                                singleLine = true,
                                minFontSize = CalcInputMinFontSize,
                                maxFontSize = CalcInputMaxFontSize,
                                containerSize = containerSizePx
                            )
                            AutoResizeBasicTextField(
                                value = calculationResult ?: "",
                                annotatedValue = annotatedCalculationResult,
                                onValueChange = {},
                                readOnly = true,
                                modifier = Modifier
                                    .wrapContentWidth(Alignment.End)
                                    .padding(top = 4.dp),
                                textStyle = baseTextStyle.copy(
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    textAlign = TextAlign.End
                                ),
                                singleLine = true,
                                minFontSize = CalcResultMinFontSize,
                                maxFontSize = CalcResultMaxFontSize,
                                containerSize = containerSizePx
                            )
                        }
                    } else {
                        AutoResizeBasicTextField(
                            value = input,
                            annotatedValue = annotatedDisplayContent,
                            onValueChange = {},
                            readOnly = true,
                            modifier = Modifier.wrapContentWidth(Alignment.End),
                            textStyle = baseTextStyle.copy(
                                color = MaterialTheme.colorScheme.onSurface,
                                textAlign = TextAlign.End
                            ),
                            singleLine = true,
                            minFontSize = EditorMinFontSize,
                            maxFontSize = EditorFontSize,
                            containerSize = containerSizePx,
                            decorationBox = { innerTextField ->
                                Box { innerTextField() }
                            }
                        )
                    }
                }
            }

            val selectedLimit = limits?.statuses?.get(currentComment.trim())
            var shownLimit by remember { mutableStateOf(selectedLimit) }
            if (selectedLimit != null) shownLimit = selectedLimit
            AnimatedVisibility(
                visible = selectedLimit != null,
                enter = expandVertically() + fadeIn(),
                exit = shrinkVertically() + fadeOut(),
            ) {
                shownLimit?.let { status ->
                    SelectedCategoryLimitCard(
                        status = status,
                        pendingAmount = limits?.pendingAmount,
                        currencyCode = currencyCode,
                        modifier = Modifier.padding(start = 24.dp, end = 24.dp, bottom = 12.dp),
                    )
                }
            }

            var lastPocketPicker by remember { mutableStateOf(pocketPicker) }
            if (pocketPicker != null) lastPocketPicker = pocketPicker
            var isRowEditing by remember { mutableStateOf(false) }
            val trackRowEditing: (Boolean) -> Unit = { editing ->
                isRowEditing = editing
                onCategoryEditingChanged(editing)
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.Bottom,
            ) {
                if (onBudgetSignSelected != null) {
                    AnimatedVisibility(
                        visible = !isRowEditing,
                        enter = fadeIn(tween(220, easing = EaseInOutQuad)) +
                            expandHorizontally(tween(220, easing = EaseInOutQuad)),
                        exit = fadeOut(tween(150, easing = EaseInOutQuad)) +
                            shrinkHorizontally(tween(150, easing = EaseInOutQuad)),
                    ) {
                        Box(
                            modifier = Modifier
                                .padding(start = 24.dp, end = 8.dp, bottom = 26.dp)
                                .heightIn(min = 44.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            BudgetSignToggle(
                                adding = isAddingToBudget(input),
                                onSelected = onBudgetSignSelected,
                            )
                        }
                    }
                }
                AnimatedContent(
                    targetState = pocketPicker != null,
                    transitionSpec = {
                        fadeIn(tween(220, easing = EaseInOutQuad)) +
                            slideInHorizontally(tween(220, easing = EaseInOutQuad)) { it / 4 } togetherWith
                            fadeOut(tween(150, easing = EaseInOutQuad)) +
                                slideOutHorizontally(tween(150, easing = EaseInOutQuad)) { it / 4 } using
                            SizeTransform(clip = false)
                    },
                    contentAlignment = Alignment.BottomEnd,
                    label = "pocketCategorySwap",
                    modifier = Modifier
                        .weight(1f)
                        .then(
                            if (onBudgetSignSelected != null && !isRowEditing) {
                                Modifier.fadeStartEdge(24.dp)
                            } else {
                                Modifier
                            }
                        ),
                ) { showPockets ->
                    val picker = lastPocketPicker
                    if (showPockets && picker != null) {
                        PocketChips(
                            picker = picker,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(bottom = 26.dp),
                        )
                    } else {
                        if (categoryGridModeEnabled) {
                            var isInlineNoteEditing by remember { mutableStateOf(false) }
                            var isInlineCategoryEditing by remember { mutableStateOf(false) }
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(start = 24.dp, end = 24.dp, bottom = 26.dp),
                                horizontalArrangement = Arrangement.End,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                if (extraNoteEnabled && !isInlineCategoryEditing) {
                                    EditableNoteTag(
                                        currentNote = currentNote,
                                        onNoteUpdate = onNoteUpdate,
                                        editorFocusController = editorFocusController,
                                        extendWidth = toolbarWidth,
                                        onlyIcon = false,
                                        onEdit = { editing ->
                                            isInlineNoteEditing = editing
                                            trackRowEditing(editing || isInlineCategoryEditing)
                                        },
                                    )
                                }
                                if (!isInlineNoteEditing) {
                                    if (extraNoteEnabled && !isInlineCategoryEditing) {
                                        Spacer(Modifier.width(8.dp))
                                    }
                                    EditableCategoryTag(
                                        currentComment = currentComment,
                                        tags = tags,
                                        onCommentUpdate = onCommentUpdate,
                                        editorFocusController = editorFocusController,
                                        modifier = Modifier.let { m ->
                                            if (tutorialBoxState != null) m.markForTutorial(
                                                tutorialBoxState,
                                                index = 3
                                            ) else m
                                        },
                                        extendWidth = toolbarWidth,
                                        onlyIcon = false,
                                        onEdit = { editing ->
                                            isInlineCategoryEditing = editing
                                            trackRowEditing(editing || isInlineNoteEditing)
                                        },
                                        onDeleteTag = onDeleteTag,
                                        directCategoryPopupEnabled = directCategoryPopupEnabled,
                                        categoryGridModeEnabled = categoryGridModeEnabled,
                                        isCategoryGridVisible = isCategoryGridVisible,
                                        isCalculation = isCalculation,
                                        onShowCategoryGrid = onShowCategoryGrid,
                                        onHideCategoryGrid = onHideCategoryGrid,
                                        onDisableCalculationMode = onDisableCalculationMode,
                                        limits = limits,
                                        splitInput = input,
                                        currencyCode = currencyCode,
                                    )
                                }
                            }
                        } else {
                            CategoryToolbar(
                                tags = tags,
                                currentComment = currentComment,
                                stage = EditStage.EDIT_SPENT,
                                onCommentUpdate = onCommentUpdate,
                                currentNote = currentNote,
                                onNoteUpdate = onNoteUpdate,
                                extraNoteEnabled = extraNoteEnabled,
                                onDeleteTag = onDeleteTag,
                                onEditingChanged = trackRowEditing,
                                editorFocusController = editorFocusController,
                                directCategoryPopupEnabled = directCategoryPopupEnabled,
                                categoryGridModeEnabled = categoryGridModeEnabled,
                                isCategoryGridVisible = isCategoryGridVisible,
                                isCalculation = isCalculation,
                                onShowCategoryGrid = onShowCategoryGrid,
                                onHideCategoryGrid = onHideCategoryGrid,
                                onDisableCalculationMode = onDisableCalculationMode,
                                limits = limits,
                                splitInput = input,
                                currencyCode = currencyCode,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(bottom = 26.dp)
                                    .let { m ->
                                        if (tutorialBoxState != null) m.markForTutorial(
                                            tutorialBoxState,
                                            index = 3
                                        ) else m
                                    },
                            )
                        }
                    }
                }
            }

        }
    }
}

private data class EntryDateTimePicker(
    val dateTime: LocalDateTime,
    val minDate: LocalDate?,
    val maxDate: LocalDate,
    val onSelected: (LocalDateTime) -> Unit,
)

@Composable
private fun EntryDateTimeRow(picker: EntryDateTimePicker, modifier: Modifier = Modifier) {
    var showDatePicker by remember { mutableStateOf(false) }
    var showTimePicker by remember { mutableStateOf(false) }
    val date = picker.dateTime.toLocalDate()
    val time = picker.dateTime.toLocalTime()

    TransactionDateTimeRow(
        date = date,
        time = time,
        onDateClick = { showDatePicker = true },
        onTimeClick = { showTimePicker = true },
        today = LocalDate.now(),
        fillWidth = true,
        modifier = modifier,
    )

    if (showDatePicker) {
        EditDatePickerDialog(
            initialDate = date,
            minDate = picker.minDate,
            maxDate = picker.maxDate,
            onDismiss = { showDatePicker = false },
            onDateSelected = { selected ->
                picker.onSelected(selected.atTime(time))
                showDatePicker = false
            },
        )
    }

    if (showTimePicker) {
        EditTimePickerDialog(
            initialHour = time.hour,
            initialMinute = time.minute,
            onDismiss = { showTimePicker = false },
            onTimeSelected = { hour, minute ->
                picker.onSelected(date.atTime(hour, minute))
                showTimePicker = false
            },
        )
    }
}

private fun Modifier.fadeStartEdge(width: Dp): Modifier =
    graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
        .drawWithContent {
            drawContent()
            val fade = width.toPx()
            val brush = if (layoutDirection == LayoutDirection.Rtl) {
                Brush.horizontalGradient(
                    0f to Color.Black,
                    1f to Color.Transparent,
                    startX = size.width - fade,
                    endX = size.width,
                )
            } else {
                Brush.horizontalGradient(0f to Color.Transparent, 1f to Color.Black, startX = 0f, endX = fade)
            }
            drawRect(brush = brush, blendMode = BlendMode.DstIn)
        }

private class PocketPicker(
    val pockets: List<SavingsPocket>,
    val selectedId: Long?,
    val onSelect: (Long) -> Unit,
)

@Composable
private fun PocketChips(picker: PocketPicker, modifier: Modifier = Modifier) {
    Row(
        modifier = modifier
            .horizontalScroll(rememberScrollState())
            .padding(horizontal = 24.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End),
    ) {
        picker.pockets.forEach { pocket ->
            PocketTag(
                label = pocketDisplayName(pocket),
                selected = pocket.id == picker.selectedId,
                onClick = { picker.onSelect(pocket.id) },
            )
        }
    }
}

@Composable
private fun SetAsideToggle(checked: Boolean, onCheckedChange: (Boolean) -> Unit) {
    val description = stringResource(R.string.pockets_set_aside)
    ToggleButton(
        checked = checked,
        onCheckedChange = onCheckedChange,
        shapes = ToggleButtonDefaults.shapes(),
        modifier = Modifier.fillMaxHeight(),
        colors = ToggleButtonDefaults.toggleButtonColors(
            containerColor = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.65f),
            checkedContainerColor = MaterialTheme.colorScheme.tertiary,
            contentColor = MaterialTheme.colorScheme.tertiary,
            checkedContentColor = MaterialTheme.colorScheme.onTertiary,
        ),
    ) {
        Icon(imageVector = Icons.Rounded.Savings, contentDescription = description)
    }
}

@Composable
private fun IdleContent(
    onCreateCategory: suspend (String) -> Boolean = { true },
    newCategoryTagEnabled: Boolean = false,
    onBudgetSignSelected: ((Boolean) -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val cursorVisible = remember { mutableStateOf(true) }
    LaunchedEffect(Unit) {
        while (true) {
            delay(530.milliseconds)
            cursorVisible.value = !cursorVisible.value
        }
    }

    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val tagWidth = maxWidth - 48.dp

        Column(modifier = Modifier.fillMaxSize()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .padding(horizontal = 16.dp),
                contentAlignment = Alignment.CenterEnd
            ) {
                val dashWidth = 4.dp
                val dashHeight = 96.dp
                Box(
                    modifier = Modifier
                        .size(width = dashWidth, height = dashHeight)
                        .graphicsLayer {
                            alpha = if (cursorVisible.value) 1f else 0f
                        }
                        .background(
                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.15f),
                            shape = CircleShape
                        )
                )
            }

            if (newCategoryTagEnabled || onBudgetSignSelected != null) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 44.dp)
                        .padding(start = 24.dp, end = 24.dp, bottom = 26.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    if (onBudgetSignSelected != null) {
                        BudgetSignToggle(adding = false, onSelected = onBudgetSignSelected)
                    }
                    Spacer(Modifier.weight(1f))
                    if (newCategoryTagEnabled) {
                        NewCategoryTag(
                            onCreateCategory = onCreateCategory,
                            extendWidth = tagWidth,
                        )
                    }
                }
            }
        }
    }
}

@Preview
@Composable
fun EditorPreview_Idle() {
    MinusTheme {
        Editor(
            onSetCategoryLimit = null,
            uiState = BudgetUiState(
                budgetSettings = BudgetSettings(
                    totalBudget = BigDecimal("500.00"),
                    period = BudgetPeriod.DAILY,
                    startDate = LocalDate.now(),
                    currencyCode = "USD"
                ),
                budgetState = BudgetState(
                    remainingToday = BigDecimal("110.00"),
                    totalSpentToday = BigDecimal("12.50"),
                    dailyBudget = BigDecimal("122.50"),
                    daysRemaining = 15,
                    progress = 0.1f,
                    isOverBudget = false,
                    totalBudget = BigDecimal("500.00"),
                    totalSpentInPeriod = BigDecimal("12.50")
                ),
                transactions = emptyList(),
                numpadInput = "",
                isNumpadValid = false
            ),
            animState = AnimState.IDLE,
            onFocus = {},
            onOpenHistory = {},
            onOpenSettings = {},
            onCommentClick = {},
            onCommentUpdate = {},
            onDeleteTag = {},
            onRecurrentToggle = {},
            onCreditToggle = {},
            onDismissRecurrentDialog = {},
            onDismissCreditCutoffDialog = {},
            onRecurrentExpenseConfirm = { _, _, _, _ -> },
            onCreditCutoffConfirm = {},
            onFinishBudgetEarly = {},
        )
    }
}

@PreviewLightDark
@Composable
fun EditorPreview_Editing() {
    MinusTheme {
        Editor(
            onSetCategoryLimit = null,
            uiState = BudgetUiState(
                budgetSettings = BudgetSettings(
                    totalBudget = BigDecimal("500.00"),
                    period = BudgetPeriod.DAILY,
                    startDate = LocalDate.now(),
                    currencyCode = "USD"
                ),
                budgetState = BudgetState(
                    remainingToday = BigDecimal("110.00"),
                    totalSpentToday = BigDecimal("12.50"),
                    dailyBudget = BigDecimal("122.50"),
                    daysRemaining = 15,
                    progress = 0.1f,
                    isOverBudget = false,
                    totalBudget = BigDecimal("500.00"),
                    totalSpentInPeriod = BigDecimal("12.50")
                ),
                transactions = emptyList(),
                numpadInput = "250",
                isNumpadValid = true,
                numpadDraftAmount = BigDecimal("250")
            ),
            animState = AnimState.EDITING,
            onFocus = {},
            onOpenHistory = {},
            onOpenSettings = {},
            onCommentClick = {},
            onCommentUpdate = {},
            onDeleteTag = {},
            onRecurrentToggle = {},
            onCreditToggle = {},
            onDismissRecurrentDialog = {},
            onDismissCreditCutoffDialog = {},
            onRecurrentExpenseConfirm = { _, _, _, _ -> },
            onCreditCutoffConfirm = {},
            onFinishBudgetEarly = {},
        )
    }
}

@Preview(uiMode = Configuration.UI_MODE_NIGHT_YES or Configuration.UI_MODE_TYPE_NORMAL)
@Composable
private fun EditorPreview_Editing_WithCredit() {
    MinusTheme {
        Editor(
            onSetCategoryLimit = null,
            uiState = BudgetUiState(
                budgetSettings = BudgetSettings(
                    totalBudget = BigDecimal("500.00"),
                    period = BudgetPeriod.DAILY,
                    startDate = LocalDate.now(),
                    currencyCode = "QAR"
                ),
                budgetState = BudgetState(
                    remainingToday = BigDecimal("110.00"),
                    totalSpentToday = BigDecimal("12.50"),
                    dailyBudget = BigDecimal("122.50"),
                    daysRemaining = 15,
                    progress = 0.1f,
                    isOverBudget = false,
                    totalBudget = BigDecimal("500.00"),
                    totalSpentInPeriod = BigDecimal("12.50")
                ),
                transactions = emptyList(),
                numpadInput = "250",
                isNumpadValid = true,
                numpadDraftAmount = BigDecimal("250"),
                isCreditEnabled = true,
                isRecurrentEnabled = true
            ),
            animState = AnimState.EDITING,
            showCreditQuickToggleFeature = true,
            onFocus = {},
            onOpenHistory = {},
            onOpenSettings = {},
            onCommentClick = {},
            onCommentUpdate = {},
            onDeleteTag = {},
            onRecurrentToggle = {},
            onCreditToggle = {},
            onDismissRecurrentDialog = {},
            onDismissCreditCutoffDialog = {},
            onRecurrentExpenseConfirm = { _, _, _, _ -> },
            onCreditCutoffConfirm = {},
            onFinishBudgetEarly = {},
        )
    }
}
