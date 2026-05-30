package com.example.pocketwize.model

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "budget_goals")
data class BudgetGoal(
    @PrimaryKey(autoGenerate = true)
    val goalId: Int = 0,

    val userId: Int,
    val minimumGoal: Double,
    val maximumGoal: Double,
    val monthYear: String
)