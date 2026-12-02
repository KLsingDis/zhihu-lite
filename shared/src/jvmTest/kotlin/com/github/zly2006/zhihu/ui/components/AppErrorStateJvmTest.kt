/*
 * 知乎轻阅 - 基于 Zhihu++ 的二次开发版本。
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

import androidx.compose.foundation.layout.Column
import androidx.compose.material3.Text
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.runComposeUiTest
import com.github.zly2006.zhihu.theme.LocalUiStyle
import com.github.zly2006.zhihu.theme.ThemeManager
import com.github.zly2006.zhihu.theme.ThemeSnapshot
import com.github.zly2006.zhihu.theme.UiStyle
import com.github.zly2006.zhihu.theme.ZhihuTheme
import com.github.zly2006.zhihu.util.HttpStatusException
import com.github.zly2006.zhihu.util.toUserFacingError
import io.ktor.http.HttpStatusCode
import io.ktor.http.Url
import java.net.UnknownHostException
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * 错误态的渲染回归：断网与 502 必须渲染成中文文案，并提供可点击的重试。
 *
 * 这些断言跑在 JVM 的 Compose 渲染链路上（真实测量 + 绘制 + 语义树），
 * 不是为了替代设备上的整机验证，而是保证「文案映射到界面」这一步不再只有单测。
 */
@OptIn(ExperimentalTestApi::class)
class AppErrorStateJvmTest {
    @AfterTest
    fun tearDown() {
        ThemeManager.load(ThemeSnapshot())
    }

    private fun httpStatus(code: Int, description: String) = HttpStatusException(
        status = HttpStatusCode(code, description),
        requestUrl = Url("https://api.zhihu.com/topstory/recommend"),
        bodyText = "{\"error\":{\"message\":\"boom\"}}",
    )

    @Test
    fun offlineErrorState_rendersChineseCopyAndRetryInAllThreeStyles() = runComposeUiTest {
        var style by mutableStateOf(UiStyle.Material3)
        var retries by mutableIntStateOf(0)
        // 模拟断网：真实异常类型 + 真实英文消息，最终界面不允许出现英文原文
        val error = UnknownHostException("Unable to resolve host \"api.zhihu.com\"")
            .toUserFacingError("加载推荐流")

        setContent {
            ZhihuTheme {
                CompositionLocalProvider(LocalUiStyle provides style) {
                    AppErrorState(error = error, onRetry = { retries++ })
                }
            }
        }

        for (targetStyle in listOf(UiStyle.Material3, UiStyle.Miuix, UiStyle.LiquidGlass)) {
            runOnIdle { style = targetStyle }
            waitForIdle()

            onNodeWithText("无法连接网络").assertIsDisplayed()
            onNodeWithText("请检查 Wi-Fi 或移动数据是否可用，然后重试。").assertIsDisplayed()
            // 英文原文默认折叠在详情里，主界面不能出现
            onNodeWithText("UnknownHostException", substring = true).assertDoesNotExist()
            onNodeWithText("重试").assertIsDisplayed()
        }

        onNodeWithText("重试").performClick()
        waitForIdle()
        assertEquals(1, retries, "重试按钮必须真的把点击传回调用方")

        // 展开详情后才允许看到原始异常类名，供用户排障
        onNodeWithText("查看详情").performClick()
        waitForIdle()
        onNodeWithText("UnknownHostException", substring = true).assertIsDisplayed()
    }

    @Test
    fun server502_rendersRetryableChineseMessage() = runComposeUiTest {
        var retries by mutableIntStateOf(0)
        val error = httpStatus(502, "Bad Gateway").toUserFacingError("加载推荐流")

        setContent {
            ZhihuTheme {
                AppErrorState(error = error, onRetry = { retries++ })
            }
        }

        onNodeWithText("知乎服务器出错").assertIsDisplayed()
        onNodeWithText("服务端返回 502，通常过一会就好。").assertIsDisplayed()
        onNodeWithText("重试").assertIsDisplayed().performClick()
        waitForIdle()
        assertEquals(1, retries)
    }

    @Test
    fun offlineBanner_sitsAboveExistingContentAndRetries() = runComposeUiTest {
        var retries by mutableIntStateOf(0)

        // 与 UserFacingError 的类名判定保持一致：弱网超时不会误报成断网
        class SocketTimeoutException : Exception("Read timed out")

        setContent {
            ZhihuTheme {
                Column {
                    AppOfflineBanner(
                        error = SocketTimeoutException().toUserFacingError("刷新推荐流"),
                        onRetry = { retries++ },
                    )
                    Text("已有内容", modifier = Modifier.testTag("existing_content"))
                }
            }
        }

        // 横幅与已有内容必须同时可见：断网时不能把列表整页顶掉
        onNodeWithText("请求超时 · 网络响应太慢，请检查网络或代理后重试。").assertIsDisplayed()
        onNodeWithTag("existing_content").assertIsDisplayed()

        onNodeWithText("重试").performClick()
        waitForIdle()
        assertEquals(1, retries)
    }
}
