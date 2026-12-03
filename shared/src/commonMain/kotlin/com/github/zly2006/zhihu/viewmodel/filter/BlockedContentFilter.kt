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
import com.github.zly2006.zhihu.data.navDestination
import com.github.zly2006.zhihu.navigation.Article

/** 一条被屏蔽内容命中的结果，供过滤管线生成人类可读原因。 */
data class BlockedContentHit(
    val entry: BlockedContent,
    val blockedQuestion: Boolean,
) {
    val reason: String
        get() = if (blockedQuestion) {
            "屏蔽问题：${entry.title}"
        } else {
            "屏蔽内容：${entry.title}"
        }
}

/**
 * 屏蔽名单的内存索引。
 * 列表类页面每加载一页只需读一次数据库，之后逐条比对只在内存里做。
 */
class BlockedContentIndex private constructor(
    private val contentEntries: Map<String, BlockedContent>,
    private val questionEntries: Map<String, BlockedContent>,
) {
    val isEmpty: Boolean get() = contentEntries.isEmpty() && questionEntries.isEmpty()

    /** 先按内容本身匹配，再按所属问题匹配；问题本身被屏蔽时也能命中。 */
    fun match(
        contentType: String,
        contentId: String,
        questionId: Long? = null,
    ): BlockedContentHit? {
        contentEntries[contentKey(contentType, contentId)]?.let { entry ->
            return BlockedContentHit(
                entry = entry,
                blockedQuestion = entry.contentType == ContentType.QUESTION,
            )
        }
        if (contentType != ContentType.QUESTION && questionId != null) {
            questionEntries[questionId.toString()]?.let { entry ->
                return BlockedContentHit(entry = entry, blockedQuestion = true)
            }
        }
        return null
    }

    companion object {
        val EMPTY = BlockedContentIndex(emptyMap(), emptyMap())

        fun from(entries: List<BlockedContent>): BlockedContentIndex {
            if (entries.isEmpty()) return EMPTY
            val byContent = HashMap<String, BlockedContent>(entries.size)
            val byQuestion = HashMap<String, BlockedContent>()
            entries.forEach { entry ->
                byContent[contentKey(entry.contentType, entry.contentId)] = entry
                if (entry.contentType == ContentType.QUESTION) {
                    byQuestion[entry.contentId] = entry
                }
            }
            return BlockedContentIndex(byContent, byQuestion)
        }

        private fun contentKey(
            contentType: String,
            contentId: String,
        ): String = "$contentType:$contentId"
    }
}

suspend fun BlockedContentDao.loadIndex(): BlockedContentIndex = BlockedContentIndex.from(getAll())

/**
 * 从 feed 卡片里取内容身份，顺带取出回答所属问题 ID。
 * 问题 ID 为 0 表示上游没给，按「未知」处理，避免误伤 ID 为 0 的问题。
 */
fun FeedDisplayItem.blockableIdentity(): BlockableIdentity {
    val identity = resolveContentIdentity()
    val questionId = (navDestination as? Article)
        ?.questionId
        ?.takeIf { it > 0L }
    return BlockableIdentity(
        contentType = identity.type,
        contentId = identity.id,
        questionId = questionId,
    )
}

data class BlockableIdentity(
    val contentType: String,
    val contentId: String,
    val questionId: Long? = null,
)

/** 供列表页在展示前统一剔除已被屏蔽的内容。 */
suspend fun filterBlockedDisplayItems(
    items: List<FeedDisplayItem>,
    dao: BlockedContentDao,
): List<FeedDisplayItem> {
    if (items.isEmpty()) return items
    val index = dao.loadIndex()
    if (index.isEmpty) return items
    return items.filter { item ->
        val identity = item.blockableIdentity()
        index.match(identity.contentType, identity.contentId, identity.questionId) == null
    }
}
