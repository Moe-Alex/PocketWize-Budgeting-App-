package com.example.pocketwize.utils

import android.content.Context
import com.google.firebase.auth.FirebaseAuth

class SessionManager(context: Context) {

    private val sharedPreferences = context.getSharedPreferences(
        "PocketWizeSession",
        Context.MODE_PRIVATE
    )

    fun saveUser(email: String, username: String, firebaseUid: String) {
        sharedPreferences.edit()
            .putString("EMAIL", email)
            .putString("USERNAME", username)
            .putString("FIREBASE_UID", firebaseUid)
            .apply()
    }

    fun getEmail(): String {
        return sharedPreferences.getString("EMAIL", "") ?: ""
    }

    fun getUsername(): String {
        return sharedPreferences.getString("USERNAME", "") ?: ""
    }

    fun getFirebaseUid(): String {
        return sharedPreferences.getString("FIREBASE_UID", "") ?: ""
    }

    fun clearSession() {
        sharedPreferences.edit().clear().apply()
    }

    fun isLoggedIn(): Boolean {
        return FirebaseAuth.getInstance().currentUser != null &&
                getFirebaseUid().isNotEmpty()
    }
}