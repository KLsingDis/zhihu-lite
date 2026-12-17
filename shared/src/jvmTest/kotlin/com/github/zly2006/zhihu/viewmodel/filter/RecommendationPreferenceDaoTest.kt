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

import com.github.zly2006.zhihu.platform.MapSettingsStore
import kotlinx.coroutines.test.runTest
import kotlin.io.path.createTempDirectory
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class RecommendationPreferenceDaoTest {
    @Test
    fun setPreferenceInsertsAndUpdatesSameTarget() = runTest {
        val database = openDatabase()
        val dao = database.recommendationPreferenceDao()

        dao.setPreference(
            targetType = RecommendationPreference.TARGET_TOPIC,
            targetId = "7",
            label = "话题 #7",
            weight = 1.0,
        )
        dao.setPreference(
            targetType = RecommendationPreference.TARGET_TOPIC,
            targetId = "7",
            label = "话题 #7",
            weight = 3.0,
        )

        val records = dao.getAll()
        assertEquals(1, records.size)
        assertEquals(3.0, records.single().weight)
        database.close()
    }

    @Test
    fun setPreferenceDeletesWhenWeightBecomesZero() = runTest {
        val database = openDatabase()
        val dao = database.recommendationPreferenceDao()

        dao.setPreference(RecommendationPreference.TARGET_AUTHOR, "author-a", weight = 2.0)
        dao.setPreference(RecommendationPreference.TARGET_AUTHOR, "author-a", weight = 0.0)

        assertEquals(0, dao.count())
        database.close()
    }

    @Test
    fun bumpClampsAndDeletesAtNeutral() = runTest {
        val database = openDatabase()
        val dao = database.recommendationPreferenceDao()

        assertEquals(1.0, dao.bumpWeight(RecommendationPreference.TARGET_TOPIC, "7", delta = 1.0))
        assertEquals(2.0, dao.bumpWeight(RecommendationPreference.TARGET_TOPIC, "7", delta = 1.0))
        assertEquals(3.0, dao.bumpWeight(RecommendationPreference.TARGET_TOPIC, "7", delta = 1.0))
        assertEquals(
            RecommendationPreference.MAX_TOPIC_WEIGHT,
            dao.bumpWeight(RecommendationPreference.TARGET_TOPIC, "7", delta = 1.0),
        )

        assertEquals(-1.0, dao.bumpWeight(RecommendationPreference.TARGET_AUTHOR, "author-a", delta = -1.0))
        assertEquals(
            RecommendationPreference.MIN_AUTHOR_WEIGHT,
            dao.bumpWeight(RecommendationPreference.TARGET_AUTHOR, "author-a", delta = -1.0),
        )
        assertEquals(0.0, dao.bumpWeight(RecommendationPreference.TARGET_AUTHOR, "author-a", delta = 2.0))
        assertNull(dao.find(RecommendationPreference.TARGET_AUTHOR, "author-a"))
        database.close()
    }

    @Test
    fun maintainLimitKeepsNewestRecords() = runTest {
        val database = openDatabase()
        val dao = database.recommendationPreferenceDao()
        repeat(5) { index ->
            dao.insert(
                RecommendationPreference(
                    targetType = RecommendationPreference.TARGET_TOPIC,
                    targetId = "topic-$index",
                    weight = 1.0,
                    createdAt = index.toLong(),
                ),
            )
        }

        dao.maintainLimit(limit = 3)

        assertEquals(
            listOf("topic-4", "topic-3", "topic-2"),
            dao.getAll().map { it.targetId },
        )
        database.close()
    }

    @Test
    fun loadIndexReflectsStoredPreferences() = runTest {
        val database = openDatabase()
        val dao = database.recommendationPreferenceDao()
        dao.setPreference(RecommendationPreference.TARGET_TOPIC, "7", weight = 2.0)
        dao.setPreference(RecommendationPreference.TARGET_AUTHOR, "author-a", weight = -1.0)

        val index = dao.loadIndex()

        assertEquals(2.0, index.score(null, listOf("7")))
        assertEquals(1.0, index.score("author-a", listOf("7")))
        database.close()
    }

    @Test
    fun backupRoundTripKeepsPreferences() = runTest {
        val source = openDatabase()
        source.recommendationPreferenceDao().setPreference(
            RecommendationPreference.TARGET_TOPIC,
            "7",
            "话题 #7",
            weight = 2.0,
        )
        source.recommendationPreferenceDao().setPreference(
            RecommendationPreference.TARGET_AUTHOR,
            "author-a",
            "作者甲",
            weight = -1.0,
        )
        val json = encodeBlocklistBackup(
            keywordDao = source.blockedKeywordDao(),
            userDao = source.blockedUserDao(),
            questionAuthorDao = source.blockedQuestionAuthorDao(),
            topicDao = source.blockedTopicDao(),
            recommendationPreferenceDao = source.recommendationPreferenceDao(),
        )
        source.close()

        val target = openDatabase()
        importBlocklistBackupFromJsonText(
            keywordDao = target.blockedKeywordDao(),
            userDao = target.blockedUserDao(),
            questionAuthorDao = target.blockedQuestionAuthorDao(),
            topicDao = target.blockedTopicDao(),
            text = json,
            recommendationPreferenceDao = target.recommendationPreferenceDao(),
        )

        val preferenceDao = target.recommendationPreferenceDao()
        val topic = preferenceDao.find(RecommendationPreference.TARGET_TOPIC, "7")
        val author = preferenceDao.find(RecommendationPreference.TARGET_AUTHOR, "author-a")
        assertNotNull(topic)
        assertEquals(2.0, topic.weight)
        assertEquals("话题 #7", topic.label)
        assertNotNull(author)
        assertEquals(-1.0, author.weight)
        assertEquals("作者甲", author.label)
        target.close()
    }

    @Test
    fun backupWithoutPreferenceFieldStaysCompatible() = runTest {
        val target = openDatabase()

        val summary = importBlocklistBackupFromJsonText(
            keywordDao = target.blockedKeywordDao(),
            userDao = target.blockedUserDao(),
            questionAuthorDao = target.blockedQuestionAuthorDao(),
            topicDao = target.blockedTopicDao(),
            text = """{"version":3,"keywords":[{"keyword":"noise"}]}""",
            recommendationPreferenceDao = target.recommendationPreferenceDao(),
        )

        assertEquals(1, target.blockedKeywordDao().getAllKeywords().size)
        assertEquals(0, target.recommendationPreferenceDao().count())
        assertTrue(summary.contains("偏好 0"))
        target.close()
    }

    @Test
    fun backupRoundTripRestoresDefaultTypeWeightsOverCustomWeights() = runTest {
        val source = openDatabase()
        val sourceSettings = MapSettingsStore()
        sourceSettings.putContentTypeWeights(ContentTypeWeights.DEFAULT)
        val json = encodeBlocklistBackup(
            keywordDao = source.blockedKeywordDao(),
            userDao = source.blockedUserDao(),
            questionAuthorDao = source.blockedQuestionAuthorDao(),
            topicDao = source.blockedTopicDao(),
            recommendationPreferenceDao = source.recommendationPreferenceDao(),
            settingsStore = sourceSettings,
        )
        source.close()

        val target = openDatabase()
        val targetSettings = MapSettingsStore()
        val custom = ContentTypeWeights(answer = 1.5, article = 0.2, question = 0.0, video = 1.4, pin = 0.5)
        targetSettings.putContentTypeWeights(custom)
        val summary = importBlocklistBackupFromJsonText(
            keywordDao = target.blockedKeywordDao(),
            userDao = target.blockedUserDao(),
            questionAuthorDao = target.blockedQuestionAuthorDao(),
            topicDao = target.blockedTopicDao(),
            text = json,
            recommendationPreferenceDao = target.recommendationPreferenceDao(),
            settingsStore = targetSettings,
        )

        assertEquals(ContentTypeWeights.DEFAULT, targetSettings.toContentTypeWeights())
        assertTrue(summary.contains("类型权重 已恢复"))
        target.close()
    }

    @Test
    fun oldBackupWithoutTypeWeightsDoesNotOverwriteExistingWeights() = runTest {
        val target = openDatabase()
        val targetSettings = MapSettingsStore()
        val custom = ContentTypeWeights(answer = 1.5, article = 0.2, question = 0.0, video = 1.4, pin = 0.5)
        targetSettings.putContentTypeWeights(custom)

        val summary = importBlocklistBackupFromJsonText(
            keywordDao = target.blockedKeywordDao(),
            userDao = target.blockedUserDao(),
            questionAuthorDao = target.blockedQuestionAuthorDao(),
            topicDao = target.blockedTopicDao(),
            text = """{"version":4,"keywords":[{"keyword":"noise"}]}""",
            recommendationPreferenceDao = target.recommendationPreferenceDao(),
            settingsStore = targetSettings,
        )

        assertEquals(custom, targetSettings.toContentTypeWeights())
        assertTrue(summary.contains("类型权重 未包含"))
        target.close()
    }

    @Test
    fun invalidTypeWeightsAreRejectedWithoutOverwritingExistingWeights() = runTest {
        val target = openDatabase()
        val targetSettings = MapSettingsStore()
        val custom = ContentTypeWeights(answer = 1.5, article = 0.2, question = 0.0, video = 1.4, pin = 0.5)
        targetSettings.putContentTypeWeights(custom)

        val summary = importBlocklistBackupFromJsonText(
            keywordDao = target.blockedKeywordDao(),
            userDao = target.blockedUserDao(),
            questionAuthorDao = target.blockedQuestionAuthorDao(),
            topicDao = target.blockedTopicDao(),
            text = """{"version":5,"contentTypeWeights":{"answer":9.0,"article":1.0,"question":1.0,"video":0.8,"pin":0.8}}""",
            recommendationPreferenceDao = target.recommendationPreferenceDao(),
            settingsStore = targetSettings,
        )

        assertEquals(custom, targetSettings.toContentTypeWeights())
        assertTrue(summary.contains("类型权重 无效"))
        target.close()
    }

    private fun openDatabase(): ContentFilterDatabase = getContentFilterDatabase(
        createTempDirectory("recommendation-preference-room")
            .resolve("recommendation-preference.db")
            .toFile(),
    )
}
