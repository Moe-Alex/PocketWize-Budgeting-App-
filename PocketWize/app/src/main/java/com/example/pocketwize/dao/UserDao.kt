package com.example.pocketwize.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import com.example.pocketwize.model.User

@Dao
interface UserDao {

    @Insert
    suspend fun registerUser(user: User): Long

    @Query("SELECT * FROM users WHERE username = :username LIMIT 1")
    suspend fun getUserByUsername(username: String): User?

    @Query("SELECT * FROM users WHERE username = :username AND password = :password LIMIT 1")
    suspend fun loginUser(username: String, password: String): User?
}