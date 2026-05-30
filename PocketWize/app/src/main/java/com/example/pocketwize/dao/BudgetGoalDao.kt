package com.example.pocketwize.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import com.example.pocketwize.model.BudgetGoal

@Dao
interface BudgetGoalDao {

    @Insert
    suspend fun insertGoal(goal: BudgetGoal): Long

    @Query("""
        SELECT * FROM budget_goals
        WHERE userId = :userId
        AND monthYear = :monthYear
        LIMIT 1
    """)
    suspend fun getGoalForMonth(userId: Int, monthYear: String): BudgetGoal?

    @Query("""
        SELECT * FROM budget_goals
        WHERE userId = :userId
        ORDER BY goalId DESC
        LIMIT 1
    """)
    suspend fun getLatestGoal(userId: Int): BudgetGoal?
}