package com.hinnka.mycamera.update

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import java.io.File

data class AppUpdateRelease(
    val versionName: String?,
    val downloadUrl: String,
    val fileName: String
)

/**
 * The community fork is distributed through GitHub Releases.
 *
 * It must not call the upstream vendor's update service or silently download and
 * install APKs. Users can get new builds from the fork's release page themselves.
 */
object AppUpdateManager {
    /** False means this build has no background update service to offer in Settings. */
    const val isUpstreamUpdateChannelAvailable: Boolean = false

    val readyApk: StateFlow<File?> = MutableStateFlow(null)

    suspend fun checkForUpdate(currentVersion: String = ""): AppUpdateRelease? = null

    fun startSilentUpdate(context: Context) = Unit

    suspend fun downloadApk(context: Context, release: AppUpdateRelease): File {
        error("In-app APK downloads are disabled in this GitHub community build.")
    }

    fun consumeReadyApk(apkFile: File?) = Unit

    fun startInstall(context: Context, apkFile: File): Boolean = false
}
