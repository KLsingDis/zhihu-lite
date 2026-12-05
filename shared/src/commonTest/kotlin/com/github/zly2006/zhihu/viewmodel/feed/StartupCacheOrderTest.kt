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

import com.github.zly2006.zhihu.data.DataHolder
import com.github.zly2006.zhihu.data.FeedDisplayItem
import com.github.zly2006.zhihu.data.navDestination
import com.github.zly2006.zhihu.data.toFeedDisplayItemNavDestinationJson
import com.github.zly2006.zhihu.navigation.Article
import com.github.zly2006.zhihu.navigation.ArticleType
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertSame
import kotlin.test.assertTrue

class StartupCacheOrderTest {
    @Test
    fun showsStartupCacheOnlyForEmptyList() {
        val viewModel = TestFeedViewModel()
        val cached = listOf(item(1), item(2))

        viewModel.showStartupCache(cached, savedAtEpochMillis = 1_700_000_000_000)

        assertEquals(listOf(1L, 2L), viewModel.displayItems.map { it.navId() })
        assertEquals(cached, viewModel.latestLoadedDisplayItems.value)
        assertEquals(1_700_000_000_000, viewModel.startupCacheSavedAtEpochMillis)

        viewModel.showStartupCache(listOf(item(3)), savedAtEpochMillis = 5)
        assertEquals(listOf(1L, 2L), viewModel.displayItems.map { it.navId() })
        assertEquals(1_700_000_000_000, viewModel.startupCacheSavedAtEpochMillis)
    }

    @Test
    fun ignoresEmptyStartupCache() {
        val viewModel = TestFeedViewModel()

        viewModel.showStartupCache(emptyList())

        assertTrue(viewModel.displayItems.isEmpty())
        assertTrue(viewModel.latestLoadedDisplayItems.value.isEmpty())
        assertNull(viewModel.startupCacheSavedAtEpochMillis)
    }

    @Test
    fun addDisplayItemsReplacesSameKeyWithFreshObject() {
        val viewModel = TestFeedViewModel()
        viewModel.showStartupCache(listOf(item(1)), savedAtEpochMillis = 1)

        // 缓存条目写盘时丢了 raw；同 key 的新对象必须顶掉旧对象，否则屏蔽话题等功能永久失效。
        val fresh = item(1).copy(raw = DataHolder.DummyContent)
        viewModel.addDisplayItems(listOf(fresh))

        assertEquals(1, viewModel.displayItems.size)
        assertSame(fresh, viewModel.displayItems.single())
        assertSame(DataHolder.DummyContent, viewModel.displayItems.single().raw)
    }

    @Test
    fun freshPageMovesInFrontOfCachedItems() {
        val cached = listOf(item(1), item(2))
        val fresh = listOf(item(3), item(4))
        val merged = cached + fresh

        val reordered = orderFreshItemsFirst(merged, fresh.mapTo(HashSet()) { it.stableKey })

        assertEquals(listOf(3L, 4L, 1L, 2L), reordered.map { it.navId() })
    }

    @Test
    fun mergeFreshPageOverCachedKeepsServerOrderAndReplacesDuplicates() {
        val cached = listOf(item(1), item(2))
        val freshSameKey = item(2).copy(raw = DataHolder.DummyContent)
        val fresh = listOf(item(3), freshSameKey)

        val merged = mergeFreshPageOverCached(cached, fresh)

        assertEquals(listOf(3L, 2L, 1L), merged.map { it.navId() })
        assertSame(freshSameKey, merged[1])
        assertSame(DataHolder.DummyContent, merged[1].raw)
    }

    @Test
    fun finishStartupCacheRefreshMovesFreshObjectsFirstAndClearsSavedAt() {
        val viewModel = TestFeedViewModel()
        viewModel.showStartupCache(listOf(item(1), item(2)), savedAtEpochMillis = 42)

        val refreshed = item(1).copy(raw = DataHolder.DummyContent)
        viewModel.displayItems[0] = refreshed

        viewModel.finishStartupCacheRefresh(setOf(refreshed.stableKey))

        assertEquals(listOf(1L, 2L), viewModel.displayItems.map { it.navId() })
        assertSame(refreshed, viewModel.displayItems.first())
        assertNull(viewModel.startupCacheSavedAtEpochMillis)
    }

    @Test
    fun finishStartupCacheRefreshWithoutNewItemsKeepsStaleBanner() {
        val viewModel = TestFeedViewModel()
        viewModel.showStartupCache(listOf(item(1)), savedAtEpochMillis = 42)

        // 全部子请求都失败时列表没变化，内容确实还是旧的，不能把横幅收掉。
        viewModel.finishStartupCacheRefresh(emptySet())

        assertEquals(listOf(1L), viewModel.displayItems.map { it.navId() })
        assertEquals(42L, viewModel.startupCacheSavedAtEpochMillis)
    }

    @Test
    fun finishStartupCacheRefreshIsNoOpWithoutStartupCache() {
        val viewModel = TestFeedViewModel()
        viewModel.addDisplayItems(listOf(item(1), item(2)))

        viewModel.finishStartupCacheRefresh(setOf(item(2).stableKey))

        assertEquals(listOf(1L, 2L), viewModel.displayItems.map { it.navId() })
    }

    private fun item(id: Long): FeedDisplayItem = FeedDisplayItem(
        title = "answer:$id",
        summary = null,
        details = "",
        feed = null,
        navDestinationJson = Article(type = ArticleType.Answer, id = id).toFeedDisplayItemNavDestinationJson(),
    )

    private fun FeedDisplayItem.navId(): Long = (requireNotNull(navDestination) as Article).id

    private class TestFeedViewModel : BaseFeedViewModel() {
        override val initialUrl: String = "https://api.zhihu.com/topstory/recommend"
    }
}
