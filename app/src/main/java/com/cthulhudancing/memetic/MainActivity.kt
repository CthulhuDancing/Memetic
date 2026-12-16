package com.cthulhudancing.memetic

import android.content.ActivityNotFoundException
import android.content.Intent
import androidx.core.net.toUri
import android.widget.Toast
import androidx.compose.foundation.clickable
import androidx.compose.ui.semantics.Role
import androidx.lifecycle.lifecycleScope
import java.io.IOException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.*
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.colorResource
import androidx.compose.ui.unit.dp

class MainActivity : ComponentActivity() {
    private val downloads by viewModels<Downloads>()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val systemBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
        enableEdgeToEdge(statusBarStyle = systemBarStyle, navigationBarStyle = systemBarStyle)
        if (savedInstanceState == null) receiveShare(intent)
        setContent {
            val skyBlue = colorResource(R.color.memetic_sky_blue)
            val navy = colorResource(R.color.memetic_navy)
            val text = Color(0xFFE6EFF7)
            MaterialTheme(colorScheme = darkColorScheme(
                primary = skyBlue,
                onPrimary = navy,
                primaryContainer = navy,
                onPrimaryContainer = text,
                secondary = Color(0xFFABC5DA),
                onSecondary = navy,
                secondaryContainer = Color(0xFF324A60),
                onSecondaryContainer = text,
                background = Color(0xFF101A26),
                onBackground = text,
                surface = Color(0xFF1A2B3C),
                onSurface = text,
                surfaceVariant = Color(0xFF344A5E),
                onSurfaceVariant = Color(0xFFC1D2E2),
                outline = Color(0xFF849BB0),
                outlineVariant = Color(0xFF344A5E)
            )) {
                Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
                    DownloadScreen(downloads, ::openMedia, ::openInstagram)
                }
            }
        }
    }

    private fun openInstagram(url: String) {
        try {
            startActivity(Intent(Intent.ACTION_VIEW, url.toUri()))
        } catch (_: ActivityNotFoundException) {
            Toast.makeText(this, "Install Instagram or a browser to open this post.", Toast.LENGTH_LONG).show()
        } catch (_: SecurityException) {
            Toast.makeText(this, "Could not open Instagram.", Toast.LENGTH_LONG).show()
        }
    }

    private fun openMedia(media: DownloadQueue.Media) {
        val uri = media.uri.toUri()
        lifecycleScope.launch {
            val error = try {
                val readable = withContext(Dispatchers.IO) {
                    contentResolver.openFileDescriptor(uri, "r")?.use { true } == true
                }
                if (!readable) throw IOException()
                startActivity(Intent(Intent.ACTION_VIEW).apply {
                    setDataAndType(uri, media.mimeType)
                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                })
                return@launch
            } catch (_: ActivityNotFoundException) {
                if (media.isVideo) "No video player found. Install an app that plays MP4 files."
                else "No image viewer found. Open the photo from Gallery."
            } catch (_: IOException) {
                "File unavailable. It may have been moved or deleted."
            } catch (_: SecurityException) {
                "Cannot open this file. Check Memetic in Gallery."
            }
            Toast.makeText(this@MainActivity, error, Toast.LENGTH_LONG).show()
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        receiveShare(intent)
    }

    private fun receiveShare(intent: Intent) {
        if (intent.action != Intent.ACTION_SEND || intent.type != "text/plain") return
        // Recents can relaunch the task with its original share intent.
        if (intent.flags and Intent.FLAG_ACTIVITY_LAUNCHED_FROM_HISTORY != 0) return
        downloads.share(intent.getCharSequenceExtra(Intent.EXTRA_TEXT))
        setIntent(Intent(this, MainActivity::class.java).setAction(Intent.ACTION_MAIN))
    }
}

