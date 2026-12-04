/*
 * 这也 - 基于 Zhihu++ 的二次开发版本。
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

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawOutline
import androidx.compose.ui.unit.dp
import com.github.zly2006.zhihu.theme.AppFeedMetrics
import com.github.zly2006.zhihu.theme.AppTokens
import com.github.zly2006.zhihu.ui.primitives.HorizontalDivider

/** 骨架呼吸的谷值透明度。 */
private const val SKELETON_ALPHA_MIN = 0.06f

/** 骨架呼吸的峰值透明度。 */
private const val SKELETON_ALPHA_MAX = 0.12f

/**
 * 全局共用的一条呼吸时钟。列表级骨架屏只创建一次动画，所有占位块读同一个 [State]，
 * 避免每个占位块各自启动一条无限动画。
 */
@Composable
fun rememberSkeletonAlpha(): State<Float> {
    val transition = rememberInfiniteTransition(label = "appSkeleton")
    return transition.animateFloat(
        initialValue = SKELETON_ALPHA_MIN,
        targetValue = SKELETON_ALPHA_MAX,
        animationSpec = infiniteRepeatable(
            tween(durationMillis = AppTokens.motion.ambient),
            RepeatMode.Reverse,
        ),
        label = "appSkeletonAlpha",
    )
}

/**
 * 单个占位块。透明度只在绘制阶段读取，动画帧不会触发重组。
 *
 * @param alpha 传入 [rememberSkeletonAlpha] 的返回值，让同一列表里的占位块共用一条时钟。
 */
@Composable
fun AppSkeleton(
    modifier: Modifier = Modifier,
    shape: Shape = AppTokens.shapes.extraSmall,
    alpha: State<Float> = rememberSkeletonAlpha(),
) {
    val color = MaterialTheme.colorScheme.onSurface
    Spacer(
        modifier = modifier.drawBehind {
            drawOutline(
                outline = shape.createOutline(size, layoutDirection, this),
                color = color.copy(alpha = alpha.value),
            )
        },
    )
}

/**
 * 信息流首屏骨架。行结构与 [FeedCard] 的杂志式单列一致：眉题 → 标题两行 →
 * 摘要三行 → 底部署名行；分割线全宽，替换成真实内容时不会横向错位。
 *
 * @param showAvatar 热榜等无头像的列表传 false，署名行不渲染头像占位。
 */
@Composable
fun FeedSkeletonList(
    modifier: Modifier = Modifier,
    itemCount: Int = 5,
    showAvatar: Boolean = true,
) {
    val alpha = rememberSkeletonAlpha()
    val metrics = AppTokens.feed
    Column(modifier = modifier.fillMaxWidth()) {
        repeat(itemCount) { index ->
            FeedSkeletonRow(
                alpha = alpha,
                metrics = metrics,
                showAvatar = showAvatar,
            )
            if (index != itemCount - 1) {
                HorizontalDivider(thickness = metrics.hairline)
            }
        }
    }
}

@Composable
private fun FeedSkeletonRow(
    alpha: State<Float>,
    metrics: AppFeedMetrics,
    showAvatar: Boolean,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = metrics.rowPaddingH, vertical = metrics.rowPaddingV),
    ) {
        // 眉题
        AppSkeleton(
            modifier = Modifier
                .height(12.dp)
                .fillMaxWidth(0.36f),
            alpha = alpha,
        )
        Spacer(Modifier.height(metrics.eyebrowGap))
        // 标题 hero 两行；行间的 4dp 是骨架自定的行高间隙，真实卡由 Text lineHeight 承担。
        AppSkeleton(
            modifier = Modifier
                .height(20.dp)
                .fillMaxWidth(0.94f),
            alpha = alpha,
        )
        Spacer(Modifier.height(4.dp))
        AppSkeleton(
            modifier = Modifier
                .height(20.dp)
                .fillMaxWidth(0.62f),
            alpha = alpha,
        )
        Spacer(Modifier.height(metrics.titleGap))
        // 摘要三行，行间 6dp 同上。
        AppSkeleton(
            modifier = Modifier
                .height(12.dp)
                .fillMaxWidth(),
            alpha = alpha,
        )
        Spacer(Modifier.height(6.dp))
        AppSkeleton(
            modifier = Modifier
                .height(12.dp)
                .fillMaxWidth(0.86f),
            alpha = alpha,
        )
        Spacer(Modifier.height(6.dp))
        AppSkeleton(
            modifier = Modifier
                .height(12.dp)
                .fillMaxWidth(0.5f),
            alpha = alpha,
        )
        Spacer(Modifier.height(metrics.metaGapTop))
        // 底部署名行：头像 + 作者名块 + 次要信息块。
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (showAvatar) {
                AppSkeleton(
                    modifier = Modifier.size(metrics.avatarSize),
                    shape = CircleShape,
                    alpha = alpha,
                )
                Spacer(Modifier.width(metrics.avatarGap))
            }
            AppSkeleton(
                modifier = Modifier
                    .width(72.dp)
                    .height(12.dp),
                alpha = alpha,
            )
            Spacer(Modifier.width(metrics.metaGap))
            AppSkeleton(
                modifier = Modifier
                    .weight(1f)
                    .height(12.dp),
                alpha = alpha,
            )
        }
    }
}
