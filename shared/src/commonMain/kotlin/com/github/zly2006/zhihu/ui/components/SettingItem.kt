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

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.github.zly2006.zhihu.theme.AppTokens
import com.github.zly2006.zhihu.ui.icons.AppIcons
import com.github.zly2006.zhihu.ui.icons.Check
import com.github.zly2006.zhihu.ui.icons.KeyboardArrowRight
import com.github.zly2006.zhihu.ui.primitives.Icon
import com.github.zly2006.zhihu.ui.primitives.Surface
import com.github.zly2006.zhihu.ui.primitives.Text
import com.github.zly2006.zhihu.util.ProvideContentColorTextStyle
import kotlinx.coroutines.delay

/** 搜索跳转高亮的呼吸峰值透明度。 */
private const val HIGHLIGHT_ALPHA_PEAK = 0.4f

/** 搜索跳转高亮的呼吸谷值透明度。 */
private const val HIGHLIGHT_ALPHA_REST = 0.1f

/**
 * 设置行的交互语义契约，决定右侧附件、文字层级与危险色。
 */
enum class SettingRowKind {
    Plain,
    Navigation,
    Value,
    Action,
    Destructive,
    Selection,
}

/** 分组内分隔线的起止对齐风格：普通表单 vs 带图标行对齐。 */
enum class SettingGroupDividerStyle { Form, IconAligned }

/** 设置行图标形态：彩色圆角方块（Apple）或保留原图（头像）。 */
enum class SettingIconPresentation { Tile, Avatar }

/**
 * 为设置项提供跳转高亮和滚动定位能力。
 */
fun Modifier.highlightSetting(
    settingKey: String?,
    highlightedKey: String,
    onPositioned: ((Int) -> Unit)? = null,
    bringIntoViewRequester: BringIntoViewRequester? = null,
    shape: Shape = RectangleShape,
    color: Color? = null,
): Modifier = composed {
    var modifier = this
    val actualBringIntoViewRequester = remember(settingKey, bringIntoViewRequester) {
        bringIntoViewRequester ?: if (settingKey != null) BringIntoViewRequester() else null
    }

    if (actualBringIntoViewRequester != null) {
        modifier = modifier.bringIntoViewRequester(actualBringIntoViewRequester)
    }

    if (onPositioned != null) {
        modifier = modifier.onGloballyPositioned { coords ->
            onPositioned(coords.positionInRoot().y.toInt())
        }
    }

    if (settingKey != null) {
        val isTarget = settingKey.isNotEmpty() && settingKey == highlightedKey
        val highlightAlpha = remember { Animatable(0f) }
        val highlightColor = color ?: MaterialTheme.colorScheme.primaryContainer

        LaunchedEffect(isTarget) {
            if (isTarget) {
                actualBringIntoViewRequester?.let {
                    delay(200)
                    it.bringIntoView()
                }
                repeat(2) {
                    highlightAlpha.animateTo(HIGHLIGHT_ALPHA_PEAK, tween(AppTokens.motion.base, easing = LinearEasing))
                    highlightAlpha.animateTo(HIGHLIGHT_ALPHA_REST, tween(AppTokens.motion.base, easing = LinearEasing))
                }
                highlightAlpha.animateTo(HIGHLIGHT_ALPHA_PEAK, tween(AppTokens.motion.base))
                delay(2000)
                highlightAlpha.animateTo(0f, tween(AppTokens.motion.ambient, easing = FastOutSlowInEasing))
            } else {
                highlightAlpha.animateTo(0f, tween(AppTokens.motion.slow))
            }
        }

        modifier = modifier.drawWithContent {
            drawContent()
            if (highlightAlpha.value > 0f) {
                drawRect(highlightColor.copy(alpha = highlightAlpha.value))
            }
        }
    }

    modifier
}

/**
 * 设置页的分组容器：M3 Expressive 的圆角分组 + 行内分隔线。
 */
