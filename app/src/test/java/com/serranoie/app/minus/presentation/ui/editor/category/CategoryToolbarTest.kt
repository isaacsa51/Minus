package com.serranoie.app.minus.presentation.ui.editor.category

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class CategoryToolbarTest {

    @Test
    fun shouldShowCategoryTagOnlyIcon_falseWhenBudgetSignToggleAbsent() {
        assertFalse(shouldShowCategoryTagOnlyIcon(tagsCount = 0, hasBudgetSignToggle = false))
        assertFalse(shouldShowCategoryTagOnlyIcon(tagsCount = 3, hasBudgetSignToggle = false))
        assertFalse(shouldShowCategoryTagOnlyIcon(tagsCount = 4, hasBudgetSignToggle = false))
        assertFalse(shouldShowCategoryTagOnlyIcon(tagsCount = 10, hasBudgetSignToggle = false))
    }

    @Test
    fun shouldShowCategoryTagOnlyIcon_falseWhenThreeOrFewerCategories() {
        assertFalse(shouldShowCategoryTagOnlyIcon(tagsCount = 0, hasBudgetSignToggle = true))
        assertFalse(shouldShowCategoryTagOnlyIcon(tagsCount = 1, hasBudgetSignToggle = true))
        assertFalse(shouldShowCategoryTagOnlyIcon(tagsCount = 2, hasBudgetSignToggle = true))
        assertFalse(shouldShowCategoryTagOnlyIcon(tagsCount = 3, hasBudgetSignToggle = true))
    }

    @Test
    fun shouldShowCategoryTagOnlyIcon_trueWhenMoreThanThreeCategoriesAndToggleRendered() {
        assertTrue(shouldShowCategoryTagOnlyIcon(tagsCount = 4, hasBudgetSignToggle = true))
        assertTrue(shouldShowCategoryTagOnlyIcon(tagsCount = 8, hasBudgetSignToggle = true))
    }
}