@Composable
private fun DownloadScreen(model: Downloads, openMedia: (DownloadQueue.Media) -> Unit, openInstagram: (String) -> Unit) {
    val q = model.queue
    val focus = LocalFocusManager.current
    val scroll = rememberLazyListState()
    LaunchedEffect(q.latestShareId) {
        if (q.latestShareId != 0L) {
            focus.clearFocus()
            scroll.scrollToItem(0)
        }
    }
    LazyColumn(
        modifier = Modifier.safeDrawingPadding().imePadding(),
        state = scroll,
        contentPadding = PaddingValues(20.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item("title") {
            Text("Memetic", style = MaterialTheme.typography.headlineLarge)
            Text("Share a public Instagram or X post you have permission to save.",
                style = MaterialTheme.typography.bodyMedium)
        }
        item("entry") {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(
                    value = q.text, onValueChange = q::edit, label = { Text("Paste a link") },
                    modifier = Modifier.weight(1f), maxLines = 2
                )
                Button(
                    onClick = { focus.clearFocus(); model.submit() },
                    enabled = q.text.isNotBlank()
                ) { Text(if (q.active == null) "Save" else "Queue") }
            }
        }
        val current = q.active
        if (current != null) {
            item("queue") { Heading("Queue · ${1 + q.waiting.size}") }
            item(current.id) {
                val n = model.percent
                val label = when {
                    model.cancelling -> "Cancelling…"
                    n == -1 -> "Finding media…"
                    n == -2 -> "Downloading…"
                    n == 100 -> "Saving to Gallery…"
                    else -> "Downloading · $n%"
                }
                LinkCard(current, label, progress = n) {
                    TextButton(onClick = model::cancel, enabled = !model.cancelling) { Text("Cancel") }
                }
            }
            itemsIndexed(q.waiting, key = { _, item -> item.id }) { index, item ->
                LinkCard(item, "Waiting · ${index + 1}") {
                    TextButton(onClick = { q.cancelWaiting(item) }) { Text("Cancel") }
                }
            }
        }
        item("history") {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Heading("History · ${q.history.size}")
                Spacer(Modifier.weight(1f))
                if (q.history.isNotEmpty()) {
                    TextButton(onClick = q::clearHistory) { Text("Clear") }
                }
            }
            Text("Closing this window clears the list. Saved photos and videos stay in Gallery.",
                style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        items(q.history, key = { it.item.id }) { result ->
            val label = when (result.status) {
                DownloadQueue.Status.SAVED -> "Saved"
                DownloadQueue.Status.FAILED -> "Failed"
                DownloadQueue.Status.CANCELLED -> "Cancelled"
            }
            val media = result.media
            val action = if (media?.isVideo == true) "Play" else "Open photo"
            LinkCard(
                result.item, label, detail = result.detail,
                failed = result.status == DownloadQueue.Status.FAILED,
                actionLabel = action,
                onOpen = media?.let { { openMedia(it) } }
            ) {
                if (media != null) {
                    Text(action, color = MaterialTheme.colorScheme.primary,
                        style = MaterialTheme.typography.labelLarge)
                } else if (result.instagramUrl != null) {
                    TextButton(onClick = { openInstagram(result.instagramUrl) }) { Text("Open Instagram") }
                } else {
                    TextButton(onClick = { model.retry(result) }) { Text("Retry") }
                }
            }
        }
    }
}

@Composable
private fun Heading(title: String) {
    Text(title, style = MaterialTheme.typography.titleMedium, modifier = Modifier.padding(vertical = 8.dp))
}

private val url = Regex("""https://[^\s<>"]+""", RegexOption.IGNORE_CASE)

@Composable
private fun LinkCard(
    item: DownloadQueue.Item,
    status: String,
    detail: String = "",
    progress: Int? = null,
    failed: Boolean = false,
    actionLabel: String? = null,
    onOpen: (() -> Unit)? = null,
    actions: @Composable RowScope.() -> Unit
) {
    val link = url.find(item.link)?.value?.substringBefore('?')?.substringBefore('#') ?: item.link
    Surface(shape = MaterialTheme.shapes.large) {
        val card = if (onOpen == null) Modifier else Modifier.clickable(
            role = Role.Button, onClickLabel = actionLabel, onClick = onOpen
        )
        Column(card.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(status, Modifier.weight(1f), style = MaterialTheme.typography.labelLarge,
                    color = if (failed) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary)
                actions()
            }
            Text(link, maxLines = 2, overflow = TextOverflow.Ellipsis, style = MaterialTheme.typography.bodyMedium)
            if (detail.isNotEmpty()) {
                Text(detail, Modifier.padding(top = 6.dp), style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            if (progress != null) {
                val bar = Modifier.padding(top = 12.dp).fillMaxWidth()
                if (progress in 0..99) LinearProgressIndicator(progress = { progress / 100f }, modifier = bar)
                else LinearProgressIndicator(modifier = bar)
            }
        }
    }
}
