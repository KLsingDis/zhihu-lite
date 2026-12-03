/*
 * 知乎轻阅 - 基于 Zhihu++ 的二次开发版本。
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

import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.github.zly2006.zhihu.theme.LocalUiBackdrop
import com.github.zly2006.zhihu.theme.LocalUiStyle
import com.github.zly2006.zhihu.theme.NoOpUiBackdrop
import com.github.zly2006.zhihu.theme.UiStyle
import com.github.zly2006.zhihu.theme.liquidGlassSemanticTokens

/**
 * 时间线类页面的统一标题栏：52dp 标题行 + 可选右侧动作组。
 *
 * 三套风格共用同一套信息结构，只由风格决定材质：Material3 用 surface 底，
 * Miuix 走 `chromeSurface` 模糊，Liquid Glass 把动作组收进一块浮空玻璃胶囊。
 *
 * @param topInset 状态栏高度。调用方通常传 `innerPadding.calculateTopPadding()`，
 * 避免标题栏和系统状态栏重叠。
 */
@Composable
fun FeedTopBar(
    title: String,
    modifier: Modifier = Modifier,
    topInset: Dp = 0.dp,
    actions: (@Composable RowScope.() -> Unit)? = null,
) {
    val uiStyle = LocalUiStyle.current
    val backdrop = LocalUiBackdrop.current
    val glassTokens = liquidGlassSemanticTokens()
    val surfaceModifier = if (uiStyle == UiStyle.Miuix) {
        backdrop.chromeSurface(floating = false)
    } else {
        Modifier
    }
    Surface(
        modifier = modifier.then(surfaceModifier),
        color = when {
            uiStyle == UiStyle.Miuix && backdrop.isActive -> Color.Transparent
            uiStyle == UiStyle.LiquidGlass -> Color.Transparent
            else -> MaterialTheme.colorScheme.surface
        },
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = topInset)
                .height(52.dp)
                .padding(horizontal = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = title,
                color = MaterialTheme.colorScheme.onSurface,
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
            if (actions != null) {
                // Liquid Glass 用一整块浮空玻璃胶囊承托动作组，避免每个图标各铺一层折射。
                val actionsModifier = if (uiStyle == UiStyle.LiquidGlass && backdrop.isActive) {
                    backdrop.chromeSurface(
                        shape = RoundedCornerShape(glassTokens.floatingCornerRadius),
                        tint = glassTokens.chromeTint,
                        floating = true,
                    )
                } else {
                    Modifier
                }
                Row(
                    modifier = actionsModifier,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    CompositionLocalProvider(LocalUiBackdrop provides NoOpUiBackdrop) {
                        actions()
                    }
                }
            }
        }
    }
}
