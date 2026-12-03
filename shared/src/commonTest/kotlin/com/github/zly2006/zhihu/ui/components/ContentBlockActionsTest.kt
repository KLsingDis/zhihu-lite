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

package com.github.zly2006.zhihu.ui.components

import com.github.zly2006.zhihu.viewmodel.filter.BlockedContent
import com.github.zly2006.zhihu.viewmodel.filter.ContentType
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class ContentBlockActionsTest {
    @Test
    fun removesAllMatchesAndRestoresOriginalOrder() {
        val items = mutableListOf("a", "b", "c", "b", "d")

        val restores = items.removeWithRestore { it == "b" }

        assertEquals(listOf("a", "c", "d"), items)
        assertEquals(2, restores.size)
        restores.forEach { it() }
        assertEquals(listOf("a", "b", "c", "b", "d"), items)
    }

    @Test
    fun removingNothingReturnsNoRestoreActions() {
        val items = mutableListOf("a", "b")

        val restores = items.removeWithRestore { it == "z" }

        assertTrue(restores.isEmpty())
        assertEquals(listOf("a", "b"), items)
    }

    @Test
    fun restoringOnShorterListClampsToCurrentSize() {
        val items = mutableListOf("a", "b")
        val restores = items.removeWithRestore { it == "b" }

        items.clear()
        restores.forEach { it() }

        assertEquals(listOf("b"), items)
    }

    @Test
    fun questionTargetStoresQuestionSourceAndId() {
        val entity = ContentBlockTarget(
            contentType = ContentType.QUESTION,
            contentId = "42",
            title = "问题",
        ).toEntity()

        assertEquals(BlockedContent.SOURCE_QUESTION, entity.source)
        assertEquals(42L, entity.questionId)
    }

    @Test
    fun answerTargetKeepsQuestionAndAuthorReference() {
        val entity = ContentBlockTarget(
            contentType = ContentType.ANSWER,
            contentId = "7",
            title = "回答",
            questionId = 42L,
            authorName = "作者",
            authorId = "u1",
        ).toEntity()

        assertEquals(BlockedContent.SOURCE_CONTENT, entity.source)
        assertEquals(42L, entity.questionId)
        assertEquals("作者", entity.authorName)
        assertEquals("u1", entity.authorId)
    }

    @Test
    fun menuLabelFollowsContentType() {
        assertEquals("屏蔽这个问题", ContentBlockTarget(ContentType.QUESTION, "1", "t").menuLabel)
        assertEquals("屏蔽这条回答", ContentBlockTarget(ContentType.ANSWER, "1", "t").menuLabel)
        assertEquals("屏蔽这篇文章", ContentBlockTarget(ContentType.ARTICLE, "1", "t").menuLabel)
        assertEquals("屏蔽这条想法", ContentBlockTarget(ContentType.PIN, "1", "t").menuLabel)
        assertEquals("屏蔽这个视频", ContentBlockTarget(ContentType.VIDEO, "1", "t").menuLabel)
        assertEquals("屏蔽这条内容", ContentBlockTarget(ContentType.TOPIC, "1", "t").menuLabel)
    }
}
