package com.serranoie.app.minus.presentation.ui.settings

import android.app.AlarmManager
import android.content.Context
import android.net.Uri
import com.serranoie.app.minus.data.csv.CsvImportPreview
import com.serranoie.app.minus.presentation.ui.settings.csv.CsvTransferManager
import io.mockk.coEvery
import io.mockk.verify
import app.cash.turbine.ReceiveTurbine
import app.cash.turbine.test
import com.google.common.truth.Truth.assertThat
import com.serranoie.app.minus.data.repository.BudgetRepository
import com.serranoie.app.minus.data.repository.SettingsRepository
import com.serranoie.app.minus.domain.model.BudgetPeriod
import com.serranoie.app.minus.domain.model.BudgetSettings
import com.serranoie.app.minus.domain.model.Category
import com.serranoie.app.minus.domain.model.CategoryLimit
import com.serranoie.app.minus.domain.model.CategoryLimitUnit
import com.serranoie.app.minus.domain.model.ContrastMode
import com.serranoie.app.minus.domain.model.PeriodMappingMode
import com.serranoie.app.minus.domain.model.ThemeMode
import com.serranoie.app.minus.domain.model.TypographyMode
import com.serranoie.app.minus.domain.model.UserSettings
import com.serranoie.app.minus.domain.model.PillAction
import com.serranoie.app.minus.domain.model.PillLayout
import com.serranoie.app.minus.domain.model.SavingsPocket
import com.serranoie.app.minus.domain.model.SavingsPreferences
import com.serranoie.app.minus.domain.usecase.SyncGoalPocketUseCase
import com.serranoie.app.minus.domain.usecase.UpdatePeriodEndNotificationTimeUseCase
import com.serranoie.app.minus.presentation.util.CensorManager
import io.mockk.Runs
import io.mockk.coVerify
import io.mockk.every
import io.mockk.just
import io.mockk.mockk
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Before
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.math.BigDecimal

@OptIn(ExperimentalCoroutinesApi::class)
class SettingsViewModelTest {

    private val context: Context = mockk(relaxed = true)
    private val settingsRepository: SettingsRepository = mockk(relaxed = true)
    private val budgetRepository: BudgetRepository = mockk(relaxed = true)
    private val updateNotificationTimeUseCase: UpdatePeriodEndNotificationTimeUseCase = mockk(relaxed = true)
    private val censorManager: CensorManager = mockk()
    private val censored = MutableStateFlow(false)
    private val alarmManager: AlarmManager = mockk(relaxed = true)
    private val notificationScheduler: com.serranoie.app.minus.presentation.notification.NotificationScheduler =
        mockk(relaxed = true)

    @Before
    fun setUp() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
        every { censorManager.isCensored } returns censored
        every { censorManager.setCensored(any()) } just Runs
        every { settingsRepository.observeSettings() } returns flowOf(UserSettings.DEFAULT)
        every { settingsRepository.observeString(any()) } returns flowOf(null)
        every { budgetRepository.getBudgetSettings() } returns flowOf(null)
        every { budgetRepository.getActiveCategories() } returns flowOf(emptyList())
        every { budgetRepository.getSavingsPockets() } returns flowOf(emptyList())
        every { context.getSystemService(Context.ALARM_SERVICE) } returns alarmManager
        every { alarmManager.canScheduleExactAlarms() } returns true
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private fun newViewModel() = SettingsViewModel(
        context = context,
        settingsRepository = settingsRepository,
        budgetRepository = budgetRepository,
        updateNotificationTimeUseCase = updateNotificationTimeUseCase,
        censorManager = censorManager,
        syncGoalPocket = SyncGoalPocketUseCase(budgetRepository, settingsRepository),
        notificationScheduler = notificationScheduler,
    )

    private fun budgetSettings(cutoff: Int? = null) = BudgetSettings(
        totalBudget = BigDecimal("1000.00"),
        period = BudgetPeriod.MONTHLY,
        startDate = java.time.LocalDate.of(2026, 1, 1),
        creditCardCutoffDay = cutoff,
    )

    private suspend fun <T> ReceiveTurbine<T>.awaitCondition(predicate: (T) -> Boolean): T {
        while (true) {
            val item = awaitItem()
            if (predicate(item)) return item
        }
    }

