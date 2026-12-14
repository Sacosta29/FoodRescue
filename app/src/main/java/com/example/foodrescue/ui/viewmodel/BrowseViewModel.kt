package com.example.foodrescue.ui.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.foodrescue.FoodRescueApp
import com.example.foodrescue.data.Business
import com.example.foodrescue.data.OfferWithBusiness
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import java.util.Calendar

/**
 * Options for pickup time window filtering.
 */
enum class PickupTimeFilter(val label: String) {
    ANY("Any time"),
    MORNING("Morning (before 12:00)"),
    AFTERNOON("Afternoon (12:00 - 17:00)"),
    EVENING("Evening (after 17:00)")
}

/**
 * Business grouped with its active offers matching the user's active search filters.
 */
data class BusinessWithOffers(
    val businessId: Long,
    val businessName: String,
    val businessAddress: String,
    val businessType: String,
    val offers: List<OfferWithBusiness>,
    val soonestPickupStart: Long
)

/**
 * ViewModel for the Browse Locations Screen.
 * Lists all businesses that have active offers, grouped by business.
 * Supports filtering by categories, dietary tags, and pickup time window.
 */
class BrowseViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = (application as FoodRescueApp).repository

    // Filters state
    private val _selectedCategories = MutableStateFlow<Set<String>>(emptySet())
    val selectedCategories: StateFlow<Set<String>> = _selectedCategories.asStateFlow()

    private val _selectedDietaryTags = MutableStateFlow<Set<String>>(emptySet())
    val selectedDietaryTags: StateFlow<Set<String>> = _selectedDietaryTags.asStateFlow()

    private val _pickupTimeFilter = MutableStateFlow(PickupTimeFilter.ANY)
    val pickupTimeFilter: StateFlow<PickupTimeFilter> = _pickupTimeFilter.asStateFlow()

    // Active raw offers stream from Room database
    val activeOffers: StateFlow<List<OfferWithBusiness>> = repository.activeOffers()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // All businesses stream from Room database
    val allBusinesses: StateFlow<List<Business>> = repository.businessList()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // Filtered businesses grouped with matching active offers
    val filteredBusinesses: StateFlow<List<BusinessWithOffers>> = combine(
        activeOffers,
        allBusinesses,
        _selectedCategories,
        _selectedDietaryTags,
        _pickupTimeFilter
    ) { offers, businesses, categories, dietaryTags, pickupTime ->

        val businessMap = businesses.associateBy { it.businessId }

        // 1. Filter active offers based on category, dietary tags, and pickup time
        val matchingOffers = offers.filter { offer ->
            // Category filter
            val categoryMatches = categories.isEmpty() ||
                    categories.any { it.equals(offer.category, ignoreCase = true) }

            // Dietary filter: offer must contain ALL selected dietary tags
            val offerTagList = offer.dietaryTags.split(",")
                .map { it.trim() }
                .filter { it.isNotBlank() }
            val dietaryMatches = dietaryTags.isEmpty() || dietaryTags.all { selectedTag ->
                offerTagList.any { it.equals(selectedTag, ignoreCase = true) }
            }

            // Pickup time window filter based on pickupStart
            val timeMatches = when (pickupTime) {
                PickupTimeFilter.ANY -> true
                PickupTimeFilter.MORNING -> getPickupStartHour(offer.pickupStart) < 12
                PickupTimeFilter.AFTERNOON -> getPickupStartHour(offer.pickupStart) in 12..16
                PickupTimeFilter.EVENING -> getPickupStartHour(offer.pickupStart) >= 17
            }

            categoryMatches && dietaryMatches && timeMatches
        }

        // 2. Group matching offers by business
        val groupedByBusiness = matchingOffers.groupBy { it.businessId }

        // 3. Transform grouped offers into BusinessWithOffers
        groupedByBusiness.mapNotNull { (bId, businessOffers) ->
            if (businessOffers.isEmpty()) return@mapNotNull null
            val firstOffer = businessOffers.first()
            val businessObj = businessMap[bId]

            val bName = businessObj?.name ?: firstOffer.businessName
            val bAddress = businessObj?.address ?: firstOffer.businessAddress
            val bType = businessObj?.businessType ?: firstOffer.category
            val soonestPickup = businessOffers.minOf { it.pickupStart }

            BusinessWithOffers(
                businessId = bId,
                businessName = bName,
                businessAddress = bAddress,
                businessType = bType,
                offers = businessOffers.sortedBy { it.pickupStart },
                soonestPickupStart = soonestPickup
            )
        }.sortedBy { it.soonestPickupStart }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private fun getPickupStartHour(pickupStartMillis: Long): Int {
        val cal = Calendar.getInstance().apply { timeInMillis = pickupStartMillis }
        return cal.get(Calendar.HOUR_OF_DAY)
    }

    // Toggle Category Selection
    fun toggleCategory(category: String) {
        val current = _selectedCategories.value.toMutableSet()
        if (current.contains(category)) {
            current.remove(category)
        } else {
            current.add(category)
        }
        _selectedCategories.value = current
    }

    // Toggle Dietary Tag Selection
    fun toggleDietaryTag(tag: String) {
        val current = _selectedDietaryTags.value.toMutableSet()
        if (current.contains(tag)) {
            current.remove(tag)
        } else {
            current.add(tag)
        }
        _selectedDietaryTags.value = current
    }

    fun setPickupTimeFilter(filter: PickupTimeFilter) {
        _pickupTimeFilter.value = filter
    }

    /**
     * Checks if any search filter is active.
     */
    val isAnyFilterActive: StateFlow<Boolean> = combine(
        _selectedCategories,
        _selectedDietaryTags,
        _pickupTimeFilter
    ) { categories, tags, time ->
        categories.isNotEmpty() || tags.isNotEmpty() || time != PickupTimeFilter.ANY
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), false)

    /**
     * Active filter count for badge display.
     */
    val activeFilterCount: StateFlow<Int> = combine(
        _selectedCategories,
        _selectedDietaryTags,
        _pickupTimeFilter
    ) { categories, tags, time ->
        var count = categories.size + tags.size
        if (time != PickupTimeFilter.ANY) count++
        count
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0)

    /**
     * Resets all filters.
     */
    fun clearFilters() {
        _selectedCategories.value = emptySet()
        _selectedDietaryTags.value = emptySet()
        _pickupTimeFilter.value = PickupTimeFilter.ANY
    }
}
