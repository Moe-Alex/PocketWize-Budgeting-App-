package com.example.pocketwize

import android.content.Intent
import android.os.Bundle
import android.util.Log
import android.util.Patterns
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.example.pocketwize.databinding.ActivityMainBinding
import com.example.pocketwize.firebase.FirebaseRepository
import com.example.pocketwize.utils.SessionManager
import com.google.firebase.auth.FirebaseAuth
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await

class MainActivity : AppCompatActivity() {

    private lateinit var auth: FirebaseAuth
    private lateinit var firebaseRepository: FirebaseRepository
    private lateinit var binding: ActivityMainBinding
    private lateinit var sessionManager: SessionManager

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)

        auth = FirebaseAuth.getInstance()
        firebaseRepository = FirebaseRepository()
        sessionManager = SessionManager(this)

        if (auth.currentUser != null && sessionManager.isLoggedIn()) {
            startActivity(Intent(this, DashboardActivity::class.java))
            finish()
            return
        }

        binding.btnLogin.setOnClickListener {
            loginUser()
        }

        binding.btnCreateAccount.setOnClickListener {
            startActivity(Intent(this, RegisterActivity::class.java))
        }
    }

    private fun loginUser() {
        val email = binding.edtUsername.text.toString().trim()
        val password = binding.edtPassword.text.toString().trim()

        if (email.isEmpty()) {
            binding.edtUsername.error = "Please enter your email address"
            return
        }

        if (!Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
            binding.edtUsername.error = "Please enter a valid email address"
            return
        }

        if (password.isEmpty()) {
            binding.edtPassword.error = "Please enter your password"
            return
        }

        CoroutineScope(Dispatchers.Main).launch {
            try {
                val authResult = auth.signInWithEmailAndPassword(email, password).await()
                val firebaseUid = authResult.user?.uid ?: ""

                if (firebaseUid.isEmpty()) {
                    Toast.makeText(
                        this@MainActivity,
                        "Login failed. Please try again.",
                        Toast.LENGTH_LONG
                    ).show()
                    return@launch
                }

                val profile = firebaseRepository.getUserProfile()

                val username = if (profile?.username?.isNotEmpty() == true) {
                    profile.username
                } else {
                    email.substringBefore("@")
                }

                sessionManager.saveUser(
                    email = email,
                    username = username,
                    firebaseUid = firebaseUid
                )

                Log.d(
                    "PocketWize",
                    "Firebase login successful for $email with username $username"
                )

                Toast.makeText(
                    this@MainActivity,
                    "Login successful",
                    Toast.LENGTH_SHORT
                ).show()

                startActivity(Intent(this@MainActivity, DashboardActivity::class.java))
                finish()

            } catch (e: Exception) {
                Log.e("PocketWize", "Firebase login failed", e)

                Toast.makeText(
                    this@MainActivity,
                    "Invalid login: ${e.message}",
                    Toast.LENGTH_LONG
                ).show()
            }
        }
    }
}