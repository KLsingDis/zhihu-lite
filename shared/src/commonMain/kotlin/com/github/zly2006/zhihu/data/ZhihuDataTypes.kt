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

package com.github.zly2006.zhihu.data

import com.github.zly2006.zhihu.account.DEFAULT_ZHIHU_USER_AGENT
import com.github.zly2006.zhihu.account.ZhihuAccountProfileSnapshot
import com.github.zly2006.zhihu.account.ZhihuAccountSession
import com.github.zly2006.zhihu.navigation.Article
import com.github.zly2006.zhihu.navigation.ArticleType
import com.github.zly2006.zhihu.navigation.NavDestination
import com.github.zly2006.zhihu.navigation.Pin
import com.github.zly2006.zhihu.navigation.Question
import com.github.zly2006.zhihu.navigation.withListPreview
import com.github.zly2006.zhihu.util.jsonObject
import io.ktor.client.HttpClient
import io.ktor.client.HttpClientConfig
import io.ktor.client.engine.HttpClientEngineConfig
import io.ktor.client.plugins.HttpTimeout
import io.ktor.client.plugins.UserAgent
import io.ktor.client.plugins.cache.HttpCache
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.client.plugins.cookies.HttpCookies
import io.ktor.client.request.HttpRequestBuilder
import io.ktor.client.request.get
import io.ktor.client.request.header
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import io.ktor.client.statement.bodyAsText
import io.ktor.http.ContentType
import io.ktor.http.HttpStatusCode
import io.ktor.http.contentType
import io.ktor.serialization.kotlinx.json.json
import kotlinx.atomicfu.locks.ReentrantLock
import kotlinx.atomicfu.locks.reentrantLock
import kotlinx.serialization.KSerializer
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.decodeFromJsonElement
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import com.github.zly2006.zhihu.ui.FollowedQuestion as FollowedQuestionImpl
import com.github.zly2006.zhihu.ui.FollowedTopic as FollowedTopicImpl

const val ZHIHU_ME_URL = "https://www.zhihu.com/api/v4/me"

fun <T : HttpClientEngineConfig> HttpClientConfig<T>.installZhihuCommonClientConfig(
    cookies: MutableMap<String, String>,
    userAgent: String,
    onCookieChanged: () -> Unit = {},
    enableHttpCache: Boolean = false,
    cookieLock: ReentrantLock = reentrantLock(),
) {
    if (enableHttpCache) {
        install(HttpCache)
    }
    install(HttpCookies) {
        storage = ZhihuCookieStorage(cookies, cookieLock, onCookieChanged)
    }
    install(ContentNegotiation) {
        json(ZhihuJson.json)
    }
    install(UserAgent) {
        agent = userAgent
    }
    // 不装超时的话，弱网下请求会一直挂着，界面只会停在转圈，
    // 用户既看不到「超时」也不知道该重试。
    // 只设连接与空闲超时，不设 requestTimeoutMillis：后者会掐断 SSE 流式响应（AI 总结、消息流）。
    install(HttpTimeout) {
        connectTimeoutMillis = 10_000
        socketTimeoutMillis = 30_000
    }
}

suspend fun fetchVerifiedZhihuAccount(client: HttpClient): JsonObject? {
    val response = client.get(ZHIHU_ME_URL)
    if (response.status != HttpStatusCode.OK) {
        return null
    }
    return response.jsonObject()
}

suspend fun fetchVerifiedZhihuSession(
    client: HttpClient,
    cookies: Map<String, String>,
    userAgent: String = DEFAULT_ZHIHU_USER_AGENT,
): ZhihuAccountSession? {
    val account = fetchVerifiedZhihuAccount(client) ?: return null
    val profile = ZhihuJson.decodeJson<ZhihuAccountProfileSnapshot>(account)
    return ZhihuAccountSession(
        login = true,
        username = profile.name,
        cookies = cookies.toMutableMap(),
        userAgent = userAgent,
        profile = profile,
        self = account,
    )
}

private val feedNavigationJson = Json {
    ignoreUnknownKeys = true
}

val FeedDisplayItem.navDestination: NavDestination?
    get() = (
        navDestinationJson
            ?.let { runCatching { feedNavigationJson.decodeFromString<NavDestination>(it) }.getOrNull() }
            ?: feed?.target?.navDestination
    )?.let { destination ->
        if (isFiltered) {
            destination
        } else {
            destination.withListPreview(
                title = title,
                authorName = authorName,
                avatarSrc = avatarSrc,
                excerpt = summary,
                authorBadge = authorBadgeV2.officialBadge(),
                createdAt = feed?.target?.createdTime?.takeIf { it > 0L } ?: 0L,
                // 旧数据里持久化的 navDestinationJson 可能没有计数字段，这里从 feed 目标补齐。
                voteUpCount = feed?.target?.listVoteUpCount,
                commentCount = feed?.target?.listCommentCount,
            )
        }
    }

fun NavDestination.toFeedDisplayItemNavDestinationJson(): String = feedNavigationJson.encodeToString<NavDestination>(this)

/** 列表卡片上的赞同数；0 和缺失都当作「没有可信数字」，让详情页画占位骨架。 */
private val Feed.Target.listVoteUpCount: Int?
    get() = when (this) {
        is Feed.AnswerTarget -> voteupCount.takeIf { it > 0 }
        is Feed.ArticleTarget -> voteupCount.takeIf { it > 0 }
        else -> null
    }

