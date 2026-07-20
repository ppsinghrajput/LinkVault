package com.linkvault.ai.share

import android.content.Intent
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.lifecycleScope
import com.linkvault.ai.MainActivity
import com.linkvault.ai.core.UrlUtils
import com.linkvault.ai.data.repository.BookmarkRepository
import com.linkvault.ai.ui.theme.LinkVaultTheme
import com.linkvault.ai.work.MetadataWorker
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import javax.inject.Inject

/**
 * The entry point from the Android Share Sheet. Saves the shared link instantly,
 * detects duplicates, and schedules background metadata fetching.
 */
@AndroidEntryPoint
class ShareReceiverActivity : ComponentActivity() {

    @Inject
    lateinit var repository: BookmarkRepository

    private sealed interface UiState {
        data object Saving : UiState
        data class Saved(val id: Long) : UiState
        data class Duplicate(val id: Long) : UiState
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val sharedText = intent?.getStringExtra(Intent.EXTRA_TEXT)
        val url = UrlUtils.extractUrl(sharedText)
        if (url == null) {
            Toast.makeText(this, "No link found in shared content", Toast.LENGTH_SHORT).show()
            finish()
            return
        }

        var state by mutableStateOf<UiState>(UiState.Saving)

        lifecycleScope.launch {
            val result = repository.quickSave(url)
            state = if (result.wasDuplicate) {
                UiState.Duplicate(result.id)
            } else {
                MetadataWorker.enqueue(applicationContext, result.id)
                UiState.Saved(result.id)
            }
            if (state is UiState.Saved) {
                delay(1400)
                finish()
            }
        }

        setContent {
            LinkVaultTheme {
                when (val s = state) {
                    is UiState.Saving, is UiState.Saved -> AlertDialog(
                        onDismissRequest = { finish() },
                        icon = {
                            Icon(
                                Icons.Rounded.CheckCircle,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary
                            )
                        },
                        title = { Text(if (s is UiState.Saving) "Saving…" else "Saved to LinkVault") },
                        text = {
                            Column(Modifier.fillMaxWidth()) {
                                Text(
                                    url,
                                    style = MaterialTheme.typography.bodySmall,
                                    modifier = Modifier.padding(top = 4.dp)
                                )
                            }
                        },
                        confirmButton = {
                            if (s is UiState.Saved) {
                                TextButton(onClick = { openBookmark(s.id) }) { Text("View") }
                            }
                        }
                    )

                    is UiState.Duplicate -> AlertDialog(
                        onDismissRequest = { finish() },
                        icon = { Icon(Icons.Rounded.Info, contentDescription = null) },
                        title = { Text("This link is already saved.") },
                        text = { Text("Open the existing bookmark instead?") },
                        confirmButton = {
                            TextButton(onClick = { openBookmark(s.id) }) { Text("Open") }
                        },
                        dismissButton = {
                            TextButton(onClick = { finish() }) { Text("Close") }
                        }
                    )
                }
            }
        }
    }

    private fun openBookmark(id: Long) {
        startActivity(
            Intent(this, MainActivity::class.java).apply {
                putExtra(MainActivity.EXTRA_BOOKMARK_ID, id)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
            }
        )
        finish()
    }
}
