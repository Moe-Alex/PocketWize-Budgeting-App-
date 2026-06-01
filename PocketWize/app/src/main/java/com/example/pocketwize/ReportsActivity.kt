package com.example.pocketwize

import android.app.DatePickerDialog
import android.content.ContentValues
import android.graphics.Typeface
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.MediaStore
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.example.pocketwize.data.PocketWizeDatabase
import com.example.pocketwize.databinding.ActivityReportsBinding
import com.example.pocketwize.model.Category
import com.example.pocketwize.model.CategoryTotal
import com.example.pocketwize.model.Expense
import com.example.pocketwize.utils.SessionManager
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.Calendar
import android.util.Log
import com.example.pocketwize.firebase.FirebaseRepository

class ReportsActivity : AppCompatActivity() {

    private lateinit var firebaseRepository: FirebaseRepository
    private lateinit var binding: ActivityReportsBinding
    private lateinit var database: PocketWizeDatabase
    private lateinit var sessionManager: SessionManager

    private var selectedStartDate: String = ""
    private var selectedEndDate: String = ""

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        binding = ActivityReportsBinding.inflate(layoutInflater)
        setContentView(binding.root)

        database = PocketWizeDatabase.getDatabase(this)
        sessionManager = SessionManager(this)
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
        val userId = sessionManager.getUserId()

        if (userId == -1) {
            Toast.makeText(this, "Please log in again", Toast.LENGTH_SHORT).show()
            finish()
            return
        }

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
            val expenses = database.expenseDao().getExpensesForPeriod(
                userId,
                selectedStartDate,
                selectedEndDate
            )

            val totalSpent = database.expenseDao().getTotalSpentForPeriod(
                userId,
                selectedStartDate,
                selectedEndDate
            ) ?: 0.0

            val categoryTotals = database.expenseDao().getCategoryTotalsForPeriod(
                userId,
                selectedStartDate,
                selectedEndDate
            )

            val categories = database.categoryDao().getCategoriesForUser(userId)

            val firebaseExpenses = firebaseRepository.getExpensesForPeriod(
                selectedStartDate,
                selectedEndDate
            )

            Log.d(
                "PocketWize",
                "Firebase read successful. Online expenses found: ${firebaseExpenses.size}"
            )

            val summaryText = buildSummaryText(expenses, totalSpent)
            val categoryTotalsText = buildCategoryTotalsText(categoryTotals)

            withContext(Dispatchers.Main) {
                binding.txtReportSummary.text = summaryText
                binding.txtCategoryTotals.text = categoryTotalsText
                buildExpenseBlocks(expenses, categories)
            }
        }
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
            val categoryName = categories.firstOrNull {
                it.categoryId == expense.categoryId
            }?.name ?: "Unknown Category"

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

            val dateText = createReportLine("Date: ${expense.date}", false)
            val categoryText = createReportLine("Category: $categoryName", false)
            val amountText = createReportLine(
                "Amount: R${String.format("%.2f", expense.amount)}",
                true
            )
            val timeText = createReportLine("Time: ${expense.startTime} - ${expense.endTime}", false)
            val descriptionText = createReportLine("Description: ${expense.description}", false)
            val receiptText = createReportLine("Receipt: $receiptStatus", false)

            expenseBlock.addView(dateText)
            expenseBlock.addView(categoryText)
            expenseBlock.addView(amountText)
            expenseBlock.addView(timeText)
            expenseBlock.addView(descriptionText)
            expenseBlock.addView(receiptText)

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
            val fileName = "PocketWize_Receipt_${expense.expenseId}_${System.currentTimeMillis()}.jpg"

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