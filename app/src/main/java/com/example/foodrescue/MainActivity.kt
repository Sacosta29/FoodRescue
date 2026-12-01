package com.example.foodrescue

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.example.foodrescue.ui.MainAppScaffold
import com.example.foodrescue.ui.theme.FoodRescueTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            FoodRescueTheme {
                MainAppScaffold()
            }
        }
    }
}
