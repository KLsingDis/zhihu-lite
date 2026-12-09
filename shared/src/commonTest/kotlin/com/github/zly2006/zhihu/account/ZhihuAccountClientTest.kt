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

import com.github.zly2006.zhihu.data.CAPTURED_INVALID_REFRESH_BODY
import com.github.zly2006.zhihu.util.HttpStatusException
import com.github.zly2006.zhihu.util.raiseForStatus
import io.ktor.client.engine.HttpClientEngine
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.client.request.get
import io.ktor.client.request.post
import io.ktor.client.statement.bodyAsText
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.http.headersOf
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNotSame
import kotlin.test.assertNull
import kotlin.test.assertSame
import kotlin.test.assertTrue
import kotlin.time.Clock
import kotlin.time.Duration.Companion.days

class ZhihuAccountClientTest {
    @Test
    fun rejectedCapturedRefreshTokenDoesNotOverwriteTheSavedSession() = runTest {
        withAccountEngine(
            MockEngine {
                respond(CAPTURED_INVALID_REFRESH_BODY, HttpStatusCode.BadRequest, headersOf(HttpHeaders.ContentType, "application/json"))
            },
        ) {
            val original = ZhihuAccountSession(
                login = true,
                username = "Captured User",
                profile = ZhihuAccountProfileSnapshot(id = "captured-person", name = "Captured User"),
                cookies = mutableMapOf("z_c0" to "expired-cookie", "d_c0" to "captured-device-cookie"),
                mobileAccessToken = "expired-access-token",
                mobileRefreshToken = "rejected-refresh-token",
                mobileTokenExpiresAt = 1_793_756_790L,
            )
            val repository = ZhihuAccountRepository(ClientInMemoryAccountSessionStore()).apply { save(original) }
            val store = ZhihuAccountStore(repository)
            try {
                assertFailsWith<IllegalStateException> { store.refreshCredentials(force = true) }
                assertEquals(original, repository.load())
            } finally {
                store.close()
            }
        }
    }

    @Test
    fun sameIdentitySessionRefreshKeepsTheBoundClient() = runTest {
        withAccountEngine(emptyMockEngine()) {
            val repository = ZhihuAccountRepository(ClientInMemoryAccountSessionStore()).apply {
                save(
                    ZhihuAccountSession(
                        login = true,
                        username = "alice",
                        cookies = mutableMapOf("d_c0" to "old-dc0"),
                    ),
                )
            }
            val accountData = ZhihuAccountStore(repository)
            val firstClient = accountData.client
            val nextSession = ZhihuAccountSession(
                login = true,
                username = "alice",
                cookies = mutableMapOf("d_c0" to "new-dc0"),
            )

            accountData.save(nextSession)

            assertEquals(nextSession.username, accountData.session.username)
            assertEquals(nextSession.username, accountData.client.load().username)
            assertSame(firstClient, accountData.client)
            accountData.close()
        }
    }

    @Test
    fun cookieChangesPersistTheBoundSessionWithoutCreatingAnotherState() = runTest {
        val store = ClientInMemoryAccountSessionStore()
        val repository = ZhihuAccountRepository(store)
        repository.save(
            ZhihuAccountSession(
                login = true,
                username = "alice",
                cookies = mutableMapOf("z_c0" to "old-token"),
            ),
        )
        withAccountEngine(
            MockEngine {
                respond(
                    content = "{}",
                    status = HttpStatusCode.OK,
                    headers = headersOf(HttpHeaders.SetCookie, "z_c0=new-token; Path=/"),
                )
            },
        ) {
            val accountData = ZhihuAccountStore(repository)
            val session = accountData.session
            val client = accountData.client

            client.httpClient().get("https://www.zhihu.com/")

            assertNotSame(session, accountData.session)
            assertSame(client, accountData.client)
            assertEquals("new-token", accountData.session.cookies["z_c0"])
            assertEquals("new-token", repository.load().cookies["z_c0"])
            accountData.close()
        }
    }

    @Test
    fun profileRefreshKeepsClientAndPreservesMobileTokens() = runTest {
        val repository = ZhihuAccountRepository(ClientInMemoryAccountSessionStore())
        repository.save(
            ZhihuAccountSession(
                login = true,
                cookies = mutableMapOf("z_c0" to "token"),
                mobileAccessToken = "access",
                mobileRefreshToken = "refresh",
                mobileTokenType = "bearer",
                mobileTokenExpiresAt = 1234,
            ),
        )
        withAccountEngine(
            MockEngine {
                respond(
                    content = """{"id":"1","name":"alice","url_token":"alice","user_type":"people"}""",
                    status = HttpStatusCode.OK,
                    headers = headersOf(HttpHeaders.ContentType, "application/json"),
                )
            },
        ) {
            val accountData = ZhihuAccountStore(repository)
            val oldClient = accountData.client

            val refreshed = accountData.client.refreshAndSaveProfile()

            assertEquals("access", refreshed?.mobileAccessToken)
            assertEquals("refresh", accountData.session.mobileRefreshToken)
            assertSame(oldClient, accountData.client)
            accountData.close()
        }
    }

