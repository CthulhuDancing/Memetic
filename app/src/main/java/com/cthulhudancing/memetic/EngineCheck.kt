package com.cthulhudancing.memetic

import android.content.Context
import com.yausername.youtubedl_android.YoutubeDL
import com.yausername.youtubedl_android.YoutubeDLRequest

// Serialize checks across activity recreation, including first-run runtime extraction.
@Synchronized
internal fun checkEngine(context: Context): String {
    YoutubeDL.init(context)
    fun query(option: String): String {
        val request = YoutubeDLRequest(emptyList()).addOption("--ignore-config").addOption(option)
        val result = YoutubeDL.execute(request, redirectErrorStream = false)
        check(result.exitCode == 0)
        return result.out.trim()
    }

    val version = query("--version")
    check(version.matches(Regex("""\d{4}\.\d{2}\.\d{2}""")))
    val names = query("--list-extractors").lineSequence().map { it.trim().lowercase() }.toSet()
    check("instagram" in names && "twitter" in names)
    return version
}
