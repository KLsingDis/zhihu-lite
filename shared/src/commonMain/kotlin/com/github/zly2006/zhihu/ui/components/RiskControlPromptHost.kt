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

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.github.zly2006.zhihu.account.LoginRiskControlPane
import com.github.zly2006.zhihu.account.RiskControlPrompt
import com.github.zly2006.zhihu.account.ZhihuAccountStore
import com.github.zly2006.zhihu.account.isLoginRiskControlSupported
import com.github.zly2006.zhihu.account.rememberZhihuAccountStore
import com.github.zly2006.zhihu.account.riskControlPromptFlow
import com.github.zly2006.zhihu.navigation.requestLoginNavigation
import com.github.zly2006.zhihu.platform.PlatformBackHandler
import com.github.zly2006.zhihu.ui.primitives.Text
import kotlinx.coroutines.launch

/**
 * 全局「完成知乎验证」入口，挂在主壳根部，盖在导航与页面之上。
 *
 * 分页请求遇到 40352 且自动续期也失败时，由平台环境通过
 * [requestRiskControlPrompt][com.github.zly2006.zhihu.account.requestRiskControlPrompt]
 * 投递提示。这里先给知情选择，再按需打开知乎官方的真人验证页；验证过程中拿到的
 * Cookie 会合并回当前账号，避免用户完成验证后仍被旧凭据卡住。
 */
@Composable
fun RiskControlPromptHost() {
    val accountStore = rememberZhihuAccountStore()
    var prompt by remember { mutableStateOf<RiskControlPrompt?>(null) }
    var isVerifying by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        riskControlPromptFlow.collect { incoming ->
            // 用户正在验证页里操作时，其它页面的失败不应把验证页顶掉。
            if (!isVerifying) prompt = incoming
        }
    }

    val current = prompt ?: return
    PlatformBackHandler(enabled = isVerifying) {
        isVerifying = false
        prompt = null
    }
    if (isVerifying) {
        RiskControlVerificationScreen(
            prompt = current,
            accountStore = accountStore,
            onClose = {
                isVerifying = false
                prompt = null
            },
        )
    } else {
        AppAlertDialog(
            onDismissRequest = { prompt = null },
            title = { Text("需要完成知乎验证") },
            text = {
                Text(
                    "知乎要求先完成一次安全验证。完成验证后即可继续浏览；" +
                        "如果验证一直失败，可以重新登录。",
                )
            },
            confirmButton = {
                AppTextButton(
                    onClick = { isVerifying = true },
                    modifier = Modifier.testTag("risk_control_verify"),
                ) {
                    Text("去验证")
                }
            },
            dismissButton = {
                AppTextButton(
                    onClick = {
                        prompt = null
                        requestLoginNavigation()
                    },
                    modifier = Modifier.testTag("risk_control_relogin"),
                ) {
                    Text("重新登录")
                }
            },
        )
    }
}

@Composable
private fun RiskControlVerificationScreen(
    prompt: RiskControlPrompt,
    accountStore: ZhihuAccountStore,
    onClose: () -> Unit,
) {
    // 只取一次初始 Cookie：验证页自己维护后续状态，父级重组不该让它重新加载。
    val initialCookies = remember(prompt.redirectUrl) { accountStore.session.cookies.toMap() }
    // 验证过程中拿到的 Cookie 先暂存，点「完成」并校验身份通过后才写回账号。
    var stagedCookies by remember(prompt.redirectUrl) { mutableStateOf(initialCookies) }
    var isSaving by remember { mutableStateOf(false) }
    var failureMessage by remember { mutableStateOf<String?>(null) }
    val scope = rememberCoroutineScope()

    if (failureMessage != null) {
        AppAlertDialog(
            onDismissRequest = { failureMessage = null },
            title = { Text("验证尚未生效") },
            text = { Text(failureMessage.orEmpty()) },
            confirmButton = {
                AppTextButton(onClick = { failureMessage = null }) {
                    Text("知道了")
                }
            },
        )
    }

    AppScaffold(
        topBar = {
            AppTopAppBar(
                title = { Text("完成知乎验证") },
                actions = {
                    AppTextButton(
                        enabled = !isSaving,
                        onClick = {
                            if (isSaving) return@AppTextButton
                            if (!isLoginRiskControlSupported) {
                                onClose()
                                return@AppTextButton
                            }
                            if (stagedCookies == initialCookies) {
                                // 没有新 Cookie 说明验证页未完成或未产生变化，直接关闭不写账号。
                                onClose()
                                return@AppTextButton
                            }
                            isSaving = true
                            scope.launch {
                                val saved = runCatching {
                                    accountStore.saveVerifiedRiskControlCookies(stagedCookies)
                                }.getOrElse { false }
                                isSaving = false
                                if (saved) {
                                    onClose()
                                } else {
                                    failureMessage = "知乎还没有确认这次验证。请回到验证页重新完成，" +
                                        "成功后再点「完成」；仍然失败可以重新登录。"
                                }
                            }
                        },
                        modifier = Modifier.testTag("risk_control_done"),
                    ) {
                        Text(if (isSaving) "校验中" else "完成")
                    }
                },
            )
        },
    ) { padding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
        ) {
            if (isLoginRiskControlSupported) {
                LoginRiskControlPane(
                    url = prompt.redirectUrl,
                    cookies = initialCookies,
                    onCookiesChanged = { updated ->
                        if (updated.isNotEmpty()) {
                            stagedCookies = initialCookies + updated
                        }
                    },
                )
            } else {
                Text(
                    text = "当前被知乎风控，请过几个小时再试",
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(24.dp),
                    textAlign = TextAlign.Center,
                )
            }
        }
    }
}
