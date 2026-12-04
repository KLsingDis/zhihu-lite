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

import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class TopLevelDoubleTapDetectorTest {
    private var clock = 0L

    private fun detector(windowMillis: Long = 300) = TopLevelDoubleTapDetector(windowMillis = windowMillis, nowMillis = { clock })

    @Test
    fun firstTapIsNotDoubleTap() {
        assertFalse(detector().onTap("home"))
    }

    @Test
    fun sameTabWithinWindowHits() {
        val detector = detector()
        assertFalse(detector.onTap("home"))
        clock = 299
        assertTrue(detector.onTap("home"))
    }

    @Test
    fun windowBoundaryIsInclusive() {
        val detector = detector()
        detector.onTap("home")
        clock = 300
        assertTrue(detector.onTap("home"))
    }

    @Test
    fun expiredWindowMissesAndStartsNewAnchor() {
        val detector = detector()
        detector.onTap("home")
        clock = 301
        assertFalse(detector.onTap("home"))
        clock = 400
        assertTrue(detector.onTap("home"))
    }

    @Test
    fun differentTabNeverHits() {
        val detector = detector()
        detector.onTap("home")
        clock = 100
        assertFalse(detector.onTap("follow"))
        clock = 200
        assertFalse(detector.onTap("home"))
    }

    @Test
    fun tripleTapConsumesAndFourthTapHitsAgain() {
        val detector = detector()
        assertFalse(detector.onTap("home"))
        clock = 100
        assertTrue(detector.onTap("home"))
        clock = 200
        assertFalse(detector.onTap("home"))
        clock = 300
        assertTrue(detector.onTap("home"))
    }

    @Test
    fun customWindowIsRespected() {
        val detector = detector(windowMillis = 500)
        detector.onTap("home")
        clock = 450
        assertTrue(detector.onTap("home"))
    }

    @Test
    fun defaultClockDoesNotThrow() {
        val detector = TopLevelDoubleTapDetector()
        assertFalse(detector.onTap("home"))
        assertFalse(detector.onTap("daily"))
    }
}
