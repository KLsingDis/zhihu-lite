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

package com.github.zly2006.zhihu.viewmodel.local

import androidx.lifecycle.viewModelScope
import com.github.zly2006.zhihu.data.Feed
import com.github.zly2006.zhihu.data.FeedDisplayItem
import com.github.zly2006.zhihu.data.toFeedDisplayItemNavDestinationJson
import com.github.zly2006.zhihu.util.Log
import com.github.zly2006.zhihu.viewmodel.ContentInteractionEnvironment
import com.github.zly2006.zhihu.viewmodel.LocalRecommendationEnvironment
import com.github.zly2006.zhihu.viewmodel.PaginationEnvironment
import com.github.zly2006.zhihu.viewmodel.feed.BaseFeedViewModel
import com.github.zly2006.zhihu.viewmodel.feed.HomeFeedInteractionViewModel
import com.github.zly2006.zhihu.viewmodel.filter.BlockedFeedRecord
import com.github.zly2006.zhihu.viewmodel.filter.FeedContentCategory
import com.github.zly2006.zhihu.viewmodel.filter.filterNotInterestedDisplayItems
import com.github.zly2006.zhihu.viewmodel.filter.getContentFilterDatabase
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

class LocalHomeFeedViewModel :
    BaseFeedViewModel(),
    HomeFeedInteractionViewModel {
    private lateinit var recommendationEngine: LocalRecommendationEngine
    private val recommendationResults = mutableMapOf<String, CrawlingResult>()

    override val initialUrl: String
        get() = error("LocalHomeFeedViewModel should not be used directly. Use LocalFeedViewModel instead.")

    override fun loadMore(environment: PaginationEnvironment) {
        if (displayItems.isEmpty()) {
            super.loadMore(environment)
        }
    }

    override suspend fun fetchFeeds(environment: PaginationEnvironment) {
        try {
            val engine = ensureEngine(environment)
            val displaySettings = environment.feedDisplaySettings()
            val allRecommendations = engine.generateRecommendations(
                limit = 20,
                contentTypeWeights = displaySettings.contentTypeWeights,
            )
            val contentTypeFilter = displaySettings.contentTypeFilter
            val hiddenRecommendations = mutableListOf<Pair<LocalRecommendationEntry, FeedContentCategory>>()
            val recommendations = if (contentTypeFilter.isEnabled) {
                allRecommendations.filter { entry ->
                    val identity = parseLocalContentIdentity(entry.result.contentId, entry.result.url)
                    val category = contentTypeFilter.hiddenLocalContentCategory(identity?.type)
                    if (category != null) {
                        hiddenRecommendations.add(entry to category)
                    }
                    category == null
                }
            } else {
                allRecommendations
            }
            if (hiddenRecommendations.isNotEmpty()) {
                recordHiddenLocalRecommendations(hiddenRecommendations)
            }
            recommendationResults.clear()

            if (recommendations.isEmpty()) {
                generateFallbackContent()
            } else {
                val candidates = recommendations.map { entry ->
                    entry to FeedDisplayItem(
                        title = entry.feed.title,
                        summary = entry.feed.summary,
                        details = entry.feed.reasonDisplay,
                        feed = null,
                        navDestinationJson = entry.navDestination?.toFeedDisplayItemNavDestinationJson(),
                        isFiltered = false,
                    )
                }
                val notInterestedDao = getContentFilterDatabase().notInterestedDao()
                val loadedItems = filterNotInterestedDisplayItems(
                    candidates.map { (_, item) -> item },
                    notInterestedDao,
                )
                if (loadedItems.isEmpty()) {
                    // 这一页都被标记为「不感兴趣」时直接走兜底，避免首页空白。
                    generateFallbackContent()
                } else {
                    val visibleKeys = loadedItems.map { it.stableKey }.toSet()
                    candidates
                        .filter { (_, item) -> item.stableKey in visibleKeys }
                        .forEach { (entry, item) -> recommendationResults[item.stableKey] = entry.result }
                    addDisplayItems(loadedItems)
                    latestLoadedDisplayItems.value = loadedItems
                    dropBlockedDisplayItems(environment)
                }
            }
        } catch (e: Exception) {
            environment.handleLocalRecommendationFailure(e)
            if (e.message?.contains("does not exist. Is Room annotation processor correctly configured?") == true) {
                environment.showLocalRecommendationDatabaseError()
            }
            generateFallbackContent()
        } finally {
            isLoading = false
        }
    }

    private suspend fun recordHiddenLocalRecommendations(
        hidden: List<Pair<LocalRecommendationEntry, FeedContentCategory>>,
    ) {
        val dao = getContentFilterDatabase().blockedFeedRecordDao()
        hidden.forEach { (entry, category) ->
            dao.insert(
                BlockedFeedRecord(
                    title = entry.feed.title,
                    questionId = null,
                    authorName = null,
                    authorId = null,
                    url = entry.result.url,
                    content = entry.feed.summary,
                    blockedReason = category.blockReason,
                    navDestinationJson = entry.navDestination?.toFeedDisplayItemNavDestinationJson(),
                    feedJson = null,
                ),
            )
        }
        dao.maintainLimit()
    }

    fun onLocalItemOpened(item: FeedDisplayItem) {
        val result = recommendationResults[item.stableKey] ?: return
        if (!::recommendationEngine.isInitialized) {
            return
        }
        viewModelScope.launch(Dispatchers.Default) {
            recommendationEngine.recordContentOpened(result.contentId, result.reason)
        }
    }

    /**
     * 本地推荐里的「不感兴趣」额外给推荐引擎一个负反馈。
     *
     * 内容级剔除由 [com.github.zly2006.zhihu.ui.components.ContentBlocker] 写入的
     * [com.github.zly2006.zhihu.viewmodel.filter.NotInterestedRecord] 负责；这里只调整本地行为模型，
     * 让同类推荐在后续生成时排得更靠后。
     */
    fun onLocalItemNotInterested(item: FeedDisplayItem) {
        val result = recommendationResults[item.stableKey] ?: return
        if (!::recommendationEngine.isInitialized) {
            return
        }
        viewModelScope.launch(Dispatchers.Default) {
            try {
                recommendationEngine.recordRecommendationFeedback(
                    feedId = null,
                    contentId = result.contentId,
                    reason = result.reason,
                    feedback = -1.0,
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.w("LocalHomeFeedViewModel", "记录本地推荐负反馈失败", e)
            }
        }
    }

    /**
     * 本地推荐里的「更多类似」：只给推荐引擎正向反馈，不写话题 / 作者偏好——
     * LOCAL 条目没有作者和话题结构，硬猜只会污染其他模式的排序。
     *
     * @return 是否成功定位到该条推荐并写下反馈（否则调用方给出错误提示）。
     */
    fun onLocalItemMoreLikeThis(item: FeedDisplayItem): Boolean {
        val result = recommendationResults[item.stableKey] ?: return false
        if (!::recommendationEngine.isInitialized) {
            return false
        }
        viewModelScope.launch(Dispatchers.Default) {
            try {
                recommendationEngine.recordRecommendationFeedback(
                    feedId = null,
                    contentId = result.contentId,
                    reason = result.reason,
                    feedback = 1.0,
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.w("LocalHomeFeedViewModel", "记录本地推荐正向反馈失败", e)
            }
        }
        return true
    }

    private suspend fun ensureEngine(environment: LocalRecommendationEnvironment): LocalRecommendationEngine {
        if (!::recommendationEngine.isInitialized) {
            recommendationEngine = environment.localRecommendationEngine()
                ?: error("LocalRecommendationEngine is required for local home feed")
        }
        recommendationEngine.initialize()
        return recommendationEngine
    }

    private suspend fun generateFallbackContent() {
        val fallbackItems = listOf(
            FeedDisplayItem(
                title = "本地推荐正在建立候选池",
                summary = "系统会先抓取关注动态、热门内容和相关话题，再根据你的点击逐步调整排序。",
                details = "本地推荐 · 冷启动",
                feed = null,
                isFiltered = false,
            ),
            FeedDisplayItem(
                title = "你的行为只在本地学习",
                summary = "点开内容会影响后续排序，但这些学习信号不会作为推荐特征上传到服务器。",
                details = "本地推荐 · 隐私优先",
                feed = null,
                isFiltered = false,
            ),
        )

        fallbackItems.forEach { item ->
            if (displayItems.none { existing -> existing.stableKey == item.stableKey }) {
                displayItems.add(item)
            }
            delay(300)
        }
        latestLoadedDisplayItems.value = fallbackItems
    }

    override suspend fun recordContentInteraction(
        environment: ContentInteractionEnvironment,
        feed: Feed,
    ) = Unit

    override fun onUiContentClick(environment: ContentInteractionEnvironment, feed: Feed, item: FeedDisplayItem) = Unit
}
