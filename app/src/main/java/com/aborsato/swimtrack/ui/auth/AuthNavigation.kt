package com.aborsato.swimtrack.ui.auth

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.aborsato.swimtrack.R
import com.aborsato.swimtrack.auth.AuthUiState
import com.aborsato.swimtrack.auth.AuthViewModel

@Composable fun AuthNavigation(state: AuthUiState, viewModel: AuthViewModel) {
    var username by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var rememberCredentials by remember { mutableStateOf(true) }
    LaunchedEffect(state.remembered) {
        if (username.isBlank()) username = state.remembered.email
        if (password.isBlank()) password = state.remembered.password
        rememberCredentials = state.remembered.enabled
    }
    Column(Modifier.fillMaxSize().padding(horizontal = 24.dp, vertical = 48.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        Text(stringResource(R.string.welcome_back), style = MaterialTheme.typography.headlineMedium)
        Text(stringResource(R.string.login_explanation))
        OutlinedTextField(username, { username = it }, label = { Text(stringResource(R.string.username)) },
            singleLine = true, enabled = !state.loading, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(password, { password = it }, label = { Text(stringResource(R.string.password)) },
            visualTransformation = PasswordVisualTransformation(), singleLine = true,
            enabled = !state.loading, modifier = Modifier.fillMaxWidth())
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            val rememberDescription = stringResource(R.string.remember_credentials_description)
            Switch(rememberCredentials, { rememberCredentials = it }, enabled = !state.loading,
                modifier = Modifier.semantics { contentDescription = rememberDescription })
            Text(stringResource(R.string.remember_credentials), Modifier.padding(top = 12.dp))
        }
        state.error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
        Button(onClick = { viewModel.login(username, password, rememberCredentials) },
            enabled = !state.loading, modifier = Modifier.fillMaxWidth()) {
            if (state.loading) CircularProgressIndicator() else Text(stringResource(R.string.sign_in))
        }
    }
}
