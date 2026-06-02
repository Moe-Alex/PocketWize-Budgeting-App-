package com.example.pocketwize

import android.content.Intent
import android.os.Bundle
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.example.pocketwize.data.PocketWizeDatabase
import com.example.pocketwize.databinding.ActivityDashboardBinding
import com.example.pocketwize.model.CategoryTotal
import com.example.pocketwize.utils.SessionManager
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import kotlin.math.abs

class DashboardActivity : AppCompatActivity() {

    private lateinit var binding: ActivityDashboardBinding
    private lateinit var sessionManager: SessionManager
    private lateinit var database: PocketWizeDatabase

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        binding = ActivityDashboardBinding.inflate(layoutInflater)
        setContentView(binding.root)

        sessionManager = SessionManager(this)
        database = PocketWizeDatabase.getDatabase(this)

        if (!sessionManager.isLoggedIn()) {
            Toast.makeText(this, "Please log in first", Toast.LENGTH_SHORT).show()
            startActivity(Intent(this, MainActivity::class.java))
            finish()
            return
        }

        val username = sessionManager.getUsername()
        binding.txtWelcome.text = "Welcome, $username"

        binding.btnCreateCategory.setOnClickListener {
            startActivity(Intent(this, CategoryActivity::class.java))
        }

        binding.btnAddExpense.setOnClickListener {
            startActivity(Intent(this, AddExpenseActivity::class.java))
        }

        binding.btnBudgetGoals.setOnClickListener {
            startActivity(Intent(this, BudgetGoalsActivity::class.java))
        }

        binding.btnViewReports.setOnClickListener {
            startActivity(Intent(this, ReportsActivity::class.java))
        }

        binding.btnLogout.setOnClickListener {
            sessionManager.clearSession()
            Toast.makeText(this, "Logged out", Toast.LENGTH_SHORT).show()

            val intent = Intent(this, MainActivity::class.java)
            intent.flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
            startActivity(intent)
            finish()
        }

        loadDashboardInsights()
    }

    override fun onResume() {
        super.onResume()

        if (::sessionManager.isInitialized && sessionManager.isLoggedIn()) {
            loadDashboardInsights()
        }
    }

    private fun loadDashboardInsights() {
        val userId = sessionManager.getUserId()

        if (userId == -1) {
            binding.txtMonthlySummary.text =
                "This Month\nTotal Spent: R0.00\nExpenses Logged: 0\nTop Category: None"

            binding.txtCategoryBalance.text =
                "Please log in again to view category balances."
            return
        }

        val currentMonth = SimpleDateFormat("yyyy-MM", Locale.getDefault()).format(Date())
        val startDate = "$currentMonth-01"
        val endDate = getLastDateOfMonth(currentMonth)

        CoroutineScope(Dispatchers.IO).launch {
            val totalSpent = database.expenseDao()
                .getTotalSpentForPeriod(userId, startDate, endDate) ?: 0.0

            val expenseCount = database.expenseDao()
                .getExpenseCountForPeriod(userId, startDate, endDate)

            val categoryTotals = database.expenseDao()
                .getCategoryTotalsForPeriod(userId, startDate, endDate)

            val categoryLimits = database.categoryBudgetLimitDao()
                .getLimitsForMonth(userId, currentMonth)

            val monthlySummaryText = buildMonthlySummaryText(
                currentMonth = currentMonth,
                totalSpent = totalSpent,
                expenseCount = expenseCount,
                categoryTotals = categoryTotals
            )

            val categoryBalanceText = buildCategoryBalanceText(
                userId = userId,
                currentMonth = currentMonth,
                startDate = startDate,
                endDate = endDate,
                categoryLimits = categoryLimits
            )

            withContext(Dispatchers.Main) {
                binding.txtMonthlySummary.text = monthlySummaryText
                binding.txtCategoryBalance.text = categoryBalanceText
            }
        }
    }

    private suspend fun buildCategoryBalanceText(
        userId: Int,
        currentMonth: String,
        startDate: String,
        endDate: String,
        categoryLimits: List<com.example.pocketwize.model.CategoryBudgetLimit>
    ): String {
        if (categoryLimits.isEmpty()) {
            return "No category limits saved for $currentMonth yet.\n\n" +
                    "Go to Set Budget Goals to add category limits."
        }

        val builder = StringBuilder()

        for (limit in categoryLimits) {
            val categorySpent = database.expenseDao()
                .getTotalSpentForCategoryPeriod(
                    userId = userId,
                    categoryId = limit.categoryId,
                    startDate = startDate,
                    endDate = endDate
                ) ?: 0.0

            val remaining = limit.limitAmount - categorySpent

            val status = when {
                remaining > 0.0 -> "Remaining: R${String.format("%.2f", remaining)}"
                remaining == 0.0 -> "Remaining: R0.00"
                else -> "Overspent by: R${String.format("%.2f", abs(remaining))}"
            }

            builder.append("${limit.categoryName} budget: R${String.format("%.2f", limit.limitAmount)}\n")
            builder.append("Spent: R${String.format("%.2f", categorySpent)}\n")
            builder.append(status)
            builder.append("\n\n")
        }

        return builder.toString().trim()
    }

    private fun buildMonthlySummaryText(
        currentMonth: String,
        totalSpent: Double,
        expenseCount: Int,
        categoryTotals: List<CategoryTotal>
    ): String {
        val topCategory = categoryTotals.firstOrNull()?.categoryName ?: "None"

        return "This Month: $currentMonth\n" +
                "Total Spent: R${String.format("%.2f", totalSpent)}\n" +
                "Expenses Logged: $expenseCount\n" +
                "Top Category: $topCategory"
    }

    private fun getLastDateOfMonth(monthYear: String): String {
        val year = monthYear.substring(0, 4).toInt()
        val month = monthYear.substring(5, 7).toInt()

        val calendar = Calendar.getInstance()
        calendar.set(Calendar.YEAR, year)
        calendar.set(Calendar.MONTH, month - 1)
        calendar.set(Calendar.DAY_OF_MONTH, calendar.getActualMaximum(Calendar.DAY_OF_MONTH))

        return SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(calendar.time)
    }
}