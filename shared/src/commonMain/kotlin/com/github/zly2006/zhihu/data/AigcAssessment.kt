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

package com.github.zly2006.zhihu.data

import kotlinx.serialization.Serializable

/**
 * 端侧 AIGC 规则判定的三档结果。
 *
 * 顺序即强弱，`compareTo` 可用于阈值比较；[NONE] 表示未命中，不应该在卡片上显示任何标记。
 */
@Serializable
enum class AigcLevel {
    NONE,
    SUSPECTED,
    HIGHLY_SUSPECTED,
}

/**
 * 一次端侧判定的完整结果，挂在 `FeedDisplayItem` 上随列表流转。
 *
 * [reasons] 是给人看的判定依据，必须能对应到具体文本特征；
 * 详情页直接展示这些字符串，不要在别处再拼一套解释。
 */
@Serializable
data class AigcVerdict(
    val level: AigcLevel,
    val score: Double,
    val reasons: List<String> = emptyList(),
) {
    val isHit: Boolean get() = level != AigcLevel.NONE
}
