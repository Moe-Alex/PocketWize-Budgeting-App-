package com.example.pocketwize

import android.app.DatePickerDialog
import android.app.TimePickerDialog
import android.net.Uri
import android.os.Bundle
import android.util.Log
import android.widget.ArrayAdapter
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import com.example.pocketwize.data.PocketWizeDatabase
import com.example.pocketwize.databinding.ActivityAddExpenseBinding
import com.example.pocketwize.model.Category
import com.example.pocketwize.model.Expense
import com.example.pocketwize.utils.SessionManager
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.Calendar
import com.example.pocketwize.firebase.FirebaseRepository

class AddExpenseActivity : AppCompatActivity() {

    private lateinit var firebaseRepository: FirebaseRepository
    private lateinit var binding: ActivityAddExpenseBinding
    private lateinit var database: PocketWizeDatabase
    private lateinit var sessionManager: SessionManager

    private var categories: List<Category> = emptyList()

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

        database = PocketWizeDatabase.getDatabase(this)
        sessionManager = SessionManager(this)
        firebaseRepository = FirebaseRepository()

        loadCategories()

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
    }

    private fun loadCategories() {
        val userId = sessionManager.getUserId()

        if (userId == -1) {
            Toast.makeText(this, "Please log in again", Toast.LENGTH_SHORT).show()
            finish()
            return
        }

        CoroutineScope(Dispatchers.IO).launch {
            categories = database.categoryDao().getCategoriesForUser(userId)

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
        }
    }

    private fun showDatePicker() {
        val calendar = Calendar.getInstance()

        val year = calendar.get(Calendar.YEAR)
        val month = calendar.get(Calendar.MONTH)
        val day = calendar.get(Calendar.DAY_OF_MONTH)

        val datePicker = DatePickerDialog(
            this,
            { _, selectedYear, selectedMonth, selectedDay ->
                selectedDate = String.format(
                    "%04d-%02d-%02d",
                    selectedYear,
                    selectedMonth + 1,
                    selectedDay
                )

                binding.txtSelectedDate.text = "Selected date: $selectedDate"
            },
            year,
            month,
            day
        )

        datePicker.show()
    }

    private fun showTimePicker(isStartTime: Boolean) {
        val calendar = Calendar.getInstance()

        val hour = calendar.get(Calendar.HOUR_OF_DAY)
        val minute = calendar.get(Calendar.MINUTE)

        val timePicker = TimePickerDialog(
            this,
            { _, selectedHour, selectedMinute ->
                val selectedTime = String.format(
                    "%02d:%02d",
                    selectedHour,
                    selectedMinute
                )

                if (isStartTime) {
                    selectedStartTime = selectedTime
                    binding.txtSelectedStartTime.text = "Start time: $selectedStartTime"
                } else {
                    selectedEndTime = selectedTime
                    binding.txtSelectedEndTime.text = "End time: $selectedEndTime"
                }
            },
            hour,
            minute,
            true
        )

        timePicker.show()
    }

    private fun saveExpense() {
        val userId = sessionManager.getUserId()

        if (userId == -1) {
            Toast.makeText(this, "Please log in again", Toast.LENGTH_SHORT).show()
            finish()
            return
        }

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

        val expense = Expense(
            userId = userId,
            categoryId = selectedCategory.categoryId,
            amount = amount,
            date = selectedDate,
            startTime = selectedStartTime,
            endTime = selectedEndTime,
            description = description,
            photoUri = selectedPhotoUri?.toString()
        )

        CoroutineScope(Dispatchers.IO).launch {
            val result = database.expenseDao().insertExpense(expense)

            val savedExpense = expense.copy(
                expenseId = result.toInt()
            )

            firebaseRepository.saveExpense(
                expense = savedExpense,
                categoryName = selectedCategory.name
            )

            Log.d("PocketWize", "Expense saved locally and online with ID: $result")

            withContext(Dispatchers.Main) {
                Toast.makeText(
                    this@AddExpenseActivity,
                    "Expense saved",
                    Toast.LENGTH_SHORT
                ).show()

                clearForm()
            }
        }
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
}