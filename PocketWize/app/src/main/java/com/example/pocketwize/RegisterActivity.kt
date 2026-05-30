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

class RegisterActivity : AppCompatActivity() {

    private lateinit var binding: ActivityRegisterBinding
    private lateinit var database: PocketWizeDatabase

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        binding = ActivityRegisterBinding.inflate(layoutInflater)
        setContentView(binding.root)

        database = PocketWizeDatabase.getDatabase(this)

        binding.btnRegister.setOnClickListener {
            registerUser()
        }

        binding.btnBackToLogin.setOnClickListener {
            finish()
        }
    }

    private fun registerUser() {
        val username = binding.edtRegisterUsername.text.toString().trim()
        val password = binding.edtRegisterPassword.text.toString().trim()

        if (username.isEmpty()) {
            binding.edtRegisterUsername.error = "Please enter a username"
            return
        }

        if (password.isEmpty()) {
            binding.edtRegisterPassword.error = "Please enter a password"
            return
        }

        if (password.length < 4) {
            binding.edtRegisterPassword.error = "Password must be at least 4 characters"
            return
        }

        CoroutineScope(Dispatchers.IO).launch {
            val existingUser = database.userDao().getUserByUsername(username)

            if (existingUser != null) {
                withContext(Dispatchers.Main) {
                    Toast.makeText(
                        this@RegisterActivity,
                        "Username already exists",
                        Toast.LENGTH_SHORT
                    ).show()
                }
                return@launch
            }

            val newUser = User(
                username = username,
                password = password
            )

            val result = database.userDao().registerUser(newUser)

            Log.d("PocketWize", "User registered with ID: $result")

            withContext(Dispatchers.Main) {
                Toast.makeText(
                    this@RegisterActivity,
                    "Account created successfully",
                    Toast.LENGTH_SHORT
                ).show()
                finish()
            }
        }
    }
}