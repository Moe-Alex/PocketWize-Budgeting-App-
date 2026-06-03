package com.example.pocketwize

import android.app.Dialog
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.ColorDrawable
import android.os.Bundle
import android.text.InputType
import android.util.Log
import android.view.Gravity
import android.view.Window
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.example.pocketwize.databinding.ActivityCategoryBinding
import com.example.pocketwize.firebase.FirebaseRepository
import com.example.pocketwize.model.Category
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.Locale

class CategoryActivity : AppCompatActivity() {

    private lateinit var firebaseRepository: FirebaseRepository
    private lateinit var binding: ActivityCategoryBinding

    private var savedCategories: List<Category> = emptyList()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        binding = ActivityCategoryBinding.inflate(layoutInflater)
        setContentView(binding.root)

        firebaseRepository = FirebaseRepository()

        binding.btnSaveCategory.setOnClickListener {
            saveCategory()
        }

        binding.btnBackCategory.setOnClickListener {
            finish()
        }

        loadCategories()
    }

    private fun saveCategory() {
        val categoryName = binding.edtCategoryName.text.toString().trim()

        if (categoryName.isEmpty()) {
            binding.edtCategoryName.error = "Please enter a category name"
            return
        }

        if (categoryName.length < 2) {
            binding.edtCategoryName.error = "Category name must be at least 2 characters"
            return
        }

        val duplicateCategory = savedCategories.any { category ->
            category.name.lowercase(Locale.getDefault()) ==
                    categoryName.lowercase(Locale.getDefault())
        }

        if (duplicateCategory) {
            binding.edtCategoryName.error = "This category already exists"
            return
        }

        CoroutineScope(Dispatchers.IO).launch {
            try {
                firebaseRepository.saveCategory(categoryName)

                Log.d("PocketWize", "Category saved to Firebase: $categoryName")

                withContext(Dispatchers.Main) {
                    Toast.makeText(
                        this@CategoryActivity,
                        "Category saved",
                        Toast.LENGTH_SHORT
                    ).show()

                    binding.edtCategoryName.text.clear()
                    loadCategories()
                }

            } catch (e: Exception) {
                Log.e("PocketWize", "Could not save category to Firebase", e)

                withContext(Dispatchers.Main) {
                    Toast.makeText(
                        this@CategoryActivity,
                        "Could not save category: ${e.message}",
                        Toast.LENGTH_LONG
                    ).show()
                }
            }
        }
    }

    private fun loadCategories() {
        CoroutineScope(Dispatchers.IO).launch {
            try {
                savedCategories = firebaseRepository.getCategories()

                withContext(Dispatchers.Main) {
                    binding.layoutCategoryCards.removeAllViews()

                    if (savedCategories.isEmpty()) {
                        addInfoCard("No categories saved yet.\n\nCreate your first spending group above.")
                    } else {
                        savedCategories.forEach { category ->
                            addCategoryCard(category)
                        }
                    }
                }

                Log.d("PocketWize", "Loaded ${savedCategories.size} categories from Firebase")

            } catch (e: Exception) {
                Log.e("PocketWize", "Could not load categories from Firebase", e)

                withContext(Dispatchers.Main) {
                    binding.layoutCategoryCards.removeAllViews()
                    addInfoCard("Could not load categories.\n\nPlease check your internet connection.")
                }
            }
        }
    }

    private fun addCategoryCard(category: Category) {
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

        val categoryName = TextView(this)
        categoryName.text = category.name
        categoryName.setTextColor(getColor(R.color.pocket_text))
        categoryName.textSize = 20f
        categoryName.setTypeface(null, Typeface.BOLD)

        val categoryInfo = TextView(this)
        categoryInfo.text = "Used to organise your expenses"
        categoryInfo.setTextColor(getColor(R.color.pocket_hint))
        categoryInfo.textSize = 14f
        categoryInfo.setPadding(0, dpToPx(4), 0, dpToPx(14))

        val buttonRow = LinearLayout(this)
        buttonRow.orientation = LinearLayout.HORIZONTAL
        buttonRow.gravity = Gravity.CENTER
        buttonRow.weightSum = 2f

        val editButton = createSmallButton("Edit")
        val deleteButton = createSmallButton("Delete")

        editButton.setOnClickListener {
            showEditCategoryDialog(category)
        }

        deleteButton.setOnClickListener {
            showDeleteCategoryDialog(category)
        }

        buttonRow.addView(editButton)
        buttonRow.addView(deleteButton)

        card.addView(categoryName)
        card.addView(categoryInfo)
        card.addView(buttonRow)

        binding.layoutCategoryCards.addView(card)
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

    private fun showEditCategoryDialog(category: Category) {
        val dialog = Dialog(this)
        dialog.requestWindowFeature(Window.FEATURE_NO_TITLE)

        val container = LinearLayout(this)
        container.orientation = LinearLayout.VERTICAL
        container.setBackgroundResource(R.drawable.bg_dashboard_card)
        container.setPadding(dpToPx(24), dpToPx(24), dpToPx(24), dpToPx(24))

        val title = TextView(this)
        title.text = "Edit Category"
        title.setTextColor(getColor(R.color.pocket_text))
        title.textSize = 24f
        title.setTypeface(null, Typeface.BOLD)

        val message = TextView(this)
        message.text = "Update the category name. Matching expenses and budget limits will also be updated."
        message.setTextColor(getColor(R.color.pocket_hint))
        message.textSize = 15f
        message.setPadding(0, dpToPx(8), 0, dpToPx(20))

        val editText = EditText(this)
        editText.setText(category.name)
        editText.setSelectAllOnFocus(true)
        editText.inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_FLAG_CAP_WORDS
        editText.setTextColor(getColor(R.color.pocket_text))
        editText.setHintTextColor(getColor(R.color.pocket_hint))
        editText.backgroundTintList = android.content.res.ColorStateList.valueOf(
            getColor(R.color.pocket_line)
        )
        editText.textSize = 18f
        editText.setPadding(dpToPx(8), dpToPx(8), dpToPx(8), dpToPx(8))

        val buttonRow = LinearLayout(this)
        buttonRow.orientation = LinearLayout.HORIZONTAL
        buttonRow.gravity = Gravity.CENTER
        buttonRow.weightSum = 2f
        buttonRow.setPadding(0, dpToPx(24), 0, 0)

        val cancelButton = createDialogActionButton("Cancel")
        val saveButton = createDialogActionButton("Save")

        cancelButton.setOnClickListener {
            dialog.dismiss()
        }

        saveButton.setOnClickListener {
            val newName = editText.text.toString().trim()

            if (newName.isEmpty()) {
                Toast.makeText(this, "Category name cannot be empty", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            if (newName.length < 2) {
                Toast.makeText(this, "Category name must be at least 2 characters", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            val duplicateCategory = savedCategories.any { savedCategory ->
                savedCategory.categoryId != category.categoryId &&
                        savedCategory.name.lowercase(Locale.getDefault()) ==
                        newName.lowercase(Locale.getDefault())
            }

            if (duplicateCategory) {
                Toast.makeText(this, "This category already exists", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            updateCategory(category, newName)
            dialog.dismiss()
        }

        buttonRow.addView(cancelButton)
        buttonRow.addView(saveButton)

        container.addView(title)
        container.addView(message)
        container.addView(editText)
        container.addView(buttonRow)

        dialog.setContentView(container)
        dialog.window?.setBackgroundDrawable(ColorDrawable(Color.TRANSPARENT))

        dialog.show()

        val width = (resources.displayMetrics.widthPixels * 0.88).toInt()
        dialog.window?.setLayout(width, LinearLayout.LayoutParams.WRAP_CONTENT)
    }

    private fun updateCategory(category: Category, newName: String) {
        CoroutineScope(Dispatchers.IO).launch {
            try {
                firebaseRepository.updateCategory(
                    categoryId = category.categoryId,
                    newCategoryName = newName
                )

                Log.d("PocketWize", "Category updated in Firebase: $newName")

                withContext(Dispatchers.Main) {
                    Toast.makeText(
                        this@CategoryActivity,
                        "Category updated",
                        Toast.LENGTH_SHORT
                    ).show()

                    loadCategories()
                }

            } catch (e: Exception) {
                Log.e("PocketWize", "Could not update category in Firebase", e)

                withContext(Dispatchers.Main) {
                    Toast.makeText(
                        this@CategoryActivity,
                        "Could not update category: ${e.message}",
                        Toast.LENGTH_LONG
                    ).show()
                }
            }
        }
    }

    private fun showDeleteCategoryDialog(category: Category) {
        val dialog = Dialog(this)
        dialog.requestWindowFeature(Window.FEATURE_NO_TITLE)

        val container = LinearLayout(this)
        container.orientation = LinearLayout.VERTICAL
        container.setBackgroundResource(R.drawable.bg_dashboard_card)
        container.setPadding(dpToPx(24), dpToPx(24), dpToPx(24), dpToPx(24))

        val title = TextView(this)
        title.text = "Delete Category"
        title.setTextColor(getColor(R.color.pocket_text))
        title.textSize = 24f
        title.setTypeface(null, Typeface.BOLD)

        val message = TextView(this)
        message.text =
            "Are you sure you want to delete '${category.name}'?\n\n" +
                    "This will remove the category and its saved budget limits. " +
                    "Existing expenses will stay in your reports for history."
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
            deleteCategory(category)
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

    private fun deleteCategory(category: Category) {
        CoroutineScope(Dispatchers.IO).launch {
            try {
                firebaseRepository.deleteCategory(category.categoryId)

                Log.d("PocketWize", "Category deleted from Firebase: ${category.name}")

                withContext(Dispatchers.Main) {
                    Toast.makeText(
                        this@CategoryActivity,
                        "Category deleted",
                        Toast.LENGTH_SHORT
                    ).show()

                    loadCategories()
                }

            } catch (e: Exception) {
                Log.e("PocketWize", "Could not delete category from Firebase", e)

                withContext(Dispatchers.Main) {
                    Toast.makeText(
                        this@CategoryActivity,
                        "Could not delete category: ${e.message}",
                        Toast.LENGTH_LONG
                    ).show()
                }
            }
        }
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

        binding.layoutCategoryCards.addView(infoCard)
    }

    private fun dpToPx(dp: Int): Int {
        return (dp * resources.displayMetrics.density).toInt()
    }
}