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
        // votersTotal 派生自 voteUpCount，切回答首帧不会闪「0 人赞同」。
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

    @Test
    fun answerSwitchPendingContentIsAppliedDuringConstruction() {
        val state = sharedArticleAnswerSwitchState
        val savedPending = state.pendingInitialContent
        val savedNavigating = state.navigatingFromAnswerSwitch
        try {
            val target = Article(type = ArticleType.Answer, id = 21)
            val pending = ArticleViewModel.CachedAnswerContent(
                article = target,
                title = "问题标题",
                authorName = "答主",
                authorBio = "影视领域答主",
                authorAvatarUrl = "",
                content = "<p>缓存正文</p>",
                voteUpCount = 1395,
                commentCount = 12,
                votersSocialText = "张三、李四等 1395 人赞同了该回答",
            )
            state.pendingInitialContent = pending
            state.navigatingFromAnswerSwitch = true

            // 构造阶段就铺好首帧；等 LaunchedEffect 再 apply 会先画一帧空正文再整块替换（E12-6）。
            val model = ArticleViewModel(target, null)

            assertEquals("<p>缓存正文</p>", model.content)
            assertEquals("问题标题", model.title)
            assertEquals(1395, model.voteUpCount)
            assertEquals(1395, model.votersTotal)
            assertEquals(12, model.commentCount)
            assertEquals("张三、李四等 1395 人赞同了该回答", model.votersSocialText)
            assertNull(state.pendingInitialContent)
        } finally {
            state.pendingInitialContent = savedPending
            state.navigatingFromAnswerSwitch = savedNavigating
        }
    }

    @Test
    fun answerSwitchPendingContentSurvivesMismatchedTarget() {
        val state = sharedArticleAnswerSwitchState
        val savedPending = state.pendingInitialContent
        val savedNavigating = state.navigatingFromAnswerSwitch
        try {
            state.navigatingFromAnswerSwitch = true
            // id 不同：分栏复用 ViewModel 时不能把别的回答正文串进这一页。
            val otherId = ArticleViewModel.CachedAnswerContent(
                article = Article(type = ArticleType.Answer, id = 99),
                title = "别的问题",
                authorName = "别人",
                authorBio = "",
                authorAvatarUrl = "",
                content = "<p>别人的正文</p>",
                voteUpCount = 1,
                commentCount = 1,
            )
            state.pendingInitialContent = otherId
            assertEquals("", ArticleViewModel(Article(type = ArticleType.Answer, id = 21), null).content)
            assertEquals(otherId, state.pendingInitialContent)

            // 类型不同同样不消费，留给真正目标。
            val otherType = otherId.copy(article = Article(type = ArticleType.Article, id = 21))
            state.pendingInitialContent = otherType
            assertEquals("", ArticleViewModel(Article(type = ArticleType.Answer, id = 21), null).content)
            assertEquals(otherType, state.pendingInitialContent)
        } finally {
            state.pendingInitialContent = savedPending
            state.navigatingFromAnswerSwitch = savedNavigating
        }
    }

    @Test
    fun answerSwitchPendingContentIgnoredWithoutSwitchFlag() {
        val state = sharedArticleAnswerSwitchState
        val savedPending = state.pendingInitialContent
        val savedNavigating = state.navigatingFromAnswerSwitch
        try {
            val target = Article(type = ArticleType.Answer, id = 21)
            val pending = ArticleViewModel.CachedAnswerContent(
                article = target,
                title = "问题标题",
                authorName = "答主",
                authorBio = "",
                authorAvatarUrl = "",
                content = "<p>缓存正文</p>",
                voteUpCount = 7,
                commentCount = 7,
            )
            state.pendingInitialContent = pending
            // 首次进入详情（不是切回答）时，残留的 pending 不能被当作首帧内容。
            state.navigatingFromAnswerSwitch = false

            assertEquals("", ArticleViewModel(target, null).content)
            assertEquals(pending, state.pendingInitialContent)
        } finally {
            state.pendingInitialContent = savedPending
            state.navigatingFromAnswerSwitch = savedNavigating
        }
    }
}
