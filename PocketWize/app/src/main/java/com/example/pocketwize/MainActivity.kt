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

class MainActivity : AppCompatActivity() {

    private lateinit var binding: ActivityMainBinding
    private lateinit var database: PocketWizeDatabase
    private lateinit var sessionManager: SessionManager

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)

        database = PocketWizeDatabase.getDatabase(this)
        sessionManager = SessionManager(this)

        binding.btnLogin.setOnClickListener {
            loginUser()
        }

        binding.btnCreateAccount.setOnClickListener {
            val intent = Intent(this, RegisterActivity::class.java)
            startActivity(intent)
        }
    }

    private fun loginUser() {
        val username = binding.edtUsername.text.toString().trim()
        val password = binding.edtPassword.text.toString().trim()

        if (username.isEmpty()) {
            binding.edtUsername.error = "Please enter your username"
            return
        }

        if (password.isEmpty()) {
            binding.edtPassword.error = "Please enter your password"
            return
        }

        CoroutineScope(Dispatchers.IO).launch {
            val user = database.userDao().loginUser(username, password)

            withContext(Dispatchers.Main) {
                if (user != null) {
                    sessionManager.saveUser(user.userId, user.username)

                    Log.d("PocketWize", "Logged in user: ${user.username}")

                    Toast.makeText(
                        this@MainActivity,
                        "Login successful",
                        Toast.LENGTH_SHORT
                    ).show()

                    val intent = Intent(this@MainActivity, DashboardActivity::class.java)
                    startActivity(intent)
                    finish()
                } else {
                    Toast.makeText(
                        this@MainActivity,
                        "Invalid username or password",
                        Toast.LENGTH_SHORT
                    ).show()
                }
            }
        }
    }
}