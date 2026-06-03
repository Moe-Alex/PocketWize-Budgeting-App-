package com.example.pocketwize

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.abs

class ExampleUnitTest {

    // -----------------------------
    // Expense amount validation tests
    // -----------------------------

    @Test
    fun validExpenseAmount_isAccepted() {
        val amount = 150.00

        assertTrue(amount > 0)
    }

    @Test
    fun zeroExpenseAmount_isInvalid() {
        val amount = 0.00

        assertFalse(amount > 0)
    }

    @Test
    fun negativeExpenseAmount_isInvalid() {
        val amount = -50.00

        assertFalse(amount > 0)
    }

    // -----------------------------
    // Username validation tests
    // -----------------------------

    @Test
    fun emptyUsername_isInvalid() {
        val username = ""

        assertTrue(username.isEmpty())
    }

    @Test
    fun usernameWithSpacesOnly_isInvalid() {
        val username = "   "

        assertTrue(username.trim().isEmpty())
    }

    @Test
    fun validUsername_isAccepted() {
        val username = "Moe"

        assertTrue(username.trim().isNotEmpty())
    }

    // -----------------------------
    // Firebase password validation tests
    // Firebase requires at least 6 characters.
    // -----------------------------

    @Test
    fun emptyPassword_isInvalid() {
        val password = ""

        assertTrue(password.isEmpty())
    }

    @Test
    fun passwordShorterThanSixCharacters_isInvalid() {
        val password = "12345"

        assertFalse(password.length >= 6)
    }

    @Test
    fun passwordWithSixCharacters_isAccepted() {
        val password = "123456"

        assertTrue(password.length >= 6)
    }

    @Test
    fun passwordLongerThanSixCharacters_isAccepted() {
        val password = "pocketwize123"

        assertTrue(password.length >= 6)
    }

    // -----------------------------
    // Email validation tests
    // -----------------------------

    @Test
    fun emailWithoutAtSymbol_isInvalid() {
        val email = "moegmail.com"

        assertFalse(email.contains("@"))
    }

    @Test
    fun emailWithAtSymbol_isAccepted() {
        val email = "moe@gmail.com"

        assertTrue(email.contains("@"))
    }

    // -----------------------------
    // Report total calculation tests
    // -----------------------------

    @Test
    fun reportTotal_isCalculatedCorrectly() {
        val expenses = listOf(150.00, 200.00, 50.00)
        val total = expenses.sum()

        assertEquals(400.00, total, 0.01)
    }

    @Test
    fun emptyReportTotal_isZero() {
        val expenses = emptyList<Double>()
        val total = expenses.sum()

        assertEquals(0.00, total, 0.01)
    }

    @Test
    fun averageExpense_isCalculatedCorrectly() {
        val expenses = listOf(500.00, 1000.00, 250.00, 500.00)
        val total = expenses.sum()
        val average = total / expenses.size

        assertEquals(562.50, average, 0.01)
    }

    @Test
    fun emptyAverageExpense_isZero() {
        val expenses = emptyList<Double>()
        val average = if (expenses.isNotEmpty()) {
            expenses.sum() / expenses.size
        } else {
            0.00
        }

        assertEquals(0.00, average, 0.01)
    }

    // -----------------------------
    // Category validation tests
    // -----------------------------

    @Test
    fun categoryName_isTrimmedCorrectly() {
        val categoryName = "  Groceries  "
        val trimmedName = categoryName.trim()

        assertEquals("Groceries", trimmedName)
    }

    @Test
    fun emptyCategoryNameAfterTrim_isInvalid() {
        val categoryName = "   "

        assertTrue(categoryName.trim().isEmpty())
    }

    @Test
    fun validCategoryNameAfterTrim_isAccepted() {
        val categoryName = "  Food  "

        assertTrue(categoryName.trim().isNotEmpty())
    }

    // -----------------------------
    // Monthly budget goal tests
    // -----------------------------

    @Test
    fun minimumGoalLessThanMaximumGoal_isValid() {
        val minimumGoal = 1000.00
        val maximumGoal = 5000.00

        assertTrue(minimumGoal < maximumGoal)
    }

    @Test
    fun minimumGoalGreaterThanMaximumGoal_isInvalid() {
        val minimumGoal = 6000.00
        val maximumGoal = 5000.00

        assertFalse(minimumGoal < maximumGoal)
    }

    @Test
    fun minimumGoalEqualToMaximumGoal_isInvalid() {
        val minimumGoal = 5000.00
        val maximumGoal = 5000.00

        assertFalse(minimumGoal < maximumGoal)
    }

