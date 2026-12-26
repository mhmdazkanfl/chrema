package com.example.chrema.data.local.model

import androidx.room3.Embedded
import androidx.room3.Junction
import androidx.room3.Relation
import com.example.chrema.data.local.entity.BudgetCategoryCrossRef
import com.example.chrema.data.local.entity.BudgetEntity
import com.example.chrema.data.local.entity.TransactionCategoryEntity

data class BudgetWithCategories(
    @Embedded
    val budget: BudgetEntity,
    @Relation(
        parentColumns = ["id"],
        entityColumns = ["id"],
        associateBy = Junction(
            value = BudgetCategoryCrossRef::class,
            parentColumns = ["budget_id"],
            entityColumns = ["category_id"],
        ),
    )
    val categories: List<TransactionCategoryEntity>,
)