    @Test
    fun mobileLoginVerifiesProfileAndAtomicallyReplacesSessionAndClient() = runTest {
        val store = ClientInMemoryAccountSessionStore()
        val repository = ZhihuAccountRepository(store)
        withAccountEngine(
            MockEngine { request ->
                assertEquals("/api/v4/me", request.url.encodedPath)
                respond(
                    content = """{"id":"1","name":"alice","url_token":"alice","user_type":"people"}""",
                    status = HttpStatusCode.OK,
                    headers = headersOf(HttpHeaders.ContentType, "application/json"),
                )
            },
        ) {
            val accountData = ZhihuAccountStore(repository)
            val oldClient = accountData.client

            val verified = accountData.login(
                ZhihuMobileLoginToken(
                    accessToken = "mobile-access",
                    refreshToken = "mobile-refresh",
                    tokenType = "bearer",
                    expiresAt = 1_700_003_600L,
                    cookies = mapOf(
                        "q_c0" to "q-cookie",
                        "z_c0" to "z-cookie",
                        "d_c0" to "device-cookie",
                    ),
                ),
            )

            assertEquals(true, verified)
            assertEquals(1, store.writeCount)
            assertEquals("alice", accountData.session.username)
            assertEquals("z-cookie", accountData.session.cookies["z_c0"])
            assertEquals("device-cookie", accountData.session.cookies["d_c0"])
            assertEquals("mobile-access", accountData.session.mobileAccessToken)
            assertEquals("mobile-refresh", accountData.session.mobileRefreshToken)
            assertNotSame(oldClient, accountData.client)
            assertSame(accountData.session, accountData.client.load())
            accountData.close()
        }
    }

    @Test
    fun logoutDestroysTheBoundClientAndPublishesOneGuestSession() = runTest {
        withAccountEngine(
            MockEngine {
                respond(
                    content = """{"id":"bob","name":"Bob","url_token":"bob","user_type":"people"}""",
                    status = HttpStatusCode.OK,
                    headers = headersOf(HttpHeaders.ContentType, "application/json"),
                )
            },
        ) {
            val repository = ZhihuAccountRepository(ClientInMemoryAccountSessionStore()).apply {
                save(
                    ZhihuAccountSession(
                        login = true,
                        username = "alice",
                        cookies = mutableMapOf("z_c0" to "token"),
                    ),
                )
            }
            val accountData = ZhihuAccountStore(repository)
            val signedInClient = accountData.client

            accountData.clear()

            assertEquals(false, accountData.session.login)
            assertSame(accountData.session, accountData.client.load())
            assertNotSame(signedInClient, accountData.client)
            accountData.close()
        }
    }

    @Test
    fun logoutKeepsTheDeviceCookieForGuestRequests() = runTest {
        withAccountEngine(emptyMockEngine()) {
            val repository = ZhihuAccountRepository(ClientInMemoryAccountSessionStore()).apply {
                save(
                    ZhihuAccountSession(
                        login = true,
                        username = "alice",
                        cookies = mutableMapOf("z_c0" to "token", "d_c0" to "device-cookie"),
                    ),
                )
            }
            val accountData = ZhihuAccountStore(repository)

            accountData.clear()

            assertEquals(mapOf("d_c0" to "device-cookie"), accountData.session.cookies)
            assertEquals(mapOf("d_c0" to "device-cookie"), repository.load().cookies)
            assertEquals(mapOf("d_c0" to "device-cookie"), accountData.client.load().cookies)
            accountData.close()
        }
    }

    @Test
    fun switchingSavedAccountsReplacesClientAndPreservesBothSessions() = runTest {
        val alice = ZhihuAccountSession(login = true, username = "alice")
        val bob = ZhihuAccountSession(login = true, username = "bob")
        val repository = ZhihuAccountRepository(ClientInMemoryAccountSessionStore()).apply {
            saveAccounts(
                ZhihuAccounts(
                    activeAccountId = "alice",
                    accounts = listOf(ZhihuSavedAccount("alice", alice), ZhihuSavedAccount("bob", bob)),
                ),
            )
        }
        withAccountEngine(
            MockEngine {
                respond(
                    content = """{"id":"bob","name":"Bob","url_token":"bob","user_type":"people"}""",
                    status = HttpStatusCode.OK,
                    headers = headersOf(HttpHeaders.ContentType, "application/json"),
                )
            },
        ) {
            val accountStore = ZhihuAccountStore(repository)
            val aliceClient = accountStore.client

            accountStore.switchAccount("bob")

            assertEquals("bob", accountStore.session.profile?.id)
            assertEquals(alice, accountStore.accounts.first().session)
            assertEquals(
                "bob",
                accountStore.accounts
                    .last()
                    .session.profile
                    ?.id,
            )
            assertNotSame(aliceClient, accountStore.client)
            assertSame(accountStore.session, accountStore.client.load())
            accountStore.close()
        }
    }

