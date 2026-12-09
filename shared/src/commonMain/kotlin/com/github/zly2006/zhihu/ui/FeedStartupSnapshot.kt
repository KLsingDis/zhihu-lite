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
import com.github.zly2006.zhihu.data.RecommendationMode
import com.github.zly2006.zhihu.data.ZhihuJson
import com.github.zly2006.zhihu.util.Log
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.decodeFromJsonElement

const val AUTO_REFRESH_HOME_ON_STARTUP_PREFERENCE_KEY = "autoRefreshHomeOnStartup"

private const val HOME_FEED_STARTUP_CACHE_FILE_PREFIX = "home_feed_startup_cache_"
private const val FEED_STARTUP_CACHE_FILE_PREFIX = "feed_startup_cache_"
private const val FEED_STARTUP_CACHE_FILE_SUFFIX = ".json"
private const val GUEST_CACHE_ACCOUNT_SCOPE = "guest"

internal const val FEED_STARTUP_SNAPSHOT_MAX_ITEMS = 10

/** 超过这个时长的快照不再当作首屏：宁可等网络，也不把几天前的内容摆到最前面。 */
internal const val FEED_STARTUP_CACHE_MAX_AGE_MILLIS = 24L * 60 * 60 * 1000

/**
 * 账号维度。未登录、或账号 id 还没拿到时统一落到 guest，
 * 避免 A 账号退出后 B 账号先看到上一个人的推荐/关注列表。
 */
fun feedStartupCacheAccountScope(accountId: String): String =
    accountId.ifBlank { GUEST_CACHE_ACCOUNT_SCOPE }

fun homeFeedStartupCacheFileName(recommendationMode: RecommendationMode, accountId: String): String =
    HOME_FEED_STARTUP_CACHE_FILE_PREFIX +
        recommendationMode.key +
        "_" +
        feedStartupCacheAccountScope(accountId) +
        FEED_STARTUP_CACHE_FILE_SUFFIX

/**
 * 关注页等非首页信息流的启动缓存文件名。
 *
 * [key] 需要带上账号标识：关注动态属于账号私有内容，换账号后不能把上一个人的列表当缓存展示。
 */
fun feedStartupCacheFileName(key: String): String =
    FEED_STARTUP_CACHE_FILE_PREFIX + key + FEED_STARTUP_CACHE_FILE_SUFFIX

/** 从磁盘读到的启动快照；[savedAtEpochMillis] 为 0 表示旧格式、写入时间未知。 */
data class FeedStartupCacheContent(
    val items: List<FeedDisplayItem> = emptyList(),
    val savedAtEpochMillis: Long = 0L,
)

internal fun isStartupCacheFresh(savedAtEpochMillis: Long, nowEpochMillis: Long): Boolean =
    savedAtEpochMillis <= 0L ||
        nowEpochMillis - savedAtEpochMillis <= FEED_STARTUP_CACHE_MAX_AGE_MILLIS

@Serializable
private data class FeedStartupSnapshotPayload(
    val savedAtEpochMillis: Long,
    val items: List<FeedDisplayItem>,
)

fun encodeFeedStartupSnapshot(items: List<FeedDisplayItem>, savedAtEpochMillis: Long): String? {
    // raw 的多态内容自带 type 字段，会与 kotlinx.serialization 的默认类型判别字段冲突；启动恢复也不需要这份可重新获取的详情缓存。
    val snapshotItems = items.take(FEED_STARTUP_SNAPSHOT_MAX_ITEMS).map { it.copy(raw = null) }
    if (snapshotItems.isEmpty()) return null

    return try {
        ZhihuJson.json.encodeToString(FeedStartupSnapshotPayload(savedAtEpochMillis, snapshotItems))
    } catch (error: Exception) {
        Log.e("FeedStartupSnapshot", "Failed to encode feed startup snapshot", error)
        null
    }
}

fun decodeFeedStartupSnapshot(serialized: String?): FeedStartupCacheContent {
    if (serialized.isNullOrBlank()) return FeedStartupCacheContent()

    return runCatching {
        when (val element = ZhihuJson.json.parseToJsonElement(serialized)) {
            // 旧版本直接写了一个数组，没有时间戳。按「时间未知」接受，
            // 不让升级后的第一次启动重新退化成骨架屏等网络。
            is JsonArray -> FeedStartupCacheContent(
                items = ZhihuJson.json.decodeFromJsonElement<List<FeedDisplayItem>>(element),
                savedAtEpochMillis = 0L,
            )

            is JsonObject -> {
                val payload = ZhihuJson.json.decodeFromJsonElement<FeedStartupSnapshotPayload>(element)
                FeedStartupCacheContent(
                    items = payload.items,
                    savedAtEpochMillis = payload.savedAtEpochMillis,
                )
            }

            else -> FeedStartupCacheContent()
        }
    }.getOrDefault(FeedStartupCacheContent())
}
