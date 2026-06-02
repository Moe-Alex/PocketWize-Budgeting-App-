package com.example.pocketwize.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import com.example.pocketwize.model.CategoryTotal
import com.example.pocketwize.model.Expense

@Dao
interface ExpenseDao {

    @Insert
    suspend fun insertExpense(expense: Expense): Long

    @Query("""
        SELECT * FROM expenses
        WHERE userId = :userId
        ORDER BY date DESC, startTime DESC
    """)
    suspend fun getAllExpensesForUser(userId: Int): List<Expense>

    @Query("""
        SELECT * FROM expenses
        WHERE userId = :userId
        AND date BETWEEN :startDate AND :endDate
        ORDER BY date DESC, startTime DESC
    """)
    suspend fun getExpensesForPeriod(
        userId: Int,
        startDate: String,
        endDate: String
    ): List<Expense>

    @Query("""
        SELECT SUM(amount) FROM expenses
        WHERE userId = :userId
        AND date BETWEEN :startDate AND :endDate
    """)
    suspend fun getTotalSpentForPeriod(
        userId: Int,
        startDate: String,
        endDate: String
    ): Double?

    @Query("""
        SELECT categories.name AS categoryName, SUM(expenses.amount) AS totalAmount
        FROM expenses
        INNER JOIN categories ON expenses.categoryId = categories.categoryId
        WHERE expenses.userId = :userId
        AND expenses.date BETWEEN :startDate AND :endDate
        GROUP BY categories.name
        ORDER BY totalAmount DESC
    """)
    suspend fun getCategoryTotalsForPeriod(
        userId: Int,
        startDate: String,
        endDate: String
    ): List<CategoryTotal>

    @Query("""
        SELECT COUNT(*) FROM expenses
        WHERE userId = :userId
        AND date BETWEEN :startDate AND :endDate
    """)
    suspend fun getExpenseCountForPeriod(
        userId: Int,
        startDate: String,
        endDate: String
    ): Int

    @Query("""
        SELECT SUM(amount) FROM expenses
        WHERE userId = :userId
        AND categoryId = :categoryId
        AND date BETWEEN :startDate AND :endDate
    """)
    suspend fun getTotalSpentForCategoryPeriod(
        userId: Int,
        categoryId: Int,
        startDate: String,
        endDate: String
    ): Double?
}