package com.example.pocketwize

import android.app.DatePickerDialog
import android.os.Bundle
import android.util.Log
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.example.pocketwize.data.PocketWizeDatabase
import com.example.pocketwize.databinding.ActivityBudgetGoalsBinding
import com.example.pocketwize.model.BudgetGoal
import com.example.pocketwize.utils.SessionManager
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import com.example.pocketwize.firebase.FirebaseRepository

class BudgetGoalsActivity : AppCompatActivity() {

    private lateinit var firebaseRepository: FirebaseRepository
    private lateinit var binding: ActivityBudgetGoalsBinding
    private lateinit var database: PocketWizeDatabase
    private lateinit var sessionManager: SessionManager

    private var selectedMonthYear: String = ""

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        binding = ActivityBudgetGoalsBinding.inflate(layoutInflater)
        setContentView(binding.root)

        database = PocketWizeDatabase.getDatabase(this)
        sessionManager = SessionManager(this)
        firebaseRepository = FirebaseRepository()

        // Default to the current month, but the user can change it.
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

        loadSavedGoal()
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

                loadSavedGoal()
            },
            year,
            month,
            1
        )

        datePickerDialog.setTitle("Select Goal Month")
        datePickerDialog.show()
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

        if (minimumText.isEmpty()) {
            binding.edtMinimumGoal.error = "Please enter a minimum goal"
            return
        }

        if (maximumText.isEmpty()) {
            binding.edtMaximumGoal.error = "Please enter a maximum goal"
            return
        }

        val minimumGoal = minimumText.toDoubleOrNull()
        val maximumGoal = maximumText.toDoubleOrNull()

        if (minimumGoal == null || minimumGoal < 0) {
            binding.edtMinimumGoal.error = "Please enter a valid minimum goal"
            return
        }

        if (maximumGoal == null || maximumGoal <= 0) {
            binding.edtMaximumGoal.error = "Please enter a valid maximum goal"
            return
        }

        if (minimumGoal > maximumGoal) {
            binding.edtMinimumGoal.error = "Minimum goal cannot be higher than maximum goal"
            binding.edtMaximumGoal.error = "Maximum goal must be higher than minimum goal"
            return
        }

        val goal = BudgetGoal(
            userId = userId,
            minimumGoal = minimumGoal,
            maximumGoal = maximumGoal,
            monthYear = selectedMonthYear
        )

        CoroutineScope(Dispatchers.IO).launch {
            val result = database.budgetGoalDao().insertGoal(goal)

            val savedGoal = goal.copy(
                goalId = result.toInt()
            )

            firebaseRepository.saveBudgetGoal(savedGoal)

            Log.d("PocketWize", "Budget goal saved locally and online with ID: $result")

            withContext(Dispatchers.Main) {
                Toast.makeText(
                    this@BudgetGoalsActivity,
                    "Budget goals saved",
                    Toast.LENGTH_SHORT
                ).show()

                binding.edtMinimumGoal.text.clear()
                binding.edtMaximumGoal.text.clear()

                loadSavedGoal()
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
}