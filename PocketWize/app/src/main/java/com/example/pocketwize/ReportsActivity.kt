package com.example.pocketwize

import android.app.DatePickerDialog
import android.content.ContentValues
import android.content.res.ColorStateList
import android.graphics.Typeface
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.MediaStore
import android.util.Log
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.example.pocketwize.databinding.ActivityReportsBinding
import com.example.pocketwize.firebase.FirebaseRepository
import com.example.pocketwize.model.Category
import com.example.pocketwize.model.CategoryTotal
import com.example.pocketwize.model.Expense
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.Calendar
import kotlin.math.abs

class ReportsActivity : AppCompatActivity() {

    private lateinit var firebaseRepository: FirebaseRepository
    private lateinit var binding: ActivityReportsBinding

    private var selectedStartDate: String = ""
    private var selectedEndDate: String = ""

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        binding = ActivityReportsBinding.inflate(layoutInflater)
        setContentView(binding.root)

        firebaseRepository = FirebaseRepository()

        binding.btnSelectReportStartDate.setOnClickListener {
            showDatePicker(isStartDate = true)
        }

        binding.btnSelectReportEndDate.setOnClickListener {
            showDatePicker(isStartDate = false)
        }

        binding.btnGenerateReport.setOnClickListener {
            generateReport()
        }

