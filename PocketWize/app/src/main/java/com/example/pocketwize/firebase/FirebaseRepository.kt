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

    suspend fun createOrUpdateUserProfile(
        email: String,
        username: String
    ) {
        val uid = currentUid()

        val existingSnapshot = userRoot()
            .child("profile")
            .get()
            .await()

        val existingUser = existingSnapshot.getValue(User::class.java)

        val cleanUsername = username.trim()

        val user = User(
            uid = uid,
            username = if (cleanUsername.isNotEmpty()) {
                cleanUsername
            } else {
                existingUser?.username ?: email.substringBefore("@")
            },
            email = email,
            createdAt = existingUser?.createdAt ?: System.currentTimeMillis()
        )

        userRoot()
            .child("profile")
            .setValue(user)
            .await()

        Log.d("PocketWize", "User profile saved for: $email")
    }

    suspend fun getUserProfile(): User? {
        val snapshot = userRoot()
            .child("profile")
            .get()
            .await()

        return snapshot.getValue(User::class.java)
    }

    suspend fun saveCategory(categoryName: String): Category {
        val uid = currentUid()

        val categoryId = userRoot()
            .child("categories")
            .push()
            .key ?: throw IllegalStateException("Could not create category ID.")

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

        Log.d("PocketWize", "Category saved: ${category.name}")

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

    suspend fun updateCategory(
        categoryId: String,
        newCategoryName: String
    ) {
        val cleanName = newCategoryName.trim()

        if (cleanName.isEmpty()) {
            throw IllegalArgumentException("Category name cannot be empty.")
        }

        userRoot()
            .child("categories")
            .child(categoryId)
            .child("name")
            .setValue(cleanName)
            .await()

        val expensesSnapshot = userRoot()
            .child("expenses")
            .get()
            .await()

        expensesSnapshot.children.forEach { expenseSnapshot ->
            val expense = expenseSnapshot.getValue(Expense::class.java)

            if (expense?.categoryId == categoryId) {
                expenseSnapshot.ref
                    .child("categoryName")
                    .setValue(cleanName)
                    .await()
            }
        }

        val categoryLimitsSnapshot = userRoot()
            .child("categoryBudgetLimits")
            .get()
            .await()

        categoryLimitsSnapshot.children.forEach { monthSnapshot ->
            val limitSnapshot = monthSnapshot.child(categoryId)

            if (limitSnapshot.exists()) {
                limitSnapshot.ref
                    .child("categoryName")
                    .setValue(cleanName)
                    .await()
            }
        }

        Log.d("PocketWize", "Category updated: $cleanName")
    }

    suspend fun deleteCategory(
        categoryId: String
    ) {
        userRoot()
            .child("categories")
            .child(categoryId)
            .removeValue()
            .await()

        val categoryLimitsSnapshot = userRoot()
            .child("categoryBudgetLimits")
            .get()
            .await()

        categoryLimitsSnapshot.children.forEach { monthSnapshot ->
            val limitSnapshot = monthSnapshot.child(categoryId)

            if (limitSnapshot.exists()) {
                limitSnapshot.ref.removeValue().await()
            }
        }

        Log.d("PocketWize", "Category deleted: $categoryId")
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

        val expenseId = userRoot()
            .child("expenses")
            .push()
            .key ?: throw IllegalStateException("Could not create expense ID.")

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

        Log.d("PocketWize", "Expense saved: R$amount for ${category.name}")

        return expense
    }

    suspend fun getAllExpenses(): List<Expense> {
        val snapshot = userRoot()
            .child("expenses")
            .get()
            .await()

        return snapshot.children
            .mapNotNull { it.getValue(Expense::class.java) }
            .sortedWith(
                compareByDescending<Expense> { it.date }
                    .thenByDescending { it.startTime }
            )
    }

    suspend fun getExpensesForPeriod(
        startDate: String,
        endDate: String
    ): List<Expense> {
        val snapshot = userRoot()
            .child("expenses")
            .get()
            .await()

        return snapshot.children
            .mapNotNull { it.getValue(Expense::class.java) }
            .filter { expense ->
                expense.date >= startDate && expense.date <= endDate
            }
            .sortedWith(
                compareByDescending<Expense> { it.date }
                    .thenByDescending { it.startTime }
            )
    }

    suspend fun updateExpense(
        expenseId: String,
        category: Category,
        amount: Double,
        date: String,
        startTime: String,
        endTime: String,
        description: String,
        photoUri: String?
    ) {
        val existingSnapshot = userRoot()
            .child("expenses")
            .child(expenseId)
            .get()
            .await()

        val existingExpense = existingSnapshot.getValue(Expense::class.java)
            ?: throw IllegalArgumentException("Expense could not be found.")

        val updatedExpense = existingExpense.copy(
            categoryId = category.categoryId,
            categoryName = category.name,
            amount = amount,
            date = date,
            startTime = startTime,
            endTime = endTime,
            description = description,
            photoUri = photoUri ?: existingExpense.photoUri
        )

        userRoot()
            .child("expenses")
            .child(expenseId)
            .setValue(updatedExpense)
            .await()

        Log.d("PocketWize", "Expense updated: $expenseId")
    }

    suspend fun deleteExpense(expenseId: String) {
        userRoot()
            .child("expenses")
            .child(expenseId)
            .removeValue()
            .await()

        Log.d("PocketWize", "Expense deleted: $expenseId")
    }

    suspend fun getTotalSpentForPeriod(
        startDate: String,
        endDate: String
    ): Double {
        return getExpensesForPeriod(startDate, endDate)
            .sumOf { it.amount }
    }

    suspend fun getExpenseCountForPeriod(
        startDate: String,
        endDate: String
    ): Int {
        return getExpensesForPeriod(startDate, endDate).size
    }

    suspend fun getCategoryTotalsForPeriod(
        startDate: String,
        endDate: String
    ): List<CategoryTotal> {
        return getExpensesForPeriod(startDate, endDate)
            .groupBy { expense ->
                if (expense.categoryName.isNotEmpty()) {
                    expense.categoryName
                } else {
                    "Unknown Category"
                }
            }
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
            .filter { expense ->
                expense.categoryId == categoryId
            }
            .sumOf { it.amount }
    }

    suspend fun saveBudgetGoal(
        monthYear: String,
        minimumGoal: Double,
        maximumGoal: Double
    ): BudgetGoal {
        val uid = currentUid()

        val existingSnapshot = userRoot()
            .child("budgetGoals")
            .child(monthYear)
            .get()
            .await()

        val existingGoal = existingSnapshot.getValue(BudgetGoal::class.java)

        val goal = BudgetGoal(
            goalId = monthYear,
            userId = uid,
            minimumGoal = minimumGoal,
            maximumGoal = maximumGoal,
            monthYear = monthYear,
            createdAt = existingGoal?.createdAt ?: System.currentTimeMillis()
        )

        userRoot()
            .child("budgetGoals")
            .child(monthYear)
            .setValue(goal)
            .await()

        Log.d("PocketWize", "Budget goal saved for $monthYear")

        return goal
    }

    suspend fun getBudgetGoalForMonth(
        monthYear: String
    ): BudgetGoal? {
        val snapshot = userRoot()
            .child("budgetGoals")
            .child(monthYear)
            .get()
            .await()

        return snapshot.getValue(BudgetGoal::class.java)
    }

    suspend fun deleteBudgetGoal(monthYear: String) {
        userRoot()
            .child("budgetGoals")
            .child(monthYear)
            .removeValue()
            .await()

        Log.d("PocketWize", "Budget goal deleted for $monthYear")
    }

    suspend fun saveCategoryBudgetLimit(
        category: Category,
        monthYear: String,
        limitAmount: Double
    ): CategoryBudgetLimit {
        val uid = currentUid()

        val existingSnapshot = userRoot()
            .child("categoryBudgetLimits")
            .child(monthYear)
            .child(category.categoryId)
            .get()
            .await()

        val existingLimit = existingSnapshot.getValue(CategoryBudgetLimit::class.java)

        val limit = CategoryBudgetLimit(
            limitId = category.categoryId,
            userId = uid,
            categoryId = category.categoryId,
            categoryName = category.name,
            monthYear = monthYear,
            limitAmount = limitAmount,
            createdAt = existingLimit?.createdAt ?: System.currentTimeMillis()
        )

        userRoot()
            .child("categoryBudgetLimits")
            .child(monthYear)
            .child(category.categoryId)
            .setValue(limit)
            .await()

        Log.d(
            "PocketWize",
            "Category limit saved: ${category.name} = R$limitAmount"
        )

        return limit
    }

    suspend fun getCategoryLimitsForMonth(
        monthYear: String
    ): List<CategoryBudgetLimit> {
        val snapshot = userRoot()
            .child("categoryBudgetLimits")
            .child(monthYear)
            .get()
            .await()

        return snapshot.children
            .mapNotNull { it.getValue(CategoryBudgetLimit::class.java) }
            .sortedBy { it.categoryName.lowercase() }
    }

    suspend fun updateCategoryBudgetLimit(
        monthYear: String,
        categoryId: String,
        newLimitAmount: Double
    ) {
        userRoot()
            .child("categoryBudgetLimits")
            .child(monthYear)
            .child(categoryId)
            .child("limitAmount")
            .setValue(newLimitAmount)
            .await()

        Log.d(
            "PocketWize",
            "Category budget limit updated for $categoryId in $monthYear"
        )
    }

    suspend fun deleteCategoryBudgetLimit(
        monthYear: String,
        categoryId: String
    ) {
        userRoot()
            .child("categoryBudgetLimits")
            .child(monthYear)
            .child(categoryId)
            .removeValue()
            .await()

        Log.d(
            "PocketWize",
            "Category budget limit deleted for $categoryId in $monthYear"
        )
    }
}