package com.serranoie.app.minus.presentation.ui.history

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import com.serranoie.app.minus.presentation.ui.history.sections.CollapsingHistoryHeader
import com.serranoie.app.minus.presentation.ui.history.sections.HistoryBudgetHeader
import com.serranoie.app.minus.presentation.ui.history.sections.HistorySearchField
import com.serranoie.app.minus.presentation.ui.history.sections.historySearchResultsSection
import com.serranoie.app.minus.presentation.ui.history.sections.rememberCollapsingHeaderState
import android.content.res.Resources
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.AnimatedVisibilityScope
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.SharedTransitionLayout
import androidx.compose.animation.SharedTransitionScope
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import java.util.Locale
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.serranoie.app.minus.R
import com.serranoie.app.minus.domain.model.BudgetPeriod
import com.serranoie.app.minus.navigation.predictiveDismiss
import com.serranoie.app.minus.navigation.rememberPredictiveDismiss
import com.serranoie.app.minus.domain.model.Transaction
import com.serranoie.app.minus.presentation.ui.history.dialogs.DeleteRecurrentExpenseDialog
import com.serranoie.app.minus.presentation.ui.history.dialogs.TransactionEditDialog
import com.serranoie.app.minus.presentation.ui.history.edit.TransactionEditScreen
import com.serranoie.app.minus.presentation.ui.history.sections.currentPeriodRecurrentSection
import com.serranoie.app.minus.presentation.ui.history.sections.futureRecurrentSection
import com.serranoie.app.minus.presentation.ui.history.sections.HistoryFilterSheet
import com.serranoie.app.minus.presentation.ui.history.sections.pastPeriodToggleSection
import com.serranoie.app.minus.presentation.ui.history.sections.pastTransactionDateSections
import com.serranoie.app.minus.presentation.ui.history.sections.transactionDateSections
import com.serranoie.app.minus.presentation.ui.theme.component.expense.NoTransactionsView
import com.serranoie.app.minus.presentation.ui.tutorial.TutorialBoxState
import com.serranoie.app.minus.presentation.ui.tutorial.markForTutorial
import com.serranoie.app.minus.presentation.util.font.format.currencyFractionDigits
import com.serranoie.app.minus.presentation.util.font.format.symbolOnlyCurrencyFormat
import java.text.NumberFormat
import java.time.LocalDate

private val COLLAPSE_OVERSCROLL = 128.dp
private val SEARCH_COLLAPSE_OVERSCROLL = 320.dp

