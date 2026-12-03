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

package com.github.zly2006.zhihu.viewmodel

import com.github.zly2006.zhihu.data.OfficialBadge
import com.github.zly2006.zhihu.navigation.Article
import com.github.zly2006.zhihu.navigation.ArticleType
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class ArticleViewModelCacheRestoreTest {
    @Test
    fun cachedContentRoundTripsEveryFirstFrameField() {
        val model = ArticleViewModel(Article(type = ArticleType.Answer, id = 1), null)
        model.title = "问题标题"
        model.authorName = "答主"
        model.authorBio = "影视领域答主"
        model.authorAvatarSrc = "https://example.com/avatar.png"
        model.authorBadge = OfficialBadge(
            title = "体育领域创作者",
            description = "体育领域创作者",
            iconUrl = "https://example.com/badge.png",
        )
        model.content = "<p>正文</p>"
        model.voteUpCount = 120
        model.commentCount = 8
        model.createdAt = 1_700_000_000L
        model.updatedAt = 1_700_000_900L
        model.ipInfo = "北京"

        val restored = ArticleViewModel(Article(type = ArticleType.Answer, id = 2), null)
        restored.applyCachedContent(model.toCachedContent())

        assertEquals("体育领域创作者", restored.authorBadge?.title)
        assertEquals(1_700_000_000L, restored.createdAt)
        assertEquals(1_700_000_900L, restored.updatedAt)
        assertEquals("北京", restored.ipInfo)
        assertEquals("<p>正文</p>", restored.content)
        // votersTotal 缓存缺省时回退 voteUpCount，切回答首帧不闪「0 人赞同」。
        assertEquals(120, restored.votersTotal)
    }

    @Test
    fun legacyCacheWithoutBadgeOrDatesRestoresQuietly() {
        val cached = ArticleViewModel.CachedAnswerContent(
            article = Article(type = ArticleType.Answer, id = 1),
            title = "t",
            authorName = "a",
            authorBio = "b",
            authorAvatarUrl = "",
            content = "<p>c</p>",
            voteUpCount = 3,
            commentCount = 0,
        )
        val restored = ArticleViewModel(Article(type = ArticleType.Answer, id = 2), null)
        restored.applyCachedContent(cached)

        assertNull(restored.authorBadge)
        // 无日期时保持 0，由 UI 的 createdAt>0 守卫兜底，不渲染「发布于 1970」。
        assertEquals(0L, restored.createdAt)
        assertEquals(3, restored.votersTotal)
    }
}
