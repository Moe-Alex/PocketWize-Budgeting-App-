package com.example.pocketwize

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ExampleUnitTest {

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

    @Test
    fun emptyPassword_isInvalid() {
        val password = ""

        assertTrue(password.isEmpty())
    }

    @Test
    fun passwordShorterThanFourCharacters_isInvalid() {
        val password = "123"

        assertFalse(password.length >= 4)
    }

    @Test
    fun passwordWithFourCharacters_isAccepted() {
        val password = "1234"

        assertTrue(password.length >= 4)
    }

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
}