    @Test
    fun expiredSavedAccountDoesNotReplaceTheCurrentSessionOrClient() = runTest {
        val alice = ZhihuAccountSession(login = true, username = "alice")
        val bob = ZhihuAccountSession(login = true, username = "bob")
        val repository = ZhihuAccountRepository(ClientInMemoryAccountSessionStore()).apply {
            saveAccounts(
                ZhihuAccounts(
                    activeAccountId = "alice",
                    accounts = listOf(ZhihuSavedAccount("alice", alice), ZhihuSavedAccount("bob", bob)),
                ),
            )
        }
        withAccountEngine(
            MockEngine {
                respond(
                    content = "unauthorized",
                    status = HttpStatusCode.Unauthorized,
                    headers = headersOf(HttpHeaders.ContentType, "text/plain"),
                )
            },
        ) {
            val accountStore = ZhihuAccountStore(repository)
            val client = accountStore.client

            assertEquals(false, accountStore.switchAccount("bob"))
            assertEquals(alice, accountStore.session)
            assertSame(client, accountStore.client)
            accountStore.close()
        }
    }

    @Test
    fun logoutCurrentSavedAccountSelectsTheNextOne() = runTest {
        val alice = ZhihuAccountSession(login = true, username = "alice")
        val bob = ZhihuAccountSession(login = true, username = "bob")
        val repository = ZhihuAccountRepository(ClientInMemoryAccountSessionStore()).apply {
            saveAccounts(
                ZhihuAccounts(
                    activeAccountId = "alice",
                    accounts = listOf(ZhihuSavedAccount("alice", alice), ZhihuSavedAccount("bob", bob)),
                ),
            )
        }
        withAccountEngine(emptyMockEngine()) {
            val accountStore = ZhihuAccountStore(repository)

            accountStore.clear()

            assertEquals(bob, accountStore.session)
            assertEquals(listOf("bob"), accountStore.accounts.map { it.id })
            accountStore.close()
        }
    }

    @Test
    fun loginAddsAndSelectsAnIndependentAccountWithoutOverwritingCurrent() = runTest {
        val alice = ZhihuAccountSession(
            login = true,
            username = "alice",
            profile = ZhihuAccountProfileSnapshot(id = "alice", name = "Alice"),
        )
        val repository = ZhihuAccountRepository(ClientInMemoryAccountSessionStore()).apply { save(alice) }
        withAccountEngine(
            MockEngine {
                respond(
                    content = """{"id":"bob","name":"Bob","url_token":"bob","user_type":"people"}""",
                    status = HttpStatusCode.OK,
                    headers = headersOf(HttpHeaders.ContentType, "application/json"),
                )
            },
        ) {
            val accountStore = ZhihuAccountStore(repository)

            val loggedIn = accountStore.login(mutableMapOf("z_c0" to "bob-token"))

            assertEquals(true, loggedIn)
            assertEquals("bob", accountStore.session.profile?.id)
            assertEquals(listOf("alice", "bob"), accountStore.accounts.map { it.id })
            assertEquals(
                "alice",
                accountStore.accounts
                    .first()
                    .session.profile
                    ?.id,
            )
            accountStore.close()
        }
    }

    @Test
    fun resolvingCommentIdentityKeepsTheGlobalAccountAndSourceCookies() = runTest {
        val source = ZhihuAccountSession(
            login = true,
            username = "main",
            profile = ZhihuAccountProfileSnapshot(id = "main", name = "Main"),
            cookies = mutableMapOf("z_c0" to "main-cookie", "d_c0" to "device-cookie"),
            mobileAccessToken = "main-access",
        )
        val storage = ClientInMemoryAccountSessionStore()
        val repository = ZhihuAccountRepository(storage).apply { save(source) }
        withAccountEngine(
            MockEngine { request ->
                assertEquals("/people/self", request.url.encodedPath)
                assertEquals("bearer alias-access", request.headers[HttpHeaders.Authorization])
                val cookie = request.headers[HttpHeaders.Cookie].orEmpty()
                kotlin.test.assertTrue("z_c0=alias-cookie" in cookie)
                kotlin.test.assertFalse("main-cookie" in cookie)
                respond(
                    content = """{"id":"alias","name":"Alias","url_token":"alias","avatar_url":"https://example.invalid/alias.png"}""",
                    status = HttpStatusCode.OK,
                    headers = headersOf(HttpHeaders.ContentType, "application/json"),
                )
            },
        ) {
            val store = ZhihuAccountStore(repository)
            try {
                val result = source.resolveIdentityChange(
                    """{"access_token":"alias-access","refresh_token":"alias-refresh","cookie":{"z_c0":"alias-cookie"}}""",
                    expectedAccountId = "alias",
                )
                assertEquals("alias", result.session.profile?.id)
                assertEquals("https://example.invalid/alias.png", result.session.profile?.avatarUrl)
                assertEquals("alias-refresh", result.session.mobileRefreshToken)
                assertEquals("alias-cookie", result.session.cookies["z_c0"])
                assertEquals("device-cookie", result.session.cookies["d_c0"])
                assertEquals(source, store.session)
                assertEquals(source, repository.load())
                assertEquals("main-cookie", source.cookies["z_c0"])
                assertEquals(1, storage.writeCount)
                assertFailsWith<IllegalStateException> {
                    source.resolveIdentityChange(
                        """{"access_token":"alias-access","cookie":{"z_c0":"alias-cookie"}}""",
                        expectedAccountId = "different-person",
                    )
                }
                assertEquals(source, store.session)
                assertEquals(1, storage.writeCount)
            } finally {
                store.close()
            }
        }
    }

