package com.example.pocketwize

import android.os.Bundle
import android.util.Log
import android.util.Patterns
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.example.pocketwize.databinding.ActivityRegisterBinding
import com.example.pocketwize.firebase.FirebaseRepository
import com.google.firebase.auth.FirebaseAuth
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await

class RegisterActivity : AppCompatActivity() {

    private lateinit var auth: FirebaseAuth
    private lateinit var firebaseRepository: FirebaseRepository
    private lateinit var binding: ActivityRegisterBinding

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        binding = ActivityRegisterBinding.inflate(layoutInflater)
        setContentView(binding.root)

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
        val username = binding.edtRegisterUsername.text.toString().trim()
        val email = binding.edtRegisterEmail.text.toString().trim()
        val password = binding.edtRegisterPassword.text.toString().trim()

        if (username.isEmpty()) {
            binding.edtRegisterUsername.error = "Please enter a username"
            return
        }

        if (username.length < 3) {
            binding.edtRegisterUsername.error = "Username must be at least 3 characters"
            return
        }

        if (email.isEmpty()) {
            binding.edtRegisterEmail.error = "Please enter your email address"
            return
        }

        if (!Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
            binding.edtRegisterEmail.error = "Please enter a valid email address"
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

                firebaseRepository.createOrUpdateUserProfile(
                    email = email,
                    username = username
                )

                Log.d("PocketWize", "Firebase account registered for $email with username $username")

                Toast.makeText(
                    this@RegisterActivity,
                    "Account created successfully. You can now log in.",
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