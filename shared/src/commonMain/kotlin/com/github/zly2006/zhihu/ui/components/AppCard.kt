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

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.github.zly2006.zhihu.theme.AppTokens
import com.github.zly2006.zhihu.ui.primitives.Surface

/**
 * 卡片色彩规格（E14-c 自建，plan §六 T2）。读 M3 colorScheme 属 token 管道
 * （L1 白名单口径，E14-f 收口）。
 */
@Immutable
data class AppCardColors(
    val containerColor: Color,
    val contentColor: Color,
    val disabledContainerColor: Color,
    val disabledContentColor: Color,
)

object AppCardDefaults {
    @Composable
    fun cardColors(
        containerColor: Color = MaterialTheme.colorScheme.surfaceContainerLow,
        contentColor: Color = MaterialTheme.colorScheme.onSurface,
        disabledContainerColor: Color = MaterialTheme.colorScheme.surfaceContainerLow,
        disabledContentColor: Color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.38f),
    ): AppCardColors = AppCardColors(containerColor, contentColor, disabledContainerColor, disabledContentColor)
}

/**
 * 「这也」卡片：primitives Surface + Column。默认形走 [AppTokens.shapes] 的 extraLarge
 * 档（20dp，E14 卡片语言）。页面内层级一律底色差，[shadowElevation] 默认 0，
 * 只有真浮起（悬浮于内容之上）才允许传非零值（design.md §二）。
 */
@Composable
fun AppCard(
    modifier: Modifier = Modifier,
    shape: Shape = AppTokens.shapes.extraLarge,
    colors: AppCardColors = AppCardDefaults.cardColors(),
    border: BorderStroke? = null,
    shadowElevation: Dp = 0.dp,
    content: @Composable ColumnScope.() -> Unit,
) {
    Surface(
        modifier = modifier,
        shape = shape,
        color = colors.containerColor,
        contentColor = colors.contentColor,
        border = border,
        shadowElevation = shadowElevation,
    ) {
        Column(content = content)
    }
}

/** [AppCard] 的可点击重载：整卡可点，反馈走 InkIndication。 */
@Composable
fun AppCard(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    shape: Shape = AppTokens.shapes.extraLarge,
    colors: AppCardColors = AppCardDefaults.cardColors(),
    border: BorderStroke? = null,
    shadowElevation: Dp = 0.dp,
    interactionSource: MutableInteractionSource? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    Surface(
        onClick = onClick,
        modifier = modifier,
        enabled = enabled,
        shape = shape,
        color = if (enabled) colors.containerColor else colors.disabledContainerColor,
        contentColor = if (enabled) colors.contentColor else colors.disabledContentColor,
        border = border,
        shadowElevation = shadowElevation,
        interactionSource = interactionSource,
    ) {
        Column(content = content)
    }
}
