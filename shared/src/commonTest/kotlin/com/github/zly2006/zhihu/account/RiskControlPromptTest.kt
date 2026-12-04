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

import com.github.zly2006.zhihu.util.HttpStatusException
import io.ktor.http.HttpStatusCode
import io.ktor.http.Url
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class RiskControlPromptTest {
    @Test
    fun capturedAnticrawlBodyBecomesAVerificationPrompt() {
        val prompt = riskControl(
            HttpStatusCode.Forbidden,
            """{"error":{"need_login":true,"redirect":"https://www.zhihu.com/account/unhuman?type=S6E3V1&need_login=true&from=anticrawl","code":40352,"message":"系统监测到您的网络环境存在异常，为保证您的正常访问，请点击下方验证按钮进行验证。在您验证完成前，该提示将多次出现。"}}""",
        ).toRiskControlPrompt()

        assertEquals(
            "https://www.zhihu.com/account/unhuman?type=S6E3V1&need_login=true&from=anticrawl",
            prompt?.redirectUrl,
        )
        assertEquals(
            "系统监测到您的网络环境存在异常，为保证您的正常访问，请点击下方验证按钮进行验证。在您验证完成前，该提示将多次出现。",
            prompt?.message,
        )
    }

    @Test
    fun missingOrBlankRedirectFallsBackToTheOfficialVerificationPage() {
        val withoutRedirect = riskControl(
            HttpStatusCode.Forbidden,
            """{"error":{"need_login":true,"code":40352,"message":"需要验证"}}""",
        ).toRiskControlPrompt()
        val blankRedirect = riskControl(
            HttpStatusCode.Forbidden,
            """{"error":{"need_login":true,"redirect":"","code":40352,"message":"需要验证"}}""",
        ).toRiskControlPrompt()

        assertEquals(ZHIHU_RISK_CONTROL_URL, withoutRedirect?.redirectUrl)
        assertEquals(ZHIHU_RISK_CONTROL_URL, blankRedirect?.redirectUrl)
    }

    @Test
    fun expiredTicket401IsNotARiskControlPrompt() {
        assertNull(
            riskControl(
                HttpStatusCode.Unauthorized,
                """{"error":{"code":100,"message":"ERR_TICKET_NOT_EXIST"}}""",
            ).toRiskControlPrompt(),
        )
    }

    @Test
    fun ordinary403AndOtherNeedLoginCodesAreIgnored() {
        assertNull(
            riskControl(
                HttpStatusCode.Forbidden,
                """{"error":{"code":403,"need_login":true,"message":"forbidden"}}""",
            ).toRiskControlPrompt(),
        )
        assertNull(
            riskControl(
                HttpStatusCode.Forbidden,
                """{"error":{"code":40352,"need_login":false,"message":"需要验证"}}""",
            ).toRiskControlPrompt(),
        )
        assertNull(
            riskControl(
                HttpStatusCode.Forbidden,
                """{"error":{"code":40352,"message":"缺少 need_login"}}""",
            ).toRiskControlPrompt(),
        )
    }

    @Test
    fun malformedOrUnexpectedBodiesAreTreatedAsUnrelatedErrors() {
        assertNull(riskControl(HttpStatusCode.Forbidden, "").toRiskControlPrompt())
        assertNull(riskControl(HttpStatusCode.Forbidden, "<html>blocked</html>").toRiskControlPrompt())
        assertNull(riskControl(HttpStatusCode.Forbidden, """{"message":"no error field"}""").toRiskControlPrompt())
        assertNull(riskControl(HttpStatusCode.Forbidden, """{"error":"not-an-object"}""").toRiskControlPrompt())
    }

    private fun riskControl(
        status: HttpStatusCode,
        body: String,
    ): HttpStatusException = HttpStatusException(
        status = status,
        requestUrl = Url("https://api.zhihu.com/topstory/recommend"),
        bodyText = body,
    )
}
