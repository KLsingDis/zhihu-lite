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

import com.github.zly2006.zhihu.data.ZhihuJson
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.runBlocking
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNull
import kotlin.test.assertTrue

class GithubReleaseTest {
    @Test
    fun fallsBackToQuarkLinkInOriginalBodyWithoutApk() {
        for (body in listOf(
            "夸克：https://pan.quark.cn/s/abc123\n## What's Changed\n修复问题",
            "[夸克下载](https://pan.quark.cn/s/abc123)",
            "<https://pan.quark.cn/s/abc123>",
        )) {
            val info = GithubRelease(body = body).extractAndroidDownloadInfo(true)
            assertEquals("https://pan.quark.cn/s/abc123", info.browserDownloadUrl)
            assertNull(info.sha256)
            assertTrue(info.opensExternally)
        }
    }

    @Test
    fun missingApkAndQuarkLinkFails() {
        assertFailsWith<IllegalStateException> {
            GithubRelease(body = "https://example.com/s/abc123").extractAndroidDownloadInfo(true)
        }
    }

    @Test
    fun apkKeepsPriorityVariantSelectionAndDigest() {
        val digest = "sha256:" + "a".repeat(64)
        val lite = GithubAsset(
            "app-lite.apk",
            "application/vnd.android.package-archive",
            "https://example.com/lite.apk",
            digest,
        )
        val full = lite.copy(name = "app-full.apk", browserDownloadUrl = "https://example.com/full.apk")
        val release = GithubRelease(body = "https://pan.quark.cn/s/abc123", assets = listOf(full, lite))
        assertEquals(
            AndroidReleaseDownloadInfo(lite.browserDownloadUrl, "a".repeat(64)),
            release.extractAndroidDownloadInfo(true),
        )
        assertEquals(
            AndroidReleaseDownloadInfo(full.browserDownloadUrl, "a".repeat(64)),
            release.extractAndroidDownloadInfo(false),
        )
    }

    @Test
    fun decodesGithubReleasePayload() {
        val release = ZhihuJson.json.decodeFromString<GithubRelease>(
            """
            {
              "tag_name": "1.2.3",
              "body": "changes",
              "assets": [
                {
                  "name": "release-notes.txt",
                  "content_type": "text/plain",
                  "browser_download_url": "https://github.com/example/release-notes.txt",
                  "digest": "sha256:${"b".repeat(64)}"
                }
              ]
            }
            """.trimIndent(),
        )

        assertEquals("1.2.3", release.tagName)
        assertEquals("changes", release.body)
        assertEquals("release-notes.txt", release.assets.single().name)
        assertEquals("text/plain", release.assets.single().contentType)
        assertEquals("https://github.com/example/release-notes.txt", release.assets.single().browserDownloadUrl)
        assertEquals("b".repeat(64), parseSha256Digest(release.assets.single().digest))
        assertNull(parseSha256Digest("bad"))
    }

    @Test
    fun extractsReleaseNotesBetweenGithubMarkers() {
        val notes = extractGithubReleaseNotes(
            """
            # Release

            ## What's Changed
            * Added shared updater logic
            * Fixed something

            **Full Changelog**: https://github.com/example/compare
            """.trimIndent(),
        )

        assertEquals("* Added shared updater logic\n* Fixed something", notes)
    }

    @Test
    fun downloadCandidatesUseMirrorsBeforeOfficialAndKeepNonGithubUrls() {
        val official = "https://github.com/KLsingDis/zhihu-lite/releases/download/1.2.3/zhihu-lite.apk"
        val candidates = githubReleaseDownloadCandidates(official)
        assertEquals(GITHUB_RELEASE_DOWNLOAD_MIRRORS.map { it + official } + official, candidates)
        assertEquals(listOf(official), githubReleaseDownloadCandidates(official).takeLast(1))
        assertEquals(listOf("https://pan.quark.cn/s/abc"), githubReleaseDownloadCandidates("https://pan.quark.cn/s/abc"))
    }

    @Test
    fun fetchFallsBackWhenFirstCandidateFailsOrReturnsEmptyTag(): Unit = runBlocking {
        val calls = mutableListOf<String>()
        val release = fetchFirstValidRelease(listOf("primary", "mirror")) { url ->
            calls.add(url)
            if (url == "primary") throw IllegalStateException("403")
            GithubRelease(tagName = "1.2.3")
        }
        assertEquals("1.2.3", release.tagName)
        assertEquals(listOf("primary", "mirror"), calls)

        val emptyThenValid = fetchFirstValidRelease(listOf("empty", "valid")) { url ->
            GithubRelease(tagName = if (url == "empty") "" else "1.2.3")
        }
        assertEquals("1.2.3", emptyThenValid.tagName)
        assertFailsWith<CancellationException> {
            fetchFirstValidRelease(listOf("a", "b")) { throw CancellationException("cancelled") }
        }
    }

    @Test
    fun mirrorFallbackHonorsOrderAndStopsOnFirstSuccess(): Unit = runBlocking {
        val calls = mutableListOf<String>()
        val result = downloadWithMirrorFallback(listOf("mirror-a", "mirror-b", "official")) { candidate ->
            calls.add(candidate)
            when (candidate) {
                "mirror-a" -> error("bad html")
                "mirror-b" -> "ok"
                else -> error("should not be called")
            }
        }
        assertEquals("ok", result.getOrThrow())
        assertEquals(listOf("mirror-a", "mirror-b"), calls)

        val failed = downloadWithMirrorFallback(listOf("a", "b")) { candidate -> error("fail-$candidate") }
        assertTrue(failed.isFailure)
        assertFailsWith<CancellationException> {
            downloadWithMirrorFallback(listOf("a", "b")) { throw CancellationException("stop") }
        }
    }

    @Test
    fun apkHeaderValidationRejectsHtmlAndAcceptsZip() {
        assertTrue(apkZipHeaderMatches("PK\u0003\u0004".encodeToByteArray()))
        assertTrue(!apkZipHeaderMatches("<html>".encodeToByteArray()))
        assertTrue(!apkZipHeaderMatches("PK".encodeToByteArray()))
    }
}
