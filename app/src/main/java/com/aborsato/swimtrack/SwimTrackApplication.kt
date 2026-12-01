package com.aborsato.swimtrack

import android.app.Application
import com.aborsato.swimtrack.auth.AuthRepository
import com.aborsato.swimtrack.auth.CredentialsStore
import com.aborsato.swimtrack.auth.EncryptedDataStoreCredentials
import com.aborsato.swimtrack.auth.NativeAuthRepository
import com.aborsato.swimtrack.auth.NativeSessionStore
import com.aborsato.swimtrack.data.SwimTrackRepository
import com.aborsato.swimtrack.data.LiveAthleteRepository
import com.aborsato.swimtrack.reaction.AccelerometerSource
import com.aborsato.swimtrack.reaction.AndroidAccelerometerSource

class SwimTrackApplication : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        val sessions = NativeSessionStore()
        container = AppContainer(
            credentialsStore = EncryptedDataStoreCredentials(this),
            authRepository = NativeAuthRepository(BuildConfig.SWIMTRACK_API_BASE_URL, sessions),
            athleteRepository = LiveAthleteRepository(BuildConfig.SWIMTRACK_API_BASE_URL, sessions),
            accelerometer = AndroidAccelerometerSource(this),
        )
    }
}

data class AppContainer(val credentialsStore: CredentialsStore, val authRepository: AuthRepository, val athleteRepository: SwimTrackRepository, val accelerometer: AccelerometerSource)
