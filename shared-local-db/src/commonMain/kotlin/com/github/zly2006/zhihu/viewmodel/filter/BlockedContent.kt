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
 * 用户主动屏蔽的内容实体。
 *
 * 和 [BlockedFeedRecord] 的区别：[BlockedFeedRecord] 是「这条 feed 为什么没展示」的历史流水，
 * 这里记录的是用户明确要求以后都别再出现的内容或问题，是长期生效的屏蔽名单。
 */
@Entity(
    tableName = BlockedContent.TABLE_NAME,
    indices = [Index(value = ["contentType", "contentId"], unique = true)],
)
data class BlockedContent(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val contentType: String, // answer/article/question/pin/video 等，见 ContentType
    val contentId: String, // 对应类型的 ID
    val title: String, // 展示用的标题，取消屏蔽时也要用
    val authorName: String? = null,
    val authorId: String? = null,
    val questionId: Long? = null, // 回答所属问题；问题级屏蔽时等于 contentId
    val source: String = SOURCE_CONTENT, // 屏蔽来源：单条内容 / 整个问题
    val blockedTime: Long = currentEpochMillis(),
) {
    companion object {
        const val TABLE_NAME = "blocked_contents"

        /** 用户屏蔽的是单条内容。 */
        const val SOURCE_CONTENT = "content"

        /** 用户屏蔽的是整条问题，该问题下的回答全部隐藏。 */
        const val SOURCE_QUESTION = "question"

        const val MAX_RECORDS = 500
    }
}

private fun currentEpochMillis(): Long = Clock.System.now().toEpochMilliseconds()
