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

import androidx.compose.runtime.Composable
import com.github.zly2006.zhihu.data.ZhihuJson
import com.github.zly2006.zhihu.data.fetchVerifiedZhihuSession
import com.github.zly2006.zhihu.data.installZhihuCommonClientConfig
import com.github.zly2006.zhihu.data.installZhihuMobileClientProfile
import com.github.zly2006.zhihu.util.raiseForStatus
import com.github.zly2006.zhihu.util.signZhihuFetchRequest
import io.ktor.client.HttpClient
import io.ktor.client.engine.HttpClientEngine
import io.ktor.client.engine.HttpClientEngineFactory
import io.ktor.client.plugins.api.SetupRequest
import io.ktor.client.plugins.api.createClientPlugin
import io.ktor.client.request.HttpRequestBuilder
import io.ktor.client.request.get
import io.ktor.client.request.header
import io.ktor.client.request.post
import io.ktor.client.request.request
import io.ktor.client.statement.HttpResponse
import io.ktor.client.statement.bodyAsText
import io.ktor.http.HttpMethod
import io.ktor.http.HttpStatusCode
import io.ktor.http.isSuccess
import kotlinx.atomicfu.locks.ReentrantLock
import kotlinx.atomicfu.locks.reentrantLock
import kotlinx.atomicfu.locks.withLock
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlin.time.Clock
import kotlin.time.Duration.Companion.days
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds
import kotlin.time.TimeMark
import kotlin.time.TimeSource

enum class ZhihuRequestProfile { Web, Mobile }

// Web Cookie 过期后，分页等接口不再返回 401，而是 403 + 40352 + need_login。
private const val ZHIHU_LOGIN_REQUIRED_CODE = 40352

