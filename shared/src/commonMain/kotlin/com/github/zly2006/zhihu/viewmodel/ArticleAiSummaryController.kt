/*
 * Zhihu++ - Free & Ad-Free Zhihu client for all platforms.
 * Copyright (C) 2024-2026, zly2006 <i@zly2006.me>
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as
 * published by the Free Software Foundation (version 3 only).
 *
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE. See the
 * GNU Affero General Public License for more details.
 *
 * You should have received a copy of the GNU Affero General Public License
 * along with this program. If not, see <https://www.gnu.org/licenses/>.
 */

package com.github.zly2006.zhihu.viewmodel

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.github.zly2006.zhihu.data.ZhihuJson
import com.github.zly2006.zhihu.navigation.Article
import com.github.zly2006.zhihu.navigation.ArticleType
import com.github.zly2006.zhihu.util.Log
import com.github.zly2006.zhihu.util.SummaryTextAccumulator
import com.github.zly2006.zhihu.util.UserReadableException
import com.github.zly2006.zhihu.util.ZhidaSummarySsePayload
import com.github.zly2006.zhihu.util.buildZhidaSummaryRequest
import com.github.zly2006.zhihu.util.decodeZhidaAnswerData
import com.github.zly2006.zhihu.util.decodeZhidaStreamErrorMessage
import com.github.zly2006.zhihu.util.isZhidaDoneMarker
import com.github.zly2006.zhihu.util.jsonObject
import com.github.zly2006.zhihu.util.parseZhidaSsePayload
import com.github.zly2006.zhihu.util.serializeZhidaSummaryRequest
import com.github.zly2006.zhihu.util.toUserFacingError
import io.ktor.client.HttpClient
import io.ktor.client.request.accept
import io.ktor.client.request.setBody
import io.ktor.client.statement.bodyAsChannel
import io.ktor.client.statement.bodyAsText
import io.ktor.http.ContentType
import io.ktor.http.contentType
import io.ktor.http.isSuccess
import io.ktor.utils.io.readLine
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive

private const val AI_SUMMARY_TAG = "ArticleAiSummary"
private const val AI_SUMMARY_URL = "https://www.zhihu.com/ai_ingress/stream/completion"
private const val AI_SUMMARY_UI_FLUSH_INTERVAL_MS = 50L
private const val AI_SUMMARY_STATUS_ERROR_THRESHOLD = 400

private sealed interface SummaryStreamEvent {
    data class Append(
        val chunk: String,
    ) : SummaryStreamEvent

    data class Replace(
        val text: String,
    ) : SummaryStreamEvent

    data object Completed : SummaryStreamEvent

    data class Failed(
        val error: Throwable,
    ) : SummaryStreamEvent
}

private class SummaryServiceException(
    message: String,
) : Exception(message),
    UserReadableException

// 仅在 viewModelScope（主线程）读写，避免在 commonMain 引入平台特定锁。
private object AiSummaryCache {
    private const val MAX_ENTRIES = 24
    private val entries = LinkedHashMap<String, String>()

    private fun key(article: Article): String = "${article.type.name}:${article.id}"

    fun get(article: Article): String? = entries[key(article)]

    fun put(article: Article, summary: String) {
        val key = key(article)
        entries.remove(key)
        entries[key] = summary
        while (entries.size > MAX_ENTRIES) {
            val oldestKey = entries.keys.firstOrNull() ?: break
            entries.remove(oldestKey)
        }
    }
}

