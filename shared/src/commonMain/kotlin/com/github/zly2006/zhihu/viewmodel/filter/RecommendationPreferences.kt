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

package com.github.zly2006.zhihu.viewmodel.filter

import com.github.zly2006.zhihu.data.FeedDisplayItem
import com.github.zly2006.zhihu.platform.SettingsStore
import kotlin.math.abs
import kotlin.math.roundToInt

/**
 * 内容类型权重。
 *
 * 只参与排序，不改变可见性；默认值保持现状（回答 / 文章 / 问题 1.0，视频 / 想法 0.8），
 * 因此 [isDefault] 为真时首页管线完全不动顺序，避免老用户升级后信息流突然变样。
 */
data class ContentTypeWeights(
    val answer: Double = 1.0,
    val article: Double = 1.0,
    val question: Double = 1.0,
    val video: Double = 0.8,
    val pin: Double = 0.8,
) {
    fun weightOf(contentType: String): Double = when (contentType) {
        ContentType.ANSWER -> answer
        ContentType.ARTICLE -> article
        ContentType.QUESTION -> question
        ContentType.VIDEO -> video
        ContentType.PIN -> pin
        else -> 1.0
    }

    val isDefault: Boolean get() = weights().zip(DEFAULT.weights()).all { (actual, expected) -> abs(actual - expected) < 0.001 }

    private fun weights(): List<Double> = listOf(answer, article, question, video, pin)

    companion object {
        const val MIN_WEIGHT = 0.0
        const val MAX_WEIGHT = 1.5

        const val ANSWER_KEY = "recommendTypeWeight.answer"
        const val ARTICLE_KEY = "recommendTypeWeight.article"
        const val QUESTION_KEY = "recommendTypeWeight.question"
        const val VIDEO_KEY = "recommendTypeWeight.video"
        const val PIN_KEY = "recommendTypeWeight.pin"

        val DEFAULT = ContentTypeWeights()
    }
}

fun SettingsStore.toContentTypeWeights(): ContentTypeWeights = ContentTypeWeights(
    answer = floatWeight(ContentTypeWeights.ANSWER_KEY, ContentTypeWeights.DEFAULT.answer),
    article = floatWeight(ContentTypeWeights.ARTICLE_KEY, ContentTypeWeights.DEFAULT.article),
    question = floatWeight(ContentTypeWeights.QUESTION_KEY, ContentTypeWeights.DEFAULT.question),
    video = floatWeight(ContentTypeWeights.VIDEO_KEY, ContentTypeWeights.DEFAULT.video),
    pin = floatWeight(ContentTypeWeights.PIN_KEY, ContentTypeWeights.DEFAULT.pin),
)

/**
 * 权重以 Float 落盘，读回时会带出 1.3999999 这类二进制误差；这里按两位小数还原，
 * 保证读回值与原值等价，也让 [ContentTypeWeights.isDefault] 能在重启后仍判定为默认。
 */
private fun SettingsStore.floatWeight(
    key: String,
    default: Double,
): Double = (getFloat(key, default.toFloat()) * 100f).roundToInt() / 100.0

fun SettingsStore.putContentTypeWeights(weights: ContentTypeWeights) {
    putFloat(ContentTypeWeights.ANSWER_KEY, weights.answer.toFloat())
    putFloat(ContentTypeWeights.ARTICLE_KEY, weights.article.toFloat())
    putFloat(ContentTypeWeights.QUESTION_KEY, weights.question.toFloat())
    putFloat(ContentTypeWeights.VIDEO_KEY, weights.video.toFloat())
    putFloat(ContentTypeWeights.PIN_KEY, weights.pin.toFloat())
}

/**
 * 推荐偏好的内存索引。
 *
 * 和 [NotInterestedIndex] 分开：负反馈索引只判断「命中 / 未命中」，这里要读具体权重，
 * 而且话题权重是 0–3 的白名单，作者权重是 -2–3 的可正可负。
 */
