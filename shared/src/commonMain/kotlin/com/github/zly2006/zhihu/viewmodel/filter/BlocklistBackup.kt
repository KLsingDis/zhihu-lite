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

import com.github.zly2006.zhihu.platform.SettingsStore
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlin.math.roundToInt
import kotlin.time.Clock

@Serializable
data class BlocklistBackup(
    val version: Int = 5,
    val exportTime: Long = Clock.System.now().toEpochMilliseconds(),
    val keywords: List<KeywordBackup> = emptyList(),
    val nlpKeywords: List<NlpKeywordBackup> = emptyList(),
    val users: List<UserBackup> = emptyList(),
    val questionAuthors: List<UserBackup> = emptyList(),
    val topics: List<TopicBackup> = emptyList(),
    val topicPreferences: List<PreferenceBackup> = emptyList(),
    val authorPreferences: List<PreferenceBackup> = emptyList(),
    val contentTypeWeights: TypeWeightBackup? = null,
)

@Serializable
data class KeywordBackup(
    val keyword: String,
    val caseSensitive: Boolean = false,
    val isRegex: Boolean = false,
)

@Serializable
data class NlpKeywordBackup(
    val keyword: String,
)

@Serializable
data class UserBackup(
    val userId: String,
    val userName: String,
    val urlToken: String = "",
    val avatarUrl: String = "",
)

@Serializable
data class TopicBackup(
    val topicId: String,
    val topicName: String,
)

/** 推荐偏好的备份项：类型由所在字段（话题 / 作者）决定，这里只存 id、标签和权重。 */
@Serializable
data class PreferenceBackup(
    val targetId: String,
    val label: String = "",
    val weight: Double = 0.0,
)

/** 内容类型权重备份；5 个字段必须齐全，避免半截 JSON 静默补默认值覆盖现有设置。 */
@Serializable
data class TypeWeightBackup(
    val answer: Double,
    val article: Double,
    val question: Double,
    val video: Double,
    val pin: Double,
)

private fun ContentTypeWeights.toBackup(): TypeWeightBackup = TypeWeightBackup(
    answer = answer,
    article = article,
    question = question,
    video = video,
    pin = pin,
)

private fun TypeWeightBackup.toContentTypeWeightsOrNull(): ContentTypeWeights? {
    val values = listOf(answer, article, question, video, pin)
    if (values.any { !it.isFinite() || it < ContentTypeWeights.MIN_WEIGHT || it > ContentTypeWeights.MAX_WEIGHT }) {
        return null
    }

    fun Double.rounded(): Double = (this * 100.0).roundToInt() / 100.0
    return ContentTypeWeights(
        answer = answer.rounded(),
        article = article.rounded(),
        question = question.rounded(),
        video = video.rounded(),
        pin = pin.rounded(),
    )
}

data class BlocklistStats(
    val keywordCount: Int,
    val userCount: Int,
    val topicCount: Int,
    val questionAuthorCount: Int = 0,
)

private val blocklistBackupJson = Json {
    ignoreUnknownKeys = true
    prettyPrint = true
}

suspend fun encodeBlocklistBackup(
    keywordDao: BlockedKeywordDao,
    userDao: BlockedUserDao,
    questionAuthorDao: BlockedQuestionAuthorDao,
    topicDao: BlockedTopicDao,
    recommendationPreferenceDao: RecommendationPreferenceDao? = null,
    settingsStore: SettingsStore? = null,
): String {
    val allKeywords = keywordDao.getAllKeywords()
    val users = userDao.getAllUsers()
    val questionAuthors = questionAuthorDao.getAllUsers()
    val topics = topicDao.getAllTopics()
    val preferences = recommendationPreferenceDao?.getAll().orEmpty()

    val backup = BlocklistBackup(
        keywords = allKeywords
            .filter { it.getKeywordTypeEnum() == KeywordType.EXACT_MATCH }
            .map { KeywordBackup(it.keyword, it.caseSensitive, it.isRegex) },
        nlpKeywords = allKeywords
            .filter { it.getKeywordTypeEnum() == KeywordType.NLP_SEMANTIC }
            .map { NlpKeywordBackup(it.keyword) },
        users = users.map { UserBackup(it.userId, it.userName, it.urlToken ?: "", it.avatarUrl ?: "") },
        questionAuthors = questionAuthors.map { UserBackup(it.userId, it.userName, it.urlToken ?: "", it.avatarUrl ?: "") },
        topics = topics.map { TopicBackup(it.topicId, it.topicName) },
        topicPreferences = preferences
            .filter { it.targetType == RecommendationPreference.TARGET_TOPIC }
            .map { PreferenceBackup(it.targetId, it.label, it.weight) },
        authorPreferences = preferences
            .filter { it.targetType == RecommendationPreference.TARGET_AUTHOR }
            .map { PreferenceBackup(it.targetId, it.label, it.weight) },
        contentTypeWeights = settingsStore?.toContentTypeWeights()?.toBackup(),
    )

    return blocklistBackupJson.encodeToString(BlocklistBackup.serializer(), backup)
}