class ZhihuAccountClient internal constructor(
    private val accountStore: ZhihuAccountStore,
) : AutoCloseable {
    private val accountState: ZhihuAccountState
        get() = accountStore.accountState
    private val accountId = accountState.value.activeAccountId
    private var closed = false
    internal val isCurrent: Boolean
        get() = !closed && accountState.value.activeAccountId == accountId
    private val cookies = accountState.value.session.cookies
        .toMutableMap()
    private val client = createAccountHttpClient(
        cookies = cookies,
        userAgent = accountState.value.session.userAgent,
        cookieLock = accountStore.sessionLock,
        onCookieChanged = {
            if (isCurrent) {
                val current = load()
                // 以已保存会话为准；写入失败后的同值 Cookie 仍需重试保存。
                if (current.cookies != cookies) accountState.save(current.copy(cookies = cookies.toMutableMap()))
            }
        },
        beforeRequest = { host ->
            // 游客第一次请求前补建 d_c0；没有它公开接口会被服务端当成 anticrawl 拒绝。
            if (isZhihuWebHost(host)) accountStore.ensureGuestDeviceSession(cookies)
        },
    )

    fun load(): ZhihuAccountSession {
        val accounts = accountState.value
        return accounts.accounts.firstOrNull { it.id == accountId }?.session
            ?: accounts.session.takeIf { accountId == null && isCurrent }
            ?: error("账号客户端已失效")
    }

    fun save(session: ZhihuAccountSession) = accountStore.sessionLock.withLock {
        require(isCurrent && load().hasSameIdentityAs(session)) {
            "ZhihuAccountClient 只能刷新同一账号的 session；切换身份必须替换 client"
        }
        persistSession(session)
    }

    private fun persistSession(session: ZhihuAccountSession) {
        val updatedCookies = session.cookies.toMap()
        cookies.clear()
        cookies.putAll(updatedCookies)
        if (load() != session) accountState.save(session.copy(cookies = cookies.toMutableMap()))
    }

    suspend fun request(
        url: String,
        method: HttpMethod = HttpMethod.Get,
        profile: ZhihuRequestProfile = ZhihuRequestProfile.Web,
        block: suspend HttpRequestBuilder.() -> Unit = {},
    ): HttpResponse {
        check(isCurrent) { "账号客户端已失效" }
        // 先补齐游客设备 Cookie，后面签名才能带上 d_c0。
        accountStore.ensureGuestDeviceSession(cookies)
        accountStore.restorePendingCommentIdentities()
        check(isCurrent) { "账号客户端已失效" }
        // 仅复制 Cookie 时持锁；签名计算和网络等待保持在锁外。
        val requestCookies = accountStore.sessionLock.withLock { cookies.toMap() }
        val requestCookie = requestCookies["z_c0"]
        val transport = httpClient(profile)
        val response = transport.request(url) {
            this.method = method
            block()
            if (profile == ZhihuRequestProfile.Web) {
                requestCookies["_xsrf"]?.takeIf(String::isNotBlank)?.let { headers["x-xsrftoken"] = it }
                signZhihuFetchRequest(requestCookies)
            }
        }
        val isAuthRejected = method == HttpMethod.Get &&
            (response.status == HttpStatusCode.Unauthorized || response.status == HttpStatusCode.Forbidden)
        if (!isAuthRejected) return response

        if (!isCurrent) return response
        val body = response.bodyAsText()
        val error = runCatching {
            ZhihuJson.json
                .parseToJsonElement(body)
                .jsonObject["error"]
                ?.jsonObject
        }.getOrNull()
        val ticketExpired = response.status == HttpStatusCode.Unauthorized &&
            error?.get("code")?.jsonPrimitive?.intOrNull == 100 &&
            error["message"]?.jsonPrimitive?.content in setOf("ERR_LOGIN_TICKET_EXPIRED", "ERR_TICKET_NOT_EXIST")
        // 2026-12-04 实测：z_c0 过期后 /topstory/recommend 与 read_history 返回 40352 + need_login。
        val loginRequired = response.status == HttpStatusCode.Forbidden &&
            error?.get("code")?.jsonPrimitive?.intOrNull == ZHIHU_LOGIN_REQUIRED_CODE &&
            error["need_login"]?.jsonPrimitive?.booleanOrNull == true
        if (!ticketExpired && !loginRequired) return response
        accountStore.restorePendingCommentIdentities()
        // 40352 续期失败时返回原始响应，让上层给出真人风控验证入口；
        // 取消是协作信号，必须继续抛出，不能当作续期失败吞掉。
        val renewed = if (loginRequired) {
            runCatching {
                accountStore.refreshCredentials(force = true, rejectedCookie = requestCookie, sourceClient = this)
            }.getOrElse { if (it is CancellationException) throw it else false }
        } else {
            accountStore.refreshCredentials(force = true, rejectedCookie = requestCookie, sourceClient = this)
        }
        if (!renewed || !isCurrent) return response
        val retryCookies = accountStore.sessionLock.withLock { cookies.toMap() }
        return transport
            .request(url) {
                this.method = method
                block()
                if (profile == ZhihuRequestProfile.Web) {
                    retryCookies["_xsrf"]?.takeIf(String::isNotBlank)?.let { headers["x-xsrftoken"] = it }
                    signZhihuFetchRequest(retryCookies)
                }
            }.raiseForStatus()
    }

    suspend fun get(url: String, profile: ZhihuRequestProfile = ZhihuRequestProfile.Web, block: suspend HttpRequestBuilder.() -> Unit = {}): HttpResponse = request(url, HttpMethod.Get, profile, block)

    suspend fun post(url: String, profile: ZhihuRequestProfile = ZhihuRequestProfile.Web, block: suspend HttpRequestBuilder.() -> Unit = {}): HttpResponse = request(url, HttpMethod.Post, profile, block)

    suspend fun put(url: String, profile: ZhihuRequestProfile = ZhihuRequestProfile.Web, block: suspend HttpRequestBuilder.() -> Unit = {}): HttpResponse = request(url, HttpMethod.Put, profile, block)

    suspend fun patch(url: String, profile: ZhihuRequestProfile = ZhihuRequestProfile.Web, block: suspend HttpRequestBuilder.() -> Unit = {}): HttpResponse = request(url, HttpMethod.Patch, profile, block)

    suspend fun delete(url: String, profile: ZhihuRequestProfile = ZhihuRequestProfile.Web, block: suspend HttpRequestBuilder.() -> Unit = {}): HttpResponse = request(url, HttpMethod.Delete, profile, block)

    private val mobileClient = lazy { client.config { installZhihuMobileClientProfile() } }

    fun httpClient(profile: ZhihuRequestProfile = ZhihuRequestProfile.Web): HttpClient {
        check(isCurrent) { "账号客户端已失效" }
        return if (profile == ZhihuRequestProfile.Mobile) mobileClient.value else client
    }

    fun temporaryHttpClient(cookies: MutableMap<String, String>): HttpClient =
        createAccountHttpClient(cookies, load().userAgent)

    suspend fun refreshAndSaveProfile(): ZhihuAccountSession? {
        val current = load()
        val refreshed = fetchVerifiedZhihuSession(client, current.cookies, current.userAgent) ?: return null
        return accountStore.sessionLock.withLock {
            if (!isCurrent) return@withLock null
            val latest = load()
            if (latest.profile?.id != null && latest.profile.id != refreshed.profile?.id) return@withLock null
            latest
                .copy(
                    username = refreshed.username,
                    profile = refreshed.profile,
                    self = refreshed.self,
                ).also(::persistSession)
        }
    }

    override fun close() = accountStore.sessionLock.withLock {
        closed = true
        if (mobileClient.isInitialized()) mobileClient.value.close()
        client.close()
    }
}

