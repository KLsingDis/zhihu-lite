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

package com.github.zly2006.zhihu.ui.components

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import com.github.zly2006.zhihu.data.DataHolder
import com.github.zly2006.zhihu.data.FeedDisplayItem
import com.github.zly2006.zhihu.data.target
import com.github.zly2006.zhihu.platform.rememberUserMessageSink
import com.github.zly2006.zhihu.ui.icons.AppIcons
import com.github.zly2006.zhihu.ui.icons.Block
import com.github.zly2006.zhihu.ui.icons.ThumbUp
import com.github.zly2006.zhihu.ui.icons.VisibilityOff
import com.github.zly2006.zhihu.ui.primitives.Icon
import com.github.zly2006.zhihu.ui.primitives.Text
import com.github.zly2006.zhihu.util.Log
import com.github.zly2006.zhihu.util.toUserFacingError
import com.github.zly2006.zhihu.viewmodel.filter.BlockedContent
import com.github.zly2006.zhihu.viewmodel.filter.BlockedUser
import com.github.zly2006.zhihu.viewmodel.filter.ContentType
import com.github.zly2006.zhihu.viewmodel.filter.NotInterestedRecord
import com.github.zly2006.zhihu.viewmodel.filter.NotInterestedSignals
import com.github.zly2006.zhihu.viewmodel.filter.NotInterestedTarget
import com.github.zly2006.zhihu.viewmodel.filter.RecommendationPreference
import com.github.zly2006.zhihu.viewmodel.filter.blockableIdentity
import com.github.zly2006.zhihu.viewmodel.filter.bumpWeight
import com.github.zly2006.zhihu.viewmodel.filter.getContentFilterDatabase
import com.github.zly2006.zhihu.viewmodel.filter.notInterestedAuthorId
import com.github.zly2006.zhihu.viewmodel.filter.notInterestedAuthorName
import com.github.zly2006.zhihu.viewmodel.filter.notInterestedContentKey
import com.github.zly2006.zhihu.viewmodel.filter.notInterestedTopicIds
import com.github.zly2006.zhihu.viewmodel.filter.resolveContentIdentity
import com.github.zly2006.zhihu.viewmodel.filter.toNotInterestedSignals
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch

/**
 * 一条可以被用户主动屏蔽的内容。
 *
 * [contentType] 与 [contentId] 和 [BlockedContent] 的唯一索引保持一致；
 * 屏蔽问题时 [contentType] 为 [ContentType.QUESTION]，[contentId] 是问题 ID。
 */
data class ContentBlockTarget(
    val contentType: String,
    val contentId: String,
    val title: String,
    val questionId: Long? = null,
    val authorName: String? = null,
    val authorId: String? = null,
) {
    val menuLabel: String
        get() = when (contentType) {
            ContentType.QUESTION -> "屏蔽这个问题"
            ContentType.ANSWER -> "屏蔽这条回答"
            ContentType.ARTICLE -> "屏蔽这篇文章"
            ContentType.PIN -> "屏蔽这条想法"
            ContentType.VIDEO -> "屏蔽这个视频"
            else -> "屏蔽这条内容"
        }

    val blockedMessage: String
        get() {
            val displayTitle = title.take(40).ifBlank { "无标题内容" }
            return when (contentType) {
                ContentType.QUESTION -> "已屏蔽问题「$displayTitle」"
                else -> "已屏蔽「$displayTitle」"
            }
        }

    fun toEntity(): BlockedContent = BlockedContent(
        contentType = contentType,
        contentId = contentId,
        title = title,
        authorName = authorName,
        authorId = authorId,
        questionId = if (contentType == ContentType.QUESTION) {
            contentId.toLongOrNull()
        } else {
            questionId
        },
        source = if (contentType == ContentType.QUESTION) {
            BlockedContent.SOURCE_QUESTION
        } else {
            BlockedContent.SOURCE_CONTENT
        },
    )
}

private val blockableContentTypes = setOf(
    ContentType.ANSWER,
    ContentType.ARTICLE,
    ContentType.QUESTION,
    ContentType.PIN,
    ContentType.VIDEO,
)

/**
 * 列出当前卡片可以执行的屏蔽动作。
 *
 * 回答会额外给出「屏蔽这个问题」，问题 ID 取自回答所属问题；
 * 拿不到结构化内容时退回导航目标提供的身份，避免菜单时有时无。
 */