    @Test
    fun temporaryCommentIdentityRestoresTheSourceEvenWhenSendingFails() = runTest {
        val source = ZhihuAccountSession(
            login = true,
            username = "Main",
            profile = ZhihuAccountProfileSnapshot(id = "main", name = "Main"),
            cookies = mutableMapOf("z_c0" to "main-cookie"),
        )
        val repository = ZhihuAccountRepository(ClientInMemoryAccountSessionStore()).apply { save(source) }
        val targets = mutableListOf<String>()
        withAccountEngine(
            MockEngine { request ->
                assertEquals("/account/switch", request.url.encodedPath)
                val target = if (targets.isEmpty()) "alias" else "main"
                targets += target
                respond(
                    """{"uid":"$target","access_token":"$target-access","refresh_token":"$target-refresh","cookie":{"z_c0":"$target-new-cookie"}}""",
                    HttpStatusCode.OK,
                    headersOf(HttpHeaders.ContentType, "application/json"),
                )
            },
        ) {
            val store = ZhihuAccountStore(repository)
            val originalClient = store.client
            try {
                val failure = assertFailsWith<IllegalStateException> {
                    store.withCommentIdentity("main", ZhihuAccountProfileSnapshot(id = "alias", name = "Alias")) { selected ->
                        assertEquals("alias", selected.profile?.id)
                        assertEquals("main", store.session.profile?.id)
                        assertEquals(
                            "alias",
                            repository
                                .loadAccounts()
                                .accounts
                                .single()
                                .pendingCommentIdentity
                                ?.profile
                                ?.id,
                        )
                        error("send failed")
                    }
                }
                assertEquals("send failed", failure.message)
                assertEquals(listOf("alias", "main"), targets)
                assertEquals("main", store.accountsState.value.activeAccountId)
                assertEquals("main", store.session.profile?.id)
                assertEquals("main-new-cookie", store.session.cookies["z_c0"])
                assertEquals("main-new-cookie", store.client.load().cookies["z_c0"])
                assertEquals(
                    null,
                    repository
                        .loadAccounts()
                        .accounts
                        .single()
                        .pendingCommentIdentity,
                )
                assertSame(originalClient, store.client)
            } finally {
                store.close()
            }
        }
    }

    @Test
    fun interruptedCommentIdentityIsRestoredBeforeTheNextAccountRequest() = runTest {
        val original = ZhihuAccountSession(
            login = true,
            username = "Main",
            profile = ZhihuAccountProfileSnapshot(id = "main", name = "Main"),
            cookies = mutableMapOf("z_c0" to "invalidated-main-cookie"),
        )
        val pending = original.copy(
            profile = ZhihuAccountProfileSnapshot(id = "alias", name = "Alias"),
            cookies = mutableMapOf("z_c0" to "alias-cookie"),
        )
        val repository = ZhihuAccountRepository(ClientInMemoryAccountSessionStore()).apply {
            saveAccounts(ZhihuAccounts("main", listOf(ZhihuSavedAccount("main", original, pending))))
        }
        val calls = mutableListOf<String>()
        withAccountEngine(
            MockEngine { request ->
                calls += request.url.encodedPath
                if (request.url.encodedPath == "/account/switch") {
                    kotlin.test.assertTrue("alias-cookie" in request.headers[HttpHeaders.Cookie].orEmpty())
                    respond(
                        """{"uid":"main","access_token":"restored-access","cookie":{"z_c0":"restored-main-cookie"}}""",
                        HttpStatusCode.OK,
                        headersOf(HttpHeaders.ContentType, "application/json"),
                    )
                } else {
                    kotlin.test.assertTrue("restored-main-cookie" in request.headers[HttpHeaders.Cookie].orEmpty())
                    respond("{}", HttpStatusCode.OK, headersOf(HttpHeaders.ContentType, "application/json"))
                }
            },
        ) {
            val store = ZhihuAccountStore(repository)
            try {
                store.client.get("https://www.zhihu.com/api/v4/me")
                assertEquals(listOf("/account/switch", "/api/v4/me"), calls)
                assertEquals("main", store.accountsState.value.activeAccountId)
                assertEquals(
                    null,
                    repository
                        .loadAccounts()
                        .accounts
                        .single()
                        .pendingCommentIdentity,
                )
                assertEquals("restored-main-cookie", repository.load().cookies["z_c0"])
            } finally {
                store.close()
            }
        }
    }

    @Test
    fun cookieExpiryReadsOnlyTheSignedTimestampSegment() {
        assertEquals(1_796_396_648L, zhihuCookieExpiresAt("2|1:0|10:1796396648|4:z_c0|2:ab|deadbeef"))
        assertEquals(1_796_396_648L, zhihuCookieExpiresAt("2|1:0|10:1796396648|4:q_c0|2:ab|deadbeef"))
        assertNull(zhihuCookieExpiresAt("AC1jqXyZ|1796396648"))
        assertNull(zhihuCookieExpiresAt("2|1:0|10:not-a-number|4:z_c0|2:ab|deadbeef"))
        assertNull(zhihuCookieExpiresAt("garbage"))
        assertNull(zhihuCookieExpiresAt(null))
    }

