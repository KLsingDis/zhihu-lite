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

import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.receiveAsFlow

private val loginNavigationRequests = Channel<Unit>(Channel.UNLIMITED)

internal val loginNavigationRequestFlow = loginNavigationRequests.receiveAsFlow()

fun requestLoginNavigation() {
    check(loginNavigationRequests.trySend(Unit).isSuccess) { "Login navigation is unavailable" }
}

/** 未登录写操作被拦截时的提示内容，[actionLabel] 是“赞同”“收藏”这类动作名。 */
data class LoginPromptRequest(
    val actionLabel: String,
)

private val loginPromptRequests = Channel<LoginPromptRequest>(Channel.UNLIMITED)

internal val loginPromptRequestFlow = loginPromptRequests.receiveAsFlow()

/**
 * 请求展示全局登录拦截弹层。页面只传动作名，弹层本身由 [com.github.zly2006.zhihu.ui.ZhihuMain] 统一宿主。
 */
fun requestLoginPrompt(actionLabel: String) {
    check(loginPromptRequests.trySend(LoginPromptRequest(actionLabel)).isSuccess) {
        "Login prompt is unavailable"
    }
}
