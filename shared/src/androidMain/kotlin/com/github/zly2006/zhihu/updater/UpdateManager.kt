/*
 * Zhihu++ - Free & Ad-Free Zhihu client for all platforms.
 * Copyright (C) 2024-2026, zly2006 <i@zly2006.me>
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published by
 * the Free Software Foundation (version 3 only).
 *
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 * GNU Affero General Public License for more details.
 *
 * You should have received a copy of the GNU Affero General Public License
 * along with this program.  If not, see <https://www.gnu.org/licenses/>.
 */

package com.github.zly2006.zhihu.updater

import android.content.Context
import android.content.Intent
import android.util.Log
import androidx.core.content.FileProvider
import androidx.core.net.toUri
import com.github.zly2006.zhihu.account.androidZhihuAccountStore
import com.github.zly2006.zhihu.platform.androidSettingsStore
import com.github.zly2006.zhihu.platform.isLiteVariant
import com.github.zly2006.zhihu.updater.GithubRelease
import com.github.zly2006.zhihu.updater.UpdateManager.UpdateState.Downloading
import com.github.zly2006.zhihu.updater.extractGithubReleaseNotes
import com.github.zly2006.zhihu.updater.fetchLatestZhihuRelease
import com.github.zly2006.zhihu.updater.githubReleaseDownloadCandidates
import com.github.zly2006.zhihu.util.toUserFacingError
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.withContext
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import java.security.MessageDigest

object UpdateManager {
    private const val AUTO_CHECK_INTERVAL_MILLIS = 3 * 60 * 60 * 1000L
    private const val CONNECT_TIMEOUT_MILLIS = 10_000
    private const val READ_TIMEOUT_MILLIS = 30_000
    private const val PROGRESS_STEP = 0.01f
    private const val PROGRESS_INTERVAL_MILLIS = 200L

    /**
     * 自动检查更新要跳过的版本
     */
    private const val PREF_SKIPPED_VERSION = "skippedVersion"
    private const val PREF_LAST_UPDATE_CHECK = "lastUpdateCheck"

    sealed class UpdateState {
        object NoUpdate : UpdateState()

        object Checking : UpdateState()

        object Latest : UpdateState()

        data class UpdateAvailable(
            val version: SemanticVersion,
            val releaseNotes: String?,
            val downloadUrl: String,
            val sha256: String? = null,
            val downloadError: String? = null,
            val opensExternally: Boolean = false,
        ) : UpdateState()

        data class Downloading(
            val progress: Float? = null,
        ) : UpdateState()

        data class Downloaded(
            val file: File,
        ) : UpdateState()

        data class Error(
            val message: String,
        ) : UpdateState()
    }

    val updateState = MutableStateFlow<UpdateState>(UpdateState.NoUpdate)

    private fun Context.versionName(): String = runCatching {
        packageManager.getPackageInfo(packageName, 0).versionName
    }.getOrNull() ?: "0.0.0"

    /**
     * 设置跳过的版本
     */
    fun skipVersion(context: Context, version: String) {
        androidSettingsStore(context).putString(PREF_SKIPPED_VERSION, version)
    }

    /**
     * 检查是否需要进行自动更新检查（避免频繁检查）
     */
    private fun shouldPerformAutoCheck(context: Context): Boolean {
        val settings = androidSettingsStore(context)
        return (System.currentTimeMillis() - settings.getLong(PREF_LAST_UPDATE_CHECK, 0)) >= AUTO_CHECK_INTERVAL_MILLIS
    }

    suspend fun getLatestVersion(context: Context): GithubRelease {
        val client = androidZhihuAccountStore(context).client.httpClient()
        return fetchLatestZhihuRelease(client)
    }

    /**
     * 自动检查更新（在应用启动时调用）
     */
    suspend fun autoCheckForUpdate(context: Context): Boolean {
        if (!shouldPerformAutoCheck(context)) return false
        Log.i("UpdateManager", "Performing auto update check")

        try {
            updateState.value = UpdateState.Checking
            androidSettingsStore(context).putLong(PREF_LAST_UPDATE_CHECK, System.currentTimeMillis())

            val currentVersion = SemanticVersion.fromString(context.versionName())
            val skippedVersion = androidSettingsStore(context).getStringOrNull(PREF_SKIPPED_VERSION)

            val latestResponse = getLatestVersion(context)
            Log.i("UpdateManager", "Latest version response: $latestResponse")
            val latestVersion = latestResponse.tagName.takeIf { it.isNotBlank() }?.let { SemanticVersion.fromString(it) }
            val latestDownloadInfo = latestResponse.extractAndroidDownloadInfo(isLiteVariant)

            if (latestVersion != null && latestVersion > currentVersion) {
                val versionString = latestVersion.toString()
                if (skippedVersion != versionString) {
                    updateState.value = UpdateState.UpdateAvailable(
                        version = latestVersion,
                        releaseNotes = latestResponse.body?.let(::extractGithubReleaseNotes),
                        downloadUrl = latestDownloadInfo.browserDownloadUrl,
                        sha256 = latestDownloadInfo.sha256,
                        opensExternally = latestDownloadInfo.opensExternally,
                    )
                    return true
                }
                updateState.value = UpdateState.Latest
            } else {
                updateState.value = UpdateState.Latest
            }
        } catch (e: Exception) {
            Log.e("UpdateManager", "Error checking for updates", e)
            updateState.value = UpdateState.Error(e.toUserFacingError().message)
        }

        return false
    }

