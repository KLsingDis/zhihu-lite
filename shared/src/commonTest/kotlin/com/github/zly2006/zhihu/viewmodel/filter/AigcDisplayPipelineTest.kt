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
import com.github.zly2006.zhihu.platform.MapSettingsStore
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class AigcDisplayPipelineTest {
    @Test
    fun disabledKeepsListUntouched() {
        val items = listOf(item(1, "author-a", aiText), item(2, "author-b", humanText))

        val result = applyAigcToFeedItems(items, AigcSettings.DEFAULT, MapSettingsStore())

        assertEquals(items.map { it.answerId() }, result.map { it.answerId() })
        assertTrue(result.all { it.aigcVerdict == null })
    }

    @Test
    fun markAnnotatesHitsWithoutReordering() {
        val items = listOf(item(1, "author-a", aiText), item(2, "author-b", humanText))

        val result = applyAigcToFeedItems(items, markSettings, MapSettingsStore())

        assertEquals(listOf(1L, 2L), result.map { it.answerId() })
        assertNotNull(result[0].aigcVerdict).also { assertTrue(requireNotNull(it).isHit) }
        assertNull(result[1].aigcVerdict)
    }

    @Test
    fun hideRemovesOnlyHits() {
        val items = listOf(item(1, "author-a", aiText), item(2, "author-b", humanText), item(3, "author-c", aiText))

        val result = applyAigcToFeedItems(items, markSettings.copy(action = AigcAction.HIDE), MapSettingsStore())

        assertEquals(listOf(2L), result.map { it.answerId() })
    }

    @Test
    fun demoteIsStableAndKeepsEverything() {
        val items = listOf(
            item(1, "author-a", aiText),
            item(2, "author-b", humanText),
            item(3, "author-c", aiText),
            item(4, "author-d", humanText),
        )

        val result = applyAigcToFeedItems(items, markSettings.copy(action = AigcAction.DEMOTE), MapSettingsStore())

        assertEquals(listOf(2L, 4L, 1L, 3L), result.map { it.answerId() })
    }

    @Test
    fun hitsAreRecordedForAuthorPenalty() {
        val store = MapSettingsStore()
        val settings = markSettings.copy(action = AigcAction.HIDE)

        applyAigcToFeedItems(listOf(item(1, "author-a", aiText)), settings, store)

        assertEquals(1, store.loadAigcAuthorHitIndex().hitCount("author-a"))
    }

    @Test
    fun penalizedAuthorIsDemotedEvenWithoutOwnHit() {
        val store = MapSettingsStore()
        store.saveAigcAuthorHitIndex(
            AigcAuthorHitIndex.EMPTY
                .withHit("author-a", "answer:1")
                .withHit("author-a", "answer:2"),
        )
        val items = listOf(item(10, "author-a", humanText), item(11, "author-b", humanText))

        val result = applyAigcToFeedItems(items, markSettings.copy(action = AigcAction.DEMOTE), store)

        assertEquals(listOf(11L, 10L), result.map { it.answerId() })
        assertNull(result.last().aigcVerdict)
    }

    @Test
    fun repeatedListPassDoesNotInflateHitCount() {
        val store = MapSettingsStore()
        val page = listOf(item(1, "author-a", aiText))

        applyAigcToFeedItems(page, markSettings, store)
        applyAigcToFeedItems(page, markSettings, store)

        assertEquals(1, store.loadAigcAuthorHitIndex().hitCount("author-a"))
    }
}

private const val aiText = "在当今社会，人工智能正在改变一切。这不仅是一次技术革命，更是一场认知升级。我们要理解底层逻辑，掌握方法论，实现降本增效，打造护城河。" +
    "无论是个人还是企业，都要重视数据的价值，形成正向的闭环，抓住风口，实现破圈，提升价值感。" +
    "综上所述，希望本文对你有所帮助，欢迎在评论区留言，点赞关注，我们一起共勉。"

private const val humanText = "上周三晚上十一点，我在厨房试了第五次戚风蛋糕。配方来自《小岛老师的蛋糕教室》，低筋面粉 60 克、牛奶 40 克、玉米油 35 克。" +
    "第一次烤的时候我忘了预热，170 度直接放进去，结果中间塌成一个大坑。第二次蛋白打到硬性发泡，翻拌的时候消泡了，出炉只有 3 厘米高。" +
    "现在这个配方我已经稳定做出 8 厘米高的成品，切面没有布丁层，冷藏一夜后口感更湿润。"

private val markSettings = AigcSettings(enabled = true, action = AigcAction.MARK)

private fun item(
    id: Long,
    authorId: String,
    text: String,
): FeedDisplayItem = FeedDisplayItem(
    title = "回答 $id",
    summary = null,
    details = "",
    content = text,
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
            ),
        ),
    ),
    navDestinationJson = Article(type = ArticleType.Answer, id = id).toFeedDisplayItemNavDestinationJson(),
)

private fun FeedDisplayItem.answerId(): Long = (requireNotNull(navDestination) as Article).id