        binding.btnBackReports.setOnClickListener {
            finish()
        }
    }

    private fun showDatePicker(isStartDate: Boolean) {
        val calendar = Calendar.getInstance()

        val year = calendar.get(Calendar.YEAR)
        val month = calendar.get(Calendar.MONTH)
        val day = calendar.get(Calendar.DAY_OF_MONTH)

        val datePicker = DatePickerDialog(
            this,
            { _, selectedYear, selectedMonth, selectedDay ->
                val selectedDate = String.format(
                    "%04d-%02d-%02d",
                    selectedYear,
                    selectedMonth + 1,
                    selectedDay
                )

                if (isStartDate) {
                    selectedStartDate = selectedDate
                    binding.txtReportStartDate.text = "Start date: $selectedStartDate"
                } else {
                    selectedEndDate = selectedDate
                    binding.txtReportEndDate.text = "End date: $selectedEndDate"
                }
            },
            year,
            month,
            day
        )

        datePicker.show()
    }

    private fun generateReport() {
        if (selectedStartDate.isEmpty()) {
            Toast.makeText(this, "Please select a start date", Toast.LENGTH_SHORT).show()
            return
        }

        if (selectedEndDate.isEmpty()) {
            Toast.makeText(this, "Please select an end date", Toast.LENGTH_SHORT).show()
            return
        }

        if (selectedStartDate > selectedEndDate) {
            Toast.makeText(this, "Start date cannot be after end date", Toast.LENGTH_SHORT).show()
            return
        }

        CoroutineScope(Dispatchers.IO).launch {
            try {
                val expenses = firebaseRepository.getExpensesForPeriod(
                    selectedStartDate,
                    selectedEndDate
                )

                val totalSpent = expenses.sumOf { it.amount }
                val categoryTotals = buildCategoryTotalsFromExpenses(expenses)
                val categories = firebaseRepository.getCategories()

                val startMonth = selectedStartDate.substring(0, 7)
                val endMonth = selectedEndDate.substring(0, 7)
                val selectedPeriod = "$selectedStartDate to $selectedEndDate"

                val minimumGoal = getGoalValueForSelectedPeriod(
                    startMonth = startMonth,
                    endMonth = endMonth,
                    isMinimumGoal = true
                )

                val maximumGoal = getGoalValueForSelectedPeriod(
                    startMonth = startMonth,
                    endMonth = endMonth,
                    isMinimumGoal = false
                )

                val summaryText = buildSummaryText(expenses, totalSpent)
                val categoryTotalsText = buildCategoryTotalsText(categoryTotals)

                val goalProgressText = buildGoalProgressText(
                    totalSpent = totalSpent,
                    minimumGoal = minimumGoal,
                    maximumGoal = maximumGoal,
                    selectedPeriod = selectedPeriod
                )

                val progressPercentage = calculateGoalProgressPercentage(
                    totalSpent = totalSpent,
                    maximumGoal = maximumGoal
                )

                Log.d(
                    "PocketWize",
                    "Firebase report loaded. Expenses=${expenses.size}, Total=R$totalSpent, MinGoal=R$minimumGoal, MaxGoal=R$maximumGoal"
                )

                withContext(Dispatchers.Main) {
                    binding.txtReportSummary.text = summaryText
                    binding.txtCategoryTotals.text = categoryTotalsText
                    binding.txtGoalProgress.text = goalProgressText

                    updateGoalProgressVisual(
                        totalSpent = totalSpent,
                        minimumGoal = minimumGoal,
                        maximumGoal = maximumGoal,
                        progressPercentage = progressPercentage
                    )

                    binding.spendingGoalsGraph.setGraphData(
                        totals = categoryTotals,
                        minGoal = minimumGoal,
                        maxGoal = maximumGoal,
                        period = selectedPeriod
                    )

                    binding.txtSelectedCategoryGoal.text =
                        "Tap a category bar to view how that category contributes to your selected period spending."

                    binding.spendingGoalsGraph.setOnCategoryClickListener { category ->
                        binding.txtSelectedCategoryGoal.text =
                            buildSelectedCategoryText(
                                category = category,
                                totalSpent = totalSpent,
                                minimumGoal = minimumGoal,
                                maximumGoal = maximumGoal,
                                selectedPeriod = selectedPeriod
                            )
                    }

                    buildExpenseBlocks(expenses, categories)
                }

            } catch (e: Exception) {
                Log.e("PocketWize", "Could not generate report from Firebase", e)

                withContext(Dispatchers.Main) {
                    Toast.makeText(
                        this@ReportsActivity,
                        "Could not load report: ${e.message}",
                        Toast.LENGTH_LONG
                    ).show()

                    binding.txtReportSummary.text = "Could not load report."
                    binding.txtCategoryTotals.text = "No category totals available."
                    binding.txtGoalProgress.text = "Could not load goal progress."
                    binding.txtGoalProgressStatus.text = "REPORT ERROR"
                    binding.txtGoalProgressPercent.text = "0% of maximum goal used"
                    binding.txtGoalProgressStartLabel.text = "R0"
                    binding.txtGoalProgressEndLabel.text = "Max goal: R0"
                    binding.progressGoalStatus.progress = 0
                    binding.layoutExpensesList.removeAllViews()
                }
            }
        }
    }

    private suspend fun getGoalValueForSelectedPeriod(
        startMonth: String,
        endMonth: String,
        isMinimumGoal: Boolean
    ): Double {
        val startGoal = firebaseRepository.getBudgetGoalForMonth(startMonth)

        if (startMonth == endMonth) {
            return if (isMinimumGoal) {
                startGoal?.minimumGoal ?: 0.0
            } else {
                startGoal?.maximumGoal ?: 0.0
            }
        }

        val endGoal = firebaseRepository.getBudgetGoalForMonth(endMonth)

        val startValue = if (isMinimumGoal) {
            startGoal?.minimumGoal ?: 0.0
        } else {
            startGoal?.maximumGoal ?: 0.0
        }

        val endValue = if (isMinimumGoal) {
            endGoal?.minimumGoal ?: 0.0
        } else {
            endGoal?.maximumGoal ?: 0.0
        }

        return when {
            startValue > 0.0 && endValue > 0.0 -> (startValue + endValue) / 2.0
            startValue > 0.0 -> startValue
            endValue > 0.0 -> endValue
            else -> 0.0
        }
    }

    private fun buildCategoryTotalsFromExpenses(
        expenses: List<Expense>
    ): List<CategoryTotal> {
        return expenses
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

    private fun buildSelectedCategoryText(
        category: CategoryTotal,
        totalSpent: Double,
        minimumGoal: Double,
        maximumGoal: Double,
        selectedPeriod: String
    ): String {
        val categoryShare = if (totalSpent > 0.0) {
            category.totalAmount / totalSpent
        } else {
            0.0
        }

        val percentageText = if (totalSpent > 0.0) {
            String.format("%.1f", categoryShare * 100)
        } else {
            "0.0"
        }

        val categoryStatus = when {
            totalSpent <= 0.0 ->
                "No spending was recorded for this selected period."

            minimumGoal <= 0.0 && maximumGoal <= 0.0 ->
                "This category contributed $percentageText% of total spending. No goals have been set for this period yet."

            totalSpent < minimumGoal ->
                "This category contributed $percentageText% of total spending while the overall spending is below the minimum goal."

            totalSpent in minimumGoal..maximumGoal ->
                "This category contributed $percentageText% of total spending while the overall spending is within the goal range."

            else ->
                "This category contributed $percentageText% of total spending while the overall spending is above the maximum goal."
        }

        return "Selected Category: ${category.categoryName}\n\n" +
                "Selected Period: $selectedPeriod\n" +
                "Category Spending: R${String.format("%.2f", category.totalAmount)}\n" +
                "Share of Total Spending: $percentageText%\n\n" +
                "Overall Minimum Goal: R${String.format("%.2f", minimumGoal)}\n" +
                "Overall Maximum Goal: R${String.format("%.2f", maximumGoal)}\n\n" +
                "Status: $categoryStatus"
    }

    private fun buildGoalProgressText(
        totalSpent: Double,
        minimumGoal: Double,
        maximumGoal: Double,
        selectedPeriod: String
    ): String {
        if (minimumGoal <= 0.0 && maximumGoal <= 0.0) {
            return "Selected Period: $selectedPeriod\n\n" +
                    "No minimum or maximum spending goal has been saved for this period.\n\n" +
                    "Set a monthly budget first so PocketWize can compare your spending against your goals."
        }

        val differenceFromMinimum = minimumGoal - totalSpent
        val differenceFromMaximum = totalSpent - maximumGoal

        return when {
            totalSpent < minimumGoal -> {
                "Selected Period: $selectedPeriod\n\n" +
                        "Total Spent: R${String.format("%.2f", totalSpent)}\n" +
                        "Minimum Goal: R${String.format("%.2f", minimumGoal)}\n" +
                        "Maximum Goal: R${String.format("%.2f", maximumGoal)}\n\n" +
                        "You are R${String.format("%.2f", abs(differenceFromMinimum))} below your minimum spending goal."
            }

            totalSpent in minimumGoal..maximumGoal -> {
                "Selected Period: $selectedPeriod\n\n" +
                        "Total Spent: R${String.format("%.2f", totalSpent)}\n" +
                        "Minimum Goal: R${String.format("%.2f", minimumGoal)}\n" +
                        "Maximum Goal: R${String.format("%.2f", maximumGoal)}\n\n" +
                        "Good progress. Your spending is between your minimum and maximum goals."
            }

            else -> {
                "Selected Period: $selectedPeriod\n\n" +
                        "Total Spent: R${String.format("%.2f", totalSpent)}\n" +
                        "Minimum Goal: R${String.format("%.2f", minimumGoal)}\n" +
                        "Maximum Goal: R${String.format("%.2f", maximumGoal)}\n\n" +
                        "You are R${String.format("%.2f", abs(differenceFromMaximum))} over your maximum spending goal."
            }
        }
    }

    private fun calculateGoalProgressPercentage(
        totalSpent: Double,
        maximumGoal: Double
    ): Int {
        if (maximumGoal <= 0.0) {
            return 0
        }

        return ((totalSpent / maximumGoal) * 100).toInt().coerceIn(0, 100)
    }

    private fun updateGoalProgressVisual(
        totalSpent: Double,
        minimumGoal: Double,
        maximumGoal: Double,
        progressPercentage: Int
    ) {
        binding.progressGoalStatus.progress = progressPercentage

        binding.txtGoalProgressStartLabel.text = "R0"
        binding.txtGoalProgressEndLabel.text =
            "Max goal: R${String.format("%.2f", maximumGoal)}"

        if (minimumGoal <= 0.0 && maximumGoal <= 0.0) {
            binding.txtGoalProgressStatus.text = "NO GOAL SET"
            binding.txtGoalProgressPercent.text = "0% of maximum goal used"
            binding.progressGoalStatus.progress = 0
            binding.progressGoalStatus.progressTintList = ColorStateList.valueOf(
                getColor(R.color.pocket_hint)
            )
            return
        }

        binding.txtGoalProgressPercent.text =
            "$progressPercentage% of maximum goal used"

        when {
            totalSpent < minimumGoal -> {
                binding.txtGoalProgressStatus.text = "BELOW MINIMUM"
                binding.progressGoalStatus.progressTintList = ColorStateList.valueOf(
                    getColor(R.color.pocket_dark_blue)
                )
            }

            totalSpent in minimumGoal..maximumGoal -> {
                binding.txtGoalProgressStatus.text = "WITHIN GOAL RANGE"
                binding.progressGoalStatus.progressTintList = ColorStateList.valueOf(
                    getColor(R.color.pocket_teal)
                )
            }

            else -> {
                binding.txtGoalProgressStatus.text = "ABOVE MAXIMUM"
                binding.progressGoalStatus.progressTintList = ColorStateList.valueOf(
                    getColor(android.R.color.holo_red_dark)
                )
            }
        }
    }

    private fun buildSummaryText(
        expenses: List<Expense>,
        totalSpent: Double
    ): String {
        return if (expenses.isEmpty()) {
            "Selected Period: $selectedStartDate to $selectedEndDate\n" +
                    "No expenses found for this selected period."
        } else {
            val averageExpense = totalSpent / expenses.size

            "Selected Period: $selectedStartDate to $selectedEndDate\n" +
                    "Expenses Logged: ${expenses.size}\n" +
                    "Total Spent: R${String.format("%.2f", totalSpent)}\n" +
                    "Average Expense: R${String.format("%.2f", averageExpense)}"
        }
    }

    private fun buildCategoryTotalsText(
        categoryTotals: List<CategoryTotal>
    ): String {
        return if (categoryTotals.isEmpty()) {
            "No category totals found for this selected period."
        } else {
            categoryTotals.joinToString(separator = "\n\n") { item ->
                "${item.categoryName}\n" +
                        "Amount Spent: R${String.format("%.2f", item.totalAmount)}"
            }
        }
    }

    private fun buildExpenseBlocks(
        expenses: List<Expense>,
        categories: List<Category>
    ) {
        binding.layoutExpensesList.removeAllViews()

        if (expenses.isEmpty()) {
            val emptyText = TextView(this)
            emptyText.text = "No expenses found for this selected period."
            emptyText.setTextColor(getColor(R.color.pocket_text))
            emptyText.textSize = 16f
            emptyText.setPadding(dpToPx(18), dpToPx(18), dpToPx(18), dpToPx(18))
            emptyText.setBackgroundResource(R.drawable.bg_form_card)

            binding.layoutExpensesList.addView(emptyText)
            return
        }

        expenses.forEach { expense ->
            val categoryName = if (expense.categoryName.isNotEmpty()) {
                expense.categoryName
            } else {
                categories.firstOrNull {
                    it.categoryId == expense.categoryId
                }?.name ?: "Unknown Category"
            }

            val expenseBlock = LinearLayout(this)
            expenseBlock.orientation = LinearLayout.VERTICAL
            expenseBlock.setBackgroundResource(R.drawable.bg_form_card)
            expenseBlock.setPadding(dpToPx(18), dpToPx(18), dpToPx(18), dpToPx(18))

            val blockParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            )
            blockParams.setMargins(0, 0, 0, dpToPx(22))
            expenseBlock.layoutParams = blockParams

            val receiptStatus = if (expense.photoUri.isNullOrEmpty()) {
                "No photo attached"
            } else {
                "Photo attached"
            }

            expenseBlock.addView(createReportLine("Date: ${expense.date}", false))
            expenseBlock.addView(createReportLine("Category: $categoryName", false))
            expenseBlock.addView(
                createReportLine(
                    "Amount: R${String.format("%.2f", expense.amount)}",
                    true
                )
            )
            expenseBlock.addView(createReportLine("Time: ${expense.startTime} - ${expense.endTime}", false))
            expenseBlock.addView(createReportLine("Description: ${expense.description}", false))
            expenseBlock.addView(createReportLine("Receipt: $receiptStatus", false))

            if (!expense.photoUri.isNullOrEmpty()) {
                val downloadButton = Button(this)
                downloadButton.text = "Download Receipt"
                downloadButton.isAllCaps = false
                downloadButton.setTextColor(getColor(R.color.white))
                downloadButton.textSize = 15f
                downloadButton.setTypeface(null, Typeface.BOLD)
                downloadButton.setBackgroundResource(R.drawable.bg_teal_button)

                val buttonParams = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    dpToPx(56)
                )
                buttonParams.setMargins(0, dpToPx(18), 0, 0)
                downloadButton.layoutParams = buttonParams

                downloadButton.setOnClickListener {
                    val uri = Uri.parse(expense.photoUri)
                    downloadReceiptPhoto(uri, expense)
                }

                expenseBlock.addView(downloadButton)
            }

            binding.layoutExpensesList.addView(expenseBlock)
        }
    }

    private fun createReportLine(textValue: String, isImportant: Boolean): TextView {
        val textView = TextView(this)

        textView.text = textValue
        textView.setTextColor(getColor(R.color.pocket_text))
        textView.textSize = if (isImportant) 17f else 16f
        textView.setLineSpacing(5f, 1f)

        if (isImportant) {
            textView.setTypeface(null, Typeface.BOLD)
            textView.setTextColor(getColor(R.color.pocket_teal))
        }

        val params = LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT,
            LinearLayout.LayoutParams.WRAP_CONTENT
        )
        params.setMargins(0, 0, 0, dpToPx(5))
        textView.layoutParams = params

        return textView
    }

    private fun downloadReceiptPhoto(photoUri: Uri, expense: Expense) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) {
            Toast.makeText(
                this,
                "Receipt download is supported on Android 10 or newer in this app.",
                Toast.LENGTH_LONG
            ).show()
            return
        }

        try {
            val fileName =
                "PocketWize_Receipt_${expense.expenseId}_${System.currentTimeMillis()}.jpg"

            val values = ContentValues().apply {
                put(MediaStore.Images.Media.DISPLAY_NAME, fileName)
                put(MediaStore.Images.Media.MIME_TYPE, "image/jpeg")
                put(MediaStore.Images.Media.RELATIVE_PATH, "Pictures/PocketWize")
                put(MediaStore.Images.Media.IS_PENDING, 1)
            }

            val resolver = contentResolver

            val savedImageUri = resolver.insert(
                MediaStore.Images.Media.EXTERNAL_CONTENT_URI,
                values
            )

            if (savedImageUri == null) {
                Toast.makeText(this, "Could not create receipt file", Toast.LENGTH_SHORT).show()
                return
            }

            resolver.openInputStream(photoUri).use { inputStream ->
                resolver.openOutputStream(savedImageUri).use { outputStream ->
                    if (inputStream == null || outputStream == null) {
                        Toast.makeText(this, "Could not download receipt", Toast.LENGTH_SHORT).show()
                        return
                    }

                    inputStream.copyTo(outputStream)
                }
            }

            values.clear()
            values.put(MediaStore.Images.Media.IS_PENDING, 0)
            resolver.update(savedImageUri, values, null, null)

            Toast.makeText(
                this,
                "Receipt downloaded to Pictures/PocketWize",
                Toast.LENGTH_LONG
            ).show()

        } catch (e: Exception) {
            Log.e("PocketWize", "Could not download receipt photo", e)

            Toast.makeText(
                this,
                "Could not download receipt photo",
                Toast.LENGTH_LONG
            ).show()
        }
    }

    private fun dpToPx(dp: Int): Int {
        return (dp * resources.displayMetrics.density).toInt()
    }
}