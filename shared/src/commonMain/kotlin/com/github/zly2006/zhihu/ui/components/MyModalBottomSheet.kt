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

// 来源：androidx.compose.material3:material3:1.5.0-alpha17 的 ModalBottomSheet 实现。
// E14-d 起外观全部改用「这也」语言：顶角 24dp（`AppTokens.radius.lgInc`）、
// `surfaceContainerHigh` 纸面、既有拖拽手柄保持自有画法、无障碍文案改为自有中文。
//
// 锚点力学仍复用 M3 实现：material3 被 force 到 1.10.0-alpha05（理由见
// shared/build.gradle.kts），没有可用的公开 AnchoredDraggable 面；整套锚点与嵌套滚动
// 重写在当前无真机回归通道的前提下风险过高，按 E14 方案「sheet internal API 欠债」
// 一行的口径保留白名单并在此注记。E14-d 已清偿的欠债：文案 getString、
// confirmValueChange 校验、`anchoredDraggableState.isAnimationRunning`。
// 具体白名单条目见 tools/m3_import_whitelist.txt；新增 internal 引用前先确认没有公开替代。
@file:Suppress("INVISIBLE_MEMBER", "INVISIBLE_REFERENCE", "INVISIBLE_SETTER")

package com.github.zly2006.zhihu.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.AnimationVector1D
import androidx.compose.animation.core.FiniteAnimationSpec
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.BottomSheetDefaults
import androidx.compose.material3.ConsumeSwipeWithinBottomSheetBoundsNestedScrollConnection
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheetDialog
import androidx.compose.material3.SheetValue.Expanded
import androidx.compose.material3.SheetValue.Hidden
import androidx.compose.material3.SheetValue.PartiallyExpanded
import androidx.compose.material3.Surface
import androidx.compose.material3.contentColorFor
import androidx.compose.material3.internal.DraggableAnchors
import androidx.compose.material3.internal.draggableAnchors
import androidx.compose.material3.verticalScaleDown
import androidx.compose.material3.verticalScaleUp
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.GraphicsLayerScope
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.isSpecified
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.collapse
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.dismiss
import androidx.compose.ui.semantics.expand
import androidx.compose.ui.semantics.isTraversalGroup
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.paneTitle
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.traversalIndex
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.util.lerp
import com.github.zly2006.zhihu.platform.PlatformPredictiveBackHandler
import com.github.zly2006.zhihu.platform.exportTestTagsForUiAutomation
import com.github.zly2006.zhihu.platform.platformName
import com.github.zly2006.zhihu.theme.AppTokens
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import kotlin.math.max
import kotlin.math.min

/** 底部弹层顶角：`largeIncreased`（24dp），只在顶部两角起弧。 */
private val MyBottomSheetShape = RoundedCornerShape(
    topStart = AppTokens.radius.lgInc,
    topEnd = AppTokens.radius.lgInc,
)

