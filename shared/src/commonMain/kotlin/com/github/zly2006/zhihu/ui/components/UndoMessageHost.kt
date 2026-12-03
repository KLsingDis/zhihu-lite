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

import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.runtime.Composable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * 带「撤销」动作的全局提示条。
 *
 * 屏蔽类操作需要「先生效、再给后悔机会」，所以这里统一管理 Snackbar：
 * [show] 展示时长为 [dismissDelayMillis] 的提示，用户点「撤销」才执行回调；
 * 超时或新提示顶掉旧提示时只做 dismiss，不执行回调。
 */
class UndoMessageHostState(
    private val scope: CoroutineScope,
    private val dismissDelayMillis: Long = 5_000L,
) {
    val snackbarHostState = SnackbarHostState()

    private var showJob: Job? = null

    fun show(
        message: String,
        actionLabel: String = "撤销",
        onAction: suspend () -> Unit = {},
    ) {
        showJob?.cancel()
        showJob = scope.launch {
            snackbarHostState.currentSnackbarData?.dismiss()
            coroutineScope {
                launch {
                    delay(dismissDelayMillis)
                    snackbarHostState.currentSnackbarData?.dismiss()
                }
                val result = snackbarHostState.showSnackbar(
                    message = message,
                    actionLabel = actionLabel,
                    duration = SnackbarDuration.Indefinite,
                )
                if (result == SnackbarResult.ActionPerformed) {
                    onAction()
                }
            }
        }
    }
}

val LocalUndoMessageHost = staticCompositionLocalOf<UndoMessageHostState?> { null }

@Composable
fun UndoMessageHost(
    state: UndoMessageHostState?,
    modifier: Modifier = Modifier,
) {
    if (state == null) return
    SnackbarHost(
        hostState = state.snackbarHostState,
        modifier = modifier,
    )
}
