package com.example.pocketwize

import android.app.DatePickerDialog
import android.app.Dialog
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.ColorDrawable
import android.os.Bundle
import android.text.InputType
import android.util.Log
import android.view.Gravity
import android.view.View
import android.view.Window
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.example.pocketwize.databinding.ActivityBudgetGoalsBinding
import com.example.pocketwize.firebase.FirebaseRepository
import com.example.pocketwize.model.BudgetGoal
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
    private var currentGoal: BudgetGoal? = null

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
            saveMonthlyBudget()
        }

        binding.btnBackGoals.setOnClickListener {
            finish()
        }

        binding.btnEditMonthlyGoal.setOnClickListener {
            currentGoal?.let { goal ->
                showEditMonthlyGoalDialog(goal)
            }
        }

        binding.btnDeleteMonthlyGoal.setOnClickListener {
            currentGoal?.let { goal ->
                showDeleteMonthlyGoalDialog(goal)
            }
        }

        loadSavedGoal()
    }

    private fun showMonthPicker() {
        val calendar = Calendar.getInstance()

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
            calendar.get(Calendar.YEAR),
            calendar.get(Calendar.MONTH),
            1
        )

        datePickerDialog.setTitle("Select Budget Month")
        datePickerDialog.show()
    }

    private fun saveMonthlyBudget() {
        if (selectedMonthYear.isEmpty()) {
            Toast.makeText(this, "Please select a month", Toast.LENGTH_SHORT).show()
            return
        }

        val minimumText = binding.edtMinimumGoal.text.toString().trim()
        val maximumText = binding.edtMaximumGoal.text.toString().trim()

        if (minimumText.isEmpty()) {
            binding.edtMinimumGoal.error = "Please enter a minimum monthly goal"
            return
        }

        if (maximumText.isEmpty()) {
            binding.edtMaximumGoal.error = "Please enter a maximum monthly goal"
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

        CoroutineScope(Dispatchers.IO).launch {
            try {
                firebaseRepository.saveBudgetGoal(
                    monthYear = selectedMonthYear,
                    minimumGoal = minimumGoal,
                    maximumGoal = maximumGoal
                )

                Log.d("PocketWize", "Monthly budget saved for $selectedMonthYear")

                withContext(Dispatchers.Main) {
                    Toast.makeText(
                        this@BudgetGoalsActivity,
                        "Monthly budget saved",
                        Toast.LENGTH_SHORT
                    ).show()

                    binding.edtMinimumGoal.text.clear()
                    binding.edtMaximumGoal.text.clear()

                    loadSavedGoal()
                }

            } catch (e: Exception) {
                Log.e("PocketWize", "Could not save monthly budget", e)

                withContext(Dispatchers.Main) {
                    Toast.makeText(
                        this@BudgetGoalsActivity,
                        "Could not save monthly budget: ${e.message}",
                        Toast.LENGTH_LONG
                    ).show()
                }
            }
        }
    }

    private fun loadSavedGoal() {
        if (selectedMonthYear.isEmpty()) {
            binding.txtSavedGoal.text = "No month selected yet."
            binding.layoutSavedGoalButtons.visibility = View.GONE
            return
        }

        CoroutineScope(Dispatchers.IO).launch {
            try {
                val goal = firebaseRepository.getBudgetGoalForMonth(selectedMonthYear)
                currentGoal = goal

                val goalText = if (goal == null) {
                    "No monthly budget saved for $selectedMonthYear yet."
                } else {
                    "Month: ${goal.monthYear}\n" +
                            "Minimum Goal: R${String.format("%.2f", goal.minimumGoal)}\n" +
                            "Maximum Goal: R${String.format("%.2f", goal.maximumGoal)}"
                }

                withContext(Dispatchers.Main) {
                    binding.txtSavedGoal.text = goalText
                    binding.layoutSavedGoalButtons.visibility = if (goal == null) {
                        View.GONE
                    } else {
                        View.VISIBLE
                    }
                }

            } catch (e: Exception) {
                Log.e("PocketWize", "Could not load monthly budget", e)

                withContext(Dispatchers.Main) {
                    binding.txtSavedGoal.text = "Could not load saved monthly budget."
                    binding.layoutSavedGoalButtons.visibility = View.GONE
                }
            }
        }
    }

    private fun showEditMonthlyGoalDialog(goal: BudgetGoal) {
        val dialog = Dialog(this)
        dialog.requestWindowFeature(Window.FEATURE_NO_TITLE)

        val container = LinearLayout(this)
        container.orientation = LinearLayout.VERTICAL
        container.setBackgroundResource(R.drawable.bg_dashboard_card)
        container.setPadding(dpToPx(24), dpToPx(24), dpToPx(24), dpToPx(24))

        val title = createDialogTitle("Edit Monthly Budget")
        val subtitle = createDialogSubtitle("Update your minimum and maximum goal for ${goal.monthYear}.")

        val minimumInput = createDialogInput("Minimum goal")
        minimumInput.inputType = InputType.TYPE_CLASS_NUMBER or InputType.TYPE_NUMBER_FLAG_DECIMAL
        minimumInput.setText(goal.minimumGoal.toString())

        val maximumInput = createDialogInput("Maximum goal")
        maximumInput.inputType = InputType.TYPE_CLASS_NUMBER or InputType.TYPE_NUMBER_FLAG_DECIMAL
        maximumInput.setText(goal.maximumGoal.toString())

        val buttonRow = createDialogButtonRow()
        val cancelButton = createDialogActionButton("Cancel")
        val saveButton = createDialogActionButton("Save")

        cancelButton.setOnClickListener {
            dialog.dismiss()
        }

        saveButton.setOnClickListener {
            val newMinimum = minimumInput.text.toString().trim().toDoubleOrNull()
            val newMaximum = maximumInput.text.toString().trim().toDoubleOrNull()

            if (newMinimum == null || newMinimum < 0) {
                Toast.makeText(this, "Please enter a valid minimum goal", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            if (newMaximum == null || newMaximum <= 0) {
                Toast.makeText(this, "Please enter a valid maximum goal", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            if (newMinimum > newMaximum) {
                Toast.makeText(this, "Minimum goal cannot be higher than maximum goal", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            updateMonthlyGoal(goal.monthYear, newMinimum, newMaximum)
            dialog.dismiss()
        }

        buttonRow.addView(cancelButton)
        buttonRow.addView(saveButton)

        container.addView(title)
        container.addView(subtitle)
        container.addView(minimumInput)
        container.addView(maximumInput)
        container.addView(buttonRow)

        dialog.setContentView(container)
        dialog.window?.setBackgroundDrawable(ColorDrawable(Color.TRANSPARENT))

        dialog.show()

        val width = (resources.displayMetrics.widthPixels * 0.88).toInt()
        dialog.window?.setLayout(width, LinearLayout.LayoutParams.WRAP_CONTENT)
    }

    private fun updateMonthlyGoal(monthYear: String, minimumGoal: Double, maximumGoal: Double) {
        CoroutineScope(Dispatchers.IO).launch {
            try {
                firebaseRepository.saveBudgetGoal(
                    monthYear = monthYear,
                    minimumGoal = minimumGoal,
                    maximumGoal = maximumGoal
                )

                Log.d("PocketWize", "Monthly budget updated for $monthYear")

                withContext(Dispatchers.Main) {
                    Toast.makeText(
                        this@BudgetGoalsActivity,
                        "Monthly budget updated",
                        Toast.LENGTH_SHORT
                    ).show()

                    loadSavedGoal()
                }

            } catch (e: Exception) {
                Log.e("PocketWize", "Could not update monthly budget", e)

                withContext(Dispatchers.Main) {
                    Toast.makeText(
                        this@BudgetGoalsActivity,
                        "Could not update monthly budget: ${e.message}",
                        Toast.LENGTH_LONG
                    ).show()
                }
            }
        }
    }

    private fun showDeleteMonthlyGoalDialog(goal: BudgetGoal) {
        val dialog = Dialog(this)
        dialog.requestWindowFeature(Window.FEATURE_NO_TITLE)

        val container = LinearLayout(this)
        container.orientation = LinearLayout.VERTICAL
        container.setBackgroundResource(R.drawable.bg_dashboard_card)
        container.setPadding(dpToPx(24), dpToPx(24), dpToPx(24), dpToPx(24))

        val title = createDialogTitle("Delete Monthly Budget")

        val message = TextView(this)
        message.text =
            "Are you sure you want to delete the monthly budget for ${goal.monthYear}?\n\n" +
                    "This will remove the minimum and maximum goal for this month."
        message.setTextColor(getColor(R.color.pocket_text))
        message.textSize = 16f
        message.setPadding(0, dpToPx(12), 0, dpToPx(24))

        val buttonRow = createDialogButtonRow()
        val cancelButton = createDialogActionButton("Cancel")
        val deleteButton = createDialogActionButton("Delete")

        cancelButton.setOnClickListener {
            dialog.dismiss()
        }

        deleteButton.setOnClickListener {
            deleteMonthlyGoal(goal.monthYear)
            dialog.dismiss()
        }

        buttonRow.addView(cancelButton)
        buttonRow.addView(deleteButton)

        container.addView(title)
        container.addView(message)
        container.addView(buttonRow)

        dialog.setContentView(container)
        dialog.window?.setBackgroundDrawable(ColorDrawable(Color.TRANSPARENT))

        dialog.show()

        val width = (resources.displayMetrics.widthPixels * 0.88).toInt()
        dialog.window?.setLayout(width, LinearLayout.LayoutParams.WRAP_CONTENT)
    }

    private fun deleteMonthlyGoal(monthYear: String) {
        CoroutineScope(Dispatchers.IO).launch {
            try {
                firebaseRepository.deleteBudgetGoal(monthYear)

                Log.d("PocketWize", "Monthly budget deleted for $monthYear")

                withContext(Dispatchers.Main) {
                    Toast.makeText(
                        this@BudgetGoalsActivity,
                        "Monthly budget deleted",
                        Toast.LENGTH_SHORT
                    ).show()

                    loadSavedGoal()
                }

            } catch (e: Exception) {
                Log.e("PocketWize", "Could not delete monthly budget", e)

                withContext(Dispatchers.Main) {
                    Toast.makeText(
                        this@BudgetGoalsActivity,
                        "Could not delete monthly budget: ${e.message}",
                        Toast.LENGTH_LONG
                    ).show()
                }
            }
        }
    }

    private fun createDialogTitle(text: String): TextView {
        val title = TextView(this)
        title.text = text
        title.setTextColor(getColor(R.color.pocket_text))
        title.textSize = 24f
        title.setTypeface(null, Typeface.BOLD)

        return title
    }

    private fun createDialogSubtitle(text: String): TextView {
        val subtitle = TextView(this)
        subtitle.text = text
        subtitle.setTextColor(getColor(R.color.pocket_hint))
        subtitle.textSize = 15f
        subtitle.setPadding(0, dpToPx(8), 0, dpToPx(18))

        return subtitle
    }

    private fun createDialogInput(hint: String): EditText {
        val editText = EditText(this)
        editText.hint = hint
        editText.textSize = 17f
        editText.setTextColor(getColor(R.color.pocket_text))
        editText.setHintTextColor(getColor(R.color.pocket_hint))
        editText.backgroundTintList = android.content.res.ColorStateList.valueOf(
            getColor(R.color.pocket_line)
        )
        editText.setPadding(dpToPx(8), dpToPx(14), dpToPx(8), dpToPx(8))

        val params = LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT,
            LinearLayout.LayoutParams.WRAP_CONTENT
        )
        params.setMargins(0, dpToPx(12), 0, 0)
        editText.layoutParams = params

        return editText
    }

    private fun createDialogButtonRow(): LinearLayout {
        val buttonRow = LinearLayout(this)
        buttonRow.orientation = LinearLayout.HORIZONTAL
        buttonRow.gravity = Gravity.CENTER
        buttonRow.weightSum = 2f
        buttonRow.setPadding(0, dpToPx(22), 0, 0)

        return buttonRow
    }

    private fun createDialogActionButton(buttonText: String): Button {
        val button = Button(this)
        button.text = buttonText
        button.isAllCaps = false
        button.setTextColor(getColor(R.color.white))
        button.textSize = 15f
        button.setTypeface(null, Typeface.BOLD)
        button.setBackgroundResource(R.drawable.bg_teal_button)

        val params = LinearLayout.LayoutParams(
            0,
            dpToPx(52),
            1f
        )
        params.setMargins(dpToPx(5), 0, dpToPx(5), 0)
        button.layoutParams = params

        return button
    }

    private fun dpToPx(dp: Int): Int {
        return (dp * resources.displayMetrics.density).toInt()
    }
}