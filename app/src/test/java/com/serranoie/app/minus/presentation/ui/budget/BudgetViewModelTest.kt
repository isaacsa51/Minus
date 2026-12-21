package com.serranoie.app.minus.presentation.ui.budget

import android.content.Context
import app.cash.turbine.ReceiveTurbine
import app.cash.turbine.test
import com.google.common.truth.Truth.assertThat
import com.serranoie.app.minus.R
import com.serranoie.app.minus.data.repository.BudgetRepository
import com.serranoie.app.minus.data.repository.SettingsRepository
import com.serranoie.app.minus.domain.model.BudgetPeriod
import com.serranoie.app.minus.domain.model.BudgetSettings
import com.serranoie.app.minus.domain.model.PaidRecurrentOccurrence
import com.serranoie.app.minus.domain.model.RemainingBudgetStrategy
import com.serranoie.app.minus.domain.model.SavingsPocket
import com.serranoie.app.minus.domain.model.Transaction
import com.serranoie.app.minus.domain.model.UserSettings
import com.serranoie.app.minus.domain.time.MidnightTransitionManager
import com.serranoie.app.minus.domain.usecase.ClearEarlyFinishStateUseCase
import com.serranoie.app.minus.domain.usecase.FinishBudgetEarlyUseCase
import com.serranoie.app.minus.domain.usecase.GetCurrentPeriodIdUseCase
import com.serranoie.app.minus.domain.usecase.MarkOnboardingCompletedUseCase
import com.serranoie.app.minus.domain.usecase.ObserveCurrentPeriodBoundaryUseCase
import com.serranoie.app.minus.domain.usecase.ObserveCurrentPeriodRolloverUseCase
import com.serranoie.app.minus.domain.usecase.PersistBudgetSettingsUseCase
import com.serranoie.app.minus.domain.usecase.UpdatePeriodEndNotificationTimeUseCase
import com.serranoie.app.minus.presentation.notification.NotificationHelper
import com.serranoie.app.minus.presentation.notification.NotificationScheduler
import com.serranoie.app.minus.presentation.ui.budget.mvi.BudgetUiEffect
import com.serranoie.app.minus.presentation.ui.budget.mvi.intent.BudgetEditorIntent
import com.serranoie.app.minus.presentation.ui.budget.mvi.intent.BudgetNumpadIntent
import com.serranoie.app.minus.presentation.ui.budget.mvi.intent.BudgetSystemIntent
import com.serranoie.app.minus.presentation.ui.budget.mvi.intent.BudgetTransactionIntent
import com.serranoie.app.minus.presentation.ui.editor.AnimState
import com.serranoie.app.minus.presentation.util.ErrorLogRecorder
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Before
import org.junit.Test
import java.io.IOException
import java.math.BigDecimal
import java.time.LocalDate
import java.time.LocalDateTime

@OptIn(ExperimentalCoroutinesApi::class)
class BudgetViewModelTest {

    private val context: Context = mockk(relaxed = true)
    private val budgetRepository: BudgetRepository = mockk(relaxed = true)
    private val settingsRepository: SettingsRepository = mockk(relaxed = true)
    private val notificationHelper: NotificationHelper = mockk(relaxed = true)
    private val notificationScheduler: NotificationScheduler = mockk(relaxed = true)
    private val transactionHandler: BudgetTransactionHandler = mockk(relaxed = true)
    private val budgetStateCalculator: BudgetStateCalculator = mockk(relaxed = true)
    private val budgetWidgetUpdater: BudgetWidgetUpdater = mockk(relaxed = true)
    private val budgetExpressionEvaluator: BudgetExpressionEvaluator = BudgetExpressionEvaluator()
    private val observeCurrentPeriodBoundaryUseCase: ObserveCurrentPeriodBoundaryUseCase =
        mockk(relaxed = true)
    private val observeCurrentPeriodRolloverUseCase: ObserveCurrentPeriodRolloverUseCase =
        mockk(relaxed = true)
    private val getCurrentPeriodIdUseCase: GetCurrentPeriodIdUseCase = mockk(relaxed = true)
    private val persistBudgetSettingsUseCase: PersistBudgetSettingsUseCase = mockk(relaxed = true)
    private val updatePeriodEndNotificationTimeUseCase: UpdatePeriodEndNotificationTimeUseCase =
        mockk(relaxed = true)
    private val finishBudgetEarlyUseCase: FinishBudgetEarlyUseCase = mockk(relaxed = true)
    private val clearEarlyFinishStateUseCase: ClearEarlyFinishStateUseCase = mockk(relaxed = true)
    private val markOnboardingCompletedUseCase: MarkOnboardingCompletedUseCase =
        mockk(relaxed = true)
    private val midnightTransitionManager: MidnightTransitionManager = mockk(relaxed = true)
    private val errorLogRecorder: ErrorLogRecorder = mockk(relaxed = true)

    private val settingsFlow = MutableStateFlow<BudgetSettings?>(null)
    private val transactionsFlow = MutableStateFlow<List<Transaction>>(emptyList())
    private val boundaryFlow = MutableStateFlow(0L to 0L)
    private val rolloverFlow = MutableStateFlow(BigDecimal.ZERO to false)
    private val categoriesFlow = MutableStateFlow<List<com.serranoie.app.minus.domain.model.Category>>(emptyList())
    private val queuedTransactionsFlow = MutableStateFlow<List<Transaction>>(emptyList())
    private val paidOccurrencesFlow = MutableStateFlow<Set<PaidRecurrentOccurrence>>(emptySet())
    private val pendingRolloverFlow =
        MutableStateFlow(BigDecimal.ZERO to null as RemainingBudgetStrategy?)
    private val pocketsFlow = MutableStateFlow<List<SavingsPocket>>(emptyList())

