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

package com.github.zly2006.zhihu.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FiniteAnimationSpec
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.wrapContentSize
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ProvideTextStyle
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.FirstBaseline
import androidx.compose.ui.layout.IntrinsicMeasurable
import androidx.compose.ui.layout.IntrinsicMeasureScope
import androidx.compose.ui.layout.LastBaseline
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.LayoutIdParentData
import androidx.compose.ui.layout.Measurable
import androidx.compose.ui.layout.MeasurePolicy
import androidx.compose.ui.layout.MeasureResult
import androidx.compose.ui.layout.MeasureScope
import androidx.compose.ui.layout.Placeable
import androidx.compose.ui.layout.SubcomposeLayout
import androidx.compose.ui.layout.layoutId
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.github.zly2006.zhihu.theme.AppTokens
import com.github.zly2006.zhihu.ui.primitives.HorizontalDivider
import com.github.zly2006.zhihu.ui.primitives.Surface
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import kotlin.math.max
import kotlin.math.roundToInt

/**
 * 「这也」tab（E14-b 自建，plan §四.3）。机械与 M3 Tab 同源：
 * 通用重载无内建 padding / 最小高度，内容自带（PeopleScreen 的 Text padding 16dp 即属此类）；
 * text/icon 重载走 [TabBaselineLayout]，纯文本 48dp、icon+text 72dp，文本水平垫 16dp。
 * 按压反馈走主题根注入的 InkIndication；颜色过渡复刻 M3 TabTransition（选中 effects / 未选中 fastEffects）。
 */
@Composable
fun AppTab(
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    text: @Composable (() -> Unit)? = null,
    icon: @Composable (() -> Unit)? = null,
    selectedContentColor: Color = LocalContentColor.current,
    unselectedContentColor: Color = selectedContentColor,
    interactionSource: MutableInteractionSource? = null,
) {
    val styledText: @Composable (() -> Unit)? = text?.let {
        @Composable {
            ProvideTextStyle(
                MaterialTheme.typography.titleSmall.copy(textAlign = TextAlign.Center),
                content = text,
            )
        }
    }
    AppTab(
        modifier = modifier,
        selected = selected,
        onClick = onClick,
        enabled = enabled,
        selectedContentColor = selectedContentColor,
        unselectedContentColor = unselectedContentColor,
        interactionSource = interactionSource,
    ) {
        TabBaselineLayout(icon = icon, text = styledText)
    }
}

/** 通用 tab 重载：内容排布完全交给调用方，与 M3 通用 Tab 一致（无垫、无最小高度）。 */
@Composable
fun AppTab(
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    selectedContentColor: Color = LocalContentColor.current,
    unselectedContentColor: Color = selectedContentColor,
    interactionSource: MutableInteractionSource? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    TabTransition(selectedContentColor, unselectedContentColor, selected) {
        Column(
            modifier =
                modifier
                    .selectable(
                        selected = selected,
                        onClick = onClick,
                        enabled = enabled,
                        role = Role.Tab,
                        interactionSource = interactionSource,
                    ).fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
            content = content,
        )
    }
}

/**
 * tab 内容色过渡：选中淡入走 effectsSpec，取消选中淡出走 fastEffectsSpec，
 * 与 M3 TabTransition 的方向语义一致。PrimaryTabRow 供 contentColor=primary，
 * 两态默认同色（M3 原语义），颜色参数留给需要双态色的调用方。
 */
@Composable
private fun TabTransition(
    activeColor: Color,
    inactiveColor: Color,
    selected: Boolean,
    content: @Composable () -> Unit,
) {
    val color by animateColorAsState(
        targetValue = if (selected) activeColor else inactiveColor,
        animationSpec = if (selected) AppTokens.effectsSpec() else AppTokens.fastEffectsSpec(),
        label = "tabContentColor",
    )
    CompositionLocalProvider(LocalContentColor provides color, content = content)
}

