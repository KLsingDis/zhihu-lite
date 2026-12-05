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

package com.github.zly2006.zhihu.viewmodel

import com.github.zly2006.zhihu.account.ZhihuAccountClient
import com.github.zly2006.zhihu.account.ZhihuAccountProfileSnapshot
import com.github.zly2006.zhihu.account.ZhihuAccountRepository
import com.github.zly2006.zhihu.account.ZhihuAccountSession
import com.github.zly2006.zhihu.account.ZhihuAccountSessionStore
import com.github.zly2006.zhihu.account.ZhihuAccountStore
import com.github.zly2006.zhihu.account.ZhihuRequestProfile
import com.github.zly2006.zhihu.account.accountHttpClientEngineForTesting
import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.http.headersOf
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlin.test.Test
import kotlin.test.assertEquals

class AuthenticatedFetchTest {
    @Test
    fun guestEnvironmentPrefersTheAuthenticatedClientForContentRequests() = runTest {
        var guestCalls = 0
        val requests = mutableListOf<String>()
        val engine = MockEngine { request ->
            requests += request.url.encodedPath
            respond(
                """{"id":"answer-1"}""",
                HttpStatusCode.OK,
                headersOf(HttpHeaders.ContentType, "application/json"),
            )
        }
        accountHttpClientEngineForTesting = engine
        val store = ZhihuAccountStore(
            ZhihuAccountRepository(InMemoryAccountSessionStore()).apply {
                save(
                    ZhihuAccountSession(
                        login = true,
                        username = "Alice",
                        profile = ZhihuAccountProfileSnapshot(id = "alice", name = "Alice"),
                        cookies = mutableMapOf("z_c0" to "saved-z-c0"),
                    ),
                )
            },
        )
        try {
            val environment = object : ZhihuApiEnvironment {
                override val accountClient: ZhihuAccountClient? = null
                override val authenticatedAccountClient: ZhihuAccountClient = store.client

                override suspend fun fetchJson(url: String, include: String): JsonObject {
                    guestCalls++
                    return buildJsonObject {}
                }

                override fun httpClient(profile: ZhihuRequestProfile): HttpClient = error("游客客户端不应被使用")

                override suspend fun handleFetchFailure(tag: String?, error: Exception) = Unit
            }

            val json = environment.fetchAuthenticatedJson(
                "https://www.zhihu.com/api/v4/answers/1",
                "content",
            )

            assertEquals("answer-1", json?.get("id")?.jsonPrimitive?.content)
            assertEquals(0, guestCalls)
            assertEquals(listOf("/api/v4/answers/1"), requests)
        } finally {
            store.close()
            accountHttpClientEngineForTesting = null
        }
    }
}

private class InMemoryAccountSessionStore(
    var text: String? = null,
) : ZhihuAccountSessionStore {
    override fun readText(): String? = text

    override fun writeText(text: String) {
        this.text = text
    }

    override fun delete() {
        text = null
    }
}