    @Before
    fun setUp() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
        every { budgetRepository.getBudgetSettings() } returns settingsFlow
        every { budgetRepository.getTransactions() } returns transactionsFlow
        coEvery { budgetRepository.addPocketDeposit(any()) } returns true
        every { budgetRepository.getQueuedTransactions() } returns queuedTransactionsFlow
        every { budgetRepository.getActiveCategories() } returns categoriesFlow
        every { budgetRepository.getPaidRecurrentOccurrences() } returns paidOccurrencesFlow
        every { observeCurrentPeriodBoundaryUseCase() } returns boundaryFlow
        every { observeCurrentPeriodRolloverUseCase() } returns rolloverFlow
        every { midnightTransitionManager.pendingRollover } returns pendingRolloverFlow
        every { budgetRepository.getSavingsPockets() } returns pocketsFlow
        every { settingsRepository.observeSettings() } returns MutableStateFlow(UserSettings.DEFAULT)
        every { context.getString(R.string.expense_queued_for_next_period) } returns "Gasto en cola para el proximo periodo"
        every { context.getString(R.string.history_snackbar_delete_transaction_failed) } returns "Could not delete transaction"
        every { context.getString(R.string.history_snackbar_restore_transaction_failed) } returns "Could not restore transaction"
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private fun newViewModel() = BudgetViewModel(
        context = context,
        budgetRepository = budgetRepository,
        settingsRepository = settingsRepository,
        notificationHelper = notificationHelper,
        notificationScheduler = notificationScheduler,
        transactionHandler = transactionHandler,
        budgetStateCalculator = budgetStateCalculator,
        budgetWidgetUpdater = budgetWidgetUpdater,
        budgetExpressionEvaluator = budgetExpressionEvaluator,
        observeCurrentPeriodBoundaryUseCase = observeCurrentPeriodBoundaryUseCase,
        observeCurrentPeriodRolloverUseCase = observeCurrentPeriodRolloverUseCase,
        getCurrentPeriodIdUseCase = getCurrentPeriodIdUseCase,
        persistBudgetSettingsUseCase = persistBudgetSettingsUseCase,
        updatePeriodEndNotificationTimeUseCase = updatePeriodEndNotificationTimeUseCase,
        finishBudgetEarlyUseCase = finishBudgetEarlyUseCase,
        clearEarlyFinishStateUseCase = clearEarlyFinishStateUseCase,
        markOnboardingCompletedUseCase = markOnboardingCompletedUseCase,
        midnightTransitionManager = midnightTransitionManager,
        errorLogRecorder = errorLogRecorder,
    )

    private fun sampleSettings() = BudgetSettings(
        totalBudget = BigDecimal("1000.00"),
        period = BudgetPeriod.MONTHLY,
        startDate = LocalDate.of(2026, 1, 1),
        endDate = LocalDate.of(2026, 1, 30),
        currencyCode = "USD",
        daysInPeriod = 30,
    )

    private fun sampleTransaction() = Transaction(
        id = 1L,
        amount = BigDecimal("12.34"),
        comment = "Coffee",
        date = LocalDateTime.of(2026, 1, 1, 9, 0),
    )

    private suspend fun <T> ReceiveTurbine<T>.awaitCondition(predicate: (T) -> Boolean): T {
        while (true) {
            val item = awaitItem()
            if (predicate(item)) return item
        }
    }

