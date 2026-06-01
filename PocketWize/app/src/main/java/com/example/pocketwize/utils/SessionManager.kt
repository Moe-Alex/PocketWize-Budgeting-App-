package com.example.pocketwize.utils

import android.content.Context

class SessionManager(context: Context) {

    private val sharedPreferences = context.getSharedPreferences(
        "PocketWizeSession",
        Context.MODE_PRIVATE
    )

    fun saveUser(userId: Int, username: String, firebaseUid: String) {
        sharedPreferences.edit()
            .putInt("USER_ID", userId)
            .putString("USERNAME", username)
            .putString("FIREBASE_UID", firebaseUid)
            .apply()
    }

    fun getUserId(): Int {
        return sharedPreferences.getInt("USER_ID", -1)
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
        return getUserId() != -1 && getFirebaseUid().isNotEmpty()
    }
}