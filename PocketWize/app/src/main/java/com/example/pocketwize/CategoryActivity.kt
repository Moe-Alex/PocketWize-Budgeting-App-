package com.example.pocketwize

import android.os.Bundle
import android.util.Log
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.example.pocketwize.databinding.ActivityCategoryBinding
import com.example.pocketwize.firebase.FirebaseRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class CategoryActivity : AppCompatActivity() {

    private lateinit var firebaseRepository: FirebaseRepository
    private lateinit var binding: ActivityCategoryBinding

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

        CoroutineScope(Dispatchers.IO).launch {
            try {
                firebaseRepository.saveCategory(categoryName)

                Log.d("PocketWize", "Category saved to Firebase Realtime Database: $categoryName")

                withContext(Dispatchers.Main) {
                    Toast.makeText(
                        this@CategoryActivity,
                        "Category saved online",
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
                val categories = firebaseRepository.getCategories()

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

            } catch (e: Exception) {
                Log.e("PocketWize", "Could not load categories from Firebase", e)

                withContext(Dispatchers.Main) {
                    binding.layoutCategoryCards.removeAllViews()
                    addInfoCard("Could not load categories from Firebase.")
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