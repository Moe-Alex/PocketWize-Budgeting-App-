package com.example.pocketwize

import android.os.Bundle
import android.util.Log
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.example.pocketwize.data.PocketWizeDatabase
import com.example.pocketwize.databinding.ActivityCategoryBinding
import com.example.pocketwize.model.Category
import com.example.pocketwize.utils.SessionManager
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import com.example.pocketwize.firebase.FirebaseRepository

class CategoryActivity : AppCompatActivity() {

    private lateinit var firebaseRepository: FirebaseRepository
    private lateinit var binding: ActivityCategoryBinding
    private lateinit var database: PocketWizeDatabase
    private lateinit var sessionManager: SessionManager

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        binding = ActivityCategoryBinding.inflate(layoutInflater)
        setContentView(binding.root)

        database = PocketWizeDatabase.getDatabase(this)
        sessionManager = SessionManager(this)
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
        val userId = sessionManager.getUserId()

        if (userId == -1) {
            Toast.makeText(this, "Please log in again", Toast.LENGTH_SHORT).show()
            finish()
            return
        }

        if (categoryName.isEmpty()) {
            binding.edtCategoryName.error = "Please enter a category name"
            return
        }

        CoroutineScope(Dispatchers.IO).launch {
            val category = Category(
                userId = userId,
                name = categoryName
            )

            val result = database.categoryDao().insertCategory(category)

            val savedCategory = category.copy(
                categoryId = result.toInt()
            )

            firebaseRepository.saveCategory(savedCategory)

            Log.d("PocketWize", "Category saved locally and online with ID: $result")

            withContext(Dispatchers.Main) {
                Toast.makeText(
                    this@CategoryActivity,
                    "Category saved",
                    Toast.LENGTH_SHORT
                ).show()

                binding.edtCategoryName.text.clear()
                loadCategories()
            }
        }
    }

    private fun loadCategories() {
        val userId = sessionManager.getUserId()

        if (userId == -1) {
            binding.layoutCategoryCards.removeAllViews()
            addInfoCard("Please log in again.")
            return
        }

        CoroutineScope(Dispatchers.IO).launch {
            val categories = database.categoryDao().getCategoriesForUser(userId)

            withContext(Dispatchers.Main) {
                binding.layoutCategoryCards.removeAllViews()

                if (categories.isEmpty()) {
                    addInfoCard("No categories saved yet.")
                } else {
                    categories.forEach { category ->
                        addCategoryCard(category.name)
                    }
                }
            }
        }
    }

    private fun addCategoryCard(categoryName: String) {
        val categoryCard = TextView(this)

        categoryCard.text = categoryName
        categoryCard.setTextColor(getColor(R.color.pocket_text))
        categoryCard.textSize = 17f
        categoryCard.setBackgroundResource(R.drawable.bg_category_card)
        categoryCard.setPadding(26, 20, 26, 20)

        val layoutParams = LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT,
            LinearLayout.LayoutParams.WRAP_CONTENT
        )

        layoutParams.setMargins(0, 0, 0, 16)
        categoryCard.layoutParams = layoutParams

        binding.layoutCategoryCards.addView(categoryCard)
    }

    private fun addInfoCard(message: String) {
        val infoCard = TextView(this)

        infoCard.text = message
        infoCard.setTextColor(getColor(R.color.pocket_hint))
        infoCard.textSize = 16f
        infoCard.setBackgroundResource(R.drawable.bg_category_card)
        infoCard.setPadding(26, 20, 26, 20)

        val layoutParams = LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT,
            LinearLayout.LayoutParams.WRAP_CONTENT
        )

        layoutParams.setMargins(0, 0, 0, 16)
        infoCard.layoutParams = layoutParams

        binding.layoutCategoryCards.addView(infoCard)
    }
}