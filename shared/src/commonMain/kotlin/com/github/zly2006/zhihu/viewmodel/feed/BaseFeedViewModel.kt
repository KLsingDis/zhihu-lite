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

package com.github.zly2006.zhihu.viewmodel.feed

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.viewModelScope
import com.github.zly2006.zhihu.data.Feed
import com.github.zly2006.zhihu.data.FeedDisplayItem
import com.github.zly2006.zhihu.data.flattenFeeds
import com.github.zly2006.zhihu.data.toDisplayItem
import com.github.zly2006.zhihu.platform.UserMessageSink
import com.github.zly2006.zhihu.viewmodel.FeedDisplayEnvironment
import com.github.zly2006.zhihu.viewmodel.HomeFeedFilterResult
import com.github.zly2006.zhihu.viewmodel.PaginationEnvironment
import com.github.zly2006.zhihu.viewmodel.PaginationViewModel
import com.github.zly2006.zhihu.viewmodel.QualityFilterMode
import com.github.zly2006.zhihu.viewmodel.filter.BlockedTopic
import com.github.zly2006.zhihu.viewmodel.filter.ContentDetailProvider
import com.github.zly2006.zhihu.viewmodel.filter.getContentFilterDatabase
import com.github.zly2006.zhihu.viewmodel.getOrFetchContentDetail
import kotlinx.coroutines.launch
import kotlinx.serialization.json.JsonArray
import kotlin.reflect.typeOf

abstract class BaseFeedViewModel : PaginationViewModel<Feed>(typeOf<Feed>()) {
    var displayItems = mutableStateListOf<FeedDisplayItem>()
    internal var latestLoadedDisplayItems = mutableStateOf<List<FeedDisplayItem>>(emptyList())
    internal var completedPageCount by mutableIntStateOf(0)
    var isPullToRefresh by mutableStateOf(false)
        protected set

    /** 启动缓存上屏时的条目 key；网络第一页到达后据此把新内容重排到前面。 */
    private var startupCacheKeys: Set<String>? = null

    override fun processResponse(environment: PaginationEnvironment, data: List<Feed>, rawData: JsonArray) {
        super.processResponse(environment, data, rawData)
        val loadedItems = data.flattenFeeds().map { createDisplayItem(environment, it) }
        addDisplayItems(loadedItems)
        latestLoadedDisplayItems.value = loadedItems

        if (startupCacheKeys == null) return
        startupCacheKeys = null
        // addDisplayItems 只追加新 key，缓存条目会留在新内容之后；这里把本次新页整体排到前面。
        val freshKeys = loadedItems.mapTo(HashSet(loadedItems.size)) { it.stableKey }
        val reordered = orderFreshItemsFirst(displayItems, freshKeys)
        if (reordered == displayItems.toList()) return
        displayItems.clear()
        displayItems.addAll(reordered)
    }

    /**
     * 先把上次会话的首屏缓存放到列表里，让冷启动立刻有内容，再由调用方请求第一页。
     *
     * 列表已有内容时不做任何事：缓存只服务于空白首屏，不能覆盖用户正在看的东西。
     */
    fun showStartupCache(items: List<FeedDisplayItem>) {
        if (displayItems.isNotEmpty() || items.isEmpty()) return
        addDisplayItems(items)
        latestLoadedDisplayItems.value = items
        startupCacheKeys = items.mapTo(HashSet(items.size)) { it.stableKey }
    }

    /** 缓存已在屏上时刷新：不清空列表，网络第一页到达后再把新内容排到前面。 */
    fun refreshAfterStartupCache(environment: PaginationEnvironment) {
        if (startupCacheKeys == null) {
            refresh(environment)
            return
        }
        requestFirstPage(environment)
    }

    /**
     * 每页加载完成后按用户屏蔽名单再过一遍。
     * 关注、热榜、搜索、问题等列表都走这里；首页自己还有一层缓存补齐的链接级过滤，这里多做一次也不会出错。
     */
    override suspend fun fetchFeeds(environment: PaginationEnvironment) {
        super.fetchFeeds(environment)
        dropBlockedDisplayItems(environment)
    }

    /** 去掉 [displayItems] 里已被用户屏蔽的内容，并同步最近一页快照。 */
    internal suspend fun dropBlockedDisplayItems(environment: FeedDisplayEnvironment) {
        if (displayItems.isEmpty()) return
        val loadedItems = displayItems.toList()
        val visibleItems = runCatching { environment.applyBlocklistFilter(loadedItems) }.getOrNull() ?: return
        if (visibleItems.size == loadedItems.size) return

        val visibleKeys = visibleItems.mapTo(HashSet(visibleItems.size)) { it.stableKey }
        displayItems.retainAll { it.stableKey in visibleKeys }
        latestLoadedDisplayItems.value = latestLoadedDisplayItems.value.filter { it.stableKey in visibleKeys }
    }

    override fun refresh(environment: PaginationEnvironment) {
        startupCacheKeys = null
        displayItems.clear()
        super.refresh(environment)
    }

    suspend fun pullToRefresh(environment: PaginationEnvironment) {
        isPullToRefresh = true
        startupCacheKeys = null
        displayItems.clear()
        if (isLoading) return
        errorMessage = null
        debugData.clear()
        allData.clear()
        lastPaging = null // 重置 lastPaging
        isLoading = true
        try {
            fetchFeeds(environment)
        } catch (e: Exception) {
            errorHandle(e)
        }
        isLoading = false
        isPullToRefresh = false
    }

    open fun createDisplayItem(environment: FeedDisplayEnvironment, feed: Feed): FeedDisplayItem {
        val settings = environment.feedDisplaySettings()
        return feed.toDisplayItem(
            enableQualityFilter = settings.qualityFilterMode != QualityFilterMode.OFF,
            reverseBlock = settings.reverseBlock,
            qualityFilterSettings = settings.qualityFilter,
        )
    }

