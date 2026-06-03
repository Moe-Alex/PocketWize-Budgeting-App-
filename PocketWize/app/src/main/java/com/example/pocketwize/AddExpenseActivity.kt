package com.example.pocketwize

import android.app.DatePickerDialog
import android.app.Dialog
import android.app.TimePickerDialog
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.ColorDrawable
import android.net.Uri
import android.os.Bundle
import android.text.InputType
import android.util.Log
import android.view.Gravity
import android.view.Window
import android.widget.ArrayAdapter
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.Spinner
import android.widget.TextView
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import com.example.pocketwize.databinding.ActivityAddExpenseBinding
import com.example.pocketwize.firebase.FirebaseRepository
import com.example.pocketwize.model.Category
import com.example.pocketwize.model.Expense
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.Calendar

class AddExpenseActivity : AppCompatActivity() {

    private lateinit var firebaseRepository: FirebaseRepository
    private lateinit var binding: ActivityAddExpenseBinding

    private var categories: List<Category> = emptyList()
    private var savedExpenses: List<Expense> = emptyList()

    private var selectedDate: String = ""
    private var selectedStartTime: String = ""
    private var selectedEndTime: String = ""
    private var selectedPhotoUri: Uri? = null

    private val photoPickerLauncher = registerForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            selectedPhotoUri = uri

            try {
                contentResolver.takePersistableUriPermission(
                    uri,
                    android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION
                )
            } catch (e: SecurityException) {
                Log.e("PocketWize", "Could not persist image permission", e)
            }