fun FeedDisplayItem.contentBlockTargets(): List<ContentBlockTarget> {
    val targets = mutableListOf<ContentBlockTarget>()
    when (val content = raw) {
        is DataHolder.Answer -> {
            targets += ContentBlockTarget(
                contentType = ContentType.ANSWER,
                contentId = content.id.toString(),
                title = title.ifBlank { content.question.title },
                questionId = content.question.id.takeIf { it > 0L },
                authorName = content.author.name,
                authorId = content.author.id,
            )
            if (content.question.id > 0L) {
                targets += ContentBlockTarget(
                    contentType = ContentType.QUESTION,
                    contentId = content.question.id.toString(),
                    title = content.question.title,
                )
            }
        }

        is DataHolder.Question -> targets += ContentBlockTarget(
            contentType = ContentType.QUESTION,
            contentId = content.id.toString(),
            title = content.title.ifBlank { title },
            authorName = content.author.name,
            authorId = content.author.id,
        )

        is DataHolder.Article -> targets += ContentBlockTarget(
            contentType = ContentType.ARTICLE,
            contentId = content.id.toString(),
            title = content.title.ifBlank { title },
            authorName = content.author.name,
            authorId = content.author.id,
        )

        is DataHolder.Pin -> targets += ContentBlockTarget(
            contentType = ContentType.PIN,
            contentId = content.id,
            title = title.ifBlank { content.excerptTitle }.ifBlank { "想法" },
            authorName = content.author.name,
            authorId = content.author.id,
        )

        else -> {
            val identity = blockableIdentity()
            if (identity.contentType in blockableContentTypes) {
                targets += ContentBlockTarget(
                    contentType = identity.contentType,
                    contentId = identity.contentId,
                    title = title.ifBlank { "无标题内容" },
                    questionId = identity.questionId,
                    authorName = authorName,
                )
            }
        }
    }
    return targets
}

/** 卡片是否已经被 [target] 命中。屏蔽问题时会命中该问题下的所有回答。 */
fun FeedDisplayItem.matchesContentBlockTarget(target: ContentBlockTarget): Boolean {
    val identity = blockableIdentity()
    if (identity.contentType == target.contentType && identity.contentId == target.contentId) return true
    if (target.contentType != ContentType.QUESTION) return false
    return when {
        identity.questionId?.toString() == target.contentId -> true
        (raw as? DataHolder.Answer)?.question?.id?.toString() == target.contentId -> true
        else -> false
    }
}

private fun FeedDisplayItem.matchesBlockedAuthor(
    userId: String?,
    userName: String?,
): Boolean {
    val authorId = when (val content = raw) {
        is DataHolder.Answer -> content.author.id
        is DataHolder.Article -> content.author.id
        is DataHolder.Pin -> content.author.id
        is DataHolder.Question -> content.author.id
        else -> feed?.target?.author?.id
    }
    if (!userId.isNullOrBlank()) return authorId == userId
    return !userName.isNullOrBlank() && authorName == userName
}

/**
 * 删除满足条件的元素，并返回可以按原位置恢复的动作。
 * 恢复动作按原下标升序返回，依次执行即可还原列表顺序。
 */
internal fun <T> MutableList<T>.removeWithRestore(predicate: (T) -> Boolean): List<() -> Unit> {
    val removed = mapIndexedNotNull { index, value ->
        if (predicate(value)) index to value else null
    }
    removed.asReversed().forEach { (index, _) -> removeAt(index) }
    return removed.map { (index, value) ->
        {
            add(index.coerceAtMost(size), value)
        }
    }
}

/**
 * 屏蔽/取消屏蔽的执行器。
 *
 * 写入本地屏蔽名单后立刻从当前列表移除条目，并在 [UndoMessageHostState] 上给出 5 秒撤销入口；
 * 撤销时删除名单记录并把条目按原位置放回。
 */
