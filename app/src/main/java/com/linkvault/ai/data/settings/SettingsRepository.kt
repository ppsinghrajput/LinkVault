package com.linkvault.ai.data.settings

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import java.security.MessageDigest
import java.security.SecureRandom
import javax.inject.Inject
import javax.inject.Singleton

enum class ThemeMode { SYSTEM, LIGHT, DARK }

data class AppSettings(
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val dynamicColors: Boolean = false,
    val lockEnabled: Boolean = false,
    val biometricEnabled: Boolean = false,
    val hasPin: Boolean = false,
    val remindersEnabled: Boolean = false
)

val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "linkvault_settings")

@Singleton
class SettingsRepository @Inject constructor(
    @ApplicationContext private val context: Context
) {
    private object Keys {
        val THEME = stringPreferencesKey("theme_mode")
        val DYNAMIC = booleanPreferencesKey("dynamic_colors")
        val LOCK = booleanPreferencesKey("lock_enabled")
        val BIOMETRIC = booleanPreferencesKey("biometric_enabled")
        val PIN_HASH = stringPreferencesKey("pin_hash")
        val PIN_SALT = stringPreferencesKey("pin_salt")
        val REMINDERS = booleanPreferencesKey("reminders_enabled")
    }

    val settings: Flow<AppSettings> = context.dataStore.data.map { p ->
        AppSettings(
            themeMode = runCatching { ThemeMode.valueOf(p[Keys.THEME] ?: "SYSTEM") }
                .getOrDefault(ThemeMode.SYSTEM),
            dynamicColors = p[Keys.DYNAMIC] ?: false,
            lockEnabled = p[Keys.LOCK] ?: false,
            biometricEnabled = p[Keys.BIOMETRIC] ?: false,
            hasPin = !p[Keys.PIN_HASH].isNullOrBlank(),
            remindersEnabled = p[Keys.REMINDERS] ?: false
        )
    }

    suspend fun setThemeMode(mode: ThemeMode) =
        context.dataStore.edit { it[Keys.THEME] = mode.name }

    suspend fun setDynamicColors(enabled: Boolean) =
        context.dataStore.edit { it[Keys.DYNAMIC] = enabled }

    suspend fun setLockEnabled(enabled: Boolean) =
        context.dataStore.edit { it[Keys.LOCK] = enabled }

    suspend fun setBiometricEnabled(enabled: Boolean) =
        context.dataStore.edit { it[Keys.BIOMETRIC] = enabled }

    suspend fun setRemindersEnabled(enabled: Boolean) =
        context.dataStore.edit { it[Keys.REMINDERS] = enabled }

    suspend fun setPin(pin: String) {
        val salt = ByteArray(16).also { SecureRandom().nextBytes(it) }
            .joinToString("") { "%02x".format(it) }
        context.dataStore.edit {
            it[Keys.PIN_SALT] = salt
            it[Keys.PIN_HASH] = hash(pin, salt)
        }
    }

    suspend fun verifyPin(pin: String): Boolean {
        val prefs = context.dataStore.data.first()
        val salt = prefs[Keys.PIN_SALT] ?: return false
        val stored = prefs[Keys.PIN_HASH] ?: return false
        return hash(pin, salt) == stored
    }

    private fun hash(pin: String, salt: String): String =
        MessageDigest.getInstance("SHA-256")
            .digest((salt + pin).toByteArray())
            .joinToString("") { "%02x".format(it) }
}
