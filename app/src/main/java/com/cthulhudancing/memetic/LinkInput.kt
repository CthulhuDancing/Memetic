package com.cthulhudancing.memetic

import androidx.compose.runtime.*

/** Retained by Downloads. A share never starts a download on its own. */
class LinkInput {
    var text by mutableStateOf("")
        private set
    var message by mutableStateOf("")
        private set
    var busy by mutableStateOf(false)
        private set
    private var pending by mutableStateOf<String?>(null)
    val hasPending get() = pending != null

    fun edit(value: String) {
        if (busy) return
        text = value.take(8192)
        message = ""
    }

    fun share(value: CharSequence?) {
        val link = value?.take(8192)?.toString()?.trim().orEmpty()
        if (link.isBlank()) return
        if (busy) pending = link else edit(link)
    }

    fun begin(): String? {
        if (busy || text.isBlank()) return null
        busy = true
        message = ""
        return text
    }

    fun finish(result: String) {
        busy = false
        val next = pending
        pending = null
        if (next == null) {
            message = result
        } else {
            text = next
            message = "Previous download · $result\nNew link ready. Tap Save video to start."
        }
    }
}