@Composable
fun SettingItemGroup(
    modifier: Modifier = Modifier,
    title: String? = null,
    header: (@Composable () -> Unit)? = null,
    footer: (@Composable () -> Unit)? = null,
    settingKey: String? = null,
    highlightedKey: String = "",
    onPositioned: ((rootY: Int) -> Unit)? = null,
    bringIntoViewRequester: BringIntoViewRequester? = null,
    dividerStyle: SettingGroupDividerStyle = SettingGroupDividerStyle.Form,
    content: @Composable () -> Unit,
) {
    var dividerPositions by remember { mutableStateOf(emptyList<Int>()) }

    val horizontalPadding = 16.dp

    Column(
        Modifier
            .highlightSetting(
                settingKey = settingKey,
                highlightedKey = highlightedKey,
                onPositioned = onPositioned,
                bringIntoViewRequester = bringIntoViewRequester,
            ).padding(horizontal = horizontalPadding)
            .padding(bottom = 16.dp)
            .then(modifier),
    ) {
        title?.let { groupTitle ->
            // 分组标题统一成灰色 13sp 半粗：层级低于行标题，不再用 primary 抢注意力。
            Text(
                text = groupTitle,
                modifier = Modifier.padding(
                    start = AppTokens.form.groupTitleHorizontal,
                    top = AppTokens.form.groupTitleTop,
                    end = AppTokens.form.groupTitleHorizontal,
                    bottom = AppTokens.form.groupTitleBottom,
                ),
                style = MaterialTheme.typography.labelMedium.copy(
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                ),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }

        header?.let { it() }

        @Composable
        fun GroupedBody() {
            Box(Modifier.fillMaxWidth()) {
                Layout(
                    content = content,
                    modifier = Modifier.fillMaxWidth(),
                ) { measurables, constraints ->
                    val placeables = measurables.map { it.measure(constraints) }

                    var yPosition = 0
                    val positions = mutableListOf<Int>()
                    for (i in placeables.indices) {
                        positions.add(yPosition)
                        yPosition += placeables[i].height
                    }

                    val visibleIndices = placeables.indices.filter { placeables[it].height > 0 }
                    val nextDividerPositions = visibleIndices.dropLast(1).map { positions[it] + placeables[it].height }
                    if (dividerPositions != nextDividerPositions) dividerPositions = nextDividerPositions
                    layout(constraints.maxWidth, yPosition) {
                        for (i in placeables.indices) {
                            placeables[i].placeRelative(0, positions[i])
                        }
                    }
                }
                if (dividerPositions.isNotEmpty()) {
                    val dividerColor = MaterialTheme.colorScheme.outlineVariant
                    // 行内分隔线统一用发丝线，靠 outlineVariant 的对比度区分层级。
                    val dividerThickness = AppTokens.form.hairline
                    Canvas(Modifier.matchParentSize()) {
                        val dividerStart: Dp = AppTokens.form.dividerInset
                        val dividerEnd: Dp = AppTokens.form.dividerInset
                        val strokeWidthPx = dividerThickness.toPx()
                        dividerPositions.forEach { y ->
                            drawLine(
                                color = dividerColor,
                                start = Offset(dividerStart.toPx(), y - strokeWidthPx / 2f),
                                end = Offset(size.width - dividerEnd.toPx(), y - strokeWidthPx / 2f),
                                strokeWidth = strokeWidthPx,
                            )
                        }
                    }
                }
            }
        }

        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .clip(AppTokens.shapes.large),
            shape = AppTokens.shapes.large,
            color = Color.Transparent,
        ) {
            GroupedBody()
        }

        footer?.let {
            Column(
                modifier = Modifier.padding(8.dp, 12.dp, 8.dp, 4.dp),
            ) {
                ProvideContentColorTextStyle(
                    textStyle = MaterialTheme.typography.bodyMedium.copy(fontSize = 13.sp, lineHeight = 18.sp),
                    contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                ) {
                    it()
                }
            }
        }
    }
}

/**
 * 分组顶部的强调型总开关。
 */
@Composable
fun SettingItemOverall(
    modifier: Modifier = Modifier,
    contentModifier: Modifier = Modifier,
    title: @Composable () -> Unit,
    description: (@Composable () -> Unit)? = null,
    icon: (@Composable () -> Unit)? = null,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    enabled: Boolean = true,
    settingKey: String? = null,
    highlightedKey: String = "",
    onPositioned: ((rootY: Int) -> Unit)? = null,
    bringIntoViewRequester: BringIntoViewRequester? = null,
) {
    val haptic = LocalHapticFeedback.current
    SettingItem(
        modifier = modifier.padding(bottom = 16.dp),
        contentModifier = contentModifier.padding(horizontal = 8.dp),
        title = title,
        description = description,
        icon = icon,
        onClick = {
            // 开关触觉带方向：开 ToggleOn、关 ToggleOff（haptics-research #6）。
            haptic.performHapticFeedback(if (checked) HapticFeedbackType.ToggleOff else HapticFeedbackType.ToggleOn)
            onCheckedChange(!checked)
        },
        endAction = {
            SwitchWithIcon(
                checked = checked,
                onCheckedChange = null,
                enabled = enabled,
            )
        },
        shape = AppTokens.pill,
        colors = AppCardColors(
            containerColor = MaterialTheme.colorScheme.primaryContainer,
            contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
            disabledContainerColor = MaterialTheme.colorScheme.surfaceVariant,
            disabledContentColor = MaterialTheme.colorScheme.outlineVariant,
        ),
        enabled = enabled,
        settingKey = settingKey,
        highlightedKey = highlightedKey,
        onPositioned = onPositioned,
        bringIntoViewRequester = bringIntoViewRequester,
    )
}