            binding.txtPhotoStatus.text = "Photo attached"
            Toast.makeText(this, "Receipt photo attached", Toast.LENGTH_SHORT).show()
        } else {
            binding.txtPhotoStatus.text = "No photo attached"
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        binding = ActivityAddExpenseBinding.inflate(layoutInflater)
        setContentView(binding.root)

        firebaseRepository = FirebaseRepository()

        binding.btnSelectDate.setOnClickListener {
            showDatePicker()
        }

        binding.btnSelectStartTime.setOnClickListener {
            showTimePicker(isStartTime = true)
        }

        binding.btnSelectEndTime.setOnClickListener {
            showTimePicker(isStartTime = false)
        }

        binding.btnAttachPhoto.setOnClickListener {
            photoPickerLauncher.launch(arrayOf("image/*"))
        }

        binding.btnSaveExpense.setOnClickListener {
            saveExpense()
        }

        binding.btnBackExpense.setOnClickListener {
            finish()
        }

        loadCategories()
        loadExpenses()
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
                        this@AddExpenseActivity,
                        android.R.layout.simple_spinner_item,
                        categoryNames
                    )

                    adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
                    binding.spinnerCategories.adapter = adapter

                    if (categories.isEmpty()) {
                        Toast.makeText(
                            this@AddExpenseActivity,
                            "Please create a category first",
                            Toast.LENGTH_LONG
                        ).show()
                    }
                }

                Log.d("PocketWize", "Categories loaded: ${categories.size}")

            } catch (e: Exception) {
                Log.e("PocketWize", "Could not load categories", e)

                withContext(Dispatchers.Main) {
                    Toast.makeText(
                        this@AddExpenseActivity,
                        "Could not load categories: ${e.message}",
                        Toast.LENGTH_LONG
                    ).show()
                }
            }
        }
    }

    private fun loadExpenses() {
        CoroutineScope(Dispatchers.IO).launch {
            try {
                savedExpenses = firebaseRepository.getAllExpenses()

                withContext(Dispatchers.Main) {
                    binding.layoutExpenseCards.removeAllViews()

                    if (savedExpenses.isEmpty()) {
                        addInfoCard("No expenses saved yet.\n\nAdd your first expense above.")
                    } else {
                        savedExpenses.forEach { expense ->
                            addExpenseCard(expense)
                        }
                    }
                }

                Log.d("PocketWize", "Expenses loaded: ${savedExpenses.size}")

            } catch (e: Exception) {
                Log.e("PocketWize", "Could not load expenses", e)

                withContext(Dispatchers.Main) {
                    binding.layoutExpenseCards.removeAllViews()
                    addInfoCard("Could not load expenses.\n\nPlease check your internet connection.")
                }
            }
        }
    }

    private fun saveExpense() {
        if (categories.isEmpty()) {
            Toast.makeText(
                this,
                "Please create a category before adding an expense",
                Toast.LENGTH_LONG
            ).show()
            return
        }

        val amountText = binding.edtExpenseAmount.text.toString().trim()
        val description = binding.edtExpenseDescription.text.toString().trim()

        if (amountText.isEmpty()) {
            binding.edtExpenseAmount.error = "Please enter an amount"
            return
        }

        val amount = amountText.toDoubleOrNull()

        if (amount == null || amount <= 0) {
            binding.edtExpenseAmount.error = "Please enter a valid amount"
            return
        }

        if (selectedDate.isEmpty()) {
            Toast.makeText(this, "Please select a date", Toast.LENGTH_SHORT).show()
            return
        }

        if (selectedStartTime.isEmpty()) {
            Toast.makeText(this, "Please select a start time", Toast.LENGTH_SHORT).show()
            return
        }

        if (selectedEndTime.isEmpty()) {
            Toast.makeText(this, "Please select an end time", Toast.LENGTH_SHORT).show()
            return
        }

        if (description.isEmpty()) {
            binding.edtExpenseDescription.error = "Please enter a description"
            return
        }

        val selectedPosition = binding.spinnerCategories.selectedItemPosition

        if (selectedPosition < 0 || selectedPosition >= categories.size) {
            Toast.makeText(this, "Please select a valid category", Toast.LENGTH_SHORT).show()
            return
        }

        val selectedCategory = categories[selectedPosition]

        CoroutineScope(Dispatchers.IO).launch {
            try {
                firebaseRepository.saveExpense(
                    category = selectedCategory,
                    amount = amount,
                    date = selectedDate,
                    startTime = selectedStartTime,
                    endTime = selectedEndTime,
                    description = description,
                    photoUri = selectedPhotoUri?.toString()
                )

                Log.d("PocketWize", "Expense saved: R$amount for ${selectedCategory.name}")

                withContext(Dispatchers.Main) {
                    Toast.makeText(
                        this@AddExpenseActivity,
                        "Expense saved",
                        Toast.LENGTH_SHORT
                    ).show()

                    clearForm()
                    loadExpenses()
                }

            } catch (e: Exception) {
                Log.e("PocketWize", "Could not save expense", e)

                withContext(Dispatchers.Main) {
                    Toast.makeText(
                        this@AddExpenseActivity,
                        "Could not save expense: ${e.message}",
                        Toast.LENGTH_LONG
                    ).show()
                }
            }
        }
    }

    private fun addExpenseCard(expense: Expense) {
        val card = LinearLayout(this)
        card.orientation = LinearLayout.VERTICAL
        card.setBackgroundResource(R.drawable.bg_category_card)
        card.setPadding(dpToPx(18), dpToPx(18), dpToPx(18), dpToPx(18))

        val cardParams = LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT,
            LinearLayout.LayoutParams.WRAP_CONTENT
        )
        cardParams.setMargins(0, 0, 0, dpToPx(18))
        card.layoutParams = cardParams

        val title = TextView(this)
        title.text = expense.description
        title.setTextColor(getColor(R.color.pocket_text))
        title.textSize = 20f
        title.setTypeface(null, Typeface.BOLD)

        val amount = TextView(this)
        amount.text = "R${String.format("%.2f", expense.amount)}"
        amount.setTextColor(getColor(R.color.pocket_teal))
        amount.textSize = 20f
        amount.setTypeface(null, Typeface.BOLD)
        amount.setPadding(0, dpToPx(6), 0, 0)

        val details = TextView(this)
        details.text =
            "Category: ${expense.categoryName}\n" +
                    "Date: ${expense.date}\n" +
                    "Time: ${expense.startTime} - ${expense.endTime}\n" +
                    "Receipt: ${if (expense.photoUri.isNullOrEmpty()) "No photo attached" else "Photo attached"}"
        details.setTextColor(getColor(R.color.pocket_text))
        details.textSize = 15f
        details.setPadding(0, dpToPx(8), 0, dpToPx(14))

        val buttonRow = LinearLayout(this)
        buttonRow.orientation = LinearLayout.HORIZONTAL
        buttonRow.gravity = Gravity.CENTER
        buttonRow.weightSum = 2f

        val editButton = createSmallButton("Edit")
        val deleteButton = createSmallButton("Delete")

        editButton.setOnClickListener {
            showEditExpenseDialog(expense)
        }

        deleteButton.setOnClickListener {
            showDeleteExpenseDialog(expense)
        }

        buttonRow.addView(editButton)
        buttonRow.addView(deleteButton)

        card.addView(title)
        card.addView(amount)
        card.addView(details)
        card.addView(buttonRow)

        binding.layoutExpenseCards.addView(card)
    }

    private fun showEditExpenseDialog(expense: Expense) {
        if (categories.isEmpty()) {
            Toast.makeText(this, "No categories available", Toast.LENGTH_SHORT).show()
            return
        }

        val dialog = Dialog(this)
        dialog.requestWindowFeature(Window.FEATURE_NO_TITLE)

        val scrollView = android.widget.ScrollView(this)
        scrollView.setBackgroundColor(Color.TRANSPARENT)

        val container = LinearLayout(this)
        container.orientation = LinearLayout.VERTICAL
        container.setBackgroundResource(R.drawable.bg_dashboard_card)
        container.setPadding(dpToPx(24), dpToPx(24), dpToPx(24), dpToPx(24))

        val title = TextView(this)
        title.text = "Edit Expense"
        title.setTextColor(getColor(R.color.pocket_text))
        title.textSize = 24f
        title.setTypeface(null, Typeface.BOLD)

        val subtitle = TextView(this)
        subtitle.text = "Update the expense details below."
        subtitle.setTextColor(getColor(R.color.pocket_hint))
        subtitle.textSize = 15f
        subtitle.setPadding(0, dpToPx(8), 0, dpToPx(18))

        val categoryLabel = createDialogLabel("Category")

        val categorySpinner = Spinner(this)
        val categoryNames = categories.map { it.name }
        val adapter = ArrayAdapter(this, android.R.layout.simple_spinner_item, categoryNames)
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
        categorySpinner.adapter = adapter
        categorySpinner.setBackgroundResource(R.drawable.bg_category_card)
        categorySpinner.setPadding(dpToPx(10), 0, dpToPx(10), 0)

        val spinnerParams = LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT,
            dpToPx(56)
        )
        spinnerParams.setMargins(0, 0, 0, dpToPx(12))
        categorySpinner.layoutParams = spinnerParams

        val currentCategoryIndex = categories.indexOfFirst { it.categoryId == expense.categoryId }
        if (currentCategoryIndex >= 0) {
            categorySpinner.setSelection(currentCategoryIndex)
        }

        val amountInput = createDialogInput("Amount")
        amountInput.inputType = InputType.TYPE_CLASS_NUMBER or InputType.TYPE_NUMBER_FLAG_DECIMAL
        amountInput.setText(expense.amount.toString())

        val descriptionInput = createDialogInput("Description")
        descriptionInput.inputType =
            InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_FLAG_CAP_SENTENCES
        descriptionInput.setText(expense.description)

        var editDate = expense.date
        var editStartTime = expense.startTime
        var editEndTime = expense.endTime

        val dateText = createDialogInfoText("Date: $editDate")
        val dateButton = createDialogButton("Change Date")
        dateButton.setOnClickListener {
            showDatePickerForEdit { newDate ->
                editDate = newDate
                dateText.text = "Date: $editDate"
            }
        }

        val startTimeText = createDialogInfoText("Start time: $editStartTime")
        val startTimeButton = createDialogButton("Change Start Time")
        startTimeButton.setOnClickListener {
            showTimePickerForEdit { newTime ->
                editStartTime = newTime
                startTimeText.text = "Start time: $editStartTime"
            }
        }

        val endTimeText = createDialogInfoText("End time: $editEndTime")
        val endTimeButton = createDialogButton("Change End Time")
        endTimeButton.setOnClickListener {
            showTimePickerForEdit { newTime ->
                editEndTime = newTime
                endTimeText.text = "End time: $editEndTime"
            }
        }

        val buttonRow = LinearLayout(this)
        buttonRow.orientation = LinearLayout.HORIZONTAL
        buttonRow.gravity = Gravity.CENTER
        buttonRow.weightSum = 2f
        buttonRow.setPadding(0, dpToPx(22), 0, 0)

        val cancelButton = createDialogActionButton("Cancel")
        val saveButton = createDialogActionButton("Save")

        cancelButton.setOnClickListener {
            dialog.dismiss()
        }

        saveButton.setOnClickListener {
            val updatedAmount = amountInput.text.toString().trim().toDoubleOrNull()
            val updatedDescription = descriptionInput.text.toString().trim()

            if (updatedAmount == null || updatedAmount <= 0) {
                Toast.makeText(this, "Please enter a valid amount", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            if (updatedDescription.isEmpty()) {
                Toast.makeText(this, "Please enter a description", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            val selectedCategory = categories[categorySpinner.selectedItemPosition]

            updateExpense(
                expense = expense,
                category = selectedCategory,
                amount = updatedAmount,
                date = editDate,
                startTime = editStartTime,
                endTime = editEndTime,
                description = updatedDescription
            )

            dialog.dismiss()
        }

        buttonRow.addView(cancelButton)
        buttonRow.addView(saveButton)

        container.addView(title)
        container.addView(subtitle)
        container.addView(categoryLabel)
        container.addView(categorySpinner)
        container.addView(amountInput)
        container.addView(descriptionInput)
        container.addView(dateText)
        container.addView(dateButton)
        container.addView(startTimeText)
        container.addView(startTimeButton)
        container.addView(endTimeText)
        container.addView(endTimeButton)
        container.addView(buttonRow)

        scrollView.addView(container)

        dialog.setContentView(scrollView)
        dialog.window?.setBackgroundDrawable(ColorDrawable(Color.TRANSPARENT))

        dialog.show()

        val width = (resources.displayMetrics.widthPixels * 0.90).toInt()
        val height = (resources.displayMetrics.heightPixels * 0.82).toInt()
        dialog.window?.setLayout(width, height)
    }

    private fun updateExpense(
        expense: Expense,
        category: Category,
        amount: Double,
        date: String,
        startTime: String,
        endTime: String,
        description: String
    ) {
        CoroutineScope(Dispatchers.IO).launch {
            try {
                firebaseRepository.updateExpense(
                    expenseId = expense.expenseId,
                    category = category,
                    amount = amount,
                    date = date,
                    startTime = startTime,
                    endTime = endTime,
                    description = description,
                    photoUri = expense.photoUri
                )

                Log.d("PocketWize", "Expense updated: ${expense.expenseId}")

                withContext(Dispatchers.Main) {
                    Toast.makeText(
                        this@AddExpenseActivity,
                        "Expense updated",
                        Toast.LENGTH_SHORT
                    ).show()

                    loadExpenses()
                }

            } catch (e: Exception) {
                Log.e("PocketWize", "Could not update expense", e)

                withContext(Dispatchers.Main) {
                    Toast.makeText(
                        this@AddExpenseActivity,
                        "Could not update expense: ${e.message}",
                        Toast.LENGTH_LONG
                    ).show()
                }
            }
        }
    }

    private fun showDeleteExpenseDialog(expense: Expense) {
        val dialog = Dialog(this)
        dialog.requestWindowFeature(Window.FEATURE_NO_TITLE)

        val container = LinearLayout(this)
        container.orientation = LinearLayout.VERTICAL
        container.setBackgroundResource(R.drawable.bg_dashboard_card)
        container.setPadding(dpToPx(24), dpToPx(24), dpToPx(24), dpToPx(24))

        val title = TextView(this)
        title.text = "Delete Expense"
        title.setTextColor(getColor(R.color.pocket_text))
        title.textSize = 24f
        title.setTypeface(null, Typeface.BOLD)

        val message = TextView(this)
        message.text =
            "Are you sure you want to delete '${expense.description}'?\n\n" +
                    "This will remove the expense from your records."
        message.setTextColor(getColor(R.color.pocket_text))
        message.textSize = 16f
        message.setPadding(0, dpToPx(12), 0, dpToPx(24))

        val buttonRow = LinearLayout(this)
        buttonRow.orientation = LinearLayout.HORIZONTAL
        buttonRow.gravity = Gravity.CENTER
        buttonRow.weightSum = 2f

        val cancelButton = createDialogActionButton("Cancel")
        val deleteButton = createDialogActionButton("Delete")

        cancelButton.setOnClickListener {
            dialog.dismiss()
        }

        deleteButton.setOnClickListener {
            deleteExpense(expense)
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

    private fun deleteExpense(expense: Expense) {
        CoroutineScope(Dispatchers.IO).launch {
            try {
                firebaseRepository.deleteExpense(expense.expenseId)

                Log.d("PocketWize", "Expense deleted: ${expense.expenseId}")

                withContext(Dispatchers.Main) {
                    Toast.makeText(
                        this@AddExpenseActivity,
                        "Expense deleted",
                        Toast.LENGTH_SHORT
                    ).show()

                    loadExpenses()
                }

            } catch (e: Exception) {
                Log.e("PocketWize", "Could not delete expense", e)

                withContext(Dispatchers.Main) {
                    Toast.makeText(
                        this@AddExpenseActivity,
                        "Could not delete expense: ${e.message}",
                        Toast.LENGTH_LONG
                    ).show()
                }
            }
        }
    }

    private fun showDatePicker() {
        val calendar = Calendar.getInstance()

        val datePicker = DatePickerDialog(
            this,
            { _, year, month, day ->
                selectedDate = String.format("%04d-%02d-%02d", year, month + 1, day)
                binding.txtSelectedDate.text = "Selected date: $selectedDate"
            },
            calendar.get(Calendar.YEAR),
            calendar.get(Calendar.MONTH),
            calendar.get(Calendar.DAY_OF_MONTH)
        )

        datePicker.show()
    }

    private fun showDatePickerForEdit(onDateSelected: (String) -> Unit) {
        val calendar = Calendar.getInstance()

        val datePicker = DatePickerDialog(
            this,
            { _, year, month, day ->
                val newDate = String.format("%04d-%02d-%02d", year, month + 1, day)
                onDateSelected(newDate)
            },
            calendar.get(Calendar.YEAR),
            calendar.get(Calendar.MONTH),
            calendar.get(Calendar.DAY_OF_MONTH)
        )

        datePicker.show()
    }

    private fun showTimePicker(isStartTime: Boolean) {
        val calendar = Calendar.getInstance()

        val timePicker = TimePickerDialog(
            this,
            { _, hour, minute ->
                val newTime = String.format("%02d:%02d", hour, minute)

                if (isStartTime) {
                    selectedStartTime = newTime
                    binding.txtSelectedStartTime.text = "Start time: $selectedStartTime"
                } else {
                    selectedEndTime = newTime
                    binding.txtSelectedEndTime.text = "End time: $selectedEndTime"
                }
            },
            calendar.get(Calendar.HOUR_OF_DAY),
            calendar.get(Calendar.MINUTE),
            true
        )

        timePicker.show()
    }

    private fun showTimePickerForEdit(onTimeSelected: (String) -> Unit) {
        val calendar = Calendar.getInstance()

        val timePicker = TimePickerDialog(
            this,
            { _, hour, minute ->
                val newTime = String.format("%02d:%02d", hour, minute)
                onTimeSelected(newTime)
            },
            calendar.get(Calendar.HOUR_OF_DAY),
            calendar.get(Calendar.MINUTE),
            true
        )

        timePicker.show()
    }

    private fun clearForm() {
        binding.edtExpenseAmount.text.clear()
        binding.edtExpenseDescription.text.clear()

        selectedDate = ""
        selectedStartTime = ""
        selectedEndTime = ""
        selectedPhotoUri = null

        binding.txtSelectedDate.text = "No date selected"
        binding.txtSelectedStartTime.text = "No start time selected"
        binding.txtSelectedEndTime.text = "No end time selected"
        binding.txtPhotoStatus.text = "No photo attached"

        if (categories.isNotEmpty()) {
            binding.spinnerCategories.setSelection(0)
        }
    }

    private fun createSmallButton(buttonText: String): Button {
        val button = Button(this)
        button.text = buttonText
        button.isAllCaps = false
        button.setTextColor(getColor(R.color.white))
        button.textSize = 14f
        button.setTypeface(null, Typeface.BOLD)
        button.setBackgroundResource(R.drawable.bg_teal_button)

        val params = LinearLayout.LayoutParams(
            0,
            dpToPx(52),
            1f
        )
        params.setMargins(dpToPx(4), 0, dpToPx(4), 0)
        button.layoutParams = params

        return button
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

    private fun createDialogButton(text: String): Button {
        val button = Button(this)
        button.text = text
        button.isAllCaps = false
        button.setTextColor(getColor(R.color.white))
        button.textSize = 14f
        button.setTypeface(null, Typeface.BOLD)
        button.setBackgroundResource(R.drawable.bg_teal_button)

        val params = LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT,
            dpToPx(52)
        )
        params.setMargins(0, dpToPx(8), 0, dpToPx(8))
        button.layoutParams = params

        return button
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

    private fun createDialogLabel(text: String): TextView {
        val label = TextView(this)
        label.text = text
        label.textSize = 16f
        label.setTypeface(null, Typeface.BOLD)
        label.setTextColor(getColor(R.color.pocket_text))
        label.setPadding(0, dpToPx(8), 0, dpToPx(6))

        return label
    }

    private fun createDialogInfoText(text: String): TextView {
        val textView = TextView(this)
        textView.text = text
        textView.textSize = 16f
        textView.setTextColor(getColor(R.color.pocket_text))
        textView.setPadding(0, dpToPx(16), 0, dpToPx(8))

        return textView
    }

    private fun addInfoCard(message: String) {
        val infoCard = TextView(this)

        infoCard.text = message
        infoCard.setTextColor(getColor(R.color.pocket_hint))
        infoCard.textSize = 16f
        infoCard.setBackgroundResource(R.drawable.bg_category_card)
        infoCard.setPadding(dpToPx(18), dpToPx(18), dpToPx(18), dpToPx(18))

        val layoutParams = LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT,
            LinearLayout.LayoutParams.WRAP_CONTENT
        )

        layoutParams.setMargins(0, 0, 0, dpToPx(16))
        infoCard.layoutParams = layoutParams

        binding.layoutExpenseCards.addView(infoCard)
    }

    private fun dpToPx(dp: Int): Int {
        return (dp * resources.displayMetrics.density).toInt()
    }
}