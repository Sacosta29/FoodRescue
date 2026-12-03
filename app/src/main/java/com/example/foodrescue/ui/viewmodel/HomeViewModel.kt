package com.example.foodrescue.ui.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.foodrescue.FoodRescueApp
import com.example.foodrescue.data.OfferWithBusiness
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn

/**
 * ViewModel for the Home Screen.
 * Manages active offers, category filtering, and featured offers.
 */
class HomeViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = (application as FoodRescueApp).repository
    private val sessionManager = (application as FoodRescueApp).sessionManager

    // Category filter state (null means no category filter is active)
    private val _selectedCategory = MutableStateFlow<String?>(null)
    val selectedCategory: StateFlow<String?> = _selectedCategory.asStateFlow()

    // Logged-in user ID stream from SessionManager
    val currentUserId: StateFlow<Long?> = sessionManager.userId
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    // Raw active offers stream from the repository (unfiltered)
    val activeOffers: StateFlow<List<OfferWithBusiness>> = repository.activeOffers()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // Category filtering is done in Kotlin/ViewModel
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
