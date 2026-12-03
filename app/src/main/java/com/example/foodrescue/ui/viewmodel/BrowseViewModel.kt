package com.example.foodrescue.ui.viewmodel

import android.annotation.SuppressLint
import android.app.Application
import android.location.Location
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.foodrescue.FoodRescueApp
import com.example.foodrescue.data.OfferWithBusiness
import com.example.foodrescue.data.User
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.util.Calendar

/**
 * Indicates which location source is currently being used for distance calculations.
 */
enum class LocationSource(val label: String) {
    DEVICE_GPS("Using your location 📍"),
    SAVED_PROFILE("Using saved profile location 🏠"),
    DEFAULT_DUBLIN("Using default location (Dublin) 📍")
}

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
 * Options for sorting business search results.
 */
enum class SortOption(val label: String) {
    NEAREST("Nearest distance"),
    SOONEST("Soonest pickup")
}

/**
 * Internal helper data class grouping active search filters.
 */
private data class SearchFilters(
    val categories: Set<String>,
    val dietaryTags: Set<String>,
    val timeFilter: PickupTimeFilter,
    val maxDistKm: Float,
    val sortOption: SortOption
)

/**
 * Internal helper data class representing user coordinates.
 */
private data class UserLocation(
    val lat: Double,
    val lng: Double
)

/**
 * Business grouped with its active offers matching the user's active search filters,
 * along with calculated distance from the user's location.
 */
data class BusinessWithOffers(
    val businessId: Long,
    val businessName: String,
    val businessAddress: String,
    val businessLat: Double,
    val businessLng: Double,
    val distanceMeters: Float,
    val offers: List<OfferWithBusiness>,
    val soonestPickupStart: Long
)

