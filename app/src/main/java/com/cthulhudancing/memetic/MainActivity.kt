package com.cthulhudancing.memetic

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.unit.dp

class MainActivity : ComponentActivity() {
    private val downloads by viewModels<Downloads>()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        if (savedInstanceState == null) receiveShare(intent)
        setContent {
            MaterialTheme(colorScheme = darkColorScheme(
                background = Color(0xFF10191D), primary = Color(0xFF72E6BD)
            )) {
                Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
                    DownloadScreen(downloads)
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        receiveShare(intent)
    }

    private fun receiveShare(intent: Intent) {
        if (intent.action == Intent.ACTION_SEND) {
            downloads.input.share(intent.getCharSequenceExtra(Intent.EXTRA_TEXT))
        }
    }
}

@Composable
private fun DownloadScreen(model: Downloads) {
    val input = model.input
    val focus = LocalFocusManager.current
    Column(
        Modifier.safeDrawingPadding().imePadding().verticalScroll(rememberScrollState()).padding(24.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        Spacer(Modifier.height(16.dp))
        Text("Memetic", style = MaterialTheme.typography.displayMedium)
        Text("Save a public Instagram or X video you have permission to download.")
        OutlinedTextField(
            value = input.text,
            onValueChange = input::edit,
            label = { Text("Post or Reel link") },
            modifier = Modifier.fillMaxWidth(),
            maxLines = 4,
            enabled = !input.busy
        )
        if (input.busy) {
            if (input.hasPending) {
                Text("Latest shared link waiting. It will appear when this download ends.")
            }
            val n = model.percent
            Text(when {
                model.cancelling -> "Cancelling…"
                n == -1 -> "Finding the video…"
                n == -2 -> "Downloading…"
                n == 100 -> "Saving to Gallery…"
                else -> "Downloading · $n%"
            })
            if (n in 0..99) {
                LinearProgressIndicator(progress = { n / 100f }, modifier = Modifier.fillMaxWidth())
            } else {
                LinearProgressIndicator(Modifier.fillMaxWidth())
            }
            OutlinedButton(onClick = model::cancel, enabled = !model.cancelling) { Text("Cancel") }
        } else {
            Button(
                onClick = { focus.clearFocus(); model.start() },
                enabled = input.text.isNotBlank(),
                modifier = Modifier.fillMaxWidth().heightIn(min = 54.dp)
            ) { Text("Save video") }
            if (input.message.isNotBlank()) Text(input.message, color = MaterialTheme.colorScheme.primary)
        }
        Text("Keep Memetic open until saving finishes. For posts with several videos, only the first compatible MP4 is saved.",
            style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}