class ContentBlocker internal constructor(
    private val scope: CoroutineScope,
    private val userMessages: com.github.zly2006.zhihu.platform.UserMessageSink,
    private val undoHost: UndoMessageHostState?,
    private val itemsProvider: () -> MutableList<FeedDisplayItem>?,
    private val extraRemove: (ContentBlockTarget) -> List<() -> Unit>,
    private val onNotInterested: (FeedDisplayItem) -> Unit,
    private val onMoreLikeThis: (FeedDisplayItem) -> Boolean,
) {
    fun block(target: ContentBlockTarget) {
        scope.launch {
            try {
                val dao = getContentFilterDatabase().blockedContentDao()
                dao.insert(target.toEntity())
                dao.maintainLimit()
                val restores = buildList {
                    itemsProvider()?.let { items ->
                        addAll(items.removeWithRestore { it.matchesContentBlockTarget(target) })
                    }
                    addAll(extraRemove(target))
                }
                showUndo(
                    message = target.blockedMessage,
                    restores = restores,
                    onUndo = { dao.deleteByContent(target.contentType, target.contentId) },
                )
            } catch (e: Exception) {
                Log.e("ContentBlocker", "屏蔽内容失败", e)
                userMessages.showShortMessage("屏蔽失败: ${e.toUserFacingError().message}")
            }
        }
    }

    fun blockAuthor(
        userId: String,
        userName: String,
        urlToken: String? = null,
        avatarUrl: String? = null,
    ) {
        if (userId.isBlank()) {
            userMessages.showShortMessage("无法获取用户 ID，请进入内容详情页操作")
            return
        }
        scope.launch {
            try {
                val dao = getContentFilterDatabase().blockedUserDao()
                dao.insertUser(
                    BlockedUser(
                        userId = userId,
                        userName = userName,
                        urlToken = urlToken,
                        avatarUrl = avatarUrl,
                    ),
                )
                val restores = itemsProvider()
                    ?.removeWithRestore { it.matchesBlockedAuthor(userId, userName) }
                    .orEmpty()
                showUndo(
                    message = "已屏蔽用户「$userName」",
                    restores = restores,
                    onUndo = { dao.deleteUserById(userId) },
                )
            } catch (e: Exception) {
                Log.e("ContentBlocker", "屏蔽用户失败", e)
                userMessages.showShortMessage("屏蔽失败: ${e.toUserFacingError().message}")
            }
        }
    }

    /**
     * 对列表里的一条内容「不感兴趣」。
     *
     * 写入三类记录：被点的这条永久剔除，作者和话题只作为弱负信号参与排序，不会隐藏同类内容。
     * 条目立刻从当前列表移除，撤销时删除记录并按原位置放回。
     */
    fun notInterested(item: FeedDisplayItem) {
        val signals = item.toNotInterestedSignals()
        if (signals == null) {
            userMessages.showShortMessage("无法识别这条内容，请进入内容详情页操作")
            return
        }
        applyNotInterested(signals, onRecorded = { onNotInterested(item) })
    }

    /**
     * 详情页的「不感兴趣」。文章页没有列表引用，只能写入记录并提示，
     * 下次刷新或切换推荐模式后该条才不再出现。
     */
    fun notInterested(target: ContentBlockTarget) {
        if (target.contentId.isBlank() || target.contentType.isBlank()) {
            userMessages.showShortMessage("无法识别这条内容")
            return
        }
        val content = NotInterestedTarget(
            targetType = NotInterestedRecord.TARGET_CONTENT,
            targetId = notInterestedContentKey(target.contentType, target.contentId),
            label = target.title.take(40).ifBlank { "无标题内容" },
        )
        val author = target.authorId
            ?.takeIf { it.isNotBlank() }
            ?.let { authorId ->
                NotInterestedTarget(
                    targetType = NotInterestedRecord.TARGET_AUTHOR,
                    targetId = authorId,
                    label = target.authorName.orEmpty(),
                )
            }
        applyNotInterested(
            NotInterestedSignals(content = content, author = author, topics = emptyList()),
            onRecorded = null,
        )
    }

    /**
     * 「更多类似」：给作者和命中的话题累加正向权重。
     *
     * 只调排序，不改变可见性；作者 / 话题权重在设置页可编辑、可清空。
     * LOCAL 模式额外由 [onMoreLikeThis] 写回推荐引擎的正向反馈。
     */
    fun moreLikeThis(item: FeedDisplayItem) {
        val authorId = item.notInterestedAuthorId()
        val authorName = item.notInterestedAuthorName().orEmpty()
        val topics = item.notInterestedTopicIds()
        if (authorId == null && topics.isEmpty()) {
            // LOCAL 推荐条目没有 author / topic 结构，只能把正向反馈写回推荐引擎。
            val recorded = onMoreLikeThis(item)
            userMessages.showShortMessage(
                if (recorded) "已记录，将推荐更多类似内容" else "无法识别这条内容的作者或话题",
            )
            return
        }
        scope.launch {
            try {
                val dao = getContentFilterDatabase().recommendationPreferenceDao()
                topics.forEach { topicId ->
                    dao.bumpWeight(
                        targetType = RecommendationPreference.TARGET_TOPIC,
                        targetId = topicId,
                        label = "话题 #$topicId",
                        delta = 1.0,
                    )
                }
                authorId?.let { id ->
                    dao.bumpWeight(
                        targetType = RecommendationPreference.TARGET_AUTHOR,
                        targetId = id,
                        label = authorName,
                        delta = 1.0,
                    )
                }
                onMoreLikeThis(item)
                userMessages.showShortMessage("已记录，将推荐更多类似内容")
            } catch (e: Exception) {
                Log.e("ContentBlocker", "记录更多类似失败", e)
                userMessages.showShortMessage("操作失败: ${e.toUserFacingError().message}")
            }
        }
    }

    /** 详情页的「更多类似」：只能按作者加权，话题信息在详情页拿不到。 */
    fun moreLikeThis(target: ContentBlockTarget) {
        val authorId = target.authorId?.takeIf { it.isNotBlank() }
        if (authorId == null) {
            userMessages.showShortMessage("无法获取作者 ID，请进入内容详情页操作")
            return
        }
        scope.launch {
            try {
                getContentFilterDatabase()
                    .recommendationPreferenceDao()
                    .bumpWeight(
                        targetType = RecommendationPreference.TARGET_AUTHOR,
                        targetId = authorId,
                        label = target.authorName.orEmpty(),
                        delta = 1.0,
                    )
                userMessages.showShortMessage("已记录，将推荐更多该作者的内容")
            } catch (e: Exception) {
                Log.e("ContentBlocker", "记录更多类似失败", e)
                userMessages.showShortMessage("操作失败: ${e.toUserFacingError().message}")
            }
        }
    }

    private fun applyNotInterested(
        signals: NotInterestedSignals,
        onRecorded: (() -> Unit)?,
    ) {
        val contentKey = signals.content.targetId
        scope.launch {
            try {
                val dao = getContentFilterDatabase().notInterestedDao()
                dao.insertAll(signals.toRecords())
                dao.maintainLimit()
                val items = itemsProvider()
                val restores = if (items == null) {
                    emptyList()
                } else {
                    items.removeWithRestore { item ->
                        val identity = item.resolveContentIdentity()
                        notInterestedContentKey(identity.type, identity.id) == contentKey
                    }
                }
                onRecorded?.invoke()
                showUndo(
                    message = "已减少「${signals.content.label}」的推荐",
                    restores = restores,
                    onUndo = {
                        signals.allTargets.forEach { target ->
                            dao.deleteByTarget(target.targetType, target.targetId)
                        }
                    },
                )
            } catch (e: Exception) {
                Log.e("ContentBlocker", "记录不感兴趣失败", e)
                userMessages.showShortMessage("操作失败: ${e.toUserFacingError().message}")
            }
        }
    }

    private fun showUndo(
        message: String,
        restores: List<() -> Unit>,
        onUndo: suspend () -> Unit,
    ) {
        val host = undoHost
        if (host == null) {
            userMessages.showShortMessage(message)
            return
        }
        host.show(message) {
            try {
                onUndo()
                restores.forEach { it() }
            } catch (e: Exception) {
                Log.e("ContentBlocker", "撤销屏蔽失败", e)
                userMessages.showShortMessage("撤销失败: ${e.toUserFacingError().message}")
            }
        }
    }
}

