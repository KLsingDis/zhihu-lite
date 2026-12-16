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

package com.github.zly2006.zhihu.ui.primitives

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.contentColorFor
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.github.zly2006.zhihu.theme.AppTheme
import com.github.zly2006.zhihu.theme.LocalInkContainer
import com.github.zly2006.zhihu.theme.LocalInkShape

/**
 * 「这也」语言基元：纸面。foundation Box 实现，与 M3 Surface 同名同签名，
 * 业务侧迁移只换 import。读 M3 的 colorScheme / contentColorFor 属 L1 白名单。
 *
 * 纸面分层靠显式底色（surfaceContainer* 档位），不靠 tonal elevation 叠色：
 * 色板 surfaceTint = surface，tonal 叠加恒等，[tonalElevation] 仅为签名兼容保留，
 * 不产生视觉效果。阴影只用于真实浮起（弹层），页面内层级一律底色差。
 *
 * [LocalInkShape] 把本面形状传给 InkIndication：焦点环沿圆角走，按压墨色被 clip 裁进圆角。
 */
@Composable
fun Surface(
    modifier: Modifier = Modifier,
    shape: Shape = RectangleShape,
    color: Color = AppTheme.colors.surface,
    contentColor: Color = contentColorFor(color),
    border: BorderStroke? = null,
    shadowElevation: Dp = 0.dp,
    tonalElevation: Dp = 0.dp,
    propagateMinConstraints: Boolean = false,
    content: @Composable () -> Unit,
) {
    CompositionLocalProvider(
        LocalContentColor provides contentColor,
        LocalInkShape provides shape,
        LocalInkContainer provides color,
    ) {
        Box(
            modifier = modifier.surfaceBase(shape, color, border, shadowElevation),
            propagateMinConstraints = propagateMinConstraints,
        ) {
            content()
        }
    }
}

/** [Surface] 的可点击重载：整面可点，反馈走主题根注入的 InkIndication。 */
@Composable
fun Surface(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    shape: Shape = RectangleShape,
    color: Color = AppTheme.colors.surface,
    contentColor: Color = contentColorFor(color),
    border: BorderStroke? = null,
    shadowElevation: Dp = 0.dp,
    tonalElevation: Dp = 0.dp,
    interactionSource: MutableInteractionSource? = null,
    propagateMinConstraints: Boolean = false,
    content: @Composable () -> Unit,
) {
    val source = interactionSource ?: remember { MutableInteractionSource() }
    CompositionLocalProvider(
        LocalContentColor provides contentColor,
        LocalInkShape provides shape,
        LocalInkContainer provides color,
    ) {
        // clip 必须在 clickable 外层：墨色 tint 与焦点环才被裁进圆角；
        // shadow 在 clip 外，浮起阴影不被切。
        Box(
            modifier
                .surfaceBase(shape, color, border, shadowElevation)
                .clickable(
                    interactionSource = source,
                    indication = LocalIndication.current,
                    enabled = enabled,
                    onClick = onClick,
                ),
            propagateMinConstraints = propagateMinConstraints,
        ) {
            content()
        }
    }
}

private fun Modifier.surfaceBase(
    shape: Shape,
    color: Color,
    border: BorderStroke?,
    shadowElevation: Dp,
): Modifier = this
    .shadow(shadowElevation, shape)
    .clip(shape)
    .background(color)
    .then(if (border != null) Modifier.border(border, shape) else Modifier)