/**
 * 单个账号的续期状态。
 *
 * [failedAt] 记录最近一次失败，[failureRetried] 保证一次失败只放行一次强制重试：
 * 40352 可能同时来自多个分页请求，不能每个请求都打一遍 `sign_in`。
 */
private class CredentialRefreshState {
    val mutex = Mutex()
    var lastAttempt: TimeMark? = null
    var failedAt: TimeMark? = null
    var failureRetried = false
}

class ZhihuAccountStore internal constructor(
    repository: ZhihuAccountRepository,
) : AutoCloseable {
    internal val sessionLock = reentrantLock()
    internal val accountState = ZhihuAccountState(repository)

    // 每个账号只保存续期互斥、最近尝试和失败状态；锁实例同时标记本次登录生命周期。
    private val credentialRefreshes = mutableMapOf<String, CredentialRefreshState>()
    private var mutableClient = ZhihuAccountClient(this)
    private val commentIdentityMutex = Mutex()
    private val guestDeviceMutex = Mutex()
    private var guestDeviceFailureAt: TimeMark? = null

    val accountsState: StateFlow<ZhihuAccounts> = accountState.state.asStateFlow()
    val session: ZhihuAccountSession
        get() = accountState.value.session
    val accounts: List<ZhihuSavedAccount>
        get() = accountState.value.accounts
    val client: ZhihuAccountClient
        get() = sessionLock.withLock { mutableClient }

    fun save(session: ZhihuAccountSession) = sessionLock.withLock {
        if (this.session.hasSameIdentityAs(session)) {
            mutableClient.save(session)
        } else {
            replaceSession(session)
        }
    }

    fun replaceSession(session: ZhihuAccountSession) = sessionLock.withLock {
        credentialRefreshes.remove(accountState.value.activeAccountId)
        accountState.save(session)
        replaceClient()
    }

    fun clear() = sessionLock.withLock {
        credentialRefreshes.remove(accountState.value.activeAccountId)
        accountState.removeCurrent()
        replaceClient()
    }

    suspend fun switchAccount(id: String): Boolean {
        if (id == accountState.value.activeAccountId) return true
        val savedSession = accountState.value.accounts
            .firstOrNull { it.id == id }
            ?.session ?: return false
        val verified = verifyCandidateSession(savedSession.cookies.toMutableMap(), savedSession.userAgent) ?: return false
        return sessionLock.withLock {
            val latest = accountState.value.accounts
                .firstOrNull { it.id == id }
                ?.session ?: return@withLock false
            if (!latest.hasSameIdentityAs(verified)) return@withLock false
            val selected = latest.copy(
                username = verified.username,
                profile = verified.profile,
                self = verified.self,
                cookies = if (latest.cookies == savedSession.cookies) verified.cookies else latest.cookies,
            )
            accountState.select(id, selected)
            replaceClient()
            true
        }
    }

    fun removeAccount(id: String) = sessionLock.withLock {
        credentialRefreshes.remove(id)
        val activeAccountId = accountState.value.activeAccountId
        accountState.remove(id)
        if (id == activeAccountId) replaceClient()
    }

    /** 仅在发送期间临时使用目标身份，并持久保留切回所需凭据。 */
    suspend fun <T> withCommentIdentity(
        sourceAccountId: String,
        identity: ZhihuAccountProfileSnapshot,
        block: suspend (ZhihuAccountSession) -> T,
    ): T = commentIdentityMutex.withLock {
        restorePendingCommentIdentitiesLocked()
        val source = sessionLock.withLock {
            accountState.value.accounts
                .firstOrNull { it.id == sourceAccountId }
                ?.session
                ?: error("该账号已退出登录，请重新选择")
        }
        val originalProfile = requireNotNull(source.profile) { "账号资料不完整，请重新登录" }
        if (identity.id == originalProfile.id) return@withLock block(source)

        // 2026-11-18 实测：切换后原身份校验从 200 变为 401，旧刷新令牌随后也被服务端拒绝。
        // 不能在展开菜单时切换，也不能只在内存中保存新凭据，否则进程退出后无法切回。
        val selected = withContext(NonCancellable) {
            source.switchCommentIdentity(identity).also {
                sessionLock.withLock { accountState.savePendingCommentIdentity(sourceAccountId, it) }
            }
        }
        try {
            block(selected)
        } finally {
            withContext(NonCancellable) { restorePendingCommentIdentitiesLocked() }
        }
    }

    internal suspend fun restorePendingCommentIdentities() = commentIdentityMutex.withLock {
        restorePendingCommentIdentitiesLocked()
    }

    private suspend fun restorePendingCommentIdentitiesLocked() {
        val pendingAccounts = sessionLock.withLock { accountState.value.accounts.filter { it.pendingCommentIdentity != null } }
        for (account in pendingAccounts) {
            val original = account.session
            val restored = requireNotNull(account.pendingCommentIdentity)
                .switchCommentIdentity(requireNotNull(original.profile))
            sessionLock.withLock {
                val latest = accountState.value.accounts.firstOrNull { it.id == account.id } ?: return@withLock
                check(latest.pendingCommentIdentity == account.pendingCommentIdentity) { "账号凭据已更新，请重新操作" }
                val updated = latest.session.copy(
                    cookies = restored.cookies,
                    mobileAccessToken = restored.mobileAccessToken,
                    mobileRefreshToken = restored.mobileRefreshToken,
                    mobileTokenType = restored.mobileTokenType,
                    mobileTokenExpiresAt = restored.mobileTokenExpiresAt,
                )
                accountState.finishCommentIdentityRestore(account.id, updated)
                if (accountState.value.activeAccountId == account.id) mutableClient.save(updated)
            }
        }
    }

    suspend fun login(cookies: MutableMap<String, String>): Boolean {
        val session = verifyCandidateSession(cookies) ?: return false
        selectVerifiedSession(session)
        return true
    }

    suspend fun login(token: ZhihuMobileLoginToken): Boolean {
        val session = verifyCandidateSession(token.cookies.toMutableMap())?.copy(
            mobileAccessToken = token.accessToken,
            mobileRefreshToken = token.refreshToken,
            mobileTokenType = token.tokenType,
            mobileTokenExpiresAt = token.expiresAt,
        ) ?: return false
        selectVerifiedSession(session)
        return true
    }

    /**
     * 合并真人验证页带回的 Cookie。
     *
     * 验证页的 WebView 会同时写入验证码专用 Cookie 和可能属于其它会话的 `z_c0`。
     * 这里先剔除验证码临时项，再用候选会话请求 `/api/v4/me` 校验身份；只有身份与当前账号
     * 一致才合并，避免把原本可用的会话写成游客或他人。
     */
    suspend fun saveVerifiedRiskControlCookies(cookies: Map<String, String>): Boolean {
        val sanitized = riskControlSessionCookies(cookies)
        if (sanitized.isEmpty()) return false
        val (accountId, base) = sessionLock.withLock {
            val current = session
            if (!current.login || current.profile?.id.isNullOrBlank()) return false
            (accountState.value.activeAccountId ?: return false) to current
        }
        val expectedId = base.profile?.id ?: return false
        // 网络校验放在锁外，避免验证请求阻塞页面读取会话。
        val verified = verifyCandidateSession((base.cookies + sanitized).toMutableMap(), base.userAgent) ?: return false
        if (verified.profile?.id != expectedId) return false
        return sessionLock.withLock {
            if (accountState.value.activeAccountId != accountId) return false
            val latest = session
            if (!latest.login || latest.profile?.id != expectedId) return false
            mutableClient.save(
                latest.copy(
                    cookies = (latest.cookies + sanitized).toMutableMap(),
                    username = verified.username,
                    profile = verified.profile,
                    self = verified.self,
                ),
            )
            true
        }
    }

    /**
     * 游客态补齐设备身份 Cookie。全新安装从未登录过时没有任何 Cookie，
     * 知乎会把公开接口判成 anticrawl；上游用 `GET /signin` + `POST /udid` 换 `d_c0`。
     */
    internal suspend fun ensureGuestDeviceSession(liveCookies: MutableMap<String, String>) {
        if (accountState.value.activeAccountId != null) return
        if (liveCookies["d_c0"]?.isNotBlank() == true) return
        if (guestDeviceFailureAt?.let { it.elapsedNow() < GUEST_DEVICE_RETRY_INTERVAL } == true) return
        guestDeviceMutex.withLock {
            if (accountState.value.activeAccountId != null) return
            if (liveCookies["d_c0"]?.isNotBlank() == true) return
            if (guestDeviceFailureAt?.let { it.elapsedNow() < GUEST_DEVICE_RETRY_INTERVAL } == true) return
            try {
                if (!initializeGuestDevice(liveCookies)) guestDeviceFailureAt = TimeSource.Monotonic.markNow()
            } catch (e: CancellationException) {
                throw e
            } catch (_: Throwable) {
                // 风控或断网时静默失败，请求照常发出，由调用方按错误态展示。
                guestDeviceFailureAt = TimeSource.Monotonic.markNow()
            }
        }
    }

    private suspend fun initializeGuestDevice(liveCookies: MutableMap<String, String>): Boolean {
        val guest = accountState.value.guestSession
        val requestCookies = liveCookies.toMutableMap()
        val bootstrap = createAccountHttpClient(
            requestCookies,
            guest.userAgent.ifBlank { DEFAULT_ZHIHU_USER_AGENT },
        )
        try {
            val signin = bootstrap.get(ZHIHU_SIGNIN_URL) {
                createDesktopHeaders(ZHIHU_HOME_URL).forEach { (name, value) -> header(name, value) }
            }
            if (!signin.status.isSuccess()) return false
            val device = bootstrap.post(GUEST_UDID_URL) {
                createZhihuLoginHeaders(requestCookies, ZHIHU_SIGNIN_REFERER_URL).forEach { (name, value) -> header(name, value) }
                signZhihuFetchRequest(requestCookies)
            }
            if (!device.status.isSuccess()) return false
            val deviceCookie = requestCookies["d_c0"]?.takeIf(String::isNotBlank) ?: return false
            sessionLock.withLock {
                if (accountState.value.activeAccountId != null) return@withLock
                liveCookies["d_c0"] = deviceCookie
                accountState.saveGuestSession(mapOf("d_c0" to deviceCookie))
            }
            return true
        } finally {
            bootstrap.close()
        }
    }

    suspend fun completeIdentityChange(
        sourceClient: ZhihuAccountClient,
        body: String,
        expectedAccountId: String? = null,
    ): ZhihuIdentityChangeResult {
        val oldSession = sessionLock.withLock {
            check(sourceClient.isCurrent) { "账号已切换，请重新操作" }
            sourceClient.load()
        }
        val result = oldSession.resolveIdentityChange(body, expectedAccountId)
        sessionLock.withLock {
            check(sourceClient.isCurrent) { "账号已切换，请重新操作" }
            replaceSession(result.session)
        }
        return result
    }

    private fun selectVerifiedSession(session: ZhihuAccountSession) = sessionLock.withLock {
        accountState.selectOrAdd(session)
        credentialRefreshes.remove(accountState.value.activeAccountId)
        replaceClient()
    }

    private suspend fun verifyCandidateSession(
        cookies: MutableMap<String, String>,
        userAgent: String = session.userAgent,
    ): ZhihuAccountSession? {
        val client = createAccountHttpClient(cookies, userAgent)
        return try {
            fetchVerifiedZhihuSession(client, cookies, userAgent)
        } finally {
            client.close()
        }
    }

    private fun replaceClient() {
        mutableClient.close()
        mutableClient = ZhihuAccountClient(this)
    }

    suspend fun refreshCredentials(
        force: Boolean = false,
        rejectedCookie: String? = null,
        sourceClient: ZhihuAccountClient = client,
    ): Boolean {
        val (accountId, refresh) = sessionLock.withLock {
            if (sourceClient !== mutableClient || !sourceClient.isCurrent) return false
            val accountId = accountState.value.activeAccountId ?: return false
            accountId to credentialRefreshes.getOrPut(accountId) { CredentialRefreshState() }
        }
        return refresh.mutex.withLock {
            val current = sessionLock.withLock {
                if (credentialRefreshes[accountId] !== refresh || sourceClient !== mutableClient || !sourceClient.isCurrent) {
                    return false
                }
                val current = session
                if (!current.login || current.profile?.id.isNullOrBlank() || current.mobileRefreshToken.isNullOrBlank()) {
                    return false
                }
                if (rejectedCookie != null && !current.cookies["z_c0"].isNullOrBlank() && current.cookies["z_c0"] != rejectedCookie) {
                    return true
                }
                if (!force) {
                    // 移动端令牌可能比 Web Cookie 多活 30 天，取得两者中较早的到期时间判断；
                    // 只看移动端令牌会漏掉 Web Cookie 已经过期、直到首屏 40352 才被发现的情况。
                    val now = Clock.System.now().epochSeconds
                    val expiresAt = listOfNotNull(
                        current.mobileTokenExpiresAt,
                        zhihuCookieExpiresAt(current.cookies["z_c0"]),
                        zhihuCookieExpiresAt(current.cookies["q_c0"]),
                    ).filter { it > 0 }.minOrNull() ?: return false
                    if (expiresAt > now + 1.days.inWholeSeconds) return false
                    if (refresh.lastAttempt?.elapsedNow()?.let { it < 1.minutes } == true) return false
                } else if (refresh.failedAt?.elapsedNow()?.let { it < 15.seconds } == true) {
                    // 一次失败只放行一次强制重试：多个分页请求同时拿到 40352 时，
                    // 不能让每个请求都把 sign_in 再打一轮。
                    if (refresh.failureRetried) return false
                    refresh.failureRetried = true
                }
                refresh.lastAttempt = TimeSource.Monotonic.markNow()
                current
            }
            val refreshToken = requireNotNull(current.mobileRefreshToken)
            val token = try {
                refreshWithTransientRetry(refreshToken)
            } catch (e: Throwable) {
                if (e is CancellationException) throw e
                sessionLock.withLock {
                    if (credentialRefreshes[accountId] === refresh) {
                        refresh.failedAt = TimeSource.Monotonic.markNow()
                        refresh.failureRetried = false
                    }
                }
                throw e
            }
            check(token.accountId == current.profile?.id) { "刷新响应的账号与当前登录账号不一致" }
            sessionLock.withLock {
                if (credentialRefreshes[accountId] !== refresh) return false
                val latest = accountState.value.accounts
                    .firstOrNull { it.id == accountId }
                    ?.session ?: return false
                if (!latest.login || latest.mobileRefreshToken != refreshToken || latest.profile?.id != token.accountId) {
                    return false
                }
                val updated = latest.copy(
                    cookies = (latest.cookies + token.cookies).toMutableMap(),
                    mobileAccessToken = token.accessToken,
                    mobileRefreshToken = token.refreshToken,
                    mobileTokenType = token.tokenType,
                    mobileTokenExpiresAt = token.expiresAt,
                )
                if (accountState.value.activeAccountId == accountId) mutableClient.save(updated) else accountState.saveAccount(accountId, updated)
                refresh.failedAt = null
                refresh.failureRetried = false
                true
            }
        }
    }

    /**
     * 续期端点会临时返回 5xx / 429 / 403 风控，刷新令牌本身仍有效。
     * 这类错误短暂等待后重试；400/401 终态和本地校验失败不重试。
     */
    private suspend fun refreshWithTransientRetry(refreshToken: String): ZhihuMobileLoginToken {
        val delays = listOf(900L, 2_500L)
        for (attempt in 0..delays.size) {
            try {
                return ZhihuPhoneLoginClient().use { it.refresh(refreshToken) }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Throwable) {
                if (attempt == delays.size || !e.shouldRetryCredentialRefresh()) throw e
                delay(delays[attempt])
            }
        }
        error("刷新登录状态失败")
    }

    override fun close() = sessionLock.withLock {
        mutableClient.close()
        credentialRefreshes.clear()
    }
}

