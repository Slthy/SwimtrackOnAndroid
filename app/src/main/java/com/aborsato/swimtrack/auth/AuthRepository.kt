package com.aborsato.swimtrack.auth

import com.google.gson.JsonParser
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import retrofit2.HttpException
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import retrofit2.http.Body
import retrofit2.http.POST

data class AuthUser(val uid: String, val email: String?)
sealed interface AuthResult { data object Success : AuthResult; data class Failure(val message: String) : AuthResult }

interface AuthRepository {
    val users: Flow<AuthUser?>
    suspend fun login(username: String, password: String): AuthResult
    fun signOut()
}

data class NativeSession(val accessToken: String, val refreshToken: String, val user: NativeSessionUser)
data class NativeSessionUser(val id: String)
data class NativeSessionEnvelope(val data: NativeSession)
private data class LoginRequest(val username: String, val password: String)
private interface NativeAuthApi {
    @POST("api/native/v1/auth/login") suspend fun login(@Body body: LoginRequest): NativeSessionEnvelope
}

class NativeSessionStore {
    private val current = MutableStateFlow<AuthUser?>(null)
    val users: Flow<AuthUser?> = current
    @Volatile private var session: NativeSession? = null

    fun accessToken(): String? = session?.accessToken
    fun refreshToken(): String? = session?.refreshToken
    fun set(value: NativeSession) {
        session = value
        current.value = AuthUser(value.user.id, null)
    }
    fun clear() {
        session = null
        current.value = null
    }
}

class NativeAuthRepository(baseUrl: String, private val sessions: NativeSessionStore) : AuthRepository {
    private val api = if (baseUrl.startsWith("https://") || baseUrl.startsWith("http://10.0.2.2"))
        Retrofit.Builder().baseUrl(baseUrl.trimEnd('/') + "/")
            .addConverterFactory(GsonConverterFactory.create()).build().create(NativeAuthApi::class.java) else null
    override val users: Flow<AuthUser?> = sessions.users

    override suspend fun login(username: String, password: String): AuthResult {
        val service = api ?: return AuthResult.Failure("The SwimTrack API URL is not configured.")
        return runCatching { service.login(LoginRequest(username.trim().lowercase(), password)).data }
            .fold({ sessions.set(it); AuthResult.Success }, { error -> AuthResult.Failure(apiErrorMessage(error)) })
    }

    override fun signOut() = sessions.clear()
}

fun apiErrorMessage(error: Throwable): String {
    if (error is HttpException) {
        val body = error.response()?.errorBody()?.string()
        val message = runCatching {
            JsonParser.parseString(body).asJsonObject.getAsJsonObject("error").get("message").asString
        }.getOrNull()
        return message ?: "SwimTrack rejected the request (${error.code()})."
    }
    return error.localizedMessage ?: "Could not connect to SwimTrack."
}
