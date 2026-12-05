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

package com.github.zly2006.zhihu.ui

import com.github.zly2006.zhihu.data.FeedDisplayItem
import com.github.zly2006.zhihu.util.Log
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.io.buffered
import kotlinx.io.files.Path
import kotlinx.io.files.SystemFileSystem
import kotlinx.io.readString
import kotlinx.io.writeString
import kotlin.time.Clock
import kotlin.time.ExperimentalTime

/**
 * 读取上次会话留下的首屏快照。
 *
 * 冷启动时先展示这份列表，再让网络结果替换首屏，避免停在骨架屏等网络。
 * 读取失败（文件损坏、权限、编码变化）或快照过期，一律按「没有缓存」处理，不影响正常加载。
 */
@OptIn(ExperimentalTime::class)
suspend fun readFeedStartupCache(
    file: Path,
    nowEpochMillis: Long = Clock.System.now().toEpochMilliseconds(),
): FeedStartupCacheContent = withContext(Dispatchers.Default) {
    runCatching {
        if (!SystemFileSystem.exists(file)) return@runCatching FeedStartupCacheContent()
        val content = SystemFileSystem.source(file).buffered().use { source ->
            decodeFeedStartupSnapshot(source.readString())
        }
        if (isStartupCacheFresh(content.savedAtEpochMillis, nowEpochMillis)) {
            content
        } else {
            Log.i("FeedStartupCache", "Ignoring expired feed startup cache ${file.name}")
            FeedStartupCacheContent()
        }
    }.getOrDefault(FeedStartupCacheContent())
}

/** 把最近一次的首屏写入缓存；失败静默，缓存只是加速手段。 */
@OptIn(ExperimentalTime::class)
suspend fun writeFeedStartupCache(
    file: Path,
    items: List<FeedDisplayItem>,
    savedAtEpochMillis: Long = Clock.System.now().toEpochMilliseconds(),
) {
    val serialized = encodeFeedStartupSnapshot(items, savedAtEpochMillis) ?: return
    withContext(Dispatchers.Default) {
        runCatching {
            SystemFileSystem.sink(file).buffered().use { it.writeString(serialized) }
        }.onFailure { error ->
            Log.e("FeedStartupCache", "Failed to write feed startup cache ${file.name}", error)
        }
    }
}
