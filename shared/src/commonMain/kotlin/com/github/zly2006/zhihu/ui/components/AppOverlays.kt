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

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuAnchorType
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuBoxScope
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ProvideTextStyle
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.paneTitle
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.window.PopupProperties
import com.github.zly2006.zhihu.theme.AppTokens
import com.github.zly2006.zhihu.ui.icons.AppIcons
import com.github.zly2006.zhihu.ui.icons.KeyboardArrowDown
import com.github.zly2006.zhihu.ui.primitives.Icon
import com.github.zly2006.zhihu.ui.primitives.Surface

/**
 * 「这也」对话框（E14-d2 自建，plan §六 T4）：foundation Dialog + primitives Surface。
 *
 * 宽度力学复刻 M3 BasicAlertDialog：外层 Box `sizeIn(280, 560)` + `propagateMinConstraints`，
 * 让纸面至少撑到 280dp、至多 560dp。进场微缩放 0.9→1（spatial）叠淡入（effects）；
 * Dialog 离组合即消失，与 M3 一样不做自定义退场。
 *
 * [tonalElevation] 仅为签名兼容保留：色板 surfaceTint = surface，tonal 叠加恒等，
 * 浮起一律走 4dp 真实阴影（primitives Surface 分层口径）。
 */
@Composable
fun AppAlertDialog(
    onDismissRequest: () -> Unit,
    confirmButton: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    dismissButton: @Composable (() -> Unit)? = null,
    icon: @Composable (() -> Unit)? = null,
    title: @Composable (() -> Unit)? = null,
    text: @Composable (() -> Unit)? = null,
    shape: Shape = AppTokens.shapes.extraLarge,
    containerColor: Color = MaterialTheme.colorScheme.surfaceContainerHigh,
    iconContentColor: Color = MaterialTheme.colorScheme.primary,
    titleContentColor: Color = MaterialTheme.colorScheme.onSurface,
    textContentColor: Color = MaterialTheme.colorScheme.onSurfaceVariant,
    tonalElevation: Dp = 0.dp,
    properties: DialogProperties = DialogProperties(),
) {
    Dialog(
        onDismissRequest = onDismissRequest,
        properties = properties,
    ) {
        var entered by remember { mutableStateOf(false) }
        LaunchedEffect(Unit) { entered = true }
        val scale by animateFloatAsState(
            targetValue = if (entered) 1f else 0.9f,
            animationSpec = AppTokens.spatialSpec(),
            label = "alertDialogScale",
        )
        val alpha by animateFloatAsState(
            targetValue = if (entered) 1f else 0f,
            animationSpec = AppTokens.effectsSpec(),
            label = "alertDialogAlpha",
        )
        Box(
            modifier = modifier
                .sizeIn(minWidth = 280.dp, maxWidth = 560.dp)
                .graphicsLayer {
                    scaleX = scale
                    scaleY = scale
                    this.alpha = alpha
                }.semantics { paneTitle = "对话框" },
            propagateMinConstraints = true,
        ) {
            Surface(
                shape = shape,
                color = containerColor,
                contentColor = titleContentColor,
                shadowElevation = 4.dp,
            ) {
                Column(Modifier.padding(24.dp)) {
                    if (icon != null) {
                        Box(
                            Modifier
                                .padding(bottom = 16.dp)
                                .align(Alignment.CenterHorizontally),
                        ) {
                            CompositionLocalProvider(LocalContentColor provides iconContentColor) {
                                icon()
                            }
                        }
                    }
                    if (title != null) {
                        Box(
                            Modifier
                                .padding(bottom = 16.dp)
                                .align(if (icon != null) Alignment.CenterHorizontally else Alignment.Start),
                        ) {
                            ProvideTextStyle(MaterialTheme.typography.headlineSmall) {
                                CompositionLocalProvider(LocalContentColor provides titleContentColor) {
                                    title()
                                }
                            }
                        }
                    }
                    if (text != null) {
                        Box(
                            Modifier
                                .weight(1f, fill = false)
                                .padding(bottom = 24.dp)
                                .align(Alignment.Start),
                        ) {
                            ProvideTextStyle(MaterialTheme.typography.bodyMedium) {
                                CompositionLocalProvider(LocalContentColor provides textContentColor) {
                                    text()
                                }
                            }
                        }
                    }
                    Box(Modifier.align(Alignment.End)) {
                        ProvideTextStyle(MaterialTheme.typography.labelLarge) {
                            CompositionLocalProvider(LocalContentColor provides MaterialTheme.colorScheme.primary) {
                                Row {
                                    if (dismissButton != null) {
                                        dismissButton()
                                        Spacer(Modifier.width(8.dp))
                                    }
                                    confirmButton()
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

/**
 * 下拉菜单容器。Popup 定位/滚动/焦点力学保留 M3 [DropdownMenu]（plan §六 T5 白名单），
 * 外观槽位全换「这也」语言：extraLarge 圆角、surfaceContainerHigh 纸面、4dp 真实阴影。
 */
@Composable
fun AppDropdownMenu(
    expanded: Boolean,
    onDismissRequest: () -> Unit,
    modifier: Modifier = Modifier,
    offset: DpOffset = DpOffset(0.dp, 0.dp),
    scrollState: ScrollState = rememberScrollState(),
    properties: PopupProperties = PopupProperties(focusable = true),
    shape: Shape = AppTokens.shapes.extraLarge,
    containerColor: Color = MaterialTheme.colorScheme.surfaceContainerHigh,
    tonalElevation: Dp = 0.dp,
    shadowElevation: Dp = 4.dp,
    border: BorderStroke? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    val haptic = LocalHapticFeedback.current
    // 菜单展开瞬间发一次「上下文点击」（haptics-research #5）。AppExposedDropdownMenu 不加：
    // 下拉选择框伴随文本框聚焦，再叠触觉会过密。
    LaunchedEffect(expanded) {
        if (expanded) haptic.performHapticFeedback(HapticFeedbackType.ContextClick)
    }
    DropdownMenu(
        expanded = expanded,
        onDismissRequest = onDismissRequest,
        modifier = modifier,
        offset = offset,
        scrollState = scrollState,
        properties = properties,
        shape = shape,
        containerColor = containerColor,
        tonalElevation = tonalElevation,
        shadowElevation = shadowElevation,
        border = border,
        content = content,
    )
}

/**
 * 暴露式下拉菜单容器（文本框 / 整行锚定）。
 *
 * 锚点定位、宽度匹配与弹窗焦点力学保留 M3 [ExposedDropdownMenuBox]（plan §六 T5 白名单），
 * 业务层不再接触 M3 的锚点类型与默认 trailing 图标：锚点类型统一为 `PrimaryNotEditable`
 * （本项目所有下拉都是只读展示 + 选择），菜单外观与箭头都走本项目组件。
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AppExposedDropdownMenuBox(
    expanded: Boolean,
    onExpandedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable AppExposedDropdownMenuBoxScope.() -> Unit,
) {
    ExposedDropdownMenuBox(
        expanded = expanded,
        onExpandedChange = onExpandedChange,
        modifier = modifier,
    ) {
        AppExposedDropdownMenuBoxScope(this).content()
    }
}

/** [AppExposedDropdownMenuBox] 的作用域：锚点修饰符与配套菜单，外观仍由本文件决定。 */
@Stable
@OptIn(ExperimentalMaterial3Api::class)
class AppExposedDropdownMenuBoxScope internal constructor(
    private val scope: ExposedDropdownMenuBoxScope,
) {
    /**
     * 把当前节点设为下拉锚点。`enabled = false` 表示只复用锚点位置，
     * 是否展开交给节点自身的勾选 / 点击动作（评论页「同时发布到想法」）。
     */
    fun Modifier.menuAnchor(enabled: Boolean = true): Modifier =
        with(scope) { this@menuAnchor.menuAnchor(ExposedDropdownMenuAnchorType.PrimaryNotEditable, enabled) }

    /** 暴露式下拉菜单。锚点 / 宽度匹配力学保留 M3，外观同 [AppDropdownMenu]。 */
    @OptIn(ExperimentalMaterial3Api::class)
    @Composable
    fun AppExposedDropdownMenu(
        expanded: Boolean,
        onDismissRequest: () -> Unit,
        modifier: Modifier = Modifier,
        scrollState: ScrollState = rememberScrollState(),
        matchAnchorWidth: Boolean = true,
        shape: Shape = AppTokens.shapes.extraLarge,
        containerColor: Color = MaterialTheme.colorScheme.surfaceContainerHigh,
        tonalElevation: Dp = 0.dp,
        shadowElevation: Dp = 4.dp,
        border: BorderStroke? = null,
        content: @Composable ColumnScope.() -> Unit,
    ) {
        with(scope) {
            ExposedDropdownMenu(
                expanded = expanded,
                onDismissRequest = onDismissRequest,
                modifier = modifier,
                scrollState = scrollState,
                matchAnchorWidth = matchAnchorWidth,
                shape = shape,
                containerColor = containerColor,
                tonalElevation = tonalElevation,
                shadowElevation = shadowElevation,
                border = border,
                content = content,
            )
        }
    }
}

/**
 * 下拉选择框的展开指示箭头：图标走本项目注册表（Phosphor Bold），展开时旋转 180°。
 * 尺寸与 M3 `ExposedDropdownMenuDefaults.TrailingIcon` 同为 24dp，颜色取 `LocalContentColor`。
 */
@Composable
fun AppDropdownChevron(
    expanded: Boolean,
    modifier: Modifier = Modifier,
) {
    Icon(
        AppIcons.KeyboardArrowDown,
        contentDescription = null,
        modifier = modifier
            .size(24.dp)
            .rotate(if (expanded) 180f else 0f),
    )
}

/**
 * 菜单项（E14-d2 全自建）：整行可点 Surface + 墨色反馈，medium 圆角、透明底。
 * 48dp 最小触控高度，禁用态整行 0.38 alpha。leading/trailing 图标与文本间距 12dp。
 */
@Composable
fun AppDropdownMenuItem(
    text: @Composable () -> Unit,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    leadingIcon: @Composable (() -> Unit)? = null,
    trailingIcon: @Composable (() -> Unit)? = null,
    enabled: Boolean = true,
    interactionSource: MutableInteractionSource? = null,
) {
    Surface(
        onClick = onClick,
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 8.dp),
        enabled = enabled,
        shape = AppTokens.shapes.medium,
        color = Color.Transparent,
        contentColor = MaterialTheme.colorScheme.onSurface,
        interactionSource = interactionSource,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .defaultMinSize(minHeight = 48.dp)
                .padding(horizontal = 12.dp)
                .alpha(if (enabled) 1f else 0.38f),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (leadingIcon != null) {
                leadingIcon()
                Spacer(Modifier.width(12.dp))
            }
            Box(Modifier.weight(1f)) {
                ProvideTextStyle(MaterialTheme.typography.bodyLarge) {
                    text()
                }
            }
            if (trailingIcon != null) {
                Spacer(Modifier.width(12.dp))
                trailingIcon()
            }
        }
    }
}