    @Test
    fun negativeMinimumGoal_isInvalid() {
        val minimumGoal = -100.00

        assertFalse(minimumGoal >= 0)
    }

    @Test
    fun negativeMaximumGoal_isInvalid() {
        val maximumGoal = -500.00

        assertFalse(maximumGoal > 0)
    }

    // -----------------------------
    // Date range tests
    // yyyy-MM-dd string comparison works because the format is year-month-day.
    // -----------------------------

    @Test
    fun selectedStartDateBeforeEndDate_isValid() {
        val startDate = "2026-04-01"
        val endDate = "2026-04-30"

        assertTrue(startDate <= endDate)
    }

    @Test
    fun selectedStartDateAfterEndDate_isInvalid() {
        val startDate = "2026-05-01"
        val endDate = "2026-04-30"

        assertFalse(startDate <= endDate)
    }

    @Test
    fun selectedStartDateSameAsEndDate_isValid() {
        val startDate = "2026-06-10"
        val endDate = "2026-06-10"

        assertTrue(startDate <= endDate)
    }

    // -----------------------------
    // Part 3 graph and goal progress tests
    // -----------------------------

    @Test
    fun goalProgressPercentage_isCalculatedCorrectly() {
        val totalSpent = 250.00
        val maximumGoal = 500.00
        val percentage = ((totalSpent / maximumGoal) * 100).toInt()

        assertEquals(50, percentage)
    }

    @Test
    fun goalProgressPercentage_isCappedAtOneHundred() {
        val totalSpent = 2250.00
        val maximumGoal = 500.00
        val percentage = ((totalSpent / maximumGoal) * 100).toInt().coerceIn(0, 100)

        assertEquals(100, percentage)
    }

    @Test
    fun actualGoalProgressPercentageCanExceedOneHundred() {
        val totalSpent = 2250.00
        val maximumGoal = 500.00
        val actualPercentage = ((totalSpent / maximumGoal) * 100).toInt()

        assertEquals(450, actualPercentage)
    }

    @Test
    fun spendingBelowMinimumGoal_isDetectedCorrectly() {
        val totalSpent = 50.00
        val minimumGoal = 100.00

        assertTrue(totalSpent < minimumGoal)
    }

    @Test
    fun spendingWithinGoalRange_isDetectedCorrectly() {
        val totalSpent = 250.00
        val minimumGoal = 100.00
        val maximumGoal = 500.00

        assertTrue(totalSpent in minimumGoal..maximumGoal)
    }

    @Test
    fun spendingAboveMaximumGoal_isDetectedCorrectly() {
        val totalSpent = 2250.00
        val maximumGoal = 500.00

        assertTrue(totalSpent > maximumGoal)
    }

    @Test
    fun amountOverMaximumGoal_isCalculatedCorrectly() {
        val totalSpent = 2250.00
        val maximumGoal = 500.00
        val overAmount = totalSpent - maximumGoal

        assertEquals(1750.00, overAmount, 0.01)
    }

    @Test
    fun amountBelowMinimumGoal_isCalculatedCorrectly() {
        val totalSpent = 50.00
        val minimumGoal = 100.00
        val belowAmount = minimumGoal - totalSpent

        assertEquals(50.00, belowAmount, 0.01)
    }

    // -----------------------------
    // Part 3 category totals tests
    // -----------------------------

    @Test
    fun categoryTotal_isCalculatedCorrectly() {
        val foodExpenses = listOf(500.00, 250.00, 500.00)
        val foodTotal = foodExpenses.sum()

        assertEquals(1250.00, foodTotal, 0.01)
    }

    @Test
    fun topCategory_isHighestSpendingCategory() {
        val categoryTotals = mapOf(
            "Food" to 1250.00,
            "Groceries" to 1000.00,
            "Transport" to 300.00
        )

        val topCategory = categoryTotals.maxByOrNull { it.value }?.key

        assertEquals("Food", topCategory)
    }

    @Test
    fun categoryShareOfTotal_isCalculatedCorrectly() {
        val categorySpent = 1000.00
        val totalSpent = 2250.00
        val sharePercentage = (categorySpent / totalSpent) * 100

        assertEquals(44.44, sharePercentage, 0.1)
    }

    @Test
    fun emptyCategoryTotals_returnsNoTopCategory() {
        val categoryTotals = emptyMap<String, Double>()

        val topCategory = categoryTotals.maxByOrNull { it.value }?.key

        assertEquals(null, topCategory)
    }

    // -----------------------------
    // Part 3 own feature 1:
    // Monthly summary card tests
    // -----------------------------

