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
import android.view.Window
import android.widget.ArrayAdapter
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.example.pocketwize.databinding.ActivityCategoryLimitBinding
import com.example.pocketwize.firebase.FirebaseRepository
import com.example.pocketwize.model.Category
import com.example.pocketwize.model.CategoryBudgetLimit
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

class CategoryLimitActivity : AppCompatActivity() {

    private lateinit var firebaseRepository: FirebaseRepository
    private lateinit var binding: ActivityCategoryLimitBinding

    private var selectedMonthYear: String = ""
    private var categories: List<Category> = emptyList()
    private var savedCategoryLimits: List<CategoryBudgetLimit> = emptyList()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        binding = ActivityCategoryLimitBinding.inflate(layoutInflater)
        setContentView(binding.root)

        firebaseRepository = FirebaseRepository()

        selectedMonthYear = SimpleDateFormat("yyyy-MM", Locale.getDefault()).format(Date())
        binding.txtLimitMonthYear.text = "Month: $selectedMonthYear"

        binding.btnSelectLimitMonth.setOnClickListener {
            showMonthPicker()
        }

        binding.btnSaveCategoryLimit.setOnClickListener {
            saveCategoryLimit()
        }

        binding.btnBackCategoryLimit.setOnClickListener {
            finish()
        }

        loadCategories()
        loadSavedCategoryLimits()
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

                binding.txtLimitMonthYear.text = "Month: $selectedMonthYear"
                binding.edtCategoryLimit.text.clear()