suspend fun importBlocklistBackupFromJsonText(
    keywordDao: BlockedKeywordDao,
    userDao: BlockedUserDao,
    questionAuthorDao: BlockedQuestionAuthorDao,
    topicDao: BlockedTopicDao,
    text: String,
    recommendationPreferenceDao: RecommendationPreferenceDao? = null,
    settingsStore: SettingsStore? = null,
): String {
    val backup = blocklistBackupJson.decodeFromString(BlocklistBackup.serializer(), text)

    backup.keywords.filter { it.keyword.isNotBlank() }.forEach { kw ->
        keywordDao.insertKeyword(
            BlockedKeyword(
                keyword = kw.keyword,
                keywordType = KeywordType.EXACT_MATCH.name,
                caseSensitive = kw.caseSensitive,
                isRegex = kw.isRegex,
            ),
        )
    }
    backup.nlpKeywords.filter { it.keyword.isNotBlank() }.forEach { kw ->
        keywordDao.insertKeyword(
            BlockedKeyword(keyword = kw.keyword, keywordType = KeywordType.NLP_SEMANTIC.name),
        )
    }
    backup.users.filter { it.userId.isNotBlank() }.forEach { user ->
        userDao.insertUser(
            BlockedUser(
                userId = user.userId,
                userName = user.userName,
                urlToken = user.urlToken.takeIf { it.isNotBlank() },
                avatarUrl = user.avatarUrl.takeIf { it.isNotBlank() },
            ),
        )
    }
    backup.questionAuthors.filter { it.userId.isNotBlank() }.forEach { user ->
        questionAuthorDao.insertUser(
            BlockedQuestionAuthor(
                userId = user.userId,
                userName = user.userName,
                urlToken = user.urlToken.takeIf { it.isNotBlank() },
                avatarUrl = user.avatarUrl.takeIf { it.isNotBlank() },
            ),
        )
    }
    backup.topics.filter { it.topicId.isNotBlank() }.forEach { topic ->
        topicDao.insertTopic(BlockedTopic(topicId = topic.topicId, topicName = topic.topicName))
    }
    // 老版本备份没有偏好字段，这里用默认空列表兼容；导入会覆盖同 id 的现有权重。
    recommendationPreferenceDao?.let { dao ->
        backup.topicPreferences
            .filter { it.targetId.isNotBlank() && it.weight > 0.0 }
            .forEach { preference ->
                dao.setPreference(
                    targetType = RecommendationPreference.TARGET_TOPIC,
                    targetId = preference.targetId,
                    label = preference.label,
                    weight = preference.weight,
                )
            }
        backup.authorPreferences
            .filter { it.targetId.isNotBlank() && it.weight != 0.0 }
            .forEach { preference ->
                dao.setPreference(
                    targetType = RecommendationPreference.TARGET_AUTHOR,
                    targetId = preference.targetId,
                    label = preference.label,
                    weight = preference.weight,
                )
            }
    }

    val weightBackup = if (backup.version >= 5) backup.contentTypeWeights else null
    val restoredWeights = weightBackup?.toContentTypeWeightsOrNull()
    val weightStatus = when {
        weightBackup == null -> "未包含"
        restoredWeights == null -> "无效"
        settingsStore == null -> "跳过"
        else -> {
            settingsStore.putContentTypeWeights(restoredWeights)
            "已恢复"
        }
    }

    return "关键词 ${backup.keywords.size} · NLP ${backup.nlpKeywords.size} · 用户 ${backup.users.size} · " +
        "提问者 ${backup.questionAuthors.size} · 主题 ${backup.topics.size} · " +
        "偏好 ${backup.topicPreferences.size + backup.authorPreferences.size} · 类型权重 $weightStatus"
}
