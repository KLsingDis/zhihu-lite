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
import com.github.zly2006.zhihu.data.navDestination
import com.github.zly2006.zhihu.data.toFeedDisplayItemNavDestinationJson
import com.github.zly2006.zhihu.navigation.Article
import com.github.zly2006.zhihu.navigation.ArticleType
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class NotInterestedSupportTest {
    @Test
    fun contentRecordDropsOnlyThatItem() {
        val index = NotInterestedIndex.from(
            listOf(record(NotInterestedRecord.TARGET_CONTENT, "answer:1")),
        )
        val items = listOf(answerItem(1, "author-1"), answerItem(2, "author-2"))

        assertEquals(listOf(2L), items.filterNotInterestedContent(index).map { it.answerId() })
    }

    @Test
    fun authorRecordDemotesWithoutHiding() {
        val index = NotInterestedIndex.from(
            listOf(record(NotInterestedRecord.TARGET_AUTHOR, "author-1")),
        )
        val items = listOf(
            answerItem(1, "author-1"),
            answerItem(2, "author-2"),
            answerItem(3, "author-1"),
        )

        val demoted = items.demoteNotInterestedSignals(index)

        assertEquals(listOf(2L, 1L, 3L), demoted.map { it.answerId() })
        assertEquals(items.size, demoted.size)
    }

    @Test
    fun topicRecordDemotesToEnd() {
        val index = NotInterestedIndex.from(
            listOf(record(NotInterestedRecord.TARGET_TOPIC, "10")),
        )
        val items = listOf(
            answerItem(1, "author-1", topics = listOf(10L)),
            answerItem(2, "author-2"),
            answerItem(3, "author-3", topics = listOf(11L)),
        )

        assertEquals(listOf(2L, 3L, 1L), items.demoteNotInterestedSignals(index).map { it.answerId() })
    }

    @Test
    fun emptyIndexKeepsOrderAndItems() {
        val items = listOf(answerItem(1, "author-1", listOf(10L)), answerItem(2, "author-2"))

        assertEquals(items, items.filterNotInterestedContent(NotInterestedIndex.EMPTY))
        assertEquals(items, items.demoteNotInterestedSignals(NotInterestedIndex.EMPTY))
    }

    @Test
    fun everyItemMatchingStillKeepsRelativeOrder() {
        val index = NotInterestedIndex.from(
            listOf(record(NotInterestedRecord.TARGET_AUTHOR, "author-1")),
        )
        val items = listOf(
            answerItem(1, "author-1"),
            answerItem(2, "author-1"),
            answerItem(3, "author-1"),
        )

        assertEquals(listOf(1L, 2L, 3L), items.demoteNotInterestedSignals(index).map { it.answerId() })
    }

    @Test
    fun signalsCollectContentAuthorAndTopics() {
        val signals = requireNotNull(
            answerItem(1, "author-1", topics = listOf(10L)).toNotInterestedSignals(),
        )

        assertEquals(NotInterestedRecord.TARGET_CONTENT, signals.content.targetType)
        assertEquals("answer:1", signals.content.targetId)
        assertEquals("author-1", signals.author?.targetId)
        assertEquals(listOf("10"), signals.topics.map { it.targetId })
        assertEquals(
            listOf(
                NotInterestedRecord.CONTENT_WEIGHT,
                NotInterestedRecord.WEAK_WEIGHT,
                NotInterestedRecord.WEAK_WEIGHT,
            ),
            signals.toRecords().map { it.weight },
        )
    }

    @Test
    fun signalsRequireContentIdentity() {
        val item = FeedDisplayItem(
            title = "没有身份的内容",
            summary = null,
            details = "",
            feed = null,
        )

        assertNull(item.toNotInterestedSignals())
        assertEquals("unknown", item.resolveContentIdentity().type)
    }

    private fun answerItem(
        id: Long,
        authorId: String,
        topics: List<Long> = emptyList(),
    ): FeedDisplayItem = FeedDisplayItem(
        title = "回答 $id",
        summary = null,
        details = "",
        feed = CommonFeed(
            target = Feed.AnswerTarget(
                id = id,
                url = "https://www.zhihu.com/answer/$id",
                author = Person(
                    id = authorId,
                    url = "https://api.zhihu.com/people/$authorId",
                    userType = "people",
                    name = "作者 $authorId",
                    headline = "",
                    avatarUrl = "",
                ),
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

    private fun record(
        targetType: String,
        targetId: String,
    ): NotInterestedRecord = NotInterestedRecord(
        targetType = targetType,
        targetId = targetId,
        createdAt = 1L,
    )
}

private fun FeedDisplayItem.answerId(): Long = (requireNotNull(navDestination) as Article).id
