package com.voltpoint.app.data.local

import android.content.Context
import androidx.core.content.edit
import java.security.GeneralSecurityException
import java.security.ProviderException
import java.util.Base64

interface KeyValueStore {
    fun getString(key: String): String?
    fun putString(key: String, value: String)
    fun remove(key: String)
}

class SharedPreferencesStore(context: Context, fileName: String = FILE_NAME) : KeyValueStore {
    private val prefs = context.applicationContext.getSharedPreferences(fileName, Context.MODE_PRIVATE)

    override fun getString(key: String): String? = prefs.getString(key, null)

    override fun putString(key: String, value: String) {
        prefs.edit(commit = true) { putString(key, value) }
    }

    override fun remove(key: String) {
        prefs.edit(commit = true) { remove(key) }
    }

    companion object {

        const val FILE_NAME = "voltpoint_session"
    }
}

class SessionStorage(
    private val store: KeyValueStore,
    private val cipher: TokenCipher,
) {
    fun saveToken(token: String) {
        val encrypted = cipher.encrypt(token.toByteArray(Charsets.UTF_8))
        store.putString(KEY_TOKEN, Base64.getEncoder().encodeToString(encrypted))
    }

    fun readToken(): String? {
        val stored = store.getString(KEY_TOKEN) ?: return null
        return try {
            String(cipher.decrypt(Base64.getDecoder().decode(stored)), Charsets.UTF_8).takeIf { it.isNotEmpty() }
        } catch (_: GeneralSecurityException) {
            discard()
        } catch (_: IllegalArgumentException) {
            discard()
        } catch (_: ProviderException) {
            discard()
        }
    }

    fun clear() {
        store.remove(KEY_TOKEN)
    }

    private fun discard(): String? {
        clear()
        return null
    }

    private companion object {
        const val KEY_TOKEN = "access_token_encrypted"
    }
}
