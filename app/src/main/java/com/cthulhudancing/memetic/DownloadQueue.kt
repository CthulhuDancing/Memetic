package com.cthulhudancing.memetic

import androidx.compose.runtime.*

// Owned only by the activity's ViewModel. Only the main thread mutates the lists.
class DownloadQueue {
    data class Item(val id: Long, val link: String)
    enum class Status { SAVED, FAILED, CANCELLED }
    data class Media(val uri: String, val mimeType: String) {
        init {
            require(uri.startsWith("content://media/"))
        }

        val isVideo: Boolean get() = mimeType == "video/mp4"
    }

    data class Result(
        val item: Item,
        val status: Status,
        val detail: String,
        val media: Media? = null,
        val instagramUrl: String? = null
    ) {
        init {
            require((status == Status.SAVED) == (media != null))
        }
    }

    private var sequence = 0L
    private val pending = mutableStateListOf<Item>()
    private val finished = mutableStateListOf<Result>()
    var latestShareId by mutableLongStateOf(0L)
        private set
    val waiting: List<Item> get() = pending
    val history: List<Result> get() = finished
    var active by mutableStateOf<Item?>(null)
        private set
    var text by mutableStateOf("")
        private set

    fun edit(value: String) {
        text = value.take(8192)
    }

    // Sharing submits directly without disturbing an unfinished paste.
    fun share(value: CharSequence?) {
        val link = value?.take(8192)?.toString()?.trim().orEmpty()
        if (link.isEmpty()) return
        val item = Item(++sequence, link)
        pending.add(item)
        latestShareId = item.id
    }

    fun submit() {
        val link = text.trim()
        if (link.isEmpty()) return
        pending.add(Item(++sequence, link))
        text = ""
    }

    fun cancelWaiting(item: Item) {
        if (pending.remove(item)) finished.add(0, Result(item, Status.CANCELLED, ""))
    }

    fun retry(result: Result) {
        if (result.status != Status.SAVED && finished.remove(result)) pending.add(result.item)
    }

    fun begin(): Item? {
        if (active != null || pending.isEmpty()) return null
        return pending.removeAt(0).also { active = it }
    }

    fun finish(item: Item, status: Status, detail: String, media: Media? = null, instagramUrl: String? = null) {
        check(active == item)
        finished.add(0, Result(item, status, detail, media, instagramUrl))
        active = null
    }

    fun fail(item: Item, reason: String, fallback: String) {
        val url = audienceUrl.matchEntire(reason)?.groupValues?.get(1)
        val detail = if (url == null) fallback else
            "Instagram limits who can see this post. Open it and choose Download if available."
        finish(item, Status.FAILED, detail, instagramUrl = url)
    }

    private val audienceUrl = Regex("""audience:(https://www\.instagram\.com/(?:reel|p|tv)/[A-Za-z0-9_-]+/)""")

    fun clearHistory() = finished.clear()
}