    @Test
    fun startupRefreshUsesTheEarlierWebCookieExpiryWhenTheMobileTokenIsFresh() = runTest {
        val now = Clock.System.now().epochSeconds
        val webCookieExpiresAt = now + 3600
        var refreshRequests = 0
        withAccountEngine(
            MockEngine { request ->
                assertEquals("/api/account/prod/sign_in", request.url.encodedPath)
                refreshRequests++
                respond(
                    content = refreshBody("alice", now + 30.days.inWholeSeconds),
                    headers = headersOf(HttpHeaders.ContentType, "application/json"),
                )
            },
        ) {
            val store = ZhihuAccountStore(
                ZhihuAccountRepository(ClientInMemoryAccountSessionStore()).apply {
                    save(
                        ZhihuAccountSession(
                            login = true,
                            profile = ZhihuAccountProfileSnapshot(id = "alice", name = "Alice"),
                            cookies = mutableMapOf(
                                "z_c0" to "2|1:0|10:$webCookieExpiresAt|4:z_c0|2:ab|deadbeef",
                            ),
                            mobileAccessToken = "old-access",
                            mobileRefreshToken = "old-refresh",
                            mobileTokenExpiresAt = now + 30.days.inWholeSeconds,
                        ),
                    )
                },
            )
            try {
                assertEquals(true, store.refreshCredentials())
                assertEquals(1, refreshRequests)
                assertEquals("new-z-c0", store.session.cookies["z_c0"])
                assertEquals("new-refresh", store.session.mobileRefreshToken)
                assertEquals("alice", store.session.profile?.id)
            } finally {
                store.close()
            }
        }
    }

    @Test
    fun needLogin40352RenewsCredentialsAndRetriesTheGetOnce() = runTest {
        val now = Clock.System.now().epochSeconds
        val calls = mutableListOf<String>()
        withAccountEngine(
            MockEngine { request ->
                calls += "${request.method.value} ${request.url.encodedPath}"
                when (request.url.encodedPath) {
                    "/topstory/recommend" -> if (request.headers[HttpHeaders.Cookie].orEmpty().contains("z_c0=new-z-c0")) {
                        respond("""{"data":[]}""", HttpStatusCode.OK, headersOf(HttpHeaders.ContentType, "application/json"))
                    } else {
                        respond(CAPTURED_NEED_LOGIN_BODY, HttpStatusCode.Forbidden, headersOf(HttpHeaders.ContentType, "application/json"))
                    }

                    "/api/account/prod/sign_in" -> respond(
                        refreshBody("alice", now + 30.days.inWholeSeconds),
                        headers = headersOf(HttpHeaders.ContentType, "application/json"),
                    )

                    else -> error("Unrecorded request: ${request.method.value} ${request.url.encodedPath}")
                }
            },
        ) {
            val store = ZhihuAccountStore(
                ZhihuAccountRepository(ClientInMemoryAccountSessionStore()).apply {
                    save(
                        ZhihuAccountSession(
                            login = true,
                            profile = ZhihuAccountProfileSnapshot(id = "alice", name = "Alice"),
                            cookies = mutableMapOf("z_c0" to "old-z-c0"),
                            mobileAccessToken = "old-access",
                            mobileRefreshToken = "old-refresh",
                        ),
                    )
                },
            )
            try {
                val response = store.client.get("https://api.zhihu.com/topstory/recommend")
                assertEquals(HttpStatusCode.OK, response.status)
                assertEquals(
                    listOf("GET /topstory/recommend", "POST /api/account/prod/sign_in", "GET /topstory/recommend"),
                    calls,
                )
                assertEquals("new-z-c0", store.session.cookies["z_c0"])
                assertEquals("alice", store.session.profile?.id)
            } finally {
                store.close()
            }
        }
    }

    @Test
    fun needLogin40352WithoutMobileRefreshCredentialKeepsTheOriginalBody() = runTest {
        val calls = mutableListOf<String>()
        withAccountEngine(
            MockEngine { request ->
                calls += "${request.method.value} ${request.url.encodedPath}"
                respond(CAPTURED_NEED_LOGIN_BODY, HttpStatusCode.Forbidden, headersOf(HttpHeaders.ContentType, "application/json"))
            },
        ) {
            val store = ZhihuAccountStore(
                ZhihuAccountRepository(ClientInMemoryAccountSessionStore()).apply {
                    save(
                        ZhihuAccountSession(
                            login = true,
                            profile = ZhihuAccountProfileSnapshot(id = "alice", name = "Alice"),
                            cookies = mutableMapOf("z_c0" to "old-z-c0"),
                        ),
                    )
                },
            )
            try {
                val response = store.client.get("https://api.zhihu.com/topstory/recommend")
                assertEquals(HttpStatusCode.Forbidden, response.status)
                assertTrue(response.bodyAsText().contains("need_login"))
                assertEquals(listOf("GET /topstory/recommend"), calls)
            } finally {
                store.close()
            }
        }
    }

