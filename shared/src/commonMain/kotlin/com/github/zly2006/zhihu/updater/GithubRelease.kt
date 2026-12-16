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

import com.github.zly2006.zhihu.util.raiseForStatus
import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.request.get
import kotlinx.coroutines.CancellationException
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

const val ZHIHU_PLUS_PLUS_GITHUB_LATEST_RELEASE_URL = "https://api.github.com/repos/KLsingDis/zhihu-lite/releases/latest"

/** 更新 API 回退镜像（gh-proxy 同时代理 api.github.com，实测 200）。 */
const val GITHUB_RELEASE_API_MIRROR_PREFIX = "https://gh-proxy.com/"

/** APK 下载加速镜像（ghfast 只代理资源下载，不代理 API）。 */
val GITHUB_RELEASE_DOWNLOAD_MIRRORS: List<String> = listOf(
    "https://ghfast.top/",
    "https://gh-proxy.com/",
    "https://gh-proxy.org/",
)

internal val ZHIHU_LITE_RELEASE_API_CANDIDATES: List<String> = listOf(
    ZHIHU_PLUS_PLUS_GITHUB_LATEST_RELEASE_URL,
    GITHUB_RELEASE_API_MIRROR_PREFIX + ZHIHU_PLUS_PLUS_GITHUB_LATEST_RELEASE_URL,
)

@Serializable
data class GithubRelease(
    @SerialName("tag_name") val tagName: String = "",
    @SerialName("html_url") val htmlUrl: String? = null,
    val body: String? = null,
    val assets: List<GithubAsset> = emptyList(),
)

@Serializable
data class GithubAsset(
    val name: String,
    @SerialName("content_type") val contentType: String,
    @SerialName("browser_download_url") val browserDownloadUrl: String,
    val digest: String? = null,
)

fun extractGithubReleaseNotes(body: String): String = body
    .replace("\r\n", "\n")
    .substringAfter("## What's Changed\n")
    .substringBefore("\n**Full Changelog**:")
    .trimEnd('\n')

suspend fun fetchLatestZhihuRelease(
    client: HttpClient,
    candidates: List<String> = ZHIHU_LITE_RELEASE_API_CANDIDATES,
): GithubRelease = fetchFirstValidRelease(candidates) { url ->
    client.get(url).raiseForStatus().body<GithubRelease>()
}

internal suspend fun fetchFirstValidRelease(
    candidates: List<String>,
    fetch: suspend (String) -> GithubRelease,
): GithubRelease {
    var lastError: Throwable? = null
    for (candidate in candidates) {
        try {
            val release = fetch(candidate)
            if (release.tagName.isNotBlank()) return release
            lastError = IllegalStateException("发布信息缺少版本号")
        } catch (e: CancellationException) {
            throw e
        } catch (e: Throwable) {
            lastError = e
        }
    }
    throw lastError ?: IllegalStateException("没有可用的更新检查地址")
}

internal data class AndroidReleaseDownloadInfo(
    val browserDownloadUrl: String,
    val sha256: String? = null,
    val opensExternally: Boolean = false,
)

internal fun GithubRelease.extractAndroidDownloadInfo(isLiteVariant: Boolean): AndroidReleaseDownloadInfo {
    val apkAssets = assets.filter { it.contentType == "application/vnd.android.package-archive" }
    val variant = if (isLiteVariant) "lite" else "full"
    val selectedAsset = apkAssets.firstOrNull { it.name.contains(variant, ignoreCase = true) } ?: apkAssets.firstOrNull()
    if (selectedAsset != null) {
        return AndroidReleaseDownloadInfo(
            browserDownloadUrl = selectedAsset.browserDownloadUrl,
            sha256 = parseSha256Digest(selectedAsset.digest),
        )
    }
    val quarkUrl = Regex("""https://pan\.quark\.cn/s/[A-Za-z0-9_-]+(?:\?[A-Za-z0-9._~%!$&*+,;=:@/?-]+)?""")
        .find(body.orEmpty())
        ?.value
        ?: error("发布中未找到 APK 或夸克网盘下载链接")
    return AndroidReleaseDownloadInfo(browserDownloadUrl = quarkUrl, opensExternally = true)
}

internal fun parseSha256Digest(digest: String?): String? {
    val value = digest?.trim()?.lowercase() ?: return null
    if (!value.startsWith("sha256:")) return null
    val hex = value.removePrefix("sha256:")
    return hex.takeIf { it.length == 64 && it.all { ch -> ch in '0'..'9' || ch in 'a'..'f' } }
}

/** 镜像优先、官方兜底的下载候选；非 GitHub URL 原样返回。 */
fun githubReleaseDownloadCandidates(url: String): List<String> =
    if (url.startsWith("https://github.com/")) {
        GITHUB_RELEASE_DOWNLOAD_MIRRORS.map { prefix -> prefix + url } + url
    } else {
        listOf(url)
    }

internal fun apkZipHeaderMatches(header: ByteArray): Boolean =
    header.size >= 4 &&
        header[0] == 0x50.toByte() &&
        header[1] == 0x4B.toByte() &&
        header[2] == 0x03.toByte() &&
        header[3] == 0x04.toByte()

internal suspend fun <T> downloadWithMirrorFallback(
    candidates: List<String>,
    attempt: suspend (String) -> T,
): Result<T> {
    var lastError: Throwable? = null
    for (candidate in candidates) {
        try {
            return Result.success(attempt(candidate))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Throwable) {
            lastError = e
        }
    }
    return Result.failure(lastError ?: IllegalStateException("没有可用的下载地址"))
}
