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

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.focusable
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.indication
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.PressInteraction
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.contentColorFor
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.toggleableState
import androidx.compose.ui.state.ToggleableState
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.github.zly2006.zhihu.theme.AppTheme
import com.github.zly2006.zhihu.theme.AppTokens
import com.github.zly2006.zhihu.theme.LocalInkContainer
import com.github.zly2006.zhihu.theme.LocalInkShape
import com.github.zly2006.zhihu.ui.icons.AppIcons
import com.github.zly2006.zhihu.ui.icons.Check
import com.github.zly2006.zhihu.ui.primitives.Icon
import com.github.zly2006.zhihu.ui.primitives.Text
import com.github.zly2006.zhihu.util.ProvideContentColorTextStyle
import kotlin.math.roundToInt

/*
 * 「这也」选择控件（E14-c 自建，plan §六 T2）：foundation toggleable/selectable/draggable
 * 实现，外观与状态色自有。读 M3 colorScheme / typography 属 token 管道（L1 白名单口径）。
 *
 * 交互修饰符一律挂在 clip 之后：InkIndication 的墨色 tint 与焦点环才被裁进形状。
 * [LocalInkShape] 显式提供控件形状，焦点环沿圆角走。
 */

/** 开关轨道：52×32 胶囊。thumb 16→24dp、中心 16→36dp，两端留 4dp 呼吸。 */
private val SwitchTrackWidth: Dp = 52.dp
private val SwitchTrackHeight: Dp = 32.dp

/** Checkbox / Radio 的触控槽位：40dp（M3 原 48dp，文本左移 8dp 可接受）。 */
private val ChoiceSlotSize: Dp = 40.dp

@Composable
fun AppSwitch(
    checked: Boolean,
    onCheckedChange: ((Boolean) -> Unit)?,
    modifier: Modifier = Modifier,
    thumbContent: (@Composable () -> Unit)? = null,
    enabled: Boolean = true,
    interactionSource: MutableInteractionSource? = null,
) {
    val source = interactionSource ?: remember { MutableInteractionSource() }
    val thumbSize by animateDpAsState(
        targetValue = if (checked) 24.dp else 16.dp,
        animationSpec = AppTokens.fastSpatialSpec(),
        label = "switchThumbSize",
    )
    val thumbCenterX by animateDpAsState(
        targetValue = if (checked) 36.dp else 16.dp,
        animationSpec = AppTokens.fastSpatialSpec(),
        label = "switchThumbCenter",
    )
    val trackColor = when {
        !enabled -> AppTheme.colors.onSurface.copy(alpha = 0.12f)
        checked -> AppTheme.colors.primary
        else -> AppTheme.colors.surfaceContainerHighest
    }
    val thumbColor = when {
        !enabled && checked -> AppTheme.colors.surface
        !enabled -> AppTheme.colors.onSurface.copy(alpha = 0.38f)
        checked -> AppTheme.colors.onPrimary
        else -> AppTheme.colors.outline
    }
    CompositionLocalProvider(
        LocalInkShape provides AppTokens.pill,
        // 焦点环落在轨道边界：开轨=primary 与蓝环同色，须供容器色触发衬环。
        LocalInkContainer provides trackColor,
        // 衬环与按压墨色取轨道内容色（开轨=onPrimary）：不供则回落页面墨色，
        // 浅色开轨衬环成深线（E14-c 矩阵取证 #181C20）。thumbContent 唯一调用方
        // SwitchWithIcon 对勾用显式 tint，不依赖继承内容色。
        LocalContentColor provides contentColorFor(trackColor),
    ) {
        Box(
            modifier = modifier
                .size(SwitchTrackWidth, SwitchTrackHeight)
                .clip(AppTokens.pill)
                .then(
                    if (onCheckedChange != null) {
                        Modifier.toggleable(
                            value = checked,
                            interactionSource = source,
                            indication = LocalIndication.current,
                            enabled = enabled,
                            role = Role.Switch,
                            onValueChange = onCheckedChange,
                        )
                    } else {
                        // 整行可点的设置行：开关只报状态，点击语义由行承担。
                        Modifier.semantics {
                            toggleableState = if (checked) ToggleableState.On else ToggleableState.Off
                        }
                    },
                ).background(trackColor)
                .then(
                    if (!checked && enabled) {
                        Modifier.border(2.dp, AppTheme.colors.outline, AppTokens.pill)
                    } else {
                        Modifier
                    },
                ),
        ) {
            Box(
                modifier = Modifier
                    .align(Alignment.CenterStart)
                    .offset(x = thumbCenterX - thumbSize / 2f)
                    .size(thumbSize)
                    .clip(AppTokens.pill)
                    .background(thumbColor),
                contentAlignment = Alignment.Center,
            ) {
                // 只在开启时画 thumb 内容（对勾）；关闭态不画，避免「×」被读成「不可用」。
                if (checked) {
                    thumbContent?.invoke()
                }
            }
        }
    }
}

