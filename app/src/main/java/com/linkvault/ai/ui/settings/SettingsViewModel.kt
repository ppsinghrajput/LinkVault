package com.linkvault.ai.ui.settings

import android.content.Context
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.linkvault.ai.data.backup.BackupManager
import com.linkvault.ai.data.settings.AppSettings
import com.linkvault.ai.data.settings.SettingsRepository
import com.linkvault.ai.data.settings.ThemeMode
import com.linkvault.ai.work.ReadReminderWorker
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class SettingsViewModel @Inject constructor(
    private val settingsRepository: SettingsRepository,
    private val backupManager: BackupManager,
    @ApplicationContext private val context: Context
) : ViewModel() {

    val settings: Flow<AppSettings> = settingsRepository.settings

    private val _messages = MutableSharedFlow<String>()
    val messages = _messages.asSharedFlow()

    fun setThemeMode(mode: ThemeMode) = viewModelScope.launch {
        settingsRepository.setThemeMode(mode)
    }

    fun setDynamicColors(enabled: Boolean) = viewModelScope.launch {
        settingsRepository.setDynamicColors(enabled)
    }

    fun setPinAndEnableLock(pin: String) = viewModelScope.launch {
        settingsRepository.setPin(pin)
        settingsRepository.setLockEnabled(true)
    }

    fun setLockEnabled(enabled: Boolean) = viewModelScope.launch {
        settingsRepository.setLockEnabled(enabled)
    }

    fun setBiometricEnabled(enabled: Boolean) = viewModelScope.launch {
        settingsRepository.setBiometricEnabled(enabled)
    }

    fun setRemindersEnabled(enabled: Boolean) = viewModelScope.launch {
        settingsRepository.setRemindersEnabled(enabled)
        if (enabled) ReadReminderWorker.schedule(context) else ReadReminderWorker.cancel(context)
    }

    suspend fun verifyPin(pin: String): Boolean = settingsRepository.verifyPin(pin)

    fun exportJson(uri: Uri) = viewModelScope.launch {
        runCatching {
            context.contentResolver.openOutputStream(uri)?.use { backupManager.exportJson(it) }
        }.onSuccess { _messages.emit("Exported JSON backup") }
            .onFailure { _messages.emit("Export failed: ${it.message}") }
    }

    fun exportCsv(uri: Uri) = viewModelScope.launch {
        runCatching {
            context.contentResolver.openOutputStream(uri)?.use { backupManager.exportCsv(it) }
        }.onSuccess { _messages.emit("Exported CSV backup") }
            .onFailure { _messages.emit("Export failed: ${it.message}") }
    }

    fun import(uri: Uri) = viewModelScope.launch {
        runCatching {
            context.contentResolver.openInputStream(uri)?.use { backupManager.import(it) } ?: 0
        }.onSuccess { _messages.emit("Imported $it bookmarks") }
            .onFailure { _messages.emit("Import failed: ${it.message}") }
    }
}
