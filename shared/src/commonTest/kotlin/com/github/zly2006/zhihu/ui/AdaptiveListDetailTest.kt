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

import androidx.compose.ui.unit.dp
import com.github.zly2006.zhihu.navigation.Article
import com.github.zly2006.zhihu.navigation.ArticleType
import com.github.zly2006.zhihu.navigation.CommentHolder
import com.github.zly2006.zhihu.navigation.Login
import com.github.zly2006.zhihu.navigation.Person
import com.github.zly2006.zhihu.navigation.Pin
import com.github.zly2006.zhihu.navigation.Question
import com.github.zly2006.zhihu.navigation.Search
import com.github.zly2006.zhihu.navigation.Topic
import com.github.zly2006.zhihu.platform.MapSettingsStore
import com.github.zly2006.zhihu.ui.adaptive.SUPPORTING_PANE_WIDTH
import com.github.zly2006.zhihu.ui.adaptive.appWindowSizeClassOf
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class AdaptiveListDetailTest {
    @Test
    fun defaultRatioMatchesReferenceAndRespectsMinimumWidths() {
        assertEquals((1264f / 3f).dp, normalizedListPaneWidth(1280.dp, DEFAULT_LIST_PANE_RATIO))
        assertEquals(MIN_LIST_PANE_WIDTH, normalizedListPaneWidth(840.dp, 0f))
        assertEquals(344.dp, normalizedListPaneWidth(840.dp, 1f))
    }

    @Test
    fun supportingPaneReservesWidthForCommentColumn() {
        val reservedWidth = SUPPORTING_PANE_WIDTH + LIST_DETAIL_DIVIDER_WIDTH
        // 1200dp 窗口扣掉 96dp rail 与评论栏后，列表与正文共享 712dp。
        assertEquals(
            MIN_LIST_PANE_WIDTH,
            normalizedListPaneWidth(
                availableWidth = 1104.dp,
                requestedRatio = DEFAULT_LIST_PANE_RATIO,
                reservedTrailingWidth = reservedWidth,
            ),
        )
        assertEquals(
            392.dp,
            normalizedListPaneWidth(
                availableWidth = 1104.dp,
                requestedRatio = 1f,
                reservedTrailingWidth = reservedWidth,
            ),
        )
    }

    @Test
    fun narrowSplitKeepsDetailMinimumInsteadOfThrowing() {
        // 840dp 窗口扣掉 rail 后放不下 320 + 480 + 16，此时优先保正文而不是让 coerceIn 越界。
        assertEquals(248.dp, normalizedListPaneWidth(744.dp, DEFAULT_LIST_PANE_RATIO))
    }

    @Test
    fun occludingHingeWidensDividerAndShrinksListSpace() {
        // 折叠屏遮挡铰链 40dp：分栏线让出铰链宽度，列表上限随之从 528dp 降到 504dp。
        assertEquals(
            504.dp,
            normalizedListPaneWidth(
                availableWidth = 1024.dp,
                requestedRatio = 1f,
                dividerWidth = 40.dp,
            ),
        )
    }

    @Test
    fun detailPaneDestinationClassificationCoversContentAndListPages() {
        assertTrue(Article(type = ArticleType.Article, id = 1).isDetailPaneDestination())
        assertTrue(Pin(id = 3).isDetailPaneDestination())
        // 问题 / 用户 / 话题 / 搜索从左侧列表打开时进右栏，左侧列表保持可见。
        assertTrue(Question(questionId = 2).isDetailPaneDestination())
        assertTrue(Person(id = "user-id", urlToken = "user-token").isDetailPaneDestination())
        assertTrue(Topic(id = "topic-id").isDetailPaneDestination())
        assertTrue(Search().isDetailPaneDestination())
        assertTrue(CommentHolder("comment", Article(type = ArticleType.Answer, id = 1)).isDetailPaneDestination())
        assertTrue(CommentHolder("comment", Question(questionId = 2)).isDetailPaneDestination())
        assertFalse(Login.isDetailPaneDestination())
    }

    @Test
    fun readingContentDrillDownStaysInListPane() {
        // 右栏正在读文章时，问题 / 用户 / 话题进左栏，文章继续留在右栏（issue #680）。
        assertTrue(Question(questionId = 2).isListPaneDrillDownDestination())
        assertTrue(Person(id = "user-id", urlToken = "user-token").isListPaneDrillDownDestination())
        assertTrue(Topic(id = "topic-id").isListPaneDrillDownDestination())
        // 另一篇文章 / 想法 / 搜索仍然在右栏内前进。
        assertFalse(Article(type = ArticleType.Article, id = 1).isListPaneDrillDownDestination())
        assertFalse(Pin(id = 3).isListPaneDrillDownDestination())
        assertFalse(Search().isListPaneDrillDownDestination())
        assertFalse(Login.isListPaneDrillDownDestination())
    }

    @Test
    fun listDetailNeedsEnabledAutoModeAndSplitCapableWindow() {
        assertTrue(
            canShowListDetail(
                enabled = true,
                forceSingleColumn = false,
                sizeClass = appWindowSizeClassOf(width = 1000.dp, height = 600.dp),
            ),
        )
        assertFalse(
            canShowListDetail(
                enabled = false,
                forceSingleColumn = false,
                sizeClass = appWindowSizeClassOf(width = 1000.dp, height = 600.dp),
            ),
        )
        assertFalse(
            canShowListDetail(
                enabled = true,
                forceSingleColumn = true,
                sizeClass = appWindowSizeClassOf(width = 1000.dp, height = 600.dp),
            ),
        )
        // 尺寸不达标时，开关开着也不分栏（规则由断点封装统一判断）。
        assertFalse(
            canShowListDetail(
                enabled = true,
                forceSingleColumn = false,
                sizeClass = appWindowSizeClassOf(width = 800.dp, height = 1280.dp),
            ),
        )
    }

    @Test
    fun oldListDetailPreferenceMigratesToForceSingleColumn() {
        val keptAutoSplit = MapSettingsStore(mutableMapOf<String, Any>(LANDSCAPE_LIST_DETAIL_PREFERENCE_KEY to true))
        assertFalse(readForceSingleColumn(keptAutoSplit))
        assertFalse(keptAutoSplit.getBoolean(FORCE_SINGLE_COLUMN_KEY, true))
        assertTrue(keptAutoSplit.getBoolean(LAYOUT_PREFERENCE_MIGRATED_KEY, false))
        assertFalse(keptAutoSplit.getBoolean(LANDSCAPE_LIST_DETAIL_PREFERENCE_KEY, false))

        val keptSingleColumn = MapSettingsStore(mutableMapOf<String, Any>(LANDSCAPE_LIST_DETAIL_PREFERENCE_KEY to false))
        assertTrue(readForceSingleColumn(keptSingleColumn))
        assertTrue(keptSingleColumn.getBoolean(FORCE_SINGLE_COLUMN_KEY, false))
    }

    @Test
    fun migratedLayoutPreferenceIsNotOverwrittenByOldKey() {
        val settings = MapSettingsStore(
            mutableMapOf(
                LAYOUT_PREFERENCE_MIGRATED_KEY to true,
                LANDSCAPE_LIST_DETAIL_PREFERENCE_KEY to false,
                FORCE_SINGLE_COLUMN_KEY to false,
            ),
        )
        assertFalse(readForceSingleColumn(settings))
    }

    @Test
    fun freshInstallDefaultsToAutomaticSplit() {
        val settings = MapSettingsStore()
        assertFalse(readForceSingleColumn(settings))
        assertTrue(settings.getBoolean(LAYOUT_PREFERENCE_MIGRATED_KEY, false))
    }
}
