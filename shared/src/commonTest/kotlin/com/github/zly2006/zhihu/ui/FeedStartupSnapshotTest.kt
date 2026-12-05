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

import com.github.zly2006.zhihu.data.CommonFeed
import com.github.zly2006.zhihu.data.DataHolder
import com.github.zly2006.zhihu.data.Feed
import com.github.zly2006.zhihu.data.FeedDisplayItem
import com.github.zly2006.zhihu.data.Person
import com.github.zly2006.zhihu.data.RecommendationMode
import com.github.zly2006.zhihu.data.toFeedDisplayItemNavDestinationJson
import com.github.zly2006.zhihu.navigation.Search
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class FeedStartupSnapshotTest {
    @Test
    fun snapshotRoundTripKeepsRestorableFeedDisplayItem() {
        val question = Feed.QuestionTarget(
            id = 1,
            _title = "缓存问题",
            url = "https://www.zhihu.com/question/1",
            type = "question",
            answerCount = 12,
            followerCount = 34,
        )
        val author = Person(
            id = "author-1",
            url = "https://www.zhihu.com/people/author-1",
            userType = "people",
            urlToken = "author-1",
            name = "作者",
            headline = "签名",
            avatarUrl = "https://example.com/avatar.jpg",
            followersCount = 99,
        )
        val feed = CommonFeed(
            id = "feed-1",
            target = Feed.AnswerTarget(
                id = 2,
                url = "https://www.zhihu.com/question/1/answer/2",
                author = author,
                voteupCount = 42,
                commentCount = 5,
                question = question,
                excerpt = "原始回答摘要",
                content = "原始回答正文",
            ),
            actionText = "朋友赞同",
        )
        val item = FeedDisplayItem(
            title = "离线首页条目",
            summary = "上次退出前看到的摘要",
            details = "作者 · 42 赞同",
            feed = feed,
            navDestinationJson = Search(query = "home-cache").toFeedDisplayItemNavDestinationJson(),
            avatarSrc = "https://example.com/avatar.jpg",
            authorName = "作者",
            authorBadgeV2 = DataHolder.BadgeV2(title = "认证"),
            isFiltered = false,
            content = "https://example.com/content",
            raw = DataHolder.DummyContent,
        )

        val payload = assertNotNull(encodeFeedStartupSnapshot(listOf(item), savedAtEpochMillis = 1_700_000_000_000))
        val restored = decodeFeedStartupSnapshot(payload)

        assertEquals(1_700_000_000_000, restored.savedAtEpochMillis)
        assertEquals(1, restored.items.size)
        assertEquals(item.title, restored.items.single().title)
        assertEquals(item.summary, restored.items.single().summary)
        assertEquals(item.details, restored.items.single().details)
        assertEquals(item.feed, restored.items.single().feed)
        assertEquals(item.navDestinationJson, restored.items.single().navDestinationJson)
        assertEquals(item.avatarSrc, restored.items.single().avatarSrc)
        assertEquals(item.authorName, restored.items.single().authorName)
        assertEquals(item.authorBadgeV2, restored.items.single().authorBadgeV2)
        assertEquals(item.isFiltered, restored.items.single().isFiltered)
        assertEquals(item.content, restored.items.single().content)
        assertNull(restored.items.single().raw)
    }

    @Test
    fun snapshotRoundTripKeepsAnswerFeedWithNullAuthor() {
        val item = FeedDisplayItem(
            title = "匿名回答",
            summary = "没有作者信息的缓存回答",
            details = "0 赞同",
            feed = CommonFeed(
                id = "feed-null-author",
                target = Feed.AnswerTarget(
                    id = 4,
                    url = "https://www.zhihu.com/question/3/answer/4",
                    author = null,
                    voteupCount = 0,
                    commentCount = 0,
                    question = Feed.QuestionTarget(
                        id = 3,
                        _title = "缓存问题",
                        url = "https://www.zhihu.com/question/3",
                        type = "question",
                    ),
                ),
            ),
        )

        val payload = assertNotNull(encodeFeedStartupSnapshot(listOf(item), savedAtEpochMillis = 1))
        val restored = decodeFeedStartupSnapshot(payload).items.single()

        assertEquals(item, restored)
        assertNull(((restored.feed as CommonFeed).target as Feed.AnswerTarget).author)
    }

    @Test
    fun snapshotIsBoundedForFileStorage() {
        val items = List(120) { index ->
            FeedDisplayItem(
                title = "条目 $index",
                summary = null,
                details = "详情",
                feed = null,
            )
        }

        val restored = decodeFeedStartupSnapshot(
            assertNotNull(encodeFeedStartupSnapshot(items, savedAtEpochMillis = 1)),
        ).items

        assertEquals(10, restored.size)
        assertEquals("条目 0", restored.first().title)
        assertEquals("条目 9", restored.last().title)
    }

    @Test
    fun invalidSnapshotReturnsEmptyContent() {
        assertEquals(FeedStartupCacheContent(), decodeFeedStartupSnapshot("{bad json"))
    }

    @Test
    fun blankSnapshotReturnsEmptyContent() {
        assertEquals(FeedStartupCacheContent(), decodeFeedStartupSnapshot(null))
        assertEquals(FeedStartupCacheContent(), decodeFeedStartupSnapshot("   "))
    }

    @Test
    fun emptySnapshotDoesNotProduceCachePayload() {
        assertNull(encodeFeedStartupSnapshot(emptyList(), savedAtEpochMillis = 1))
    }

    @Test
    fun legacyArraySnapshotIsAcceptedAsUnknownTime() {
        // 上一版缓存直接写了一个数组，没有时间戳；升级后第一次启动不能因此退回骨架屏。
        val serialized =
            "[{\"title\":\"旧缓存条目\",\"summary\":null,\"details\":\"详情\",\"feed\":null,\"isFiltered\":false}]"

        val restored = decodeFeedStartupSnapshot(serialized)

        assertEquals(listOf("旧缓存条目"), restored.items.map { it.title })
        assertEquals(0L, restored.savedAtEpochMillis)
        assertTrue(isStartupCacheFresh(restored.savedAtEpochMillis, nowEpochMillis = Long.MAX_VALUE))
    }

    @Test
    fun startupCacheExpiresAfterMaxAge() {
        val savedAt = 1_700_000_000_000

        assertTrue(isStartupCacheFresh(savedAt, nowEpochMillis = savedAt + FEED_STARTUP_CACHE_MAX_AGE_MILLIS))
        assertFalse(isStartupCacheFresh(savedAt, nowEpochMillis = savedAt + FEED_STARTUP_CACHE_MAX_AGE_MILLIS + 1))
    }

    @Test
    fun followCacheFileNamesAreScopedByKeyAndAccount() {
        val me = feedStartupCacheFileName("follow_dynamic_me")
        val other = feedStartupCacheFileName("follow_dynamic_other")
        val recommend = feedStartupCacheFileName("follow_recommend_me")

        assertEquals("feed_startup_cache_follow_dynamic_me.json", me)
        assertEquals(setOf(me, other, recommend).size, 3)
    }

    @Test
    fun cacheFileNameIsScopedByRecommendationModeAndAccount() {
        assertEquals("guest", feedStartupCacheAccountScope(""))
        assertEquals("guest", feedStartupCacheAccountScope("   "))
        assertEquals("user-1", feedStartupCacheAccountScope("user-1"))

        assertEquals(
            "home_feed_startup_cache_server_guest.json",
            homeFeedStartupCacheFileName(RecommendationMode.WEB, accountId = ""),
        )
        assertEquals(
            "home_feed_startup_cache_mixed_user-1.json",
            homeFeedStartupCacheFileName(RecommendationMode.MIXED, accountId = "user-1"),
        )
        assertEquals(
            "home_feed_startup_cache_local_guest.json",
            homeFeedStartupCacheFileName(RecommendationMode.LOCAL, accountId = ""),
        )
        assertEquals(
            "home_feed_startup_cache_android_guest.json",
            homeFeedStartupCacheFileName(RecommendationMode.ANDROID, accountId = ""),
        )
        // 同一账号、不同推荐模式不能共用一个文件，否则切换模式会看到另一模式的内容。
        assertEquals(
            RecommendationMode.entries.size,
            RecommendationMode.entries
                .map { homeFeedStartupCacheFileName(it, accountId = "user-1") }
                .distinct()
                .size,
        )
    }
}
