package com.aborsato.swimtrack

import android.app.Application
import com.aborsato.swimtrack.auth.AuthRepository
import com.aborsato.swimtrack.auth.CredentialsStore
import com.aborsato.swimtrack.auth.EncryptedDataStoreCredentials
import com.aborsato.swimtrack.auth.FirebaseAuthRepository
import com.aborsato.swimtrack.auth.RetrofitSignupClient
import com.aborsato.swimtrack.data.SwimTrackRepository
import com.aborsato.swimtrack.data.LiveAthleteRepository
import com.google.firebase.FirebaseApp
import com.google.firebase.auth.FirebaseAuth
import com.aborsato.swimtrack.reaction.AccelerometerSource
import com.aborsato.swimtrack.reaction.AndroidAccelerometerSource

class SwimTrackApplication : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        val firebaseAuth = if (FirebaseApp.getApps(this).isNotEmpty()) FirebaseAuth.getInstance() else null
        container = AppContainer(
            credentialsStore = EncryptedDataStoreCredentials(this),
            authRepository = FirebaseAuthRepository(this, RetrofitSignupClient(BuildConfig.SWIMTRACK_API_BASE_URL)),
            athleteRepository = LiveAthleteRepository(
                BuildConfig.SWIMTRACK_API_BASE_URL,
                firebaseAuth,
            ),
            accelerometer = AndroidAccelerometerSource(this),
        )
    }
}

data class AppContainer(val credentialsStore: CredentialsStore, val authRepository: AuthRepository, val athleteRepository: SwimTrackRepository, val accelerometer: AccelerometerSource)