internal class ZhihuAccountState(
    private val repository: ZhihuAccountRepository,
) {
    val state = MutableStateFlow(repository.loadAccounts())
    val value: ZhihuAccounts
        get() = state.value

    fun save(session: ZhihuAccountSession) {
        val current = value
        val activeId = current.activeAccountId
        val updated = if (activeId == null) {
            if (!session.login) {
                ZhihuAccounts(guestSession = session.toGuestDeviceSession())
            } else {
                val id = session.accountSlotId()
                ZhihuAccounts(id, listOf(ZhihuSavedAccount(id, session)), guestSession = current.guestSession)
            }
        } else {
            current.copy(
                accounts = current.accounts.map { account ->
                    if (account.id == activeId) account.copy(session = session) else account
                },
            )
        }
        persist(updated)
    }

    fun saveAccount(id: String, session: ZhihuAccountSession) {
        val current = value
        persist(current.copy(accounts = current.accounts.map { if (it.id == id) it.copy(session = session) else it }))
    }

    /** 游客态只更新设备 Cookie，保留已保存账号列表不动。 */
    fun saveGuestSession(cookies: Map<String, String>) {
        val current = value
        if (current.activeAccountId != null) return
        val guestSession = current.guestSession.copy(
            login = false,
            cookies = cookies.filterValues(String::isNotBlank).toMutableMap(),
        )
        persist(current.copy(guestSession = guestSession))
    }

    fun savePendingCommentIdentity(id: String, session: ZhihuAccountSession?) {
        val current = value
        require(current.accounts.any { it.id == id }) { "该账号已退出登录" }
        persist(current.copy(accounts = current.accounts.map { if (it.id == id) it.copy(pendingCommentIdentity = session) else it }))
    }

    fun finishCommentIdentityRestore(id: String, session: ZhihuAccountSession) {
        val current = value
        persist(
            current.copy(
                accounts = current.accounts.map {
                    if (it.id == id) it.copy(session = session, pendingCommentIdentity = null) else it
                },
            ),
        )
    }

    fun selectOrAdd(session: ZhihuAccountSession) {
        val existing = value.accounts.firstOrNull { it.session.hasSameIdentityAs(session) }
        if (existing != null) {
            persist(
                value.copy(
                    activeAccountId = existing.id,
                    accounts = value.accounts.map { if (it.id == existing.id) it.copy(session = session) else it },
                ),
            )
        } else {
            val id = session.accountSlotId()
            persist(ZhihuAccounts(id, value.accounts + ZhihuSavedAccount(id, session)))
        }
    }

    fun select(id: String, session: ZhihuAccountSession) {
        require(value.accounts.any { it.id == id }) { "找不到要切换的登录账号" }
        persist(
            value.copy(
                activeAccountId = id,
                accounts = value.accounts.map { if (it.id == id) it.copy(session = session) else it },
            ),
        )
    }

    fun remove(id: String) {
        val removed = value.accounts.firstOrNull { it.id == id }?.session
        val remaining = value.accounts.filterNot { it.id == id }
        val activeId = if (value.activeAccountId == id) remaining.firstOrNull()?.id else value.activeAccountId
        // 退出最后一个账号时保留设备 Cookie，游客态仍需用它给公开请求签名。
        val guestSession = if (activeId == null) {
            removed?.toGuestDeviceSession() ?: value.guestSession
        } else {
            value.guestSession
        }
        persist(ZhihuAccounts(activeId, remaining, guestSession))
    }

    fun removeCurrent() {
        // 已是游客时也保留设备 Cookie，只清登录身份。
        value.activeAccountId?.let(::remove) ?: persist(value)
    }

    private fun persist(accounts: ZhihuAccounts) {
        // 游客设备会话也要落盘，否则退出登录后公开接口会因缺少 d_c0 被服务端拒绝。
        if (accounts.accounts.isEmpty() && accounts.guestSession.cookies.isEmpty()) {
            repository.clear()
        } else {
            repository.saveAccounts(accounts)
        }
        state.value = accounts
    }
}

