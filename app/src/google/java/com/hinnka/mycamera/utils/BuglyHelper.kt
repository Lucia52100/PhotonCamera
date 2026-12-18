package com.hinnka.mycamera.utils

import android.content.Context

object BuglyHelper {
    fun init(context: Context) = Unit

    fun setUserScene(context: Context, scene: Int) = Unit

    fun putUserData(context: Context, key: String, value: String) = Unit

    fun log(tag: String, msg: String, throwable: Throwable? = null) = Unit

    fun error(throwable: Throwable) = Unit
}
