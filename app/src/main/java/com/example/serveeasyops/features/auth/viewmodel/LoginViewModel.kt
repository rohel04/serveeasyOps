package com.example.serveeasyops.features.auth.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.serveeasyops.domain.repository.AuthRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

data class LoginState(
    val loading: Boolean = false,
    val emailError: String? = null,
    val passwordError: String? = null,
    val error: String? = null
)

@HiltViewModel
class LoginViewModel @Inject constructor(
    private val auth: AuthRepository
) : ViewModel() {

    private val _state = MutableStateFlow(LoginState())
    val state: StateFlow<LoginState> = _state.asStateFlow()

    fun login(email: String, password: String) {
        val emailError = if (!email.contains("@")) "Enter a valid email" else null
        val passwordError = if (password.length < 6) "Minimum 6 characters" else null
        if (emailError != null || passwordError != null) {
            _state.value = LoginState(emailError = emailError, passwordError = passwordError)
            return
        }
        _state.value = LoginState(loading = true)
        viewModelScope.launch {
            auth.login(email.trim(), password)
                .onSuccess { _state.value = LoginState() }
                .onFailure { _state.value = LoginState(error = it.message) }
        }
    }
}
