package com.example.foodrescue.ui.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.foodrescue.FoodRescueApp
import com.example.foodrescue.data.ReservationDetails
import com.example.foodrescue.data.UserSession
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/**
 * ViewModel for My Reservations Screen.
 * Observes live reservations list and money saved from FoodRepository for the demo user.
 */
class ReservationsViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = (application as FoodRescueApp).repository

    private val userId: Long
        get() = UserSession.currentUserId ?: 1L

    // Live flow of reservations for the current user
    val myReservations: StateFlow<List<ReservationDetails>> = repository.myReservations(userId)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // Live flow of total money saved (treats null as 0.0)
    val moneySaved: StateFlow<Double> = repository.moneySaved(userId)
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
