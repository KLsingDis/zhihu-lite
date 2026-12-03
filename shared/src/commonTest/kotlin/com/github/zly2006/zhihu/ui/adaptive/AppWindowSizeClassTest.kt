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
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class AppWindowSizeClassTest {
    @Test
    fun widthBreakpointsMatchTheSingleSourceOfTruth() {
        assertEquals(WidthSizeClass.Compact, widthSizeClassOf(390.dp))
        assertEquals(WidthSizeClass.Compact, widthSizeClassOf(599.dp))
        assertEquals(WidthSizeClass.Medium, widthSizeClassOf(600.dp))
        assertEquals(WidthSizeClass.Medium, widthSizeClassOf(839.dp))
        assertEquals(WidthSizeClass.Expanded, widthSizeClassOf(840.dp))
        assertEquals(WidthSizeClass.Expanded, widthSizeClassOf(1199.dp))
        assertEquals(WidthSizeClass.Large, widthSizeClassOf(1200.dp))
        assertEquals(WidthSizeClass.Large, widthSizeClassOf(1920.dp))
    }

    @Test
    fun heightCompactIsBelow480dp() {
        assertEquals(HeightSizeClass.Compact, heightSizeClassOf(479.dp))
        assertEquals(HeightSizeClass.Medium, heightSizeClassOf(480.dp))
        assertEquals(HeightSizeClass.Expanded, heightSizeClassOf(1080.dp))
    }

    @Test
    fun phonePortraitKeepsBottomBarAndSinglePane() {
        val sizeClass = appWindowSizeClassOf(width = 390.dp, height = 844.dp)
        assertFalse(sizeClass.isWide)
        assertFalse(sizeClass.useNavigationRail)
        assertFalse(sizeClass.supportsListDetail)
        assertFalse(sizeClass.supportsSupportingPane)
        assertNull(sizeClass.singlePaneMaxWidth)
        assertEquals(ARTICLE_MAX_WIDTH, sizeClass.articleMaxWidth)
    }

    @Test
    fun shortLandscapePhoneFallsBackToPhoneFormEvenWhenWide() {
        // 横屏手机：宽度足够，但高度 Compact，必须降级为底栏 + 单栏（Q10）。
        // 行宽限制定的是最大行宽（Q12），与导航形态无关，宽度过 840dp 时仍生效。
        val sizeClass = appWindowSizeClassOf(width = 844.dp, height = 390.dp)
        assertFalse(sizeClass.isWide)
        assertFalse(sizeClass.useNavigationRail)
        assertFalse(sizeClass.supportsListDetail)
        assertFalse(sizeClass.supportsSupportingPane)
        assertEquals(SINGLE_PANE_MAX_WIDTH, sizeClass.singlePaneMaxWidth)
    }

    @Test
    fun portraitTabletGetsRailButStaysSinglePane() {
        // 竖屏平板 800x1280：rail 生效，双栏不生效（宽 < 840 且宽 < 高）。
        val sizeClass = appWindowSizeClassOf(width = 800.dp, height = 1280.dp)
        assertTrue(sizeClass.useNavigationRail)
        assertFalse(sizeClass.supportsListDetail)
        assertNull(sizeClass.singlePaneMaxWidth)
    }

    @Test
    fun expandedPortraitStillDoesNotSplit() {
        // 竖屏平板 900x1280：宽度过 840，但宽 < 高，保持单栏。
        val sizeClass = appWindowSizeClassOf(width = 900.dp, height = 1280.dp)
        assertTrue(sizeClass.useNavigationRail)
        assertFalse(sizeClass.supportsListDetail)
        assertEquals(SINGLE_PANE_MAX_WIDTH, sizeClass.singlePaneMaxWidth)
    }

    @Test
    fun landscapeTabletAt840SplitsIntoTwoPanes() {
        val sizeClass = appWindowSizeClassOf(width = 840.dp, height = 600.dp)
        assertTrue(sizeClass.supportsListDetail)
        assertFalse(sizeClass.supportsSupportingPane)
        assertEquals(SINGLE_PANE_MAX_WIDTH, sizeClass.singlePaneMaxWidth)
    }

    @Test
    fun desktopAt1280SplitsAndKeepsArticleNarrowerThanList() {
        val sizeClass = appWindowSizeClassOf(width = 1280.dp, height = 800.dp)
        assertTrue(sizeClass.useNavigationRail)
        assertTrue(sizeClass.supportsListDetail)
        assertTrue(sizeClass.supportsSupportingPane)
        assertEquals(SINGLE_PANE_MAX_WIDTH, sizeClass.singlePaneMaxWidth)
        assertEquals(ARTICLE_MAX_WIDTH, sizeClass.articleMaxWidth)
    }

    @Test
    fun supportingPaneNeedsBothLargeWidthAndSplitLayout() {
        // 1200dp 但高度 Compact：不构成双栏，也就没有第三栏。
        assertFalse(appWindowSizeClassOf(width = 1280.dp, height = 400.dp).supportsSupportingPane)
        // 1200dp 竖屏：宽度够但宽 < 高，仍不构成双栏。
        assertFalse(appWindowSizeClassOf(width = 1200.dp, height = 1600.dp).supportsSupportingPane)
        // 1199dp 横屏：差 1dp 不进第三栏。
        assertFalse(appWindowSizeClassOf(width = 1199.dp, height = 900.dp).supportsSupportingPane)
        assertTrue(appWindowSizeClassOf(width = 1200.dp, height = 900.dp).supportsSupportingPane)
    }

    @Test
    fun paneWidthsFollowTheDecidedValues() {
        assertEquals(840.dp, SINGLE_PANE_MAX_WIDTH)
        assertEquals(720.dp, ARTICLE_MAX_WIDTH)
        assertEquals(360.dp, SUPPORTING_PANE_WIDTH)
        assertEquals(96.dp, NAVIGATION_RAIL_WIDTH)
    }
}