class RecommendationPreferenceIndex private constructor(
    private val topicWeights: Map<String, Double>,
    private val authorWeights: Map<String, Double>,
) {
    val isEmpty: Boolean
        get() = topicWeights.isEmpty() && authorWeights.isEmpty()

    val topicCount: Int get() = topicWeights.size

    val authorCount: Int get() = authorWeights.size

    fun score(
        authorId: String?,
        topics: List<String>,
    ): Double {
        var score = 0.0
        topics.forEach { topicId -> score += topicWeights[topicId] ?: 0.0 }
        if (!authorId.isNullOrBlank()) {
            score += authorWeights[authorId] ?: 0.0
        }
        return score
    }

    companion object {
        val EMPTY = RecommendationPreferenceIndex(emptyMap(), emptyMap())

        fun from(records: List<RecommendationPreference>): RecommendationPreferenceIndex {
            if (records.isEmpty()) return EMPTY
            val topics = mutableMapOf<String, Double>()
            val authors = mutableMapOf<String, Double>()
            records.forEach { record ->
                when (record.targetType) {
                    RecommendationPreference.TARGET_TOPIC -> topics[record.targetId] = record.weight
                    RecommendationPreference.TARGET_AUTHOR -> authors[record.targetId] = record.weight
                }
            }
            if (topics.isEmpty() && authors.isEmpty()) return EMPTY
            return RecommendationPreferenceIndex(topics, authors)
        }
    }
}

suspend fun RecommendationPreferenceDao.loadIndex(): RecommendationPreferenceIndex =
    RecommendationPreferenceIndex.from(getAll())

/**
 * 按「内容类型权重 + 话题权重和 + 作者权重」稳定重排一页列表。
 *
 * 稳定排序保证同分条目维持服务端原始顺序；没有偏好且类型权重为默认值时直接返回原列表，
 * 让「默认值保持现状」这一条在实现里是结构性的，而不是靠调用方自觉。
 */
fun List<FeedDisplayItem>.rankByRecommendationPreferences(
    index: RecommendationPreferenceIndex,
    typeWeights: ContentTypeWeights = ContentTypeWeights.DEFAULT,
): List<FeedDisplayItem> {
    if (size < 2) return this
    if (index.isEmpty && typeWeights.isDefault) return this
    return withIndex()
        .sortedWith(
            compareByDescending<IndexedValue<FeedDisplayItem>> { indexed ->
                val item = indexed.value
                typeWeights.weightOf(item.resolveContentIdentity().type) +
                    index.score(item.notInterestedAuthorId(), item.notInterestedTopicIds())
            }.thenBy { it.index },
        ).map { it.value }
}

/**
 * 写入或更新一条偏好；权重归零时删除，避免设置页堆满 0 权重条目。
 */
suspend fun RecommendationPreferenceDao.setPreference(
    targetType: String,
    targetId: String,
    label: String = "",
    weight: Double,
): RecommendationPreference? {
    if (targetId.isBlank()) return null
    val clamped = RecommendationPreference.clampWeight(targetType, weight)
    val existing = find(targetType, targetId)
    if (clamped == 0.0) {
        if (existing != null) {
            deleteByTarget(targetType, targetId)
        }
        return null
    }
    val updated = existing?.let { record ->
        record.copy(
            label = label.ifBlank { record.label },
            weight = clamped,
        )
    } ?: RecommendationPreference(
        targetType = targetType,
        targetId = targetId,
        label = label,
        weight = clamped,
    )
    insert(updated)
    maintainLimit()
    return updated
}

/** 累加权重，用于「更多 / 少看」的连续点击；返回夹紧后的新权重。 */
suspend fun RecommendationPreferenceDao.bumpWeight(
    targetType: String,
    targetId: String,
    label: String = "",
    delta: Double,
): Double {
    if (targetId.isBlank() || delta == 0.0) return 0.0
    val current = find(targetType, targetId)?.weight ?: 0.0
    val next = RecommendationPreference.clampWeight(targetType, current + delta)
    setPreference(targetType, targetId, label, next)
    return next
}