/**
 * 标准开关设置行：整行可点击，开关本身也可直接拖动。
 */
@Composable
fun SettingItemWithSwitch(
    modifier: Modifier = Modifier,
    title: @Composable () -> Unit,
    description: (@Composable () -> Unit)? = null,
    icon: (@Composable () -> Unit)? = null,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    enabled: Boolean = true,
    settingKey: String? = null,
    highlightedKey: String = "",
    onPositioned: ((rootY: Int) -> Unit)? = null,
    bringIntoViewRequester: BringIntoViewRequester? = null,
) {
    val haptic = LocalHapticFeedback.current
    SettingItem(
        modifier = modifier,
        title = title,
        description = description,
        icon = icon,
        onClick = {
            // 开关触觉带方向：开 ToggleOn、关 ToggleOff（haptics-research #6）。
            haptic.performHapticFeedback(if (checked) HapticFeedbackType.ToggleOff else HapticFeedbackType.ToggleOn)
            onCheckedChange(!checked)
        },
        endAction = {
            SwitchWithIcon(
                checked = checked,
                onCheckedChange = null,
                enabled = enabled,
            )
        },
        enabled = enabled,
        settingKey = settingKey,
        highlightedKey = highlightedKey,
        onPositioned = onPositioned,
        bringIntoViewRequester = bringIntoViewRequester,
    )
}

/**
 * 带选中对勾的「这也」开关。
 */
@Composable
fun SwitchWithIcon(
    checked: Boolean,
    onCheckedChange: ((Boolean) -> Unit)?,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    interactionSource: MutableInteractionSource? = null,
) {
    AppSwitch(
        checked = checked,
        onCheckedChange = onCheckedChange,
        modifier = modifier,
        thumbContent = {
            // 只在开启时画对勾；关闭态不画图标，避免「×」被读成「不可用」。
            if (checked) {
                Icon(
                    imageVector = AppIcons.Check,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp),
                    tint = if (enabled) {
                        MaterialTheme.colorScheme.primary
                    } else {
                        MaterialTheme.colorScheme.outlineVariant
                    },
                )
            }
        },
        enabled = enabled,
        interactionSource = interactionSource,
    )
}

/**
 * 设置页的基础行组件：图标方块（固定中性底）、描述、右对齐数值与展开箭头。
 */