    @Test
    fun needLogin40352OnWriteIsNotRetried() = runTest {
        val calls = mutableListOf<String>()
        withAccountEngine(
            MockEngine { request ->
                calls += "${request.method.value} ${request.url.encodedPath}"
                respond(CAPTURED_NEED_LOGIN_BODY, HttpStatusCode.Forbidden, headersOf(HttpHeaders.ContentType, "application/json"))
            },
        ) {
            val store = ZhihuAccountStore(
                ZhihuAccountRepository(ClientInMemoryAccountSessionStore()).apply {
                    save(
                        ZhihuAccountSession(
                            login = true,
                            profile = ZhihuAccountProfileSnapshot(id = "alice", name = "Alice"),
                            cookies = mutableMapOf("z_c0" to "old-z-c0"),
                            mobileAccessToken = "old-access",
                            mobileRefreshToken = "old-refresh",
                        ),
                    )
                },
            )
            try {
                val response = store.client.post("https://www.zhihu.com/api/v4/answers")
                assertEquals(HttpStatusCode.Forbidden, response.status)
                assertEquals(listOf("POST /api/v4/answers"), calls)
            } finally {
                store.close()
            }
        }
    }

    @Test
    fun needLogin40352AfterRefreshIsRaisedWithoutAnotherRefresh() = runTest {
        val calls = mutableListOf<String>()
        withAccountEngine(
            MockEngine { request ->
                calls += "${request.method.value} ${request.url.encodedPath}"
                when (request.url.encodedPath) {
                    "/api/account/prod/sign_in" -> respond(
                        refreshBody("alice", Clock.System.now().epochSeconds + 30.days.inWholeSeconds),
                        headers = headersOf(HttpHeaders.ContentType, "application/json"),
                    )

                    else -> respond(CAPTURED_NEED_LOGIN_BODY, HttpStatusCode.Forbidden, headersOf(HttpHeaders.ContentType, "application/json"))
                }
            },
        ) {
            val store = ZhihuAccountStore(
                ZhihuAccountRepository(ClientInMemoryAccountSessionStore()).apply {
                    save(
                        ZhihuAccountSession(
                            login = true,
                            profile = ZhihuAccountProfileSnapshot(id = "alice", name = "Alice"),
                            cookies = mutableMapOf("z_c0" to "old-z-c0"),
                            mobileAccessToken = "old-access",
                            mobileRefreshToken = "old-refresh",
                        ),
                    )
                },
            )
            try {
                assertFailsWith<HttpStatusException> {
                    store.client.get("https://api.zhihu.com/topstory/recommend").raiseForStatus()
                }
                assertEquals(
                    listOf("GET /topstory/recommend", "POST /api/account/prod/sign_in", "GET /topstory/recommend"),
                    calls,
                )
            } finally {
                store.close()
            }
        }
    }

    @Test
    fun failedStartupRefreshDoesNotBlockThe40352Retry() = runTest {
        val now = Clock.System.now().epochSeconds
        var signInAttempts = 0
        withAccountEngine(
            MockEngine { request ->
                when (request.url.encodedPath) {
                    "/api/account/prod/sign_in" -> {
                        signInAttempts++
                        // 启动续期连续 3 次瞬时风控（首次 + 两次退避重试）后恢复。
                        if (signInAttempts <= 3) {
                            respond(
                                """{"error":{"message":"temporarily unavailable"}}""",
                                HttpStatusCode.InternalServerError,
                                headersOf(HttpHeaders.ContentType, "application/json"),
                            )
                        } else {
                            respond(
                                refreshBody("alice", now + 30.days.inWholeSeconds),
                                headers = headersOf(HttpHeaders.ContentType, "application/json"),
                            )
                        }
                    }

                    "/topstory/recommend" -> if (request.headers[HttpHeaders.Cookie].orEmpty().contains("z_c0=new-z-c0")) {
                        respond("""{"data":[]}""", HttpStatusCode.OK, headersOf(HttpHeaders.ContentType, "application/json"))
                    } else {
                        respond(CAPTURED_NEED_LOGIN_BODY, HttpStatusCode.Forbidden, headersOf(HttpHeaders.ContentType, "application/json"))
                    }

                    else -> error("Unrecorded request: ${request.method.value} ${request.url.encodedPath}")
                }
            },
        ) {
            val store = ZhihuAccountStore(
                ZhihuAccountRepository(ClientInMemoryAccountSessionStore()).apply {
                    save(
                        ZhihuAccountSession(
                            login = true,
                            profile = ZhihuAccountProfileSnapshot(id = "alice", name = "Alice"),
                            cookies = mutableMapOf("z_c0" to "old-z-c0"),
                            mobileAccessToken = "old-access",
                            mobileRefreshToken = "old-refresh",
                            mobileTokenExpiresAt = now - 1,
                        ),
                    )
                },
            )
            try {
                assertFailsWith<ZhihuLoginTokenException> { store.refreshCredentials() }
                assertEquals(3, signInAttempts)
                // 启动续期失败后，首屏 40352 必须还能触发一次续期，不能被一分钟冷却静默拒绝。
                val response = store.client.get("https://api.zhihu.com/topstory/recommend")
                assertEquals(HttpStatusCode.OK, response.status)
                assertEquals(4, signInAttempts)
                assertEquals("new-z-c0", store.session.cookies["z_c0"])
            } finally {
                store.close()
            }
        }
    }

