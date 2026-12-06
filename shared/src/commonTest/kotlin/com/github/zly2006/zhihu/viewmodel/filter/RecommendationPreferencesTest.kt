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

package com.github.zly2006.zhihu.viewmodel.filter

import com.github.zly2006.zhihu.data.CommonFeed
import com.github.zly2006.zhihu.data.Feed
import com.github.zly2006.zhihu.data.FeedDisplayItem
import com.github.zly2006.zhihu.data.Person
import com.github.zly2006.zhihu.data.toFeedDisplayItemNavDestinationJson
import com.github.zly2006.zhihu.navigation.Article
import com.github.zly2006.zhihu.navigation.ArticleType
import com.github.zly2006.zhihu.platform.MapSettingsStore
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class RecommendationPreferencesTest {
    @Test
    fun defaultTypeWeightsAreRecognizedAsDefault() {
        assertTrue(ContentTypeWeights.DEFAULT.isDefault)
        assertFalse(ContentTypeWeights.DEFAULT.copy(video = 1.0).isDefault)
        assertEquals(1.0, ContentTypeWeights.DEFAULT.weightOf(ContentType.ANSWER))
        assertEquals(0.8, ContentTypeWeights.DEFAULT.weightOf(ContentType.VIDEO))
        assertEquals(1.0, ContentTypeWeights.DEFAULT.weightOf(ContentType.COLUMN))
    }

    @Test
    fun typeWeightsRoundTripThroughSettingsStore() {
        val store = MapSettingsStore()
        assertEquals(ContentTypeWeights.DEFAULT, store.toContentTypeWeights())

        val custom = ContentTypeWeights(answer = 1.4, article = 0.3, question = 1.0, video = 0.0, pin = 1.5)
        store.putContentTypeWeights(custom)

        assertEquals(custom, store.toContentTypeWeights())
        assertFalse(store.toContentTypeWeights().isDefault)
    }

    @Test
    fun preferenceWeightIsClampedPerTargetType() {
        assertEquals(
            RecommendationPreference.MAX_TOPIC_WEIGHT,
            RecommendationPreference.clampWeight(RecommendationPreference.TARGET_TOPIC, 9.0),
        )
        assertEquals(
            RecommendationPreference.MIN_TOPIC_WEIGHT,
            RecommendationPreference.clampWeight(RecommendationPreference.TARGET_TOPIC, -1.0),
        )
        assertEquals(
            RecommendationPreference.MIN_AUTHOR_WEIGHT,
            RecommendationPreference.clampWeight(RecommendationPreference.TARGET_AUTHOR, -9.0),
        )
        assertEquals(
            RecommendationPreference.MAX_AUTHOR_WEIGHT,
            RecommendationPreference.clampWeight(RecommendationPreference.TARGET_AUTHOR, 9.0),
        )
    }

    @Test
    fun indexSumsTopicsAndAddsAuthorWeight() {
        val index = RecommendationPreferenceIndex.from(
            listOf(
                preference(RecommendationPreference.TARGET_TOPIC, "7", 1.5),
                preference(RecommendationPreference.TARGET_TOPIC, "8", 1.0),
                preference(RecommendationPreference.TARGET_AUTHOR, "author-a", -2.0),
            ),
        )

        assertEquals(0.0, index.score(null, emptyList()))
        assertEquals(2.5, index.score(null, listOf("7", "8")))
        assertEquals(0.5, index.score("author-a", listOf("7", "8")))
        assertEquals(2.5, index.score("author-b", listOf("7", "8")))
    }

    @Test
    fun emptyPreferenceWithDefaultWeightsKeepsOriginalOrder() {
        val items = listOf(item(1, "author-a"), item(2, "author-b"), item(3, "author-c"))

        val result = items.rankByRecommendationPreferences(RecommendationPreferenceIndex.EMPTY)

        assertEquals(items.map { it.title }, result.map { it.title })
    }

    @Test
    fun topicPreferencesPromoteMatchingItems() {
        val index = RecommendationPreferenceIndex.from(
            listOf(
                preference(RecommendationPreference.TARGET_TOPIC, "7", 1.0),
                preference(RecommendationPreference.TARGET_TOPIC, "8", 2.0),
            ),
        )
        val items = listOf(
            item(1, "author-a"),
            item(2, "author-b", topics = listOf(7)),
            item(3, "author-c", topics = listOf(8)),
        )

        val result = items.rankByRecommendationPreferences(index)

        // 8 权重更高排最前；7 次之；无偏好保持最后。同分时再按原顺序，不反转。
        assertEquals(listOf("内容 3", "内容 2", "内容 1"), result.map { it.title })
    }

    @Test
    fun authorPenaltyDemotesWithoutHiding() {
        val index = RecommendationPreferenceIndex.from(
            listOf(preference(RecommendationPreference.TARGET_AUTHOR, "author-a", -2.0)),
        )
        val items = listOf(item(1, "author-a"), item(2, "author-b"))

        val result = items.rankByRecommendationPreferences(index)

        assertEquals(listOf("内容 2", "内容 1"), result.map { it.title })
        assertEquals(2, result.size)
    }

    @Test
    fun equalScoresPreserveOriginalOrder() {
        val index = RecommendationPreferenceIndex.from(
            listOf(preference(RecommendationPreference.TARGET_AUTHOR, "author-a", 1.0)),
        )
        val items = listOf(item(1, "author-a"), item(2, "author-a"), item(3, "author-b"), item(4, "author-a"))

        val result = items.rankByRecommendationPreferences(index)

        assertEquals(listOf("内容 1", "内容 2", "内容 4", "内容 3"), result.map { it.title })
    }

    @Test
    fun typeWeightsReorderEvenWithoutTopicOrAuthorPreferences() {
        val weights = ContentTypeWeights(answer = 1.5, article = 0.5)
        val items = listOf(
            articleItem(1, "author-a"),
            answerItem(2, "author-b"),
        )

        val result = items.rankByRecommendationPreferences(RecommendationPreferenceIndex.EMPTY, weights)

        assertEquals(listOf("内容 2", "内容 1"), result.map { it.title })
    }

    private fun preference(
        targetType: String,
        targetId: String,
        weight: Double,
    ): RecommendationPreference = RecommendationPreference(
        targetType = targetType,
        targetId = targetId,
        weight = weight,
        createdAt = 1L,
    )

    private fun item(
        id: Long,
        authorId: String,
        topics: List<Long> = emptyList(),
    ): FeedDisplayItem = answerItem(id, authorId, topics)

    private fun answerItem(
        id: Long,
        authorId: String,
        topics: List<Long> = emptyList(),
    ): FeedDisplayItem = FeedDisplayItem(
        title = "内容 $id",
        summary = null,
        details = "",
        content = "",
        feed = CommonFeed(
            target = Feed.AnswerTarget(
                id = id,
                url = "https://www.zhihu.com/answer/$id",
                author = person(authorId),
                question = Feed.QuestionTarget(
                    id = 900 + id,
                    url = "https://www.zhihu.com/question/${900 + id}",
                    type = "question",
                    boundTopicIds = topics,
                ),
            ),
        ),
        navDestinationJson = Article(type = ArticleType.Answer, id = id).toFeedDisplayItemNavDestinationJson(),
    )

    private fun articleItem(
        id: Long,
        authorId: String,
    ): FeedDisplayItem = FeedDisplayItem(
        title = "内容 $id",
        summary = null,
        details = "",
        content = "",
        feed = CommonFeed(
            target = Feed.ArticleTarget(
                id = id,
                author = person(authorId),
                title = "文章 $id",
                content = "",
                excerpt = "",
                url = "https://zhuanlan.zhihu.com/p/$id",
                created = 0,
                updated = 0,
                voteupCount = 0,
            ),
        ),
        navDestinationJson = Article(type = ArticleType.Article, id = id).toFeedDisplayItemNavDestinationJson(),
    )

    private fun person(id: String): Person = Person(
        id = id,
        url = "https://api.zhihu.com/people/$id",
        userType = "people",
        name = "作者 $id",
        headline = "",
        avatarUrl = "",
    )
}
