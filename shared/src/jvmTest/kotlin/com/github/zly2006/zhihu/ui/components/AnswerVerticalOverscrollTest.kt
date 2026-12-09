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

package com.github.zly2006.zhihu.ui.components

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class AnswerVerticalOverscrollTest {
    @Test
    fun dampedOffsetIsZeroAtRestAndBoundedByMax() {
        assertEquals(0f, dampedOverscrollOffset(0f, 200f, 1.2f))
        assertTrue(dampedOverscrollOffset(10_000f, 200f, 1.2f) <= 200f)
        assertTrue(dampedOverscrollOffset(-10_000f, 200f, 1.2f) >= -200f)
    }

    @Test
    fun dampedOffsetIsSymmetricAndMonotonic() {
        val up = dampedOverscrollOffset(120f, 200f, 1.2f)
        val down = dampedOverscrollOffset(-120f, 200f, 1.2f)
        assertEquals(up, -down)
        assertTrue(dampedOverscrollOffset(200f, 200f, 1.2f) > dampedOverscrollOffset(100f, 200f, 1.2f))
    }
}
