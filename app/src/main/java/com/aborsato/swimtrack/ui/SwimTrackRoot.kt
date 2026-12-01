package com.aborsato.swimtrack.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.aborsato.swimtrack.AppContainer
import com.aborsato.swimtrack.auth.AuthViewModel
import com.aborsato.swimtrack.ui.auth.AuthNavigation
import com.aborsato.swimtrack.ui.app.AdaptiveSwimTrackApp
import com.aborsato.swimtrack.ui.app.AppViewModel

@Composable fun SwimTrackRoot(container: AppContainer) {
    val auth: AuthViewModel = viewModel(factory = AuthViewModel.Factory(container.authRepository, container.credentialsStore))
    val state by auth.state.collectAsStateWithLifecycle()
    when {
        state.checkingSession -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
        state.user == null -> AuthNavigation(state, auth)
        else -> {
            val app: AppViewModel = viewModel(factory = AppViewModel.Factory(container.athleteRepository))
            AdaptiveSwimTrackApp(app, container.athleteRepository, container.accelerometer, auth::signOut)
        }
    }
}
