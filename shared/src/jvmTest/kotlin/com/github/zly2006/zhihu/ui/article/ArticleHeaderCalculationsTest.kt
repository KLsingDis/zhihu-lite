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

package com.github.zly2006.zhihu.ui.article

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class ArticleHeaderCalculationsTest {
    @Test
    fun atTopShowsDocumentHeaderAndHidesCompactTitle() {
        val state = computeArticleNearTopProgress(scrollY = 0, thresholdPx = 720f)
        assertEquals(1f, state.headerRevealProgress, 1e-6f)
        assertEquals(0f, state.compactTitleAlpha, 1e-6f)
    }

    @Test
    fun midScrollBeyondThresholdKeepsOnlyCompactTopBar() {
        val state = computeArticleNearTopProgress(scrollY = 1200, thresholdPx = 720f)
        assertEquals(0f, state.headerRevealProgress, 1e-6f)
        assertEquals(1f, state.compactTitleAlpha, 1e-6f)
    }

    @Test
    fun nearTopInterpolatesSmoothlyBetweenCompactAndHeader() {
        val nearTop = computeArticleNearTopProgress(scrollY = 180, thresholdPx = 720f)
        assertTrue(nearTop.headerRevealProgress > 0.7f && nearTop.headerRevealProgress < 1f)
        assertEquals(0f, nearTop.compactTitleAlpha, 1e-6f)

        val crossPoint = computeArticleNearTopProgress(scrollY = 540, thresholdPx = 720f)
        assertTrue(crossPoint.headerRevealProgress in 0.05f..0.3f)
        assertTrue(crossPoint.compactTitleAlpha > 0.2f && crossPoint.compactTitleAlpha < 0.8f)
    }

    @Test
    fun snapToTopTriggersOnlyInHalfRevealedZoneWithoutFastDownwardFling() {
        assertFalse(shouldSnapArticleHeaderToTop(scrollY = 0, snapThresholdPx = 264f, remainingVelocityY = 0f))
        assertTrue(shouldSnapArticleHeaderToTop(scrollY = 120, snapThresholdPx = 264f, remainingVelocityY = 20f))
        assertFalse(shouldSnapArticleHeaderToTop(scrollY = 120, snapThresholdPx = 264f, remainingVelocityY = -400f))
        assertFalse(shouldSnapArticleHeaderToTop(scrollY = 300, snapThresholdPx = 264f, remainingVelocityY = 0f))
    }
}