@Composable
fun AppCheckbox(
    checked: Boolean,
    onCheckedChange: ((Boolean) -> Unit)?,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    interactionSource: MutableInteractionSource? = null,
) {
    val source = interactionSource ?: remember { MutableInteractionSource() }
    val haptic = LocalHapticFeedback.current
    val boxColor = when {
        !enabled && checked -> AppTheme.colors.onSurface.copy(alpha = 0.38f)
        checked -> AppTheme.colors.primary
        else -> Color.Transparent
    }
    val borderColor = when {
        !enabled -> AppTheme.colors.onSurface.copy(alpha = 0.38f)
        checked -> AppTheme.colors.primary
        else -> AppTheme.colors.outline
    }
    val checkColor = if (!enabled && checked) {
        AppTheme.colors.surface
    } else {
        AppTheme.colors.onPrimary
    }
    CompositionLocalProvider(LocalInkShape provides AppTokens.pill) {
        Box(
            modifier = modifier
                .size(ChoiceSlotSize)
                .clip(AppTokens.pill)
                .then(
                    if (onCheckedChange != null) {
                        Modifier.toggleable(
                            value = checked,
                            interactionSource = source,
                            indication = LocalIndication.current,
                            enabled = enabled,
                            role = Role.Checkbox,
                            onValueChange = { checkedNow ->
                                haptic.performHapticFeedback(
                                    if (checkedNow) HapticFeedbackType.ToggleOn else HapticFeedbackType.ToggleOff,
                                )
                                onCheckedChange(checkedNow)
                            },
                        )
                    } else {
                        Modifier.semantics {
                            toggleableState = if (checked) ToggleableState.On else ToggleableState.Off
                        }
                    },
                ),
            contentAlignment = Alignment.Center,
        ) {
            Box(
                modifier = Modifier
                    .size(18.dp)
                    .clip(AppTokens.shapes.extraSmall)
                    .background(boxColor)
                    .border(2.dp, borderColor, AppTokens.shapes.extraSmall),
                contentAlignment = Alignment.Center,
            ) {
                if (checked) {
                    Icon(
                        imageVector = AppIcons.Check,
                        contentDescription = null,
                        modifier = Modifier.size(14.dp),
                        tint = checkColor,
                    )
                }
            }
        }
    }
}

@Composable
fun AppRadioButton(
    selected: Boolean,
    onClick: (() -> Unit)?,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    interactionSource: MutableInteractionSource? = null,
) {
    val source = interactionSource ?: remember { MutableInteractionSource() }
    val haptic = LocalHapticFeedback.current
    val ringColor = when {
        !enabled -> AppTheme.colors.onSurface.copy(alpha = 0.38f)
        selected -> AppTheme.colors.primary
        else -> AppTheme.colors.onSurfaceVariant
    }
    val dotSize by animateDpAsState(
        targetValue = if (selected) 10.dp else 0.dp,
        animationSpec = AppTokens.fastSpatialSpec(),
        label = "radioDot",
    )
    CompositionLocalProvider(LocalInkShape provides AppTokens.pill) {
        Box(
            modifier = modifier
                .size(ChoiceSlotSize)
                .clip(AppTokens.pill)
                .then(
                    if (onClick != null) {
                        Modifier.selectable(
                            selected = selected,
                            interactionSource = source,
                            indication = LocalIndication.current,
                            enabled = enabled,
                            role = Role.RadioButton,
                            onClick = {
                                if (!selected) {
                                    haptic.performHapticFeedback(HapticFeedbackType.SegmentTick)
                                }
                                onClick()
                            },
                        )
                    } else {
                        Modifier.semantics { this.selected = selected }
                    },
                ),
            contentAlignment = Alignment.Center,
        ) {
            Box(
                modifier = Modifier
                    .size(20.dp)
                    .clip(AppTokens.pill)
                    .border(2.dp, ringColor, AppTokens.pill),
                contentAlignment = Alignment.Center,
            ) {
                Box(Modifier.size(dotSize).clip(AppTokens.pill).background(ringColor))
            }
        }
    }
}

