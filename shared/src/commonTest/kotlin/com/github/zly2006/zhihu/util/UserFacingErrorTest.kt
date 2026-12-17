/*
 * 这也 - 基于 Zhihu++ 的二次开发版本。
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

package com.github.zly2006.zhihu.util

import com.github.zly2006.zhihu.editor.UnknownImageFormatException
import com.github.zly2006.zhihu.viewmodel.EmptyResponseException
import io.ktor.http.HttpStatusCode
import io.ktor.http.Url
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class UserFacingErrorTest {
    private fun httpStatus(code: Int, description: String = "test") = HttpStatusException(
        status = HttpStatusCode(code, description),
        requestUrl = Url("https://www.zhihu.com/api/v4/feed/topstory"),
        bodyText = "{\"error\":{\"message\":\"boom\"}}",
    )

    @Test
    fun mapsUnauthorizedToNeedLogin() {
        val error = httpStatus(401, "Unauthorized").toUserFacingError("加载推荐")

        assertEquals(UserFacingErrorKind.NeedLogin, error.kind)
        assertEquals("登录已过期", error.title)
        assertTrue(error.message.contains("重新登录"))
        // 原始异常信息只进详情，不能污染主文案
        assertTrue(error.detail!!.contains("场景：加载推荐"))
    }

    @Test
    fun mapsForbiddenToRiskControl() {
        val error = httpStatus(403, "Forbidden").toUserFacingError()

        assertEquals(UserFacingErrorKind.Forbidden, error.kind)
        assertTrue(error.message.contains("风控"))
    }

    @Test
    fun mapsNotFoundAsNotRetryable() {
        val error = httpStatus(404, "Not Found").toUserFacingError()

        assertEquals(UserFacingErrorKind.NotFound, error.kind)
        assertFalse(error.retryable)
    }

    @Test
    fun mapsServerError() {
        val error = httpStatus(502, "Bad Gateway").toUserFacingError()

        assertEquals(UserFacingErrorKind.ServerError, error.kind)
        assertTrue(error.message.contains("502"))
        // 5xx 不是断网，整页错误态比离线横幅更合适
        assertFalse(error.isConnectivityIssue)
    }

    @Test
    fun mapsTimeoutByClassName() {
        class HttpRequestTimeoutException : Exception("timeout")

        val error = HttpRequestTimeoutException().toUserFacingError()

        assertEquals(UserFacingErrorKind.Timeout, error.kind)
        assertEquals("请求超时", error.title)
        assertTrue(error.isConnectivityIssue)
    }

    @Test
    fun mapsUnknownHostToNoNetwork() {
        class UnknownHostException : Exception("Unable to resolve host \"www.zhihu.com\"")

        val error = UnknownHostException().toUserFacingError()

        assertEquals(UserFacingErrorKind.NoNetwork, error.kind)
        assertEquals("无法连接网络", error.title)
    }

    @Test
    fun mapsEnglishMessageToChineseInsteadOfLeakingIt() {
        val error = IllegalStateException("Connection refused: connect").toUserFacingError()

        assertEquals(UserFacingErrorKind.NoNetwork, error.kind)
        // 主文案必须是中文，英文原文只能出现在详情里
        assertFalse(error.toSingleLine().contains("Connection refused"))
        assertTrue(error.detail!!.contains("IllegalStateException"))
    }

    @Test
    fun mapsEmptyResponseToBadResponse() {
        val error = EmptyResponseException("响应里缺少 data 字段").toUserFacingError()

        assertEquals(UserFacingErrorKind.BadResponse, error.kind)
        assertEquals("数据格式异常", error.title)
    }

    @Test
    fun wrapsCauseChain() {
        class UnknownHostException : Exception("Unable to resolve host")
        val root = UnknownHostException()
        val wrapped = RuntimeException("call failed", root)

        val error = wrapped.toUserFacingError()

        assertEquals(UserFacingErrorKind.NoNetwork, error.kind)
    }

    @Test
    fun unknownErrorStillChinese() {
        val error = IllegalStateException("something odd").toUserFacingError("加载内容")

        assertEquals(UserFacingErrorKind.Unknown, error.kind)
        assertEquals("加载失败", error.title)
        assertTrue(error.message.none { it.code in 'a'.code..'z'.code })
    }

    @Test
    fun userReadableChineseExceptionKeepsChineseMessage() {
        val error = UnknownImageFormatException("无法识别图片格式").toUserFacingError()

        assertEquals("无法识别图片格式", error.toSingleLine())
        assertEquals("无法识别图片格式", error.message)
    }

    @Test
    fun userReadableExceptionWithEnglishMessageDoesNotLeakEnglish() {
        val error = UnknownImageFormatException("Connection refused").toUserFacingError()

        assertEquals(UserFacingErrorKind.NoNetwork, error.kind)
        assertFalse(error.toSingleLine().contains("Connection refused"))
    }

    @Test
    fun chineseIllegalStateMessageIsPreserved() {
        val error = IllegalStateException("无权删除").toUserFacingError()

        assertEquals("无权删除", error.toSingleLine())
        assertEquals("无权删除", error.message)
    }

    @Test
    fun toUserFacingMessageIsSingleLineChinese() {
        val text = IllegalStateException("socket closed").toUserFacingMessage()

        assertTrue(text.isNotBlank())
        assertTrue(text.none { it.code in 'a'.code..'z'.code })
    }
}