/**
 * 固定等宽 tab 行（E14-b 自建）。指示器统一眉线：20×3dp primary 圆角条，
 * 叠在行底部 divider 之上、选中 tab 中心下方。[selectionPosition] 非空时指示器
 * 分数插值跟手（snap，供 pager 联动），否则走 fastSpatialSpec 弹性移动。
 * 等宽分配用 W*(i+1)/n − W*i/n 精确切分，避免整除余数在行尾留缝。
 */
@Composable
fun AppPrimaryTabRow(
    selectedTabIndex: Int,
    modifier: Modifier = Modifier,
    selectionPosition: Float? = null,
    containerColor: Color = MaterialTheme.colorScheme.surface,
    contentColor: Color = MaterialTheme.colorScheme.primary,
    tabs: @Composable () -> Unit,
) {
    val indicatorPosition = animateFloatAsState(
        targetValue = selectionPosition ?: selectedTabIndex.toFloat(),
        animationSpec = if (selectionPosition != null) snap() else AppTokens.fastSpatialSpec(),
        label = "tabIndicatorPosition",
    )
    Surface(
        modifier = modifier.selectableGroup(),
        color = containerColor,
        contentColor = contentColor,
    ) {
        SubcomposeLayout(Modifier.fillMaxWidth()) { constraints ->
            val tabRowWidth = constraints.maxWidth
            val tabMeasurables = subcompose(TabRowSlot.Tabs, tabs)
            val tabCount = tabMeasurables.size
            val tabLefts = IntArray(tabCount) { tabRowWidth * it / tabCount }
            val tabWidths = IntArray(tabCount) { tabRowWidth * (it + 1) / tabCount - tabLefts[it] }
            val tabRowHeight =
                tabMeasurables
                    .mapIndexed { index, measurable -> measurable.maxIntrinsicHeight(tabWidths[index]) }
                    .maxOrNull() ?: 0
            val tabPlaceables =
                tabMeasurables.mapIndexed { index, measurable ->
                    measurable.measure(Constraints.fixed(tabWidths[index], tabRowHeight))
                }
            val dividerPlaceables =
                subcompose(TabRowSlot.Divider) { HorizontalDivider() }.map {
                    it.measure(constraints.copy(minHeight = 0))
                }
            val indicatorPlaceables = subcompose(TabRowSlot.Indicator) { TabIndicator() }.map { it.measure(Constraints()) }
            layout(tabRowWidth, tabRowHeight) {
                tabPlaceables.forEachIndexed { index, placeable ->
                    placeable.placeRelative(tabLefts[index], 0)
                }
                dividerPlaceables.forEach { it.placeRelative(0, tabRowHeight - it.height) }
                if (tabCount > 0) {
                    // 分数位置线性插值出中心 x：tab i 的中心 = W*(2i+1)/(2n)。
                    val centerX = tabRowWidth * (2f * indicatorPosition.value + 1f) / (2f * tabCount)
                    indicatorPlaceables.forEach {
                        it.placeRelative((centerX - it.width / 2f).roundToInt(), tabRowHeight - it.height)
                    }
                }
            }
        }
    }
}

/**
 * 可滚动 tab 行（E14-b 自建）。tab 按内容宽、最小 90dp，两端留 52dp；
 * divider 固定在视口底部不随内容滚动（与 M3 ScrollableTabRow 一致）。
 * 选中 tab 变化或首次布局时自动滚动把它尽量居中（复刻 ScrollableTabData 的跟踪语义，
 * 用户手动滚动不会被打断）。指示器与固定行同源眉线。
 */
