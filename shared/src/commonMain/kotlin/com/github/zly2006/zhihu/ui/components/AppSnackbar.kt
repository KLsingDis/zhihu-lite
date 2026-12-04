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
import androidx.compose.material3.MaterialTheme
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
import com.github.zly2006.zhihu.theme.AppTokens
import com.github.zly2006.zhihu.ui.primitives.Surface
import com.github.zly2006.zhihu.ui.primitives.Text
import kotlinx.coroutines.delay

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
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
            contentColor = MaterialTheme.colorScheme.onSurface,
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
                        style = MaterialTheme.typography.bodyMedium,
                    )
                }
                val actionLabel = data.visuals.actionLabel
                if (actionLabel != null) {
                    Text(
                        actionLabel,
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary,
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
