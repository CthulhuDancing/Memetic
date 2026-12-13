package com.cthulhudancing.memetic

import android.app.Application
import android.content.ContentValues
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.provider.MediaStore
import androidx.compose.runtime.*
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.chaquo.python.Python
import com.chaquo.python.android.AndroidPlatform
import java.io.File
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicInteger
import kotlinx.coroutines.*

@Synchronized
private fun engine(app: Application): Python {
    if (!Python.isStarted()) Python.start(AndroidPlatform(app))
    return Python.getInstance()
}

class Downloads(private val app: Application) : AndroidViewModel(app) {
    val queue = DownloadQueue()
    var cancelling by mutableStateOf(false)
        private set
    var percent by mutableIntStateOf(-1)
        private set
    private val stop = AtomicBoolean()

    fun cancel() {
        stop.set(true)
        cancelling = true
    }

    override fun onCleared() {
        stop.set(true)
    }

    fun submit() {
        queue.submit()
        startNext()
    }

    fun share(value: CharSequence?) {
        queue.share(value)
        startNext()
    }

    fun retry(result: DownloadQueue.Result) {
        queue.retry(result)
        startNext()
    }

    private fun startNext() {
        val first = queue.begin() ?: return
        viewModelScope.launch {
            var item = first
            while (isActive) {
                cancelling = false
                percent = -1
                stop.set(false)
                val progress = AtomicInteger(-1)
                val poll = launch {
                    while (isActive) {
                        percent = progress.get()
                        delay(200)
                    }
                }
                val result = try {
                    val link = item.link
                    withContext(Dispatchers.IO) { save(link, progress) }
                } finally {
                    poll.cancel()
                }
                when (result) {
                    is Saved -> queue.finish(item, DownloadQueue.Status.SAVED, "Movies/Memetic", result.uri.toString())
                    is Unfinished -> if (stop.get() || result.reason == "cancel") {
                        queue.finish(item, DownloadQueue.Status.CANCELLED, "")
                    } else {
                        queue.finish(item, DownloadQueue.Status.FAILED, errorMessage(result.reason))
                    }
                }
                item = queue.begin() ?: break
            }
        }
    }

    private fun errorMessage(result: String): String =
        when {
            result == "invalid" -> "Paste an Instagram post or Reel, or an X post link starting with https://."
            result == "format" -> "No direct MP4 found. Try another video post."
            result == "restricted" -> "Access was denied. Try a public post that opens without signing in."
            result == "limit" -> "The platform is limiting requests. Try again later."
            result == "timeout" -> "The request timed out. Check your connection and retry."
            result == "incomplete" -> "The video arrived incomplete. Retry the download."
            result == "transfer" -> "Found the video, but the transfer failed. Try saving again."
            result == "lookup" -> "Could not read this post. Check your connection or try another public link."
            result == "space" -> "Free up some phone storage and try again."
            result == "storage" -> "Could not save to Gallery. Check available storage."
            result == "engine" -> "The video engine could not start. Reopen Memetic and try again."
            else -> "Could not fetch the video. Check your connection or try another public link."
        }

    private sealed interface SaveResult
    private class Saved(val uri: Uri) : SaveResult
    private class Unfinished(val reason: String) : SaveResult

    private fun save(input: String, progress: AtomicInteger): SaveResult {
        val file = try {
            File.createTempFile("memetic-", ".mp4", app.cacheDir)
        } catch (_: Exception) {
            return Unfinished("storage")
        }
        try {
            val result = try {
                engine(app).getModule("engine").callAttr("download", input, file.path, stop, progress).toString()
            } catch (_: Exception) {
                return Unfinished("engine")
            }
            if (result != "ok" || stop.get()) return Unfinished(if (stop.get()) "cancel" else result)
            progress.set(100)
            val metadata = MediaMetadataRetriever()
            try {
                metadata.setDataSource(file.path)
                if (metadata.extractMetadata(MediaMetadataRetriever.METADATA_KEY_HAS_VIDEO) != "yes") return Unfinished("format")
            } catch (_: IllegalArgumentException) {
                return Unfinished("format")
            } finally {
                metadata.release()
            }
            return publish(file)
        } catch (_: Exception) {
            return Unfinished("storage")
        } finally {
            file.delete()
        }
    }

    private fun publish(file: File): SaveResult {
        val resolver = app.contentResolver
        val values = ContentValues().apply {
            put(MediaStore.MediaColumns.DISPLAY_NAME, "Memetic-${System.currentTimeMillis()}.mp4")
            put(MediaStore.MediaColumns.MIME_TYPE, "video/mp4")
            put(MediaStore.MediaColumns.RELATIVE_PATH, "Movies/Memetic")
            put(MediaStore.MediaColumns.IS_PENDING, 1)
        }
        val uri = resolver.insert(MediaStore.Video.Media.EXTERNAL_CONTENT_URI, values) ?: return Unfinished("storage")
        var saved = false
        try {
            checkNotNull(resolver.openOutputStream(uri)).use { dest ->
                file.inputStream().use { source ->
                    val buffer = ByteArray(128 * 1024)
                    while (!stop.get()) {
                        val count = source.read(buffer)
                        if (count < 0) break
                        dest.write(buffer, 0, count)
                    }
                }
            }
            if (stop.get()) return Unfinished("cancel")
            values.clear()
            values.put(MediaStore.MediaColumns.IS_PENDING, 0)
            saved = resolver.update(uri, values, null, null) == 1
            return if (saved) Saved(uri) else Unfinished("storage")
        } finally {
            if (!saved) resolver.delete(uri, null, null)
        }
    }
}
