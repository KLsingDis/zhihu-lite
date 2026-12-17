/*
 * Zhihu++ - Free & Ad-Free Zhihu client for all platforms.
 * Copyright (C) 2024-2026, zly2006 <i@zly2006.me>
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as
 * published by the Free Software Foundation (version 3 only).
 *
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE. See the
 * GNU Affero General Public License for more details.
 *
 * You should have received a copy of the GNU Affero General Public License
 * along with this program. If not, see <https://www.gnu.org/licenses/>.
 */

package com.github.zly2006.zhihu.ui.article

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.github.zly2006.zhihu.data.VoteUpState
import com.github.zly2006.zhihu.theme.AppTheme
import com.github.zly2006.zhihu.theme.AppTokens
import com.github.zly2006.zhihu.theme.ThemeManager
import com.github.zly2006.zhihu.ui.icons.AppIcons
import com.github.zly2006.zhihu.ui.icons.Bookmark
import com.github.zly2006.zhihu.ui.icons.BookmarkFill
import com.github.zly2006.zhihu.ui.icons.Comment
import com.github.zly2006.zhihu.ui.icons.MoreVert
import com.github.zly2006.zhihu.ui.icons.Triangle
import com.github.zly2006.zhihu.ui.primitives.Icon
import com.github.zly2006.zhihu.ui.primitives.Surface
import com.github.zly2006.zhihu.ui.primitives.Text

// 移动端帖子操作行：左侧赞同/反对组合胶囊，右侧收藏、评论、更多成组排列。
// 采用 4dp 网格对齐的 40dp 高度与 20dp 图标，避免亚像素偏移导致的边缘发虚。
private val ActionPillHeight = 40.dp
private val ActionIconSize = 20.dp
private val ActionPillHorizontalPadding = 12.dp
private val ActionContentGap = 6.dp
private val ActionGroupGap = 8.dp

@Immutable
internal data class ArticleActionPalette(
    val background: Color,
    val pill: Color,
    val content: Color,
    val activePill: Color,
    val activeContent: Color,
)

@Composable
internal fun articleActionPalette(): ArticleActionPalette = if (ThemeManager.isDarkTheme()) {
    ArticleActionPalette(
        background = AppTheme.colors.background,
        pill = AppTheme.colors.primaryContainer,
        content = AppTheme.colors.onPrimaryContainer,
        activePill = AppTheme.colors.primary,
        activeContent = AppTheme.colors.onPrimary,
    )
} else {
    val colors = AppTokens.articleActionLight
    ArticleActionPalette(
        background = colors.pageBackground,
        pill = colors.pillBackground,
        content = colors.content,
        activePill = colors.content,
        activeContent = colors.pillBackground,
    )
}

@Composable
internal fun ArticleBottomActionBar(
    voteUpState: VoteUpState,
    voteUpCount: Int?,
    commentCount: Int?,
    isFavorited: Boolean,
    onVoteUpClick: () -> Unit,
    onVoteDownClick: () -> Unit,
    onBookmarkClick: () -> Unit,
    onCommentClick: () -> Unit,
    onMoreClick: () -> Unit,
    palette: ArticleActionPalette = articleActionPalette(),
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
            .padding(top = 8.dp)
            .padding(bottom = WindowInsets.systemBars.asPaddingValues().calculateBottomPadding() + 10.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        VoteActionPill(
            voteUpState = voteUpState,
            voteUpCount = voteUpCount,
            onVoteUpClick = onVoteUpClick,
            onVoteDownClick = onVoteDownClick,
            palette = palette,
        )
        Row(
            horizontalArrangement = Arrangement.spacedBy(ActionGroupGap),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconActionPill(
                onClick = onBookmarkClick,
                palette = palette,
                active = isFavorited,
            ) {
                Icon(
                    if (isFavorited) AppIcons.BookmarkFill else AppIcons.Bookmark,
                    contentDescription = "收藏",
                    modifier = Modifier.size(ActionIconSize),
                )
            }
            ActionPill(
                onClick = onCommentClick,
                palette = palette,
            ) {
                Icon(
                    AppIcons.Comment,
                    contentDescription = "评论",
                    modifier = Modifier.size(ActionIconSize),
                )
                ActionCountText(commentCount)
            }
            IconActionPill(
                onClick = onMoreClick,
                palette = palette,
            ) {
                Icon(
                    AppIcons.MoreVert,
                    contentDescription = "更多选项",
                    modifier = Modifier.size(ActionIconSize),
                )
            }
        }
    }
}

