package com.example.pocketwize.firebase

import com.example.pocketwize.model.BudgetGoal
import com.example.pocketwize.model.Category
import com.example.pocketwize.model.Expense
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

        val profile = FirebaseUserProfile(
            uid = uid,
            email = email,
            createdAt = System.currentTimeMillis()
        )

        database.child("users")
            .child(uid)
            .child("profile")
            .setValue(profile)
            .await()
    }

    suspend fun saveCategory(category: Category) {
        val firebaseCategory = FirebaseCategory(
            categoryId = category.categoryId,
            name = category.name,
            createdAt = System.currentTimeMillis()
        )

        userRoot()
            .child("categories")
            .child(category.categoryId.toString())
            .setValue(firebaseCategory)
            .await()
    }

    suspend fun saveExpense(expense: Expense, categoryName: String) {
        val firebaseExpense = FirebaseExpense(
            expenseId = expense.expenseId,
            categoryId = expense.categoryId,
            categoryName = categoryName,
            amount = expense.amount,
            date = expense.date,
            startTime = expense.startTime,
            endTime = expense.endTime,
            description = expense.description,
            photoUri = expense.photoUri,
            createdAt = System.currentTimeMillis()
        )

        userRoot()
            .child("expenses")
            .child(expense.expenseId.toString())
            .setValue(firebaseExpense)
            .await()
    }

    suspend fun saveBudgetGoal(goal: BudgetGoal) {
        val firebaseGoal = FirebaseBudgetGoal(
            goalId = goal.goalId,
            minimumGoal = goal.minimumGoal,
            maximumGoal = goal.maximumGoal,
            monthYear = goal.monthYear,
            createdAt = System.currentTimeMillis()
        )

        userRoot()
            .child("budgetGoals")
            .child(goal.monthYear)
            .setValue(firebaseGoal)
            .await()
    }

    suspend fun getCategories(): List<FirebaseCategory> {
        val snapshot = userRoot()
            .child("categories")
            .get()
            .await()

        return snapshot.children.mapNotNull {
            it.getValue(FirebaseCategory::class.java)
        }
    }

    suspend fun getExpensesForPeriod(startDate: String, endDate: String): List<FirebaseExpense> {
        val snapshot = userRoot()
            .child("expenses")
            .get()
            .await()

        return snapshot.children
            .mapNotNull { it.getValue(FirebaseExpense::class.java) }
            .filter { expense ->
                expense.date >= startDate && expense.date <= endDate
            }
            .sortedByDescending { it.date }
    }

    suspend fun getBudgetGoalForMonth(monthYear: String): FirebaseBudgetGoal? {
        val snapshot = userRoot()
            .child("budgetGoals")
            .child(monthYear)
            .get()
            .await()

        return snapshot.getValue(FirebaseBudgetGoal::class.java)
    }
}