internal const val GUEST_UDID_URL = "https://www.zhihu.com/udid"

/** 首次补建失败后的冷却时间，避免风控期间每个请求都重启握手。 */
private val GUEST_DEVICE_RETRY_INTERVAL = 5.minutes

/** 只有知乎主站接口需要 `d_c0` 参与签名；图片 CDN 加了反而增加握手次数。 */
private fun isZhihuWebHost(host: String): Boolean =
    host.equals("zhihu.com", ignoreCase = true) || host.endsWith(".zhihu.com", ignoreCase = true)

internal fun createAccountHttpClient(
    cookies: MutableMap<String, String>,
    userAgent: String,
    cookieLock: ReentrantLock = reentrantLock(),
    onCookieChanged: () -> Unit = {},
    beforeRequest: (suspend (host: String) -> Unit)? = null,
): HttpClient {
    val configure: io.ktor.client.HttpClientConfig<*>.() -> Unit = {
        installZhihuCommonClientConfig(cookies, userAgent, onCookieChanged, cookieLock = cookieLock)
        if (beforeRequest != null) {
            install(
                createClientPlugin("ZhihuGuestDeviceBootstrap") {
                    on(SetupRequest) { request -> beforeRequest(request.url.host) }
                },
            )
        }
    }
    return accountHttpClientEngineForTesting?.let { HttpClient(it, configure) }
        ?: HttpClient(accountHttpClientEngineFactory, configure)
}

