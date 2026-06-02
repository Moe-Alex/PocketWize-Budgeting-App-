package com.example.pocketwize.model

data class Expense(
    val expenseId: String = "",
    val userId: String = "",
    val categoryId: String = "",
    val categoryName: String = "",
    val amount: Double = 0.0,
    val date: String = "",
    val startTime: String = "",
    val endTime: String = "",
    val description: String = "",
    val photoUri: String? = null,
    val createdAt: Long = 0L
)