@Composable
fun SettingItem(
    modifier: Modifier = Modifier,
    contentModifier: Modifier = Modifier,
    title: @Composable () -> Unit,
    description: (@Composable () -> Unit)? = null,
    icon: (@Composable () -> Unit)? = null,
    onClick: (() -> Unit)? = null,
    endAction: (@Composable () -> Unit)? = null,
    rowKind: SettingRowKind = SettingRowKind.Plain,
    value: String? = null,
    iconPresentation: SettingIconPresentation = SettingIconPresentation.Tile,
    bottomAction: (@Composable () -> Unit)? = null,
    shape: Shape = RectangleShape,
    colors: AppCardColors = AppCardColors(
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        contentColor = MaterialTheme.colorScheme.onSurface,
        disabledContainerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        disabledContentColor = MaterialTheme.colorScheme.outlineVariant,
    ),
    enabled: Boolean = true,
    settingKey: String? = null,
    highlightedKey: String = "",
    onPositioned: ((rootY: Int) -> Unit)? = null,
    bringIntoViewRequester: BringIntoViewRequester? = null,
) {
    val rowShape = shape
    val rowContainerColor = colors.containerColor
    val rowContentColor = when {
        rowKind == SettingRowKind.Destructive && enabled -> MaterialTheme.colorScheme.error
        enabled -> colors.contentColor
        else -> colors.disabledContentColor
    }
    // 统一的可点击线索：导航/取值行一律带箭头，取值行右侧显示当前值。
    val showTrailingChevron = rowKind == SettingRowKind.Navigation ||
        rowKind == SettingRowKind.Value ||
        (onClick != null && endAction == null && bottomAction == null && rowKind == SettingRowKind.Plain)

    Surface(
        modifier = if (onClick != null) {
            modifier
                .clip(rowShape)
                .highlightSetting(
                    settingKey = settingKey,
                    highlightedKey = highlightedKey,
                    onPositioned = onPositioned,
                    bringIntoViewRequester = bringIntoViewRequester,
                    shape = rowShape,
                ).clickable(
                    enabled = enabled,
                    onClick = onClick,
                )
        } else {
            modifier
                .clip(rowShape)
                .highlightSetting(
                    settingKey = settingKey,
                    highlightedKey = highlightedKey,
                    onPositioned = onPositioned,
                    bringIntoViewRequester = bringIntoViewRequester,
                    shape = rowShape,
                )
        },
        shape = rowShape,
        color = rowContainerColor,
        contentColor = rowContentColor,
    ) {
        Column(
            contentModifier.padding(
                horizontal = AppTokens.form.rowPaddingH,
                vertical = AppTokens.form.rowPaddingV,
            ),
        ) {
            Row(
                modifier = Modifier.heightIn(
                    min = AppTokens.form.rowMinHeight,
                ),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                icon?.let {
                    when (iconPresentation) {
                        SettingIconPresentation.Avatar -> Box(
                            Modifier.size(AppTokens.form.iconSize),
                            contentAlignment = Alignment.Center,
                        ) {
                            Surface(
                                color = Color.Transparent,
                                contentColor = if (enabled) {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                } else {
                                    MaterialTheme.colorScheme.outlineVariant
                                },
                            ) {
                                it()
                            }
                        }
                        SettingIconPresentation.Tile -> {
                            val tileColor = if (enabled) {
                                MaterialTheme.colorScheme.surfaceContainerHigh
                            } else {
                                MaterialTheme.colorScheme.surfaceContainer
                            }
                            val glyphColor = if (enabled) {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            } else {
                                MaterialTheme.colorScheme.outlineVariant
                            }
                            Box(
                                Modifier.size(AppTokens.form.iconSize),
                                contentAlignment = Alignment.Center,
                            ) {
                                Surface(
                                    modifier = Modifier.size(AppTokens.form.iconTileSize),
                                    shape = RoundedCornerShape(AppTokens.radius.md),
                                    color = tileColor,
                                    contentColor = glyphColor,
                                ) {
                                    Box(
                                        Modifier.fillMaxSize(),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        it()
                                    }
                                }
                            }
                        }
                    }
                }
                Column(
                    modifier = Modifier
                        .weight(
                            if (value != null && endAction == null) {
                                0.6f
                            } else {
                                1f
                            },
                        ),
                    verticalArrangement = Arrangement.Center,
                ) {
                    ProvideContentColorTextStyle(
                        // 行标题 16sp 中等字重：层级高于 13sp 的说明与时间线 meta 行。
                        textStyle = MaterialTheme.typography.titleMedium.copy(
                            fontSize = 16.sp,
                            lineHeight = 22.sp,
                        ),
                        contentColor = rowContentColor,
                    ) {
                        title()
                    }
                    description?.let {
                        ProvideContentColorTextStyle(
                            textStyle = MaterialTheme.typography.bodyMedium.copy(
                                fontSize = 13.sp,
                                lineHeight = 18.sp,
                            ),
                            contentColor = if (enabled) {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            } else {
                                colors.disabledContentColor
                            },
                        ) {
                            description()
                        }
                    }
                }
                endAction?.let { it() } ?: run {
                    if (value != null) {
                        Column(
                            modifier = Modifier.weight(0.4f),
                            horizontalAlignment = Alignment.End,
                            verticalArrangement = Arrangement.Center,
                        ) {
                            Text(
                                text = value,
                                modifier = Modifier.fillMaxWidth(),
                                style = MaterialTheme.typography.bodyMedium.copy(fontSize = 14.sp),
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.End,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                    if (showTrailingChevron) {
                        Icon(
                            imageVector = AppIcons.KeyboardArrowRight,
                            contentDescription = "打开",
                            tint = MaterialTheme.colorScheme.outline,
                        )
                    }
                }
            }
            bottomAction?.let { it() }
        }
    }
}
