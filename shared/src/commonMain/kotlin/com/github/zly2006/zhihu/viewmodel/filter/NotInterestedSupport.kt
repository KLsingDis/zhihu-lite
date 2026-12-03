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

import com.github.zly2006.zhihu.data.DataHolder
import com.github.zly2006.zhihu.data.Feed
import com.github.zly2006.zhihu.data.FeedDisplayItem
import com.github.zly2006.zhihu.data.target

/** 「不感兴趣」的一条待写入记录。 */
data class NotInterestedTarget(
    val targetType: String,
    val targetId: String,
    val label: String,
) {
    fun toRecord(weight: Double): NotInterestedRecord = NotInterestedRecord(
        targetType = targetType,
        targetId = targetId,
        label = label,
        weight = weight,
    )
}

/**
 * 一次「不感兴趣」产生的三类负反馈。
 *
 * [content] 是内容级负反馈，被点的那一条以后不再出现；[author] 和 [topics] 是弱负信号，
 * 只参与排序，不会隐藏同类内容。
 */
data class NotInterestedSignals(
    val content: NotInterestedTarget,
    val author: NotInterestedTarget?,
    val topics: List<NotInterestedTarget>,
) {
    val allTargets: List<NotInterestedTarget>
        get() = listOf(content) + listOfNotNull(author) + topics

    fun toRecords(): List<NotInterestedRecord> = buildList {
        add(content.toRecord(NotInterestedRecord.CONTENT_WEIGHT))
        author?.let { add(it.toRecord(NotInterestedRecord.WEAK_WEIGHT)) }
        topics.forEach { add(it.toRecord(NotInterestedRecord.WEAK_WEIGHT)) }
    }
}

internal fun notInterestedContentKey(
    contentType: String,
    contentId: String,
): String = "$contentType:$contentId"

/** 从卡片里提取内容 / 作者 / 话题三类负反馈；拿不到内容身份时返回 null。 */
fun FeedDisplayItem.toNotInterestedSignals(): NotInterestedSignals? {
    val identity = resolveContentIdentity()
    if (identity.type == "unknown" || identity.id.isBlank()) return null

    val displayTitle = title.take(40).ifBlank { "无标题内容" }
    val content = NotInterestedTarget(
        targetType = NotInterestedRecord.TARGET_CONTENT,
        targetId = notInterestedContentKey(identity.type, identity.id),
        label = displayTitle,
    )
    val authorId = notInterestedAuthorId()
    val author = authorId?.let {
        NotInterestedTarget(
            targetType = NotInterestedRecord.TARGET_AUTHOR,
            targetId = it,
            label = notInterestedAuthorName().orEmpty(),
        )
    }
    val topics = notInterestedTopicIds().map { topicId ->
        NotInterestedTarget(
            targetType = NotInterestedRecord.TARGET_TOPIC,
            targetId = topicId,
            label = "",
        )
    }
    return NotInterestedSignals(content = content, author = author, topics = topics)
}

internal fun FeedDisplayItem.notInterestedAuthorId(): String? {
    feed
        ?.target
        ?.author
        ?.id
        ?.takeIf { it.isNotBlank() }
        ?.let { return it }
    return when (val content = raw) {
        is DataHolder.Answer -> content.author.id
        is DataHolder.Article -> content.author.id
        is DataHolder.Pin -> content.author.id
        is DataHolder.Question -> content.author.id
        else -> null
    }?.takeIf { it.isNotBlank() }
}

internal fun FeedDisplayItem.notInterestedAuthorName(): String? {
    feed
        ?.target
        ?.author
        ?.name
        ?.takeIf { it.isNotBlank() }
        ?.let { return it }
    return when (val content = raw) {
        is DataHolder.Answer -> content.author.name
        is DataHolder.Article -> content.author.name
        is DataHolder.Pin -> content.author.name
        is DataHolder.Question -> content.author.name
        else -> null
    }?.takeIf { it.isNotBlank() }
}

internal fun FeedDisplayItem.notInterestedTopicIds(): List<String> {
    val fromFeed = when (val target = feed?.target) {
        is Feed.AnswerTarget -> target.question.boundTopicIds
        is Feed.QuestionTarget -> target.boundTopicIds
        else -> emptyList()
    }.map { it.toString() }
    if (fromFeed.isNotEmpty()) return fromFeed
    return raw?.let { extractTopicIds(it) }.orEmpty()
}

/**
 * 「不感兴趣」负反馈的内存索引。
 * 列表每加载一页只读一次库，之后逐条比对都在内存里做。
 */
class NotInterestedIndex private constructor(
    private val contentKeys: Set<String>,
    private val authorIds: Set<String>,
    private val topicIds: Set<String>,
) {
    val isEmpty: Boolean get() = contentKeys.isEmpty() && authorIds.isEmpty() && topicIds.isEmpty()

    fun hidesContent(identity: FeedContentIdentity): Boolean =
        notInterestedContentKey(identity.type, identity.id) in contentKeys

    /** 作者命中记 1 分、话题命中记 1 分，只用于弱降权，不用于隐藏。 */
    fun weakPenalty(
        authorId: String?,
        topics: List<String>,
    ): Int {
        var penalty = 0
        if (!authorId.isNullOrBlank() && authorId in authorIds) penalty++
        if (topics.any { it in topicIds }) penalty++
        return penalty
    }

    companion object {
        val EMPTY = NotInterestedIndex(emptySet(), emptySet(), emptySet())

        fun from(records: List<NotInterestedRecord>): NotInterestedIndex {
            if (records.isEmpty()) return EMPTY
            val content = HashSet<String>(records.size)
            val authors = HashSet<String>()
            val topics = HashSet<String>()
            records.forEach { record ->
                when (record.targetType) {
                    NotInterestedRecord.TARGET_CONTENT -> content += record.targetId
                    NotInterestedRecord.TARGET_AUTHOR -> authors += record.targetId
                    NotInterestedRecord.TARGET_TOPIC -> topics += record.targetId
                }
            }
            if (content.isEmpty() && authors.isEmpty() && topics.isEmpty()) return EMPTY
            return NotInterestedIndex(content, authors, topics)
        }
    }
}

suspend fun NotInterestedDao.loadIndex(): NotInterestedIndex = NotInterestedIndex.from(getAll())

/** 按内容级记录剔除条目；作者 / 话题弱信号不在这一步处理。 */
fun List<FeedDisplayItem>.filterNotInterestedContent(index: NotInterestedIndex): List<FeedDisplayItem> {
    if (index.isEmpty) return this
    return filterNot { index.hidesContent(it.resolveContentIdentity()) }
}

suspend fun filterNotInterestedDisplayItems(
    items: List<FeedDisplayItem>,
    dao: NotInterestedDao,
): List<FeedDisplayItem> {
    if (items.isEmpty()) return items
    val index = dao.loadIndex()
    if (index.isEmpty) return items
    return items.filterNot { index.hidesContent(it.resolveContentIdentity()) }
}

/** 作者 / 话题命中的条目稳定后移，实现「只降权、不隐藏」。 */
fun List<FeedDisplayItem>.demoteNotInterestedSignals(index: NotInterestedIndex): List<FeedDisplayItem> {
    if (index.isEmpty || size < 2) return this
    val (neutral, demoted) = partition { item ->
        index.weakPenalty(item.notInterestedAuthorId(), item.notInterestedTopicIds()) == 0
    }
    return if (demoted.isEmpty()) this else neutral + demoted
}