/**
 * ViewModel for the Browse Locations Screen.
 * Handles user location fetching with fallback, distance calculations using Location.distanceBetween,
 * category & dietary tag filtering, max distance slider, pickup window filtering, and business grouping.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class BrowseViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = (application as FoodRescueApp).repository
    private val sessionManager = (application as FoodRescueApp).sessionManager
    private val fusedLocationClient = LocationServices.getFusedLocationProviderClient(application)

    // Default Central Dublin coordinates
    private val defaultLat = 53.3498
    private val defaultLng = -6.2603

    // Location state
    private val _userLat = MutableStateFlow(defaultLat)
    val userLat: StateFlow<Double> = _userLat.asStateFlow()

    private val _userLng = MutableStateFlow(defaultLng)
    val userLng: StateFlow<Double> = _userLng.asStateFlow()

    private val _locationSource = MutableStateFlow(LocationSource.DEFAULT_DUBLIN)
    val locationSource: StateFlow<LocationSource> = _locationSource.asStateFlow()

    private val _hasPermissionDenied = MutableStateFlow(false)
    val hasPermissionDenied: StateFlow<Boolean> = _hasPermissionDenied.asStateFlow()

    // Filters state
    private val _selectedCategories = MutableStateFlow<Set<String>>(emptySet())
    val selectedCategories: StateFlow<Set<String>> = _selectedCategories.asStateFlow()

    private val _selectedDietaryTags = MutableStateFlow<Set<String>>(emptySet())
    val selectedDietaryTags: StateFlow<Set<String>> = _selectedDietaryTags.asStateFlow()

    private val _pickupTimeFilter = MutableStateFlow(PickupTimeFilter.ANY)
    val pickupTimeFilter: StateFlow<PickupTimeFilter> = _pickupTimeFilter.asStateFlow()

    private val _maxDistanceKm = MutableStateFlow(10f)
    val maxDistanceKm: StateFlow<Float> = _maxDistanceKm.asStateFlow()

    private val _sortOption = MutableStateFlow(SortOption.NEAREST)
    val sortOption: StateFlow<SortOption> = _sortOption.asStateFlow()

    // Active raw offers stream from Room database
    val activeOffers: StateFlow<List<OfferWithBusiness>> = repository.activeOffers()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // Tracks if user preferences have been pre-selected on initial load
    private var isPrefsInitialized = false

    // Logged in user stream
    private val userStream: StateFlow<User?> = sessionManager.userId
        .flatMapLatest { id ->
            if (id != null) repository.user(id)
            else flowOf(null)
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    init {
        // Pre-select user preferences on startup when user entity is loaded
        viewModelScope.launch {
            userStream.collect { user ->
                if (user != null && !isPrefsInitialized) {
                    isPrefsInitialized = true
                    // Pre-select dietary tags from user profile
                    if (user.dietaryPrefs.isNotBlank()) {
                        val userTags = user.dietaryPrefs.split(",")
                            .map { it.trim() }
                            .filter { it.isNotBlank() }
                            .toSet()
                        _selectedDietaryTags.value = userTags
                    }
                    // Pre-select preferred categories from user profile
                    if (user.preferredCategories.isNotBlank()) {
                        val userCats = user.preferredCategories.split(",")
                            .map { it.trim() }
                            .filter { it.isNotBlank() }
                            .toSet()
                        _selectedCategories.value = userCats
                    }
                    // Fallback location from user profile if GPS is not active
                    if (_locationSource.value == LocationSource.DEFAULT_DUBLIN &&
                        user.latitude != null && user.longitude != null
                    ) {
                        _userLat.value = user.latitude
                        _userLng.value = user.longitude
                        _locationSource.value = LocationSource.SAVED_PROFILE
                    }
                }
            }
        }
    }

    /**
     * Attempts to fetch current device location using FusedLocationProviderClient.
     * Called when location permissions are granted by the user.
     */
    @SuppressLint("MissingPermission")
    fun fetchDeviceLocation() {
        _hasPermissionDenied.value = false
        fusedLocationClient.lastLocation.addOnSuccessListener { location: Location? ->
            if (location != null) {
                _userLat.value = location.latitude
                _userLng.value = location.longitude
                _locationSource.value = LocationSource.DEVICE_GPS
            } else {
                fusedLocationClient.getCurrentLocation(Priority.PRIORITY_BALANCED_POWER_ACCURACY, null)
                    .addOnSuccessListener { currentLocation: Location? ->
                        if (currentLocation != null) {
                            _userLat.value = currentLocation.latitude
                            _userLng.value = currentLocation.longitude
                            _locationSource.value = LocationSource.DEVICE_GPS
                        } else {
                            applyFallbackLocation()
                        }
                    }
                    .addOnFailureListener {
                        applyFallbackLocation()
                    }
            }
        }.addOnFailureListener {
            applyFallbackLocation()
        }
    }

    /**
     * Called when location permissions are denied by the user.
     */
    fun onPermissionDenied() {
        _hasPermissionDenied.value = true
        applyFallbackLocation()
    }

    /**
     * Fallback order: user's saved profile location -> central Dublin.
     */
    private fun applyFallbackLocation() {
        val user = userStream.value
        if (user?.latitude != null && user.longitude != null) {
            _userLat.value = user.latitude
            _userLng.value = user.longitude
            _locationSource.value = LocationSource.SAVED_PROFILE
        } else {
            _userLat.value = defaultLat
            _userLng.value = defaultLng
            _locationSource.value = LocationSource.DEFAULT_DUBLIN
        }
    }

    private val locationFlow = combine(_userLat, _userLng) { lat, lng ->
        UserLocation(lat, lng)
    }

    private val filtersFlow = combine(
        _selectedCategories,
        _selectedDietaryTags,
        _pickupTimeFilter,
        _maxDistanceKm,
        _sortOption
    ) { categories, dietaryTags, pickupTime, maxDist, sort ->
        SearchFilters(categories, dietaryTags, pickupTime, maxDist, sort)
    }

    // Filtered businesses stream
    val filteredBusinesses: StateFlow<List<BusinessWithOffers>> = combine(
        activeOffers,
        locationFlow,
        filtersFlow
    ) { offers, location, filters ->

        // 1. Filter active offers based on user selections
        val matchingOffers = offers.filter { offer ->
            // Category filter: offer matches if no category selected OR offer category is selected
            val categoryMatches = filters.categories.isEmpty() ||
                    filters.categories.any { it.equals(offer.category, ignoreCase = true) }

            // Dietary filter: offer matches if offer dietary tags contain ALL selected dietary tags
            val offerTagList = offer.dietaryTags.split(",")
                .map { it.trim() }
                .filter { it.isNotBlank() }
            val dietaryMatches = filters.dietaryTags.isEmpty() || filters.dietaryTags.all { selectedTag ->
                offerTagList.any { it.equals(selectedTag, ignoreCase = true) }
            }

            // Pickup time window filter
            val timeMatches = when (filters.timeFilter) {
                PickupTimeFilter.ANY -> true
                PickupTimeFilter.MORNING -> getPickupStartHour(offer.pickupStart) < 12
                PickupTimeFilter.AFTERNOON -> getPickupStartHour(offer.pickupStart) in 12..16
                PickupTimeFilter.EVENING -> getPickupStartHour(offer.pickupStart) >= 17
            }

            categoryMatches && dietaryMatches && timeMatches
        }

        // 2. Group matching offers by business
        val groupedByBusiness = matchingOffers.groupBy { it.businessId }

        // 3. Transform grouped offers into BusinessWithOffers with computed distance
        val businessList = groupedByBusiness.mapNotNull { (_, businessOffers) ->
            val firstOffer = businessOffers.first()
            val distanceMeters = calculateDistance(
                location.lat,
                location.lng,
                firstOffer.businessLat,
                firstOffer.businessLng
            )
            val distanceKm = distanceMeters / 1000f

            // Max distance filter
            if (distanceKm > filters.maxDistKm) return@mapNotNull null

            val soonestPickup = businessOffers.minOf { it.pickupStart }

            BusinessWithOffers(
                businessId = firstOffer.businessId,
                businessName = firstOffer.businessName,
                businessAddress = firstOffer.businessAddress,
                businessLat = firstOffer.businessLat,
                businessLng = firstOffer.businessLng,
                distanceMeters = distanceMeters,
                offers = businessOffers.sortedBy { it.pickupStart },
                soonestPickupStart = soonestPickup
            )
        }

        // 4. Sort businesses by selected sort option
        when (filters.sortOption) {
            SortOption.NEAREST -> businessList.sortedBy { it.distanceMeters }
            SortOption.SOONEST -> businessList.sortedBy { it.soonestPickupStart }
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    /**
     * Computes distance in meters using Location.distanceBetween.
     */
    private fun calculateDistance(startLat: Double, startLng: Double, endLat: Double, endLng: Double): Float {
        val results = FloatArray(1)
        Location.distanceBetween(startLat, startLng, endLat, endLng, results)
        return results[0]
    }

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

    fun setMaxDistanceKm(maxKm: Float) {
        _maxDistanceKm.value = maxKm
    }

    fun setSortOption(option: SortOption) {
        _sortOption.value = option
    }

    /**
     * Checks if any non-default filter is currently active.
     */
    val isAnyFilterActive: StateFlow<Boolean> = combine(
        _selectedCategories,
        _selectedDietaryTags,
        _pickupTimeFilter,
        _maxDistanceKm
    ) { categories, tags, time, dist ->
        categories.isNotEmpty() || tags.isNotEmpty() || time != PickupTimeFilter.ANY || dist < 20f
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), false)

    /**
     * Active filter count for badge display.
     */
    val activeFilterCount: StateFlow<Int> = combine(
        _selectedCategories,
        _selectedDietaryTags,
        _pickupTimeFilter,
        _maxDistanceKm
    ) { categories, tags, time, dist ->
        var count = categories.size + tags.size
        if (time != PickupTimeFilter.ANY) count++
        if (dist < 20f) count++
        count
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0)

    /**
     * Resets all search filters to default values.
     */
    fun clearFilters() {
        _selectedCategories.value = emptySet()
        _selectedDietaryTags.value = emptySet()
        _pickupTimeFilter.value = PickupTimeFilter.ANY
        _maxDistanceKm.value = 20f
    }
}