@Composable
fun AppPrimaryScrollableTabRow(
    selectedTabIndex: Int,
    modifier: Modifier = Modifier,
    containerColor: Color = MaterialTheme.colorScheme.surface,
    contentColor: Color = MaterialTheme.colorScheme.primary,
    edgePadding: Dp = ScrollableTabRowEdgePadding,
    tabs: @Composable () -> Unit,
) {
    val scrollState = rememberScrollState()
    val coroutineScope = rememberCoroutineScope()
    val scrollAnimationSpec = AppTokens.fastSpatialSpec<Float>()
    val autoScroll =
        remember(scrollState, coroutineScope) {
            TabRowAutoScroll(scrollState, coroutineScope, scrollAnimationSpec)
        }
    val indicatorPosition = animateFloatAsState(
        targetValue = selectedTabIndex.toFloat(),
        animationSpec = AppTokens.fastSpatialSpec(),
        label = "tabIndicatorPosition",
    )
    Surface(
        modifier = modifier,
        color = containerColor,
        contentColor = contentColor,
    ) {
        Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.BottomStart) {
            HorizontalDivider()
            SubcomposeLayout(
                Modifier
                    .fillMaxWidth()
                    .wrapContentSize(align = Alignment.CenterStart)
                    .horizontalScroll(scrollState)
                    .selectableGroup()
                    .clipToBounds(),
            ) { constraints ->
                val minTabWidthPx = ScrollableTabRowMinTabWidth.roundToPx()
                val paddingPx = edgePadding.roundToPx()
                val tabMeasurables = subcompose(TabRowSlot.Tabs, tabs)
                val layoutHeight = tabMeasurables.maxOfOrNull { it.maxIntrinsicHeight(Constraints.Infinity) } ?: 0
                val tabPlaceables =
                    tabMeasurables.map {
                        it.measure(
                            constraints.copy(
                                minWidth = minTabWidthPx,
                                minHeight = layoutHeight,
                                maxHeight = layoutHeight,
                            ),
                        )
                    }
                val layoutWidth = paddingPx * 2 + tabPlaceables.sumOf { it.width }
                val indicatorPlaceables =
                    subcompose(TabRowSlot.Indicator) { TabIndicator() }.map { it.measure(Constraints()) }
                layout(layoutWidth, layoutHeight) {
                    val tabLefts = IntArray(tabPlaceables.size)
                    val tabWidths = IntArray(tabPlaceables.size)
                    var left = paddingPx
                    tabPlaceables.forEachIndexed { index, placeable ->
                        placeable.placeRelative(left, 0)
                        tabLefts[index] = left
                        tabWidths[index] = placeable.width
                        left += placeable.width
                    }
                    if (tabPlaceables.isNotEmpty()) {
                        val position = indicatorPosition.value.coerceIn(0f, (tabPlaceables.size - 1).toFloat())
                        val lower = position.toInt()
                        val upper = (lower + 1).coerceAtMost(tabPlaceables.size - 1)
                        val lowerCenter = tabLefts[lower] + tabWidths[lower] / 2f
                        val upperCenter = tabLefts[upper] + tabWidths[upper] / 2f
                        val centerX = lowerCenter + (upperCenter - lowerCenter) * (position - lower)
                        indicatorPlaceables.forEach {
                            it.placeRelative((centerX - it.width / 2f).roundToInt(), layoutHeight - it.height)
                        }
                        autoScroll.onLaidOut(tabLefts, tabWidths, layoutWidth, selectedTabIndex)
                    }
                }
            }
        }
    }
}

/** 眉线指示器（plan §四.3）：与底栏选中眉线同源的 primary 圆角条，叠在 divider 之上。 */
@Composable
private fun TabIndicator() {
    Box(
        Modifier
            .size(width = TabIndicatorWidth, height = TabIndicatorHeight)
            .clip(RoundedCornerShape(TabIndicatorHeight / 2))
            .background(MaterialTheme.colorScheme.primary),
    )
}

/**
 * 选中 tab 自动居中（复刻 M3 ScrollableTabData）：只在 selectedTab 变化或首次布局时
 * 触发 animateScrollTo，目标 = tabLeft − (视口宽/2 − tab宽/2)，夹在可滚动范围内。
 * 普通字段而非快照状态：布局期写入不触发重组。
 */
private class TabRowAutoScroll(
    private val scrollState: ScrollState,
    private val coroutineScope: CoroutineScope,
    private val animationSpec: FiniteAnimationSpec<Float>,
) {
    private var selectedTab: Int? = null

    fun onLaidOut(
        tabLefts: IntArray,
        tabWidths: IntArray,
        totalWidth: Int,
        selectedTabIndex: Int,
    ) {
        if (selectedTab == selectedTabIndex) return
        selectedTab = selectedTabIndex
        if (selectedTabIndex !in tabLefts.indices) return
        val visibleWidth = totalWidth - scrollState.maxValue
        val centeredOffset = tabLefts[selectedTabIndex] - (visibleWidth / 2 - tabWidths[selectedTabIndex] / 2)
        val availableSpace = (totalWidth - visibleWidth).coerceAtLeast(0)
        val target = centeredOffset.coerceIn(0, availableSpace)
        if (scrollState.value != target) {
            coroutineScope.launch { scrollState.animateScrollTo(target, animationSpec) }
        }
    }
}

