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

import com.github.zly2006.zhihu.data.FeedDisplayItem
import com.github.zly2006.zhihu.data.toFeedDisplayItemNavDestinationJson
import com.github.zly2006.zhihu.navigation.Article
import com.github.zly2006.zhihu.navigation.ArticleType
import kotlinx.coroutines.test.runTest
import kotlin.io.path.createTempDirectory
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class BlockedContentFilterTest {
    @Test
    fun storesAndRemovesBlockedContent() = runTest {
        val database = newDatabase()
        val dao = database.blockedContentDao()

        val id = dao.insert(content("answer", "1", "回答一"))
        assertTrue(dao.exists("answer", "1"))
        assertFalse(dao.exists("answer", "2"))

        dao.deleteById(id)
        assertFalse(dao.exists("answer", "1"))

        dao.insert(content("answer", "1", "回答一"))
        dao.deleteByContent("answer", "1")
        assertEquals(0, dao.count())

        dao.clearAll()
        database.close()
    }

    @Test
    fun sameContentIsReplacedInsteadOfDuplicated() = runTest {
        val database = newDatabase()
        val dao = database.blockedContentDao()

        dao.insert(content("answer", "1", "旧标题"))
        dao.insert(content("answer", "1", "新标题"))

        val stored = dao.getAll().single()
        assertEquals("新标题", stored.title)
        database.close()
    }

    @Test
    fun maintainLimitKeepsNewestRecords() = runTest {
        val database = newDatabase()
        val dao = database.blockedContentDao()

        dao.insert(content("answer", "1", "一", blockedTime = 1))
        dao.insert(content("answer", "2", "二", blockedTime = 2))
        dao.insert(content("answer", "3", "三", blockedTime = 3))

        dao.maintainLimit(2)

        assertEquals(listOf("3", "2"), dao.getAll().map { it.contentId })
        database.close()
    }

    @Test
    fun matchesBlockedContentAndQuestion() = runTest {
        val database = newDatabase()
        val dao = database.blockedContentDao()
        dao.insert(content("answer", "10", "回答"))
        dao.insert(
            content(
                contentType = ContentType.QUESTION,
                contentId = "20",
                title = "问题",
                source = BlockedContent.SOURCE_QUESTION,
            ),
        )
        val index = dao.loadIndex()

        assertEquals("回答", index.match(ContentType.ANSWER, "10")?.entry?.title)
        // 问题本身被屏蔽，问题页也要命中。
        assertEquals(true, index.match(ContentType.QUESTION, "20")?.blockedQuestion)
        // 回答属于被屏蔽的问题，按问题命中。
        val questionHit = index.match(ContentType.ANSWER, "11", questionId = 20)
        assertEquals("问题", questionHit?.entry?.title)
        assertEquals(true, questionHit?.blockedQuestion)
        // 未屏蔽的问题不误伤。
        assertNull(index.match(ContentType.ANSWER, "12", questionId = 21))
        // 上游没给问题 ID（0）时不能按问题 0 误伤。
        assertNull(index.match(ContentType.ANSWER, "13", questionId = 0))
        database.close()
    }

    @Test
    fun filtersDisplayItemsByContentAndQuestion() = runTest {
        val database = newDatabase()
        val dao = database.blockedContentDao()
        dao.insert(content("answer", "1", "屏蔽回答"))
        dao.insert(
            content(
                contentType = ContentType.QUESTION,
                contentId = "20",
                title = "屏蔽问题",
                source = BlockedContent.SOURCE_QUESTION,
            ),
        )

        val items = listOf(
            answerItem(id = 1, questionId = 0),
            answerItem(id = 2, questionId = 20),
            answerItem(id = 3, questionId = 21),
            answerItem(id = 0, questionId = 0),
        )

        val kept = filterBlockedDisplayItems(items, dao)

        assertEquals(listOf("answer:3", "answer:0"), kept.map { it.title })
        database.close()
    }

    @Test
    fun emptyBlocklistKeepsOriginalList() = runTest {
        val database = newDatabase()
        val items = listOf(answerItem(id = 1, questionId = 0))

        assertEquals(items, filterBlockedDisplayItems(items, database.blockedContentDao()))
        database.close()
    }

    private fun newDatabase(): ContentFilterDatabase = getContentFilterDatabase(
        createTempDirectory("blocked-content-filter").resolve("content-filter.db").toFile(),
    )

    private fun content(
        contentType: String,
        contentId: String,
        title: String,
        source: String = BlockedContent.SOURCE_CONTENT,
        blockedTime: Long = 0,
    ): BlockedContent = BlockedContent(
        contentType = contentType,
        contentId = contentId,
        title = title,
        source = source,
        blockedTime = blockedTime,
    )

    private fun answerItem(
        id: Long,
        questionId: Long,
    ): FeedDisplayItem = FeedDisplayItem(
        title = "answer:$id",
        summary = null,
        details = "",
        feed = null,
        navDestinationJson = Article(
            type = ArticleType.Answer,
            id = id,
            questionId = questionId,
        ).toFeedDisplayItemNavDestinationJson(),
    )
}
