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

import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.ProvideTextStyle
import androidx.compose.material3.contentColorFor
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.github.zly2006.zhihu.theme.AppTheme
import com.github.zly2006.zhihu.theme.AppTokens
import com.github.zly2006.zhihu.ui.primitives.Surface

/**
 * 按钮色彩规格（E14-c 自建，plan §六 T2）。四态矩阵的色槽：
 * 默认 / 按压（InkIndication 墨色 tint，不走色槽）/ 禁用 / 选中（toggle 系）。
 * 读 M3 colorScheme 属 token 管道（L1 白名单口径，E14-f 收口）。
 */
@Immutable
data class AppButtonColors(
    val containerColor: Color,
    val contentColor: Color,
    val disabledContainerColor: Color,
    val disabledContentColor: Color,
)

/** 图标按钮色彩规格：透明底 + 内容色，禁用降透明度。 */
@Immutable
data class AppIconButtonColors(
    val containerColor: Color,
    val contentColor: Color,
    val disabledContainerColor: Color,
    val disabledContentColor: Color,
)

/** 图标 toggle 按钮色彩规格：选中态换底换字色（收藏 / 随机模式等）。 */
@Immutable
data class AppIconToggleButtonColors(
    val containerColor: Color,
    val contentColor: Color,
    val disabledContainerColor: Color,
    val disabledContentColor: Color,
    val checkedContainerColor: Color,
    val checkedContentColor: Color,
)

object AppButtonDefaults {
    /** 按钮最小高度：40dp 触控承诺（design.md §十一）。调用方做方形按钮时引用。 */
    val MinHeight: Dp = 40.dp

    /** 主按钮内容垫：水平 24dp、垂直 10dp，配 40dp 最小高度。 */
    val ContentPadding: PaddingValues = PaddingValues(horizontal = 24.dp, vertical = 10.dp)

    /** 文字按钮内容垫：比主按钮收窄，避免纯文字行过胖。 */
    val TextButtonContentPadding: PaddingValues = PaddingValues(horizontal = 12.dp, vertical = 8.dp)

    @Composable
    fun buttonColors(
        containerColor: Color = AppTheme.colors.primary,
        contentColor: Color = AppTheme.colors.onPrimary,
        disabledContainerColor: Color = AppTheme.colors.onSurface.copy(alpha = 0.12f),
        disabledContentColor: Color = AppTheme.colors.onSurface.copy(alpha = 0.38f),
    ): AppButtonColors = AppButtonColors(containerColor, contentColor, disabledContainerColor, disabledContentColor)

    @Composable
    fun filledTonalButtonColors(
        containerColor: Color = AppTheme.colors.secondaryContainer,
        contentColor: Color = AppTheme.colors.onSecondaryContainer,
        disabledContainerColor: Color = AppTheme.colors.onSurface.copy(alpha = 0.12f),
        disabledContentColor: Color = AppTheme.colors.onSurface.copy(alpha = 0.38f),
    ): AppButtonColors = AppButtonColors(containerColor, contentColor, disabledContainerColor, disabledContentColor)

    @Composable
    fun outlinedButtonColors(
        containerColor: Color = Color.Transparent,
        contentColor: Color = AppTheme.colors.primary,
        disabledContainerColor: Color = Color.Transparent,
        disabledContentColor: Color = AppTheme.colors.onSurface.copy(alpha = 0.38f),
    ): AppButtonColors = AppButtonColors(containerColor, contentColor, disabledContainerColor, disabledContentColor)

    @Composable
    fun textButtonColors(
        containerColor: Color = Color.Transparent,
        contentColor: Color = AppTheme.colors.primary,
        disabledContainerColor: Color = Color.Transparent,
        disabledContentColor: Color = AppTheme.colors.onSurface.copy(alpha = 0.38f),
    ): AppButtonColors = AppButtonColors(containerColor, contentColor, disabledContainerColor, disabledContentColor)

