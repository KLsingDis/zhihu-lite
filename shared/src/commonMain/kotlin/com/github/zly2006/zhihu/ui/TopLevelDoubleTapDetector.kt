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

import kotlin.time.TimeSource

/**
 * 顶层 tab 双击窗口状态机（E14-b）：[windowMillis] 内对同一 tab 的第二次点击判定为双击刷新。
 *
 * 纯逻辑、无 Compose 依赖；时钟可注入（[nowMillis]），默认用单调时钟，不受系统时间跳变影响。
 * 命中即消费两个锚点：三连击只触发一次刷新，第四击与第三击构成新的双击。
 */
class TopLevelDoubleTapDetector(
    private val windowMillis: Long = 300,
    nowMillis: (() -> Long)? = null,
) {
    private val origin = TimeSource.Monotonic.markNow()
    private val clock: () -> Long = nowMillis ?: { origin.elapsedNow().inWholeMilliseconds }

    private var previousTab: String? = null
    private var previousTapMillis: Long? = null

    /** 记录一次点击；与上一次同 tab 点击间隔不超过窗口时返回 true（双击命中）。 */
    fun onTap(tabKey: String): Boolean {
        val now = clock()
        val previous = previousTapMillis
        val hit = previousTab == tabKey && previous != null && now - previous <= windowMillis
        if (hit) {
            previousTab = null
            previousTapMillis = null
        } else {
            previousTab = tabKey
            previousTapMillis = now
        }
        return hit
    }
}
