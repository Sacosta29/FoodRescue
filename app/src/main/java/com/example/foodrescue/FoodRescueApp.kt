package com.example.foodrescue

import android.app.Application
import com.example.foodrescue.data.AppDatabase
import com.example.foodrescue.data.FoodRepository

class FoodRescueApp : Application() {
    val repository by lazy { FoodRepository(AppDatabase.get(this)) }
}