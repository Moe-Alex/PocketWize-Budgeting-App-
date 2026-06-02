package com.example.pocketwize

import android.app.DatePickerDialog
import android.content.ContentValues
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

                val totalSpent = firebaseRepository.getTotalSpentForPeriod(
                    selectedStartDate,
                    selectedEndDate
                )

                val categoryTotals = firebaseRepository.getCategoryTotalsForPeriod(
                    selectedStartDate,
                    selectedEndDate
                )

                val categories = firebaseRepository.getCategories()

                val startMonth = selectedStartDate.substring(0, 7)
                val endMonth = selectedEndDate.substring(0, 7)

                val selectedMonth = if (startMonth == endMonth) {
                    startMonth
                } else {
                    "$startMonth to $endMonth"
                }

                val startGoal = firebaseRepository.getBudgetGoalForMonth(startMonth)
                val endGoal = firebaseRepository.getBudgetGoalForMonth(endMonth)

                val minimumGoal = if (startMonth == endMonth) {
                    startGoal?.minimumGoal ?: 0.0
                } else {
                    ((startGoal?.minimumGoal ?: 0.0) + (endGoal?.minimumGoal ?: 0.0)) / 2
                }

                val maximumGoal = if (startMonth == endMonth) {
                    startGoal?.maximumGoal ?: 0.0
                } else {
                    ((startGoal?.maximumGoal ?: 0.0) + (endGoal?.maximumGoal ?: 0.0)) / 2
                }

                Log.d(
                    "PocketWize",
                    "Firebase report read successful. Online expenses found: ${expenses.size}"
                )

                val summaryText = buildSummaryText(expenses, totalSpent)
                val categoryTotalsText = buildCategoryTotalsText(categoryTotals)
                val progressText = buildGoalProgressText(
                    totalSpent,
                    minimumGoal,
                    maximumGoal,
                    selectedMonth
                )

                withContext(Dispatchers.Main) {
                    binding.txtReportSummary.text = summaryText
                    binding.txtCategoryTotals.text = categoryTotalsText
                    binding.txtGoalProgress.text = progressText

                    binding.spendingGoalsGraph.setGraphData(
                        categoryTotals,
                        minimumGoal,
                        maximumGoal,
                        selectedMonth
                    )

                    binding.txtSelectedCategoryGoal.text =
                        "Tap a category bar to view its spending and suggested goal range."

                    binding.spendingGoalsGraph.setOnCategoryClickListener { category ->
                        val categoryPercentage = if (totalSpent > 0.0) {
                            category.totalAmount / totalSpent
                        } else {
                            0.0
                        }

                        val categoryMinimumGoal = minimumGoal * categoryPercentage
                        val categoryMaximumGoal = maximumGoal * categoryPercentage

                        val categoryStatus = when {
                            minimumGoal <= 0.0 && maximumGoal <= 0.0 ->
                                "No goal has been set for this selected period."

                            category.totalAmount < categoryMinimumGoal ->
                                "This category is below its suggested goal range."

                            category.totalAmount in categoryMinimumGoal..categoryMaximumGoal ->
                                "This category is within its suggested goal range."

                            else ->
                                "This category is above its suggested goal range."
                        }

                        binding.txtSelectedCategoryGoal.text =
                            "Selected Category: ${category.categoryName}\n\n" +
                                    "Goal Period: $selectedMonth\n" +
                                    "Category Spending: R${String.format("%.2f", category.totalAmount)}\n\n" +
                                    "Period Minimum Goal: R${String.format("%.2f", minimumGoal)}\n" +
                                    "Period Maximum Goal: R${String.format("%.2f", maximumGoal)}\n\n" +
                                    "Suggested Category Minimum: R${String.format("%.2f", categoryMinimumGoal)}\n" +
                                    "Suggested Category Maximum: R${String.format("%.2f", categoryMaximumGoal)}\n\n" +
                                    "Status: $categoryStatus"
                    }

                    updateGoalProgressBar(totalSpent, maximumGoal)
                    buildExpenseBlocks(expenses, categories)
                }

            } catch (e: Exception) {
                Log.e("PocketWize", "Could not generate report from Firebase", e)

                withContext(Dispatchers.Main) {
                    Toast.makeText(
                        this@ReportsActivity,
                        "Could not load report from Firebase: ${e.message}",
                        Toast.LENGTH_LONG
                    ).show()

                    binding.txtReportSummary.text = "Could not load report from Firebase."
                    binding.txtCategoryTotals.text = "No category totals available."
                    binding.txtGoalProgress.text = "Could not load goal progress."
                    binding.progressGoalStatus.progress = 0
                    binding.layoutExpensesList.removeAllViews()
                }
            }
        }
    }

    private fun buildGoalProgressText(
        totalSpent: Double,
        minimumGoal: Double,
        maximumGoal: Double,
        selectedMonth: String
    ): String {
        if (minimumGoal <= 0.0 && maximumGoal <= 0.0) {
            return "Period: $selectedMonth\n\n" +
                    "No budget goal has been set for this selected period."
        }

        return when {
            totalSpent < minimumGoal -> {
                "Period: $selectedMonth\n\n" +
                        "You are below your minimum spending goal.\n\n" +
                        "Total spent: R${String.format("%.2f", totalSpent)}\n" +
                        "Minimum goal: R${String.format("%.2f", minimumGoal)}\n" +
                        "Maximum goal: R${String.format("%.2f", maximumGoal)}\n\n" +
                        "Status: You are spending less than your planned minimum."
            }

            totalSpent in minimumGoal..maximumGoal -> {
                "Period: $selectedMonth\n\n" +
                        "You are staying within your spending goals.\n\n" +
                        "Total spent: R${String.format("%.2f", totalSpent)}\n" +
                        "Minimum goal: R${String.format("%.2f", minimumGoal)}\n" +
                        "Maximum goal: R${String.format("%.2f", maximumGoal)}\n\n" +
                        "Status: Good progress. You are between your minimum and maximum goals."
            }

            else -> {
                "Period: $selectedMonth\n\n" +
                        "You are above your maximum spending goal.\n\n" +
                        "Total spent: R${String.format("%.2f", totalSpent)}\n" +
                        "Minimum goal: R${String.format("%.2f", minimumGoal)}\n" +
                        "Maximum goal: R${String.format("%.2f", maximumGoal)}\n\n" +
                        "Status: You have gone over your maximum goal."
            }
        }
    }

    private fun updateGoalProgressBar(totalSpent: Double, maximumGoal: Double) {
        if (maximumGoal <= 0.0) {
            binding.progressGoalStatus.progress = 0
            return
        }

        val progress = ((totalSpent / maximumGoal) * 100).toInt().coerceIn(0, 100)
        binding.progressGoalStatus.progress = progress
    }

    private fun buildSummaryText(
        expenses: List<Expense>,
        totalSpent: Double
    ): String {
        return if (expenses.isEmpty()) {
            "Period: $selectedStartDate to $selectedEndDate\n" +
                    "No expenses found for this selected period."
        } else {
            "Period: $selectedStartDate to $selectedEndDate\n" +
                    "Number of Expenses: ${expenses.size}\n" +
                    "Total Spent: R${String.format("%.2f", totalSpent)}"
        }
    }

    private fun buildCategoryTotalsText(
        categoryTotals: List<CategoryTotal>
    ): String {
        return if (categoryTotals.isEmpty()) {
            "No category totals found for this selected period."
        } else {
            categoryTotals.joinToString(separator = "\n") { item ->
                "${item.categoryName}: R${String.format("%.2f", item.totalAmount)}"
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