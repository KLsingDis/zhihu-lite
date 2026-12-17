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

/**
 * 面向用户的错误分类。
 *
 * 这里刻意使用「类名 + 状态码」而不是 `java.io.IOException` 之类的平台类型判定，
 * 因为 shared 是 KMP 模块，平台异常类在 common 里不可见；类名字符串在三个平台上一致。
 */
enum class UserFacingErrorKind {
    /** 设备没有网络，或域名解析失败。 */
    NoNetwork,

    /** 连上了但超时（弱网、代理卡住、服务端无响应）。 */
    Timeout,

    /** 登录态失效，需要重新登录。 */
    NeedLogin,

    /** 登录态有效但没有权限，常见于风控拦截。 */
    Forbidden,

    /** 被限流，短时间内请求太多。 */
    RateLimited,

    /** 内容不存在或已被删除。 */
    NotFound,

    /** 服务端 5xx。 */
    ServerError,

    /** 拿到响应但不是预期的结构，通常是接口变更或登录态被降级。 */
    BadResponse,

    /** 本地数据解析失败。 */
    Parse,

    /** 兜底。 */
    Unknown,
}

/**
 * 应用自有的「message 本身已经是中文用户文案」异常标记。
 *
 * 例如图片格式不支持、登录令牌失败等，调用方构造异常时已经写好中文原因；
 * [toUserFacingError] 会直接沿用这段中文，而不是把它当成未知外部异常兜底掉。
 * 为了防止把英文原始异常误当用户文案，只有 message 含中文字符时才会采用。
 */
interface UserReadableException

/**
 * 一条可以直接显示给用户的错误。
 *
 * [title] 用于错误态的粗体标题，[message] 是一句话解释加下一步动作，
 * [detail] 保留原始异常信息，只在「详情」里展示，避免主界面出现英文堆栈。
 */
data class UserFacingError(
    val kind: UserFacingErrorKind,
    val title: String,
    val message: String,
    val detail: String? = null,
    val retryable: Boolean = true,
) {
    /** 用于 Snackbar / Toast 的单行文案。 */
    fun toSingleLine(): String = if (title.isNotBlank() && !message.startsWith(title)) "$title：$message" else message

    /** 断网 / 超时这类「重连可能恢复」的错误，界面用横幅而不是整页错误态时以此判断。 */
    val isConnectivityIssue: Boolean
        get() = kind == UserFacingErrorKind.NoNetwork || kind == UserFacingErrorKind.Timeout
}

/** 出现这些异常时，网络本身很可能是不通的。 */
private val noNetworkClassNames = setOf(
    "UnknownHostException",
    "UnresolvedAddressException",
    "ConnectException",
    "NoRouteToHostException",
    "SocketException",
    "IOException",
    "SSLException",
    "SSLHandshakeException",
    "SSLPeerUnverifiedException",
)

/** 出现这些异常时，说明连上了但没等到响应。 */
private val timeoutClassNames = setOf(
    "HttpRequestTimeoutException",
    "ConnectTimeoutException",
    "SocketTimeoutException",
    "TimeoutCancellationException",
)

/** 异常消息里的英文关键词，用于没有类型信息时兜底。 */
private val noNetworkMessageHints = listOf(
    "unable to resolve host",
    "failed to connect",
    "connection refused",
    "connect timed out",
    "network is unreachable",
    "no address associated",
    "offline",
)

private val timeoutMessageHints = listOf(
    "timeout",
    "timed out",
    "connect timed out",
)

private fun Throwable.causeChain(): Sequence<Throwable> = generateSequence(this) { it.cause }

private fun Throwable.selfAndCauses(): Sequence<Throwable> = causeChain().take(8)

/**
 * 把任意异常翻译成中文的用户可读错误。
 *
 * @param context 出错场景，例如「加载推荐」；会写进 [UserFacingError.detail]，
 * 供用户展开「查看详情」时定位是哪一步出的问题，不污染主文案。
 */
