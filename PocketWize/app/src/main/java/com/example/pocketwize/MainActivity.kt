package com.example.pocketwize

import android.content.Intent
import android.os.Bundle
import android.util.Log
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.example.pocketwize.data.PocketWizeDatabase
import com.example.pocketwize.databinding.ActivityMainBinding
import com.example.pocketwize.utils.SessionManager
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import android.util.Patterns
import com.example.pocketwize.firebase.FirebaseRepository
import com.example.pocketwize.model.User
import com.google.firebase.auth.FirebaseAuth
import kotlinx.coroutines.tasks.await

class MainActivity : AppCompatActivity() {

    private lateinit var auth: FirebaseAuth
    private lateinit var firebaseRepository: FirebaseRepository
    private lateinit var binding: ActivityMainBinding
    private lateinit var database: PocketWizeDatabase
    private lateinit var sessionManager: SessionManager

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)

        database = PocketWizeDatabase.getDatabase(this)
        sessionManager = SessionManager(this)
        auth = FirebaseAuth.getInstance()
        firebaseRepository = FirebaseRepository()

        binding.btnLogin.setOnClickListener {
            loginUser()
        }

        binding.btnCreateAccount.setOnClickListener {
            val intent = Intent(this, RegisterActivity::class.java)
            startActivity(intent)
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
                        "Firebase login failed. Please try again.",
                        Toast.LENGTH_LONG
                    ).show()
                    return@launch
                }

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
                sessionManager.saveUser(localUserId, email, firebaseUid)

                Log.d("PocketWize", "Logged in Firebase user: $email")

                Toast.makeText(
                    this@MainActivity,
                    "Login successful",
                    Toast.LENGTH_SHORT
                ).show()

                val intent = Intent(this@MainActivity, DashboardActivity::class.java)
                startActivity(intent)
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
