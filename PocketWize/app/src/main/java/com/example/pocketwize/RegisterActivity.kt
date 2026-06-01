package com.example.pocketwize

import android.os.Bundle
import android.util.Log
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.example.pocketwize.data.PocketWizeDatabase
import com.example.pocketwize.databinding.ActivityRegisterBinding
import com.example.pocketwize.model.User
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import android.util.Patterns
import com.example.pocketwize.firebase.FirebaseRepository
import com.google.firebase.auth.FirebaseAuth
import kotlinx.coroutines.tasks.await

class RegisterActivity : AppCompatActivity() {

    private lateinit var auth: FirebaseAuth
    private lateinit var firebaseRepository: FirebaseRepository
    private lateinit var binding: ActivityRegisterBinding
    private lateinit var database: PocketWizeDatabase

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        binding = ActivityRegisterBinding.inflate(layoutInflater)
        setContentView(binding.root)

        database = PocketWizeDatabase.getDatabase(this)
        auth = FirebaseAuth.getInstance()
        firebaseRepository = FirebaseRepository()

        binding.btnRegister.setOnClickListener {
            registerUser()
        }

        binding.btnBackToLogin.setOnClickListener {
            finish()
        }
    }

    private fun registerUser() {
        val email = binding.edtRegisterUsername.text.toString().trim()
        val password = binding.edtRegisterPassword.text.toString().trim()

        if (email.isEmpty()) {
            binding.edtRegisterUsername.error = "Please enter your email address"
            return
        }

        if (!Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
            binding.edtRegisterUsername.error = "Please enter a valid email address"
            return
        }

        if (password.isEmpty()) {
            binding.edtRegisterPassword.error = "Please enter a password"
            return
        }

        if (password.length < 6) {
            binding.edtRegisterPassword.error = "Password must be at least 6 characters"
            return
        }

        CoroutineScope(Dispatchers.Main).launch {
            try {
                auth.createUserWithEmailAndPassword(email, password).await()

                val localUserId = withContext(Dispatchers.IO) {
                    val existingUser = database.userDao().getUserByUsername(email)

                    if (existingUser != null) {
                        existingUser.userId
                    } else {
                        database.userDao().registerUser(
                            User(
                                username = email,
                                password = "FirebaseAuth"
                            )
                        ).toInt()
                    }
                }

                firebaseRepository.createOrUpdateUserProfile(email)

                Log.d("PocketWize", "Firebase user registered and local user ID is $localUserId")

                Toast.makeText(
                    this@RegisterActivity,
                    "Account created successfully",
                    Toast.LENGTH_SHORT
                ).show()

                finish()

            } catch (e: Exception) {
                Log.e("PocketWize", "Firebase registration failed", e)

                Toast.makeText(
                    this@RegisterActivity,
                    "Registration failed: ${e.message}",
                    Toast.LENGTH_LONG
                ).show()
            }
        }
    }
}