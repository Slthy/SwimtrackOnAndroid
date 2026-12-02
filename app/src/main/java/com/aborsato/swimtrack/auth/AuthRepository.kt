package com.aborsato.swimtrack.auth

import android.content.Context
import com.google.firebase.FirebaseApp
import com.google.firebase.auth.FirebaseAuth
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await

data class AuthUser(val uid: String, val email: String?)
sealed interface AuthResult { data object Success : AuthResult; data class Failure(val message: String) : AuthResult }

interface AuthRepository {
    val users: Flow<AuthUser?>
    suspend fun login(email: String, password: String): AuthResult
    suspend fun signup(email: String, password: String): AuthResult
    fun signOut()
}
interface SignupClient { suspend fun register(email: String, password: String): AuthResult }

class FirebaseAuthRepository(private val context: Context, private val signupClient: SignupClient) : AuthRepository {
    private fun authOrNull() = if (FirebaseApp.getApps(context).isEmpty()) null else FirebaseAuth.getInstance()
    override val users: Flow<AuthUser?> = callbackFlow {
        val auth = authOrNull()
        if (auth == null) { trySend(null); close(); return@callbackFlow }
        val listener = FirebaseAuth.AuthStateListener { current ->
            trySend(current.currentUser?.let { AuthUser(it.uid, it.email) })
        }
        auth.addAuthStateListener(listener)
        awaitClose { auth.removeAuthStateListener(listener) }
    }
    override suspend fun login(email: String, password: String): AuthResult {
        val auth = authOrNull() ?: return AuthResult.Failure("Firebase is not configured on this build.")
        return runCatching { auth.signInWithEmailAndPassword(email.trim(), password).await() }
            .fold({ AuthResult.Success }, { AuthResult.Failure(it.localizedMessage ?: "Sign in failed.") })
    }
    override suspend fun signup(email: String, password: String): AuthResult {
        val registered = signupClient.register(email.trim(), password)
        return if (registered is AuthResult.Success) login(email, password) else registered
    }
    override fun signOut() { authOrNull()?.signOut() }
}
