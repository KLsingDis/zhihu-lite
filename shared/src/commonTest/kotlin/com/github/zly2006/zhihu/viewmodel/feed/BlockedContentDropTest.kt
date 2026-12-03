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
import com.github.zly2006.zhihu.viewmodel.FeedDisplayEnvironment
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals

class BlockedContentDropTest {
    @Test
    fun dropsBlockedItemsFromLoadedPage() = runTest {
        val viewModel = TestFeedViewModel()
        val items = listOf(item(1), item(2), item(3))
        viewModel.displayItems.addAll(items)
        viewModel.latestLoadedDisplayItems.value = items

        viewModel.dropBlockedDisplayItems(BlockingEnvironment(blockedId = 2))

        assertEquals(listOf(1L, 3L), viewModel.displayItems.map { it.navId() })
        assertEquals(listOf(1L, 3L), viewModel.latestLoadedDisplayItems.value.map { it.navId() })
    }

    @Test
    fun keepsPageUntouchedWhenNothingIsBlocked() = runTest {
        val viewModel = TestFeedViewModel()
        val items = listOf(item(1), item(2))
        viewModel.displayItems.addAll(items)
        viewModel.latestLoadedDisplayItems.value = items

        viewModel.dropBlockedDisplayItems(BlockingEnvironment(blockedId = null))

        assertEquals(listOf(1L, 2L), viewModel.displayItems.map { it.navId() })
        assertEquals(listOf(1L, 2L), viewModel.latestLoadedDisplayItems.value.map { it.navId() })
    }

    @Test
    fun toleratesEmptyPage() = runTest {
        val viewModel = TestFeedViewModel()

        viewModel.dropBlockedDisplayItems(BlockingEnvironment(blockedId = 1))

        assertEquals(emptyList(), viewModel.displayItems)
    }

    private class BlockingEnvironment(
        private val blockedId: Long?,
    ) : FeedDisplayEnvironment {
        override suspend fun applyBlocklistFilter(items: List<FeedDisplayItem>): List<FeedDisplayItem> =
            items.filter { it.navId() != blockedId }
    }

    private fun item(id: Long): FeedDisplayItem = FeedDisplayItem(
        title = "answer:$id",
        summary = null,
        details = "",
        feed = null,
        navDestinationJson = Article(type = ArticleType.Answer, id = id).toFeedDisplayItemNavDestinationJson(),
    )

    private class TestFeedViewModel : BaseFeedViewModel() {
        override val initialUrl: String = "https://api.zhihu.com/topstory/recommend"
    }
}

private fun FeedDisplayItem.navId(): Long = (requireNotNull(navDestination) as Article).id
