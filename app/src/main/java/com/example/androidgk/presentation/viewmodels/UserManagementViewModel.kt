package com.example.androidgk.presentation.viewmodels

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.androidgk.data.models.ManagedUser
import com.example.androidgk.data.repository.UserManagementRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch

data class UserManagementUiState(
    val isLoading: Boolean = false,
    val users: List<ManagedUser> = emptyList(),
    val error: String? = null,
    val searchQuery: String = ""
)

class UserManagementViewModel : ViewModel() {
    private val repository = UserManagementRepository()

    private val _uiState = MutableStateFlow(UserManagementUiState())
    val uiState: StateFlow<UserManagementUiState> = _uiState

    fun loadUsers() {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isLoading = true, error = null)
            val result = repository.getAllUsers()
            result.onSuccess { users ->
                _uiState.value = _uiState.value.copy(isLoading = false, users = users)
            }
            result.onFailure { e ->
                _uiState.value = _uiState.value.copy(isLoading = false, error = e.message ?: "Không tải được danh sách user")
            }
        }
    }

    fun searchUsers(query: String) {
        _uiState.value = _uiState.value.copy(searchQuery = query)
        if (query.isBlank()) {
            loadUsers()
            return
        }

        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isLoading = true, error = null)
            val result = repository.searchUsers(query)
            result.onSuccess { users ->
                _uiState.value = _uiState.value.copy(isLoading = false, users = users)
            }
            result.onFailure { e ->
                _uiState.value = _uiState.value.copy(isLoading = false, error = e.message ?: "Không tìm được user")
            }
        }
    }

    fun createUser(user: ManagedUser, onDone: () -> Unit) {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isLoading = true, error = null)
            val result = repository.createUser(user)
            result.onSuccess {
                loadUsers()
                onDone()
            }
            result.onFailure { e ->
                _uiState.value = _uiState.value.copy(isLoading = false, error = e.message ?: "Tạo user thất bại")
            }
        }
    }

    fun updateUser(user: ManagedUser, shouldReloadUsers: Boolean = true, onDone: () -> Unit) {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isLoading = true, error = null)
            val result = repository.updateUser(user)
            result.onSuccess {
                if (shouldReloadUsers) {
                    loadUsers()
                } else {
                    _uiState.value = _uiState.value.copy(isLoading = false, error = null)
                }
                onDone()
            }
            result.onFailure { e ->
                _uiState.value = _uiState.value.copy(isLoading = false, error = e.message ?: "Cập nhật user thất bại")
            }
        }
    }

    fun deleteUser(userId: String) {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isLoading = true, error = null)
            val result = repository.deleteUser(userId)
            result.onSuccess {
                loadUsers()
            }
            result.onFailure { e ->
                _uiState.value = _uiState.value.copy(isLoading = false, error = e.message ?: "Xóa user thất bại")
            }
        }
    }

    fun clearError() {
        _uiState.value = _uiState.value.copy(error = null)
    }
}
