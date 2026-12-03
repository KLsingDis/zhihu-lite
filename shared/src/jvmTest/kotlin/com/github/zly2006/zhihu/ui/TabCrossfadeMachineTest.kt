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

package com.github.zly2006.zhihu.ui

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotSame
import kotlin.test.assertNull
import kotlin.test.assertSame
import kotlin.test.assertTrue

/**
 * E13-a 底栏 crossfade 状态机单测：叠放 alpha、预组合跨度、重入同一性守卫、取消复位。
 * 动画驱动层（Controller + PagerState）依赖 Compose 运行时，不在本单测范围，
 * 由临时 JVM 截图与真机录屏验收。
 */
class TabCrossfadeMachineTest {
    @Test
    fun samePageSelectionIsNoOp() {
        val machine = TabCrossfadeMachine()
        assertNull(machine.beginTransition(2, 2))
        assertNull(machine.current)
        assertFalse(machine.isFading)
        assertEquals(0, machine.beyondViewportPageCount)
        assertEquals(1f, machine.progress)
        assertEquals(1f, machine.alphaFor(2))
    }

    @Test
    fun beginOverlaysSourceAndTargetWithPrecomposedSpan() {
        val machine = TabCrossfadeMachine()
        checkNotNull(machine.beginTransition(0, 2))
        assertTrue(machine.isFading)
        assertEquals(0f, machine.progress)
        // 隔 2 tab：预组合跨度 = |from−to|，中间页真实实例被组合但不参与叠放。
        assertEquals(2, machine.beyondViewportPageCount)
        assertEquals(1f, machine.alphaFor(0))
        assertEquals(0f, machine.alphaFor(2))
        assertEquals(0f, machine.alphaFor(1))
        assertEquals(0f, machine.alphaFor(5))
        // 相邻 tab：只预组合来源 / 目标两页，零额外页。
        machine.cancel()
        checkNotNull(machine.beginTransition(3, 4))
        assertEquals(1, machine.beyondViewportPageCount)
    }

    @Test
    fun advanceMixesAlphaBetweenSourceAndTarget() {
        val machine = TabCrossfadeMachine()
        val transition = checkNotNull(machine.beginTransition(0, 1))
        assertTrue(machine.advance(transition, 0.25f))
        assertEquals(0.25f, machine.progress)
        assertEquals(0.75f, machine.alphaFor(0), 1e-6f)
        assertEquals(0.25f, machine.alphaFor(1), 1e-6f)
        assertEquals(0f, machine.alphaFor(2))
        assertTrue(machine.advance(transition, 1f))
        assertEquals(0f, machine.alphaFor(0), 1e-6f)
        assertEquals(1f, machine.alphaFor(1), 1e-6f)
    }

    @Test
    fun reentryInvalidatesStaleTransitionWrites() {
        val machine = TabCrossfadeMachine()
        val stale = checkNotNull(machine.beginTransition(0, 2))
        assertTrue(machine.advance(stale, 0.5f))
        val fresh = checkNotNull(machine.beginTransition(2, 4))
        assertNotSame(stale, fresh)
        // 旧 transition 的推进 / 完成一律失效，且不污染新 fade 的进度。
        assertFalse(machine.advance(stale, 0.9f))
        assertEquals(0f, machine.progress)
        assertFalse(machine.completeTransition(stale))
        assertSame(fresh, machine.current)
        assertTrue(machine.advance(fresh, 0.5f))
        assertEquals(0.5f, machine.progress)
        assertTrue(machine.completeTransition(fresh))
        assertNull(machine.current)
    }

    @Test
    fun samePageBeginDuringFadeKeepsCurrentTransition() {
        val machine = TabCrossfadeMachine()
        val transition = checkNotNull(machine.beginTransition(0, 2))
        assertTrue(machine.advance(transition, 0.5f))
        // 重选当前 tab 不打断进行中的 fade（回顶部由调用方独立路径处理）。
        assertNull(machine.beginTransition(1, 1))
        assertSame(transition, machine.current)
        assertEquals(0.5f, machine.progress)
        assertEquals(2, machine.beyondViewportPageCount)
    }

    @Test
    fun cancelRestoresIdleLayout() {
        val machine = TabCrossfadeMachine()
        val transition = checkNotNull(machine.beginTransition(0, 3))
        assertTrue(machine.advance(transition, 0.4f))
        machine.cancel()
        assertNull(machine.current)
        assertFalse(machine.isFading)
        assertEquals(1f, machine.progress)
        assertEquals(0, machine.beyondViewportPageCount)
        assertEquals(1f, machine.alphaFor(0))
        assertEquals(1f, machine.alphaFor(3))
        // 取消后旧 transition 彻底失效。
        assertFalse(machine.advance(transition, 0.9f))
        assertFalse(machine.completeTransition(transition))
    }

    @Test
    fun completeRecyclesBeyondAndRestoresOpacity() {
        val machine = TabCrossfadeMachine()
        val transition = checkNotNull(machine.beginTransition(1, 2))
        assertTrue(machine.advance(transition, 0.8f))
        assertTrue(machine.completeTransition(transition))
        assertNull(machine.current)
        assertEquals(1f, machine.progress)
        assertEquals(0, machine.beyondViewportPageCount)
        assertEquals(1f, machine.alphaFor(1))
        assertEquals(1f, machine.alphaFor(2))
        // 二次完成请求无效（Job 清理与配置变更取消可能先后到达）。
        assertFalse(machine.completeTransition(transition))
    }

    @Test
    fun advanceCoercesProgressIntoUnitRange() {
        val machine = TabCrossfadeMachine()
        val transition = checkNotNull(machine.beginTransition(0, 1))
        assertTrue(machine.advance(transition, 1.5f))
        assertEquals(1f, machine.progress)
        assertTrue(machine.advance(transition, -0.2f))
        assertEquals(0f, machine.progress)
        assertEquals(1f, machine.alphaFor(0))
        assertEquals(0f, machine.alphaFor(1))
    }

    @Test
    fun idleAlphaIsFullyOpaqueForEveryPage() {
        val machine = TabCrossfadeMachine()
        // idle（含横滑）：纯空间跟手，所有页全不透明，无淡化。
        for (page in 0..6) {
            assertEquals(1f, machine.alphaFor(page))
        }
    }
}