private enum class TabRowSlot { Tabs, Divider, Indicator }

/** 眉线指示器尺寸：宽 20dp、高 3dp（plan §四.3，与底栏眉线同语言）。 */
private val TabIndicatorWidth: Dp = 20.dp
private val TabIndicatorHeight: Dp = 3.dp

/** 可滚动行 tab 最小宽与两端留白，与 M3 ScrollableTabRow 默认一致。 */
private val ScrollableTabRowMinTabWidth: Dp = 90.dp
private val ScrollableTabRowEdgePadding: Dp = 52.dp

/** text/icon tab 的规格高度：纯文本 48dp，icon+text 72dp（M3 PrimaryNavigationTab 同源）。 */
private val SmallTabHeight: Dp = 48.dp
private val LargeTabHeight: Dp = 72.dp
private val HorizontalTextPadding: Dp = 16.dp

/** icon 底到文本首基线的距离（M3 用 sp，随字体缩放）。 */
private val IconDistanceFromBaseline = 20.sp
private val SingleLineTextBaselineWithIcon: Dp = 14.dp
private val DoubleLineTextBaselineWithIcon: Dp = 6.dp

/**
 * text/icon 的基线排布（移植 M3 TabBaselineLayout）：宽 = max(text+2×16dp, icon)，
 * 高 = max(规格高度, icon高 + text高 + 20sp)。纯文本/纯 icon 垂直居中；
 * icon+text 按基线定位：文本末基线距行底 = 基线偏移 + 指示器高。
 */
@Composable
private fun TabBaselineLayout(
    text: @Composable (() -> Unit)?,
    icon: @Composable (() -> Unit)?,
) {
    Layout(
        content = {
            if (text != null) {
                Box(Modifier.layoutId("text").padding(horizontal = HorizontalTextPadding)) {
                    text()
                }
            }
            if (icon != null) {
                Box(Modifier.layoutId("icon")) { icon() }
            }
        },
        measurePolicy = TabBaselineLayoutMeasurePolicy,
    )
}

private object TabBaselineLayoutMeasurePolicy : MeasurePolicy {
    override fun MeasureScope.measure(
        measurables: List<Measurable>,
        constraints: Constraints,
    ): MeasureResult {
        val textPlaceable =
            measurables.firstOrNull { it.layoutId == "text" }?.measure(constraints.copy(minHeight = 0))
        val iconPlaceable = measurables.firstOrNull { it.layoutId == "icon" }?.measure(constraints)
        val tabWidth = max(textPlaceable?.width ?: 0, iconPlaceable?.width ?: 0)
        val specHeight =
            (if (textPlaceable != null && iconPlaceable != null) LargeTabHeight else SmallTabHeight).roundToPx()
        val tabHeight =
            max(
                specHeight,
                (iconPlaceable?.height ?: 0) + (textPlaceable?.height ?: 0) + IconDistanceFromBaseline.roundToPx(),
            )
        val firstBaseline = textPlaceable?.get(FirstBaseline)
        val lastBaseline = textPlaceable?.get(LastBaseline)
        return layout(tabWidth, tabHeight) {
            when {
                textPlaceable != null && iconPlaceable != null ->
                    placeTextAndIcon(
                        density = this@measure,
                        textPlaceable = textPlaceable,
                        iconPlaceable = iconPlaceable,
                        tabWidth = tabWidth,
                        tabHeight = tabHeight,
                        firstBaseline = firstBaseline!!,
                        lastBaseline = lastBaseline!!,
                    )

                textPlaceable != null -> placeTextOrIcon(textPlaceable, tabHeight)
                iconPlaceable != null -> placeTextOrIcon(iconPlaceable, tabHeight)
            }
        }
    }

