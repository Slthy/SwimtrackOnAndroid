package com.aborsato.swimtrack.auth

import retrofit2.HttpException
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import retrofit2.http.Body
import retrofit2.http.POST

private data class SignupRequest(val email: String, val password: String)
private data class SignupEnvelope(val data: SignupResponse? = null)
private data class SignupResponse(val created: Boolean)
private interface SignupApi { @POST("api/native/v1/auth/firebase/signup") suspend fun signup(@Body request: SignupRequest): SignupEnvelope }

class RetrofitSignupClient(private val baseUrl: String) : SignupClient {
    override suspend fun register(email: String, password: String): AuthResult {
        if (!baseUrl.startsWith("https://") && !baseUrl.startsWith("http://10.0.2.2")) {
            return AuthResult.Failure("The SwimTrack API URL is not configured.")
        }
        return runCatching {
            Retrofit.Builder().baseUrl(baseUrl.ensureTrailingSlash()).addConverterFactory(GsonConverterFactory.create()).build()
                .create(SignupApi::class.java).signup(SignupRequest(email, password))
            AuthResult.Success
        }.getOrElse { error ->
            val message = if (error is HttpException) when (error.code()) {
                403 -> "This email has not been invited to SwimTrack Mobile."
                409 -> "This invitation or email has already been used."
                503 -> "Mobile registration is not enabled yet."
                else -> "Registration failed (${error.code()})."
            } else error.localizedMessage ?: "Registration failed. Check your connection."
            AuthResult.Failure(message)
        }
    }
}
private fun String.ensureTrailingSlash() = if (endsWith('/')) this else "$this/"