    @Test
    fun terminalRefreshFailureIsNotRetried() = runTest {
        var attempts = 0
        withAccountEngine(
            MockEngine {
                attempts++
                respond(CAPTURED_INVALID_REFRESH_BODY, HttpStatusCode.BadRequest, headersOf(HttpHeaders.ContentType, "application/json"))
            },
        ) {
            val store = ZhihuAccountStore(
                ZhihuAccountRepository(ClientInMemoryAccountSessionStore()).apply {
                    save(
                        ZhihuAccountSession(
                            login = true,
                            profile = ZhihuAccountProfileSnapshot(id = "alice", name = "Alice"),
                            cookies = mutableMapOf("z_c0" to "old-z-c0"),
                            mobileAccessToken = "old-access",
                            mobileRefreshToken = "revoked-refresh",
                        ),
                    )
                },
            )
            try {
                val error = assertFailsWith<ZhihuLoginTokenException> { store.refreshCredentials(force = true) }
                assertEquals(false, error.retryable)
                assertEquals(1, attempts)
            } finally {
                store.close()
            }
        }
    }

    @Test
    fun riskControlCookiesDropVerificationOnlyEntries() {
        val sanitized = riskControlSessionCookies(
            mapOf(
                "z_c0" to "z",
                "q_c0" to "q",
                "d_c0" to "d",
                "gdxidpyhxdE" to "device-fingerprint",
                "captcha_session_v2" to "session",
                "captcha_ticket_v2" to "ticket",
            ),
        )
        assertEquals(setOf("z_c0", "q_c0", "d_c0"), sanitized.keys)
    }

    @Test
    fun verificationCookiesAreOnlySavedWhenTheIdentityMatches() = runTest {
        var verifiedId = "someone-else"
        withAccountEngine(
            MockEngine {
                respond(
                    """{"id":"$verifiedId","name":"Alice","url_token":"alice","user_type":"people"}""",
                    HttpStatusCode.OK,
                    headersOf(HttpHeaders.ContentType, "application/json"),
                )
            },
        ) {
            val store = ZhihuAccountStore(
                ZhihuAccountRepository(ClientInMemoryAccountSessionStore()).apply {
                    save(
                        ZhihuAccountSession(
                            login = true,
                            username = "Alice",
                            profile = ZhihuAccountProfileSnapshot(id = "alice", name = "Alice"),
                            cookies = mutableMapOf("z_c0" to "old-z-c0", "d_c0" to "d-device"),
                        ),
                    )
                },
            )
            try {
                // 验证页可能带回其它账号的会话；身份不一致时不能覆盖当前账号。
                assertEquals(
                    false,
                    store.saveVerifiedRiskControlCookies(mapOf("z_c0" to "someone-else-z-c0")),
                )
                assertEquals("old-z-c0", store.session.cookies["z_c0"])

                verifiedId = "alice"
                assertEquals(
                    true,
                    store.saveVerifiedRiskControlCookies(
                        mapOf(
                            "z_c0" to "verified-z-c0",
                            "gdxidpyhxdE" to "device-fingerprint",
                            "captcha_ticket_v2" to "ticket",
                        ),
                    ),
                )
                assertEquals("verified-z-c0", store.session.cookies["z_c0"])
                assertEquals("d-device", store.session.cookies["d_c0"])
                assertNull(store.session.cookies["gdxidpyhxdE"])
                assertNull(store.session.cookies["captcha_ticket_v2"])
            } finally {
                store.close()
            }
        }
    }

    @Test
    fun guestRequestWithoutDeviceCookieBootstrapsTheDeviceIdentity() = runTest {
        val requests = mutableListOf<String>()
        withAccountEngine(
            MockEngine { request ->
                requests += "${request.method.value} ${request.url.host}${request.url.encodedPath}"
                when (request.url.encodedPath) {
                    "/signin" -> respond(
                        content = "",
                        status = HttpStatusCode.OK,
                        headers = headersOf(HttpHeaders.SetCookie, "_xsrf=xsrf-token; Path=/"),
                    )
                    "/udid" -> respond(
                        content = "{}",
                        status = HttpStatusCode.OK,
                        headers = headersOf(HttpHeaders.SetCookie, "d_c0=device-cookie; Path=/"),
                    )
                    else -> {
                        assertTrue("d_c0=device-cookie" in request.headers[HttpHeaders.Cookie].orEmpty())
                        respond("{}", HttpStatusCode.OK, headersOf(HttpHeaders.ContentType, "application/json"))
                    }
                }
            },
        ) {
            val storage = ClientInMemoryAccountSessionStore()
            val store = ZhihuAccountStore(ZhihuAccountRepository(storage))
            try {
                store.client.httpClient().get("https://www.zhihu.com/api/v4/me")

                assertEquals(
                    listOf(
                        "GET www.zhihu.com/signin",
                        "POST www.zhihu.com/udid",
                        "GET www.zhihu.com/api/v4/me",
                    ),
                    requests,
                )
                assertEquals("device-cookie", store.session.cookies["d_c0"])
                assertEquals("device-cookie", ZhihuAccountRepository(storage).load().cookies["d_c0"])
            } finally {
                store.close()
            }
        }
    }