    suspend fun checkForUpdate(context: Context) {
        try {
            updateState.value = UpdateState.Checking
            androidSettingsStore(context).putLong(PREF_LAST_UPDATE_CHECK, System.currentTimeMillis())

            val currentVersion = SemanticVersion.fromString(context.versionName())
            val latestResponse = getLatestVersion(context)
            val latestVersion = latestResponse.tagName.takeIf { it.isNotBlank() }?.let { SemanticVersion.fromString(it) }
            val releaseNotes = latestResponse.body?.let(::extractGithubReleaseNotes)
            val downloadInfo = latestResponse.extractAndroidDownloadInfo(isLiteVariant)

            if (latestVersion != null && latestVersion > currentVersion) {
                updateState.value = UpdateState.UpdateAvailable(
                    version = latestVersion,
                    releaseNotes = releaseNotes,
                    downloadUrl = downloadInfo.browserDownloadUrl,
                    sha256 = downloadInfo.sha256,
                    opensExternally = downloadInfo.opensExternally,
                )
            } else {
                updateState.value = UpdateState.Latest
            }
        } catch (e: Exception) {
            updateState.value = UpdateState.Error(e.toUserFacingError().message)
        }
    }

    suspend fun downloadUpdate(
        context: Context,
        downloadUrl: String,
        sha256: String?,
    ) {
        val state = updateState.value
        if (state !is UpdateState.UpdateAvailable) return
        try {
            if (state.opensExternally) {
                context.startActivity(
                    Intent(Intent.ACTION_VIEW, downloadUrl.toUri()).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
                )
                return
            }
            updateState.value = Downloading(null)

            val file = withContext(Dispatchers.IO) {
                val apkFile = File(context.cacheDir, "update.apk")
                val result = downloadWithMirrorFallback(githubReleaseDownloadCandidates(downloadUrl)) { candidate ->
                    downloadApkCandidate(candidate, apkFile, sha256) { progress ->
                        updateState.value = Downloading(progress)
                    }
                }
                result.getOrThrow()
            }
            updateState.value = UpdateState.Downloaded(file)
        } catch (e: CancellationException) {
            updateState.value = state
            throw e
        } catch (e: Exception) {
            Log.e("UpdateManager", "Failed to download update", e)
            updateState.value = state.copy(downloadError = "更新下载失败，请检查网络后重试")
        }
    }

    private fun downloadApkCandidate(
        url: String,
        target: File,
        expectedSha256: String?,
        onProgress: (Float?) -> Unit,
    ): File {
        val temp = File(target.parentFile, "${target.name}.part")
        if (temp.exists()) temp.delete()
        val connection = (URL(url).openConnection() as HttpURLConnection).apply {
            connectTimeout = CONNECT_TIMEOUT_MILLIS
            readTimeout = READ_TIMEOUT_MILLIS
            instanceFollowRedirects = true
            setRequestProperty("User-Agent", "Zhihu-lite-Android")
        }
        try {
            val code = connection.responseCode
            if (code !in 200..299) error("HTTP $code")
            val totalBytes = connection.contentLengthLong.takeIf { it > 0L }
            val digest = MessageDigest.getInstance("SHA-256")
            val header = ByteArray(4)
            var headerFilled = 0
            var downloaded = 0L
            var lastProgress = -1f
            var lastReportAt = 0L
            connection.inputStream.use { input ->
                temp.outputStream().use { output ->
                    val buffer = ByteArray(16 * 1024)
                    while (true) {
                        val count = input.read(buffer)
                        if (count < 0) break
                        if (headerFilled < header.size) {
                            val copyCount = minOf(count, header.size - headerFilled)
                            buffer.copyInto(header, headerFilled, 0, copyCount)
                            headerFilled += copyCount
                        }
                        output.write(buffer, 0, count)
                        digest.update(buffer, 0, count)
                        downloaded += count
                        val progress = totalBytes?.let { (downloaded.toFloat() / it).coerceIn(0f, 1f) }
                        val now = System.currentTimeMillis()
                        if (progress == null) {
                            if (now - lastReportAt >= PROGRESS_INTERVAL_MILLIS) {
                                lastReportAt = now
                                onProgress(null)
                            }
                        } else if (lastProgress < 0f || progress - lastProgress >= PROGRESS_STEP || now - lastReportAt >= PROGRESS_INTERVAL_MILLIS) {
                            lastProgress = progress
                            lastReportAt = now
                            onProgress(progress)
                        }
                    }
                }
            }
            if (downloaded == 0L || headerFilled < header.size || !apkZipHeaderMatches(header)) {
                error("下载内容不是有效的 APK")
            }
            if (!expectedSha256.isNullOrBlank()) {
                val actualSha256 = digest.digest().joinToString("") { byte -> "%02x".format(byte) }
                if (!actualSha256.equals(expectedSha256, ignoreCase = true)) {
                    error("安装包校验失败")
                }
            }
            if (target.exists()) target.delete()
            if (!temp.renameTo(target)) {
                temp.copyTo(target, overwrite = true)
                temp.delete()
            }
            return target
        } catch (e: Exception) {
            temp.delete()
            throw e
        } finally {
            connection.disconnect()
        }
    }

    fun installUpdate(context: Context, file: File) {
        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.provider",
            file,
        )
        val intent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(uri, "application/vnd.android.package-archive")
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_GRANT_READ_URI_PERMISSION
        }
        context.startActivity(intent)
    }
}
