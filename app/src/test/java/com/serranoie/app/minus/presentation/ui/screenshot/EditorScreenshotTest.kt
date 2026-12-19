package com.serranoie.app.minus.presentation.ui.screenshot

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.Modifier
import app.cash.paparazzi.DeviceConfig
import app.cash.paparazzi.Paparazzi
import com.android.ide.common.rendering.api.SessionParams
import com.serranoie.app.minus.domain.model.BudgetPeriod
import com.serranoie.app.minus.domain.model.BudgetSettings
import com.serranoie.app.minus.domain.model.BudgetState
import com.serranoie.app.minus.domain.model.PillLayout
import com.serranoie.app.minus.domain.model.SavingsPocket
import com.serranoie.app.minus.presentation.ui.budget.BudgetUiState
import com.serranoie.app.minus.presentation.ui.editor.AnimState
import com.serranoie.app.minus.presentation.ui.editor.Editor
import com.serranoie.app.minus.presentation.ui.theme.MinusTheme
import org.junit.Rule
import org.junit.Test
import java.math.BigDecimal
import java.time.LocalDate
import java.time.LocalDateTime
import java.util.Locale

class EditorScreenshotTest {
    @get:Rule
    val paparazzi = Paparazzi(
        deviceConfig = DeviceConfig.PIXEL_5,
        renderingMode = SessionParams.RenderingMode.NORMAL,
        maxPercentDifference = 10.0,
    )

    @Test
    fun editorIdleWithHealthyBudget() {
        Locale.setDefault(Locale.US)

        paparazzi.snapshot {
            MinusTheme {
                Editor(
                    onSetCategoryLimit = null,
                    uiState = sampleBudgetUiState(),
                    animState = AnimState.IDLE,
                    onFocus = {},
                    onOpenHistory = {},
                    onOpenSettings = {},
                    onCommentClick = {},
                    onFinishBudgetEarly = {},
                    modifier = Modifier.fillMaxSize(),
                )
            }
        }
    }

    @Test
    fun editorEditingAmountWithTagsAndComment() {
        Locale.setDefault(Locale.US)

        paparazzi.snapshot {
            MinusTheme {
                Editor(
                    onSetCategoryLimit = null,
                    uiState = sampleBudgetUiState().copy(
                        numpadInput = "24.50",
                        isNumpadValid = true,
                        animState = AnimState.EDITING,
                        currentComment = "Lunch with team",
                        tags = listOf("food", "work"),
                        isRecurrentEnabled = true,
                        isCreditEnabled = true,
                    ),
                    animState = AnimState.EDITING,
                    onFocus = {},
                    onOpenHistory = {},
                    onOpenSettings = {},
                    onCommentClick = {},
                    onFinishBudgetEarly = {},
                    onCommentUpdate = {},
                    onDeleteTag = {},
                    onRecurrentToggle = {},
                    onCreditToggle = {},
                    showCreditQuickToggleFeature = true,
                    modifier = Modifier.fillMaxSize(),
                )
            }
        }
    }

    @Test
    fun editorIdleWithBudgetSignToggle() {
        Locale.setDefault(Locale.US)

        paparazzi.snapshot {
            MinusTheme {
                Editor(
                    onSetCategoryLimit = null,
                    uiState = sampleBudgetUiState(),
                    animState = AnimState.IDLE,
                    onFocus = {},
                    onOpenHistory = {},
                    onOpenSettings = {},
                    onCommentClick = {},
                    onFinishBudgetEarly = {},
                    onBudgetSignSelected = {},
                    newCategoryTagEnabled = true,
                    modifier = Modifier.fillMaxSize(),
                )
            }
        }
    }

