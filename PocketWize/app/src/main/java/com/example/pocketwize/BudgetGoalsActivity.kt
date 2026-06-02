package com.example.pocketwize

import android.app.DatePickerDialog
import android.os.Bundle
import android.util.Log
import android.widget.ArrayAdapter
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.example.pocketwize.data.PocketWizeDatabase
import com.example.pocketwize.databinding.ActivityBudgetGoalsBinding
import com.example.pocketwize.firebase.FirebaseRepository
import com.example.pocketwize.model.BudgetGoal
import com.example.pocketwize.model.Category
import com.example.pocketwize.model.CategoryBudgetLimit
import com.example.pocketwize.utils.SessionManager
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

class BudgetGoalsActivity : AppCompatActivity() {

    private lateinit var firebaseRepository: FirebaseRepository
    private lateinit var binding: ActivityBudgetGoalsBinding
    private lateinit var database: PocketWizeDatabase
    private lateinit var sessionManager: SessionManager

    private var selectedMonthYear: String = ""
    private var categories: List<Category> = emptyList()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        binding = ActivityBudgetGoalsBinding.inflate(layoutInflater)
        setContentView(binding.root)

        database = PocketWizeDatabase.getDatabase(this)
        sessionManager = SessionManager(this)
        firebaseRepository = FirebaseRepository()

        selectedMonthYear = SimpleDateFormat("yyyy-MM", Locale.getDefault()).format(Date())
        binding.txtMonthYear.text = "Month: $selectedMonthYear"

        binding.btnSelectGoalMonth.setOnClickListener {
            showMonthPicker()
        }

        binding.btnSaveGoals.setOnClickListener {
            saveGoals()
        }

        binding.btnBackGoals.setOnClickListener {
            finish()
        }

