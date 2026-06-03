package com.example.pocketwize

import android.content.Intent
import android.os.Bundle
import android.util.Log
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.example.pocketwize.databinding.ActivityDashboardBinding
import com.example.pocketwize.firebase.FirebaseRepository
import com.example.pocketwize.model.CategoryBudgetLimit
import com.example.pocketwize.model.CategoryTotal
import com.example.pocketwize.utils.SessionManager
import com.google.firebase.auth.FirebaseAuth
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
    private lateinit var firebaseRepository: FirebaseRepository

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        binding = ActivityDashboardBinding.inflate(layoutInflater)
        setContentView(binding.root)

        sessionManager = SessionManager(this)
        firebaseRepository = FirebaseRepository()

        if (!sessionManager.isLoggedIn()) {
            Toast.makeText(this, "Please log in first", Toast.LENGTH_SHORT).show()

            val intent = Intent(this, MainActivity::class.java)
            intent.flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
            startActivity(intent)

            finish()
            return
        }

        val username = sessionManager.getUsername()
        val email = sessionManager.getEmail()

        binding.txtWelcome.text = if (username.isNotEmpty()) {
            "Welcome, $username"
        } else {
            "Welcome, ${email.substringBefore("@")}"
        }

        binding.btnCreateCategory.setOnClickListener {
            startActivity(Intent(this, CategoryActivity::class.java))
        }

        binding.btnAddExpense.setOnClickListener {
            startActivity(Intent(this, AddExpenseActivity::class.java))
        }

        binding.btnBudgetGoals.setOnClickListener {
            startActivity(Intent(this, BudgetGoalsActivity::class.java))
        }

        binding.btnCategoryLimit.setOnClickListener {
            startActivity(Intent(this, CategoryLimitActivity::class.java))
        }

        binding.btnCalculator.setOnClickListener {
            startActivity(Intent(this, CalculatorActivity::class.java))
        }

        binding.btnViewReports.setOnClickListener {
            startActivity(Intent(this, ReportsActivity::class.java))
        }

        binding.btnLogout.setOnClickListener {
            FirebaseAuth.getInstance().signOut()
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
        val currentMonth = SimpleDateFormat("yyyy-MM", Locale.getDefault()).format(Date())
        val startDate = "$currentMonth-01"
        val endDate = getLastDateOfMonth(currentMonth)

        CoroutineScope(Dispatchers.IO).launch {
            try {
                val totalSpent = firebaseRepository.getTotalSpentForPeriod(
                    startDate = startDate,
                    endDate = endDate
                )

                val expenseCount = firebaseRepository.getExpenseCountForPeriod(
                    startDate = startDate,
                    endDate = endDate
                )

                val categoryTotals = firebaseRepository.getCategoryTotalsForPeriod(
                    startDate = startDate,
                    endDate = endDate
                )

                val categoryLimits = firebaseRepository.getCategoryLimitsForMonth(
                    monthYear = currentMonth
                )

                val monthlySummaryText = buildMonthlySummaryText(
                    currentMonth = currentMonth,
                    totalSpent = totalSpent,
                    expenseCount = expenseCount,
                    categoryTotals = categoryTotals
                )

                val categoryBalanceText = buildCategoryBalanceText(
                    currentMonth = currentMonth,
                    startDate = startDate,
                    endDate = endDate,
                    categoryLimits = categoryLimits
                )

                Log.d(
                    "PocketWize",
                    "Dashboard loaded. Month=$currentMonth Total=R$totalSpent Expenses=$expenseCount"
                )

                withContext(Dispatchers.Main) {
                    binding.txtMonthlySummary.text = monthlySummaryText
                    binding.txtCategoryBalance.text = categoryBalanceText
                }

            } catch (e: Exception) {
                Log.e("PocketWize", "Could not load dashboard data", e)

                withContext(Dispatchers.Main) {
                    binding.txtMonthlySummary.text =
                        "This Month: $currentMonth\n" +
                                "Total Spent: R0.00\n" +
                                "Expenses Logged: 0\n" +
                                "Top Category: None"

                    binding.txtCategoryBalance.text =
                        "Could not load dashboard data.\n\n" +
                                "Please check your internet connection and try again."
                }
            }
        }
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

    private suspend fun buildCategoryBalanceText(
        currentMonth: String,
        startDate: String,
        endDate: String,
        categoryLimits: List<CategoryBudgetLimit>
    ): String {
        if (categoryLimits.isEmpty()) {
            return "No category limits saved for $currentMonth yet.\n\n" +
                    "Go to Set Category Limit to add limits."
        }

        val builder = StringBuilder()

        categoryLimits.forEach { limit ->
            val categorySpent = firebaseRepository.getTotalSpentForCategoryPeriod(
                categoryId = limit.categoryId,
                startDate = startDate,
                endDate = endDate
            )

            val remaining = limit.limitAmount - categorySpent

            builder.append("${limit.categoryName} budget: R${String.format("%.2f", limit.limitAmount)}\n")
            builder.append("Spent: R${String.format("%.2f", categorySpent)}\n")

            if (remaining >= 0.0) {
                builder.append("Remaining: R${String.format("%.2f", remaining)}")
            } else {
                builder.append("Over budget: R${String.format("%.2f", abs(remaining))}")
            }

            builder.append("\n\n")
        }

        return builder.toString().trim()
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