    fun addDisplayItems(newItems: List<FeedDisplayItem>) {
        newItems.forEach {
            if (displayItems.none { existing -> existing.stableKey == it.stableKey }) {
                displayItems.add(it)
            }
        }
    }

    fun handleBlockUser(
        environment: PaginationEnvironment,
        userMessages: UserMessageSink,
        feedItem: FeedDisplayItem,
        onShowDialog: (Pair<String, String>) -> Unit,
    ) {
        viewModelScope.launch {
            val authorInfo = resolveFeedBlockAuthorInfo(
                feedItem,
                ContentDetailProvider(environment::getOrFetchContentDetail),
            )
            if (authorInfo != null) {
                onShowDialog(authorInfo)
            } else {
                userMessages.showLongMessage("无法获取屏蔽用户所需的数据，请尝试进入内容详情页操作")
            }
        }
    }

    fun handleBlockQuestionAuthor(
        environment: PaginationEnvironment,
        userMessages: UserMessageSink,
        feedItem: FeedDisplayItem,
        onShowDialog: (Pair<String, String>) -> Unit,
    ) {
        viewModelScope.launch {
            val authorInfo = resolveFeedQuestionAuthorInfo(
                feedItem,
                ContentDetailProvider(environment::getOrFetchContentDetail),
            )
            if (authorInfo != null) {
                onShowDialog(authorInfo)
            } else {
                userMessages.showLongMessage("当前条目没有可用的提问者数据，无法屏蔽提问者")
            }
        }
    }

    fun handleBlockByKeywords(
        environment: PaginationEnvironment,
        userMessages: UserMessageSink,
        feedItem: FeedDisplayItem,
        onShowDialog: (Pair<FeedDisplayItem, Triple<String, String, String?>>) -> Unit,
    ) {
        viewModelScope.launch {
            val contentInfo = resolveFeedKeywordBlockingContent(
                feedItem,
                ContentDetailProvider(environment::getOrFetchContentDetail),
            )
            if (contentInfo != null) {
                onShowDialog(feedItem to contentInfo)
            } else {
                userMessages.showLongMessage("无法获取关键词屏蔽所需的数据，请尝试进入内容详情页操作")
            }
        }
    }

    fun handleBlockTopic(
        userMessages: UserMessageSink,
        topicId: String,
        topicName: String,
    ) {
        viewModelScope.launch {
            try {
                getContentFilterDatabase()
                    .blockedTopicDao()
                    .insertTopic(BlockedTopic(topicId = topicId, topicName = topicName))
                userMessages.showShortMessage("已屏蔽主题「$topicName」")
                removeFeedItemsByBlockedTopic(this@BaseFeedViewModel, topicId)
            } catch (e: Exception) {
                userMessages.showShortMessage("屏蔽失败: ${e.message}")
            }
        }
    }
}

/**
 * Merges the final home-feed filter result back into the list that was already shown optimistically.
 *
 * Only items from [HomeFeedFilterResult.foregroundItems] are touched, so older or unrelated cards in the
 * list keep their current state. A foreground item is removed when it is absent from
 * [HomeFeedFilterResult.filteredItems], and replaced when the final filter pipeline returns a matching item
 * with the same [FeedDisplayItem.stableKey]. This lets delayed quality/content filters swap an already
 * rendered card with an `已屏蔽` placeholder while preserving existing raw content if the replacement has not
 * loaded one. Reverse-block mode is intentionally ignored because it renders filtered items directly.
 *
 * Remaining foreground cards are then reordered to follow [HomeFeedFilterResult.filteredItems]. The pipeline
 * uses that order to demote items matching weak negative signals such as 「不感兴趣」的作者/话题, so without
 * this step the new order would only apply to the next refresh.
 */
internal fun MutableList<FeedDisplayItem>.replaceHomeFeedItemsWithFilteredResult(filterResult: HomeFeedFilterResult) {
    if (filterResult.reverseBlock) return

    val foregroundKeys = filterResult.foregroundItems.map { it.stableKey }.toSet()
    val filteredItemsByKey = filterResult.filteredItems.associateBy { it.stableKey }
    var index = 0
    while (index < size) {
        val item = this[index]
        if (item.stableKey !in foregroundKeys) {
            index++
            continue
        }

        val filteredVersion = filteredItemsByKey[item.stableKey]
        if (filteredVersion == null) {
            removeAt(index)
        } else {
            this[index] = filteredVersion.copy(raw = filteredVersion.raw ?: item.raw)
            index++
        }
    }

    val filteredOrder = filterResult.filteredItems.mapIndexed { order, item -> item.stableKey to order }.toMap()
    val foregroundSlots = indices.filter { this[it].stableKey in filteredOrder }
    if (foregroundSlots.size < 2) return
    val sortedItems = foregroundSlots
        .map { this[it] }
        .sortedBy { filteredOrder[it.stableKey] ?: Int.MAX_VALUE }
    foregroundSlots.forEachIndexed { slotIndex, slot -> this[slot] = sortedItems[slotIndex] }
}

/**
 * 把 [freshKeys] 对应的条目整体挪到列表前面，其余条目保持原来的相对顺序。
 *
 * 缓存优先启动时 [BaseFeedViewModel.addDisplayItems] 只会往后追加，新内容会排在旧缓存之后；
 * 用户回到顶部看到的还是旧内容，看起来像「没刷新」。
 */
internal fun orderFreshItemsFirst(
    items: List<FeedDisplayItem>,
    freshKeys: Set<String>,
): List<FeedDisplayItem> = items.sortedBy { if (it.stableKey in freshKeys) 0 else 1 }
