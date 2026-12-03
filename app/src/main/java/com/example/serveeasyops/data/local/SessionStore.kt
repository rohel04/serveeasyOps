package com.example.serveeasyops.data.local

import android.content.Context
import androidx.core.content.edit
import androidx.security.crypto.EncryptedSharedPreferences
import androidx.security.crypto.MasterKey
import com.example.serveeasyops.data.model.Session
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class SessionStore @Inject constructor(@ApplicationContext context: Context) {

    private val prefs by lazy {
        val key = MasterKey.Builder(context).setKeyScheme(MasterKey.KeyScheme.AES256_GCM).build()
        EncryptedSharedPreferences.create(
            context,
            "session_prefs",
            key,
            EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
            EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM
        )
    }

    private val _session = MutableStateFlow(load())
    val session: StateFlow<Session?> = _session.asStateFlow()

    val token: String?
        get() = _session.value?.token

    fun save(session: Session) {
        prefs.edit {
            putString(KEY_TOKEN, session.token)
            putString(KEY_ROLE, session.role)
            putString(KEY_NAME, session.name)
            putLong(KEY_EXPIRES, session.expiresAt)
        }
        _session.value = session
    }

    fun clear() {
        prefs.edit { clear() }
        _session.value = null
    }

    private fun load(): Session? {
        val token = prefs.getString(KEY_TOKEN, null) ?: return null
        val expiresAt = prefs.getLong(KEY_EXPIRES, 0)
        if (expiresAt < System.currentTimeMillis()) {
            prefs.edit { clear() }
            return null
        }
        return Session(
            token = token,
            role = prefs.getString(KEY_ROLE, "") ?: "",
            name = prefs.getString(KEY_NAME, "") ?: "",
            expiresAt = expiresAt
        )
    }

    private companion object {
        const val KEY_TOKEN = "token"
        const val KEY_ROLE = "role"
        const val KEY_NAME = "name"
        const val KEY_EXPIRES = "expires_at"
    }
}