    @Test
    fun `theme mode is mapped to a display string`() = runTest {
        every { settingsRepository.observeSettings() } returns
            flowOf(UserSettings.DEFAULT.copy(themeMode = ThemeMode.NIGHT))

        newViewModel().uiState.test {
            assertThat(awaitCondition { it.currentTheme == "Dark" }.currentTheme).isEqualTo("Dark")
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `contrast and typography modes are mapped to display strings`() = runTest {
        every { settingsRepository.observeSettings() } returns flowOf(
            UserSettings.DEFAULT.copy(
                contrastMode = ContrastMode.HIGH,
                typographyMode = TypographyMode.CONDENSED,
            )
        )

        newViewModel().uiState.test {
            val s = awaitCondition { it.currentContrast == "High" && it.currentTypography == "Condensed" }
            assertThat(s.currentContrast).isEqualTo("High")
            assertThat(s.currentTypography).isEqualTo("Condensed")
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `the credit card cutoff day comes from the active budget settings`() = runTest {
        every { budgetRepository.getBudgetSettings() } returns flowOf(budgetSettings(cutoff = 7))

        newViewModel().uiState.test {
            assertThat(awaitCondition { it.creditCardCutoffDay == 7 }.creditCardCutoffDay).isEqualTo(7)
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `the censored flag is reflected from the censor manager`() = runTest {
        censored.value = true

        newViewModel().uiState.test {
            assertThat(awaitCondition { it.isCensored }.isCensored).isTrue()
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `onThemeChange maps the label to the enum and persists it`() = runTest {
        newViewModel().onThemeChange("Dark")
        coVerify { settingsRepository.setThemeMode(ThemeMode.NIGHT) }

        newViewModel().onThemeChange("Light")
        coVerify { settingsRepository.setThemeMode(ThemeMode.LIGHT) }

        newViewModel().onThemeChange("something else")
        coVerify { settingsRepository.setThemeMode(ThemeMode.SYSTEM) }
    }

    @Test
    fun `onContrastChange persists the mapped contrast mode`() = runTest {
        newViewModel().onContrastChange("Medium")
        coVerify { settingsRepository.setContrastMode(ContrastMode.MEDIUM) }
    }

    @Test
    fun `onMaterialYouToggle flips the current value and persists it`() = runTest {
        newViewModel().onMaterialYouToggle()
        coVerify { settingsRepository.setDynamicColorEnabled(true) }
    }

    @Test
    fun `onRoundedFontToggle flips the current value and persists it`() = runTest {
        newViewModel().onRoundedFontToggle()
        coVerify { settingsRepository.setRoundedFontEnabled(false) }
    }

    @Test
    fun `onAmoledToggle flips the current value and persists it`() = runTest {
        newViewModel().onAmoledToggle()
        coVerify { settingsRepository.setAmoledEnabled(true) }
    }

    @Test
    fun `onCalculatorNumpadLayoutToggle flips the current value and persists it`() = runTest {
        newViewModel().onCalculatorNumpadLayoutToggle()
        coVerify { settingsRepository.setCalculatorNumpadLayoutEnabled(true) }
    }

    @Test
    fun `budget sign toggle is shown by default and the switch turns it off`() = runTest {
        val viewModel = newViewModel()
        assertTrue(viewModel.uiState.value.isBudgetSignToggleEnabled)
        viewModel.onBudgetSignToggleToggle()
        coVerify { settingsRepository.setBudgetSignToggleEnabled(false) }
    }

    @Test
    fun `pill layout shows the saved layout`() = runTest {
        val saved = PillLayout.decode("R,C|S")!!
        every { settingsRepository.observeSettings() } returns flowOf(UserSettings.DEFAULT.copy(pillLayout = saved))

        newViewModel().uiState.test {
            assertThat(expectMostRecentItem().pillLayout).isEqualTo(saved)
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `picking a preset saves the visible buttons in the preset order`() = runTest {
        newViewModel().onPillPresetSelected(2)

        coVerify { settingsRepository.setPillLayout(PillLayout.decode("R,C|S")!!) }
    }

    @Test
    fun `hiding a button saves the layout without it`() = runTest {
        newViewModel().onPillActionToggle(PillAction.CREDIT)

        coVerify { settingsRepository.setPillLayout(PillLayout.decode("S|R")!!) }
    }

    @Test
    fun `savings button notice shows when there are no savings pockets`() = runTest {
        newViewModel().uiState.test {
            assertThat(expectMostRecentItem().hasSavingsPockets).isFalse()
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `savings button notice hides once a savings pocket exists`() = runTest {
        every { budgetRepository.getSavingsPockets() } returns flowOf(listOf(SavingsPocket(id = 1, name = "Trip")))

        newViewModel().uiState.test {
            assertThat(expectMostRecentItem().hasSavingsPockets).isTrue()
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `entry date time picker is off by default and the switch turns it on`() = runTest {
        val viewModel = newViewModel()
        assertFalse(viewModel.uiState.value.isEntryDateTimePickerEnabled)
        viewModel.onEntryDateTimePickerToggle()
        coVerify { settingsRepository.setEntryDateTimePickerEnabled(true) }
    }

    @Test
    fun `onShowPastTransactionsToggle flips the current value and persists it`() = runTest {
        newViewModel().onShowPastTransactionsToggle()
        coVerify { settingsRepository.setShowPastTransactions(false) }
    }

    @Test
    fun `onCensorModeToggle flips the censor manager`() = runTest {
        newViewModel().onCensorModeToggle()
        coVerify { censorManager.setCensored(true) }
    }

    @Test
    fun `onNotificationTimeChange persists the time and reschedules`() = runTest {
        newViewModel().onNotificationTimeChange(7, 30)

        coVerify { settingsRepository.setNotificationTime(7, 30) }
        coVerify { updateNotificationTimeUseCase.invoke(7, 30) }
    }

    @Test
    fun `onRecurrentNotificationTimeChange persists the time and reschedules the recurrent job`() = runTest {
        newViewModel().onRecurrentNotificationTimeChange(6, 15)

        coVerify { settingsRepository.setRecurrentNotificationTime(6, 15) }
        coVerify { updateNotificationTimeUseCase.updateRecurrentNotificationTime(6, 15) }
    }

    @Test
    fun `onCutoffDayChange writes the day onto the existing budget settings`() = runTest {
        io.mockk.coEvery { budgetRepository.getBudgetSettingsSync() } returns budgetSettings()

        newViewModel().onCutoffDayChange(12)

        coVerify { budgetRepository.saveBudgetSettings(match { it.creditCardCutoffDay == 12 }) }
    }

    @Test
    fun `onCutoffDayChange does nothing when there is no budget yet`() = runTest {
        io.mockk.coEvery { budgetRepository.getBudgetSettingsSync() } returns null

        newViewModel().onCutoffDayChange(12)

        coVerify(exactly = 0) { budgetRepository.saveBudgetSettings(any()) }
    }

    @Test
    fun `saving a savings goal creates the unnamed goal pocket`() = runTest {
        every { budgetRepository.getSavingsPockets() } returns flowOf(emptyList())
        val goal = SavingsPreferences(savingsGoalAmount = BigDecimal("15000"), savingsGoalMonths = 6)

        newViewModel().onSavingsPreferencesChange(goal)

        coVerify { settingsRepository.setSavingsPreferences(goal) }
        coVerify {
            budgetRepository.saveSavingsPocket(
                match { it.isGoalPocket && it.target == BigDecimal("15000") && it.targetDate != null },
            )
        }
    }

    @Test
    fun `onPeriodMappingModeChange persists the mode`() = runTest {
        newViewModel().onPeriodMappingModeChange(PeriodMappingMode.CALENDAR_BUCKET)
        coVerify { settingsRepository.setPeriodMappingMode(PeriodMappingMode.CALENDAR_BUCKET) }
    }

    @Test
    fun `onLoadDemoData replaces the data with a demo period`() = runTest {
        coEvery { budgetRepository.getBudgetSettingsSync() } returns null
        coEvery { budgetRepository.findOrCreateCategory(any()) } answers {
            Category(id = firstArg<String>().length.toLong(), name = firstArg())
        }
        val saved = io.mockk.slot<List<com.serranoie.app.minus.domain.model.Transaction>>()
        coEvery { budgetRepository.replaceAllTransactions(capture(saved), any(), any()) } just Runs

        newViewModel().onLoadDemoData()

        val start = java.time.LocalDate.now().minusDays(4)
        val periodId = start.atStartOfDay(java.time.ZoneId.systemDefault()).toInstant().toEpochMilli()
        coVerify { budgetRepository.saveBudgetSettings(match { it.startDate == start && it.daysInPeriod == 18 }) }
        coVerify { settingsRepository.setCurrentPeriod(periodId, periodId) }
        assertThat(saved.captured).isNotEmpty()
        assertThat(saved.captured.all { it.periodId == periodId && it.categoryId != null }).isTrue()
        verify { notificationScheduler.rescheduleNotifications(start.plusDays(17)) }
        verify { notificationScheduler.rescheduleRecurrentExpenseNotifications() }
        verify { notificationScheduler.scheduleCreditCutoffReminder() }
        verify { notificationScheduler.scheduleSavingsReminder() }
    }

    @Test
    fun `onResetTutorial delegates to the repository`() = runTest {
        newViewModel().onResetTutorial()
        coVerify { settingsRepository.resetTutorials() }
    }

    @Test
    fun `onBugReportClick emits the bug report navigation effect and consumeEffect clears it`() {
        val vm = newViewModel()

        vm.onBugReportClick()
        assertThat(vm.effects.value).isEqualTo(SettingsUiEffect.NavigateToBugReport)

        vm.consumeEffect()
        assertThat(vm.effects.value).isNull()
    }

    @Test
    fun `onBack emits the back navigation effect`() {
        val vm = newViewModel()

        vm.onBack()

        assertThat(vm.effects.value).isEqualTo(SettingsUiEffect.NavigateBack)
    }

    @Test
    fun `savings reminder flag is exposed in the ui state`() = runTest {
        every { settingsRepository.observeSettings() } returns
            flowOf(UserSettings.DEFAULT.copy(savingsReminderEnabled = true))

        newViewModel().uiState.test {
            awaitCondition { it.savingsReminderEnabled }
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `toggling the savings reminder goes through the period manager use case`() = runTest {
        newViewModel().onSavingsReminderToggle(true)

        coVerify { updateNotificationTimeUseCase.setSavingsReminderEnabled(true) }
    }

    @Test
    fun `active categories with their limits are exposed for the limits list`() = runTest {
        val coffee = Category(name = "Coffee", limit = CategoryLimit(BigDecimal("50"), CategoryLimitUnit.WEEKLY))
        val food = Category(name = "Food")
        every { budgetRepository.getActiveCategories() } returns flowOf(listOf(coffee, food))

        newViewModel().uiState.test {
            val state = awaitCondition { it.categories.isNotEmpty() }
            assertThat(state.categories).containsExactly(coffee, food).inOrder()
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `setting a category limit from settings goes to the repository`() = runTest {
        newViewModel().onSetCategoryLimit("Coffee", BigDecimal("50"), CategoryLimitUnit.PERIOD)

        coVerify { budgetRepository.setCategoryLimit("Coffee", CategoryLimit(BigDecimal("50"), CategoryLimitUnit.PERIOD)) }
    }

    @Test
    fun `removing a category limit from settings stores null`() = runTest {
        newViewModel().onSetCategoryLimit("Coffee", null, CategoryLimitUnit.PERIOD)

        coVerify { budgetRepository.setCategoryLimit("Coffee", null) }
    }

    private val importPreview = CsvImportPreview(
        currentPeriodTransactions = 27,
        budgetTotal = BigDecimal("3773.00"),
        currencyCode = "HKD",
        periodStart = java.time.LocalDate.of(2026, 10, 27),
        periodEnd = java.time.LocalDate.of(2026, 11, 26),
        completedPeriods = 0,
        recurringPayments = 2,
        discarded = 0,
        replacesAllData = true,
    )

    private fun importUri(): Uri = mockk(relaxed = true) { every { this@mockk.toString() } returns "content://backup.csv" }

    @Test
    fun `picking a csv shows its preview and confirming enqueues the import`() = runTest {
        val manager: CsvTransferManager = mockk(relaxed = true)
        coEvery { manager.previewImport("content://backup.csv") } returns importPreview
        val vm = newViewModel().apply { setCsvTransferManager(manager) }

        vm.importDialog.test {
            assertThat(awaitItem()).isNull()
            vm.onImportResult(importUri())
            assertThat(awaitItem()).isEqualTo(CsvImportDialog.Preview("content://backup.csv", importPreview))
            vm.onConfirmImport()
            assertThat(awaitItem()).isNull()
        }
        verify(exactly = 1) { manager.enqueueImport("content://backup.csv") }
    }

    @Test
    fun `dismissing the preview does not import`() = runTest {
        val manager: CsvTransferManager = mockk(relaxed = true)
        coEvery { manager.previewImport(any()) } returns importPreview
        val vm = newViewModel().apply { setCsvTransferManager(manager) }

        vm.importDialog.test {
            assertThat(awaitItem()).isNull()
            vm.onImportResult(importUri())
            assertThat(awaitItem()).isInstanceOf(CsvImportDialog.Preview::class.java)
            vm.onDismissImport()
            assertThat(awaitItem()).isNull()
        }
        verify(exactly = 0) { manager.enqueueImport(any()) }
    }

    @Test
    fun `unreadable csv shows the failure dialog`() = runTest {
        val manager: CsvTransferManager = mockk(relaxed = true)
        coEvery { manager.previewImport(any()) } throws java.io.IOException("boom")
        val vm = newViewModel().apply { setCsvTransferManager(manager) }

        vm.importDialog.test {
            assertThat(awaitItem()).isNull()
            vm.onImportResult(importUri())
            assertThat(awaitItem()).isEqualTo(CsvImportDialog.Unreadable)
        }
        verify(exactly = 0) { manager.enqueueImport(any()) }
    }

    @Test
    fun `onRenameCategory delegates to the repository`() = runTest {
        newViewModel().onRenameCategory("Cofee", "Coffee")

        coVerify { budgetRepository.renameCategory("Cofee", "Coffee") }
    }

    @Test
    fun `onDeleteCategory delegates to the repository`() = runTest {
        newViewModel().onDeleteCategory("Coffee")

        coVerify { budgetRepository.deleteCategory("Coffee") }
    }
}
