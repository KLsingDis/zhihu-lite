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

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.material3.pulltorefresh.PullToRefreshState
import androidx.compose.material3.pulltorefresh.rememberPullToRefreshState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.github.zly2006.zhihu.theme.AppTheme
import com.github.zly2006.zhihu.theme.AppTokens
import com.github.zly2006.zhihu.theme.LocalReduceMotion
import com.github.zly2006.zhihu.viewmodel.PaginationEnvironment
import com.github.zly2006.zhihu.viewmodel.feed.BaseFeedViewModel
import com.github.zly2006.zhihu.viewmodel.rememberPaginationEnvironment
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.launch

val LocalPullToRefreshViewModel = compositionLocalOf<BaseFeedViewModel?> {
    null
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FeedPullToRefresh(
    viewModel: BaseFeedViewModel,
    padding: PaddingValues = PaddingValues(0.dp),
    content: @Composable BoxScope.() -> Unit,
) {
    FeedPullToRefresh(
        viewModel = viewModel,
        environment = rememberPaginationEnvironment(viewModel.allowGuestAccess),
        padding = padding,
        content = content,
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FeedPullToRefresh(
    viewModel: BaseFeedViewModel,
    environment: PaginationEnvironment,
    padding: PaddingValues = PaddingValues(0.dp),
    content: @Composable BoxScope.() -> Unit,
) {
    val scope = rememberCoroutineScope()
    val isRefreshing = viewModel.isPullToRefresh && viewModel.isLoading
    AppPullToRefresh(
        isRefreshing = isRefreshing,
        onRefresh = {
            scope.launch {
                viewModel.pullToRefresh(environment)
            }
        },
        modifier = Modifier.fillMaxSize(),
        topPadding = padding.calculateTopPadding(),
    ) {
        CompositionLocalProvider(LocalPullToRefreshViewModel provides viewModel) {
            content()
        }
    }
}

/**
 * 「这也」下拉刷新容器：统一亮暗外观与阈值触觉，替代业务层直连 M3 `PullToRefreshBox`。
 *
 * 指示器固定用 [InkPullIndicator]（蓝墨弧），[isRefreshing] 驱动旋转；下拉力学仍走 M3
 * `PullToRefreshState`，只把「越过阈值」这一事件的触觉接线收进来，各处行为一致。
 * [topPadding] 用于给顶栏留位，等价于把指示器下移顶栏高度。
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AppPullToRefresh(
    isRefreshing: Boolean,
    onRefresh: () -> Unit,
    modifier: Modifier = Modifier,
    topPadding: Dp = 0.dp,
    content: @Composable BoxScope.() -> Unit,
) {
    val state = rememberPullToRefreshState()
    val haptic = LocalHapticFeedback.current
    // 下拉距离越过阈值的上沿发一次「到位」触觉；回穿阈值不发，避免拉动过程连续振动。
    LaunchedEffect(state) {
        snapshotFlow { state.distanceFraction >= 1f }
            .distinctUntilChanged()
            .collect { reached ->
                if (reached) haptic.performHapticFeedback(HapticFeedbackType.GestureThresholdActivate)
            }
    }
    PullToRefreshBox(
        isRefreshing = isRefreshing,
        onRefresh = onRefresh,
        state = state,
        indicator = {
            InkPullIndicator(
                state = state,
                isRefreshing = isRefreshing,
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(top = topPadding),
            )
        },
        modifier = modifier,
        content = content,
    )
}

/** 下拉刷新指示器直径与线宽（E14-d2 自绘，plan §六 T5）。 */
private val InkPullIndicatorSize: Dp = 32.dp
private val InkPullStrokeWidth: Dp = 3.dp

/** 与 M3 PullToRefreshDefaults.PositionalThreshold 同值：位移力学沿用同一阈值。 */
private val InkPullPositionalThreshold: Dp = 80.dp

/**
 * 「这也」下拉刷新指示器：蓝墨弧，无圆片、无阴影、无 layer clip。
 *
 * 位移力学复刻 M3 IndicatorBox：modifier 序 `size → drawWithContent → layout` 是关键——
 * layout 把内容上移 `distanceFraction × 阈值 − 自身高`，drawWithContent 在外层坐标
 * `clipRect(top = 0)` 裁掉顶边以上部分，得到「从顶部探出」的跟手效果。
 *
 * 跟手 sweep 无条件保留（直接操纵反馈）；刷新态旋转在减少动效时自愿退化为静态弧，
 * 与 [AppCircularProgressIndicator] 先例一致（design.md「减少动效」边界：显式 tween
 * 本不在集中退化范围，这里自愿退化求语言一致）。
 */
@Composable
internal fun InkPullIndicator(
    state: PullToRefreshState,
    isRefreshing: Boolean,
    modifier: Modifier = Modifier,
) {
    val arcColor = AppTheme.colors.primary
    val rotation: Float
    if (isRefreshing && !LocalReduceMotion.current) {
        val transition = rememberInfiniteTransition(label = "inkPullIndicator")
        val spin by transition.animateFloat(
            initialValue = -90f,
            targetValue = 270f,
            animationSpec = infiniteRepeatable(
                tween(AppTokens.motion.ambient, easing = LinearEasing),
            ),
            label = "inkPullRotation",
        )
        rotation = spin
    } else {
        rotation = 0f
    }
    Box(
        modifier = modifier
            .size(InkPullIndicatorSize)
            .drawWithContent {
                clipRect(
                    top = 0f,
                    left = -Float.MAX_VALUE,
                    right = Float.MAX_VALUE,
                    bottom = Float.MAX_VALUE,
                ) {
                    this@drawWithContent.drawContent()
                }
            }.layout { measurable, constraints ->
                val placeable = measurable.measure(constraints)
                layout(placeable.width, placeable.height) {
                    placeable.placeWithLayer(0, 0) {
                        translationY =
                            state.distanceFraction * InkPullPositionalThreshold.roundToPx() - size.height
                    }
                }
            },
    ) {
        Canvas(Modifier.fillMaxSize()) {
            if (isRefreshing) {
                drawRefreshArc(arcColor, -90f + rotation, 270f)
            } else {
                drawRefreshArc(arcColor, -90f, state.distanceFraction.coerceAtMost(1f) * 360f)
            }
        }
    }
}

private fun DrawScope.drawRefreshArc(
    color: Color,
    startAngle: Float,
    sweepAngle: Float,
) {
    val strokePx = InkPullStrokeWidth.toPx()
    val diameter = size.minDimension - strokePx
    val topLeft = Offset((size.width - diameter) / 2f, (size.height - diameter) / 2f)
    drawArc(
        color = color,
        startAngle = startAngle,
        sweepAngle = sweepAngle,
        useCenter = false,
        topLeft = topLeft,
        size = Size(diameter, diameter),
        style = Stroke(width = strokePx, cap = StrokeCap.Round),
    )
}
