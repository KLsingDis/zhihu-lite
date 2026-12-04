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

@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)

package com.github.zly2006.zhihu.ui.components

import androidx.compose.material3.ModalBottomSheetProperties
import androidx.compose.material3.SheetState
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.remember

/**
 * 「这也」底部弹层状态，替代 M3 `SheetState`。
 *
 * 拖拽锚点、嵌套滚动与 predictive back 的力学仍由 M3 实现（说明见
 * `MyModalBottomSheet.kt` 文件头），这里只把业务层会用到的状态与动作换成自有类型：
 * 业务文件不再需要 `@OptIn(ExperimentalMaterial3Api::class)`，也不再 import
 * `material3` 的弹层 API。[m3State] 是模块内实现细节。
 */
@Stable
class AppSheetState internal constructor(
    internal val m3State: SheetState,
) {
    val isVisible: Boolean
        get() = m3State.isVisible

    val hasExpandedState: Boolean
        get() = m3State.hasExpandedState

    fun requireOffset(): Float = m3State.requireOffset()

    suspend fun show() {
        m3State.show()
    }

    suspend fun hide() {
        m3State.hide()
    }
}

/** 创建 [AppSheetState]；`skipPartiallyExpanded` 语义与 M3 同名参数一致。 */
@Composable
fun rememberAppModalBottomSheetState(
    skipPartiallyExpanded: Boolean = false,
): AppSheetState {
    val state = rememberModalBottomSheetState(skipPartiallyExpanded = skipPartiallyExpanded)
    return remember(state) { AppSheetState(state) }
}

/**
 * 弹层关闭行为，替代 M3 `ModalBottomSheetProperties`。
 *
 * 两个字段与 M3 同名同义，默认值也对齐 M3：返回键与点击遮罩都能关闭弹层。
 */
@Immutable
data class AppModalBottomSheetProperties(
    val shouldDismissOnBackPress: Boolean = true,
    val shouldDismissOnClickOutside: Boolean = true,
)

/** 平台 dialog 仍由 M3 承载，只在调用点转换，见 `MyModalBottomSheet.kt`。 */
internal fun AppModalBottomSheetProperties.toPlatform(): ModalBottomSheetProperties =
    ModalBottomSheetProperties(
        shouldDismissOnBackPress = shouldDismissOnBackPress,
        shouldDismissOnClickOutside = shouldDismissOnClickOutside,
    )
