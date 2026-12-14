package com.example.foodrescue.ui.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.foodrescue.FoodRescueApp
import com.example.foodrescue.data.User
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/**
 * ViewModel for Profile Screen.
 * Observes user profile data and money saved for the currently logged-in user from SessionManager.
 * Handles updating user dietary/category/pickup preferences and logging out.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class ProfileViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = (application as FoodRescueApp).repository
    private val sessionManager = (application as FoodRescueApp).sessionManager

    // User entity for the logged in user
    val user: StateFlow<User?> = sessionManager.userId
        .flatMapLatest { userId ->
            if (userId != null) repository.user(userId)
            else flowOf(null)
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    // Total money saved by the logged in user
    val moneySaved: StateFlow<Double> = sessionManager.userId
        .flatMapLatest { userId ->
            if (userId != null) repository.moneySaved(userId)
            else flowOf(0.0)
        }
        .map { it ?: 0.0 }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0.0)

    /**
     * Updates user preferences (dietary, category, pickup window) in the Room database.
     */
    fun updatePreferences(
        dietaryPrefs: Set<String>,
        preferredCategories: Set<String>,
        pickupFrom: String?,
        pickupTo: String?
    ) {
        viewModelScope.launch {
            val currentUser = user.value ?: return@launch
            val updated = currentUser.copy(
                dietaryPrefs = dietaryPrefs.joinToString(","),
                preferredCategories = preferredCategories.joinToString(","),
                prefPickupFrom = pickupFrom?.ifBlank { null },
                prefPickupTo = pickupTo?.ifBlank { null }
            )
            repository.updateUser(updated)
        }
    }

    /**
     * Clears the session from DataStore Preferences and invokes onLoggedOut.
     */
    fun logout(onLoggedOut: () -> Unit) {
        viewModelScope.launch {
            sessionManager.clear()
            onLoggedOut()
        }
    }
}
