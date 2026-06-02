package com.example.pocketwize.firebase

import android.util.Log
import com.example.pocketwize.model.BudgetGoal
import com.example.pocketwize.model.Category
import com.example.pocketwize.model.CategoryBudgetLimit
import com.example.pocketwize.model.CategoryTotal
import com.example.pocketwize.model.Expense
import com.example.pocketwize.model.User
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.database.FirebaseDatabase
import kotlinx.coroutines.tasks.await

class FirebaseRepository {

    private val auth: FirebaseAuth = FirebaseAuth.getInstance()
    private val database = FirebaseDatabase.getInstance().reference

    private fun currentUid(): String {
        return auth.currentUser?.uid
            ?: throw IllegalStateException("No Firebase user is currently logged in.")
    }

    private fun userRoot() = database.child("users").child(currentUid())

    suspend fun createOrUpdateUserProfile(email: String) {
        val uid = currentUid()

        val user = User(
            uid = uid,
            email = email,
            createdAt = System.currentTimeMillis()
        )

        userRoot()
            .child("profile")
            .setValue(user)
            .await()

        Log.d("PocketWize", "User profile saved online for: $email")
    }

    suspend fun saveCategory(categoryName: String): Category {
        val uid = currentUid()
        val categoryId = userRoot().child("categories").push().key
            ?: throw IllegalStateException("Could not create category ID.")

        val category = Category(
            categoryId = categoryId,
            userId = uid,
            name = categoryName,
            createdAt = System.currentTimeMillis()
        )

        userRoot()
            .child("categories")
            .child(categoryId)
            .setValue(category)
            .await()

        Log.d("PocketWize", "Category saved online: ${category.name}")
        return category
    }

    suspend fun getCategories(): List<Category> {
        val snapshot = userRoot()
            .child("categories")
            .get()
            .await()

        return snapshot.children
            .mapNotNull { it.getValue(Category::class.java) }
            .sortedBy { it.name.lowercase() }
    }

    suspend fun saveExpense(
        category: Category,
        amount: Double,
        date: String,
        startTime: String,
        endTime: String,
        description: String,
        photoUri: String?
    ): Expense {
        val uid = currentUid()
        val expenseId = userRoot().child("expenses").push().key
            ?: throw IllegalStateException("Could not create expense ID.")

        val expense = Expense(
            expenseId = expenseId,
            userId = uid,
            categoryId = category.categoryId,
            categoryName = category.name,
            amount = amount,
            date = date,
            startTime = startTime,
            endTime = endTime,
            description = description,
            photoUri = photoUri,
            createdAt = System.currentTimeMillis()
        )

        userRoot()
            .child("expenses")
            .child(expenseId)
            .setValue(expense)
            .await()

        Log.d("PocketWize", "Expense saved online: R$amount for ${category.name}")
        return expense
    }

    suspend fun getExpensesForPeriod(startDate: String, endDate: String): List<Expense> {
        val snapshot = userRoot()
            .child("expenses")
            .get()
            .await()

        return snapshot.children
            .mapNotNull { it.getValue(Expense::class.java) }
            .filter { it.date >= startDate && it.date <= endDate }
            .sortedWith(compareByDescending<Expense> { it.date }.thenByDescending { it.startTime })
    }

    suspend fun getTotalSpentForPeriod(startDate: String, endDate: String): Double {
        return getExpensesForPeriod(startDate, endDate).sumOf { it.amount }
    }

    suspend fun getExpenseCountForPeriod(startDate: String, endDate: String): Int {
        return getExpensesForPeriod(startDate, endDate).size
    }

    suspend fun getCategoryTotalsForPeriod(startDate: String, endDate: String): List<CategoryTotal> {
        return getExpensesForPeriod(startDate, endDate)
            .groupBy { it.categoryName }
            .map { entry ->
                CategoryTotal(
                    categoryName = entry.key,
                    totalAmount = entry.value.sumOf { it.amount }
                )
            }
            .sortedByDescending { it.totalAmount }
    }

    suspend fun getTotalSpentForCategoryPeriod(
        categoryId: String,
        startDate: String,
        endDate: String
    ): Double {
        return getExpensesForPeriod(startDate, endDate)
            .filter { it.categoryId == categoryId }
            .sumOf { it.amount }
    }

    suspend fun saveBudgetGoal(
        monthYear: String,
        minimumGoal: Double,
        maximumGoal: Double
    ): BudgetGoal {
        val uid = currentUid()

        val goal = BudgetGoal(
            goalId = monthYear,
            userId = uid,
            minimumGoal = minimumGoal,
            maximumGoal = maximumGoal,
            monthYear = monthYear,
            createdAt = System.currentTimeMillis()
        )

        userRoot()
            .child("budgetGoals")
            .child(monthYear)
            .setValue(goal)
            .await()

        Log.d("PocketWize", "Budget goal saved online for $monthYear")
        return goal
    }

    suspend fun getBudgetGoalForMonth(monthYear: String): BudgetGoal? {
        val snapshot = userRoot()
            .child("budgetGoals")
            .child(monthYear)
            .get()
            .await()

        return snapshot.getValue(BudgetGoal::class.java)
    }

    suspend fun saveCategoryBudgetLimit(
        category: Category,
        monthYear: String,
        limitAmount: Double
    ): CategoryBudgetLimit {
        val uid = currentUid()
        val limitId = category.categoryId

        val limit = CategoryBudgetLimit(
            limitId = limitId,
            userId = uid,
            categoryId = category.categoryId,
            categoryName = category.name,
            monthYear = monthYear,
            limitAmount = limitAmount,
            createdAt = System.currentTimeMillis()
        )

        userRoot()
            .child("categoryBudgetLimits")
            .child(monthYear)
            .child(category.categoryId)
            .setValue(limit)
            .await()

        Log.d("PocketWize", "Category limit saved online: ${category.name} = R$limitAmount")
        return limit
    }

    suspend fun getCategoryLimitsForMonth(monthYear: String): List<CategoryBudgetLimit> {
        val snapshot = userRoot()
            .child("categoryBudgetLimits")
            .child(monthYear)
            .get()
            .await()

        return snapshot.children
            .mapNotNull { it.getValue(CategoryBudgetLimit::class.java) }
            .sortedBy { it.categoryName.lowercase() }
    }
}