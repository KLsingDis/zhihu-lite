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

package com.github.zly2006.zhihu.navigation

import androidx.compose.runtime.compositionLocalOf

/**
 * Navigator class that holds navigation callbacks
 */
data class Navigator(
    val onNavigate: (NavDestination) -> Unit,
    val onNavigateBack: () -> Unit,
    val onNavigateTopLevel: (TopLevelDestination) -> Unit = {},
    /**
     * 用目标替换当前栈顶页面，供回答上下切换使用。
     *
     * 为 null 时调用方退回「pop 后 push」，代价是两段转场（旧页先退回列表、再推入新页）。
     * 平台实现应把替换合并成一次导航操作，旧页退场与新页进场落在同一段转场里。
     */
    val onReplaceCurrent: ((NavDestination) -> Unit)? = null,
)

/**
 * CompositionLocal for navigation callbacks
 * Avoids passing onNavigate and onNavigateBack parameters through every function
 */
val LocalNavigator = compositionLocalOf<Navigator> {
    error("LocalNavigator not provided")
}
