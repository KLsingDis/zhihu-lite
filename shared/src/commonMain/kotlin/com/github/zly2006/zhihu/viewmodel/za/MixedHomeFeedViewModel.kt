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

package com.github.zly2006.zhihu.viewmodel.za

import com.github.zly2006.zhihu.data.Feed
import com.github.zly2006.zhihu.data.FeedDisplayItem
import com.github.zly2006.zhihu.viewmodel.ContentInteractionEnvironment
import com.github.zly2006.zhihu.viewmodel.PaginationEnvironment
import com.github.zly2006.zhihu.viewmodel.feed.BaseFeedViewModel
import com.github.zly2006.zhihu.viewmodel.feed.HomeFeedInteractionViewModel
import com.github.zly2006.zhihu.viewmodel.feed.HomeFeedViewModel
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.joinAll

class MixedHomeFeedViewModel :
    BaseFeedViewModel(),
    HomeFeedInteractionViewModel {
    val android = AndroidHomeFeedViewModel()
    val web = HomeFeedViewModel()
    override val initialUrl: String
        get() = "https://api.zhihu.com/topstory/recommend"

    init {
        android.displayItems = this.displayItems
        web.displayItems = this.displayItems
        android.latestLoadedDisplayItems = this.latestLoadedDisplayItems
        web.latestLoadedDisplayItems = this.latestLoadedDisplayItems
    }

    override suspend fun fetchFeeds(environment: PaginationEnvironment) {
        // 缓存阶段要知道「哪些条目是这次真正换新的」：子视图模型共享 displayItems，
        // 同 key 的新对象会替换掉缓存对象，按对象是否变化即可区分新旧。
        val trackingStartupCache = startupCacheSavedAtEpochMillis != null
        val beforeFetch = if (trackingStartupCache) {
            displayItems.associateBy { it.stableKey }
        } else {
            emptyMap()
        }
        coroutineScope {
            listOf(
                async { android.fetchFeeds(environment) },
                async { web.fetchFeeds(environment) },
            ).joinAll()
        }
        isLoading = false
        // 两路子请求各自把异常转成了自己的错误状态，且失败时不会写入条目。
        // 合并页必须接手这个错误，否则首页没有任何内容又拿不到错误，只能永远显示骨架屏。
        if (displayItems.isEmpty()) {
            adoptErrorFrom(web)
            adoptErrorFrom(android)
        }
        if (trackingStartupCache) {
            finishStartupCacheRefresh(
                displayItems
                    .asSequence()
                    .filter { beforeFetch[it.stableKey] !== it }
                    .mapTo(HashSet()) { it.stableKey },
            )
        }
    }

    override suspend fun recordContentInteraction(environment: ContentInteractionEnvironment, feed: Feed) {
        web.recordContentInteraction(environment, feed)
    }

    override fun onUiContentClick(environment: ContentInteractionEnvironment, feed: Feed, item: FeedDisplayItem) {
        web.onUiContentClick(environment, feed, item)
    }
}
