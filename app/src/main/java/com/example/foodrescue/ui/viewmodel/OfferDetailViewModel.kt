package com.example.foodrescue.ui.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.viewModelScope
import com.example.foodrescue.FoodRescueApp
import com.example.foodrescue.data.OfferWithBusiness
import com.example.foodrescue.data.ReserveResult
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/**
 * ViewModel for Offer Detail Screen.
 * Reads offerId from SavedStateHandle navigation arguments, exposes live offer state flow from Room,
 * and handles reserving mystery bags for the logged-in user from SessionManager.
 */
class OfferDetailViewModel(
    application: Application,
    savedStateHandle: SavedStateHandle
) : AndroidViewModel(application) {

    private val repository = (application as FoodRescueApp).repository
    private val sessionManager = (application as FoodRescueApp).sessionManager

    // Extract offerId from SavedStateHandle arguments
    val offerId: Long = savedStateHandle.get<Long>("offerId")
        ?: savedStateHandle.get<String>("offerId")?.toLongOrNull()
        ?: 0L

    // Observe live offer stream from database (updates automatically when quantity changes)
    val offer: StateFlow<OfferWithBusiness?> = repository.offer(offerId)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    // Reservation process loading state
    private val _isReserving = MutableStateFlow(false)
    val isReserving: StateFlow<Boolean> = _isReserving.asStateFlow()

    // Successful reservation result to show confirmation dialog
    private val _reserveSuccess = MutableStateFlow<ReserveResult.Success?>(null)
    val reserveSuccess: StateFlow<ReserveResult.Success?> = _reserveSuccess.asStateFlow()

    // Error message state to show in Snackbar
    private val _errorMessage = MutableStateFlow<String?>(null)
    val errorMessage: StateFlow<String?> = _errorMessage.asStateFlow()

    /**
     * Reserves a mystery bag for the currently logged-in user.
     * Decrements stock and creates reservation in a single Room transaction.
     */
    fun reserveOffer() {
        if (_isReserving.value) return
        val currentOfferId = offer.value?.offerId ?: offerId

        viewModelScope.launch {
            _isReserving.value = true
            val userId = sessionManager.userId.first()
            if (userId == null) {
                _errorMessage.value = "Please log in to reserve an offer"
                _isReserving.value = false
                return@launch
            }

            when (val result = repository.reserve(userId, currentOfferId)) {
                is ReserveResult.Success -> {
                    _reserveSuccess.value = result
                }
                is ReserveResult.Error -> {
                    _errorMessage.value = result.message
                }
            }
            _isReserving.value = false
        }
    }

    /**
     * Clears the confirmation dialog state.
     */
    fun dismissSuccessDialog() {
        _reserveSuccess.value = null
    }

    /**
     * Clears the error message snackbar state.
     */
    fun clearErrorMessage() {
        _errorMessage.value = null
    }
}