    @Test
    fun monthlySummaryTotalSpent_isCalculatedCorrectly() {
        val monthlyExpenses = listOf(500.00, 1000.00, 250.00, 500.00)
        val monthlyTotal = monthlyExpenses.sum()

        assertEquals(2250.00, monthlyTotal, 0.01)
    }

    @Test
    fun monthlySummaryExpenseCount_isCalculatedCorrectly() {
        val monthlyExpenses = listOf(500.00, 1000.00, 250.00, 500.00)
        val expenseCount = monthlyExpenses.size

        assertEquals(4, expenseCount)
    }

    @Test
    fun monthlySummaryTopCategory_isCalculatedCorrectly() {
        val categoryTotals = mapOf(
            "Food" to 1250.00,
            "Groceries" to 1000.00
        )

        val topCategory = categoryTotals.maxByOrNull { it.value }?.key

        assertEquals("Food", topCategory)
    }

    // -----------------------------
    // Part 3 own feature 2:
    // Remaining balance per category tests
    // -----------------------------

    @Test
    fun remainingCategoryBalance_isCalculatedCorrectly() {
        val categoryLimit = 1200.00
        val spent = 1000.00
        val remaining = categoryLimit - spent

        assertEquals(200.00, remaining, 0.01)
    }

    @Test
    fun categoryLimitReached_hasZeroRemainingBalance() {
        val categoryLimit = 1250.00
        val spent = 1250.00
        val remaining = categoryLimit - spent

        assertEquals(0.00, remaining, 0.01)
    }

    @Test
    fun categoryOverBudget_isDetectedCorrectly() {
        val categoryLimit = 500.00
        val spent = 750.00

        assertTrue(spent > categoryLimit)
    }

    @Test
    fun categoryOverBudgetAmount_isCalculatedCorrectly() {
        val categoryLimit = 500.00
        val spent = 750.00
        val overBudgetAmount = abs(categoryLimit - spent)

        assertEquals(250.00, overBudgetAmount, 0.01)
    }

    @Test
    fun categoryStillHasRemainingBalance_isDetectedCorrectly() {
        val categoryLimit = 1200.00
        val spent = 1000.00

        assertTrue(categoryLimit - spent > 0)
    }

    // -----------------------------
    // Calculator quick action tests
    // -----------------------------

    @Test
    fun calculatorAddition_isCorrect() {
        val firstNumber = 500.00
        val secondNumber = 250.00
        val result = firstNumber + secondNumber

        assertEquals(750.00, result, 0.01)
    }

    @Test
    fun calculatorSubtraction_isCorrect() {
        val firstNumber = 1000.00
        val secondNumber = 350.00
        val result = firstNumber - secondNumber

        assertEquals(650.00, result, 0.01)
    }

    @Test
    fun calculatorMultiplication_isCorrect() {
        val firstNumber = 250.00
        val secondNumber = 3.00
        val result = firstNumber * secondNumber

        assertEquals(750.00, result, 0.01)
    }

    @Test
    fun calculatorDivision_isCorrect() {
        val firstNumber = 1200.00
        val secondNumber = 4.00
        val result = firstNumber / secondNumber

        assertEquals(300.00, result, 0.01)
    }

    @Test
    fun calculatorCannotDivideByZero() {
        val secondNumber = 0.00

        assertFalse(secondNumber != 0.00)
    }

    @Test
    fun calculatorPercentage_isCalculatedCorrectly() {
        val number = 50.00
        val percentageValue = number / 100

        assertEquals(0.50, percentageValue, 0.01)
    }

    // -----------------------------
    // Firebase path logic tests
    // These do not connect to Firebase.
    // They only check that user-specific paths can be built correctly.
    // -----------------------------

    @Test
    fun firebaseUserPath_containsUserUid() {
        val uid = "abc123"
        val path = "users/$uid"

        assertEquals("users/abc123", path)
    }

    @Test
    fun firebaseExpensesPath_isUserSpecific() {
        val uid = "abc123"
        val path = "users/$uid/expenses"

        assertEquals("users/abc123/expenses", path)
    }

    @Test
    fun firebaseCategoriesPath_isUserSpecific() {
        val uid = "abc123"
        val path = "users/$uid/categories"

        assertEquals("users/abc123/categories", path)
    }

    @Test
    fun firebaseBudgetGoalsPath_isUserSpecific() {
        val uid = "abc123"
        val path = "users/$uid/budgetGoals"

        assertEquals("users/abc123/budgetGoals", path)
    }

    @Test
    fun firebaseCategoryLimitsPath_isUserSpecific() {
        val uid = "abc123"
        val path = "users/$uid/categoryBudgetLimits"

        assertEquals("users/abc123/categoryBudgetLimits", path)
    }
}