internal class ArticleAiSummaryController(
    private val scope: CoroutineScope,
    private val article: Article,
    private val httpClient: HttpClient?,
    private val titleProvider: () -> String,
) {
    var text by mutableStateOf(AiSummaryCache.get(article).orEmpty())
        private set
    var error by mutableStateOf<String?>(null)
        private set
    var loading by mutableStateOf(false)
        private set

    private var job: Job? = null
    private var requestToken = 0L
    private var activeAccumulator: SummaryTextAccumulator? = null
    private var activeAccumulatorDirty = false

    fun request(environment: ZhihuApiEnvironment, force: Boolean) {
        if (httpClient == null) {
            error = "未初始化网络客户端"
            return
        }
        if (!force) {
            if (loading || text.isNotBlank() || error != null) return
            val cached = AiSummaryCache.get(article)
            if (cached != null) {
                text = cached
                error = null
                return
            }
        }

        job?.cancel()
        val token = ++requestToken
        job = scope.launch {
            if (requestToken != token) return@launch
            loading = true
            error = null
            text = ""
            try {
                val events = Channel<SummaryStreamEvent>(Channel.UNLIMITED)
                val producer = launch(Dispatchers.Default) {
                    try {
                        streamSummary(environment) { event -> events.trySend(event) }
                        events.trySend(SummaryStreamEvent.Completed)
                    } catch (e: CancellationException) {
                        throw e
                    } catch (e: Exception) {
                        events.trySend(SummaryStreamEvent.Failed(e))
                    } finally {
                        events.close()
                    }
                }

                val accumulator = SummaryTextAccumulator()
                activeAccumulator = accumulator
                activeAccumulatorDirty = false

                fun publishIfDirty() {
                    if (!activeAccumulatorDirty) return
                    text = accumulator.snapshot()
                    activeAccumulatorDirty = false
                }
                val flusher = launch {
                    while (isActive) {
                        delay(AI_SUMMARY_UI_FLUSH_INTERVAL_MS)
                        if (requestToken == token) publishIfDirty()
                    }
                }

                var failure: Throwable? = null
                try {
                    for (event in events) {
                        if (requestToken != token) break
                        when (event) {
                            is SummaryStreamEvent.Append -> {
                                accumulator.appendChunk(event.chunk)
                                activeAccumulatorDirty = true
                            }

                            is SummaryStreamEvent.Replace -> {
                                accumulator.replace(event.text)
                                activeAccumulatorDirty = true
                            }

                            SummaryStreamEvent.Completed -> break

                            is SummaryStreamEvent.Failed -> {
                                failure = event.error
                                break
                            }
                        }
                    }
                } finally {
                    flusher.cancel()
                    producer.cancel()
                    if (requestToken == token) {
                        publishIfDirty()
                        activeAccumulator = null
                        activeAccumulatorDirty = false
                    }
                }

                if (requestToken != token) return@launch
                when {
                    failure != null -> {
                        Log.e(AI_SUMMARY_TAG, "Failed to summarize article", failure)
                        error = failure.toSummaryErrorMessage()
                    }

                    accumulator.isBlank() -> {
                        error = "未返回可显示的总结内容"
                    }

                    else -> {
                        val result = accumulator.snapshot()
                        text = result
                        AiSummaryCache.put(article, result)
                    }
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                if (requestToken == token) {
                    Log.e(AI_SUMMARY_TAG, "Failed to summarize article", e)
                    error = e.toSummaryErrorMessage()
                }
            } finally {
                if (requestToken == token) loading = false
            }
        }
    }

    fun stop() {
        requestToken++
        if (activeAccumulatorDirty) {
            activeAccumulator?.let { text = it.snapshot() }
        }
        activeAccumulator = null
        activeAccumulatorDirty = false
        job?.cancel()
        job = null
        loading = false
    }

    private suspend fun streamSummary(
        environment: ZhihuApiEnvironment,
        onEvent: (SummaryStreamEvent) -> Unit,
    ) = withContext(Dispatchers.Default) {
        val contentType = when (article.type) {
            ArticleType.Answer -> "answer"
            ArticleType.Article -> "article"
        }
        val request = buildZhidaSummaryRequest(
            contentId = article.id,
            contentType = contentType,
            title = titleProvider().ifBlank { "知乎内容" },
        )
        val response = environment.post(AI_SUMMARY_URL) {
            accept(ContentType.Text.EventStream)
            contentType(ContentType.Application.Json)
            setBody(serializeZhidaSummaryRequest(request))
        }
        if (!response.status.isSuccess()) {
            val errorBody = response.bodyAsText()
            val status = response.status.value
            val message = parseSummaryErrorMessage(errorBody) ?: "总结请求失败（HTTP $status）"
            throw SummaryServiceException(message)
        }

        val channel = response.bodyAsChannel()
        var seenAnswerEvent = false
        var streamEnded = false
        var frameEvent: String? = null
        val frameDataLines = mutableListOf<String>()

        fun handlePayload(payload: ZhidaSummarySsePayload) {
            when (payload.event.lowercase()) {
                "answer" -> {
                    val answer = decodeZhidaAnswerData(payload.data)
                    if (answer == null) {
                        Log.w(AI_SUMMARY_TAG, "Failed to decode answer SSE payload")
                        return
                    }
                    val status = answer.status
                    if (status != null && status >= AI_SUMMARY_STATUS_ERROR_THRESHOLD) {
                        throw SummaryServiceException(answer.summary.ifBlank { "总结失败（状态 $status）" })
                    }
                    if (answer.summary.isBlank()) return
                    seenAnswerEvent = true
                    if (answer.delta) {
                        onEvent(SummaryStreamEvent.Append(answer.summary))
                    } else {
                        onEvent(SummaryStreamEvent.Replace(answer.summary))
                    }
                }

                "error" -> {
                    val message = decodeZhidaStreamErrorMessage(payload.data) ?: "总结失败"
                    throw SummaryServiceException(message)
                }

                "end" -> streamEnded = true
                else -> Unit
            }
        }

        fun flushFrame() {
            if (frameDataLines.isEmpty()) return
            val joinedData = frameDataLines.joinToString("\n")
            frameDataLines.clear()
            val payload = parseZhidaSsePayload(joinedData, frameEvent)
            if (payload == null) {
                if (!isZhidaDoneMarker(joinedData)) {
                    Log.w(
                        AI_SUMMARY_TAG,
                        "Unparsed SSE frame event=${frameEvent ?: "-"} len=${joinedData.length}",
                    )
                }
                return
            }
            handlePayload(payload)
        }

        while (!streamEnded) {
            val rawLine = channel.readLine() ?: break
            val line = rawLine.removeSuffix("\r")
            when {
                line.startsWith("event:") -> {
                    frameEvent = sseFieldValue(line, "event:").trim()
                }

                line.startsWith("data:") -> {
                    frameDataLines += sseFieldValue(line, "data:")
                }

                line.isBlank() -> {
                    flushFrame()
                    frameEvent = null
                }

                line.startsWith(":") -> Unit
                else -> Unit
            }
        }

        if (!streamEnded) {
            flushFrame()
        }
        if (!seenAnswerEvent) {
            Log.w(AI_SUMMARY_TAG, "Summary stream ended without answer events")
        }
    }
}

private fun sseFieldValue(line: String, field: String): String {
    val raw = line.substringAfter(field)
    return if (raw.startsWith(" ")) raw.drop(1) else raw
}

private fun parseSummaryErrorMessage(responseBody: String): String? = runCatching {
    val json = ZhihuJson.json.parseToJsonElement(responseBody).jsonObject
    json["error"]
        ?.jsonObject
        ?.get("message")
        ?.jsonPrimitive
        ?.contentOrNull
        ?: json["message"]?.jsonPrimitive?.contentOrNull
}.getOrNull()

private fun Throwable.toSummaryErrorMessage(): String = when (this) {
    is SummaryServiceException -> message ?: "总结失败"
    else -> toUserFacingError("生成总结").toSingleLine()
}
