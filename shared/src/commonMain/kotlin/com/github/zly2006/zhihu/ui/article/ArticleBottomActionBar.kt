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

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBars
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

// 移动端帖子操作行：四个独立胶囊按钮，全部图标走 24×24 画板。
private val ActionPillHeight = 38.dp
private val ActionIconSize = 24.dp
private val ActionPillHorizontalPadding = 12.dp
private val ActionContentGap = 4.dp

// 各图标在 24dp 画板内的字形视觉略偏（以 256 viewport 量得）：
// Bookmark / BookmarkFill 字形中心 y=132（偏低 4 units），Triangle 中心 y=124（偏高 4 units），
// 换算成 24dp 画板为 0.375dp，用布局偏移抵消；旋转后的向下三角中心翻到下方，偏移方向相反。
// 以下数值按 2x 渲染像素中心实测微调，确保四个图标与数字的视觉中心落在同一水平线（行中心）。
private val BookmarkVisualOffsetY = (-0.125).dp
private val TriangleUpVisualOffsetY = 0.375.dp
private val TriangleDownVisualOffsetY = (-0.125).dp
private val CommentVisualOffsetY = (-0.25).dp
private val MoreVertVisualOffsetY = 0.25.dp
private val ActionCountVisualOffsetY = (-0.75).dp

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
        ActionPill(
            onClick = onBookmarkClick,
            palette = palette,
            active = isFavorited,
        ) {
            Icon(
                if (isFavorited) AppIcons.BookmarkFill else AppIcons.Bookmark,
                contentDescription = "收藏",
                modifier = Modifier
                    .size(ActionIconSize)
                    .offset(y = BookmarkVisualOffsetY),
            )
        }
        ActionPill(
            onClick = onCommentClick,
            palette = palette,
        ) {
            Icon(
                AppIcons.Comment,
                contentDescription = "评论",
                modifier = Modifier
                    .size(ActionIconSize)
                    .offset(y = CommentVisualOffsetY),
            )
            ActionCountText(commentCount)
        }
        ActionPill(
            onClick = onMoreClick,
            palette = palette,
        ) {
            Icon(
                AppIcons.MoreVert,
                contentDescription = "更多选项",
                modifier = Modifier
                    .size(ActionIconSize)
                    .offset(y = MoreVertVisualOffsetY),
            )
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
    val active = voteUpState != VoteUpState.Neutral
    val containerColor = if (active) palette.activePill else palette.pill
    val contentColor = if (active) palette.activeContent else palette.content
    Surface(
        modifier = Modifier.height(ActionPillHeight),
        shape = AppTokens.pill,
        color = containerColor,
        contentColor = contentColor,
    ) {
        Row(
            modifier = Modifier.fillMaxHeight(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            val upContentColor = if (voteUpState == VoteUpState.Down) contentColor.copy(alpha = 0.45f) else contentColor
            val downContentColor = if (voteUpState == VoteUpState.Up) contentColor.copy(alpha = 0.45f) else contentColor
            Surface(
                onClick = onVoteUpClick,
                modifier = Modifier.fillMaxHeight(),
                shape = AppTokens.pill,
                color = Color.Transparent,
                contentColor = upContentColor,
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxHeight()
                        .padding(start = ActionPillHorizontalPadding),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(ActionContentGap),
                ) {
                    Icon(
                        AppIcons.Triangle,
                        contentDescription = "赞同",
                        modifier = Modifier
                            .size(ActionIconSize)
                            .offset(y = TriangleUpVisualOffsetY),
                    )
                    ActionCountText(voteUpCount)
                }
            }
            Surface(
                onClick = onVoteDownClick,
                modifier = Modifier.fillMaxHeight(),
                shape = AppTokens.pill,
                color = Color.Transparent,
                contentColor = downContentColor,
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxHeight()
                        .padding(start = ActionContentGap, end = ActionPillHorizontalPadding),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(
                        AppIcons.Triangle,
                        contentDescription = "反对",
                        modifier = Modifier
                            .size(ActionIconSize)
                            .offset(y = TriangleDownVisualOffsetY)
                            .graphicsLayer { rotationZ = 180f },
                    )
                }
            }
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
 * 赞同 / 评论计数标签：使用与 24dp 图标画板同高的 24sp 行盒，与图标共用垂直中线。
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
                modifier = Modifier.offset(y = ActionCountVisualOffsetY),
                fontSize = 15.sp,
                lineHeight = 24.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
            )
        }
    }
}