        loadCategories()
        loadSavedGoal()
        loadSavedCategoryLimits()
    }

    private fun showMonthPicker() {
        val calendar = Calendar.getInstance()

        val year = calendar.get(Calendar.YEAR)
        val month = calendar.get(Calendar.MONTH)

        val datePickerDialog = DatePickerDialog(
            this,
            { _, selectedYear, selectedMonth, _ ->
                selectedMonthYear = String.format(
                    "%04d-%02d",
                    selectedYear,
                    selectedMonth + 1
                )

                binding.txtMonthYear.text = "Month: $selectedMonthYear"

                binding.edtMinimumGoal.text.clear()
                binding.edtMaximumGoal.text.clear()
                binding.edtCategoryLimit.text.clear()

                loadSavedGoal()
                loadSavedCategoryLimits()
            },
            year,
            month,
            1
        )

        datePickerDialog.setTitle("Select Goal Month")
        datePickerDialog.show()
    }

    private fun loadCategories() {
        val userId = sessionManager.getUserId()

        if (userId == -1) {
            Toast.makeText(this, "Please log in again", Toast.LENGTH_SHORT).show()
            return
        }

        CoroutineScope(Dispatchers.IO).launch {
            categories = database.categoryDao().getCategoriesForUser(userId)

            withContext(Dispatchers.Main) {
                val categoryNames = if (categories.isEmpty()) {
                    listOf("No categories available")
                } else {
                    categories.map { it.name }
                }

                val adapter = ArrayAdapter(
                    this@BudgetGoalsActivity,
                    android.R.layout.simple_spinner_item,
                    categoryNames
                )

                adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
                binding.spinnerCategoryLimit.adapter = adapter
            }
        }
    }

    private fun saveGoals() {
        val userId = sessionManager.getUserId()

        if (userId == -1) {
            Toast.makeText(this, "Please log in again", Toast.LENGTH_SHORT).show()
            finish()
            return
        }

        if (selectedMonthYear.isEmpty()) {
            Toast.makeText(this, "Please select a month", Toast.LENGTH_SHORT).show()
            return
        }

        val minimumText = binding.edtMinimumGoal.text.toString().trim()
        val maximumText = binding.edtMaximumGoal.text.toString().trim()
        val categoryLimitText = binding.edtCategoryLimit.text.toString().trim()

        if (minimumText.isEmpty()) {
            binding.edtMinimumGoal.error = "Please enter a minimum goal"
            return
        }

        if (maximumText.isEmpty()) {
            binding.edtMaximumGoal.error = "Please enter a maximum goal"
            return
        }

        if (categoryLimitText.isEmpty()) {
            binding.edtCategoryLimit.error = "Please enter a category limit"
            return
        }

        val minimumGoal = minimumText.toDoubleOrNull()
        val maximumGoal = maximumText.toDoubleOrNull()
        val categoryLimitAmount = categoryLimitText.toDoubleOrNull()

        if (minimumGoal == null || minimumGoal < 0) {
            binding.edtMinimumGoal.error = "Please enter a valid minimum goal"
            return
        }

        if (maximumGoal == null || maximumGoal <= 0) {
            binding.edtMaximumGoal.error = "Please enter a valid maximum goal"
            return
        }

        if (categoryLimitAmount == null || categoryLimitAmount <= 0) {
            binding.edtCategoryLimit.error = "Please enter a valid category limit"
            return
        }

        if (minimumGoal > maximumGoal) {
            binding.edtMinimumGoal.error = "Minimum goal cannot be higher than maximum goal"
            binding.edtMaximumGoal.error = "Maximum goal must be higher than minimum goal"
            return
        }

        if (categories.isEmpty()) {
            Toast.makeText(
                this,
                "Please create a category before setting category limits",
                Toast.LENGTH_LONG
            ).show()
            return
        }

        val selectedCategoryPosition = binding.spinnerCategoryLimit.selectedItemPosition

        if (selectedCategoryPosition < 0 || selectedCategoryPosition >= categories.size) {
            Toast.makeText(this, "Please select a valid category", Toast.LENGTH_SHORT).show()
            return
        }

        val selectedCategory = categories[selectedCategoryPosition]

        val goal = BudgetGoal(
            userId = userId,
            minimumGoal = minimumGoal,
            maximumGoal = maximumGoal,
            monthYear = selectedMonthYear
        )

        val categoryBudgetLimit = CategoryBudgetLimit(
            userId = userId,
            categoryId = selectedCategory.categoryId,
            categoryName = selectedCategory.name,
            monthYear = selectedMonthYear,
            limitAmount = categoryLimitAmount
        )

        CoroutineScope(Dispatchers.IO).launch {
            val goalResult = database.budgetGoalDao().insertGoal(goal)

            val savedGoal = goal.copy(
                goalId = goalResult.toInt()
            )

            database.categoryBudgetLimitDao().insertCategoryBudgetLimit(categoryBudgetLimit)

            firebaseRepository.saveBudgetGoal(savedGoal)

            Log.d("PocketWize", "Budget goal saved locally and online with ID: $goalResult")
            Log.d("PocketWize", "Category budget limit saved locally")

            withContext(Dispatchers.Main) {
                Toast.makeText(
                    this@BudgetGoalsActivity,
                    "Budget goals and category limit saved",
                    Toast.LENGTH_SHORT
                ).show()

                binding.edtMinimumGoal.text.clear()
                binding.edtMaximumGoal.text.clear()
                binding.edtCategoryLimit.text.clear()

                loadSavedGoal()
                loadSavedCategoryLimits()
            }
        }
    }

    private fun loadSavedGoal() {
        val userId = sessionManager.getUserId()

        if (userId == -1) {
            binding.txtSavedGoal.text = "Please log in again."
            return
        }

        if (selectedMonthYear.isEmpty()) {
            binding.txtSavedGoal.text = "No month selected yet."
            return
        }

        CoroutineScope(Dispatchers.IO).launch {
            val goal = database.budgetGoalDao().getGoalForMonth(userId, selectedMonthYear)

            val goalText = if (goal == null) {
                "No goal saved for $selectedMonthYear yet."
            } else {
                "Month: ${goal.monthYear}\n" +
                        "Minimum Goal: R${String.format("%.2f", goal.minimumGoal)}\n" +
                        "Maximum Goal: R${String.format("%.2f", goal.maximumGoal)}"
            }

            withContext(Dispatchers.Main) {
                binding.txtSavedGoal.text = goalText
            }
        }
    }

    private fun loadSavedCategoryLimits() {
        val userId = sessionManager.getUserId()

        if (userId == -1) {
            binding.txtSavedCategoryLimits.text = "Please log in again."
            return
        }

        if (selectedMonthYear.isEmpty()) {
            binding.txtSavedCategoryLimits.text = "No month selected yet."
            return
        }

        CoroutineScope(Dispatchers.IO).launch {
            val limits = database.categoryBudgetLimitDao()
                .getLimitsForMonth(userId, selectedMonthYear)

            val limitsText = if (limits.isEmpty()) {
                "No category limits saved for $selectedMonthYear yet."
            } else {
                limits.joinToString(separator = "\n\n") { limit ->
                    "${limit.categoryName}\n" +
                            "Budget Limit: R${String.format("%.2f", limit.limitAmount)}"
                }
            }

            withContext(Dispatchers.Main) {
                binding.txtSavedCategoryLimits.text = limitsText
            }
        }
    }
}