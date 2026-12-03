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

package com.github.zly2006.zhihu.ui

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.github.zly2006.zhihu.navigation.Article
import com.github.zly2006.zhihu.navigation.CommentHolder
import com.github.zly2006.zhihu.navigation.NavDestination
import com.github.zly2006.zhihu.navigation.Person
import com.github.zly2006.zhihu.navigation.Pin
import com.github.zly2006.zhihu.navigation.Question
import com.github.zly2006.zhihu.navigation.Search
import com.github.zly2006.zhihu.navigation.Topic
import com.github.zly2006.zhihu.platform.SettingsStore
import com.github.zly2006.zhihu.ui.adaptive.AppWindowSizeClass
import org.jetbrains.compose.resources.painterResource
import zhihu.shared.generated.resources.Res
import zhihu.shared.generated.resources.ic_launcher_foreground

internal const val LANDSCAPE_LIST_PANE_RATIO_KEY = "landscape_list_pane_ratio"
internal const val DEFAULT_LIST_PANE_RATIO = 1f / 3f
internal const val COMMENT_SUPPORTING_PANE_EXPANDED_KEY = "commentSupportingPaneExpanded"

/** 旧「横屏双栏布局」开关，只用于一次性迁移，迁移后删除。 */
internal const val LANDSCAPE_LIST_DETAIL_PREFERENCE_KEY = "landscapeListDetail"

/** 新开关「强制单栏」：打开后大屏也不分栏。 */
const val FORCE_SINGLE_COLUMN_KEY = "forceSingleColumn"
internal const val LAYOUT_PREFERENCE_MIGRATED_KEY = "layoutPreferenceMigrated"

/**
 * 读取「强制单栏」偏好，并顺手完成旧 key 的一次性迁移（Q14）。
 *
 * 旧 key `true` 表示用户接受自动分栏，映射为「不强制单栏」；旧 key `false` 表示用户坚持单栏，
 * 映射为「强制单栏」。迁移完成后删除旧 key 并留下迁移标记，之后只读新 key。
 */
fun readForceSingleColumn(settings: SettingsStore): Boolean {
    if (settings.getBoolean(LAYOUT_PREFERENCE_MIGRATED_KEY, false)) {
        return settings.getBoolean(FORCE_SINGLE_COLUMN_KEY, false)
    }
    val oldListDetailEnabled = settings.getBoolean(LANDSCAPE_LIST_DETAIL_PREFERENCE_KEY, true)
    val forceSingleColumn = !oldListDetailEnabled
    settings.putBoolean(FORCE_SINGLE_COLUMN_KEY, forceSingleColumn)
    settings.putBoolean(LAYOUT_PREFERENCE_MIGRATED_KEY, true)
    settings.remove(LANDSCAPE_LIST_DETAIL_PREFERENCE_KEY)
    return forceSingleColumn
}

internal val MIN_LIST_PANE_WIDTH = 320.dp
internal val MIN_DETAIL_PANE_WIDTH = 480.dp

/** 三栏时正文只剩窄列，480dp 放不下；压到 320dp 保证 1200dp 窗口可用。 */
internal val MIN_SUPPORTING_DETAIL_PANE_WIDTH = 320.dp
internal val LIST_DETAIL_DIVIDER_WIDTH = 16.dp

internal val LocalSelectedContentDestination = compositionLocalOf<NavDestination?> { null }

/**
 * 评论 supporting pane 的控制器。
 *
 * 只有窗口足够宽、且右栏正在读文章 / 想法时才可用。可用时正文里的评论入口改为展开第三栏，
 * 不再弹底部评论弹层。
 */
internal interface CommentPaneController {
    val isAvailable: Boolean
    val isOpen: Boolean

    fun openComments()

    fun collapse()
}

internal val LocalCommentPaneController = compositionLocalOf<CommentPaneController?> { null }

/**
 * 右侧详情栏可以承载的页面。
 *
 * 除了阅读内容（文章 / 想法 / 评论）外，问题、用户、话题和搜索也是独立页面：从左侧列表点开时
 * 放进右栏，左侧列表才不会消失。
 */
internal fun NavDestination.isDetailPaneDestination(): Boolean = when (this) {
    is Article, is Pin, is Question, is Person, is Topic, is Search -> true
    is CommentHolder -> article.isDetailPaneDestination()
    else -> false
}

