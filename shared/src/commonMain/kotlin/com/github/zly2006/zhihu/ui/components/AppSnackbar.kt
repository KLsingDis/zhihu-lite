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

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.SnackbarData
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import com.github.zly2006.zhihu.theme.AppTheme
import com.github.zly2006.zhihu.theme.AppTokens
import com.github.zly2006.zhihu.ui.primitives.Surface
import com.github.zly2006.zhihu.ui.primitives.Text
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * 「这也」提示条宿主（E14-d2 自建，plan §六 T4）。
 *
 * 队列力学保留 M3 [SnackbarHostState]（plan §六 T5 白名单）：showSnackbar 挂起、
 * 新提示顶掉旧提示、dismiss/performAction 语义不变。外观与进出场全换自有语言：
 * medium 圆角、surfaceContainerHigh 纸面、4dp 阴影，底部滑入淡入 / 快速滑出淡出。
 *
 * 超时自管：Short 4s、Long 10s、Indefinite 交给调用方（UndoMessageHostState 自有 5s job）。
 * [lastData] 留住最后一条数据供退场动画渲染，避免 dismiss 瞬间内容抽空。
 * 不做 swipe -dismiss、不放关闭图标：安静语言，提示条只承载消息与一个可选动作。
 */
@Composable
fun AppSnackbarHost(
    hostState: SnackbarHostState,
    modifier: Modifier = Modifier,
) {
    val currentData = hostState.currentSnackbarData
    var lastData by remember { mutableStateOf<SnackbarData?>(null) }
    LaunchedEffect(currentData) {
        if (currentData == null) return@LaunchedEffect
        lastData = currentData
        when (currentData.visuals.duration) {
            SnackbarDuration.Short -> delay(4_000)
            SnackbarDuration.Long -> delay(10_000)
            SnackbarDuration.Indefinite -> return@LaunchedEffect
        }
        currentData.dismiss()
    }
    AnimatedVisibility(
        visible = currentData != null,
        modifier = modifier,
        enter = slideInVertically(AppTokens.spatialSpec()) { it } + fadeIn(AppTokens.effectsSpec()),
        exit = slideOutVertically(AppTokens.fastSpatialSpec()) { it } + fadeOut(AppTokens.fastEffectsSpec()),
    ) {
        val data = currentData ?: lastData ?: return@AnimatedVisibility
        Surface(
            shape = AppTokens.shapes.medium,
            color = AppTheme.colors.surfaceContainerHigh,
            contentColor = AppTheme.colors.onSurface,
            shadowElevation = 4.dp,
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .defaultMinSize(minHeight = 48.dp)
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(Modifier.weight(1f)) {
                    Text(
                        data.visuals.message,
                        style = AppTheme.type.bodyMedium,
                    )
                }
                val actionLabel = data.visuals.actionLabel
                if (actionLabel != null) {
                    Text(
                        actionLabel,
                        style = AppTheme.type.labelLarge,
                        color = AppTheme.colors.primary,
                        modifier = Modifier
                            .clip(AppTokens.pill)
                            .clickable { data.performAction() }
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                    )
                }
            }
        }
    }
}

/**
 * 通用应用内消息宿主状态：不暴露 Material 3 类型给业务页。
 *
 * 与 [UndoMessageHostState] 相同的顶替策略：新消息立即取消旧 job 并 dismiss 当前条，
 * 不会像裸 SnackbarHostState 那样把新提示排在旧提示后面等待。
 */
class AppMessageHostState(
    private val scope: CoroutineScope,
    private val shortDurationMillis: Long = 4_000L,
    private val longDurationMillis: Long = 10_000L,
) {
    internal val snackbarHostState = SnackbarHostState()

    private var showJob: Job? = null

    fun show(message: String, long: Boolean = false) {
        showJob?.cancel()
        showJob = scope.launch {
            snackbarHostState.currentSnackbarData?.dismiss()
            coroutineScope {
                launch {
                    delay(if (long) longDurationMillis else shortDurationMillis)
                    snackbarHostState.currentSnackbarData?.dismiss()
                }
                snackbarHostState.showSnackbar(
                    message = message,
                    duration = SnackbarDuration.Indefinite,
                )
            }
        }
    }
}

@Composable
fun AppMessageHost(
    state: AppMessageHostState?,
    modifier: Modifier = Modifier,
) {
    if (state == null) return
    AppSnackbarHost(
        hostState = state.snackbarHostState,
        modifier = modifier,
    )
}
