package com.example.pocketwize.model

data class CategoryBudgetLimit(
    val limitId: String = "",
    val userId: String = "",
    val categoryId: String = "",
    val categoryName: String = "",
    val monthYear: String = "",
    val limitAmount: Double = 0.0,
    val createdAt: Long = 0L
)