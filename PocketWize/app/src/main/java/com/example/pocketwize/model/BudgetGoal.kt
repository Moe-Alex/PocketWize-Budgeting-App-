package com.example.pocketwize.model

data class BudgetGoal(
    val goalId: String = "",
    val userId: String = "",
    val minimumGoal: Double = 0.0,
    val maximumGoal: Double = 0.0,
    val monthYear: String = "",
    val createdAt: Long = 0L
)