    /** 描边按钮的发丝边：启用 outline、禁用降透明度。 */
    @Composable
    fun outlinedButtonBorder(enabled: Boolean): BorderStroke = BorderStroke(
        1.dp,
        if (enabled) AppTheme.colors.outline else AppTheme.colors.onSurface.copy(alpha = 0.12f),
    )
}

object AppIconButtonDefaults {
    @Composable
    fun iconButtonColors(
        containerColor: Color = Color.Transparent,
        contentColor: Color = LocalContentColor.current,
        disabledContainerColor: Color = Color.Transparent,
        disabledContentColor: Color = AppTheme.colors.onSurface.copy(alpha = 0.38f),
    ): AppIconButtonColors = AppIconButtonColors(containerColor, contentColor, disabledContainerColor, disabledContentColor)

    @Composable
    fun filledTonalIconButtonColors(
        containerColor: Color = AppTheme.colors.secondaryContainer,
        contentColor: Color = AppTheme.colors.onSecondaryContainer,
        disabledContainerColor: Color = AppTheme.colors.onSurface.copy(alpha = 0.12f),
        disabledContentColor: Color = AppTheme.colors.onSurface.copy(alpha = 0.38f),
    ): AppIconButtonColors = AppIconButtonColors(containerColor, contentColor, disabledContainerColor, disabledContentColor)

    @Composable
    fun iconToggleButtonColors(
        containerColor: Color = Color.Transparent,
        contentColor: Color = LocalContentColor.current,
        disabledContainerColor: Color = Color.Transparent,
        disabledContentColor: Color = AppTheme.colors.onSurface.copy(alpha = 0.38f),
        checkedContainerColor: Color = AppTheme.colors.secondaryContainer,
        checkedContentColor: Color = AppTheme.colors.onSecondaryContainer,
    ): AppIconToggleButtonColors = AppIconToggleButtonColors(
        containerColor,
        contentColor,
        disabledContainerColor,
        disabledContentColor,
        checkedContainerColor,
        checkedContentColor,
    )
}

/** 图标按钮最小触控面：40dp，可大于视觉尺寸。 */
private val IconButtonMinSize: Dp = 40.dp

// 图标按钮/FAB 用固定 size 而非 defaultMinSize+fillMaxSize：后者在有界父容器
// （fillMaxSize Box / Column）里会被撑满整宽，M3 原语义是固定 40/56dp，
// 调用方显式 Modifier.size 经约束 coerce 仍然生效。

// P2 裁决：只有主按钮（AppButton / FAB / 扩展 FAB）按压发轻 tick（haptics-research #10）。
// tonal / outlined / text 与图标按钮不发，次要动作密集振动会吵。
@Composable
private fun PrimaryPressTick(source: MutableInteractionSource) {
    val haptic = LocalHapticFeedback.current
    val pressed by source.collectIsPressedAsState()
    LaunchedEffect(pressed) {
        if (pressed) haptic.performHapticFeedback(HapticFeedbackType.VirtualKey)
    }
}

@Composable
private fun ButtonSurface(
    onClick: () -> Unit,
    enabled: Boolean,
    shape: Shape,
    colors: AppButtonColors,
    border: BorderStroke?,
    contentPadding: PaddingValues,
    interactionSource: MutableInteractionSource?,
    modifier: Modifier = Modifier,
    content: @Composable RowScope.() -> Unit,
) {
    Surface(
        onClick = onClick,
        modifier = modifier.defaultMinSize(minHeight = AppButtonDefaults.MinHeight),
        enabled = enabled,
        shape = shape,
        color = if (enabled) colors.containerColor else colors.disabledContainerColor,
        contentColor = if (enabled) colors.contentColor else colors.disabledContentColor,
        border = border,
        interactionSource = interactionSource,
        propagateMinConstraints = true,
    ) {
        ProvideTextStyle(AppTheme.type.labelLarge.copy(textAlign = TextAlign.Center)) {
            Row(
                modifier = Modifier.padding(contentPadding),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                content = content,
            )
        }
    }
}

