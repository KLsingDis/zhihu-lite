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

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import kotlin.time.Clock

/**
 * 推荐偏好的正向 / 弱负向权重。
 *
 * 与 [NotInterestedRecord] 的区别：那张表记录「不感兴趣」一次点击产生的三类信号，
 * 这张表是可长期编辑的兴趣画像——话题权重 0–3、作者权重 -2–3。
 * 权重只参与排序，不改变任何内容的可见性。
 */
@Entity(
    tableName = RecommendationPreference.TABLE_NAME,
    indices = [Index(value = ["targetType", "targetId"], unique = true)],
)
data class RecommendationPreference(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val targetType: String, // topic / author，见 TARGET_*
    val targetId: String,
    val label: String = "",
    val weight: Double,
    val createdAt: Long = recommendationPreferenceEpochMillis(),
) {
    companion object {
        const val TABLE_NAME = "recommendation_preferences"

        const val TARGET_TOPIC = "topic"
        const val TARGET_AUTHOR = "author"

        /** 话题白名单只加权、不排除，0 表示不加权。 */
        const val MIN_TOPIC_WEIGHT = 0.0
        const val MAX_TOPIC_WEIGHT = 3.0

        /** 作者可弱负向（少看）也可正向（更多），绝对值显著低于显式屏蔽。 */
        const val MIN_AUTHOR_WEIGHT = -2.0
        const val MAX_AUTHOR_WEIGHT = 3.0

        const val MAX_RECORDS = 500

        fun clampWeight(
            targetType: String,
            weight: Double,
        ): Double = when (targetType) {
            TARGET_TOPIC -> weight.coerceIn(MIN_TOPIC_WEIGHT, MAX_TOPIC_WEIGHT)
            TARGET_AUTHOR -> weight.coerceIn(MIN_AUTHOR_WEIGHT, MAX_AUTHOR_WEIGHT)
            else -> weight
        }
    }
}

private fun recommendationPreferenceEpochMillis(): Long = Clock.System.now().toEpochMilliseconds()
