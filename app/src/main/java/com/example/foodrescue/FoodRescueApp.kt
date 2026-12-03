package com.example.foodrescue

import android.app.Application
import com.example.foodrescue.data.AppDatabase
import com.example.foodrescue.data.FoodRepository
import com.example.foodrescue.data.SessionManager

/**
 * Main Application class providing application-wide singletons
 * for FoodRepository and SessionManager.
 */
class FoodRescueApp : Application() {
    val repository by lazy { FoodRepository(AppDatabase.get(this)) }
    val sessionManager by lazy { SessionManager(this) }
}