fun Throwable.toUserFacingError(context: String? = null): UserFacingError {
    val prefix = context?.takeIf { it.isNotBlank() }

    // 1. HTTP 状态码优先，信息最准确
    val httpError = selfAndCauses().filterIsInstance<HttpStatusException>().firstOrNull()
    if (httpError != null) {
        val code = httpError.status.value
        val built = when {
            code == 401 -> UserFacingError(
                kind = UserFacingErrorKind.NeedLogin,
                title = "登录已过期",
                message = "知乎返回了未授权，请在设置里重新登录后再试。",
            )
            code == 403 -> UserFacingError(
                kind = UserFacingErrorKind.Forbidden,
                title = "请求被拒绝",
                message = "知乎拒绝了这次请求，可能触发了风控验证。可以稍后重试，或到网页版完成验证。",
            )
            code == 404 -> UserFacingError(
                kind = UserFacingErrorKind.NotFound,
                title = "内容不存在",
                message = "这条内容可能已被删除或设为不可见。",
                retryable = false,
            )
            code == 429 -> UserFacingError(
                kind = UserFacingErrorKind.RateLimited,
                title = "操作太频繁",
                message = "请稍等一会再试。",
                detail = "HTTP 429",
            )
            code in 500..599 -> UserFacingError(
                kind = UserFacingErrorKind.ServerError,
                title = "知乎服务器出错",
                message = "服务端返回 $code，通常过一会就好。",
            )
            code in 400..499 -> UserFacingError(
                kind = UserFacingErrorKind.Unknown,
                title = "请求有误",
                message = "服务端返回 $code，这条操作暂时无法完成。",
            )
            else -> null
        }
        if (built != null) {
            return built.copy(detail = httpError.message + (prefix?.let { "\n场景：$it" } ?: ""))
        }
    }

    // 2. 解析失败：拿到了响应但结构与预期不符
    val noTransform = selfAndCauses().firstOrNull {
        it::class.simpleName == "NoTransformationFoundException" ||
            it::class.simpleName == "EmptyResponseException"
    }
    if (noTransform != null) {
        return UserFacingError(
            kind = UserFacingErrorKind.BadResponse,
            title = "数据格式异常",
            message = "拿到的是空响应或非 JSON 内容，登录态可能已失效，也可能接口变了。",
            detail = noTransform.message,
        )
    }
    val serializationFailure = selfAndCauses().firstOrNull {
        it::class.simpleName?.contains("SerializationException") == true ||
            it::class.simpleName?.contains("JsonDecodingException") == true
    }
    if (serializationFailure != null) {
        return UserFacingError(
            kind = UserFacingErrorKind.Parse,
            title = "数据解析失败",
            message = "内容已经拿到但无法识别，可能是接口有变动。",
            detail = serializationFailure.message,
        )
    }

    // 2.5 应用自有中文异常：message 已是给用户看的文案，直接沿用（只接受含中文的消息，避免泄漏英文原文）
    val readable = selfAndCauses().firstOrNull { it is UserReadableException }
    val readableMessage = readable?.message?.trim()?.takeIf { text -> text.any { it.code > 127 } }
    if (readable != null && readableMessage != null) {
        return UserFacingError(
            kind = UserFacingErrorKind.Unknown,
            title = "",
            message = readableMessage,
            detail = readableMessage,
        )
    }

    // 3. 超时 / 断网：按类名判定，再按消息兜底
    val classes = selfAndCauses().mapNotNull { it::class.simpleName }.toList()
    val messages = selfAndCauses().mapNotNull { it.message }.joinToString("\n").lowercase()

    if (classes.any { it in timeoutClassNames } || timeoutMessageHints.any { it in messages }) {
        return UserFacingError(
            kind = UserFacingErrorKind.Timeout,
            title = "请求超时",
            message = "网络响应太慢，请检查网络或代理后重试。",
            detail = describe(classes),
        )
    }
    if (classes.any { it in noNetworkClassNames } || noNetworkMessageHints.any { it in messages }) {
        return UserFacingError(
            kind = UserFacingErrorKind.NoNetwork,
            title = "无法连接网络",
            message = "请检查 Wi-Fi 或移动数据是否可用，然后重试。",
            detail = describe(classes),
        )
    }

    // 4. 应用层用 error("中文原因") 抛出的异常：保留中文原因，不吞成泛化兜底
    val chineseMessage = selfAndCauses()
        .mapNotNull { it.message?.trim() }
        .firstOrNull { text -> text.any { it.code > 127 } }
    if (!chineseMessage.isNullOrBlank()) {
        return UserFacingError(
            kind = UserFacingErrorKind.Unknown,
            title = "",
            message = chineseMessage,
            detail = describe(classes) ?: chineseMessage,
        )
    }

    // 5. 兜底：至少保证是中文，原始信息进详情
    return UserFacingError(
        kind = UserFacingErrorKind.Unknown,
        title = "加载失败",
        message = "暂时无法完成请求，请稍后重试。",
        detail = describe(classes),
    )
}

/** 用户直接可见的短提示统一入口；不把原始异常文本拼进主文案。 */
fun Throwable.toUserFacingMessage(): String = toUserFacingError().toSingleLine()

private fun describe(classes: List<String>): String? =
    classes.take(3).takeIf { it.isNotEmpty() }?.joinToString(" <- ")
