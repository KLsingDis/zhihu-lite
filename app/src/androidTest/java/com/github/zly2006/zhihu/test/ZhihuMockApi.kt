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

package com.github.zly2006.zhihu.test

import com.github.zly2006.zhihu.account.accountHttpClientEngineForTesting
import com.github.zly2006.zhihu.account.replaceAndroidZhihuAccountStoreForTesting
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.MockRequestHandleScope
import io.ktor.client.engine.mock.respond
import io.ktor.client.request.HttpRequestData
import io.ktor.client.request.HttpResponseData
import io.ktor.http.ContentType
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpMethod
import io.ktor.http.HttpStatusCode
import io.ktor.http.headersOf
import io.ktor.utils.io.ByteReadChannel
import java.util.concurrent.CopyOnWriteArrayList

object ZhihuMockApi {
    data class RecordedRequest(
        val method: HttpMethod,
        val url: String,
    )

    private data class Route(
        val predicate: (HttpRequestData) -> Boolean,
        val responder: suspend MockRequestHandleScope.(HttpRequestData) -> HttpResponseData,
    )

    private val routes = CopyOnWriteArrayList<Route>()
    private val requests = CopyOnWriteArrayList<RecordedRequest>()
    private var enabled = true

    fun install(enabled: Boolean = true) {
        this.enabled = enabled
        if (!enabled) {
            replaceAndroidZhihuAccountStoreForTesting(null)
            accountHttpClientEngineForTesting = null
            routes.clear()
            requests.clear()
            return
        }
        if (accountHttpClientEngineForTesting == null) {
            replaceAndroidZhihuAccountStoreForTesting(null)
            accountHttpClientEngineForTesting = mockEngine()
        }
    }

    fun isEnabled(): Boolean = enabled

    fun reset() {
        if (!enabled) return
        routes.clear()
        requests.clear()
        installDefaultRoutes()
    }

    fun recordedRequests(): List<RecordedRequest> = requests.toList()

    fun requestCount(method: HttpMethod? = null, urlSubstring: String? = null): Int = requests.count { request ->
        (method == null || request.method == method) &&
            (urlSubstring == null || request.url.contains(urlSubstring))
    }

    fun mockJson(
        method: HttpMethod,
        url: String,
        body: String,
        status: HttpStatusCode = HttpStatusCode.OK,
        beforeRespond: suspend () -> Unit = {},
    ) {
        routes.add(
            0,
            Route(
                predicate = { request -> request.method == method && request.url.toString() == url },
                responder = {
                    beforeRespond()
                    jsonResponse(status, body)
                },
            ),
        )
    }

    fun mockJsonPrefix(
        method: HttpMethod,
        urlPrefix: String,
        body: String,
        status: HttpStatusCode = HttpStatusCode.OK,
    ) {
        routes.add(
            0,
            Route(
                predicate = { request -> request.method == method && request.url.toString().startsWith(urlPrefix) },
                responder = { jsonResponse(status, body) },
            ),
        )
    }

    private fun installDefaultRoutes() {
        val emptyFeedResponse =
            """
            {
              "data": [],
              "paging": {
                "is_end": true,
                "is_start": true,
                "totals": 0,
                "next": ""
              }
            }
            """.trimIndent()
        mockJson(
            method = HttpMethod.Get,
            url = "https://api.github.com/repos/KLsingDis/zhihu-lite/releases/latest",
            body =
                """
                {
                  "tag_name": "0.0.0",
                  "body": "",
                  "assets": [
                    {
                      "name": "zhihu-lite.apk",
                      "content_type": "application/vnd.android.package-archive",
                      "browser_download_url": "https://example.invalid/zhihu-lite.apk",
                      "digest": "sha256:0000000000000000000000000000000000000000000000000000000000000000"
                    }
                  ]
                }
                """.trimIndent(),
        )
        // 分页请求会把 include 拼到 URL 末尾，且 include 会随字段需求变化；按基础地址前缀匹配，
        // 避免新增 include 字段后默认路由失配、弹出「错误 404」调试弹窗遮住被测界面。
        listOf(
            "https://api.zhihu.com/topstory/recommend?",
            "https://www.zhihu.com/api/v3/feed/topstory/hot-lists/total?",
            "https://www.zhihu.com/api/v4/notifications/v2/recent?",
            "https://api.zhihu.com/unify-consumption/read_history?",
            "https://api.zhihu.com/moments_v3?",
            "https://www.zhihu.com/api/v3/moments?",
            "https://localhost?",
        ).forEach { urlPrefix ->
            mockJsonPrefix(
                method = HttpMethod.Get,
                urlPrefix = urlPrefix,
                body = emptyFeedResponse,
            )
        }
        mockJson(
            method = HttpMethod.Get,
            url = "https://api.zhihu.com/notifications/v3/message/v3?limit=20",
            body =
                """
                {
                  "head": [
                    {"type": "entry", "detail_title": "评论转发@", "unread_count": 0},
                    {"type": "entry", "detail_title": "赞同喜欢", "unread_count": 0},
                    {"type": "entry", "detail_title": "收藏了我", "unread_count": 0},
                    {"type": "entry", "detail_title": "关注订阅", "unread_count": 0}
                  ],
                  "data": []
                }
                """.trimIndent(),
        )
        listOf("comment", "like", "follow", "favlist_me").forEach { entry ->
            mockJson(
                method = HttpMethod.Get,
                url = "https://api.zhihu.com/notifications/v3/timeline/entry/$entry?limit=20",
                body = emptyFeedResponse,
            )
        }
        mockJson(
            method = HttpMethod.Get,
            url = "https://api.zhihu.com/moments/recent?type=raw",
            body = """{"data":[]}""",
        )
        mockJson(
            method = HttpMethod.Get,
            url = "https://www.zhihu.com/api/v4/me",
            body =
                """
                {
                  "id": "android-test-user-id",
                  "url": "https://www.zhihu.com/people/android-test-user",
                  "user_type": "people",
                  "url_token": "android-test-user",
                  "name": "AndroidTestUser",
                  "headline": "androidTest mocked /me",
                  "avatar_url": ""
                }
                """.trimIndent(),
        )
        mockJson(
            method = HttpMethod.Get,
            url = "https://www.zhihu.com/api/v4/search/hot_search",
            body = """{"hot_search_queries":[]}""",
        )
        mockJson(
            method = HttpMethod.Post,
            url = "https://www.zhihu.com/api/v4/read_history/add",
            body = """{}""",
        )
        mockJson(
            method = HttpMethod.Post,
            url = "https://www.zhihu.com/lastread/touch",
            body = """{}""",
        )
        mockJsonPrefix(
            method = HttpMethod.Post,
            urlPrefix = "https://www.zhihu.com/api/v4/notifications/",
            body = """{}""",
        )
    }

    private suspend fun MockRequestHandleScope.jsonResponse(
        status: HttpStatusCode,
        body: String,
    ) = respond(
        content = ByteReadChannel(body),
        status = status,
        headers = headersOf(HttpHeaders.ContentType, ContentType.Application.Json.toString()),
    )

    private fun mockEngine() = MockEngine { request ->
        requests += RecordedRequest(request.method, request.url.toString())
        val route = routes.firstOrNull { it.predicate(request) }
        if (route != null) {
            route.responder(this, request)
        } else {
            jsonResponse(
                status = HttpStatusCode.NotFound,
                body = """{"error":"No mock route registered","url":"${request.url}","method":"${request.method.value}"}""",
            )
        }
    }
}
