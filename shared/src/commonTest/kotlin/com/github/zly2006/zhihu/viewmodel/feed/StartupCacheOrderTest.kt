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

import com.github.zly2006.zhihu.data.FeedDisplayItem
import com.github.zly2006.zhihu.data.navDestination
import com.github.zly2006.zhihu.data.toFeedDisplayItemNavDestinationJson
import com.github.zly2006.zhihu.navigation.Article
import com.github.zly2006.zhihu.navigation.ArticleType
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class StartupCacheOrderTest {
    @Test
    fun showsStartupCacheOnlyForEmptyList() {
        val viewModel = TestFeedViewModel()
        val cached = listOf(item(1), item(2))

        viewModel.showStartupCache(cached)
        assertEquals(listOf(1L, 2L), viewModel.displayItems.map { it.navId() })
        assertEquals(cached, viewModel.latestLoadedDisplayItems.value)

        viewModel.showStartupCache(listOf(item(3)))
        assertEquals(listOf(1L, 2L), viewModel.displayItems.map { it.navId() })
    }

    @Test
    fun ignoresEmptyStartupCache() {
        val viewModel = TestFeedViewModel()

        viewModel.showStartupCache(emptyList())

        assertTrue(viewModel.displayItems.isEmpty())
        assertTrue(viewModel.latestLoadedDisplayItems.value.isEmpty())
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
    fun duplicateCachedItemsDoNotDuplicateOnFreshPage() {
        val cached = listOf(item(1), item(2))
        val fresh = listOf(item(2), item(3))
        val merged = mutableListOf<FeedDisplayItem>().apply {
            addAll(cached.filter { cachedItem -> fresh.none { it.stableKey == cachedItem.stableKey } })
            addAll(fresh)
        }

        val reordered = orderFreshItemsFirst(merged, fresh.mapTo(HashSet()) { it.stableKey })

        assertEquals(listOf(2L, 3L, 1L), reordered.map { it.navId() })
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
