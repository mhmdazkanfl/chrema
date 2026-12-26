package com.example.chrema.data.local.dao

import androidx.room3.Dao
import androidx.room3.Insert
import androidx.room3.OnConflictStrategy
import androidx.room3.Query
import androidx.room3.Transaction
import androidx.room3.Update
import com.example.chrema.data.local.entity.BudgetCategoryCrossRef
import com.example.chrema.data.local.entity.BudgetEntity
import com.example.chrema.data.local.model.BudgetWithCategories
import kotlinx.coroutines.flow.Flow
import java.math.BigDecimal

@Dao
abstract class BudgetDao {

    @Transaction
    @Query("SELECT * FROM budgets ORDER BY created_at ASC, id ASC")
    abstract fun observeAllWithCategories(): Flow<List<BudgetWithCategories>>

    @Transaction
    @Query("SELECT * FROM budgets WHERE id = :budgetId LIMIT 1")
    abstract fun observeWithCategoriesById(budgetId: Long): Flow<BudgetWithCategories?>

    @Transaction
    @Query("SELECT * FROM budgets WHERE id = :budgetId LIMIT 1")
    abstract suspend fun getWithCategoriesById(budgetId: Long): BudgetWithCategories?

    @Query("SELECT * FROM budgets WHERE id = :budgetId LIMIT 1")
    abstract suspend fun getById(budgetId: Long): BudgetEntity?

    @Insert(onConflict = OnConflictStrategy.ABORT)
    protected abstract suspend fun insertBudgetRaw(budget: BudgetEntity): Long

    @Update
    protected abstract suspend fun updateBudgetRaw(budget: BudgetEntity)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    protected abstract suspend fun insertCategoryCrossRefs(refs: List<BudgetCategoryCrossRef>)

    @Query("DELETE FROM budget_categories WHERE budget_id = :budgetId")
    protected abstract suspend fun clearCategoryCrossRefs(budgetId: Long)

    @Query("UPDATE budgets SET amount = :amount WHERE id = :budgetId")
    abstract suspend fun updateAmount(budgetId: Long, amount: BigDecimal)

    @Query("DELETE FROM budgets WHERE id = :budgetId")
    abstract suspend fun deleteById(budgetId: Long)

    @Transaction
    open suspend fun insertWithCategories(
        entity: BudgetEntity,
        categoryIds: List<Long>,
    ): Long {
        val insertedId = insertBudgetRaw(entity)
        val distinctCategoryIds = categoryIds.distinct()
        if (distinctCategoryIds.isNotEmpty()) {
            insertCategoryCrossRefs(
                distinctCategoryIds.map { categoryId ->
                    BudgetCategoryCrossRef(budgetId = insertedId, categoryId = categoryId)
                },
            )
        }
        return insertedId
    }

    @Transaction
    open suspend fun updateWithCategories(
        entity: BudgetEntity,
        categoryIds: List<Long>,
    ) {
        updateBudgetRaw(entity)
        clearCategoryCrossRefs(entity.id)
        val distinctCategoryIds = categoryIds.distinct()
        if (distinctCategoryIds.isNotEmpty()) {
            insertCategoryCrossRefs(
                distinctCategoryIds.map { categoryId ->
                    BudgetCategoryCrossRef(budgetId = entity.id, categoryId = categoryId)
                },
            )
        }
    }
}
