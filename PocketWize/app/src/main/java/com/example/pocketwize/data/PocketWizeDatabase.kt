package com.example.pocketwize.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import com.example.pocketwize.dao.BudgetGoalDao
import com.example.pocketwize.dao.CategoryDao
import com.example.pocketwize.dao.ExpenseDao
import com.example.pocketwize.dao.UserDao
import com.example.pocketwize.model.BudgetGoal
import com.example.pocketwize.model.Category
import com.example.pocketwize.model.Expense
import com.example.pocketwize.model.User

@Database(
    entities = [
        User::class,
        Category::class,
        Expense::class,
        BudgetGoal::class
    ],
    version = 1,
    exportSchema = false
)
abstract class PocketWizeDatabase : RoomDatabase() {

    abstract fun userDao(): UserDao
    abstract fun categoryDao(): CategoryDao
    abstract fun expenseDao(): ExpenseDao
    abstract fun budgetGoalDao(): BudgetGoalDao

    companion object {
        @Volatile
        private var INSTANCE: PocketWizeDatabase? = null

        fun getDatabase(context: Context): PocketWizeDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    PocketWizeDatabase::class.java,
                    "pocketwize_database"
                ).build()

                INSTANCE = instance
                instance
            }
        }
    }
}