/** 滑杆尺寸：thumb 20dp、轨 4dp、触控槽 40dp。 */
private val SliderThumbSize: Dp = 20.dp
private val SliderTrackHeight: Dp = 4.dp
private val SliderSlotHeight: Dp = 40.dp

/**
 * 「这也」滑杆：draggable 跟手 + 点按跳值 + 键盘方向键（桌面走查承诺）。
 * 键盘步长：有 steps 按档走，无 steps 按全程 1/20。
 *
 * [track] 用于媒体播放器等需要自绘轨道的场景：传入后替换默认的 4dp 双色轨，
 * 轨道区域仍按 thumb 半径内缩、与 thumb 位置同源；thumb 与手势逻辑不变。
 * [slotHeight] 供这类紧凑浮层收紧触控槽（默认 40dp）。
 */
@Composable
fun AppSlider(
    value: Float,
    onValueChange: (Float) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    valueRange: ClosedFloatingPointRange<Float> = 0f..1f,
    steps: Int = 0,
    onValueChangeFinished: (() -> Unit)? = null,
    interactionSource: MutableInteractionSource? = null,
    slotHeight: Dp = SliderSlotHeight,
    track: (@Composable () -> Unit)? = null,
) {
    val source = interactionSource ?: remember { MutableInteractionSource() }
    val latestValue by rememberUpdatedState(value)
    val latestOnValueChange by rememberUpdatedState(onValueChange)
    val latestFinished by rememberUpdatedState(onValueChangeFinished)
    val latestRange by rememberUpdatedState(valueRange)
    val latestSteps by rememberUpdatedState(steps)
    val haptic = LocalHapticFeedback.current

    fun snap(raw: Float): Float {
        val range = latestRange
        val coerced = raw.coerceIn(range.start, range.endInclusive)
        if (latestSteps <= 0) return coerced
        val stepSize = (range.endInclusive - range.start) / (latestSteps + 1)
        val n = ((coerced - range.start) / stepSize).roundToInt()
        return (range.start + n * stepSize).coerceIn(range.start, range.endInclusive)
    }

    fun keyboardStep(): Float {
        val range = latestRange
        val span = range.endInclusive - range.start
        return if (latestSteps > 0) span / (latestSteps + 1) else span / 20f
    }

    // 拖拽 / 点按 / 键盘三个入口收拢到这里：有档位且真的跨档才发分段 tick，
    // 连续值滑杆与同档内拖动不发，避免密集振动（haptics-research #7）。
    fun applyValue(raw: Float) {
        val snapped = snap(raw)
        if (latestSteps > 0 && snapped != latestValue) {
            haptic.performHapticFeedback(HapticFeedbackType.SegmentFrequentTick)
        }
        latestOnValueChange(snapped)
    }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxWidth()
            .height(slotHeight)
            .semantics {
                progressBarRangeInfo = ProgressBarRangeInfo(value, valueRange, steps)
            },
    ) {
        val thumbRadius = SliderThumbSize / 2f
        val trackWidth = maxWidth - SliderThumbSize
        val trackWidthPx = with(LocalDensity.current) { trackWidth.toPx().coerceAtLeast(1f) }
        val latestTrackPx by rememberUpdatedState(trackWidthPx)
        val span = valueRange.endInclusive - valueRange.start
        val fraction = if (span > 0f) ((value - valueRange.start) / span).coerceIn(0f, 1f) else 0f
        val thumbOffset = trackWidth * fraction

        val activeColor = if (enabled) {
            AppTheme.colors.primary
        } else {
            AppTheme.colors.onSurface.copy(alpha = 0.38f)
        }
        val inactiveColor = if (enabled) {
            AppTheme.colors.surfaceContainerHighest
        } else {
            AppTheme.colors.onSurface.copy(alpha = 0.12f)
        }

        CompositionLocalProvider(LocalInkShape provides AppTokens.pill) {
            Box(
                Modifier
                    .fillMaxSize()
                    .clip(AppTokens.pill)
                    .then(
                        if (enabled) {
                            Modifier
                                .draggable(
                                    orientation = Orientation.Horizontal,
                                    interactionSource = source,
                                    state = rememberDraggableState { delta ->
                                        val range = latestRange
                                        val deltaValue = delta / latestTrackPx * (range.endInclusive - range.start)
                                        applyValue(latestValue + deltaValue)
                                    },
                                    onDragStopped = { latestFinished?.invoke() },
                                ).pointerInput(source) {
                                    detectTapGestures(
                                        onPress = { offset ->
                                            // draggable 只发 DragInteraction，按压墨色由 tap 手势补发 Press；
                                            // 拖拽时 tap 路 Cancel、drag 路 Start，InkIndication 分路判定互不抵消。
                                            val press = PressInteraction.Press(offset)
                                            source.emit(press)
                                            val released = tryAwaitRelease()
                                            source.emit(
                                                if (released) {
                                                    PressInteraction.Release(press)
                                                } else {
                                                    PressInteraction.Cancel(press)
                                                },
                                            )
                                        },
                                        onTap = { offset ->
                                            val range = latestRange
                                            val raw = range.start +
                                                (offset.x - SliderThumbSize.toPx() / 2f) / latestTrackPx *
                                                (range.endInclusive - range.start)
                                            applyValue(raw)
                                            latestFinished?.invoke()
                                        },
                                    )
                                }.focusable(interactionSource = source)
                                .onKeyEvent { event ->
                                    if (event.type != KeyEventType.KeyDown) return@onKeyEvent false
                                    val delta = when (event.key) {
                                        Key.DirectionLeft, Key.DirectionDown -> -keyboardStep()
                                        Key.DirectionRight, Key.DirectionUp -> keyboardStep()
                                        else -> return@onKeyEvent false
                                    }
                                    applyValue(latestValue + delta)
                                    latestFinished?.invoke()
                                    true
                                }
                        } else {
                            Modifier
                        },
                    )
                    // 按压墨色与焦点环走标准 InkIndication 管道（同 Checkbox/Radio）：焦点环为
                    // 槽位内缩 2dp 蓝环，取代旧手写 thumb 外扩圈；thumb 极值位与槽位胶囊内切不被裁。
                    .indication(source, LocalIndication.current),
            ) {
                Box(
                    Modifier
                        .align(Alignment.CenterStart)
                        .offset(x = thumbRadius)
                        .width(trackWidth)
                        .height(slotHeight),
                    contentAlignment = Alignment.Center,
                ) {
                    if (track != null) {
                        track()
                    } else {
                        Box(
                            Modifier
                                .fillMaxWidth()
                                .height(SliderTrackHeight)
                                .clip(AppTokens.pill)
                                .background(inactiveColor),
                        )
                        Box(
                            Modifier
                                .align(Alignment.CenterStart)
                                .width(thumbOffset + thumbRadius)
                                .height(SliderTrackHeight)
                                .clip(AppTokens.pill)
                                .background(activeColor),
                        )
                    }
                }
                Box(
                    Modifier
                        .align(Alignment.CenterStart)
                        .offset(x = thumbOffset)
                        .size(SliderThumbSize)
                        .clip(AppTokens.pill)
                        .background(activeColor),
                )
            }
        }
    }
}