@Composable
fun rememberContentBlocker(
    items: () -> MutableList<FeedDisplayItem>? = { null },
    extraRemove: ((ContentBlockTarget) -> List<() -> Unit>)? = null,
    onNotInterested: ((FeedDisplayItem) -> Unit)? = null,
    onMoreLikeThis: ((FeedDisplayItem) -> Boolean)? = null,
): ContentBlocker {
    val scope = rememberCoroutineScope()
    val userMessages = rememberUserMessageSink()
    val undoHost = LocalUndoMessageHost.current
    val currentItems = rememberUpdatedState(items)
    val currentExtraRemove = rememberUpdatedState(extraRemove)
    val currentOnNotInterested = rememberUpdatedState(onNotInterested)
    val currentOnMoreLikeThis = rememberUpdatedState(onMoreLikeThis)
    return remember(scope, userMessages, undoHost) {
        ContentBlocker(
            scope = scope,
            userMessages = userMessages,
            undoHost = undoHost,
            itemsProvider = { currentItems.value() },
            extraRemove = { target -> currentExtraRemove.value?.invoke(target).orEmpty() },
            onNotInterested = { item -> currentOnNotInterested.value?.invoke(item) },
            onMoreLikeThis = { item -> currentOnMoreLikeThis.value?.invoke(item) ?: false },
        )
    }
}

/** 信息流卡片「更多」菜单里的屏蔽入口。 */
@Composable
fun ContentBlockMenuItems(
    item: FeedDisplayItem,
    dismissMenu: () -> Unit,
    contentBlocker: ContentBlocker,
) {
    if (item.resolveContentIdentity().type != "unknown") {
        AppDropdownMenuItem(
            text = { Text("更多类似") },
            leadingIcon = {
                Icon(AppIcons.ThumbUp, contentDescription = null)
            },
            onClick = {
                dismissMenu()
                contentBlocker.moreLikeThis(item)
            },
        )
        AppDropdownMenuItem(
            text = { Text("不感兴趣") },
            leadingIcon = {
                Icon(AppIcons.VisibilityOff, contentDescription = null)
            },
            onClick = {
                dismissMenu()
                contentBlocker.notInterested(item)
            },
        )
    }
    item.contentBlockTargets().forEach { target ->
        AppDropdownMenuItem(
            text = { Text(target.menuLabel) },
            leadingIcon = {
                Icon(AppIcons.Block, contentDescription = null)
            },
            onClick = {
                dismissMenu()
                contentBlocker.block(target)
            },
        )
    }
}
