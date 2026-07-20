package com.linkvault.ai

import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.linkvault.ai.ui.lock.LockScreen
import com.linkvault.ai.ui.navigation.LinkVaultNavGraph
import com.linkvault.ai.ui.settings.SettingsViewModel
import com.linkvault.ai.ui.theme.LinkVaultTheme
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class MainActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val startBookmarkId = intent?.getLongExtra(EXTRA_BOOKMARK_ID, -1L) ?: -1L

        setContent {
            val settingsViewModel: SettingsViewModel = hiltViewModel()
            val settings by settingsViewModel.settings.collectAsStateWithLifecycle(initialValue = null)
            val current = settings

            if (current == null) {
                Box(Modifier.fillMaxSize().background(Color(0xFF2563EB)))
            } else {
                LinkVaultTheme(
                    themeMode = current.themeMode,
                    dynamicColor = current.dynamicColors
                ) {
                    var unlocked by rememberSaveable { mutableStateOf(false) }
                    if (current.lockEnabled && current.hasPin && !unlocked) {
                        LockScreen(
                            biometricEnabled = current.biometricEnabled,
                            onVerifyPin = settingsViewModel::verifyPin,
                            onUnlocked = { unlocked = true }
                        )
                    } else {
                        LinkVaultNavGraph(startBookmarkId = startBookmarkId)
                    }
                }
            }
        }
    }

    companion object {
        const val EXTRA_BOOKMARK_ID = "extra_bookmark_id"
    }
}