    @Test
    fun editorEditingWithBudgetSignToggle() {
        Locale.setDefault(Locale.US)

        paparazzi.snapshot {
            MinusTheme {
                Editor(
                    onSetCategoryLimit = null,
                    uiState = sampleBudgetUiState().copy(
                        numpadInput = "+250",
                        isNumpadValid = true,
                        animState = AnimState.EDITING,
                        tags = listOf("food", "work"),
                    ),
                    animState = AnimState.EDITING,
                    onFocus = {},
                    onOpenHistory = {},
                    onOpenSettings = {},
                    onCommentClick = {},
                    onFinishBudgetEarly = {},
                    onBudgetSignSelected = {},
                    modifier = Modifier.fillMaxSize(),
                )
            }
        }
    }

    @Test
    fun editorEditingWithEntryDateTime() {
        Locale.setDefault(Locale.US)

        paparazzi.snapshot {
            MinusTheme {
                Editor(
                    onSetCategoryLimit = null,
                    uiState = sampleBudgetUiState().copy(
                        numpadInput = "250",
                        isNumpadValid = true,
                        animState = AnimState.EDITING,
                        tags = listOf("food", "work"),
                        entryDateTime = LocalDateTime.of(2026, 1, 10, 13, 0),
                    ),
                    animState = AnimState.EDITING,
                    onFocus = {},
                    onOpenHistory = {},
                    onOpenSettings = {},
                    onCommentClick = {},
                    onFinishBudgetEarly = {},
                    onBudgetSignSelected = {},
                    onEntryDateTimeSelected = {},
                    modifier = Modifier.fillMaxSize(),
                )
            }
        }
    }

    @Test
    fun editorSetAsideWithSeveralPockets() {
        Locale.setDefault(Locale.US)

        paparazzi.snapshot {
            MinusTheme {
                Editor(
                    onSetCategoryLimit = null,
                    uiState = sampleBudgetUiState().copy(
                        numpadInput = "500",
                        isNumpadValid = true,
                        animState = AnimState.EDITING,
                        tags = listOf("food", "work"),
                        pockets = listOf(SavingsPocket(id = 1, name = ""), SavingsPocket(id = 2, name = "Japan trip")),
                        isSetAsideEnabled = true,
                        selectedPocketId = 2,
                    ),
                    animState = AnimState.EDITING,
                    onFocus = {},
                    onOpenHistory = {},
                    onOpenSettings = {},
                    onCommentClick = {},
                    onFinishBudgetEarly = {},
                    modifier = Modifier.fillMaxSize(),
                )
            }
        }
    }

    @Test
    fun editorEditingPillRowWithAllActions() {
        Locale.setDefault(Locale.US)

        paparazzi.snapshot {
            MinusTheme {
                Editor(
                    onSetCategoryLimit = null,
                    uiState = sampleBudgetUiState().copy(
                        numpadInput = "42",
                        isNumpadValid = true,
                        animState = AnimState.EDITING,
                        tags = listOf("food"),
                        pockets = listOf(SavingsPocket(id = 1, name = "")),
                        isSetAsideEnabled = false,
                        isCreditEnabled = true,
                        isRecurrentEnabled = false,
                    ),
                    animState = AnimState.EDITING,
                    onFocus = {},
                    onOpenHistory = {},
                    onOpenSettings = {},
                    onCommentClick = {},
                    onFinishBudgetEarly = {},
                    onCreditToggle = {},
                    onRecurrentToggle = {},
                    showCreditQuickToggleFeature = true,
                    modifier = Modifier.fillMaxSize(),
                )
            }
        }
    }

    @Test
    fun editorEditingWithAllButtonsGrouped() {
        Locale.setDefault(Locale.US)

        paparazzi.snapshot {
            MinusTheme {
                Editor(
                    onSetCategoryLimit = null,
                    uiState = sampleBudgetUiState().copy(
                        numpadInput = "42",
                        isNumpadValid = true,
                        animState = AnimState.EDITING,
                        tags = listOf("food"),
                        pockets = listOf(SavingsPocket(id = 1, name = "")),
                        isRecurrentEnabled = true,
                    ),
                    animState = AnimState.EDITING,
                    onFocus = {},
                    onOpenHistory = {},
                    onOpenSettings = {},
                    onCommentClick = {},
                    onFinishBudgetEarly = {},
                    onCreditToggle = {},
                    onRecurrentToggle = {},
                    showCreditQuickToggleFeature = true,
                    pillLayout = requireNotNull(PillLayout.decode("S,C,R")),
                    modifier = Modifier.fillMaxSize(),
                )
            }
        }
    }