/**
 * 「这也」筛选 chip：32dp 胶囊。选中 primaryContainer 底无边，
 * 未选透明底 + outlineVariant 发丝边。单选语义（排序/筛选互斥组）。
 */
@Composable
fun AppFilterChip(
    selected: Boolean,
    onClick: () -> Unit,
    label: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    leadingIcon: (@Composable () -> Unit)? = null,
) {
    val source = remember { MutableInteractionSource() }
    val containerColor = when {
        !enabled && selected -> AppTheme.colors.onSurface.copy(alpha = 0.12f)
        selected -> AppTheme.colors.primaryContainer
        else -> Color.Transparent
    }
    val contentColor = when {
        !enabled -> AppTheme.colors.onSurface.copy(alpha = 0.38f)
        selected -> AppTheme.colors.onPrimaryContainer
        else -> AppTheme.colors.onSurfaceVariant
    }
    val borderColor: Color? = when {
        !enabled -> AppTheme.colors.onSurface.copy(alpha = 0.12f)
        selected -> null
        else -> AppTheme.colors.outlineVariant
    }
    CompositionLocalProvider(
        LocalInkShape provides AppTokens.pill,
        LocalInkContainer provides containerColor,
    ) {
        Box(
            modifier = modifier
                .height(32.dp)
                .clip(AppTokens.pill)
                .selectable(
                    selected = selected,
                    interactionSource = source,
                    indication = LocalIndication.current,
                    enabled = enabled,
                    role = Role.RadioButton,
                    onClick = onClick,
                ).background(containerColor)
                .then(
                    if (borderColor != null) {
                        Modifier.border(1.dp, borderColor, AppTokens.pill)
                    } else {
                        Modifier
                    },
                ),
            contentAlignment = Alignment.Center,
        ) {
            ProvideContentColorTextStyle(
                contentColor = contentColor,
                textStyle = AppTheme.type.labelLarge,
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    leadingIcon?.invoke()
                    label()
                }
            }
        }
    }
}