    @Test
    fun guestDeviceCookieIsReadyBeforeFetchSignatureIsComputed() = runTest {
        withAccountEngine(
            MockEngine { request ->
                when (request.url.encodedPath) {
                    "/signin" -> respond("", HttpStatusCode.OK)
                    "/udid" -> respond(
                        content = "{}",
                        status = HttpStatusCode.OK,
                        headers = headersOf(HttpHeaders.SetCookie, "d_c0=device-cookie; Path=/"),
                    )
                    else -> {
                        assertEquals("101_3_3.0", request.headers["x-zse-93"])
                        assertTrue(request.headers["x-zse-96"]?.startsWith("2.0_") == true)
                        respond("{}", HttpStatusCode.OK)
                    }
                }
            },
        ) {
            val store = ZhihuAccountStore(ZhihuAccountRepository(ClientInMemoryAccountSessionStore()))
            try {
                store.client.get("https://www.zhihu.com/api/v4/me")
                assertEquals("device-cookie", store.session.cookies["d_c0"])
            } finally {
                store.close()
            }
        }
    }

    @Test
    fun guestWithSavedDeviceCookieSkipsTheBootstrapHandshake() = runTest {
        val paths = mutableListOf<String>()
        withAccountEngine(
            MockEngine { request ->
                paths += request.url.encodedPath
                respond("{}", HttpStatusCode.OK)
            },
        ) {
            val repository = ZhihuAccountRepository(ClientInMemoryAccountSessionStore()).apply {
                saveAccounts(ZhihuAccounts(guestSession = ZhihuAccountSession(cookies = mutableMapOf("d_c0" to "saved-cookie"))))
            }
            val store = ZhihuAccountStore(repository)
            try {
                store.client.httpClient().get("https://www.zhihu.com/api/v4/me")
                assertEquals(listOf("/api/v4/me"), paths)
            } finally {
                store.close()
            }
        }
    }

    @Test
    fun failedGuestBootstrapKeepsTheRequestUsableAndCoolsDown() = runTest {
        val paths = mutableListOf<String>()
        withAccountEngine(
            MockEngine { request ->
                paths += request.url.encodedPath
                when (request.url.encodedPath) {
                    "/signin" -> respond("", HttpStatusCode.OK)
                    "/udid" -> respond("", HttpStatusCode.Forbidden)
                    else -> respond("{}", HttpStatusCode.OK)
                }
            },
        ) {
            val store = ZhihuAccountStore(ZhihuAccountRepository(ClientInMemoryAccountSessionStore()))
            try {
                store.client.httpClient().get("https://www.zhihu.com/api/v4/me")
                store.client.httpClient().get("https://www.zhihu.com/api/v4/me")

                // 第二次请求在冷却期内，不再重复握手；请求本身照常完成。
                assertEquals(listOf("/signin", "/udid", "/api/v4/me", "/api/v4/me"), paths)
                assertTrue(store.session.cookies.isEmpty())
            } finally {
                store.close()
            }
        }
    }

    @Test
    fun signedInSessionNeverBootstrapsAGuestDevice() = runTest {
        val paths = mutableListOf<String>()
        withAccountEngine(
            MockEngine { request ->
                paths += request.url.encodedPath
                respond("{}", HttpStatusCode.OK)
            },
        ) {
            val repository = ZhihuAccountRepository(ClientInMemoryAccountSessionStore()).apply {
                save(ZhihuAccountSession(login = true, username = "alice", cookies = mutableMapOf("z_c0" to "token")))
            }
            val store = ZhihuAccountStore(repository)
            try {
                store.client.httpClient().get("https://www.zhihu.com/api/v4/me")
                assertEquals(listOf("/api/v4/me"), paths)
            } finally {
                store.close()
            }
        }
    }

    private fun emptyMockEngine(): HttpClientEngine =
        MockEngine {
            respond(
                content = "{}",
                status = HttpStatusCode.OK,
                headers = headersOf(HttpHeaders.ContentType, "application/json"),
            )
        }
}

// 2026-12-04 从 /topstory/recommend 实际响应摘录；只保留风控字段，去掉了会话参数。
private const val CAPTURED_NEED_LOGIN_BODY = """{"error":{"need_login":true,"redirect":"https://www.zhihu.com/account/unhuman?type=S6E3V1&need_login=true&from=anticrawl","code":40352,"message":"系统监测到您的网络环境存在异常，为保证您的正常访问，请点击下方验证按钮进行验证。在您验证完成前，该提示将多次出现。"}}"""

private fun refreshBody(
    uid: String,
    expiresAt: Long,
    accessToken: String = "new-access",
    refreshToken: String = "new-refresh",
    zCookie: String = "new-z-c0",
): String = """{"uid":"$uid","user_id":123456789,"token_type":"bearer","access_token":"$accessToken","refresh_token":"$refreshToken","expires_in":2591999,"cookie":{"q_c0":"new-q-c0","z_c0":"$zCookie"},"unlock_ticket":null,"lock_in":null,"verification":null,"expires_at":$expiresAt}"""

private suspend fun <T> withAccountEngine(
    engine: HttpClientEngine,
    block: suspend () -> T,
): T {
    check(accountHttpClientEngineForTesting == null)
    accountHttpClientEngineForTesting = engine
    return try {
        block()
    } finally {
        accountHttpClientEngineForTesting = null
        engine.close()
    }
}

private class ClientInMemoryAccountSessionStore(
    var text: String? = null,
) : ZhihuAccountSessionStore {
    var writeCount: Int = 0

    override fun readText(): String? = text

    override fun writeText(text: String) {
        this.text = text
        writeCount++
    }

    override fun delete() {
        text = null
    }
}
