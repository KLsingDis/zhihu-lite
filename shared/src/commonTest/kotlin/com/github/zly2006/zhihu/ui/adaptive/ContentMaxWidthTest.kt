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

package com.github.zly2006.zhihu.ui.adaptive

import androidx.compose.ui.unit.dp
import kotlin.test.Test
import kotlin.test.assertEquals

class ContentMaxWidthTest {
    @Test
    fun unboundedContentKeepsAvailableWidth() {
        assertEquals(390.dp, limitedContentWidth(availableWidth = 390.dp, maxWidth = null))
        assertEquals(1280.dp, limitedContentWidth(availableWidth = 1280.dp, maxWidth = null))
    }

    @Test
    fun contentNarrowerThanAvailableKeepsAvailableWidth() {
        assertEquals(490.dp, limitedContentWidth(availableWidth = 490.dp, maxWidth = SINGLE_PANE_MAX_WIDTH))
        assertEquals(490.dp, limitedContentWidth(availableWidth = 490.dp, maxWidth = ARTICLE_MAX_WIDTH))
    }

    @Test
    fun availableWidthExactlyAtLimitIsUnchanged() {
        assertEquals(840.dp, limitedContentWidth(availableWidth = 840.dp, maxWidth = SINGLE_PANE_MAX_WIDTH))
        assertEquals(720.dp, limitedContentWidth(availableWidth = 720.dp, maxWidth = ARTICLE_MAX_WIDTH))
    }

    @Test
    fun wideContentIsClampedToLimit() {
        assertEquals(840.dp, limitedContentWidth(availableWidth = 1184.dp, maxWidth = SINGLE_PANE_MAX_WIDTH))
        assertEquals(720.dp, limitedContentWidth(availableWidth = 1184.dp, maxWidth = ARTICLE_MAX_WIDTH))
        assertEquals(720.dp, limitedContentWidth(availableWidth = 2560.dp, maxWidth = ARTICLE_MAX_WIDTH))
    }

    @Test
    fun limitsComeFromTheSingleSourceOfTruth() {
        // 单栏列表阈值只在 ≥840dp 时生效；手机形态给 null，限宽修饰符等于不挂。
        assertEquals(
            SINGLE_PANE_MAX_WIDTH,
            limitedContentWidth(availableWidth = 1200.dp, maxWidth = appWindowSizeClassOf(1200.dp, 900.dp).singlePaneMaxWidth),
        )
        assertEquals(
            390.dp,
            limitedContentWidth(availableWidth = 390.dp, maxWidth = appWindowSizeClassOf(390.dp, 844.dp).singlePaneMaxWidth),
        )
        // 正文限宽对所有形态生效，但内容本身不够宽时不做任何收窄。
        assertEquals(
            ARTICLE_MAX_WIDTH,
            limitedContentWidth(availableWidth = 1200.dp, maxWidth = appWindowSizeClassOf(1200.dp, 900.dp).articleMaxWidth),
        )
        assertEquals(
            390.dp,
            limitedContentWidth(availableWidth = 390.dp, maxWidth = appWindowSizeClassOf(390.dp, 844.dp).articleMaxWidth),
        )
    }
}
