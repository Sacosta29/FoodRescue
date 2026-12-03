package com.example.foodrescue.ui.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.foodrescue.FoodRescueApp
import com.example.foodrescue.data.ReservationDetails
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/**
 * ViewModel for My Reservations Screen.
 * Observes live reservations list and money saved from FoodRepository for the logged-in user.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class ReservationsViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = (application as FoodRescueApp).repository
    private val sessionManager = (application as FoodRescueApp).sessionManager

    // Live flow of reservations for the logged-in user
    val myReservations: StateFlow<List<ReservationDetails>> = sessionManager.userId
        .flatMapLatest { userId ->
            if (userId != null) repository.myReservations(userId)
            else flowOf(emptyList())
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // Live flow of total money saved (treats null as 0.0)
    val moneySaved: StateFlow<Double> = sessionManager.userId
        .flatMapLatest { userId ->
            if (userId != null) repository.moneySaved(userId)
            else flowOf(0.0)
        }
        .map { it ?: 0.0 }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0.0)

    /**
     * For testing only: marks a confirmed reservation as collected.
     * Updates database status to 'collected', recalculating money saved automatically.
     */
    fun markCollected(reservationId: Long) {
        viewModelScope.launch {
            repository.markCollected(reservationId)
        }
    }
}