private val Feed.Target.listCommentCount: Int?
    get() = when (this) {
        is Feed.AnswerTarget -> commentCount.takeIf { it > 0 }
        is Feed.ArticleTarget -> commentCount.takeIf { it > 0 }
        else -> null
    }

val Feed.Target.navDestination: NavDestination?
    get() = when (this) {
        is Feed.AnswerTarget -> Article(
            title = question.title,
            type = ArticleType.Answer,
            id = id,
            authorName = author?.name ?: "loading...",
            authorBio = author?.headline ?: "",
            avatarSrc = author?.avatarUrl,
            excerpt = excerpt,
            authorId = author?.id.orEmpty(),
            authorUrlToken = author?.urlToken.orEmpty(),
            questionId = question.id,
            authorBadgeJson = author?.badgeV2.officialBadge()?.toRouteJson(),
            authorIsFollowing = author?.isFollowing == true,
            createdAt = createdTime.takeIf { it > 0L } ?: 0L,
            voteUpCount = voteupCount.takeIf { it > 0 },
            commentCount = commentCount.takeIf { it > 0 },
        )

        is Feed.ArticleTarget -> Article(
            title = title,
            type = ArticleType.Article,
            id = id,
            authorName = author.name,
            authorBio = author.headline,
            avatarSrc = author.avatarUrl,
            excerpt = excerpt,
            authorId = author.id,
            authorUrlToken = author.urlToken.orEmpty(),
            authorBadgeJson = author.badgeV2.officialBadge()?.toRouteJson(),
            authorIsFollowing = author.isFollowing,
            createdAt = createdTime.takeIf { it > 0L } ?: 0L,
            voteUpCount = voteupCount.takeIf { it > 0 },
            commentCount = commentCount.takeIf { it > 0 },
        )

        is Feed.PinTarget -> Pin(id = id, authorName = author.name)

        is Feed.QuestionTarget -> Question(
            questionId = id,
            title = title,
        )

        is Feed.VideoTarget -> null
    }

suspend fun fetchHighestQualityZhihuVideoUrl(
    httpClient: HttpClient,
    videoId: String,
    contentId: String,
    contentType: String = "answer",
    xsrfToken: String? = null,
    configureRequest: HttpRequestBuilder.() -> Unit = {},
): String? {
    val response = httpClient.post("https://www.zhihu.com/api/v4/video/play_info?r=$videoId") {
        contentType(ContentType.Application.Json)
        xsrfToken?.let { header("x-xsrftoken", it) }
        header("x-app-za", "OS=webplayer")
        header("x-referer", "")
        setBody(
            """{"content_id":"$contentId","content_type_str":"$contentType","video_id":"$videoId","scene_code":"answer_detail_web","is_only_video":true}""",
        )
        configureRequest()
    }

    return selectHighestQualityZhihuVideoUrl(
        ZhihuJson.json
            .parseToJsonElement(response.bodyAsText())
            .jsonObject,
    )
}

fun selectHighestQualityZhihuVideoUrl(jsonResponse: JsonObject): String? {
    val mp4List = jsonResponse["video_play"]
        ?.jsonObject
        ?.get("playlist")
        ?.jsonObject
        ?.get("mp4")
        ?.jsonArray

    var bestVideo: JsonObject? = null
    var maxBitrate = -1

    mp4List?.forEach { videoElement ->
        val video = videoElement.jsonObject
        val bitrate = video["bitrate"]?.jsonPrimitive?.intOrNull ?: 0
        if (bitrate > maxBitrate) {
            maxBitrate = bitrate
            bestVideo = video
        }
    }

    return bestVideo
        ?.get("url")
        ?.jsonArray
        ?.firstOrNull()
        ?.jsonPrimitive
        ?.content
}

object ZhihuJson {
    val json = Json {
        ignoreUnknownKeys = true
        isLenient = true
        encodeDefaults = true
    }

    @Suppress("FunctionName")
    fun snakeCaseToCamelCase(snakeCase: String): String = snakeCase
        .split("_")
        .joinToString("") { it.replaceFirstChar { char -> char.uppercase() } }
        .replaceFirstChar { it.lowercase() }

    fun snakeCaseToCamelCase(json: JsonElement): JsonElement = when (json) {
        is JsonObject -> buildJsonObject {
            for ((key, value) in json) {
                // cookie/cookies 的子键是服务端签发的动态凭据名，不是模型字段，必须逐字保留。
                put(
                    snakeCaseToCamelCase(key),
                    if (key == "cookie" || key == "cookies") value else snakeCaseToCamelCase(value),
                )
            }
        }
        is JsonArray -> buildJsonArray {
            for (item in json) {
                add(snakeCaseToCamelCase(item))
            }
        }
        else -> json
    }

    inline fun <reified T> decodeJson(json: JsonElement): T =
        this.json.decodeFromJsonElement(snakeCaseToCamelCase(json))

    fun <T> decodeJson(serializer: KSerializer<T>, json: JsonElement): T =
        this.json.decodeFromJsonElement(serializer, snakeCaseToCamelCase(json))
}

typealias FollowedQuestion = FollowedQuestionImpl
typealias FollowedTopic = FollowedTopicImpl
