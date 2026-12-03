package com.example.foodrescue.ui.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.foodrescue.FoodRescueApp
import com.example.foodrescue.data.AuthResult
import com.example.foodrescue.data.Business
import com.example.foodrescue.data.CancelResult
import com.example.foodrescue.data.OfferWithBusiness
import com.example.foodrescue.data.ReserveResult
import com.example.foodrescue.data.ReservationDetails
import com.example.foodrescue.data.User
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

@OptIn(ExperimentalCoroutinesApi::class)
class FoodViewModel(application: Application) : AndroidViewModel(application) {
    private val repository = (application as FoodRescueApp).repository
    private val sessionManager = (application as FoodRescueApp).sessionManager

    val currentUser: StateFlow<User?> = sessionManager.userId
        .flatMapLatest { id ->
            if (id != null) repository.user(id)
            else flowOf(null)
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    private val _authError = MutableStateFlow<String?>(null)
    val authError: StateFlow<String?> = _authError.asStateFlow()

    val activeOffers: StateFlow<List<OfferWithBusiness>> = repository.activeOffers()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val businesses: StateFlow<List<Business>> = repository.businessList()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val myReservations: StateFlow<List<ReservationDetails>> = sessionManager.userId
        .flatMapLatest { userId ->
            if (userId != null) repository.myReservations(userId)
            else flowOf(emptyList())
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val moneySaved: StateFlow<Double> = sessionManager.userId
        .flatMapLatest { userId ->
            if (userId != null) repository.moneySaved(userId)
            else flowOf(0.0)
        }
        .map { it ?: 0.0 }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0.0)

    fun login(email: String, pass: String) {
        viewModelScope.launch {
            _authError.value = null
            when (val res = repository.login(email, pass)) {
                is AuthResult.Success -> sessionManager.saveUser(res.user.userId)
                is AuthResult.Error -> _authError.value = res.message
            }
        }
    }

    fun register(name: String, email: String, pass: String) {
        viewModelScope.launch {
            _authError.value = null
            when (val res = repository.register(name, email, pass)) {
                is AuthResult.Success -> sessionManager.saveUser(res.user.userId)
                is AuthResult.Error -> _authError.value = res.message
            }
        }
    }

    fun logout() {
        viewModelScope.launch {
            sessionManager.clear()
        }
    }

    suspend fun reserveOffer(offerId: Long): ReserveResult {
        val userId = sessionManager.userId.first() ?: return ReserveResult.Error("Please log in first")
        return repository.reserve(userId, offerId)
    }

    fun cancelReservation(reservationId: Long, onResult: (Boolean, String?) -> Unit) {
        viewModelScope.launch {
            when (val res = repository.cancel(reservationId)) {
                is CancelResult.Success -> onResult(true, null)
                is CancelResult.Error -> onResult(false, res.message)
            }
        }
    }

    fun markCollected(reservationId: Long) {
        viewModelScope.launch {
            repository.markCollected(reservationId)
        }
    }

    fun updateProfile(updatedUser: User) {
        viewModelScope.launch {
            repository.updateUser(updatedUser)
        }
    }
}
