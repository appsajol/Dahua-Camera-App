package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

private val Context.dvrDataStore: DataStore<Preferences> by preferencesDataStore(name = "camdeck_dvr_prefs")

class DvrPreferencesStore(private val context: Context) {

    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    private object Keys {
        val SAVED_PROFILES = stringPreferencesKey("saved_dvr_profiles")
        val LAST_CONFIG = stringPreferencesKey("last_dvr_config")
        val APP_SETTINGS = stringPreferencesKey("app_settings")
    }

    val savedProfiles: Flow<List<DvrConnectionConfig>> = context.dvrDataStore.data.map { prefs ->
        val raw = prefs[Keys.SAVED_PROFILES] ?: return@map emptyList()
        runCatching {
            json.decodeFromString<List<DvrConnectionConfig>>(raw).map(::decryptConfig)
        }.getOrDefault(emptyList())
    }

    val lastConfig: Flow<DvrConnectionConfig?> = context.dvrDataStore.data.map { prefs ->
        val raw = prefs[Keys.LAST_CONFIG] ?: return@map null
        runCatching {
            decryptConfig(json.decodeFromString<DvrConnectionConfig>(raw))
        }.getOrNull()
    }

    val appSettings: Flow<AppSettings> = context.dvrDataStore.data.map { prefs ->
        val raw = prefs[Keys.APP_SETTINGS] ?: return@map AppSettings()
        runCatching { json.decodeFromString<AppSettings>(raw) }.getOrDefault(AppSettings())
    }

    suspend fun saveProfile(config: DvrConnectionConfig) {
        val encrypted = encryptConfig(config)
        context.dvrDataStore.edit { prefs ->
            prefs[Keys.LAST_CONFIG] = json.encodeToString(encrypted)
            val current = prefs[Keys.SAVED_PROFILES]?.let {
                runCatching { json.decodeFromString<List<DvrConnectionConfig>>(it) }.getOrDefault(emptyList())
            } ?: emptyList()

            val updated = listOf(encrypted) + current.filterNot {
                it.id == config.id || (
                    it.host.equals(config.host, ignoreCase = true) &&
                        it.effectiveRtspPort == config.effectiveRtspPort &&
                        it.devicePort == config.devicePort
                    )
            }
            prefs[Keys.SAVED_PROFILES] = json.encodeToString(updated.take(10))
        }
    }

    suspend fun saveLastConfigOnly(config: DvrConnectionConfig) {
        val encrypted = encryptConfig(config)
        context.dvrDataStore.edit { prefs ->
            prefs[Keys.LAST_CONFIG] = json.encodeToString(encrypted)
        }
    }

    suspend fun deleteProfile(profileId: String) {
        context.dvrDataStore.edit { prefs ->
            val current = prefs[Keys.SAVED_PROFILES]?.let {
                runCatching { json.decodeFromString<List<DvrConnectionConfig>>(it) }.getOrDefault(emptyList())
            } ?: emptyList()
            prefs[Keys.SAVED_PROFILES] = json.encodeToString(current.filterNot { it.id == profileId })
        }
    }

    suspend fun clearStoredCredentials() {
        context.dvrDataStore.edit { prefs ->
            prefs.remove(Keys.LAST_CONFIG)
            prefs.remove(Keys.SAVED_PROFILES)
        }
    }

    suspend fun updateAppSettings(transform: (AppSettings) -> AppSettings) {
        context.dvrDataStore.edit { prefs ->
            val current = prefs[Keys.APP_SETTINGS]?.let {
                runCatching { json.decodeFromString<AppSettings>(it) }.getOrDefault(AppSettings())
            } ?: AppSettings()
            prefs[Keys.APP_SETTINGS] = json.encodeToString(transform(current))
        }
    }

    private fun encryptConfig(config: DvrConnectionConfig): DvrConnectionConfig {
        return config.copy(password = SecureCredentialCipher.encrypt(config.password))
    }

    private fun decryptConfig(config: DvrConnectionConfig): DvrConnectionConfig {
        return config.copy(password = SecureCredentialCipher.decrypt(config.password))
    }
}
