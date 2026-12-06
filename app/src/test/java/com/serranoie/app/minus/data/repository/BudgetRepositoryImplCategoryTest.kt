package com.serranoie.app.minus.data.repository

import com.google.common.truth.Truth.assertThat
import com.serranoie.app.minus.data.local.dao.CategoryDao
import com.serranoie.app.minus.data.local.entity.CategoryEntity
import com.serranoie.app.minus.domain.model.CategoryLimit
import com.serranoie.app.minus.domain.model.CategoryLimitUnit
import androidx.room.withTransaction
import com.serranoie.app.minus.data.local.AppDatabase
import com.serranoie.app.minus.data.local.dao.TransactionDao
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import io.mockk.mockkStatic
import io.mockk.unmockkStatic
import org.junit.After
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import org.junit.Before
import org.junit.Test
import java.math.BigDecimal

class BudgetRepositoryImplCategoryTest {

    private class FakeCategoryDao : CategoryDao {
        val rows = mutableListOf<CategoryEntity>()
        var nextId = 1L

        override fun getAllCategories(): Flow<List<CategoryEntity>> = flowOf(rows.toList())

        override fun getActiveCategories(): Flow<List<CategoryEntity>> =
            flowOf(rows.filter { !it.isHidden })

        override suspend fun getCategoryByName(name: String): CategoryEntity? =
            rows.firstOrNull { it.name.equals(name, ignoreCase = true) }

        override suspend fun insertCategory(category: CategoryEntity): Long {
            val id = nextId++
            rows.add(category.copy(id = id))
            return id
        }

        override suspend fun updateCategory(category: CategoryEntity) {
            val index = rows.indexOfFirst { it.id == category.id }
            if (index >= 0) rows[index] = category
        }

        override suspend fun hideCategory(name: String) = replace(name) { it.copy(isHidden = true) }

        override suspend fun unhideCategory(name: String) =
            replace(name) { it.copy(isHidden = false) }

        override suspend fun incrementUsage(name: String, timestamp: Long) =
            replace(name) { it.copy(usageCount = it.usageCount + 1, lastUsedAt = timestamp) }

        override suspend fun setLimit(name: String, amount: String?, unit: String?) =
            replace(name) { it.copy(limitAmount = amount, limitUnit = unit) }

        override suspend fun deleteCategoryById(id: Long) {
            rows.removeAll { it.id == id }
        }

        private fun replace(name: String, transform: (CategoryEntity) -> CategoryEntity) {
            val index = rows.indexOfFirst { it.name == name }
            if (index >= 0) rows[index] = transform(rows[index])
        }
    }

    private lateinit var categoryDao: FakeCategoryDao
    private lateinit var repo: BudgetRepositoryImpl
    private val database = mockk<AppDatabase>()
    private val transactionDao = mockk<TransactionDao>(relaxed = true)

    @Before
    fun setUp() {
        categoryDao = FakeCategoryDao()
        repo = BudgetRepositoryImpl(
            appDatabase = database,
            transactionDao = transactionDao,
            settingsDao = mockk(relaxed = true),
            archivedBudgetDao = mockk(relaxed = true),
            categoryDao = categoryDao,
            queuedTransactionDao = mockk(relaxed = true),
            paidRecurrentOccurrenceDao = mockk(relaxed = true),
            savingsPocketDao = mockk(relaxed = true),
        )
        mockkStatic("androidx.room.RoomDatabaseKt")
        coEvery { database.withTransaction(any<suspend () -> Unit>()) } coAnswers {
            secondArg<suspend () -> Unit>().invoke()
        }
    }

    @After
    fun tearDown() {
        unmockkStatic("androidx.room.RoomDatabaseKt")
    }

    @Test
    fun `renaming a category keeps its id and relabels its past expenses`() = runTest {
        repo.findOrCreateCategory("Cofee")

        repo.renameCategory("Cofee", "  Coffee ")

        val row = categoryDao.rows.single()
        assertThat(row.id).isEqualTo(1L)
        assertThat(row.name).isEqualTo("Coffee")
        coVerify { transactionDao.reassignCategory(1L, 1L, "Coffee") }
    }

    @Test
    fun `renaming a category with a case-only change preserves the category and its id`() = runTest {
        repo.findOrCreateCategory("Coffee")

        repo.renameCategory("Coffee", "coffee")

        val row = categoryDao.rows.single()
        assertThat(row.id).isEqualTo(1L)
        assertThat(row.name).isEqualTo("coffee")
        coVerify { transactionDao.reassignCategory(1L, 1L, "coffee") }
    }

