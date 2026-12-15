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

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.github.zly2006.zhihu.platform.rememberSettingsStore
import com.github.zly2006.zhihu.theme.AppTokens
import com.github.zly2006.zhihu.ui.icons.AppIcons
import com.github.zly2006.zhihu.ui.icons.Refresh
import com.github.zly2006.zhihu.ui.primitives.Icon
import kotlin.math.roundToInt

internal data class FloatingButtonBounds(
    val minX: Float,
    val maxX: Float,
    val minY: Float,
    val maxY: Float,
    val centerX: Float,
)

internal fun computeFloatingButtonBounds(
    containerWidth: Float,
    containerHeight: Float,
    buttonSize: Float,
    edgeMargin: Float,
    topMargin: Float,
    bottomAvoidance: Float,
    startMargin: Float = edgeMargin,
): FloatingButtonBounds {
    val minX = startMargin
    val maxX = (containerWidth - buttonSize - edgeMargin).coerceAtLeast(minX)
    val minY = topMargin
    val maxY = (containerHeight - bottomAvoidance - buttonSize - edgeMargin).coerceAtLeast(minY)
    return FloatingButtonBounds(
        minX = minX,
        maxX = maxX,
        minY = minY,
        maxY = maxY,
        centerX = (minX + maxX + buttonSize) / 2f,
    )
}

internal fun resolveFloatingButtonX(
    savedX: Float,
    bounds: FloatingButtonBounds,
    initiallyOnLeft: Boolean,
): Float = if (savedX.isFinite()) {
    savedX.coerceIn(bounds.minX, bounds.maxX)
} else if (initiallyOnLeft) {
    bounds.minX
} else {
    bounds.maxX
}

internal fun resolveFloatingButtonY(
    savedY: Float,
    bounds: FloatingButtonBounds,
): Float = if (savedY.isFinite()) {
    savedY.coerceIn(bounds.minY, bounds.maxY)
} else {
    bounds.maxY
}

internal fun snapFloatingButtonX(
    currentX: Float,
    bounds: FloatingButtonBounds,
): Float = if (currentX < bounds.centerX) bounds.minX else bounds.maxX

/**
 * 可拖动并自动贴边的功能球。
 *
 * E14-b 起列表页刷新球已删（刷新走下拉与双击底栏），本组件只承载保留的功能入口
 * （文章刷新、收藏夹随机浏览、朗读、开发者调试复制等）。调试复制同时要求调试包与开发者选项，
 * 默认界面不会出现悬浮球。位置按 [preferenceName] 分别保存到 `-x`、`-y` 两个 preference key，
 * 拖动结束后会限制在屏幕内并贴近左右边缘，避免遮挡内容或被系统栏吞掉。需要多个可拖动按钮时必须使用不同的 [preferenceName]，
 * 并可用 [initiallyOnLeft] 把新按钮放到另一侧；用户已保存的位置仍始终优先。
 *
 * 未保存过位置时默认贴在右下角（距屏幕边缘 [edgeMargin]、位于 [bottomAvoidance] 之上），
 * 不再使用固定 250dp 的魔法高度压住正文。顶部至少让开状态栏和 [edgeMargin]。
 */
@Composable
fun DraggableRefreshButton(
    modifier: Modifier = Modifier,
    preferenceName: String = "fabRefresh",
    bottomAvoidance: Dp = 0.dp,
    startAvoidance: Dp = 0.dp,
    edgeMargin: Dp = 16.dp,
    initiallyOnLeft: Boolean = false,
    interactive: Boolean = true,
    onClick: () -> Unit,
    content: @Composable () -> Unit = {
        Icon(AppIcons.Refresh, contentDescription = "刷新")
    },
) {
    val density = LocalDensity.current
    val screenSize = LocalWindowInfo.current.containerSize
    val settings = rememberSettingsStore()
    val statusBarTopPadding = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val navBarBottomPadding = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    val effectiveBottomAvoidance = maxOf(bottomAvoidance, navBarBottomPadding)

    var offsetX by remember(preferenceName, initiallyOnLeft) {
        mutableFloatStateOf(settings.getFloat("$preferenceName-x", Float.NaN))
    }
    var offsetY by remember(preferenceName) {
        mutableFloatStateOf(settings.getFloat("$preferenceName-y", Float.NaN))
    }
    var pressing by remember { mutableStateOf(false) }

    val bounds = with(density) {
        computeFloatingButtonBounds(
            containerWidth = screenSize.width.toFloat(),
            containerHeight = screenSize.height.toFloat(),
            buttonSize = 56.dp.toPx(),
            edgeMargin = edgeMargin.toPx(),
            topMargin = statusBarTopPadding.toPx() + edgeMargin.toPx(),
            bottomAvoidance = effectiveBottomAvoidance.toPx(),
            startMargin = startAvoidance.toPx() + edgeMargin.toPx(),
        )
    }
    val currentBounds by rememberUpdatedState(bounds)
    val resolvedX = resolveFloatingButtonX(offsetX, bounds, initiallyOnLeft)
    val resolvedY = resolveFloatingButtonY(offsetY, bounds)

    val animatedOffsetX by animateFloatAsState(
        targetValue = resolvedX,
        animationSpec = if (pressing) snap() else tween(AppTokens.motion.slow),
        label = "offsetX",
    )
    val animatedOffsetY by animateFloatAsState(
        targetValue = resolvedY,
        animationSpec = if (pressing) snap() else tween(AppTokens.motion.slow),
        label = "offsetY",
    )
    val displayedOffsetX = if (pressing) resolvedX else animatedOffsetX
    val displayedOffsetY = if (pressing) resolvedY else animatedOffsetY
    val hapticFeedback = LocalHapticFeedback.current

    val dragModifier = if (interactive) {
        Modifier.pointerInput(preferenceName, initiallyOnLeft) {
            detectDragGestures(
                onDragStart = {
                    val current = currentBounds
                    offsetX = resolveFloatingButtonX(offsetX, current, initiallyOnLeft)
                    offsetY = resolveFloatingButtonY(offsetY, current)
                    pressing = true
                    hapticFeedback.performHapticFeedback(HapticFeedbackType.LongPress)
                },
                onDragEnd = {
                    pressing = false
                    val current = currentBounds
                    offsetX = snapFloatingButtonX(resolveFloatingButtonX(offsetX, current, initiallyOnLeft), current)
                    offsetY = resolveFloatingButtonY(offsetY, current)
                    settings.putFloat("$preferenceName-x", offsetX)
                    settings.putFloat("$preferenceName-y", offsetY)
                },
                onDrag = { change, dragAmount ->
                    change.consume()
                    if (pressing) {
                        val current = currentBounds
                        offsetX = (resolveFloatingButtonX(offsetX, current, initiallyOnLeft) + dragAmount.x)
                            .coerceIn(current.minX, current.maxX)
                        offsetY = (resolveFloatingButtonY(offsetY, current) + dragAmount.y)
                            .coerceIn(current.minY, current.maxY)
                    }
                },
            )
        }
    } else {
        Modifier
    }

    AppFloatingActionButton(
        onClick = onClick,
        enabled = interactive,
        shape = CircleShape,
        modifier = modifier
            .offset { IntOffset(displayedOffsetX.roundToInt(), displayedOffsetY.roundToInt()) }
            .then(dragModifier),
        content = content,
    )
}
