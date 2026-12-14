package com.serranoie.app.minus.presentation.ui.budget.mvi.intent

import com.serranoie.app.minus.domain.model.BudgetSettings
import com.serranoie.app.minus.domain.model.CategoryLimitUnit
import com.serranoie.app.minus.domain.model.RecurrentFrequency
import com.serranoie.app.minus.presentation.ui.budget.mvi.BudgetUiIntent
import com.serranoie.app.minus.presentation.ui.editor.AnimState
import com.serranoie.app.minus.presentation.ui.editor.EditMode
import java.math.BigDecimal
import java.time.LocalDate
import java.time.LocalDateTime

sealed interface BudgetEditorIntent : BudgetUiIntent {
    data class EntryDateTimeSelected(val dateTime: LocalDateTime?) : BudgetEditorIntent
    data class UpdateSettings(val settings: BudgetSettings) : BudgetEditorIntent
    data class SetEditMode(val mode: EditMode) : BudgetEditorIntent
    data class SetAnimState(val state: AnimState) : BudgetEditorIntent
    data class CommentUpdated(val comment: String) : BudgetEditorIntent
    data class NoteUpdated(val note: String) : BudgetEditorIntent
    data class DeleteTag(val tag: String) : BudgetEditorIntent
    data class SetCategoryLimit(
        val name: String,
        val amount: BigDecimal?,
        val unit: CategoryLimitUnit,
    ) : BudgetEditorIntent
    data class CreateCategory(val name: String) : BudgetEditorIntent
    data class SetRecurrentEnabled(val enabled: Boolean) : BudgetEditorIntent
    data class SetCreditEnabled(val enabled: Boolean) : BudgetEditorIntent
    data class SetSetAsideEnabled(val enabled: Boolean) : BudgetEditorIntent
    data class PocketSelected(val pocketId: Long) : BudgetEditorIntent
    data object DismissRecurrentDialog : BudgetEditorIntent
    data object DismissCreditCutoffDialog : BudgetEditorIntent
    data class RecurrentExpenseApplied(
        val frequency: RecurrentFrequency,
        val endDate: LocalDate,
        val subscriptionDay: Int? = null,
        val fallbackComment: String,
    ) : BudgetEditorIntent
    data class CreditCutoffDayConfirmed(val cutoffDay: Int) : BudgetEditorIntent
    data object FinishBudgetEarly : BudgetEditorIntent
    data class ReceiptScanned(val amount: String, val merchant: String?) : BudgetEditorIntent
}
