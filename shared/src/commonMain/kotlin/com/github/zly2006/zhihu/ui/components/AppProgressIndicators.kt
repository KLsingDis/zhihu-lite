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
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.github.zly2006.zhihu.theme.AppTokens
import com.github.zly2006.zhihu.theme.LocalReduceMotion

/** 圆形指示器默认直径与线宽。 */
private val CircularDefaultSize: Dp = 40.dp
private val CircularStrokeWidth: Dp = 4.dp

/** 线性指示器轨道高度。 */
private val LinearTrackHeight: Dp = 4.dp

/**
 * 「这也」圆形进度（E14-c 自绘，plan §六 T1）：整圆轨道 + 270° 弧匀速旋转。
 * 减少动效时退化为静态弧（design.md「减少动效」承诺）。
 * 调用方 Modifier.size 优先于默认直径。
 */
@Composable
fun AppCircularProgressIndicator(
    modifier: Modifier = Modifier,
    color: Color = MaterialTheme.colorScheme.primary,
    strokeWidth: Dp = CircularStrokeWidth,
    trackColor: Color = MaterialTheme.colorScheme.secondaryContainer,
    strokeCap: StrokeCap = StrokeCap.Round,
) {
    val startAngle: Float
    if (LocalReduceMotion.current) {
        startAngle = -90f
    } else {
        val transition = rememberInfiniteTransition(label = "circularProgress")
        val rotation by transition.animateFloat(
            initialValue = -90f,
            targetValue = 270f,
            animationSpec = infiniteRepeatable(
                // 环境档 ×2 = 1800ms 一圈：比 M3 默认更慢，安静语言不抢注意力。
                tween(AppTokens.motion.ambient * 2, easing = LinearEasing),
            ),
            label = "circularProgressRotation",
        )
        startAngle = rotation
    }
    Canvas(modifier.size(CircularDefaultSize)) {
        val strokePx = strokeWidth.toPx()
        val diameter = size.minDimension - strokePx
        val topLeft = Offset((size.width - diameter) / 2f, (size.height - diameter) / 2f)
        val arcSize = Size(diameter, diameter)
        val style = Stroke(width = strokePx, cap = strokeCap)
        drawArc(trackColor, 0f, 360f, false, topLeft, arcSize, style = style)
        drawArc(color, startAngle, 270f, false, topLeft, arcSize, style = style)
    }
}

/**
 * 「这也」线性进度（E14-c 自绘）：4dp 胶囊轨道。
 * [progress] 非空为确定态（值变化走 fastSpatial spring）；空为不确定态，
 * 40% 宽亮带匀速滑过，减少动效时静止。
 */
@Composable
fun AppLinearProgressIndicator(
    modifier: Modifier = Modifier,
    progress: (() -> Float)? = null,
    color: Color = MaterialTheme.colorScheme.primary,
    trackColor: Color = MaterialTheme.colorScheme.secondaryContainer,
) {
    if (progress != null) {
        val fraction by animateFloatAsState(
            targetValue = progress().coerceIn(0f, 1f),
            animationSpec = AppTokens.fastSpatialSpec(),
            label = "linearProgress",
        )
        Box(
            modifier
                .fillMaxWidth()
                .height(LinearTrackHeight)
                .clip(AppTokens.pill)
                .background(trackColor),
        ) {
            Box(Modifier.fillMaxWidth(fraction).fillMaxHeight().background(color))
        }
    } else {
        val position: Float
        if (LocalReduceMotion.current) {
            position = 0.3f
        } else {
            val transition = rememberInfiniteTransition(label = "linearProgress")
            val slide by transition.animateFloat(
                initialValue = -0.4f,
                targetValue = 1f,
                animationSpec = infiniteRepeatable(
                    // 环境档 ×2 = 1800ms 一趟，与圆形指示器同节奏。
                    tween(AppTokens.motion.ambient * 2, easing = LinearEasing),
                ),
                label = "linearProgressSlide",
            )
            position = slide
        }
        BoxWithConstraints(
            modifier
                .fillMaxWidth()
                .height(LinearTrackHeight)
                .clip(AppTokens.pill)
                .background(trackColor),
        ) {
            Box(
                Modifier
                    .offset(x = maxWidth * position)
                    .width(maxWidth * 0.4f)
                    .fillMaxHeight()
                    .background(color),
            )
        }
    }
}
