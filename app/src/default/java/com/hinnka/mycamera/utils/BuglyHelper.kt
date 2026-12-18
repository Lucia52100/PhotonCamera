package com.hinnka.mycamera.utils

import android.content.Context

/**
 * The community builds keep crash diagnostics on the device.
 *
 * PLog still writes local logs; this boundary deliberately does not initialize
 * Tencent Bugly or upload device identifiers, user data, or exception reports.
 */
object BuglyHelper {
    fun init(context: Context) = Unit

    fun setUserScene(context: Context, scene: Int) = Unit

    fun putUserData(context: Context, key: String, value: String) = Unit

    fun log(tag: String, msg: String, throwable: Throwable? = null) = Unit

    fun error(throwable: Throwable) = Unit
}
