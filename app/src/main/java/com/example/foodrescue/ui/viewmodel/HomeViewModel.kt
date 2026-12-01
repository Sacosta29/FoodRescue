package com.example.foodrescue.ui.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.foodrescue.FoodRescueApp
import com.example.foodrescue.data.AuthResult
import com.example.foodrescue.data.OfferWithBusiness
import com.example.foodrescue.data.UserSession
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/**
 * ViewModel for the Home Screen.
 * Manages active offers, category filtering, featured offers, and demo user session initialization.
 */
class HomeViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = (application as FoodRescueApp).repository

    // Category filter state (null means no category filter is active)
    private val _selectedCategory = MutableStateFlow<String?>(null)
    val selectedCategory: StateFlow<String?> = _selectedCategory.asStateFlow()

    // Demo user ID state for UI observers
    private val _currentUserId = MutableStateFlow<Long?>(null)
    val currentUserId: StateFlow<Long?> = _currentUserId.asStateFlow()

    // Raw active offers stream from the repository (unfiltered)
    val activeOffers: StateFlow<List<OfferWithBusiness>> = repository.activeOffers()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // Category filtering is done in Kotlin/ViewModel as required (not in SQL)
    val filteredOffers: StateFlow<List<OfferWithBusiness>> = combine(
        activeOffers,
        _selectedCategory
    ) { offers, category ->
        if (category.isNullOrBlank()) {
            offers
        } else {
            offers.filter { it.category.equals(category, ignoreCase = true) }
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // Featured offers row shows offers where isFeatured = true from the current active list
    val featuredOffers: StateFlow<List<OfferWithBusiness>> = activeOffers
        .map { list -> list.filter { it.isFeatured } }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    init {
        // TODO: Temporary helper to ensure demo user exists on app startup.
        // Replace this entire demo login block with a real authentication flow in production.
        ensureDemoUserExists()
    }

    /**
     * TODO: Temporary authentication helper method required for demo prototyping.
     * Attempts login with demo credentials ("demo@foodrescue.com", "demo123"), and if it fails,
     * registers the demo user before logging in. Stores the userId in UserSession singleton.
     */
    private fun ensureDemoUserExists() {
        viewModelScope.launch {
            var result = repository.login("demo@foodrescue.com", "demo123")
            if (result is AuthResult.Error) {
                // If demo user does not exist, register the account first
                repository.register("Demo User", "demo@foodrescue.com", "demo123")
                result = repository.login("demo@foodrescue.com", "demo123")
            }

            if (result is AuthResult.Success) {
                val user = result.user
                // Store in simple singleton as required by Requirement 8
                UserSession.currentUserId = user.userId
                UserSession.currentUser = user
                _currentUserId.value = user.userId
            }
        }
    }

    /**
     * Toggles category filter selection.
     * Selecting a category filters the offers; selecting the same category again clears the filter.
     */
    fun toggleCategoryFilter(category: String) {
        if (_selectedCategory.value.equals(category, ignoreCase = true)) {
            _selectedCategory.value = null // Clear filter if tapped again
        } else {
            _selectedCategory.value = category
        }
    }
}