@OptIn(ExperimentalMaterial3Api::class)
private val DefaultBottomSheetDragHandle: @Composable () -> Unit = { BottomSheetDefaults.DragHandle() }

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MyModalBottomSheet(
    onDismissRequest: () -> Unit,
    modifier: Modifier = Modifier,
    sheetState: AppSheetState = rememberAppModalBottomSheetState(),
    sheetMaxWidth: Dp = BottomSheetDefaults.SheetMaxWidth,
    sheetGesturesEnabled: Boolean = true,
    shape: Shape = MyBottomSheetShape,
    containerColor: Color = MaterialTheme.colorScheme.surfaceContainerHigh,
    contentColor: Color = contentColorFor(containerColor),
    tonalElevation: Dp = 0.dp,
    scrimColor: Color = BottomSheetDefaults.ScrimColor,
    dragHandle: @Composable (() -> Unit)? = DefaultBottomSheetDragHandle,
    contentWindowInsets: @Composable () -> WindowInsets = { BottomSheetDefaults.windowInsets },
    properties: AppModalBottomSheetProperties = AppModalBottomSheetProperties(),
    usePlatformWindow: Boolean = true,
    content: @Composable ColumnScope.() -> Unit,
) {
    val m3SheetState = sheetState.m3State
    val resolvedDragHandle: (@Composable () -> Unit)? = when {
        dragHandle == null -> null
        dragHandle !== DefaultBottomSheetDragHandle -> dragHandle
        else -> {
            {
                Box(
                    modifier = Modifier
                        .padding(top = 10.dp, bottom = 8.dp)
                        .width(36.dp)
                        .height(5.dp)
                        .background(
                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.35f),
                            shape = CircleShape,
                        ),
                )
            }
        }
    }
    val scope = rememberCoroutineScope()
    // 触觉走主题根门控实例：关闭开关后这里拿到的是静默实现（theme/Theme.kt）。
    val haptic = LocalHapticFeedback.current
    val animateToDismiss: () -> Unit = {
        scope
            .launch { m3SheetState.hide() }
            .invokeOnCompletion {
                if (!m3SheetState.isVisible) {
                    onDismissRequest()
                }
            }
    }
    val settleToDismiss: (velocity: Float) -> Unit = { velocity ->
        // #9 锚点跨越：松手吸附结束且真的换了锚点才发 SegmentTick；同锚点回弹与
        // 程序化 show/hide 不发，避免密集振动（docs/haptics-research.md #9）。
        val settleJob = scope.launch {
            val from = m3SheetState.currentValue
            m3SheetState.settle(velocity)
            if (m3SheetState.currentValue != from) {
                haptic.performHapticFeedback(HapticFeedbackType.SegmentTick)
            }
        }
        settleJob.invokeOnCompletion { if (!m3SheetState.isVisible) onDismissRequest() }
    }
    val predictiveBackProgress = remember { Animatable(initialValue = 0f) }
    // onCancel 的 lambda 非组合上下文，spec 提升到组合期求值。
    val backCancelSpec = AppTokens.effectsSpec<Float>()

    @Composable
    fun SheetContent() {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .imePadding()
                .semantics {
                    isTraversalGroup = true
                }.exportTestTagsForUiAutomation(),
        ) {
            MyBottomSheetScrim(
                color = scrimColor,
                onDismissRequest = animateToDismiss,
                visible = m3SheetState.targetValue != Hidden,
                dismissEnabled = properties.shouldDismissOnClickOutside,
            )
            BottomSheet(
                predictiveBackProgress = predictiveBackProgress,
                scope = scope,
                animateToDismiss = animateToDismiss,
                settleToDismiss = settleToDismiss,
                modifier = modifier.align(Alignment.TopCenter),
                state = sheetState,
                maxWidth = sheetMaxWidth,
                gesturesEnabled = sheetGesturesEnabled,
                shape = shape,
                containerColor = containerColor,
                contentColor = contentColor,
                tonalElevation = tonalElevation,
                dragHandle = resolvedDragHandle,
                contentWindowInsets = contentWindowInsets,
                content = {
                    content()
                },
            )
        }
    }

    if (usePlatformWindow) {
        val dialogContent: @Composable () -> Unit = { SheetContent() }
        if (platformName == "macOS") {
            MacosModalBottomSheetDialog(
                properties = properties,
                contentColor = contentColor,
                onDismissRequest = {
                    scope.launch { m3SheetState.hide() }.invokeOnCompletion { onDismissRequest() }
                },
                predictiveBackProgress = predictiveBackProgress,
                content = dialogContent,
            )
        } else {
            ModalBottomSheetDialog(
                properties = properties.toPlatform(),
                contentColor = contentColor,
                onDismissRequest = {
                    // 修复返回键需要按两次才关闭的问题。
                    scope.launch { m3SheetState.hide() }.invokeOnCompletion { onDismissRequest() }
                },
                predictiveBackProgress = predictiveBackProgress,
                content = dialogContent,
            )
        }
    } else {
        PlatformPredictiveBackHandler(
            enabled = properties.shouldDismissOnBackPress && m3SheetState.targetValue != Hidden,
            onProgress = { progress ->
                scope.launch { predictiveBackProgress.snapTo(progress) }
            },
            onCancel = {
                scope.launch { predictiveBackProgress.animateTo(0f, backCancelSpec) }
            },
            onBack = animateToDismiss,
        )
        SheetContent()
    }
    if (m3SheetState.hasExpandedState) {
        LaunchedEffect(m3SheetState) { m3SheetState.show() }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal expect fun MacosModalBottomSheetDialog(
    onDismissRequest: () -> Unit,
    contentColor: Color,
    properties: AppModalBottomSheetProperties,
    predictiveBackProgress: Animatable<Float, AnimationVector1D>,
    content: @Composable () -> Unit,
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BottomSheet(
    predictiveBackProgress: Animatable<Float, AnimationVector1D> = remember { Animatable(initialValue = 0f) },
    scope: CoroutineScope = rememberCoroutineScope(),
    animateToDismiss: () -> Unit = {},
    settleToDismiss: (velocity: Float) -> Unit = {},
    modifier: Modifier = Modifier,
    state: AppSheetState = rememberAppModalBottomSheetState(),
    maxWidth: Dp = BottomSheetDefaults.SheetMaxWidth,
    gesturesEnabled: Boolean = true,
    dragHandle: @Composable (() -> Unit)? = { BottomSheetDefaults.DragHandle() },
    contentWindowInsets: @Composable () -> WindowInsets = {
        BottomSheetDefaults.windowInsets
    },
    shape: Shape = MyBottomSheetShape,
    containerColor: Color = MaterialTheme.colorScheme.surfaceContainerHigh,
    contentColor: Color = contentColorFor(containerColor),
    tonalElevation: Dp = BottomSheetDefaults.Elevation,
    shadowElevation: Dp = 0.dp,
    content: @Composable ColumnScope.() -> Unit,
) {
    val m3State = state.m3State
    val anchoredDraggableMotion: FiniteAnimationSpec<Float> = AppTokens.spatialSpec()
    val showMotion: FiniteAnimationSpec<Float> = AppTokens.spatialSpec()
    val hideMotion: FiniteAnimationSpec<Float> = AppTokens.fastEffectsSpec()
    SideEffect {
        m3State.showMotionSpec = showMotion
        m3State.hideMotionSpec = hideMotion
        m3State.anchoredDraggableMotionSpec = anchoredDraggableMotion
    }

    val bottomSheetPaneTitle = "底部弹层"

    Surface(
        modifier =
            modifier
                .widthIn(max = maxWidth)
                .fillMaxWidth()
                .then(
                    if (gesturesEnabled) {
                        Modifier.nestedScroll(
                            remember(m3State) {
                                ConsumeSwipeWithinBottomSheetBoundsNestedScrollConnection(
                                    sheetState = m3State,
                                    orientation = Orientation.Vertical,
                                    onFling = settleToDismiss,
                                )
                            },
                        )
                    } else {
                        Modifier
                    },
                ).draggableAnchors(m3State.anchoredDraggableState, Orientation.Vertical) { sheetSize, constraints ->
                    val fullHeight = constraints.maxHeight.toFloat()
                    val newAnchors = DraggableAnchors {
                        Hidden at fullHeight
                        if (sheetSize.height > (fullHeight / 2) && !m3State.skipPartiallyExpanded) {
                            PartiallyExpanded at fullHeight / 2f
                        }
                        if (sheetSize.height != 0) {
                            Expanded at max(0f, fullHeight - sheetSize.height)
                        }
                    }
                    val newTarget =
                        when (m3State.anchoredDraggableState.targetValue) {
                            Hidden -> Hidden
                            PartiallyExpanded -> {
                                val hasPartiallyExpandedState = newAnchors.hasAnchorFor(PartiallyExpanded)
                                if (hasPartiallyExpandedState) {
                                    PartiallyExpanded
                                } else if (newAnchors.hasAnchorFor(Expanded)) {
                                    Expanded
                                } else {
                                    Hidden
                                }
                            }
                            Expanded -> {
                                if (newAnchors.hasAnchorFor(Expanded)) Expanded else Hidden
                            }
                        }
                    return@draggableAnchors newAnchors to newTarget
                }.draggable(
                    state = m3State.anchoredDraggableState.draggableState,
                    orientation = Orientation.Vertical,
                    enabled = gesturesEnabled && m3State.isVisible,
                    startDragImmediately = m3State.isAnimationRunning,
                    onDragStopped = { settleToDismiss(it) },
                ).semantics {
                    paneTitle = bottomSheetPaneTitle
                    traversalIndex = 0f
                }.consumeWindowInsets(WindowInsets(top = m3State.offset.toInt().coerceAtLeast(0)))
                .graphicsLayer {
                    val sheetOffset = m3State.anchoredDraggableState.offset
                    val sheetHeight = size.height
                    if (!sheetOffset.isNaN() && !sheetHeight.isNaN() && sheetHeight != 0f) {
                        val progress = predictiveBackProgress.value
                        scaleX = calculatePredictiveBackScaleX(progress)
                        scaleY = calculatePredictiveBackScaleY(progress)
                        transformOrigin = TransformOrigin(0.5f, (sheetOffset + sheetHeight) / sheetHeight)
                    }
                }.verticalScaleUp(m3State),
        shape = shape,
        color = containerColor,
        contentColor = contentColor,
        tonalElevation = tonalElevation,
        shadowElevation = shadowElevation,
    ) {
        Column(
            Modifier
                .fillMaxWidth()
                .windowInsetsPadding(contentWindowInsets())
                .graphicsLayer {
                    val progress = predictiveBackProgress.value
                    val predictiveBackScaleX = calculatePredictiveBackScaleX(progress)
                    val predictiveBackScaleY = calculatePredictiveBackScaleY(progress)

                    scaleY =
                        if (predictiveBackScaleY != 0f) {
                            predictiveBackScaleX / predictiveBackScaleY
                        } else {
                            1f
                        }
                    transformOrigin = PredictiveBackChildTransformOrigin
                }.verticalScaleDown(m3State),
        ) {
            if (dragHandle != null) {
                val collapseActionLabel = "收起弹层"
                val dismissActionLabel = "关闭弹层"
                val expandActionLabel = "展开弹层"
                Box(
                    modifier =
                        Modifier
                            .fillMaxWidth()
                            .semantics(mergeDescendants = true) {
                                if (gesturesEnabled) {
                                    with(m3State) {
                                        dismiss(dismissActionLabel) {
                                            animateToDismiss()
                                            true
                                        }
                                        if (currentValue == PartiallyExpanded) {
                                            expand(expandActionLabel) {
                                                scope.launch { m3State.expand() }
                                                true
                                            }
                                        } else if (hasPartiallyExpandedState) {
                                            collapse(collapseActionLabel) {
                                                scope.launch { partialExpand() }
                                                true
                                            }
                                        }
                                    }
                                }
                            },
                    contentAlignment = Alignment.Center,
                ) {
                    dragHandle()
                }
            }
            content()
        }
    }
}

private fun GraphicsLayerScope.calculatePredictiveBackScaleX(progress: Float): Float {
    val width = size.width
    return if (width.isNaN() || width == 0f) {
        1f
    } else {
        1f - lerp(0f, min(PredictiveBackMaxScaleXDistance.toPx(), width), progress) / width
    }
}

private fun GraphicsLayerScope.calculatePredictiveBackScaleY(progress: Float): Float {
    val height = size.height
    return if (height.isNaN() || height == 0f) {
        1f
    } else {
        1f - lerp(0f, min(PredictiveBackMaxScaleYDistance.toPx(), height), progress) / height
    }
}

private val PredictiveBackMaxScaleXDistance = 48.dp
private val PredictiveBackMaxScaleYDistance = 24.dp
private val PredictiveBackChildTransformOrigin = TransformOrigin(0.5f, 0f)

@Composable
private fun MyBottomSheetScrim(
    color: Color,
    onDismissRequest: () -> Unit,
    visible: Boolean,
    dismissEnabled: Boolean,
) {
    if (color.isSpecified) {
        val alpha by
            animateFloatAsState(
                targetValue = if (visible) 1f else 0f,
                animationSpec = AppTokens.effectsSpec(),
                label = "ScrimAlphaAnimation",
            )
        val closeSheet = "关闭弹层"
        val dismissSheet =
            if (dismissEnabled) {
                Modifier
                    .pointerInput(onDismissRequest) { detectTapGestures { onDismissRequest() } }
                    .semantics(mergeDescendants = true) {
                        traversalIndex = 1f
                        contentDescription = closeSheet
                        onClick {
                            onDismissRequest()
                            true
                        }
                    }
            } else {
                Modifier
            }
        Canvas(Modifier.fillMaxSize().then(dismissSheet)) {
            drawRect(color = color, alpha = alpha.coerceIn(0f, 1f))
        }
    }
}
