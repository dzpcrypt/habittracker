package com.habittracker.app.ui.auth

import androidx.lifecycle.ViewModel
import com.habittracker.app.data.repository.AuthRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

class AuthViewModel(
    private val repository: AuthRepository = AuthRepository()
) : ViewModel() {

    sealed class ResetState {
        object Idle : ResetState()
        object Loading : ResetState()
        object Success : ResetState()
        data class Error(val message: String) : ResetState()
    }

    private val _resetState = MutableStateFlow<ResetState>(ResetState.Idle)
    val resetState: StateFlow<ResetState> = _resetState

    fun sendPasswordReset(email: String) {
        _resetState.value = ResetState.Loading
        repository.sendPasswordReset(email) { success, errorMsg ->
            if (success) {
                _resetState.value = ResetState.Success
            } else {
                _resetState.value = ResetState.Error(errorMsg ?: "Có lỗi xảy ra, vui lòng thử lại")
            }
        }
    }

    fun logout() {
        repository.logout()
    }
}
