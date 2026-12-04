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

package com.github.zly2006.zhihu.account

import com.github.zly2006.zhihu.data.ZhihuJson.json
import com.github.zly2006.zhihu.util.HttpStatusException
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive

// 知乎在 Cookie 过期或需要真人验证时返回 403 + 40352 + need_login。
private const val RISK_CONTROL_REQUIRED_CODE = 40352

/**
 * 一次需要真人介入的知乎风控验证。
 *
 * [redirectUrl] 是知乎给出的验证页地址；即使响应里没有该字段，也回退到
 * [ZHIHU_RISK_CONTROL_URL]，保证宿主始终有可打开的入口。
 */
data class RiskControlPrompt(
    val redirectUrl: String,
    val message: String,
)

// 同一时间只保留最新一条：多个页面同时失败时不应该排队弹出多个对话框。
private val riskControlPrompts = Channel<RiskControlPrompt>(Channel.CONFLATED)

internal val riskControlPromptFlow = riskControlPrompts.receiveAsFlow()

fun requestRiskControlPrompt(prompt: RiskControlPrompt) {
    riskControlPrompts.trySend(prompt)
}

/**
 * 从 40352 / need_login 响应中提取真人验证入口；普通 401、403 和业务错误返回 null。
 *
 * 解析失败一律视为与风控无关，避免把服务端异常页误报成验证要求。
 */
fun HttpStatusException.toRiskControlPrompt(): RiskControlPrompt? {
    if (status.value != 403) return null
    val error = runCatching {
        json
            .parseToJsonElement(bodyText)
            .jsonObject["error"]
            ?.jsonObject
    }.getOrNull() ?: return null
    if (error["code"]?.jsonPrimitive?.intOrNull != RISK_CONTROL_REQUIRED_CODE) return null
    if (error["need_login"]?.jsonPrimitive?.booleanOrNull != true) return null
    return RiskControlPrompt(
        redirectUrl = error["redirect"]?.jsonPrimitive?.content?.takeIf(String::isNotBlank)
            ?: ZHIHU_RISK_CONTROL_URL,
        message = error["message"]?.jsonPrimitive?.content?.takeIf(String::isNotBlank)
            ?: "知乎要求完成一次安全验证。",
    )
}
