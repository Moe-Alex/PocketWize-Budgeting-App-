package com.example.pocketwize.firebase

data class FirebaseUserProfile(
    val uid: String = "",
    val email: String = "",
    val createdAt: Long = 0L
)

data class FirebaseCategory(
    val categoryId: Int = 0,
    val name: String = "",
    val createdAt: Long = 0L
)

data class FirebaseExpense(
    val expenseId: Int = 0,
    val categoryId: Int = 0,
    val categoryName: String = "",
    val amount: Double = 0.0,
    val date: String = "",
    val startTime: String = "",
    val endTime: String = "",
    val description: String = "",
    val photoUri: String? = null,
    val createdAt: Long = 0L
)

data class FirebaseBudgetGoal(
    val goalId: Int = 0,
    val minimumGoal: Double = 0.0,
    val maximumGoal: Double = 0.0,
    val monthYear: String = "",
    val createdAt: Long = 0L
)