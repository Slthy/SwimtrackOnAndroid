package com.aborsato.swimtrack.auth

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
    fun login(username: String, password: String, remember: Boolean) {
        val normalized = username.trim().lowercase()
        if (!normalized.matches(Regex("[a-z0-9.-]{3,80}"))) { mutableState.value = mutableState.value.copy(error = "Enter your SwimTrack username."); return }
        if (password.length !in 6..64) { mutableState.value = mutableState.value.copy(error = "Enter your SwimTrack password."); return }
        viewModelScope.launch {
            mutableState.value = mutableState.value.copy(loading = true, error = null)
            val result = repository.login(normalized, password)
            if (result is AuthResult.Success) credentialsStore.save(normalized, password, remember)
            mutableState.value = mutableState.value.copy(loading = false, error = (result as? AuthResult.Failure)?.message)
        }
    }
    fun signOut() = repository.signOut()
    fun clearError() { mutableState.value = mutableState.value.copy(error = null) }
    class Factory(private val repository: AuthRepository, private val store: CredentialsStore) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST") override fun <T : ViewModel> create(modelClass: Class<T>): T = AuthViewModel(repository, store) as T
    }
}
