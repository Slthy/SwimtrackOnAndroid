package com.aborsato.swimtrack.auth

import android.util.Patterns
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

data class AuthUiState(
    val checkingSession: Boolean = true,
    val user: AuthUser? = null,
    val remembered: RememberedCredentials = RememberedCredentials(),
    val loading: Boolean = false,
    val error: String? = null,
)

class AuthViewModel(private val repository: AuthRepository, private val credentialsStore: CredentialsStore) : ViewModel() {
    private val mutableState = MutableStateFlow(AuthUiState())
    val state: StateFlow<AuthUiState> = mutableState.asStateFlow()
    init {
        viewModelScope.launch { credentialsStore.credentials.collect { mutableState.value = mutableState.value.copy(remembered = it) } }
        viewModelScope.launch { repository.users.collect { mutableState.value = mutableState.value.copy(checkingSession = false, user = it, loading = false) } }
    }
    fun login(email: String, password: String, remember: Boolean) = authenticate(email, password, remember, false)
    fun signup(email: String, password: String, remember: Boolean) = authenticate(email, password, remember, true)
    private fun authenticate(email: String, password: String, remember: Boolean, signup: Boolean) {
        if (!Patterns.EMAIL_ADDRESS.matcher(email).matches()) { mutableState.value = mutableState.value.copy(error = "Enter a valid email address."); return }
        if (password.length < 8) { mutableState.value = mutableState.value.copy(error = "Password must contain at least 8 characters."); return }
        viewModelScope.launch {
            mutableState.value = mutableState.value.copy(loading = true, error = null)
            val result = if (signup) repository.signup(email, password) else repository.login(email, password)
            if (result is AuthResult.Success) credentialsStore.save(email, password, remember)
            mutableState.value = mutableState.value.copy(loading = false, error = (result as? AuthResult.Failure)?.message)
        }
    }
    fun signOut() = repository.signOut()
    fun clearError() { mutableState.value = mutableState.value.copy(error = null) }
    class Factory(private val repository: AuthRepository, private val store: CredentialsStore) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST") override fun <T : ViewModel> create(modelClass: Class<T>): T = AuthViewModel(repository, store) as T
    }
}