    @Test
    fun `renaming onto an existing category merges usage count and inherits limit`() = runTest {
        repo.findOrCreateCategory("Food")
        repo.findOrCreateCategory("Comida")
        repo.setCategoryLimit("Comida", CategoryLimit(BigDecimal("50"), CategoryLimitUnit.WEEKLY))

        repo.renameCategory("Comida", "Food")

        val row = categoryDao.rows.single()
        assertThat(row.id).isEqualTo(1L)
        assertThat(row.name).isEqualTo("Food")
        assertThat(row.usageCount).isEqualTo(2)
        assertThat(row.limitAmount).isEqualTo("50")
        assertThat(row.limitUnit).isEqualTo("WEEKLY")
        coVerify { transactionDao.reassignCategory(2L, 1L, "Food") }
    }

    @Test
    fun `renaming onto a deleted category merges into it and restores it`() = runTest {
        repo.findOrCreateCategory("Food")
        repo.deleteCategory("Food")
        repo.findOrCreateCategory("Comida")

        repo.renameCategory("Comida", "Food")

        val row = categoryDao.rows.single()
        assertThat(row.id).isEqualTo(1L)
        assertThat(row.isHidden).isFalse()
        coVerify { transactionDao.reassignCategory(2L, 1L, "Food") }
    }

    @Test
    fun `a blank or unchanged rename does nothing`() = runTest {
        repo.findOrCreateCategory("Coffee")

        repo.renameCategory("Coffee", "  ")
        repo.renameCategory("Coffee", "Coffee")

        assertThat(categoryDao.rows.single().name).isEqualTo("Coffee")
        coVerify(exactly = 0) { transactionDao.reassignCategory(any(), any(), any()) }
    }

    @Test
    fun `deleting a category hides it, clears its limit and leaves expenses alone`() = runTest {
        repo.findOrCreateCategory("Coffee")
        repo.setCategoryLimit("Coffee", CategoryLimit(BigDecimal("50"), CategoryLimitUnit.WEEKLY))

        repo.deleteCategory("Coffee")

        val row = categoryDao.rows.single()
        assertThat(row.isHidden).isTrue()
        assertThat(row.limitAmount).isNull()
        assertThat(repo.getActiveCategories().first()).isEmpty()
        coVerify(exactly = 0) { transactionDao.reassignCategory(any(), any(), any()) }
    }

    @Test
    fun `createCategory inserts an unused visible category`() = runTest {
        repo.createCategory("Coffee")

        val row = categoryDao.rows.single()
        assertThat(row.name).isEqualTo("Coffee")
        assertThat(row.usageCount).isEqualTo(0)
        assertThat(row.isHidden).isFalse()
    }

    @Test
    fun `createCategory restores a hidden category instead of duplicating it`() = runTest {
        repo.findOrCreateCategory("Coffee")
        repo.hideCategory("Coffee")

        repo.createCategory("Coffee")

        val row = categoryDao.rows.single()
        assertThat(row.isHidden).isFalse()
        assertThat(row.usageCount).isEqualTo(1)
    }

    @Test
    fun `createCategory leaves an existing visible category untouched`() = runTest {
        repo.findOrCreateCategory("Coffee")
        repo.incrementCategoryUsage("Coffee")

        repo.createCategory("Coffee")

        val row = categoryDao.rows.single()
        assertThat(row.id).isEqualTo(1L)
        assertThat(row.usageCount).isEqualTo(2)
    }

    @Test
    fun `a category limit round-trips through the entity`() = runTest {
        repo.createCategory("Coffee")

        repo.setCategoryLimit("Coffee", CategoryLimit(BigDecimal("50.00"), CategoryLimitUnit.WEEKLY))

        val row = categoryDao.rows.single()
        assertThat(row.limitAmount).isEqualTo("50.00")
        assertThat(row.limitUnit).isEqualTo("WEEKLY")
        assertThat(repo.getAllCategories().first().single().limit)
            .isEqualTo(CategoryLimit(BigDecimal("50.00"), CategoryLimitUnit.WEEKLY))
    }

    @Test
    fun `clearing a category limit removes both columns`() = runTest {
        repo.createCategory("Coffee")
        repo.setCategoryLimit("Coffee", CategoryLimit(BigDecimal("50"), CategoryLimitUnit.PERIOD))

        repo.setCategoryLimit("Coffee", null)

        val row = categoryDao.rows.single()
        assertThat(row.limitAmount).isNull()
        assertThat(row.limitUnit).isNull()
        assertThat(repo.getAllCategories().first().single().limit).isNull()
    }
}
