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

import androidx.compose.material3.adaptive.ExperimentalMaterial3AdaptiveApi
import androidx.compose.material3.adaptive.currentWindowAdaptiveInfoV2
import androidx.compose.runtime.Composable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/*
 * 全项目唯一的大屏断点定义。
 *
 * 规范见 `docs/tablet-adaptation.md` 第六节：本项目只认一套口径，其他代码一律读本文件的结果，
 * 不得再自行比较 600 / 840 / 1200。判定的输入是布局可用尺寸（`BoxWithConstraints` 的
 * `maxWidth` / `maxHeight`），保证「宽 > 高」这类相对判断与绝对阈值用的是同一份数字。
 */

/** 窗口宽度档位，阈值来自 M3 设计规范的 600 / 840 / 1200dp。 */
enum class WidthSizeClass {
    /** < 600dp：手机竖屏、小折叠外屏。 */
    Compact,

    /** 600–839dp：竖屏平板、折叠展开。 */
    Medium,

    /** 840–1199dp：横屏平板、桌面窗口。 */
    Expanded,

    /** ≥ 1200dp：可容纳第三栏（评论 supporting pane）。 */
    Large,
}

/** 窗口高度档位。只有 Compact（< 480dp，短横屏）有行为含义。 */
enum class HeightSizeClass {
    Compact,

    /** 480–839dp：普通手机竖屏。 */
    Medium,

    /** ≥ 840dp：竖屏平板。 */
    Expanded,
}

/**
 * 一次断点判定的完整结果。
 *
 * [width] / [height] 是布局可用尺寸，用于「宽 > 高」这类相对判断；
 * 档位用于 600 / 840 / 1200 这类绝对判断。
 */
data class AppWindowSizeClass(
    val width: Dp,
    val height: Dp,
    val widthSizeClass: WidthSizeClass,
    val heightSizeClass: HeightSizeClass,
) {
    /** 非手机形态：宽度 ≥ 600dp，且高度不是短横屏。 */
    val isWide: Boolean
        get() = widthSizeClass != WidthSizeClass.Compact && heightSizeClass != HeightSizeClass.Compact

    /** 侧边 rail 导航（Q4 / Q13）：宽度 ≥ 600dp 且高度非 Compact，否则保持底栏。 */
    val useNavigationRail: Boolean
        get() = isWide

    /** 双栏（Q10）：宽度 ≥ 840dp、宽 > 高、高度非 Compact。是否真的分栏还要看用户偏好。 */
    val supportsListDetail: Boolean
        get() = when (widthSizeClass) {
            WidthSizeClass.Compact, WidthSizeClass.Medium -> false
            WidthSizeClass.Expanded, WidthSizeClass.Large ->
                heightSizeClass != HeightSizeClass.Compact && width > height
        }

    /** 评论第三栏（Q19）：宽度 ≥ 1200dp 且已满足双栏条件。 */
    val supportsSupportingPane: Boolean
        get() = widthSizeClass == WidthSizeClass.Large && supportsListDetail

    /**
     * 单栏列表限宽（Q12）：≥ 840dp 时 840dp 居中，600–839dp 不限。
     *
     * 返回 `null` 表示不限宽。
     */
    val singlePaneMaxWidth: Dp?
        get() = when (widthSizeClass) {
            WidthSizeClass.Compact, WidthSizeClass.Medium -> null
            WidthSizeClass.Expanded, WidthSizeClass.Large -> SINGLE_PANE_MAX_WIDTH
        }

    /** 正文限宽（Q11）：所有形态统一 720dp 居中。 */
    val articleMaxWidth: Dp
        get() = ARTICLE_MAX_WIDTH
}

internal val SINGLE_PANE_MAX_WIDTH = 840.dp
internal val ARTICLE_MAX_WIDTH = 720.dp
internal val SUPPORTING_PANE_WIDTH = 360.dp
internal val NAVIGATION_RAIL_WIDTH = 96.dp

internal const val COMPACT_WIDTH_MAX_DP = 599
internal const val MEDIUM_WIDTH_MAX_DP = 839
internal const val EXPANDED_WIDTH_MAX_DP = 1199
internal const val COMPACT_HEIGHT_MAX_DP = 479
internal const val MEDIUM_HEIGHT_MAX_DP = 839

internal fun widthSizeClassOf(width: Dp): WidthSizeClass = when {
    width.value <= COMPACT_WIDTH_MAX_DP -> WidthSizeClass.Compact
    width.value <= MEDIUM_WIDTH_MAX_DP -> WidthSizeClass.Medium
    width.value <= EXPANDED_WIDTH_MAX_DP -> WidthSizeClass.Expanded
    else -> WidthSizeClass.Large
}

internal fun heightSizeClassOf(height: Dp): HeightSizeClass = when {
    height.value <= COMPACT_HEIGHT_MAX_DP -> HeightSizeClass.Compact
    height.value <= MEDIUM_HEIGHT_MAX_DP -> HeightSizeClass.Medium
    else -> HeightSizeClass.Expanded
}

/**
 * 由布局尺寸计算断点结果。纯函数，测试与 UI 共用同一条路径。
 */
internal fun appWindowSizeClassOf(width: Dp, height: Dp): AppWindowSizeClass = AppWindowSizeClass(
    width = width,
    height = height,
    widthSizeClass = widthSizeClassOf(width),
    heightSizeClass = heightSizeClassOf(height),
)

/**
 * 当前窗口断点。
 *
 * 根壳 [com.github.zly2006.zhihu.ui.ZhihuMain] 在 `BoxWithConstraints` 内用真实尺寸提供；
 * 默认值只用于脱离根壳渲染的单元测试与截图用例，表示手机形态。
 */
internal val LocalAppWindowSizeClass = staticCompositionLocalOf {
    appWindowSizeClassOf(width = 390.dp, height = 844.dp)
}

/**
 * 读取当前窗口的断点结果。
 *
 * **项目内唯一允许读窗口尺寸的地方**，其他代码一律读 [LocalAppWindowSizeClass]。
 *
 * 不用 `WindowSizeClass.minWidthDp` / `minHeightDp`：那是档位下界（Expanded 恒为 840），
 * 拿来比「宽 > 高」会在竖屏平板上判错。这里取 `LocalWindowInfo` 的真实容器尺寸，
 * 档位阈值仍按 `docs/tablet-adaptation.md` 的 600 / 840 / 1200 计算，保证只有一个真相。
 */
@Composable
internal fun currentAppWindowSizeClass(): AppWindowSizeClass {
    val containerSize = LocalWindowInfo.current.containerDpSize
    return appWindowSizeClassOf(width = containerSize.width, height = containerSize.height)
}

/** 当前窗口的铰链遮挡宽度（Q15）：折叠屏只做最小避让。 */
@OptIn(ExperimentalMaterial3AdaptiveApi::class)
@Composable
internal fun currentOccludingHingeWidth(): Dp {
    val posture = currentWindowAdaptiveInfoV2().windowPosture
    return posture.hingeList
        .filter { it.isOccluding }
        .maxOfOrNull { it.bounds.width.toInt() }
        ?.dp ?: 0.dp
}
