package com.example.foodrescue.ui.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.foodrescue.FoodRescueApp
import com.example.foodrescue.data.OfferWithBusiness
import com.example.foodrescue.data.User
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn

/**
 * ViewModel for the Home Screen.
 * Manages active offers, category filtering, user dietary preference filtering,
 * and featured offers.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class HomeViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = (application as FoodRescueApp).repository
    private val sessionManager = (application as FoodRescueApp).sessionManager

    // Category filter state (null means no category filter is active)
    private val _selectedCategory = MutableStateFlow<String?>(null)
    val selectedCategory: StateFlow<String?> = _selectedCategory.asStateFlow()

    // Toggle for overriding dietary filtering ("Show all")
    private val _showAllOffers = MutableStateFlow(false)
    val showAllOffers: StateFlow<Boolean> = _showAllOffers.asStateFlow()

    // Logged-in user entity stream
    val currentUser: StateFlow<User?> = sessionManager.userId
        .flatMapLatest { id ->
            if (id != null) repository.user(id)
            else flowOf(null)
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    // User's saved dietary preferences as a set of tags
    val userDietaryPrefs: StateFlow<Set<String>> = currentUser
        .map { user ->
            user?.dietaryPrefs?.split(",")
                ?.map { it.trim() }
                ?.filter { it.isNotBlank() }
                ?.toSet() ?: emptySet()
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptySet())

    // Raw active offers stream from the repository
    val activeOffers: StateFlow<List<OfferWithBusiness>> = repository.activeOffers()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // Filtered offers stream (filtered by category and user dietary preferences in ViewModel)
    val filteredOffers: StateFlow<List<OfferWithBusiness>> = combine(
        activeOffers,
        _selectedCategory,
        userDietaryPrefs,
        _showAllOffers
    ) { offers, category, dietaryPrefs, showAll ->
        offers.filter { offer ->
            // Category filter check
            val categoryMatches = category.isNullOrBlank() ||
                    offer.category.equals(category, ignoreCase = true)

            // Dietary filter check: offer must contain ALL saved user dietary preferences (unless showAll is enabled)
            val offerTags = offer.dietaryTags.split(",")
                .map { it.trim() }
                .filter { it.isNotBlank() }

            val dietaryMatches = showAll || dietaryPrefs.isEmpty() || dietaryPrefs.all { prefTag ->
                offerTags.any { it.equals(prefTag, ignoreCase = true) }
            }

            categoryMatches && dietaryMatches
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // Featured offers row matching active filters
    val featuredOffers: StateFlow<List<OfferWithBusiness>> = filteredOffers
        .map { list -> list.filter { it.isFeatured } }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    /**
     * Toggles category filter selection.
     */
    fun toggleCategoryFilter(category: String) {
        if (_selectedCategory.value.equals(category, ignoreCase = true)) {
            _selectedCategory.value = null
        } else {
            _selectedCategory.value = category
        }
    }

    /**
     * Toggles the "Show all" override to bypass user dietary preference filtering.
     */
    fun toggleShowAllOffers() {
        _showAllOffers.value = !_showAllOffers.value
    }
}
