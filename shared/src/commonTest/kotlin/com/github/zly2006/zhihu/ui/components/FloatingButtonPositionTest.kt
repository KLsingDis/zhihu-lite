/*
 * Zhihu++ - Free & Ad-Free Zhihu client for all platforms.
 * Copyright (C) 2024-2026, zly2006 <i@zly2006.me>
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as
 * published by the Free Software Foundation (version 3 only).
 *
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE. See the
 * GNU Affero General Public License for more details.
 *
 * You should have received a copy of the GNU Affero General Public License
 * along with this program. If not, see <https://www.gnu.org/licenses/>.
 */

package com.github.zly2006.zhihu.ui.components

import kotlin.test.Test
import kotlin.test.assertEquals

class FloatingButtonPositionTest {
    private val bounds = computeFloatingButtonBounds(
        containerWidth = 1080f,
        containerHeight = 2400f,
        buttonSize = 150f,
        edgeMargin = 50f,
        topMargin = 100f,
        bottomAvoidance = 300f,
    )

    @Test
    fun defaultsToRightBottomWithSafeMargins() {
        assertEquals(50f, bounds.minX)
        assertEquals(880f, bounds.maxX)
        assertEquals(100f, bounds.minY)
        assertEquals(1900f, bounds.maxY)

        assertEquals(880f, resolveFloatingButtonX(Float.NaN, bounds, initiallyOnLeft = false))
        assertEquals(50f, resolveFloatingButtonX(Float.NaN, bounds, initiallyOnLeft = true))
        assertEquals(1900f, resolveFloatingButtonY(Float.NaN, bounds))
    }

    @Test
    fun legacySentinelAndOutOfBoundsValuesAreClamped() {
        assertEquals(880f, resolveFloatingButtonX(Float.MAX_VALUE, bounds, initiallyOnLeft = false))
        assertEquals(1900f, resolveFloatingButtonY(Float.MAX_VALUE, bounds))
        assertEquals(880f, resolveFloatingButtonX(1200f, bounds, initiallyOnLeft = false))
        assertEquals(50f, resolveFloatingButtonX(-20f, bounds, initiallyOnLeft = false))
        assertEquals(1900f, resolveFloatingButtonY(2100f, bounds))
        assertEquals(100f, resolveFloatingButtonY(0f, bounds))
    }

    @Test
    fun snappingKeepsMarginOnBothSides() {
        assertEquals(50f, snapFloatingButtonX(100f, bounds))
        assertEquals(880f, snapFloatingButtonX(900f, bounds))
    }

    @Test
    fun tinyContainerKeepsBoundsOrdered() {
        val tiny = computeFloatingButtonBounds(
            containerWidth = 100f,
            containerHeight = 100f,
            buttonSize = 150f,
            edgeMargin = 50f,
            topMargin = 60f,
            bottomAvoidance = 100f,
        )
        assertEquals(50f, tiny.minX)
        assertEquals(50f, tiny.maxX)
        assertEquals(60f, tiny.minY)
        assertEquals(60f, tiny.maxY)
    }

    @Test
    fun startMarginRespectsSideRailWithoutOverflowingRightEdge() {
        val railBounds = computeFloatingButtonBounds(
            containerWidth = 1600f,
            containerHeight = 1200f,
            buttonSize = 150f,
            edgeMargin = 50f,
            topMargin = 50f,
            bottomAvoidance = 100f,
            startMargin = 250f,
        )
        assertEquals(250f, railBounds.minX)
        assertEquals(1400f, railBounds.maxX)
        assertEquals(900f, railBounds.maxY)
        assertEquals(900f, railBounds.centerX)
        assertEquals(250f, resolveFloatingButtonX(Float.NaN, railBounds, initiallyOnLeft = true))
        assertEquals(1400f, resolveFloatingButtonX(Float.NaN, railBounds, initiallyOnLeft = false))
    }
}
