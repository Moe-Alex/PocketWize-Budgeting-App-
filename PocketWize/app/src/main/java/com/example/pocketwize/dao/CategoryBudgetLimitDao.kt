package com.example.pocketwize.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import com.example.pocketwize.model.CategoryBudgetLimit

@Dao
interface CategoryBudgetLimitDao {

    @Insert
    suspend fun insertCategoryBudgetLimit(limit: CategoryBudgetLimit): Long

    @Query("""
        SELECT * FROM category_budget_limits
        WHERE userId = :userId
        AND monthYear = :monthYear
        ORDER BY categoryName ASC
    """)
    suspend fun getLimitsForMonth(
        userId: Int,
        monthYear: String
    ): List<CategoryBudgetLimit>

    @Query("""
        SELECT * FROM category_budget_limits
        WHERE userId = :userId
        AND categoryId = :categoryId
        AND monthYear = :monthYear
        ORDER BY limitId DESC
        LIMIT 1
    """)
    suspend fun getLatestLimitForCategory(
        userId: Int,
        categoryId: Int,
        monthYear: String
    ): CategoryBudgetLimit?
}