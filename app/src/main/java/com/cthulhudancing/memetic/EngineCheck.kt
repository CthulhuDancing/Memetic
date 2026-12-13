package com.cthulhudancing.memetic

import android.content.Context
import com.chaquo.python.Python
import com.chaquo.python.android.AndroidPlatform

// Activity recreation can overlap the first interpreter startup.
@Synchronized
internal fun checkEngine(context: Context): String {
    if (!Python.isStarted()) Python.start(AndroidPlatform(context))
    return Python.getInstance().getModule("engine").callAttr("check_engine").toString()
}