@Composable
fun AppButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    shape: Shape = AppTokens.pill,
    colors: AppButtonColors = AppButtonDefaults.buttonColors(),
    border: BorderStroke? = null,
    contentPadding: PaddingValues = AppButtonDefaults.ContentPadding,
    interactionSource: MutableInteractionSource? = null,
    content: @Composable RowScope.() -> Unit,
) {
    // 外部没传 source 时自建再下传：primitives Surface 对 null 也是自建，行为等价。
    val source = interactionSource ?: remember { MutableInteractionSource() }
    PrimaryPressTick(source)
    ButtonSurface(onClick, enabled, shape, colors, border, contentPadding, source, modifier, content)
}

@Composable
fun AppFilledTonalButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    shape: Shape = AppTokens.pill,
    colors: AppButtonColors = AppButtonDefaults.filledTonalButtonColors(),
    border: BorderStroke? = null,
    contentPadding: PaddingValues = AppButtonDefaults.ContentPadding,
    interactionSource: MutableInteractionSource? = null,
    content: @Composable RowScope.() -> Unit,
) {
    ButtonSurface(onClick, enabled, shape, colors, border, contentPadding, interactionSource, modifier, content)
}

@Composable
fun AppOutlinedButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    shape: Shape = AppTokens.pill,
    colors: AppButtonColors = AppButtonDefaults.outlinedButtonColors(),
    border: BorderStroke? = AppButtonDefaults.outlinedButtonBorder(enabled),
    contentPadding: PaddingValues = AppButtonDefaults.ContentPadding,
    interactionSource: MutableInteractionSource? = null,
    content: @Composable RowScope.() -> Unit,
) {
    ButtonSurface(onClick, enabled, shape, colors, border, contentPadding, interactionSource, modifier, content)
}

@Composable
fun AppTextButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    shape: Shape = AppTokens.pill,
    colors: AppButtonColors = AppButtonDefaults.textButtonColors(),
    border: BorderStroke? = null,
    contentPadding: PaddingValues = AppButtonDefaults.TextButtonContentPadding,
    interactionSource: MutableInteractionSource? = null,
    content: @Composable RowScope.() -> Unit,
) {
    ButtonSurface(onClick, enabled, shape, colors, border, contentPadding, interactionSource, modifier, content)
}

enum class AppIconButtonStyle { Inline, Floating }

val LocalAppIconButtonStyle = staticCompositionLocalOf { AppIconButtonStyle.Inline }

@Composable
fun AppIconButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    colors: AppIconButtonColors = AppIconButtonDefaults.iconButtonColors(),
    interactionSource: MutableInteractionSource? = null,
    style: AppIconButtonStyle? = null,
    content: @Composable () -> Unit,
) {
    Surface(
        onClick = onClick,
        modifier = modifier.size(IconButtonMinSize),
        enabled = enabled,
        shape = AppTokens.pill,
        color = if (enabled) colors.containerColor else colors.disabledContainerColor,
        contentColor = if (enabled) colors.contentColor else colors.disabledContentColor,
        interactionSource = interactionSource,
    ) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            content()
        }
    }
}

@Composable
fun AppFilledTonalIconButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    shape: Shape = AppTokens.pill,
    colors: AppIconButtonColors = AppIconButtonDefaults.filledTonalIconButtonColors(),
    interactionSource: MutableInteractionSource? = null,
    content: @Composable () -> Unit,
) {
    Surface(
        onClick = onClick,
        modifier = modifier.size(IconButtonMinSize),
        enabled = enabled,
        shape = shape,
        color = if (enabled) colors.containerColor else colors.disabledContainerColor,
        contentColor = if (enabled) colors.contentColor else colors.disabledContentColor,
        interactionSource = interactionSource,
    ) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            content()
        }
    }
}