/**
 * 解析 Web Cookie 内嵌的过期时间（秒）。
 *
 * `z_c0` / `q_c0` 形如 `2|1:0|10:<epoch>|4:<name>|<len>:<value>|<sig>`；
 * `d_c0` 这类以 `|<epoch>` 结尾的格式没有 `10:` 段，返回 null。
 */
internal fun zhihuCookieExpiresAt(cookie: String?): Long? = cookie
    ?.split('|')
    ?.firstOrNull { it.startsWith("10:") }
    ?.removePrefix("10:")
    ?.toLongOrNull()
    ?.takeIf { it > 0 }

private fun ZhihuAccountSession.hasSameIdentityAs(other: ZhihuAccountSession): Boolean {
    if (login != other.login) return false
    if (!login) return true
    val identity = accountIdentityKey()
    val otherIdentity = other.accountIdentityKey()
    return identity != null && identity == otherIdentity
}

/**
 * 续期失败是否值得重试。
 *
 * 令牌交换端点被临时风控时返回 403/429/5xx，换几秒再试通常能成功；
 * 400/401（刷新令牌已作废）和本地字段校验失败重试没有意义。
 */
private fun Throwable.shouldRetryCredentialRefresh(): Boolean = when (this) {
    is ZhihuLoginTokenException -> retryable
    is IllegalStateException -> false
    else -> true
}

// 真人验证页只把验证码接口需要的临时 Cookie 写入浏览器；混进账号会话会让后续请求
// 带上已失效的验证码状态。
private val riskControlTransientCookieNames = setOf("gdxidpyhxdE")

internal fun riskControlSessionCookies(cookies: Map<String, String>): Map<String, String> =
    cookies.filterKeys { key -> key !in riskControlTransientCookieNames && !key.startsWith("captcha_") }

internal expect val accountHttpClientEngineFactory: HttpClientEngineFactory<*>

var accountHttpClientEngineForTesting: HttpClientEngine? = null

@Composable
expect fun rememberZhihuAccountStore(): ZhihuAccountStore
