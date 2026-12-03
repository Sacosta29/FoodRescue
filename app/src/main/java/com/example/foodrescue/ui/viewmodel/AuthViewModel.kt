package com.example.foodrescue.ui.viewmodel

import android.app.Application
import android.util.Patterns
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.foodrescue.FoodRescueApp
import com.example.foodrescue.data.AuthResult
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/**
 * ViewModel for Authentication screens (Login and Sign-up).
 * Manages form state, inline validation errors, AuthResult errors, and loading state.
 */
class AuthViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = (application as FoodRescueApp).repository
    private val sessionManager = (application as FoodRescueApp).sessionManager

    // Loading indicator state
    private val _isLoading = MutableStateFlow(false)
    val isLoading: StateFlow<Boolean> = _isLoading.asStateFlow()

    // AuthResult.Error inline message state
    private val _authError = MutableStateFlow<String?>(null)
    val authError: StateFlow<String?> = _authError.asStateFlow()

    // Inline field validation errors for Login
    private val _loginEmailError = MutableStateFlow<String?>(null)
    val loginEmailError: StateFlow<String?> = _loginEmailError.asStateFlow()

    private val _loginPasswordError = MutableStateFlow<String?>(null)
    val loginPasswordError: StateFlow<String?> = _loginPasswordError.asStateFlow()

    // Inline field validation errors for Sign-up
    private val _signUpNameError = MutableStateFlow<String?>(null)
    val signUpNameError: StateFlow<String?> = _signUpNameError.asStateFlow()

    private val _signUpEmailError = MutableStateFlow<String?>(null)
    val signUpEmailError: StateFlow<String?> = _signUpEmailError.asStateFlow()

    private val _signUpPasswordError = MutableStateFlow<String?>(null)
    val signUpPasswordError: StateFlow<String?> = _signUpPasswordError.asStateFlow()

    private val _signUpConfirmPasswordError = MutableStateFlow<String?>(null)
    val signUpConfirmPasswordError: StateFlow<String?> = _signUpConfirmPasswordError.asStateFlow()

    /**
     * Clears all validation & auth errors.
     */
    fun clearErrors() {
        _authError.value = null
        _loginEmailError.value = null
        _loginPasswordError.value = null
        _signUpNameError.value = null
        _signUpEmailError.value = null
        _signUpPasswordError.value = null
        _signUpConfirmPasswordError.value = null
    }

    /**
     * Performs login with email and password.
     * Validates input inline first, then calls repository.login(email, password).
     * On success, saves userId to SessionManager and invokes onSuccess.
     */
    fun login(email: String, pass: String, onSuccess: () -> Unit) {
        clearErrors()

        var isValid = true
        val cleanEmail = email.trim()

        if (cleanEmail.isBlank()) {
            _loginEmailError.value = "Email is required"
            isValid = false
        } else if (!Patterns.EMAIL_ADDRESS.matcher(cleanEmail).matches()) {
            _loginEmailError.value = "Please enter a valid email address"
            isValid = false
        }

        if (pass.isBlank()) {
            _loginPasswordError.value = "Password is required"
            isValid = false
        }

        if (!isValid) return

        viewModelScope.launch {
            _isLoading.value = true
            when (val result = repository.login(cleanEmail, pass)) {
                is AuthResult.Success -> {
                    sessionManager.saveUser(result.user.userId)
                    _isLoading.value = false
                    onSuccess()
                }
                is AuthResult.Error -> {
                    _authError.value = result.message
                    _isLoading.value = false
                }
            }
        }
    }

    /**
     * Performs registration with name, email, password, and confirm password.
     * Validates input inline first, then calls repository.register(name, email, password).
     * On success, saves userId to SessionManager and invokes onSuccess.
     */
    fun register(name: String, email: String, pass: String, confirmPass: String, onSuccess: () -> Unit) {
        clearErrors()

        var isValid = true
        val cleanName = name.trim()
        val cleanEmail = email.trim()

        if (cleanName.isBlank()) {
            _signUpNameError.value = "Full name is required"
            isValid = false
        }

        if (cleanEmail.isBlank()) {
            _signUpEmailError.value = "Email is required"
            isValid = false
        } else if (!Patterns.EMAIL_ADDRESS.matcher(cleanEmail).matches()) {
            _signUpEmailError.value = "Please enter a valid email address"
            isValid = false
        }

        if (pass.isBlank()) {
            _signUpPasswordError.value = "Password is required"
            isValid = false
        } else if (pass.length < 6) {
            _signUpPasswordError.value = "Password must be at least 6 characters"
            isValid = false
        }

        if (confirmPass.isBlank()) {
            _signUpConfirmPasswordError.value = "Please confirm your password"
            isValid = false
        } else if (confirmPass != pass) {
            _signUpConfirmPasswordError.value = "Passwords do not match"
            isValid = false
        }

        if (!isValid) return

        viewModelScope.launch {
            _isLoading.value = true
            when (val result = repository.register(cleanName, cleanEmail, pass)) {
                is AuthResult.Success -> {
                    sessionManager.saveUser(result.user.userId)
                    _isLoading.value = false
                    onSuccess()
                }
                is AuthResult.Error -> {
                    _authError.value = result.message
                    _isLoading.value = false
                }
            }
        }
    }
}