/**
 * 在右栏阅读内容上点进去时仍留在左栏列表栈的页面。
 *
 * 文章页里的「问题 / 作者 / 话题」链接沿用既有双栏契约（issue #680）：问题进左栏、文章留在右栏，
 * 用户可左右对照。右栏本身已经是问题 / 用户 / 话题页时不再套用，直接在右栏前进。
 */
internal fun NavDestination.isListPaneDrillDownDestination(): Boolean = when (this) {
    is Question, is Person, is Topic -> true
    else -> false
}

internal fun canShowListDetail(
    enabled: Boolean,
    forceSingleColumn: Boolean,
    sizeClass: AppWindowSizeClass,
): Boolean = enabled &&
    !forceSingleColumn &&
    sizeClass.supportsListDetail

internal fun normalizedListPaneWidth(
    availableWidth: Dp,
    requestedRatio: Float,
    reservedTrailingWidth: Dp = 0.dp,
    dividerWidth: Dp = LIST_DETAIL_DIVIDER_WIDTH,
): Dp {
    // 三栏时右侧评论栏和分隔线先被扣掉，剩下的空间才由列表 / 正文分配。
    val usableWidth = (availableWidth - dividerWidth - reservedTrailingWidth).coerceAtLeast(0.dp)
    val minDetailWidth = if (reservedTrailingWidth > 0.dp) {
        MIN_SUPPORTING_DETAIL_PANE_WIDTH
    } else {
        MIN_DETAIL_PANE_WIDTH
    }
    val maxListWidth = (usableWidth - minDetailWidth).coerceAtLeast(0.dp)
    // 窗口窄到连最小正文都放不下时，优先保住正文宽度，避免 coerceIn 收到 min > max。
    val minListWidth = MIN_LIST_PANE_WIDTH.coerceAtMost(maxListWidth)
    return (usableWidth * requestedRatio.coerceIn(0f, 1f)).coerceIn(
        minimumValue = minListWidth,
        maximumValue = maxListWidth,
    )
}

/** 不可拖拽的分栏线。评论 supporting pane 固定宽度，不需要调整比例。 */
@Composable
internal fun StaticPaneDivider(
    modifier: Modifier = Modifier,
    dividerWidth: Dp = LIST_DETAIL_DIVIDER_WIDTH,
) {
    Box(
        modifier = modifier
            .width(dividerWidth)
            .fillMaxHeight(),
        contentAlignment = Alignment.Center,
    ) {
        Box(
            Modifier
                .fillMaxHeight()
                .width(1.dp)
                .background(MaterialTheme.colorScheme.outlineVariant),
        )
    }
}

@Composable
internal fun ListDetailDivider(
    onDrag: (Float) -> Unit,
    onAdjustBy: (Float) -> Unit,
    onDragStopped: () -> Unit,
    modifier: Modifier = Modifier,
    dividerWidth: Dp = LIST_DETAIL_DIVIDER_WIDTH,
) {
    Box(
        modifier = modifier
            .width(dividerWidth)
            .fillMaxHeight()
            .testTag("list_detail_divider")
            .semantics {
                contentDescription = "调整列表和详情宽度"
                customActions = listOf(
                    CustomAccessibilityAction("增加列表宽度") {
                        onAdjustBy(0.05f)
                        onDragStopped()
                        true
                    },
                    CustomAccessibilityAction("减小列表宽度") {
                        onAdjustBy(-0.05f)
                        onDragStopped()
                        true
                    },
                )
            }.draggable(
                state = rememberDraggableState(onDelta = onDrag),
                orientation = Orientation.Horizontal,
                onDragStopped = { onDragStopped() },
            ),
        contentAlignment = Alignment.Center,
    ) {
        Box(
            Modifier
                .fillMaxHeight()
                .width(1.dp)
                .background(MaterialTheme.colorScheme.outlineVariant),
        )
    }
}

@Composable
internal fun EmptyDetailPane(modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.surface)
            .testTag("detail_pane_empty"),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.fillMaxWidth().padding(32.dp),
        ) {
            Image(
                painter = painterResource(Res.drawable.ic_launcher_foreground),
                contentDescription = null,
                modifier = Modifier.size(96.dp).alpha(0.72f),
            )
            Text(
                text = "选择左侧内容",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}
