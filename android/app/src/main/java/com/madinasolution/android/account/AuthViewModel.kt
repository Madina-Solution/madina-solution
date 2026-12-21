package com.madinasolution.android.account

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.madinasolution.core.network.AuthUser
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

data class AccountUiState(
    val user: AuthUser? = null,
    val isLoading: Boolean = true,
    val isSubmitting: Boolean = false,
    val error: String? = null,
)

@HiltViewModel
class AuthViewModel @Inject constructor(
    private val repository: AuthRepository,
) : ViewModel() {
    private val _state = MutableStateFlow(AccountUiState())
    val state = _state.asStateFlow()

    init {
        refresh()
    }

    fun refresh() {
        viewModelScope.launch {
            _state.value = _state.value.copy(isLoading = true, error = null)
            try {
                val user = repository.currentUser()
                _state.value = AccountUiState(user = user, isLoading = false)
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                _state.value = AccountUiState(
                    user = null,
                    isLoading = false,
                    error = "Status akun belum dapat dimuat. Periksa koneksi lalu coba lagi.",
                )
            }
        }
    }

    fun login(email: String, password: String) {
        submit {
            repository.login(email, password)
        }
    }

    fun register(name: String, email: String, phone: String, password: String) {
        submit {
            repository.register(name, email, phone, password)
        }
    }

    fun logout() {
        viewModelScope.launch {
            _state.value = _state.value.copy(isSubmitting = true, error = null)
            try {
                repository.logout()
                _state.value = AccountUiState(user = null, isLoading = false)
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (error: Exception) {
                // AuthRepository clears the encrypted local cookie in finally,
                // so the UI must also leave the authenticated state.
                _state.value = AccountUiState(
                    user = null,
                    isLoading = false,
                    error = error.message ?: "Sesi lokal dihapus, tetapi server logout belum terkonfirmasi.",
                )
            }
        }
    }

    fun clearError() {
        _state.value = _state.value.copy(error = null)
    }

    private fun submit(action: suspend () -> AuthUser) {
        viewModelScope.launch {
            _state.value = _state.value.copy(isSubmitting = true, error = null)
            try {
                val user = action()
                _state.value = AccountUiState(user = user, isLoading = false)
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (error: Exception) {
                _state.value = _state.value.copy(
                    isLoading = false,
                    isSubmitting = false,
                    error = error.message ?: "Autentikasi gagal. Silakan coba lagi.",
                )
            }
        }
    }
}
