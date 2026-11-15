package com.aborsato.swimtrack.auth

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map

data class RememberedCredentials(val enabled: Boolean = true, val email: String = "", val password: String = "")
interface CredentialsStore { val credentials: Flow<RememberedCredentials>; suspend fun save(email: String, password: String, enabled: Boolean) }
private val Context.credentialDataStore by preferencesDataStore("remembered_credentials")

class EncryptedDataStoreCredentials(private val context: Context) : CredentialsStore {
    private val enabledKey = booleanPreferencesKey("enabled")
    private val emailKey = stringPreferencesKey("email_ciphertext")
    private val passwordKey = stringPreferencesKey("password_ciphertext")
    override val credentials = context.credentialDataStore.data.map { preferences ->
        val enabled = preferences[enabledKey] ?: true
        if (!enabled) RememberedCredentials(enabled = false) else runCatching {
            RememberedCredentials(true, preferences[emailKey]?.let(::decrypt).orEmpty(), preferences[passwordKey]?.let(::decrypt).orEmpty())
        }.getOrElse { RememberedCredentials() }
    }.catch { emit(RememberedCredentials()) }
    override suspend fun save(email: String, password: String, enabled: Boolean) {
        context.credentialDataStore.edit { preferences ->
            preferences[enabledKey] = enabled
            if (enabled) { preferences[emailKey] = encrypt(email); preferences[passwordKey] = encrypt(password) }
            else { preferences.remove(emailKey); preferences.remove(passwordKey) }
        }
    }
    private fun encrypt(value: String): String {
        val cipher = Cipher.getInstance(TRANSFORMATION).apply { init(Cipher.ENCRYPT_MODE, key()) }
        return Base64.encodeToString(cipher.iv + cipher.doFinal(value.toByteArray()), Base64.NO_WRAP)
    }
    private fun decrypt(value: String): String {
        val payload = Base64.decode(value, Base64.NO_WRAP)
        val cipher = Cipher.getInstance(TRANSFORMATION).apply {
            init(Cipher.DECRYPT_MODE, key(), GCMParameterSpec(128, payload.copyOfRange(0, 12)))
        }
        return cipher.doFinal(payload.copyOfRange(12, payload.size)).toString(Charsets.UTF_8)
    }
    private fun key(): SecretKey {
        val store = KeyStore.getInstance("AndroidKeyStore").apply { load(null) }
        (store.getKey(KEY_ALIAS, null) as? SecretKey)?.let { return it }
        return KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, "AndroidKeyStore").run {
            init(KeyGenParameterSpec.Builder(KEY_ALIAS, KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT)
                .setBlockModes(KeyProperties.BLOCK_MODE_GCM).setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE).build())
            generateKey()
        }
    }
    private companion object { const val KEY_ALIAS = "swimtrack-remembered-credentials"; const val TRANSFORMATION = "AES/GCM/NoPadding" }
}
