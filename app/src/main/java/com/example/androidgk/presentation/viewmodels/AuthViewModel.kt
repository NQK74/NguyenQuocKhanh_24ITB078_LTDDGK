package com.example.androidgk.presentation.viewmodels

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.androidgk.data.models.User
import com.example.androidgk.data.repository.AuthRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch

data class AuthUiState(
    val isLoading: Boolean = false,
    val user: User? = null,
    val error: String? = null,
    val isLoggedIn: Boolean = false,
    val isRegistrationSuccess: Boolean = false
)

class AuthViewModel : ViewModel() {
    private val authRepository = AuthRepository()
    
    private val _uiState = MutableStateFlow(AuthUiState())
    val uiState: StateFlow<AuthUiState> = _uiState

    init {
        checkIfUserLoggedIn()
    }

    private fun checkIfUserLoggedIn() {
        if (!authRepository.isUserLoggedIn()) {
            _uiState.value = _uiState.value.copy(isLoggedIn = false, user = null)
            return
        }

        val currentUserId = authRepository.getCurrentUserId()
        if (currentUserId == null) {
            _uiState.value = _uiState.value.copy(isLoggedIn = false, user = null)
            return
        }

        viewModelScope.launch {
            val result = authRepository.getUserById(currentUserId)
            result.onSuccess { user ->
                _uiState.value = _uiState.value.copy(
                    isLoggedIn = true,
                    user = user,
                    error = null
                )
            }
            result.onFailure {
                _uiState.value = _uiState.value.copy(isLoggedIn = true)
            }
        }
    }

    fun register(username: String, password: String, role: String) {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isLoading = true, error = null, isRegistrationSuccess = false)
            val result = authRepository.register(username, password, role)
            result.onSuccess {
                _uiState.value = _uiState.value.copy(
                    isLoading = false,
                    user = null,
                    isLoggedIn = false,
                    isRegistrationSuccess = true
                )
            }
            result.onFailure { e ->
                _uiState.value = _uiState.value.copy(
                    isLoading = false,
                    error = e.message ?: "Registration failed",
                    isRegistrationSuccess = false
                )
            }
        }
    }

    fun login(username: String, password: String) {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isLoading = true, error = null, isRegistrationSuccess = false)
            val result = authRepository.login(username, password)
            result.onSuccess { user ->
                _uiState.value = _uiState.value.copy(
                    isLoading = false,
                    user = user,
                    isLoggedIn = true
                )
            }
            result.onFailure { e ->
                _uiState.value = _uiState.value.copy(
                    isLoading = false,
                    error = e.message ?: "Login failed"
                )
            }
        }
    }

    fun logout() {
        viewModelScope.launch {
            val result = authRepository.logout()
            result.onSuccess {
                _uiState.value = AuthUiState(isLoggedIn = false)
            }
            result.onFailure { e ->
                _uiState.value = _uiState.value.copy(
                    error = e.message ?: "Logout failed"
                )
            }
        }
    }

    fun clearError() {
        _uiState.value = _uiState.value.copy(error = null)
    }

    fun consumeRegistrationSuccess() {
        _uiState.value = _uiState.value.copy(isRegistrationSuccess = false)
    }

    fun refreshCurrentUser() {
        checkIfUserLoggedIn()
    }
}