@Composable
private fun VoteActionPill(
    voteUpState: VoteUpState,
    voteUpCount: Int?,
    onVoteUpClick: () -> Unit,
    onVoteDownClick: () -> Unit,
    palette: ArticleActionPalette,
) {
    val isUp = voteUpState == VoteUpState.Up
    val isDown = voteUpState == VoteUpState.Down
    Surface(
        modifier = Modifier.height(ActionPillHeight),
        shape = AppTokens.pill,
        color = palette.pill,
        contentColor = palette.content,
    ) {
        Row(
            modifier = Modifier.fillMaxHeight(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Surface(
                onClick = onVoteUpClick,
                modifier = Modifier.fillMaxHeight(),
                shape = AppTokens.pill,
                color = if (isUp) palette.activePill else Color.Transparent,
                contentColor = if (isUp) palette.activeContent else palette.content,
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxHeight()
                        .padding(start = ActionPillHorizontalPadding, end = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(ActionContentGap),
                ) {
                    Icon(
                        AppIcons.Triangle,
                        contentDescription = "赞同",
                        modifier = Modifier.size(ActionIconSize),
                    )
                    ActionCountText(voteUpCount)
                }
            }
            Box(
                modifier = Modifier
                    .width(1.dp)
                    .height(16.dp)
                    .background(
                        if (voteUpState == VoteUpState.Neutral) {
                            palette.content.copy(alpha = 0.16f)
                        } else {
                            Color.Transparent
                        },
                    ),
            )
            Surface(
                onClick = onVoteDownClick,
                modifier = Modifier.fillMaxHeight(),
                shape = AppTokens.pill,
                color = if (isDown) palette.activePill else Color.Transparent,
                contentColor = if (isDown) palette.activeContent else palette.content,
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxHeight()
                        .padding(horizontal = 10.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        AppIcons.Triangle,
                        contentDescription = "反对",
                        modifier = Modifier
                            .size(ActionIconSize)
                            .graphicsLayer { rotationZ = 180f },
                    )
                }
            }
        }
    }
}

@Composable
private fun IconActionPill(
    onClick: () -> Unit,
    palette: ArticleActionPalette,
    active: Boolean = false,
    content: @Composable () -> Unit,
) {
    Surface(
        onClick = onClick,
        modifier = Modifier.size(ActionPillHeight),
        shape = AppTokens.pill,
        color = if (active) palette.activePill else palette.pill,
        contentColor = if (active) palette.activeContent else palette.content,
    ) {
        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.Center,
        ) {
            content()
        }
    }
}

@Composable
private fun ActionPill(
    onClick: () -> Unit,
    palette: ArticleActionPalette,
    active: Boolean = false,
    content: @Composable RowScope.() -> Unit,
) {
    Surface(
        onClick = onClick,
        modifier = Modifier.height(ActionPillHeight),
        shape = AppTokens.pill,
        color = if (active) palette.activePill else palette.pill,
        contentColor = if (active) palette.activeContent else palette.content,
    ) {
        Row(
            modifier = Modifier
                .fillMaxHeight()
                .padding(horizontal = ActionPillHorizontalPadding),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(ActionContentGap),
            content = content,
        )
    }
}

/**
 * 赞同 / 评论计数标签：使用与 20dp 图标画板同高的 20sp 行盒，与图标共用垂直中线。
 * null 时画固定宽度骨架，已知时显示数字；不能用 0 顶替未知值，否则首帧先出现「0」再跳成实际值（E12-5）。
 */
@Composable
private fun ActionCountText(count: Int?) {
    Box(
        modifier = Modifier.height(ActionIconSize),
        contentAlignment = Alignment.Center,
    ) {
        if (count == null) {
            ArticleCountPlaceholder()
        } else {
            Text(
                text = count.toString(),
                fontSize = 14.sp,
                lineHeight = 20.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
            )
        }
    }
}