    override fun IntrinsicMeasureScope.minIntrinsicWidth(
        measurables: List<IntrinsicMeasurable>,
        height: Int,
    ): Int =
        max(
            measurables.firstOrNull { it.tabLayoutId == "text" }?.minIntrinsicWidth(height) ?: 0,
            measurables.firstOrNull { it.tabLayoutId == "icon" }?.minIntrinsicWidth(height) ?: 0,
        )

    override fun IntrinsicMeasureScope.maxIntrinsicWidth(
        measurables: List<IntrinsicMeasurable>,
        height: Int,
    ): Int =
        max(
            measurables.firstOrNull { it.tabLayoutId == "text" }?.maxIntrinsicWidth(height) ?: 0,
            measurables.firstOrNull { it.tabLayoutId == "icon" }?.maxIntrinsicWidth(height) ?: 0,
        )

    override fun IntrinsicMeasureScope.minIntrinsicHeight(
        measurables: List<IntrinsicMeasurable>,
        width: Int,
    ): Int {
        val textMeasurable = measurables.firstOrNull { it.tabLayoutId == "text" }
        val iconMeasurable = measurables.firstOrNull { it.tabLayoutId == "icon" }
        val specHeight =
            (if (textMeasurable != null && iconMeasurable != null) LargeTabHeight else SmallTabHeight).roundToPx()
        return max(
            specHeight,
            (iconMeasurable?.minIntrinsicHeight(width) ?: 0) +
                (textMeasurable?.minIntrinsicHeight(width) ?: 0) +
                IconDistanceFromBaseline.roundToPx(),
        )
    }

    override fun IntrinsicMeasureScope.maxIntrinsicHeight(
        measurables: List<IntrinsicMeasurable>,
        width: Int,
    ): Int {
        val textMeasurable = measurables.firstOrNull { it.tabLayoutId == "text" }
        val iconMeasurable = measurables.firstOrNull { it.tabLayoutId == "icon" }
        val specHeight =
            (if (textMeasurable != null && iconMeasurable != null) LargeTabHeight else SmallTabHeight).roundToPx()
        return max(
            specHeight,
            (iconMeasurable?.maxIntrinsicHeight(width) ?: 0) +
                (textMeasurable?.maxIntrinsicHeight(width) ?: 0) +
                IconDistanceFromBaseline.roundToPx(),
        )
    }
}

/** 纯文本或纯 icon：在 tab 高度内垂直居中。 */
private fun Placeable.PlacementScope.placeTextOrIcon(
    textOrIconPlaceable: Placeable,
    tabHeight: Int,
) {
    textOrIconPlaceable.placeRelative(0, (tabHeight - textOrIconPlaceable.height) / 2)
}

/** icon+text：文本按末基线距底定位，icon 悬在文本首基线上方 20sp。 */
private fun Placeable.PlacementScope.placeTextAndIcon(
    density: Density,
    textPlaceable: Placeable,
    iconPlaceable: Placeable,
    tabWidth: Int,
    tabHeight: Int,
    firstBaseline: Int,
    lastBaseline: Int,
) {
    val baselineOffset =
        if (firstBaseline == lastBaseline) SingleLineTextBaselineWithIcon else DoubleLineTextBaselineWithIcon
    val textOffset =
        with(density) {
            baselineOffset.roundToPx() + TabIndicatorHeight.roundToPx()
        }
    val iconOffset =
        with(density) {
            iconPlaceable.height + IconDistanceFromBaseline.roundToPx() - firstBaseline
        }
    val textPlaceableY = tabHeight - lastBaseline - textOffset
    textPlaceable.placeRelative((tabWidth - textPlaceable.width) / 2, textPlaceableY)
    iconPlaceable.placeRelative((tabWidth - iconPlaceable.width) / 2, textPlaceableY - iconOffset)
}

/** IntrinsicMeasurable 没有 layoutId 扩展（compose 只给 Measurable 提供），经 parentData 取标签。 */
private val IntrinsicMeasurable.tabLayoutId: Any?
    get() = (parentData as? LayoutIdParentData)?.layoutId
