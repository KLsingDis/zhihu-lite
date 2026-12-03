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

import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.layout
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp

/*
 * 单栏内容限宽（`docs/tablet-adaptation.md` P0 第 3 项）。
 *
 * 大屏上把正文 / 列表收窄到可读宽度并居中，但**不改变**调用方的布局契约：
 * 对齐、滚动、手势、`testTag` 边界、`pageTurnViewportWithGuide` 的坐标都按满宽算。
 */

/**
 * 限宽后的内容宽度。
 *
 * [maxWidth] 为 `null`（不限宽）或不小于 [availableWidth] 时返回 [availableWidth]，
 * 否则返回 [maxWidth]。纯函数，UI 与单测共用同一条路径。
 */
internal fun limitedContentWidth(availableWidth: Dp, maxWidth: Dp?): Dp = when {
    maxWidth == null -> availableWidth
    maxWidth > availableWidth -> availableWidth
    else -> maxWidth
}

/**
 * 可用宽度大于 [maxWidth] 时，把内容收窄到 [maxWidth] 并水平居中；否则不做任何处理。
 *
 * 与 `Modifier.widthIn` 的区别：本修饰符**对外仍报告完整可用宽度**，只在内部收窄并居中。
 *
 * 这样做的原因：`PaginatedList` 的 `modifier` 上挂着 `pageTurnViewportWithGuide`（必须包住真实滚动视口）
 * 和 `testTag`（`performScrollToIndex` 依赖它在 `LazyColumn` 节点上）。统一套一层 `Box` 会把这两者
 * 从滚动节点挪到外层，既有 instrumented test 会直接失效。这里只多一层测量，语义不变。
 */
internal fun Modifier.contentMaxWidth(maxWidth: Dp?): Modifier {
    if (maxWidth == null) return this
    return this.then(
        Modifier.layout { measurable, constraints ->
            if (!constraints.hasBoundedWidth) {
                val placeable = measurable.measure(constraints)
                return@layout layout(placeable.width, placeable.height) { placeable.place(0, 0) }
            }
            val limit = limitedContentWidth(constraints.maxWidth.toDp(), maxWidth).roundToPx()
            val placeable = measurable.measure(
                Constraints(
                    minWidth = constraints.minWidth.coerceAtMost(limit),
                    maxWidth = limit,
                    minHeight = constraints.minHeight,
                    maxHeight = constraints.maxHeight,
                ),
            )
            layout(constraints.maxWidth, placeable.height) {
                placeable.place(x = (constraints.maxWidth - placeable.width) / 2, y = 0)
            }
        },
    )
}
