/*
 * 这也 - 基于 Zhihu++ 的二次开发版本。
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

package com.github.zly2006.zhihu.data

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertSame

/**
 * E14-a 眉题类型词推导：卡片眉题直接复用 [Feed.Target.description]（穷尽五类型），
 * 类型词经 `feed?.target` 链取得；target 为 null（广告 / 未知）时不造词。
 */
class FeedTargetDescriptionTest {
    private val author = Person(
        id = "author-1",
        url = "",
        userType = "people",
        name = "作者",
        headline = "",
        avatarUrl = "",
    )

    @Test
    fun descriptionCoversEveryTargetType() {
        val question = Feed.QuestionTarget(id = 1, _title = "问题标题", url = "", type = "question")
        assertEquals("问题", question.description())
        assertEquals("回答", Feed.AnswerTarget(id = 2, url = "", question = question).description())
        assertEquals("文章", Feed.ArticleTarget(id = 3, url = "", author = author, title = "文章标题").description())
        assertEquals(
            "视频",
            Feed.VideoTarget(
                id = 4,
                author = author,
                commentCount = 0,
                title = "视频标题",
                description = "",
                excerpt = "",
            ).description(),
        )
        assertEquals("想法", Feed.PinTarget(id = 5, url = "", author = author).description())
    }

    @Test
    fun feedTargetChainExposesTypeWordForEyebrow() {
        val target = Feed.ArticleTarget(id = 6, url = "", author = author, title = "文章标题")
        val feed: Feed = CommonFeed(id = "feed-6", target = target)
        assertSame(target, feed.target)
        assertEquals("文章", feed.target?.description())
    }

    @Test
    fun unknownFeedProducesNoTypeWord() {
        val ad: Feed = AdvertisementFeed(actionText = "广告", ad = AdvertisementFeed.Ad())
        assertNull(ad.target)
        assertNull(CommonFeed(id = "feed-empty").target)
        val item = FeedDisplayItem(title = "广告", summary = null, details = "", feed = null)
        assertNull(item.feed?.target?.description())
    }
}