    @Test
    fun editorEditingWithExtraNoteInline() {
        Locale.setDefault(Locale.US)

        paparazzi.snapshot {
            MinusTheme {
                Editor(
                    onSetCategoryLimit = null,
                    uiState = sampleBudgetUiState().copy(
                        numpadInput = "24.50",
                        isNumpadValid = true,
                        animState = AnimState.EDITING,
                        currentComment = "Commute",
                        currentNote = "Airport taxi",
                        tags = listOf("commute", "work"),
                    ),
                    animState = AnimState.EDITING,
                    onFocus = {},
                    onOpenHistory = {},
                    onOpenSettings = {},
                    onCommentClick = {},
                    onFinishBudgetEarly = {},
                    onCommentUpdate = {},
                    onNoteUpdate = {},
                    onDeleteTag = {},
                    extraNoteEnabled = true,
                    modifier = Modifier.fillMaxSize(),
                )
            }
        }
    }

    @Test
    fun editorEditingExtraNoteLabelsWithChips() {
        Locale.setDefault(Locale.US)

        paparazzi.snapshot {
            MinusTheme {
                Editor(
                    onSetCategoryLimit = null,
                    uiState = sampleBudgetUiState().copy(
                        numpadInput = "24.50",
                        isNumpadValid = true,
                        animState = AnimState.EDITING,
                        currentComment = "",
                        currentNote = "",
                        tags = listOf("commute", "work"),
                    ),
                    animState = AnimState.EDITING,
                    onFocus = {},
                    onOpenHistory = {},
                    onOpenSettings = {},
                    onCommentClick = {},
                    onFinishBudgetEarly = {},
                    onCommentUpdate = {},
                    onNoteUpdate = {},
                    onDeleteTag = {},
                    extraNoteEnabled = true,
                    modifier = Modifier.fillMaxSize(),
                )
            }
        }
    }

    @Test
    fun editorEditingCalculationExpression() {
        Locale.setDefault(Locale.US)

        paparazzi.snapshot {
            MinusTheme {
                Editor(
                    onSetCategoryLimit = null,
                    uiState = sampleBudgetUiState().copy(
                        numpadInput = "18.50+6.25",
                        isNumpadValid = true,
                        isCalculation = true,
                        animState = AnimState.EDITING,
                        currentComment = "Groceries split",
                        tags = listOf("groceries"),
                    ),
                    animState = AnimState.EDITING,
                    onFocus = {},
                    onOpenHistory = {},
                    onOpenSettings = {},
                    onCommentClick = {},
                    onFinishBudgetEarly = {},
                    onCommentUpdate = {},
                    onDeleteTag = {},
                    modifier = Modifier.fillMaxSize(),
                )
            }
        }
    }

    private fun sampleBudgetUiState(): BudgetUiState = BudgetUiState(
        budgetSettings = BudgetSettings(
            totalBudget = BigDecimal("900.00"),
            period = BudgetPeriod.MONTHLY,
            startDate = LocalDate.of(2026, 1, 1),
            endDate = LocalDate.of(2026, 1, 30),
            currencyCode = "USD",
            daysInPeriod = 30,
        ),
        budgetState = BudgetState(
            remainingToday = BigDecimal("31.25"),
            totalSpentToday = BigDecimal("18.75"),
            dailyBudget = BigDecimal("50.00"),
            daysRemaining = 12,
            progress = 0.58f,
            isOverBudget = false,
            totalBudget = BigDecimal("900.00"),
            totalSpentInPeriod = BigDecimal("522.45"),
        ),
        transactions = emptyList(),
        currentPeriodStartedAtMillis = LocalDate.of(2026, 1, 1).toEpochDay(),
        currentPeriodId = 7L,
    )
}
