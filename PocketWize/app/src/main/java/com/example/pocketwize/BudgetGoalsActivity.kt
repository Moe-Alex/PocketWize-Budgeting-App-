package com.example.pocketwize

import android.app.DatePickerDialog
import android.os.Bundle
import android.util.Log
import android.widget.ArrayAdapter
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.example.pocketwize.databinding.ActivityBudgetGoalsBinding
import com.example.pocketwize.firebase.FirebaseRepository
import com.example.pocketwize.model.Category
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

    private var selectedMonthYear: String = ""
    private var categories: List<Category> = emptyList()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        binding = ActivityBudgetGoalsBinding.inflate(layoutInflater)
        setContentView(binding.root)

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
        CoroutineScope(Dispatchers.IO).launch {
            try {
                categories = firebaseRepository.getCategories()

                val categoryNames = if (categories.isEmpty()) {
                    listOf("No categories available")
                } else {
                    categories.map { it.name }
                }

                withContext(Dispatchers.Main) {
                    val adapter = ArrayAdapter(
                        this@BudgetGoalsActivity,
                        android.R.layout.simple_spinner_item,
                        categoryNames
                    )

                    adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
                    binding.spinnerCategoryLimit.adapter = adapter

                    if (categories.isEmpty()) {
                        Toast.makeText(
                            this@BudgetGoalsActivity,
                            "Please create a category first",
                            Toast.LENGTH_LONG
                        ).show()
                    }
                }

                Log.d("PocketWize", "Categories loaded from Firebase: ${categories.size}")

            } catch (e: Exception) {
                Log.e("PocketWize", "Could not load categories from Firebase", e)

                withContext(Dispatchers.Main) {
                    Toast.makeText(
                        this@BudgetGoalsActivity,
                        "Could not load categories from Firebase: ${e.message}",
                        Toast.LENGTH_LONG
                    ).show()
                }
            }
        }
    }

    private fun saveGoals() {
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

        CoroutineScope(Dispatchers.IO).launch {
            try {
                firebaseRepository.saveBudgetGoal(
                    monthYear = selectedMonthYear,
                    minimumGoal = minimumGoal,
                    maximumGoal = maximumGoal
                )

                firebaseRepository.saveCategoryBudgetLimit(
                    category = selectedCategory,
                    monthYear = selectedMonthYear,
                    limitAmount = categoryLimitAmount
                )

                Log.d(
                    "PocketWize",
                    "Budget goal and category limit saved to Firebase for $selectedMonthYear"
                )

                withContext(Dispatchers.Main) {
                    Toast.makeText(
                        this@BudgetGoalsActivity,
                        "Budget goals and category limit saved online",
                        Toast.LENGTH_SHORT
                    ).show()

                    binding.edtMinimumGoal.text.clear()
                    binding.edtMaximumGoal.text.clear()
                    binding.edtCategoryLimit.text.clear()

                    loadSavedGoal()
                    loadSavedCategoryLimits()
                }

            } catch (e: Exception) {
                Log.e("PocketWize", "Could not save budget goals to Firebase", e)

                withContext(Dispatchers.Main) {
                    Toast.makeText(
                        this@BudgetGoalsActivity,
                        "Could not save budget goals: ${e.message}",
                        Toast.LENGTH_LONG
                    ).show()
                }
            }
        }
    }

    private fun loadSavedGoal() {
        if (selectedMonthYear.isEmpty()) {
            binding.txtSavedGoal.text = "No month selected yet."
            return
        }

        CoroutineScope(Dispatchers.IO).launch {
            try {
                val goal = firebaseRepository.getBudgetGoalForMonth(selectedMonthYear)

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

                Log.d("PocketWize", "Budget goal loaded from Firebase for $selectedMonthYear")

            } catch (e: Exception) {
                Log.e("PocketWize", "Could not load saved budget goal from Firebase", e)

                withContext(Dispatchers.Main) {
                    binding.txtSavedGoal.text = "Could not load saved goal from Firebase."
                }
            }
        }
    }

    private fun loadSavedCategoryLimits() {
        if (selectedMonthYear.isEmpty()) {
            binding.txtSavedCategoryLimits.text = "No month selected yet."
            return
        }

        CoroutineScope(Dispatchers.IO).launch {
            try {
                val limits = firebaseRepository.getCategoryLimitsForMonth(selectedMonthYear)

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

                Log.d("PocketWize", "Category limits loaded from Firebase for $selectedMonthYear")

            } catch (e: Exception) {
                Log.e("PocketWize", "Could not load category limits from Firebase", e)

                withContext(Dispatchers.Main) {
                    binding.txtSavedCategoryLimits.text =
                        "Could not load category limits from Firebase."
                }
            }
        }
    }
}