@OptIn(ExperimentalMaterial3Api::class, ExperimentalSharedTransitionApi::class)
@Composable
fun HistoryScreen(
    modifier: Modifier = Modifier,
    readOnly: Boolean = false,
    onCollapseDragDelta: ((Float) -> Unit)? = null,
    onQueueDeleteWithUndo: (transaction: Transaction, message: String, onUndo: () -> Unit) -> Unit = { _, _, _ -> },
    onCancelPendingDelete: () -> Unit = {},
    onShowInfoSnackbar: (message: String) -> Unit = {},
    tutorialBoxState: TutorialBoxState? = null,
    onTutorialVisibilityChanged: (Boolean) -> Unit = {},
    viewModel: HistoryViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    LaunchedEffect(Unit) {
        viewModel.effects.collect { effect ->
            when (effect) {
                is HistoryUiEffect.ShowSnackbar -> onShowInfoSnackbar(effect.message)
            }
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            viewModel.processIntent(HistoryUiIntent.SetEditingTransaction(null))
            viewModel.processIntent(HistoryUiIntent.SetRecurrentToEdit(null))
        }
    }

    SharedTransitionLayout {
        AnimatedVisibility(visible = true) {
            History(
                uiState = uiState,
                modifier = modifier,
                readOnly = readOnly,
                onCollapseDragDelta = onCollapseDragDelta,
                onQueueDeleteWithUndo = onQueueDeleteWithUndo,
                onCancelPendingDelete = onCancelPendingDelete,
                onShowInfoSnackbar = onShowInfoSnackbar,
                onProcessIntent = viewModel::processIntent,
                tutorialBoxState = tutorialBoxState,
                onTutorialVisibilityChanged = onTutorialVisibilityChanged,
                sharedTransitionScope = this@SharedTransitionLayout,
                animatedVisibilityScope = this,
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalSharedTransitionApi::class)
@Composable
fun History(
    uiState: HistoryUiState,
    modifier: Modifier = Modifier,
    sharedTransitionScope: SharedTransitionScope? = null,
    animatedVisibilityScope: AnimatedVisibilityScope? = null,
    readOnly: Boolean = false,
    disableAnimations: Boolean = false,
    onCollapseDragDelta: ((Float) -> Unit)? = null,
    onQueueDeleteWithUndo: (transaction: Transaction, message: String, onUndo: () -> Unit) -> Unit = { _, _, _ -> },
    onCancelPendingDelete: () -> Unit = {},
    onShowInfoSnackbar: (message: String) -> Unit = {},
    onProcessIntent: (HistoryUiIntent) -> Unit = {},
    tutorialBoxState: TutorialBoxState? = null,
    onTutorialVisibilityChanged: (Boolean) -> Unit = {},
) {
    val resources = LocalResources.current
    val scrollState = rememberLazyListState()
    val currencyCode = uiState.budgetSettings?.currencyCode ?: "USD"
    val currencyFormat = remember(currencyCode) {
        symbolOnlyCurrencyFormat(currencyCode, minimumFractionDigits = currencyFractionDigits(currencyCode))
    }

    val activeEditingTransaction = uiState.editingTransaction ?: uiState.recurrentToEdit

    if (sharedTransitionScope != null) {
        AnimatedContent(
            targetState = activeEditingTransaction,
            transitionSpec = {
                fadeIn(animationSpec = tween(200)) togetherWith fadeOut(animationSpec = tween(200))
            },
            label = "TransactionEditTransition",
        ) { targetEditingTransaction ->
            if (targetEditingTransaction == null) {
                HistoryListContent(
                    uiState = uiState,
                    modifier = modifier,
                    sharedTransitionScope = sharedTransitionScope,
                    animatedVisibilityScope = this@AnimatedContent,
                    scrollState = scrollState,
                    currencyCode = currencyCode,
                    currencyFormat = currencyFormat,
                    resources = resources,
                    readOnly = readOnly,
                    disableAnimations = disableAnimations,
                    onCollapseDragDelta = onCollapseDragDelta,
                    onQueueDeleteWithUndo = onQueueDeleteWithUndo,
                    onCancelPendingDelete = onCancelPendingDelete,
                    onShowInfoSnackbar = onShowInfoSnackbar,
                    onProcessIntent = onProcessIntent,
                    tutorialBoxState = tutorialBoxState,
                    onTutorialVisibilityChanged = onTutorialVisibilityChanged,
                )
            } else {
                val editorDismiss = rememberPredictiveDismiss(
                    enabled = uiState.editingTransaction != null ||
                        uiState.recurrentToEdit != null,
                ) {
                    if (uiState.editingTransaction != null) {
                        onProcessIntent(HistoryUiIntent.SetEditingTransaction(null))
                    } else {
                        onProcessIntent(HistoryUiIntent.SetRecurrentToEdit(null))
                    }
                }

                Surface(
                    modifier = Modifier
                        .predictiveDismiss(editorDismiss)
                        .fillMaxSize()
                        .then(
                            with(sharedTransitionScope) {
                                Modifier.sharedBounds(
                                    rememberSharedContentState(key = "container_${targetEditingTransaction.id}"),
                                    animatedVisibilityScope = this@AnimatedContent,
                                    resizeMode = SharedTransitionScope.ResizeMode.RemeasureToBounds,
                                )
                            }
                        ),
                    color = MaterialTheme.colorScheme.surface,
                ) {
                    TransactionEditScreen(
                        transaction = targetEditingTransaction,
                        budgetStartDate = uiState.budgetSettings?.startDate ?: LocalDate.now().minusDays(30),
                        budgetEndDate = uiState.budgetSettings?.getPeriodEndDate() ?: LocalDate.now(),
                        currencyCode = currencyCode,
                        tags = uiState.tags,
                        isCreditQuickToggleEnabled = uiState.isCreditQuickToggleEnabled,
                        isExtraNoteEnabled = uiState.isExtraNoteEnabled,
                        creditCardCutoffDay = uiState.budgetSettings?.creditCardCutoffDay,
                        onUpdateCreditCutoffDay = { day -> onProcessIntent(HistoryUiIntent.UpdateCreditCutoffDay(day)) },
                        sharedTransitionScope = sharedTransitionScope,
                        animatedVisibilityScope = this@AnimatedContent,
                        onCancel = {
                            if (uiState.editingTransaction != null) {
                                onProcessIntent(HistoryUiIntent.SetEditingTransaction(null))
                            } else if (uiState.recurrentToEdit != null) {
                                onProcessIntent(HistoryUiIntent.SetRecurrentToEdit(null))
                            }
                        },
                        onSave = { newAmount, newComment, newNote, newDateTime, newIsRecurrent, newFrequency, newEndDate, newSubscriptionDay, newIsCredit ->
                            val updatedTransaction = targetEditingTransaction.copy(
                                id = targetEditingTransaction.sourceTransactionId ?: targetEditingTransaction.id,
                                amount = newAmount,
                                comment = newComment,
                                note = newNote,
                                date = newDateTime,
                                isRecurrent = newIsRecurrent,
                                recurrentFrequency = newFrequency,
                                recurrentEndDate = newEndDate?.atStartOfDay(),
                                subscriptionDay = newSubscriptionDay,
                                isCredit = newIsCredit,
                                sourceTransactionId = null,
                            )
                            onProcessIntent(HistoryUiIntent.SaveEditedTransaction(updatedTransaction))
                            onShowInfoSnackbar(
                                resources.getString(
                                    R.string.expense_modified_format,
                                    updatedTransaction.comment.ifEmpty { resources.getString(R.string.generic_expense) }
                                )
                            )
                            if (uiState.editingTransaction != null) {
                                onProcessIntent(HistoryUiIntent.SetEditingTransaction(null))
                            } else if (uiState.recurrentToEdit != null) {
                                onProcessIntent(HistoryUiIntent.SetRecurrentToEdit(null))
                            }
                        },
                    )
                }
            }
        }
    } else {
        HistoryListContent(
            uiState = uiState,
            modifier = modifier,
            sharedTransitionScope = null,
            animatedVisibilityScope = animatedVisibilityScope,
            scrollState = scrollState,
            currencyCode = currencyCode,
            currencyFormat = currencyFormat,
            resources = resources,
            readOnly = readOnly,
            disableAnimations = disableAnimations,
            onCollapseDragDelta = onCollapseDragDelta,
            onQueueDeleteWithUndo = onQueueDeleteWithUndo,
            onCancelPendingDelete = onCancelPendingDelete,
            onShowInfoSnackbar = onShowInfoSnackbar,
            onProcessIntent = onProcessIntent,
            tutorialBoxState = tutorialBoxState,
            onTutorialVisibilityChanged = onTutorialVisibilityChanged,
        )

        TransactionEditDialog(
            transaction = uiState.editingTransaction,
            budgetStartDate = uiState.budgetSettings?.startDate ?: LocalDate.now().minusDays(30),
            budgetEndDate = uiState.budgetSettings?.getPeriodEndDate() ?: LocalDate.now(),
            currencyCode = currencyCode,
            tags = uiState.tags,
            isCreditQuickToggleEnabled = uiState.isCreditQuickToggleEnabled,
            isExtraNoteEnabled = uiState.isExtraNoteEnabled,
            creditCardCutoffDay = uiState.budgetSettings?.creditCardCutoffDay,
            onUpdateCreditCutoffDay = { day -> onProcessIntent(HistoryUiIntent.UpdateCreditCutoffDay(day)) },
            onCancel = { onProcessIntent(HistoryUiIntent.SetEditingTransaction(null)) },
            onSave = { expense ->
                onProcessIntent(HistoryUiIntent.SaveEditedTransaction(expense))
                onShowInfoSnackbar(
                    resources.getString(
                        R.string.expense_modified_format,
                        expense.comment.ifEmpty { resources.getString(R.string.generic_expense) }
                    )
                )
                onProcessIntent(HistoryUiIntent.SetEditingTransaction(null))
            },
        )

        TransactionEditDialog(
            transaction = uiState.recurrentToEdit,
            budgetStartDate = uiState.budgetSettings?.startDate ?: LocalDate.now().minusDays(30),
            budgetEndDate = uiState.budgetSettings?.getPeriodEndDate() ?: LocalDate.now(),
            currencyCode = currencyCode,
            tags = uiState.tags,
            isExtraNoteEnabled = uiState.isExtraNoteEnabled,
            onCancel = { onProcessIntent(HistoryUiIntent.SetRecurrentToEdit(null)) },
            onSave = { expense ->
                onProcessIntent(HistoryUiIntent.SaveEditedTransaction(expense))
                onProcessIntent(HistoryUiIntent.SetRecurrentToEdit(null))
            },
        )
    }

    DeleteRecurrentExpenseDialog(
        transaction = uiState.recurrentToDelete.takeIf { uiState.showDeleteRecurrentDialog },
        onDismiss = { onProcessIntent(HistoryUiIntent.DismissDeleteRecurrentDialog) },
        onConfirm = { expense ->
            onProcessIntent(HistoryUiIntent.ConfirmDeleteRecurrent(expense))
        },
    )
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalSharedTransitionApi::class)
@Composable
private fun HistoryListContent(
    uiState: HistoryUiState,
    modifier: Modifier = Modifier,
    sharedTransitionScope: SharedTransitionScope?,
    animatedVisibilityScope: AnimatedVisibilityScope?,
    scrollState: LazyListState,
    currencyCode: String,
    currencyFormat: NumberFormat,
    resources: Resources,
    readOnly: Boolean,
    disableAnimations: Boolean,
    onCollapseDragDelta: ((Float) -> Unit)?,
    onQueueDeleteWithUndo: (transaction: Transaction, message: String, onUndo: () -> Unit) -> Unit,
    onCancelPendingDelete: () -> Unit,
    onShowInfoSnackbar: (message: String) -> Unit,
    onProcessIntent: (HistoryUiIntent) -> Unit,
    tutorialBoxState: TutorialBoxState?,
    onTutorialVisibilityChanged: (Boolean) -> Unit,
) {
    val showTutorial = tutorialBoxState != null && uiState.showTutorial && !readOnly
    val reportVisibility = rememberUpdatedState(onTutorialVisibilityChanged)
    LaunchedEffect(showTutorial) { reportVisibility.value(showTutorial) }
    DisposableEffect(Unit) { onDispose { reportVisibility.value(false) } }

    var searchText by rememberSaveable { mutableStateOf(uiState.searchQuery) }
    LaunchedEffect(Unit) {
        if (searchText.isNotEmpty()) onProcessIntent(HistoryUiIntent.SetSearchQuery(searchText))
    }
    val currentOnProcessIntent = rememberUpdatedState(onProcessIntent)
    DisposableEffect(Unit) {
        onDispose { currentOnProcessIntent.value(HistoryUiIntent.ClearSearch) }
    }

    var showFilterSheet by rememberSaveable { mutableStateOf(false) }

    val searchHighlight = remember(uiState.searchQuery) {
        uiState.searchQuery.takeIf { it.isNotBlank() }?.let { historySearchHighlight(it, Locale.getDefault()) }
    }

    val currentOnCollapseDragDelta = rememberUpdatedState(onCollapseDragDelta)
    val density = LocalDensity.current
    val threshold = rememberUpdatedState(
        with(density) { (if (searchText.isEmpty()) COLLAPSE_OVERSCROLL else SEARCH_COLLAPSE_OVERSCROLL).toPx() },
    )
    val invertList = uiState.invertList
    val currentInvertList = rememberUpdatedState(invertList)
    val nestedScrollConnection = remember(scrollState) {
        var accumulatedCollapseDelta = 0f
        object : NestedScrollConnection {
            override fun onPostScroll(
                consumed: Offset,
                available: Offset,
                source: NestedScrollSource,
            ): Offset {
                val collapseDelta = currentOnCollapseDragDelta.value
                val isInverted = currentInvertList.value
                val canScrollTowardBottom =
                    if (isInverted) scrollState.canScrollBackward else scrollState.canScrollForward
                val isOverscrolling = if (isInverted) available.y > 0f else available.y < 0f
                val isDraggingOpposite = if (isInverted) available.y < 0f else available.y > 0f

                if (collapseDelta != null &&
                    source == NestedScrollSource.UserInput &&
                    isOverscrolling &&
                    !canScrollTowardBottom
                ) {
                    accumulatedCollapseDelta += available.y
                    val hasExceededThreshold = if (isInverted) {
                        accumulatedCollapseDelta > threshold.value
                    } else {
                        accumulatedCollapseDelta < -threshold.value
                    }
                    if (hasExceededThreshold) {
                        collapseDelta(available.y)
                        return available
                    }
                    return available
                } else if (isDraggingOpposite || canScrollTowardBottom) {
                    accumulatedCollapseDelta = 0f
                }
                return Offset.Zero
            }
        }
    }

    val showSearch = uiState.transactions.isNotEmpty() && !showTutorial
    val headerState = rememberCollapsingHeaderState(invertList)

    Box(modifier = modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .padding(horizontal = 16.dp),
        ) {
            val isOpenPeriod = uiState.budgetSettings?.period == BudgetPeriod.OPEN
            CollapsingHistoryHeader(state = headerState) { collapse ->
                HistoryBudgetHeader(
                    budgetState = uiState.budgetState,
                    budgetSettings = uiState.budgetSettings,
                    currencyCode = currencyCode,
                    creditOwed = uiState.creditOwed,
                    hintModifier = tutorialBoxState.hintAt(0),
                    transactions = uiState.transactions,
                    collapse = collapse,
                )
            }

            if (showSearch) {
                HistorySearchField(
                    query = searchText,
                    onQueryChange = {
                        searchText = it
                        onProcessIntent(HistoryUiIntent.SetSearchQuery(it))
                    },
                    filterActive = uiState.searchFilter.isActive,
                    onFilterClick = { showFilterSheet = true },
                    onClear = {
                        searchText = ""
                        onProcessIntent(HistoryUiIntent.ClearSearch)
                    },
                    modifier = Modifier.padding(top = 12.dp, bottom = 4.dp),
                )
            }

            LazyColumn(
                state = scrollState,
                reverseLayout = invertList,
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .nestedScroll(headerState.connection)
                    .nestedScroll(nestedScrollConnection)
                    .then(if (!disableAnimations) Modifier.animateContentSize() else Modifier),
            ) {
                val searchSection = {
                    if (showSearch) {
                        historySearchResultsSection(
                            appliedQuery = uiState.searchQuery,
                            resultCount = uiState.searchResultCount,
                            resultTotal = currencyFormat.format(uiState.searchResultTotal),
                            filterActive = uiState.searchFilter.isActive,
                            pending = uiState.isSearchPending,
                        )
                }
                }

                val upcomingSection = {
                    currentPeriodRecurrentSection(
                        reversed = invertList,
                        upcomingRecurrentInPeriod = uiState.upcomingRecurrentInPeriod,
                        isOpenEnded = uiState.budgetSettings?.viewPeriod() == BudgetPeriod.OPEN,
                        showUpcomingRecurrentInPeriod = uiState.showUpcomingRecurrentInPeriod,
                        expandedTransactionId = uiState.expandedTransactionId,
                        onToggleShowUpcomingRecurrentInPeriod = {
                            onProcessIntent(
                                HistoryUiIntent.ToggleUpcomingRecurrentInPeriod(!uiState.showUpcomingRecurrentInPeriod)
                            )
                        },
                        currencyCode = currencyCode,
                        currencyFormat = currencyFormat,
                        onDelete = { expense ->
                            if (expense.isRecurrent) {
                                onProcessIntent(HistoryUiIntent.SetRecurrentToDelete(expense))
                            } else {
                                onQueueDeleteWithUndo(
                                    expense,
                                    resources.getString(
                                        R.string.expense_deleted_format,
                                        expense.comment.ifEmpty { resources.getString(R.string.generic_expense) }
                                    ),
                                ) { onCancelPendingDelete() }
                                onProcessIntent(HistoryUiIntent.DeleteTransaction(expense))
                            }
                        },
                        onEdit = { expense -> onProcessIntent(HistoryUiIntent.SetEditingTransaction(expense)) },
                        onMarkAsPaid = { expense ->
                            onProcessIntent(HistoryUiIntent.MarkTransactionAsPaid(expense))
                            onShowInfoSnackbar(resources.getString(R.string.mark_as_paid_success))
                        },
                        onClick = { expense ->
                            onProcessIntent(
                                HistoryUiIntent.ToggleExpandedTransaction(
                                    expense.id
                                )
                            )
                        },
                        sharedTransitionScope = sharedTransitionScope,
                        animatedVisibilityScope = animatedVisibilityScope,
                        creditCardCutoffDay = uiState.budgetSettings?.creditCardCutoffDay,
                        hintModifier = tutorialBoxState.hintAt(1),
                    )
                }

                val currentSection = {
                    transactionDateSections(
                        reversed = invertList,
                        groupedTransactions = if (uiState.isSearchPending) emptyMap() else uiState.groupedCurrentTransactions,
                        expandedDates = uiState.expandedDates,
                        expandedTransactionId = uiState.expandedTransactionId,
                        deletingTransactionIds = uiState.pendingRemovedTransactions.keys,
                        currencyCode = currencyCode,
                        currencyFormat = currencyFormat,
                        readOnly = readOnly,
                        disableAnimations = disableAnimations,
                        keyPrefix = "date",
                        firstItemHintModifier = tutorialBoxState.hintAt(2),
                        onToggleDate = { date -> onProcessIntent(HistoryUiIntent.ToggleExpandedDate(date)) },
                        onDelete = { expense ->
                            onQueueDeleteWithUndo(
                                expense,
                                resources.getString(
                                    R.string.expense_deleted_format,
                                    expense.comment.ifEmpty { resources.getString(R.string.generic_expense) }
                                ),
                            ) {
                                onCancelPendingDelete()
                            }
                            onProcessIntent(HistoryUiIntent.DeleteTransaction(expense))
                        },
                        onEdit = { expense -> onProcessIntent(HistoryUiIntent.SetEditingTransaction(expense)) },
                        onMarkAsPaid = { expense ->
                            onProcessIntent(HistoryUiIntent.MarkTransactionAsPaid(expense))
                            onShowInfoSnackbar(resources.getString(R.string.mark_as_paid_success))
                        },
                        onClick = { expense ->
                            onProcessIntent(
                                HistoryUiIntent.ToggleExpandedTransaction(
                                    expense.id
                                )
                            )
                        },
                        sharedTransitionScope = sharedTransitionScope,
                        animatedVisibilityScope = animatedVisibilityScope,
                        creditCardCutoffDay = uiState.budgetSettings?.creditCardCutoffDay,
                        revealKey = when {
                            uiState.searchQuery.isNotBlank() || uiState.searchFilter.isActive ->
                                uiState.searchQuery to uiState.searchFilter
                            uiState.listRevealKey > 0 -> uiState.listRevealKey
                            else -> null
                        },
                        searchHighlight = searchHighlight,
                    )
                }

                val futureSection = {
                    futureRecurrentSection(
                        reversed = invertList,
                        futureRecurrentOutOfPeriod = uiState.futureRecurrentOutOfPeriod,
                        isOpenEnded = uiState.budgetSettings?.viewPeriod() == BudgetPeriod.OPEN,
                        showOutOfPeriodSubscriptions = uiState.showOutOfPeriodSubscriptions,
                        expandedTransactionId = uiState.expandedTransactionId,
                        onToggleShowOutOfPeriodSubscriptions = {
                            onProcessIntent(
                                HistoryUiIntent.ToggleOutOfPeriodSubscriptions(!uiState.showOutOfPeriodSubscriptions)
                            )
                        },
                        currencyFormat = currencyFormat,
                        onDelete = { expense -> onProcessIntent(HistoryUiIntent.SetRecurrentToDelete(expense)) },
                        onEdit = { expense -> onProcessIntent(HistoryUiIntent.SetRecurrentToEdit(expense)) },
                        onMarkAsPaid = { expense ->
                            onProcessIntent(HistoryUiIntent.MarkTransactionAsPaid(expense))
                            onShowInfoSnackbar(resources.getString(R.string.mark_as_paid_success))
                        },
                        onClick = { expense ->
                            onProcessIntent(
                                HistoryUiIntent.ToggleExpandedTransaction(
                                    expense.id
                                )
                            )
                        },
                        sharedTransitionScope = sharedTransitionScope,
                        animatedVisibilityScope = animatedVisibilityScope,
                        creditCardCutoffDay = uiState.budgetSettings?.creditCardCutoffDay,
                    )
                }

                val pastSection = {
                    if (uiState.showPastTransactionsSetting || isOpenPeriod) {
                        if (!isOpenPeriod) {
                            pastPeriodToggleSection(
                                groupedPastTransactions = uiState.groupedPastTransactions,
                                showPastPeriod = uiState.showPastPeriod,
                                onToggleShowPastPeriod = {
                                    onProcessIntent(HistoryUiIntent.TogglePastPeriod(!uiState.showPastPeriod))
                                },
                                hintModifier = tutorialBoxState.hintAt(3),
                            )
                        }

                        pastTransactionDateSections(
                            reversed = invertList,
                            showPastPeriod = isOpenPeriod || uiState.showPastPeriod,
                            groupedPastTransactions = uiState.groupedPastTransactions,
                            monthTotals = uiState.pastMonthTotals,
                            expandedDates = uiState.expandedDates,
                            expandedTransactionId = uiState.expandedTransactionId,
                            deletingTransactionIds = uiState.pendingRemovedTransactions.keys,
                            currencyCode = currencyCode,
                            currencyFormat = currencyFormat,
                            readOnly = readOnly,
                            onToggleDate = { date -> onProcessIntent(HistoryUiIntent.ToggleExpandedDate(date)) },
                            onDelete = { expense ->
                                onQueueDeleteWithUndo(
                                    expense,
                                    resources.getString(
                                        R.string.expense_deleted_format,
                                        expense.comment.ifEmpty { resources.getString(R.string.generic_expense) }
                                    ),
                                ) {
                                    onCancelPendingDelete()
                                }
                                onProcessIntent(HistoryUiIntent.DeleteTransaction(expense))
                            },
                            onEdit = { expense ->
                                onProcessIntent(
                                    HistoryUiIntent.SetEditingTransaction(
                                        expense
                                    )
                                )
                            },
                            onMarkAsPaid = { expense ->
                                onProcessIntent(HistoryUiIntent.MarkTransactionAsPaid(expense))
                                onShowInfoSnackbar(resources.getString(R.string.mark_as_paid_success))
                            },
                            onClick = { expense ->
                                onProcessIntent(
                                    HistoryUiIntent.ToggleExpandedTransaction(
                                        expense.id
                                    )
                                )
                            },
                            sharedTransitionScope = sharedTransitionScope,
                            animatedVisibilityScope = animatedVisibilityScope,
                            creditCardCutoffDay = uiState.budgetSettings?.creditCardCutoffDay,
                        )
                }
                }

                val bottomSpacer = {
                    item("spacer-bottom") {
                        Spacer(modifier = Modifier.height(32.dp))
                    }
                }

                if (invertList) {
                    bottomSpacer()
                    futureSection()
                    upcomingSection()
                    currentSection()
                    pastSection()
                    searchSection()
                } else {
                    searchSection()
                    upcomingSection()
                    currentSection()
                    futureSection()
                    pastSection()
                    bottomSpacer()
                }
            }
        }

        if (showFilterSheet) {
            HistoryFilterSheet(
                filter = uiState.searchFilter,
                categories = uiState.searchFilterCategories,
                onFilterChange = { onProcessIntent(HistoryUiIntent.SetSearchFilter(it)) },
                onDismiss = {
                    showFilterSheet = false
                    val (filterText, rest) = uiState.searchFilter.toQueryText(
                        uiState.searchFilterCategories.associate { it.id to it.name },
                        Locale.getDefault(),
                    )
                    if (filterText.isNotEmpty()) {
                        searchText = listOf(searchText.trim(), filterText).filter { it.isNotEmpty() }.joinToString(" ")
                        onProcessIntent(HistoryUiIntent.SetSearchFilter(rest))
                        onProcessIntent(HistoryUiIntent.SetSearchQuery(searchText))
                    }
                },
            )
        }

        if (uiState.transactions.isEmpty()) {
            NoTransactionsView(
                modifier = Modifier
                    .align(Alignment.Center)
                    .padding(32.dp),
            )
        }
    }
}

private fun TutorialBoxState?.hintAt(index: Int): Modifier =
    this?.let { Modifier.markForTutorial(it, index) } ?: Modifier