@Composable
fun AppFloatingActionButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    shape: Shape = AppTokens.shapes.large,
    containerColor: Color = AppTheme.colors.primaryContainer,
    contentColor: Color = contentColorFor(containerColor),
    shadowElevation: Dp = 6.dp,
    interactionSource: MutableInteractionSource? = null,
    content: @Composable () -> Unit,
) {
    val source = interactionSource ?: remember { MutableInteractionSource() }
    PrimaryPressTick(source)
    // FAB 是真浮起（悬浮于内容之上），阴影保留；页面内层级一律底色差（design.md §二）。
    Surface(
        onClick = onClick,
        modifier = modifier.size(56.dp),
        enabled = enabled,
        shape = shape,
        color = containerColor,
        contentColor = contentColor,
        shadowElevation = shadowElevation,
        interactionSource = source,
    ) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            content()
        }
    }
}

@Composable
fun AppExtendedFloatingActionButton(
    text: @Composable () -> Unit,
    icon: @Composable () -> Unit,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    expanded: Boolean = true,
    shape: Shape = AppTokens.shapes.large,
    containerColor: Color = AppTheme.colors.primaryContainer,
    contentColor: Color = contentColorFor(containerColor),
    shadowElevation: Dp = 6.dp,
    interactionSource: MutableInteractionSource? = null,
) {
    val source = interactionSource ?: remember { MutableInteractionSource() }
    PrimaryPressTick(source)
    Surface(
        onClick = onClick,
        modifier = modifier.defaultMinSize(minHeight = 56.dp),
        shape = shape,
        color = containerColor,
        contentColor = contentColor,
        shadowElevation = shadowElevation,
        interactionSource = source,
        // 最小高度由 Surface 的 defaultMinSize 提供，必须传给内容 Row，否则内容按自身高度
        // 顶对齐在 56dp 胶囊里（写回答/写想法页右侧的预览、图片、草稿按钮）。
        propagateMinConstraints = true,
    ) {
        ProvideTextStyle(AppTheme.type.labelLarge.copy(textAlign = TextAlign.Center)) {
            // animateContentSize 必须挂内容 Row：挂 Surface modifier 会把内层 shadow 的绘制裁进
            // 动画边界，6dp 浮起阴影整体消失且尺寸收敛后也不恢复（E14-c shadowProbe 隔离实证：
            // 裸 Surface 四边阴影完整，+animateContentSize 零阴影）。外层尺寸随 Row 动画逐帧包裹。
            Row(
                modifier = Modifier
                    .animateContentSize(AppTokens.fastSpatialSpec())
                    .padding(horizontal = 16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterHorizontally),
            ) {
                icon()
                if (expanded) {
                    text()
                }
            }
        }
    }
}

@Composable
fun AppIconToggleButton(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    colors: AppIconToggleButtonColors = AppIconButtonDefaults.iconToggleButtonColors(),
    content: @Composable () -> Unit,
) {
    val source = remember { MutableInteractionSource() }
    val container = when {
        !enabled -> colors.disabledContainerColor
        checked -> colors.checkedContainerColor
        else -> colors.containerColor
    }
    val contentColor = when {
        !enabled -> colors.disabledContentColor
        checked -> colors.checkedContentColor
        else -> colors.contentColor
    }
    Surface(
        // clip 必须在 toggleable 外层：toggleable 挂调用方 modifier，位于 Surface 内部
        // clip 之外，不先 clip 则按压墨色 drawRect 溢出圆形按钮成直角方块
        // （E14-c 矩阵取证：对角 49.5px 处 IconToggle 有墨色、IconButton 无）。
        modifier = modifier
            .size(IconButtonMinSize)
            .clip(AppTokens.pill)
            .toggleable(
                value = checked,
                interactionSource = source,
                indication = LocalIndication.current,
                enabled = enabled,
                role = Role.Checkbox,
                onValueChange = onCheckedChange,
            ),
        shape = AppTokens.pill,
        color = container,
        contentColor = contentColor,
    ) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            content()
        }
    }
}
