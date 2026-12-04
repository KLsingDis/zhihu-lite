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

package com.github.zly2006.zhihu.theme

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.foundation.IndicationNodeFactory
import androidx.compose.foundation.interaction.FocusInteraction
import androidx.compose.foundation.interaction.HoverInteraction
import androidx.compose.foundation.interaction.InteractionSource
import androidx.compose.foundation.interaction.PressInteraction
import androidx.compose.material3.LocalContentColor
import androidx.compose.runtime.Stable
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawscope.ContentDrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.node.CompositionLocalConsumerModifierNode
import androidx.compose.ui.node.DelegatableNode
import androidx.compose.ui.node.DrawModifierNode
import androidx.compose.ui.node.currentValueOf
import androidx.compose.ui.node.invalidateDraw
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch

private const val PRESS_ALPHA = 0.10f
private const val HOVER_ALPHA = 0.06f

/**
 * 组件形状传给焦点环：primitives.Surface 会 provide 自己的 shape，
 * 焦点环沿圆角走而不是画直角框。未 provide 的裸 clickable 默认直角。
 */
val LocalInkShape = staticCompositionLocalOf<Shape> { RectangleShape }

/**
 * 「这也」语言的按压反馈：纸面受压，墨色加深。取代 Material 涟漪。
 *
 * - 按下 = 墨色（LocalContentColor）tint [PRESS_ALPHA]，无扩散动画；
 * - hover = 浅 tint [HOVER_ALPHA]（桌面），按下时让位给按压层；
 * - 键盘焦点 = 2dp 品牌蓝描边环（桌面无障碍），内缩半个描边宽避免被外层 clip 切掉。
 *
 * 主题根（Theme.kt）在 MaterialExpressiveTheme 的 content 内注入 LocalIndication，
 * 所有 foundation clickable 默认生效；显式传 ripple() 的 M3 组件迁移期混排属 transient。
 *
 * [focusColor] 在组合期捕获（material3 的 LocalColorScheme 是 internal，Node 的 draw 里
 * 读不到）；primary 变化时主题根 remember 重建本工厂，equals 差异触发节点重建。
 *
 * 实现走 IndicationNodeFactory + Modifier.Node（旧 IndicationInstance API 已废弃且
 * warnings-as-errors）。性能口径：draw 内零堆分配——Color/Offset/Size 是 value class，
 * Stroke 按描边宽缓存；alpha 动画值经 snapshotFlow 触发 invalidateDraw，不做无谓重绘。
 * tint 尊重外层 clip——组件应先 clip(shape) 再 clickable。
 * 减少动效（LocalReduceMotion）时 alpha 过渡退化为 snap。
 */
@Stable
class InkIndication(
    private val focusColor: Color,
) : IndicationNodeFactory {
    override fun create(interactionSource: InteractionSource): DelegatableNode = InkNode(interactionSource, focusColor)

    override fun equals(other: Any?): Boolean = other is InkIndication && other.focusColor == focusColor

    override fun hashCode(): Int = focusColor.hashCode()

    private class InkNode(
        private val interactionSource: InteractionSource,
        private val focusColor: Color,
    ) : Modifier.Node(),
        DrawModifierNode,
        CompositionLocalConsumerModifierNode {
        private val alpha = Animatable(0f)
        private var pressed = false
        private var hovered = false
        private var focused = false

        // draw 里经 currentValueOf 捕获，供交互协程选动画 spec（协程内不能读 CompositionLocal）。
        private var reduceMotion = false
        private var focusStrokeWidthPx = -1f
        private var focusStroke: Stroke? = null
        private var ringPath: Path? = null
        private var ringPathSize = Size.Unspecified
        private var ringPathShape: Shape? = null
        private var ringPathDensity = -1f

        override fun onAttach() {
            coroutineScope.launch {
                interactionSource.interactions.collect { interaction ->
                    when (interaction) {
                        is PressInteraction.Press -> {
                            pressed = true
                            animateInk()
                        }
                        is PressInteraction.Release, is PressInteraction.Cancel -> {
                            pressed = false
                            animateInk()
                        }
                        is HoverInteraction.Enter -> {
                            hovered = true
                            animateInk()
                        }
                        is HoverInteraction.Exit -> {
                            hovered = false
                            animateInk()
                        }
                        is FocusInteraction.Focus -> {
                            focused = true
                            invalidateDraw()
                        }
                        is FocusInteraction.Unfocus -> {
                            focused = false
                            invalidateDraw()
                        }
                    }
                }
            }
            coroutineScope.launch {
                snapshotFlow { alpha.value }.collect { invalidateDraw() }
            }
        }

        private fun animateInk() {
            val target =
                when {
                    pressed -> PRESS_ALPHA
                    hovered -> HOVER_ALPHA
                    else -> 0f
                }
            // 每次事件独立 launch：Animatable.animateTo 自动取消上一段动画，事件不被动画时长阻塞。
            coroutineScope.launch {
                alpha.animateTo(target, if (reduceMotion) snap() else tween(AppTokens.motion.instant))
            }
        }

        override fun ContentDrawScope.draw() {
            drawContent()
            val ink = currentValueOf(LocalContentColor)
            reduceMotion = currentValueOf(LocalReduceMotion)
            val value = alpha.value
            if (value > 0f) {
                drawRect(color = ink.copy(alpha = value))
            }
            if (focused) {
                val widthPx = 2.dp.toPx()
                val stroke = focusStroke(widthPx)
                val inset = widthPx / 2f
                val inner = Size(size.width - widthPx, size.height - widthPx)
                val path = ringPath(inner, currentValueOf(LocalInkShape), inset)
                drawPath(path, focusColor, style = stroke)
            }
        }

        /** 焦点环路径按 (尺寸, 形状, density) 缓存：draw 内零堆分配，只有几何变化才重建。 */
        private fun ContentDrawScope.ringPath(inner: Size, shape: Shape, inset: Float): Path {
            val cached = ringPath
            if (cached != null && ringPathSize == inner && ringPathShape === shape && ringPathDensity == density) {
                return cached
            }
            val path = Path()
            when (val outline = shape.createOutline(inner, layoutDirection, this)) {
                is Outline.Rectangle -> path.addRect(outline.rect)
                is Outline.Rounded -> path.addRoundRect(outline.roundRect)
                is Outline.Generic -> path.addPath(outline.path)
            }
            path.translate(Offset(inset, inset))
            ringPath = path
            ringPathSize = inner
            ringPathShape = shape
            ringPathDensity = density
            return path
        }

        private fun focusStroke(widthPx: Float): Stroke {
            val cached = focusStroke
            if (cached != null && focusStrokeWidthPx == widthPx) return cached
            return Stroke(widthPx).also {
                focusStroke = it
                focusStrokeWidthPx = widthPx
            }
        }
    }
}
