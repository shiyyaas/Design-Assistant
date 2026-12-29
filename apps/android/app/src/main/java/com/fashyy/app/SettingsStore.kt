package com.fashyy.app

import android.content.Context
import android.content.SharedPreferences
import androidx.security.crypto.EncryptedSharedPreferences
import androidx.security.crypto.MasterKey

class SettingsStore(context: Context) {
    private val preferences: SharedPreferences =
        context.getSharedPreferences("fashyy_settings", Context.MODE_PRIVATE)

    private val secure: SharedPreferences? = runCatching {
        val masterKey = MasterKey.Builder(context)
            .setKeyScheme(MasterKey.KeyScheme.AES256_GCM)
            .build()
        EncryptedSharedPreferences.create(
            context,
            "fashyy_secure",
            masterKey,
            EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
            EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM,
        )
    }.getOrNull()

    var apiUrl: String
        get() = preferences.getString("api_url", BuildConfig.FASHYY_API_BASE_URL)
            ?: BuildConfig.FASHYY_API_BASE_URL
        set(value) {
            preferences.edit().putString("api_url", value.trim()).apply()
        }

    var token: String?
        get() = secure?.getString("token", null)?.takeIf { it.isNotBlank() }
        set(value) {
            val editor = secure?.edit() ?: return
            if (value.isNullOrBlank()) {
                editor.remove("token")
            } else {
                editor.putString("token", value.trim())
            }
            editor.apply()
        }

    var mode: String?
        get() = preferences.getString("mode", null)
        set(value) { preferences.edit().putString("mode", value).apply() }

    var previousMode: String?
        get() = preferences.getString("demo_previous_mode", null)
        set(value) { preferences.edit().putString("demo_previous_mode", value).apply() }

    var theme: String
        get() = preferences.getString("theme", "Light") ?: "Light"
        set(value) { preferences.edit().putString("theme", value).apply() }

    fun save(apiUrl: String, token: String?) {
        check(token.isNullOrBlank() || secure != null) { "Secure token storage is unavailable." }
        this.apiUrl = apiUrl
        this.token = token
    }
}
