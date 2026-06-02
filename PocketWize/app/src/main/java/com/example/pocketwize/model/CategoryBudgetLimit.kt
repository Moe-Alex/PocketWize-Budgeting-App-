package com.example.pocketwize.model

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "category_budget_limits")
data class CategoryBudgetLimit(
    @PrimaryKey(autoGenerate = true)
    val limitId: Int = 0,

    val userId: Int,
    val categoryId: Int,
    val categoryName: String,
    val monthYear: String,
    val limitAmount: Double
)