                loadSavedCategoryLimits()
            },
            calendar.get(Calendar.YEAR),
            calendar.get(Calendar.MONTH),
            1
        )

        datePickerDialog.setTitle("Select Limit Month")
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
                        this@CategoryLimitActivity,
                        android.R.layout.simple_spinner_item,
                        categoryNames
                    )

                    adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
                    binding.spinnerCategoryLimit.adapter = adapter

                    if (categories.isEmpty()) {
                        Toast.makeText(
                            this@CategoryLimitActivity,
                            "Please create a category first",
                            Toast.LENGTH_LONG
                        ).show()
                    }
                }

            } catch (e: Exception) {
                Log.e("PocketWize", "Could not load categories", e)

                withContext(Dispatchers.Main) {
                    Toast.makeText(
                        this@CategoryLimitActivity,
                        "Could not load categories: ${e.message}",
                        Toast.LENGTH_LONG
                    ).show()
                }
            }
        }
    }

    private fun saveCategoryLimit() {
        if (selectedMonthYear.isEmpty()) {
            Toast.makeText(this, "Please select a month", Toast.LENGTH_SHORT).show()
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

        val categoryLimitText = binding.edtCategoryLimit.text.toString().trim()

        if (categoryLimitText.isEmpty()) {
            binding.edtCategoryLimit.error = "Please enter a category limit"
            return
        }

        val categoryLimitAmount = categoryLimitText.toDoubleOrNull()

        if (categoryLimitAmount == null || categoryLimitAmount <= 0) {
            binding.edtCategoryLimit.error = "Please enter a valid category limit"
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
                firebaseRepository.saveCategoryBudgetLimit(
                    category = selectedCategory,
                    monthYear = selectedMonthYear,
                    limitAmount = categoryLimitAmount
                )

                Log.d("PocketWize", "Category limit saved for ${selectedCategory.name}")

                withContext(Dispatchers.Main) {
                    Toast.makeText(
                        this@CategoryLimitActivity,
                        "Category limit saved",
                        Toast.LENGTH_SHORT
                    ).show()

                    binding.edtCategoryLimit.text.clear()
                    loadSavedCategoryLimits()
                }

            } catch (e: Exception) {
                Log.e("PocketWize", "Could not save category limit", e)

                withContext(Dispatchers.Main) {
                    Toast.makeText(
                        this@CategoryLimitActivity,
                        "Could not save category limit: ${e.message}",
                        Toast.LENGTH_LONG
                    ).show()
                }
            }
        }
    }

    private fun loadSavedCategoryLimits() {
        if (selectedMonthYear.isEmpty()) {
            binding.layoutCategoryLimitCards.removeAllViews()
            addInfoCard("No month selected yet.")
            return
        }

        CoroutineScope(Dispatchers.IO).launch {
            try {
                savedCategoryLimits = firebaseRepository.getCategoryLimitsForMonth(selectedMonthYear)

                withContext(Dispatchers.Main) {
                    binding.layoutCategoryLimitCards.removeAllViews()

                    if (savedCategoryLimits.isEmpty()) {
                        addInfoCard("No category limits saved for $selectedMonthYear yet.")
                    } else {
                        savedCategoryLimits.forEach { limit ->
                            addCategoryLimitCard(limit)
                        }
                    }
                }

            } catch (e: Exception) {
                Log.e("PocketWize", "Could not load category limits", e)

                withContext(Dispatchers.Main) {
                    binding.layoutCategoryLimitCards.removeAllViews()
                    addInfoCard("Could not load category limits.\n\nPlease check your internet connection.")
                }
            }
        }
    }

    private fun addCategoryLimitCard(limit: CategoryBudgetLimit) {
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
        title.text = limit.categoryName
        title.setTextColor(getColor(R.color.pocket_text))
        title.textSize = 20f
        title.setTypeface(null, Typeface.BOLD)

        val amount = TextView(this)
        amount.text = "Budget Limit: R${String.format("%.2f", limit.limitAmount)}"
        amount.setTextColor(getColor(R.color.pocket_teal))
        amount.textSize = 18f
        amount.setTypeface(null, Typeface.BOLD)
        amount.setPadding(0, dpToPx(6), 0, dpToPx(10))

        val month = TextView(this)
        month.text = "Month: ${limit.monthYear}"
        month.setTextColor(getColor(R.color.pocket_hint))
        month.textSize = 14f
        month.setPadding(0, 0, 0, dpToPx(14))

        val buttonRow = LinearLayout(this)
        buttonRow.orientation = LinearLayout.HORIZONTAL
        buttonRow.gravity = Gravity.CENTER
        buttonRow.weightSum = 2f

        val editButton = createSmallButton("Edit")
        val deleteButton = createSmallButton("Delete")

        editButton.setOnClickListener {
            showEditCategoryLimitDialog(limit)
        }

        deleteButton.setOnClickListener {
            showDeleteCategoryLimitDialog(limit)
        }

        buttonRow.addView(editButton)
        buttonRow.addView(deleteButton)

        card.addView(title)
        card.addView(amount)
        card.addView(month)
        card.addView(buttonRow)

        binding.layoutCategoryLimitCards.addView(card)
    }

    private fun showEditCategoryLimitDialog(limit: CategoryBudgetLimit) {
        val dialog = Dialog(this)
        dialog.requestWindowFeature(Window.FEATURE_NO_TITLE)

        val container = LinearLayout(this)
        container.orientation = LinearLayout.VERTICAL
        container.setBackgroundResource(R.drawable.bg_dashboard_card)
        container.setPadding(dpToPx(24), dpToPx(24), dpToPx(24), dpToPx(24))

        val title = createDialogTitle("Edit Category Limit")
        val subtitle = createDialogSubtitle("Update the limit for ${limit.categoryName} in ${limit.monthYear}.")

        val limitInput = createDialogInput("Category limit")
        limitInput.inputType = InputType.TYPE_CLASS_NUMBER or InputType.TYPE_NUMBER_FLAG_DECIMAL
        limitInput.setText(limit.limitAmount.toString())

        val buttonRow = createDialogButtonRow()
        val cancelButton = createDialogActionButton("Cancel")
        val saveButton = createDialogActionButton("Save")

        cancelButton.setOnClickListener {
            dialog.dismiss()
        }

        saveButton.setOnClickListener {
            val newLimit = limitInput.text.toString().trim().toDoubleOrNull()

            if (newLimit == null || newLimit <= 0) {
                Toast.makeText(this, "Please enter a valid category limit", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            updateCategoryLimit(limit, newLimit)
            dialog.dismiss()
        }

        buttonRow.addView(cancelButton)
        buttonRow.addView(saveButton)

        container.addView(title)
        container.addView(subtitle)
        container.addView(limitInput)
        container.addView(buttonRow)

        dialog.setContentView(container)
        dialog.window?.setBackgroundDrawable(ColorDrawable(Color.TRANSPARENT))

        dialog.show()

        val width = (resources.displayMetrics.widthPixels * 0.88).toInt()
        dialog.window?.setLayout(width, LinearLayout.LayoutParams.WRAP_CONTENT)
    }

    private fun updateCategoryLimit(limit: CategoryBudgetLimit, newLimit: Double) {
        CoroutineScope(Dispatchers.IO).launch {
            try {
                firebaseRepository.updateCategoryBudgetLimit(
                    monthYear = limit.monthYear,
                    categoryId = limit.categoryId,
                    newLimitAmount = newLimit
                )

                withContext(Dispatchers.Main) {
                    Toast.makeText(
                        this@CategoryLimitActivity,
                        "Category limit updated",
                        Toast.LENGTH_SHORT
                    ).show()

                    loadSavedCategoryLimits()
                }

            } catch (e: Exception) {
                Log.e("PocketWize", "Could not update category limit", e)

                withContext(Dispatchers.Main) {
                    Toast.makeText(
                        this@CategoryLimitActivity,
                        "Could not update category limit: ${e.message}",
                        Toast.LENGTH_LONG
                    ).show()
                }
            }
        }
    }

    private fun showDeleteCategoryLimitDialog(limit: CategoryBudgetLimit) {
        val dialog = Dialog(this)
        dialog.requestWindowFeature(Window.FEATURE_NO_TITLE)

        val container = LinearLayout(this)
        container.orientation = LinearLayout.VERTICAL
        container.setBackgroundResource(R.drawable.bg_dashboard_card)
        container.setPadding(dpToPx(24), dpToPx(24), dpToPx(24), dpToPx(24))

        val title = createDialogTitle("Delete Category Limit")

        val message = TextView(this)
        message.text =
            "Are you sure you want to delete the budget limit for '${limit.categoryName}'?\n\n" +
                    "This only removes the category limit for ${limit.monthYear}."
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
            deleteCategoryLimit(limit)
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

    private fun deleteCategoryLimit(limit: CategoryBudgetLimit) {
        CoroutineScope(Dispatchers.IO).launch {
            try {
                firebaseRepository.deleteCategoryBudgetLimit(
                    monthYear = limit.monthYear,
                    categoryId = limit.categoryId
                )

                withContext(Dispatchers.Main) {
                    Toast.makeText(
                        this@CategoryLimitActivity,
                        "Category limit deleted",
                        Toast.LENGTH_SHORT
                    ).show()

                    loadSavedCategoryLimits()
                }

            } catch (e: Exception) {
                Log.e("PocketWize", "Could not delete category limit", e)

                withContext(Dispatchers.Main) {
                    Toast.makeText(
                        this@CategoryLimitActivity,
                        "Could not delete category limit: ${e.message}",
                        Toast.LENGTH_LONG
                    ).show()
                }
            }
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

        binding.layoutCategoryLimitCards.addView(infoCard)
    }

    private fun dpToPx(dp: Int): Int {
        return (dp * resources.displayMetrics.density).toInt()
    }
}