    @Test
    fun `when_viewmodel_is_created_then_ui_state_has_default_values`() = runTest {
        val viewModel = newViewModel()

        viewModel.uiState.test {
            val state = awaitCondition { it.numpadInput == "" }
            assertThat(state.isCalculation).isFalse()
            assertThat(state.isFirstLaunch).isTrue()
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun when_mark_first_launch_complete_is_called_then_is_first_launch_becomes_false_and_use_case_is_invoked() =
        runTest {
            coEvery { markOnboardingCompletedUseCase() } returns Unit
            val viewModel = newViewModel()
            
            viewModel.uiState.test {
                awaitCondition { it.isFirstLaunch }
                viewModel.markFirstLaunchComplete()
                coVerify { markOnboardingCompletedUseCase() }
                
                settingsFlow.value = sampleSettings()
                awaitCondition { !it.isFirstLaunch }
                cancelAndIgnoreRemainingEvents()
            }
        }

    @Test
    fun receipt_scanned_prefills_numpad_amount_and_merchant_note() = runTest {
        val viewModel = newViewModel()

        viewModel.uiState.test {
            awaitCondition { it.numpadInput == "" }
            viewModel.processIntent(BudgetEditorIntent.ReceiptScanned(amount = "39.50", merchant = "OXXO"))
            val state = awaitCondition { it.numpadInput == "39.50" && it.currentNote == "OXXO" }
            assertThat(state.animState).isEqualTo(AnimState.EDITING)
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun receipt_scanned_without_merchant_keeps_existing_note() = runTest {
        val viewModel = newViewModel()

        viewModel.uiState.test {
            awaitCondition { it.numpadInput == "" }
            viewModel.processIntent(BudgetEditorIntent.NoteUpdated("lunch"))
            viewModel.processIntent(BudgetEditorIntent.ReceiptScanned(amount = "12.00", merchant = null))
            val state = awaitCondition { it.numpadInput == "12.00" }
            assertThat(state.currentNote).isEqualTo("lunch")
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun applying_a_scanned_receipt_drops_the_merchant_note_when_extra_note_is_off() = runTest {
        coEvery {
            transactionHandler.applyTransaction(any(), any(), any(), any(), any(), any(), any(), any())
        } returns ApplyTransactionResult.Added(normalizedInput = "39.50", transactionId = 1L)
        val viewModel = newViewModel()

        viewModel.uiState.test {
            awaitCondition { it.numpadInput == "" }
            viewModel.processIntent(BudgetEditorIntent.ReceiptScanned(amount = "39.50", merchant = "OXXO"))
            awaitCondition { it.numpadInput == "39.50" && it.currentNote == "OXXO" }
            viewModel.processIntent(BudgetNumpadIntent.ApplyTapped)
            awaitCondition { it.numpadInput == "" }
            cancelAndIgnoreRemainingEvents()
        }
        coVerify {
            transactionHandler.applyTransaction(
                input = "39.50",
                isCalculation = any(),
                isRecurrentEnabled = any(),
                isCreditEnabled = any(),
                comment = any(),
                note = "",
                budgetSettings = any(),
                resolveActivePeriodId = any(),
            )
        }
    }

    @Test
    fun applying_a_scanned_receipt_keeps_the_merchant_note_when_extra_note_is_on() = runTest {
        every { settingsRepository.observeSettings() } returns
            MutableStateFlow(UserSettings.DEFAULT.copy(extraNoteEnabled = true))
        coEvery {
            transactionHandler.applyTransaction(any(), any(), any(), any(), any(), any(), any(), any())
        } returns ApplyTransactionResult.Added(normalizedInput = "39.50", transactionId = 1L)
        val viewModel = newViewModel()

        viewModel.uiState.test {
            awaitCondition { it.numpadInput == "" }
            viewModel.processIntent(BudgetEditorIntent.ReceiptScanned(amount = "39.50", merchant = "OXXO"))
            awaitCondition { it.numpadInput == "39.50" && it.currentNote == "OXXO" }
            viewModel.processIntent(BudgetNumpadIntent.ApplyTapped)
            awaitCondition { it.numpadInput == "" }
            cancelAndIgnoreRemainingEvents()
        }
        coVerify {
            transactionHandler.applyTransaction(
                input = "39.50",
                isCalculation = any(),
                isRecurrentEnabled = any(),
                isCreditEnabled = any(),
                comment = any(),
                note = "OXXO",
                budgetSettings = any(),
                resolveActivePeriodId = any(),
            )
        }
    }

    @Test
    fun entry_date_time_freezes_when_typing_starts_and_clears_after_saving() = runTest {
        coEvery {
            transactionHandler.applyTransaction(any(), any(), any(), any(), any(), any(), any(), any(), any())
        } returns ApplyTransactionResult.Added(normalizedInput = "50", transactionId = 1L)
        val viewModel = newViewModel()

        viewModel.uiState.test {
            val idle = awaitCondition { it.numpadInput == "" }
            assertThat(idle.entryDateTime).isNull()
            viewModel.processIntent(BudgetNumpadIntent.NumberTapped("5"))
            val opened = awaitCondition { it.numpadInput == "5" }
            assertThat(opened.entryDateTime).isNotNull()
            viewModel.processIntent(BudgetNumpadIntent.NumberTapped("0"))
            val typing = awaitCondition { it.numpadInput == "50" }
            assertThat(typing.entryDateTime).isEqualTo(opened.entryDateTime)
            viewModel.processIntent(BudgetNumpadIntent.ApplyTapped)
            val saved = awaitCondition { it.numpadInput == "" }
            assertThat(saved.entryDateTime).isNull()
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun applying_with_the_entry_date_time_setting_on_saves_the_picked_date_time() = runTest {
        every { settingsRepository.observeSettings() } returns
            MutableStateFlow(UserSettings.DEFAULT.copy(entryDateTimePickerEnabled = true))
        coEvery {
            transactionHandler.applyTransaction(any(), any(), any(), any(), any(), any(), any(), any(), any())
        } returns ApplyTransactionResult.Added(normalizedInput = "5", transactionId = 1L)
        val picked = LocalDateTime.of(2026, 1, 10, 13, 0)
        val viewModel = newViewModel()

        viewModel.uiState.test {
            awaitCondition { it.numpadInput == "" }
            viewModel.processIntent(BudgetNumpadIntent.NumberTapped("5"))
            awaitCondition { it.numpadInput == "5" }
            viewModel.processIntent(BudgetEditorIntent.EntryDateTimeSelected(picked))
            viewModel.processIntent(BudgetNumpadIntent.ApplyTapped)
            awaitCondition { it.numpadInput == "" }
            cancelAndIgnoreRemainingEvents()
        }
        coVerify {
            transactionHandler.applyTransaction(
                input = "5",
                isCalculation = any(),
                isRecurrentEnabled = any(),
                isCreditEnabled = any(),
                comment = any(),
                note = any(),
                budgetSettings = any(),
                resolveActivePeriodId = any(),
                dateTime = picked,
            )
        }
    }

    @Test
    fun applying_with_the_entry_date_time_setting_off_saves_now() = runTest {
        coEvery {
            transactionHandler.applyTransaction(any(), any(), any(), any(), any(), any(), any(), any(), any())
        } returns ApplyTransactionResult.Added(normalizedInput = "5", transactionId = 1L)
        val viewModel = newViewModel()

        viewModel.uiState.test {
            awaitCondition { it.numpadInput == "" }
            viewModel.processIntent(BudgetNumpadIntent.NumberTapped("5"))
            awaitCondition { it.numpadInput == "5" }
            viewModel.processIntent(BudgetEditorIntent.EntryDateTimeSelected(LocalDateTime.of(2026, 1, 10, 13, 0)))
            viewModel.processIntent(BudgetNumpadIntent.ApplyTapped)
            awaitCondition { it.numpadInput == "" }
            cancelAndIgnoreRemainingEvents()
        }
        coVerify {
            transactionHandler.applyTransaction(
                input = "5",
                isCalculation = any(),
                isRecurrentEnabled = any(),
                isCreditEnabled = any(),
                comment = any(),
                note = any(),
                budgetSettings = any(),
                resolveActivePeriodId = any(),
                dateTime = null,
            )
        }
    }

    @Test
    fun when_number_tapped_intent_is_processed_then_numpad_input_is_updated() = runTest {
        val viewModel = newViewModel()

        viewModel.uiState.test {
            awaitCondition { it.numpadInput == "" }
            viewModel.processIntent(BudgetNumpadIntent.NumberTapped("5"))
            val state = awaitCondition { it.numpadInput == "5" }
            assertThat(state.animState).isEqualTo(AnimState.EDITING)
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun when_operator_is_tapped_then_input_gains_operator_and_calculation_mode_is_set() = runTest {
        val viewModel = newViewModel()
        viewModel.uiState.test {
            awaitCondition { it.numpadInput == "" }
            viewModel.processIntent(BudgetNumpadIntent.NumberTapped("5"))
            awaitCondition { it.numpadInput == "5" }

            viewModel.processIntent(BudgetNumpadIntent.OperatorTapped('+'))
            val state = awaitCondition { it.isCalculation && it.numpadInput == "5+" }
            assertThat(state.isCalculation).isTrue()
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun when_plain_amount_is_typed_then_numpad_draft_amount_is_the_positive_value() = runTest {
        val viewModel = newViewModel()
        viewModel.uiState.test {
            awaitCondition { it.numpadInput == "" }
            viewModel.processIntent(BudgetNumpadIntent.NumberTapped("5"))
            viewModel.processIntent(BudgetNumpadIntent.NumberTapped("0"))
            val state = awaitCondition { it.numpadInput == "50" }
            assertThat(state.numpadDraftAmount).isEqualTo(BigDecimal("50"))
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun when_amount_is_prefixed_with_plus_then_numpad_draft_amount_is_negative_income() = runTest {
        val viewModel = newViewModel()
        viewModel.uiState.test {
            awaitCondition { it.numpadInput == "" }
            viewModel.processIntent(BudgetNumpadIntent.OperatorTapped('+'))
            viewModel.processIntent(BudgetNumpadIntent.NumberTapped("5"))
            viewModel.processIntent(BudgetNumpadIntent.NumberTapped("0"))
            val state = awaitCondition { it.numpadInput == "+50" }
            assertThat(state.numpadDraftAmount).isEqualTo(BigDecimal("-50"))
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun when_amount_is_prefixed_with_minus_then_numpad_draft_amount_is_a_positive_decrease() = runTest {
        val viewModel = newViewModel()
        viewModel.uiState.test {
            awaitCondition { it.numpadInput == "" }
            viewModel.processIntent(BudgetNumpadIntent.OperatorTapped('-'))
            viewModel.processIntent(BudgetNumpadIntent.NumberTapped("5"))
            viewModel.processIntent(BudgetNumpadIntent.NumberTapped("0"))
            val state = awaitCondition { it.numpadInput == "-50" }
            assertThat(state.numpadDraftAmount).isEqualTo(BigDecimal("50"))
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun when_input_ends_with_an_operator_then_numpad_draft_amount_is_null() = runTest {
        val viewModel = newViewModel()
        viewModel.uiState.test {
            awaitCondition { it.numpadInput == "" }
            viewModel.processIntent(BudgetNumpadIntent.NumberTapped("5"))
            viewModel.processIntent(BudgetNumpadIntent.OperatorTapped('+'))
            val state = awaitCondition { it.numpadInput == "5+" }
            assertThat(state.numpadDraftAmount).isNull()
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun when_equals_is_tapped_on_valid_expression_then_input_becomes_evaluation_result() = runTest {
        val viewModel = newViewModel()
        viewModel.uiState.test {
            awaitCondition { it.numpadInput == "" }
            viewModel.processIntent(BudgetNumpadIntent.NumberTapped("2"))
            viewModel.processIntent(BudgetNumpadIntent.OperatorTapped('+'))
            viewModel.processIntent(BudgetNumpadIntent.NumberTapped("3"))
            awaitCondition { it.numpadInput == "2+3" }

            viewModel.processIntent(BudgetNumpadIntent.EqualsTapped)
            awaitCondition { it.numpadInput == "5" }
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun when_reset_input_is_tapped_then_input_is_cleared_and_calculation_is_reset() = runTest {
        val viewModel = newViewModel()
        viewModel.uiState.test {
            awaitCondition { it.numpadInput == "" }
            viewModel.processIntent(BudgetNumpadIntent.NumberTapped("1"))
            viewModel.processIntent(BudgetNumpadIntent.OperatorTapped('+'))
            awaitCondition { it.isCalculation }

            viewModel.processIntent(BudgetNumpadIntent.ResetInputTapped)
            awaitCondition { it.numpadInput == "" && !it.isCalculation }
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun when_dismiss_recurrent_dialog_intent_is_processed_then_dialog_is_hidden() = runTest {
        coEvery {
            transactionHandler.applyTransaction(any(), any(), any(), any(), any(), any(), any(), any())
        } returns ApplyTransactionResult.ShowRecurrentDialog(
            normalizedInput = "12.34",
            amount = BigDecimal("12.34"),
        )
        val viewModel = newViewModel()
        viewModel.uiState.test {
            awaitCondition { !it.showRecurrentDialog }
            
            viewModel.processIntent(BudgetNumpadIntent.NumberTapped("1"))
            viewModel.processIntent(BudgetEditorIntent.SetRecurrentEnabled(true))
            viewModel.processIntent(BudgetNumpadIntent.ApplyTapped)
            awaitCondition { it.showRecurrentDialog }

            viewModel.processIntent(BudgetEditorIntent.DismissRecurrentDialog)
            awaitCondition { !it.showRecurrentDialog }
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun when_dismiss_credit_cutoff_dialog_intent_is_processed_then_dialog_and_credit_are_cleared() =
        runTest {
            val viewModel = newViewModel()
            viewModel.uiState.test {
                awaitCondition { !it.showCreditCutoffDialog }
                viewModel.processIntent(BudgetEditorIntent.SetCreditEnabled(true))
                awaitCondition { it.showCreditCutoffDialog }

                viewModel.processIntent(BudgetEditorIntent.DismissCreditCutoffDialog)
                awaitCondition { !it.showCreditCutoffDialog && !it.isCreditEnabled }
                cancelAndIgnoreRemainingEvents()
            }
        }

    @Test
    fun when_set_lock_swipeable_system_intent_is_processed_then_lock_swipeable_is_set() = runTest {
        val viewModel = newViewModel()
        viewModel.uiState.test {
            awaitCondition { !it.lockSwipeable }
            viewModel.processIntent(BudgetSystemIntent.SetLockSwipeable(true))
            awaitCondition { it.lockSwipeable }
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun when_set_lock_draggable_system_intent_is_processed_then_lock_draggable_is_set() = runTest {
        val viewModel = newViewModel()
        viewModel.uiState.test {
            awaitCondition { !it.lockDraggable }
            viewModel.processIntent(BudgetSystemIntent.SetLockDraggable(true))
            awaitCondition { it.lockDraggable }
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun when_apply_intent_results_in_added_then_numpad_input_and_comment_are_cleared() = runTest {
        coEvery {
            transactionHandler.applyTransaction(any(), any(), any(), any(), any(), any(), any(), any())
        } returns ApplyTransactionResult.Added(normalizedInput = "12.34")
        
        val viewModel = newViewModel()
        viewModel.uiState.test {
            awaitCondition { it.numpadInput == "" }
            viewModel.processIntent(BudgetNumpadIntent.NumberTapped("1"))
            viewModel.processIntent(BudgetEditorIntent.CommentUpdated("Lunch"))
            awaitCondition { it.numpadInput == "1" && it.currentComment == "Lunch" }

            viewModel.processIntent(BudgetNumpadIntent.ApplyTapped)
            awaitCondition { it.numpadInput == "" && it.currentComment == "" }
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun when_apply_intent_results_in_show_recurrent_dialog_then_dialog_and_pending_values_are_set() =
        runTest {
            coEvery {
                transactionHandler.applyTransaction(any(), any(), any(), any(), any(), any(), any(), any())
            } returns ApplyTransactionResult.ShowRecurrentDialog(
                normalizedInput = "12.34",
                amount = BigDecimal("12.34"),
            )
            val viewModel = newViewModel()
            viewModel.uiState.test {
                awaitCondition { !it.showRecurrentDialog }
                viewModel.processIntent(BudgetNumpadIntent.NumberTapped("1"))
                viewModel.processIntent(BudgetEditorIntent.SetRecurrentEnabled(true))
                viewModel.processIntent(BudgetNumpadIntent.ApplyTapped)
                awaitCondition { it.showRecurrentDialog && it.pendingRecurrentAmount == BigDecimal("12.34") }
                cancelAndIgnoreRemainingEvents()
            }
        }

    @Test
    fun when_apply_intent_results_in_queued_for_next_period_then_show_message_effect_is_emitted() =
        runTest {
            coEvery {
                transactionHandler.applyTransaction(any(), any(), any(), any(), any(), any(), any(), any())
            } returns ApplyTransactionResult.QueuedForNextPeriod(normalizedInput = "12.34")
            val viewModel = newViewModel()

            viewModel.effects.test {
                viewModel.processIntent(BudgetNumpadIntent.NumberTapped("1"))
                viewModel.processIntent(BudgetNumpadIntent.ApplyTapped)
                val effect = awaitItem()
                assertThat(effect).isInstanceOf(BudgetUiEffect.ShowMessage::class.java)
                effect as BudgetUiEffect.ShowMessage
                assertThat(effect.message).isEqualTo("Gasto en cola para el proximo periodo")
            }
        }

    @Test
    fun when_delete_transaction_handler_returns_failure_then_show_message_effect_is_emitted() =
        runTest {
            coEvery { transactionHandler.deleteTransaction(any()) } returns Result.failure(
                RuntimeException("boom")
            )
            val viewModel = newViewModel()
            val transaction = sampleTransaction()

            viewModel.effects.test {
                viewModel.processIntent(BudgetTransactionIntent.DeleteTransactionTapped(transaction))
                val effect = awaitItem()
                assertThat(effect).isInstanceOf(BudgetUiEffect.ShowMessage::class.java)
                effect as BudgetUiEffect.ShowMessage
                assertThat(effect.message).isEqualTo("Could not delete transaction")
            }
        }

    @Test
    fun when_restore_transaction_handler_returns_failure_then_show_message_effect_is_emitted() =
        runTest {
            coEvery { transactionHandler.restoreTransaction(any()) } returns Result.failure(
                RuntimeException("boom")
            )
            val viewModel = newViewModel()
            val transaction = sampleTransaction()

            viewModel.effects.test {
                viewModel.processIntent(BudgetTransactionIntent.RestoreTransactionTapped(transaction))
                val effect = awaitItem()
                assertThat(effect).isInstanceOf(BudgetUiEffect.ShowMessage::class.java)
                effect as BudgetUiEffect.ShowMessage
                assertThat(effect.message).isEqualTo("Could not restore transaction")
            }
        }

    @Test
    fun when_delete_transaction_tapped_intent_is_processed_then_handler_is_called_with_transaction() =
        runTest {
            coEvery { transactionHandler.deleteTransaction(any()) } returns Result.success(Unit)
            val viewModel = newViewModel()
            val transaction = sampleTransaction()
            viewModel.processIntent(BudgetTransactionIntent.DeleteTransactionTapped(transaction))
            advanceUntilIdle()
            coVerify { transactionHandler.deleteTransaction(transaction) }
        }

    @Test
    fun when_restore_transaction_tapped_intent_is_processed_then_handler_is_called_with_transaction() =
        runTest {
            coEvery { transactionHandler.restoreTransaction(any()) } returns Result.success(Unit)
            val viewModel = newViewModel()
            val transaction = sampleTransaction()
            viewModel.processIntent(BudgetTransactionIntent.RestoreTransactionTapped(transaction))
            advanceUntilIdle()
            coVerify { transactionHandler.restoreTransaction(transaction) }
        }

    @Test
    fun when_edit_transaction_tapped_intent_is_processed_then_handler_is_called_with_updated_transaction() =
        runTest {
            coEvery { transactionHandler.editTransaction(any()) } returns Result.success(Unit)
            val viewModel = newViewModel()
            val transaction = sampleTransaction()
            viewModel.processIntent(BudgetTransactionIntent.EditTransactionTapped(transaction))
            advanceUntilIdle()
            coVerify { transactionHandler.editTransaction(transaction) }
        }

    @Test
    fun when_transactions_stream_fails_then_last_budget_is_kept_and_load_failed_is_exposed() = runTest {
        val failNow = CompletableDeferred<Unit>()
        val transaction = sampleTransaction()
        every { budgetRepository.getTransactions() } returns flow {
            emit(listOf(transaction))
            failNow.await()
            throw IOException("disk")
        }
        settingsFlow.value = sampleSettings()
        val viewModel = newViewModel()

        viewModel.uiState.test {
            awaitCondition { it.budgetSettings != null && it.transactions.isNotEmpty() }
            failNow.complete(Unit)
            val failed = awaitCondition { it.error != null }
            assertThat(failed.error).isEqualTo(BudgetUiState.Error.LoadFailed)
            assertThat(failed.budgetSettings).isEqualTo(sampleSettings())
            assertThat(failed.transactions).containsExactly(transaction)
            assertThat(failed.isLoading).isFalse()
            cancelAndIgnoreRemainingEvents()
        }
        coVerify { errorLogRecorder.record(any(), any()) }
        coVerify(exactly = 0) { budgetWidgetUpdater.update(match { it.error != null }) }
    }

    @Test
    fun when_stored_data_cannot_be_parsed_then_corrupt_data_is_exposed() = runTest {
        every { budgetRepository.getTransactions() } returns flow { throw NumberFormatException("bad amount") }
        val viewModel = newViewModel()

        viewModel.uiState.test {
            val failed = awaitCondition { it.error != null }
            assertThat(failed.error).isEqualTo(BudgetUiState.Error.CorruptData)
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun when_retry_is_requested_after_a_failure_then_the_stream_resubscribes_and_clears_the_error() = runTest {
        var subscriptions = 0
        val transaction = sampleTransaction()
        every { budgetRepository.getTransactions() } answers {
            subscriptions++
            if (subscriptions == 1) flow { throw IOException("disk") } else transactionsFlow
        }
        transactionsFlow.value = listOf(transaction)
        val viewModel = newViewModel()

        viewModel.uiState.test {
            awaitCondition { it.error == BudgetUiState.Error.LoadFailed }
            viewModel.processIntent(BudgetSystemIntent.RetryLoad)
            val recovered = awaitCondition { it.error == null && it.transactions.isNotEmpty() }
            assertThat(recovered.transactions).containsExactly(transaction)
            assertThat(subscriptions).isEqualTo(2)
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `category limits for the current period are exposed in the ui state`() = runTest {
        val today = LocalDate.now()
        settingsFlow.value = sampleSettings().copy(startDate = today, endDate = today.plusDays(29))
        categoriesFlow.value = listOf(
            com.serranoie.app.minus.domain.model.Category(
                name = "Coffee",
                limit = com.serranoie.app.minus.domain.model.CategoryLimit(BigDecimal("50"), com.serranoie.app.minus.domain.model.CategoryLimitUnit.PERIOD),
            ),
            com.serranoie.app.minus.domain.model.Category(name = "Gifts"),
        )
        transactionsFlow.value = listOf(
            Transaction(amount = BigDecimal("48"), comment = "Coffee", date = today.atTime(9, 0)),
        )
        val viewModel = newViewModel()

        viewModel.uiState.test {
            val state = awaitCondition { it.categoryLimits.isNotEmpty() }
            assertThat(state.categoryLimits.keys).containsExactly("Coffee")
            assertThat(state.categoryLimits.getValue("Coffee").spent).isEqualTo(BigDecimal("48"))
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `setting a category limit is persisted through the repository`() = runTest {
        val viewModel = newViewModel()

        viewModel.processIntent(
            BudgetEditorIntent.SetCategoryLimit("Coffee", BigDecimal("50"), com.serranoie.app.minus.domain.model.CategoryLimitUnit.WEEKLY),
        )

        coVerify {
            budgetRepository.setCategoryLimit(
                "Coffee",
                com.serranoie.app.minus.domain.model.CategoryLimit(BigDecimal("50"), com.serranoie.app.minus.domain.model.CategoryLimitUnit.WEEKLY),
            )
        }
    }

    @Test
    fun `clearing a category limit stores null`() = runTest {
        val viewModel = newViewModel()

        viewModel.processIntent(
            BudgetEditorIntent.SetCategoryLimit("Coffee", null, com.serranoie.app.minus.domain.model.CategoryLimitUnit.PERIOD),
        )

        coVerify { budgetRepository.setCategoryLimit("Coffee", null) }
    }

    private val trip = SavingsPocket(id = 1, name = "Trip")
    private val house = SavingsPocket(id = 2, name = "House")

    private fun typeAmount(viewModel: BudgetViewModel, digits: String) {
        digits.forEach { viewModel.processIntent(BudgetNumpadIntent.NumberTapped(it.toString())) }
    }

    @Test
    fun `pockets are exposed so the numpad can offer set aside`() = runTest {
        pocketsFlow.value = listOf(trip, house)
        val viewModel = newViewModel()

        viewModel.uiState.test {
            val state = awaitCondition { it.pockets.size == 2 }
            assertThat(state.isSetAsideEnabled).isFalse()
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `turning recurrent on with an amount opens the dialog right away`() = runTest {
        coEvery {
            transactionHandler.applyTransaction(any(), any(), any(), any(), any(), any(), any(), any())
        } returns ApplyTransactionResult.ShowRecurrentDialog(
            normalizedInput = "12.34",
            amount = BigDecimal("12.34"),
        )
        val viewModel = newViewModel()

        viewModel.uiState.test {
            awaitCondition { !it.showRecurrentDialog }
            typeAmount(viewModel, "1234")
            viewModel.processIntent(BudgetEditorIntent.SetRecurrentEnabled(true))
            awaitCondition { it.showRecurrentDialog && it.pendingRecurrentAmount == BigDecimal("12.34") }
            cancelAndIgnoreRemainingEvents()
        }
        coVerify(exactly = 1) {
            transactionHandler.applyTransaction(
                input = any(),
                isCalculation = any(),
                isRecurrentEnabled = true,
                isCreditEnabled = any(),
                comment = any(),
                note = any(),
                budgetSettings = any(),
                resolveActivePeriodId = any(),
                dateTime = any(),
            )
        }
    }

    @Test
    fun `turning recurrent on with no amount keeps the toggle on without a dialog`() = runTest {
        coEvery {
            transactionHandler.applyTransaction(any(), any(), any(), any(), any(), any(), any(), any())
        } returns ApplyTransactionResult.InvalidInput
        val viewModel = newViewModel()

        viewModel.uiState.test {
            awaitCondition { !it.isRecurrentEnabled }
            viewModel.processIntent(BudgetEditorIntent.SetRecurrentEnabled(true))
            awaitCondition { it.isRecurrentEnabled }
            advanceUntilIdle()
            assertThat(viewModel.uiState.value.showRecurrentDialog).isFalse()
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `turning recurrent off does not run the save path`() = runTest {
        val viewModel = newViewModel()

        viewModel.uiState.test {
            awaitCondition { !it.isRecurrentEnabled }
            viewModel.processIntent(BudgetEditorIntent.SetRecurrentEnabled(false))
            advanceUntilIdle()
            cancelAndIgnoreRemainingEvents()
        }
        coVerify(exactly = 0) {
            transactionHandler.applyTransaction(any(), any(), any(), any(), any(), any(), any(), any(), any())
        }
    }

    @Test
    fun `dismissing the recurrent dialog turns the toggle off`() = runTest {
        coEvery {
            transactionHandler.applyTransaction(any(), any(), any(), any(), any(), any(), any(), any())
        } returns ApplyTransactionResult.ShowRecurrentDialog(
            normalizedInput = "12.34",
            amount = BigDecimal("12.34"),
        )
        val viewModel = newViewModel()

        viewModel.uiState.test {
            typeAmount(viewModel, "1234")
            viewModel.processIntent(BudgetEditorIntent.SetRecurrentEnabled(true))
            awaitCondition { it.showRecurrentDialog }
            viewModel.processIntent(BudgetEditorIntent.DismissRecurrentDialog)
            awaitCondition { !it.showRecurrentDialog && !it.isRecurrentEnabled }
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `set aside and recurrent switch each other off`() = runTest {
        pocketsFlow.value = listOf(trip)
        val viewModel = newViewModel()

        viewModel.uiState.test {
            awaitCondition { it.pockets.isNotEmpty() }
            viewModel.processIntent(BudgetEditorIntent.SetRecurrentEnabled(true))
            awaitCondition { it.isRecurrentEnabled }
            viewModel.processIntent(BudgetEditorIntent.SetSetAsideEnabled(true))
            awaitCondition { it.isSetAsideEnabled && !it.isRecurrentEnabled }
            viewModel.processIntent(BudgetEditorIntent.SetRecurrentEnabled(true))
            awaitCondition { it.isRecurrentEnabled && !it.isSetAsideEnabled }
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `applying with set aside on saves the amount into the only pocket instead of an expense`() = runTest {
        pocketsFlow.value = listOf(trip)
        every { context.getString(R.string.pockets_saved_to, *anyVararg()) } returns "500 saved to Trip"
        val viewModel = newViewModel()

        viewModel.uiState.test {
            awaitCondition { it.pockets.isNotEmpty() }
            typeAmount(viewModel, "500")
            viewModel.processIntent(BudgetEditorIntent.SetSetAsideEnabled(true))
            val ready = awaitCondition { it.isSetAsideEnabled && it.numpadInput == "500" }
            assertThat(ready.selectedPocketId).isEqualTo(1L)

            viewModel.processIntent(BudgetNumpadIntent.ApplyTapped)
            val done = awaitCondition { it.numpadInput == "" && !it.isSetAsideEnabled }
            assertThat(done.calculationPreview).isEqualTo("500 saved to Trip")
            cancelAndIgnoreRemainingEvents()
        }

        coVerify {
            budgetRepository.addPocketDeposit(
                match { it.pocketId == 1L && it.isAdjustment && it.amount.compareTo(BigDecimal("500")) == 0 },
            )
        }
        coVerify(exactly = 0) {
            transactionHandler.applyTransaction(any(), any(), any(), any(), any(), any(), any(), any())
        }
    }

    @Test
    fun `with several pockets the picked one receives the money`() = runTest {
        pocketsFlow.value = listOf(trip, house)
        val viewModel = newViewModel()

        viewModel.uiState.test {
            awaitCondition { it.pockets.size == 2 }
            typeAmount(viewModel, "80")
            viewModel.processIntent(BudgetEditorIntent.SetSetAsideEnabled(true))
            viewModel.processIntent(BudgetEditorIntent.PocketSelected(2L))
            awaitCondition { it.selectedPocketId == 2L }
            viewModel.processIntent(BudgetNumpadIntent.ApplyTapped)
            awaitCondition { it.numpadInput == "" }
            cancelAndIgnoreRemainingEvents()
        }

        coVerify { budgetRepository.addPocketDeposit(match { it.pocketId == 2L }) }
    }

    @Test
    fun `with several pockets and none picked nothing is saved and a message asks for one`() = runTest {
        pocketsFlow.value = listOf(trip, house)
        every { context.getString(R.string.pockets_set_aside_pick) } returns "Pick a pocket"
        val viewModel = newViewModel()

        viewModel.effects.test {
            viewModel.uiState.first { it.pockets.size == 2 }
            typeAmount(viewModel, "80")
            viewModel.processIntent(BudgetEditorIntent.SetSetAsideEnabled(true))
            viewModel.processIntent(BudgetNumpadIntent.ApplyTapped)
            assertThat(awaitItem()).isEqualTo(BudgetUiEffect.ShowMessage("Pick a pocket"))
            cancelAndIgnoreRemainingEvents()
        }

        coVerify(exactly = 0) { budgetRepository.addPocketDeposit(any()) }
        assertThat(viewModel.uiState.value.numpadInput).isEqualTo("80")
    }

    @Test
    fun `a split amount cannot be set aside`() = runTest {
        pocketsFlow.value = listOf(trip)
        every { context.getString(R.string.pockets_set_aside_single_amount) } returns "One amount"
        val viewModel = newViewModel()

        viewModel.effects.test {
            viewModel.uiState.first { it.pockets.isNotEmpty() }
            typeAmount(viewModel, "15")
            viewModel.processIntent(BudgetNumpadIntent.OperatorTapped('+'))
            typeAmount(viewModel, "125")
            viewModel.processIntent(BudgetEditorIntent.SetSetAsideEnabled(true))
            viewModel.processIntent(BudgetNumpadIntent.ApplyTapped)
            assertThat(awaitItem()).isEqualTo(BudgetUiEffect.ShowMessage("One amount"))
            cancelAndIgnoreRemainingEvents()
        }

        coVerify(exactly = 0) { budgetRepository.addPocketDeposit(any()) }
    }

    @Test
    fun `clearing the numpad switches set aside off`() = runTest {
        pocketsFlow.value = listOf(trip)
        val viewModel = newViewModel()

        viewModel.uiState.test {
            awaitCondition { it.pockets.isNotEmpty() }
            typeAmount(viewModel, "50")
            viewModel.processIntent(BudgetEditorIntent.SetSetAsideEnabled(true))
            awaitCondition { it.isSetAsideEnabled }
            viewModel.processIntent(BudgetNumpadIntent.BackspaceTapped)
            viewModel.processIntent(BudgetNumpadIntent.BackspaceTapped)
            awaitCondition { it.numpadInput == "" && !it.isSetAsideEnabled }

            typeAmount(viewModel, "7")
            viewModel.processIntent(BudgetEditorIntent.SetSetAsideEnabled(true))
            awaitCondition { it.isSetAsideEnabled }
            viewModel.processIntent(BudgetNumpadIntent.ResetInputTapped)
            awaitCondition { it.numpadInput == "" && !it.isSetAsideEnabled }
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `a staged set aside opens the numpad with the amount and the pocket picked`() = runTest {
        pocketsFlow.value = listOf(trip, house)
        val staged = MutableStateFlow<String?>(null)
        every { settingsRepository.observeString(com.serranoie.app.minus.domain.calculator.PENDING_SET_ASIDE_KEY_NAME) } returns staged
        val viewModel = newViewModel()

        viewModel.uiState.test {
            awaitCondition { it.pockets.size == 2 }
            staged.value = "2|2000"
            val state = awaitCondition { it.numpadInput == "2000" && it.isSetAsideEnabled }
            assertThat(state.selectedPocketId).isEqualTo(2L)
            cancelAndIgnoreRemainingEvents()
        }

        coVerify { settingsRepository.setString(com.serranoie.app.minus.domain.calculator.PENDING_SET_ASIDE_KEY_NAME, "") }
    }

    @Test
    fun `a staged pocket that no longer exists asks for a pick instead of using another pocket`() = runTest {
        pocketsFlow.value = listOf(trip)
        val staged = MutableStateFlow<String?>(null)
        every { settingsRepository.observeString(com.serranoie.app.minus.domain.calculator.PENDING_SET_ASIDE_KEY_NAME) } returns staged
        every { context.getString(R.string.pockets_set_aside_pick) } returns "Pick a pocket"
        val viewModel = newViewModel()

        viewModel.effects.test {
            viewModel.uiState.first { it.pockets.isNotEmpty() }
            staged.value = "9|50"
            viewModel.uiState.first { it.numpadInput == "50" && it.isSetAsideEnabled }
            assertThat(viewModel.uiState.value.selectedPocketId).isNull()
            viewModel.processIntent(BudgetNumpadIntent.ApplyTapped)
            assertThat(awaitItem()).isEqualTo(BudgetUiEffect.ShowMessage("Pick a pocket"))
            cancelAndIgnoreRemainingEvents()
        }

        coVerify(exactly = 0) { budgetRepository.addPocketDeposit(any()) }
    }

    @Test
    fun `a second apply while a set aside is saving is ignored`() = runTest {
        pocketsFlow.value = listOf(trip)
        val release = CompletableDeferred<Unit>()
        coEvery { budgetRepository.addPocketDeposit(any()) } coAnswers { release.await(); true }
        val viewModel = newViewModel()

        viewModel.uiState.test {
            awaitCondition { it.pockets.isNotEmpty() }
            typeAmount(viewModel, "50")
            viewModel.processIntent(BudgetEditorIntent.SetSetAsideEnabled(true))
            awaitCondition { it.isSetAsideEnabled }
            viewModel.processIntent(BudgetNumpadIntent.ApplyTapped)
            viewModel.processIntent(BudgetNumpadIntent.ApplyTapped)
            release.complete(Unit)
            awaitCondition { it.numpadInput == "" }
            cancelAndIgnoreRemainingEvents()
        }

        coVerify(exactly = 1) { budgetRepository.addPocketDeposit(any()) }
    }

    @Test
    fun `apply is ignored while a set aside save is pending even after set aside is switched off`() = runTest {
        pocketsFlow.value = listOf(trip)
        val release = CompletableDeferred<Unit>()
        coEvery { budgetRepository.addPocketDeposit(any()) } coAnswers { release.await(); true }
        val viewModel = newViewModel()

        viewModel.uiState.test {
            awaitCondition { it.pockets.isNotEmpty() }
            typeAmount(viewModel, "50")
            viewModel.processIntent(BudgetEditorIntent.SetSetAsideEnabled(true))
            awaitCondition { it.isSetAsideEnabled }
            viewModel.processIntent(BudgetNumpadIntent.ApplyTapped)
            viewModel.processIntent(BudgetEditorIntent.SetSetAsideEnabled(false))
            viewModel.processIntent(BudgetNumpadIntent.ApplyTapped)
            release.complete(Unit)
            awaitCondition { it.numpadInput == "" }
            cancelAndIgnoreRemainingEvents()
        }

        coVerify(exactly = 0) {
            transactionHandler.applyTransaction(any(), any(), any(), any(), any(), any(), any(), any())
        }
    }

    @Test
    fun `a set aside into a pocket deleted meanwhile keeps the amount on the numpad`() = runTest {
        pocketsFlow.value = listOf(trip)
        coEvery { budgetRepository.addPocketDeposit(any()) } returns false
        val viewModel = newViewModel()

        viewModel.uiState.test {
            awaitCondition { it.pockets.isNotEmpty() }
            typeAmount(viewModel, "50")
            viewModel.processIntent(BudgetEditorIntent.SetSetAsideEnabled(true))
            awaitCondition { it.isSetAsideEnabled }
            viewModel.processIntent(BudgetNumpadIntent.ApplyTapped)
            assertThat(viewModel.uiState.value.numpadInput).isEqualTo("50")
            cancelAndIgnoreRemainingEvents()
        }

        coVerify(exactly = 0) { budgetRepository.addTransaction(any()) }
    }
}
