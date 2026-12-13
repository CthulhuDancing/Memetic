package com.cthulhudancing.memetic

import androidx.compose.runtime.*

// Owned only by the activity's ViewModel. Only the main thread mutates the lists.
class DownloadQueue {
    data class Item(val id: Long, val link: String)
    enum class Status { SAVED, FAILED, CANCELLED }
    data class Result(val item: Item, val status: Status, val detail: String)

    private var sequence = 0L
    private val drafts = mutableStateListOf<Item>()
    private val pending = mutableStateListOf<Item>()
    private val finished = mutableStateListOf<Result>()
    val ready: List<Item> get() = drafts
    val waiting: List<Item> get() = pending
    val history: List<Result> get() = finished
    var active by mutableStateOf<Item?>(null)
        private set
    var text by mutableStateOf("")
        private set

    fun edit(value: String) {
        text = value.take(8192)
    }

    // A share from another app requires a tap before it can start network activity.
    fun share(value: CharSequence?) {
        val link = value?.take(8192)?.toString()?.trim().orEmpty()
        if (link.isNotEmpty()) drafts.add(0, Item(++sequence, link))
    }

    fun submit() {
        val link = text.trim()
        if (link.isEmpty()) return
        pending.add(Item(++sequence, link))
        text = ""
    }

    fun confirm(item: Item) {
        if (drafts.remove(item)) pending.add(item)
    }

    fun dismiss(item: Item) {
        drafts.remove(item)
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

    fun finish(item: Item, status: Status, detail: String) {
        check(active == item)
        active = null
        finished.add(0, Result(item, status, detail))
    }

    fun clearHistory() = finished.clear()
}
