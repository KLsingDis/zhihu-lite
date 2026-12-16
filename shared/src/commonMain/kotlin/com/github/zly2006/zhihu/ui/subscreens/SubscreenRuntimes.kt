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

package com.github.zly2006.zhihu.ui.subscreens

import androidx.compose.runtime.Composable
import com.github.zly2006.zhihu.ui.TtsState
import kotlinx.coroutines.flow.StateFlow

sealed interface SystemUpdateState {
    data object NoUpdate : SystemUpdateState

    data object Checking : SystemUpdateState

    data object Latest : SystemUpdateState

    data class UpdateAvailable(
        val version: String,
        val releaseNotes: String?,
        val downloadUrl: String,
        val sha256: String? = null,
        val downloadError: String? = null,
    ) : SystemUpdateState

    data class Downloading(
        val progress: Float? = null,
    ) : SystemUpdateState

    data object Downloaded : SystemUpdateState

    data class Error(
        val message: String,
    ) : SystemUpdateState
}

@Composable
expect fun rememberSystemUpdateState(): StateFlow<SystemUpdateState>

interface SystemUpdateChecker {
    suspend fun check()
}

interface SystemUpdateVersionSkipper {
    fun skip(version: String)
}

interface SystemUpdateDownloader {
    suspend fun download(
        url: String,
        sha256: String?,
    )
}

interface DownloadedSystemUpdateInstaller {
    suspend fun install()
}

fun friendlyUpdateErrorMessage(rawMessage: String?): String {
    val raw = rawMessage.orEmpty()
    return when {
        raw.contains("404") -> "暂无可用更新信息，请稍后再试"
        raw.contains("timeout", ignoreCase = true) -> "检查更新超时，请检查网络连接"
        raw.contains("403") -> "更新服务暂时不可用，请稍后重试"
        else -> "暂时无法获取更新信息，请检查网络后重试"
    }
}

@Composable
expect fun rememberSystemUpdateChecker(): SystemUpdateChecker

@Composable
expect fun rememberSystemUpdateVersionSkipper(): SystemUpdateVersionSkipper

@Composable
expect fun rememberSystemUpdateDownloader(): SystemUpdateDownloader

@Composable
expect fun rememberDownloadedSystemUpdateInstaller(): DownloadedSystemUpdateInstaller

expect fun resetSystemUpdateState()

expect fun setSystemUpdateError(message: String)

expect val isApkUpdateInstallSupported: Boolean

data class DeveloperInfoSnapshot(
    val networkStatus: String = "网络状态：未知",
    val powerSaveModeText: String? = null,
    val continuousUsageDurationMs: Long = 0L,
    val ttsState: TtsState = TtsState.Uninitialized,
    val currentTtsEngineLabel: String = "未初始化",
    val availableTtsEngineLabels: List<String> = emptyList(),
)

@Composable
expect fun rememberDeveloperInfo(): DeveloperInfoSnapshot
