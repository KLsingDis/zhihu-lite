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

package com.github.zly2006.zhihu.ui.article

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.github.zly2006.zhihu.theme.AppTheme
import com.github.zly2006.zhihu.theme.AppTokens
import com.github.zly2006.zhihu.ui.components.wasSegmentHighlightRecentlyTapped
import com.github.zly2006.zhihu.ui.icons.AppIcons
import com.github.zly2006.zhihu.ui.icons.ThumbUpFill
import com.github.zly2006.zhihu.ui.primitives.Icon
import com.github.zly2006.zhihu.ui.primitives.Surface
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.roundToInt
import kotlin.time.Clock

internal data class DoubleTapFeedbackBurst(
    val id: Long,
    val position: Offset,
)

/**
 * 纯函数判定当前第二次抬起是否允许触发双击动作（便于单测与冲突保护）。
 */
internal fun shouldTriggerBodyDoubleTap(
    isChildConsumed: Boolean,
    isLongPressOrDrag: Boolean,
    nowMs: Long,
    lastSelectionCooldownUntilMs: Long,
    segmentHighlightTappedRecently: Boolean,
): Boolean {
    if (isChildConsumed || isLongPressOrDrag) return false
    if (nowMs < lastSelectionCooldownUntilMs) return false
    if (segmentHighlightTappedRecently) return false
    return true
}

/**
 * 正文区域双击检测修饰符：
 * - 挂在 `RenderMarkdown` 外层，绕开内部 `NoDoubleClickSelectionScope` 的 `0L` 超时；
 * - 子层链接/图片已消费（`isConsumed`）时不抢占；
 * - 发生长按选词后进入 500ms 冷却期，不误触双击；
 * - 命中段评划线（`Final` pass 不消费事件）后通过时间戳窗口屏蔽双击，避免弹窗与点赞齐飞。
 */
@Composable
internal fun Modifier.articleBodyDoubleTap(
    enabled: Boolean,
    onDoubleTap: (Offset) -> Unit,
): Modifier {
    if (!enabled) return this
    val currentOnDoubleTap by rememberUpdatedState(onDoubleTap)
    val density = LocalDensity.current
    val maxDoubleTapDistancePx = with(density) { 64.dp.toPx() }
    val lastFirstTapUpAtMs = remember { mutableLongStateOf(0L) }
    val lastSelectionCooldownUntilMs = remember { mutableLongStateOf(0L) }
    val lastFirstTapPos = remember { arrayOf(Offset.Zero) }

    return this.pointerInput(enabled) {
        val touchSlop = viewConfiguration.touchSlop
        val longPressTimeoutMs = viewConfiguration.longPressTimeoutMillis.coerceAtLeast(350L)
        val doubleTapWindowMs = viewConfiguration.doubleTapTimeoutMillis.coerceAtLeast(300L)
        awaitEachGesture {
            val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
            val downTimeMs = Clock.System.now().toEpochMilliseconds()
            var movedBeyondSlop = false
            var upConsumed = false
            var upOffset = down.position

            while (true) {
                // 使用 Initial pass 追踪完整按下->抬起，避免内部 SelectionContainer 在 Main pass 消费普通点击导致双击失效；
                // 链接、图片与段评划线的冲突由 Final pass 的消费标记 + markMarkdownContentInteractionTapped() 时间戳窗口统一屏蔽。
                val event = awaitPointerEvent(PointerEventPass.Initial)
                val change = event.changes.firstOrNull { it.id == down.id } ?: event.changes.firstOrNull()
                if (change == null) break
                if ((change.position - down.position).getDistance() > touchSlop) {
                    movedBeyondSlop = true
                }
                if (!change.pressed) {
                    upOffset = change.position
                    // 同一事件的 Final pass：链接、图片、按钮、清除已有选区等子层交互会消费这次抬起，
                    // 此时不能再抢着触发双击动作，否则双击链接会同时打开链接并点赞。
                    val finalEvent = awaitPointerEvent(PointerEventPass.Final)
                    upConsumed = finalEvent.changes.firstOrNull { it.id == down.id }?.isConsumed == true
                    break
                }
            }

            val upTimeMs = Clock.System.now().toEpochMilliseconds()
            val heldTooLong = (upTimeMs - downTimeMs) >= longPressTimeoutMs
            if (heldTooLong || movedBeyondSlop) {
                lastSelectionCooldownUntilMs.longValue = upTimeMs + 500L
                lastFirstTapUpAtMs.longValue = 0L
                return@awaitEachGesture
            }

            val prevTapTime = lastFirstTapUpAtMs.longValue
            val withinWindow = prevTapTime > 0L && (upTimeMs - prevTapTime) <= doubleTapWindowMs
            val withinDistance = (upOffset - lastFirstTapPos[0]).getDistance() <= maxDoubleTapDistancePx
            if (withinWindow && withinDistance) {
                lastFirstTapUpAtMs.longValue = 0L
                val ok = shouldTriggerBodyDoubleTap(
                    isChildConsumed = upConsumed,
                    isLongPressOrDrag = false,
                    nowMs = upTimeMs,
                    lastSelectionCooldownUntilMs = lastSelectionCooldownUntilMs.longValue,
                    segmentHighlightTappedRecently = wasSegmentHighlightRecentlyTapped(upTimeMs),
                )
                if (ok) {
                    currentOnDoubleTap(upOffset)
                }
            } else if (!upConsumed) {
                lastFirstTapUpAtMs.longValue = upTimeMs
                lastFirstTapPos[0] = upOffset
            }
        }
    }
}

/**
 * 双击赞同触点绽放微动效浮层（M3E Expressive `fastSpatialSpec()` 弹性缩放 + 上浮淡出）。
 */
@Composable
internal fun ArticleDoubleTapBurstOverlay(
    burst: DoubleTapFeedbackBurst?,
    onFinished: (Long) -> Unit,
    modifier: Modifier = Modifier,
) {
    if (burst == null) return
    val scale = remember(burst.id) { Animatable(0.4f) }
    val alpha = remember(burst.id) { Animatable(1f) }
    val offsetY = remember(burst.id) { Animatable(0f) }
    val density = LocalDensity.current
    val halfBadgePx = with(density) { 28.dp.toPx() }
    val floatDistancePx = with(density) { -22.dp.toPx() }
    val spatialSpec = AppTokens.fastSpatialSpec<Float>()

    LaunchedEffect(burst.id) {
        val jobScale = launch { scale.animateTo(1f, spatialSpec) }
        val jobMove = launch { offsetY.animateTo(floatDistancePx, tween(450)) }
        delay(220)
        alpha.animateTo(0f, tween(230))
        jobScale.join()
        jobMove.join()
        onFinished(burst.id)
    }

    Box(modifier = modifier.fillMaxSize()) {
        Surface(
            modifier = Modifier
                .offset {
                    IntOffset(
                        x = (burst.position.x - halfBadgePx).roundToInt(),
                        y = (burst.position.y - halfBadgePx + offsetY.value).roundToInt(),
                    )
                }.size(56.dp)
                .graphicsLayer {
                    scaleX = scale.value
                    scaleY = scale.value
                    this.alpha = alpha.value
                },
            shape = CircleShape,
            color = AppTheme.colors.primaryContainer,
            contentColor = AppTheme.colors.onPrimaryContainer,
            tonalElevation = 4.dp,
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = AppIcons.ThumbUpFill,
                    contentDescription = null,
                    modifier = Modifier.size(28.dp),
                )
            }
        }
    }
}
