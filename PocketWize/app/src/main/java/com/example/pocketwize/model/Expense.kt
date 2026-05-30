package com.example.pocketwize.model

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "expenses")
data class Expense(
    @PrimaryKey(autoGenerate = true)
    val expenseId: Int = 0,

    val userId: Int,
    val categoryId: Int,

    val amount: Double,
    val date: String,
    val startTime: String,
    val endTime: String,
    val description: String,

    val photoUri: String? = null
)