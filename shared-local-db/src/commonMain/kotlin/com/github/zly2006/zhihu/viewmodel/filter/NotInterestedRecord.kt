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
 * 「不感兴趣」的负反馈记录。
 *
 * 和 [BlockedContent] 的区别：[BlockedContent] 是用户明确要求永久隐藏的屏蔽名单，
 * 会出现在设置页的「已屏蔽内容」里；这里记录的是推荐偏好，内容级记录只把这一条从推荐里剔除，
 * 作者 / 话题记录只作为弱负信号参与排序，不会隐藏同类内容，也不在屏蔽名单里展示。
 */
@Entity(
    tableName = NotInterestedRecord.TABLE_NAME,
    indices = [Index(value = ["targetType", "targetId"], unique = true)],
)
data class NotInterestedRecord(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val targetType: String, // content / author / topic，见 TARGET_*
    val targetId: String,
    val label: String = "",
    val weight: Double = CONTENT_WEIGHT,
    val createdAt: Long = currentEpochMillis(),
) {
    companion object {
        const val TABLE_NAME = "not_interested_records"

        /** 内容级负反馈：被点的那一条不再出现。 */
        const val TARGET_CONTENT = "content"

        /** 作者级弱负信号：该作者的其他内容只降权，不禁用。 */
        const val TARGET_AUTHOR = "author"

        /** 话题级弱负信号：该话题的其他内容只降权，不禁用。 */
        const val TARGET_TOPIC = "topic"

        /** 内容级负反馈权重，和既有 `recordRecommendationFeedback` 的 -1.0 对齐。 */
        const val CONTENT_WEIGHT = -1.0

        /** 作者 / 话题弱负信号权重，绝对值明显低于显式屏蔽。 */
        const val WEAK_WEIGHT = -0.3

        const val MAX_RECORDS = 1000
    }
}

private fun currentEpochMillis(): Long = Clock.System.now().toEpochMilliseconds()
