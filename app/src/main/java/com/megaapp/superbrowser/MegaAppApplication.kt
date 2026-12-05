package com.megaapp.superbrowser

import android.app.Application
import android.content.SharedPreferences
import android.util.Log
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.preferencesDataStore
import androidx.datastore.core.DataStore
import androidx.security.crypto.EncryptedSharedPreferences
import androidx.security.crypto.MasterKey
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob

class MegaAppApplication : Application() {

    companion object {
        const val DATA_STORE_NAME = "megaapp_preferences"
        const val SECURE_PREFERENCES_NAME = "megaapp_secure_preferences"
        const val KEY_PROVIDER_KEYS = "provider_keys"
        const val KEY_SETTINGS = "settings"
        const val KEY_MCP_CONFIG = "mcp_config"
    }

    val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    val dataStore: DataStore<Preferences> by preferencesDataStore(name = DATA_STORE_NAME)

    /**
     * EncryptedSharedPreferences uses an Android Keystore-backed master key.
     * Store API credentials and other secrets here, never in the plain DataStore.
     */
    val securePreferences: SharedPreferences by lazy(LazyThreadSafetyMode.SYNCHRONIZED) {
        val masterKey = MasterKey.Builder(applicationContext)
            .setKeyScheme(MasterKey.KeyScheme.AES256_GCM)
            .build()

        EncryptedSharedPreferences.create(
            applicationContext,
            SECURE_PREFERENCES_NAME,
            masterKey,
            EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
            EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM
        )
    }

    override fun onCreate() {
        super.onCreate()
        try {
            securePreferences
            Log.d("MegaApp", "Secure preferences initialized")
        } catch (e: Exception) {
            Log.e("MegaApp", "Secure preferences initialization failed", e)
        }
    }
}
