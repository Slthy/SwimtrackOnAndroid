package com.aborsato.swimtrack.ui.auth

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.aborsato.swimtrack.R
import com.aborsato.swimtrack.auth.AuthUiState
import com.aborsato.swimtrack.auth.AuthViewModel

@Composable fun AuthNavigation(state: AuthUiState, viewModel: AuthViewModel) {
    val navigation = rememberNavController()
    NavHost(navigation, startDestination = "login") {
        composable("login") { AuthForm(state, false, { e, p, r -> viewModel.login(e, p, r) }) { viewModel.clearError(); navigation.navigate("signup") } }
        composable("signup") { AuthForm(state, true, { e, p, r -> viewModel.signup(e, p, r) }) { viewModel.clearError(); navigation.popBackStack() } }
    }
}

@Composable private fun AuthForm(state: AuthUiState, signup: Boolean, submit: (String, String, Boolean) -> Unit, alternate: () -> Unit) {
    var email by remember { mutableStateOf("") }; var password by remember { mutableStateOf("") }
    var confirmation by remember { mutableStateOf("") }; var rememberCredentials by remember { mutableStateOf(true) }
    var localError by remember { mutableStateOf<String?>(null) }
    LaunchedEffect(state.remembered) {
        if (email.isBlank()) email = state.remembered.email
        if (password.isBlank()) password = state.remembered.password
        rememberCredentials = state.remembered.enabled
    }
    Column(Modifier.fillMaxSize().padding(horizontal = 24.dp, vertical = 48.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        Text(stringResource(if (signup) R.string.create_account else R.string.welcome_back), style = MaterialTheme.typography.headlineMedium)
        Text(stringResource(if (signup) R.string.signup_explanation else R.string.login_explanation))
        OutlinedTextField(email, { email = it }, label = { Text(stringResource(R.string.email)) }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email), singleLine = true, enabled = !state.loading, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(password, { password = it }, label = { Text(stringResource(R.string.password)) }, visualTransformation = PasswordVisualTransformation(), singleLine = true, enabled = !state.loading, modifier = Modifier.fillMaxWidth())
        if (signup) OutlinedTextField(confirmation, { confirmation = it }, label = { Text(stringResource(R.string.confirm_password)) }, visualTransformation = PasswordVisualTransformation(), singleLine = true, enabled = !state.loading, modifier = Modifier.fillMaxWidth())
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            val rememberDescription = stringResource(R.string.remember_credentials_description)
            Switch(rememberCredentials, { rememberCredentials = it }, enabled = !state.loading, modifier = Modifier.semantics { contentDescription = rememberDescription })
            Text(stringResource(R.string.remember_credentials), Modifier.padding(top = 12.dp))
        }
        (localError ?: state.error)?.let { Text(it, color = MaterialTheme.colorScheme.error) }
        Button(onClick = { localError = if (signup && password != confirmation) "Passwords do not match." else null; if (localError == null) submit(email, password, rememberCredentials) }, enabled = !state.loading, modifier = Modifier.fillMaxWidth()) {
            if (state.loading) CircularProgressIndicator() else Text(stringResource(if (signup) R.string.sign_up else R.string.sign_in))
        }
        OutlinedButton(onClick = alternate, enabled = !state.loading, modifier = Modifier.fillMaxWidth()) { Text(stringResource(if (signup) R.string.back_to_login else R.string.need_account)) }
    }
}