/**
 * 单选分段按钮组（自建）：2~4 个互斥选项的设置单选一律用它，
 * 代替「一排描边按钮」或下拉框。选中层级靠 secondaryContainer 底 + SemiBold 字重，
 * 不靠勾选图标——勾选是多选语义，单选项不许带 icon 槽。
 *
 * 行整体 8dp 段形 + outlineVariant 发丝边；选中段相邻的分隔线隐藏。
 * options 传 `值 to 文案` 列表，[tagFor] 给每个分段挂 testTag。
 */
@Composable
fun <T> AppSegmentedChoice(
    options: List<Pair<T, String>>,
    selected: T,
    onSelect: (T) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    tagFor: ((T) -> String)? = null,
) {
    val selectedIndex = options.indexOfFirst { it.first == selected }
    val haptic = LocalHapticFeedback.current
    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(40.dp)
            .clip(AppTokens.shapes.small)
            .border(1.dp, AppTheme.colors.outlineVariant, AppTokens.shapes.small),
    ) {
        options.forEachIndexed { index, (value, label) ->
            if (index > 0 && selectedIndex != index && selectedIndex != index - 1) {
                Box(
                    Modifier
                        .width(1.dp)
                        .fillMaxHeight()
                        .background(AppTheme.colors.outlineVariant),
                )
            }
            val isSelected = value == selected
            val segmentColor = when {
                !enabled && isSelected -> AppTheme.colors.onSurface.copy(alpha = 0.12f)
                isSelected -> AppTheme.colors.secondaryContainer
                else -> Color.Transparent
            }
            val labelColor = when {
                !enabled -> AppTheme.colors.onSurface.copy(alpha = 0.38f)
                isSelected -> AppTheme.colors.onSecondaryContainer
                else -> AppTheme.colors.onSurface
            }
            // 焦点环形状按段位置匹配行外圆角：首/末段外侧圆角、中段直角。
            // 不供则环走直角路径，被行 clip 裁掉外角形成开放缺口（E14-c 矩阵取证）。
            val segmentShape = when {
                options.size == 1 -> AppTokens.shapes.small
                index == 0 -> RoundedCornerShape(topStart = AppTokens.radius.sm, bottomStart = AppTokens.radius.sm)
                index == options.lastIndex -> RoundedCornerShape(topEnd = AppTokens.radius.sm, bottomEnd = AppTokens.radius.sm)
                else -> RectangleShape
            }
            CompositionLocalProvider(LocalInkShape provides segmentShape) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .then(tagFor?.let { Modifier.testTag(it(value)) } ?: Modifier)
                        .selectable(
                            selected = isSelected,
                            enabled = enabled,
                            role = Role.RadioButton,
                            onClick = {
                                if (!isSelected) {
                                    haptic.performHapticFeedback(HapticFeedbackType.SegmentTick)
                                }
                                onSelect(value)
                            },
                        ).background(segmentColor),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = label,
                        maxLines = 1,
                        style = if (isSelected) {
                            // 避开 experimental labelLargeEmphasized：SemiBold 派生等效。
                            AppTheme.type.labelLarge.copy(fontWeight = FontWeight.SemiBold)
                        } else {
                            AppTheme.type.labelLarge
                        },
                        color = labelColor,
                    )
                }
            }
        }
    }
}
