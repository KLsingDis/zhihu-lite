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
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.unit.dp
import com.github.zly2006.zhihu.data.VoteUpState
import com.github.zly2006.zhihu.theme.AppTheme
import com.github.zly2006.zhihu.theme.AppTokens
import com.github.zly2006.zhihu.ui.components.AppButton
import com.github.zly2006.zhihu.ui.components.AppButtonDefaults
import com.github.zly2006.zhihu.ui.components.AppIconButton
import com.github.zly2006.zhihu.ui.components.AppIconButtonDefaults
import com.github.zly2006.zhihu.ui.icons.AppIcons
import com.github.zly2006.zhihu.ui.icons.Bookmark
import com.github.zly2006.zhihu.ui.icons.BookmarkFill
import com.github.zly2006.zhihu.ui.icons.Comment
import com.github.zly2006.zhihu.ui.icons.MoreVert
import com.github.zly2006.zhihu.ui.primitives.Icon
import com.github.zly2006.zhihu.ui.primitives.Text
import org.jetbrains.compose.resources.painterResource
import zhihu.shared.generated.resources.Res
import zhihu.shared.generated.resources.ic_vote_down_24dp
import zhihu.shared.generated.resources.ic_vote_up_24dp

// 底栏图标与「收藏」字形高度 19.5dp 对齐：
// Bookmark 24dp 视口内字形高 208/256 → 19.5dp；其余图标按各自字形比例换算尺寸，
// 投票箭头（24dp 视口内字形高 10.12dp）在 drawable 内等比放大 1.927 倍。
private val BookmarkIconSize = 24.dp
private val BookmarkFillIconSize = 25.dp
private val CommentIconSize = 23.1.dp
private val MoreVertIconSize = 29.7.dp

@Composable
internal fun articleBottomBarNeutralButtonColors() = AppButtonDefaults.buttonColors(
    containerColor = AppTheme.colors.primaryContainer,
    contentColor = AppTheme.colors.onPrimaryContainer,
)

@Composable
internal fun articleBottomBarActiveButtonColors() = AppButtonDefaults.buttonColors(
    containerColor = AppTheme.colors.primary,
    contentColor = AppTheme.colors.onPrimary,
)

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
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
            .padding(top = 8.dp)
            .padding(bottom = WindowInsets.systemBars.asPaddingValues().calculateBottomPadding() + 8.dp)
            .height(36.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Row(
            modifier = Modifier
                .clip(AppTokens.pill)
                .background(
                    color = if (voteUpState == VoteUpState.Neutral) {
                        AppTheme.colors.primaryContainer
                    } else {
                        AppTheme.colors.primary
                    },
                ),
            horizontalArrangement = Arrangement.Start,
        ) {
            when (voteUpState) {
                VoteUpState.Neutral -> {
                    AppButton(
                        onClick = onVoteUpClick,
                        colors = articleBottomBarNeutralButtonColors(),
                        shape = RectangleShape,
                        contentPadding = PaddingValues(horizontal = 0.dp),
                    ) {
                        Spacer(modifier = Modifier.width(4.dp))
                        Icon(painterResource(Res.drawable.ic_vote_up_24dp), "赞同")
                        Spacer(modifier = Modifier.width(4.dp))
                        ArticleCountText(voteUpCount)
                        // 与已赞同态保持同样的尾部留白，切换状态时图标和数字不横向跳动。
                        Spacer(modifier = Modifier.width(8.dp))
                    }
                    AppButton(
                        onClick = onVoteDownClick,
                        colors = articleBottomBarNeutralButtonColors(),
                        shape = RectangleShape,
                        modifier = Modifier.height(AppButtonDefaults.MinHeight).width(AppButtonDefaults.MinHeight),
                        contentPadding = PaddingValues(horizontal = 0.dp),
                    ) {
                        Icon(painterResource(Res.drawable.ic_vote_down_24dp), "反对")
                    }
                }

                VoteUpState.Up -> {
                    AppButton(
                        onClick = onVoteUpClick,
                        colors = articleBottomBarActiveButtonColors(),
                        shape = RectangleShape,
                        contentPadding = PaddingValues(horizontal = 0.dp),
                    ) {
                        Spacer(modifier = Modifier.width(4.dp))
                        Icon(painterResource(Res.drawable.ic_vote_up_24dp), "赞同")
                        Spacer(modifier = Modifier.width(4.dp))
                        ArticleCountText(voteUpCount)
                        Spacer(modifier = Modifier.width(8.dp))
                    }
                }

                VoteUpState.Down -> {
                    AppButton(
                        onClick = onVoteDownClick,
                        colors = articleBottomBarActiveButtonColors(),
                        shape = RectangleShape,
                        modifier = Modifier.height(AppButtonDefaults.MinHeight),
                        contentPadding = PaddingValues(horizontal = 0.dp),
                    ) {
                        Icon(painterResource(Res.drawable.ic_vote_down_24dp), "反对")
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("反对")
                        Spacer(modifier = Modifier.width(8.dp))
                    }
                }
            }
        }
        Row(horizontalArrangement = Arrangement.End) {
            AppIconButton(
                onClick = onBookmarkClick,
                colors = AppIconButtonDefaults.iconButtonColors(
                    containerColor = if (isFavorited) {
                        AppTokens.semantic.bookmark
                    } else {
                        AppTheme.colors.primaryContainer
                    },
                    contentColor = if (isFavorited) {
                        AppTokens.semantic.onBookmark
                    } else {
                        AppTheme.colors.onPrimaryContainer
                    },
                ),
            ) {
                Icon(
                    if (isFavorited) AppIcons.BookmarkFill else AppIcons.Bookmark,
                    contentDescription = "收藏",
                    modifier = Modifier.size(if (isFavorited) BookmarkFillIconSize else BookmarkIconSize),
                )
            }
            AppButton(
                onClick = onCommentClick,
                contentPadding = PaddingValues(start = 8.dp, end = 12.dp),
                colors = articleBottomBarNeutralButtonColors(),
            ) {
                Icon(
                    AppIcons.Comment,
                    contentDescription = "评论",
                    modifier = Modifier.size(CommentIconSize),
                )
                Spacer(modifier = Modifier.width(4.dp))
                ArticleCountText(commentCount)
            }

            AppIconButton(
                onClick = onMoreClick,
                colors = AppIconButtonDefaults.iconButtonColors(
                    containerColor = AppTheme.colors.primaryContainer,
                    contentColor = AppTheme.colors.onPrimaryContainer,
                ),
            ) {
                Icon(
                    AppIcons.MoreVert,
                    contentDescription = "更多选项",
                    modifier = Modifier.size(MoreVertIconSize),
                )
            }
        }
    }
}

/**
 * 赞同 / 评论计数标签：null 时画固定宽度骨架，已知时显示数字。
 * 不能用 0 顶替未知值，否则首帧先出现「0」再跳成实际值（E12-5）。
 */
@Composable
private fun ArticleCountText(count: Int?) {
    if (count == null) {
        ArticleCountPlaceholder()
    } else {
        Text(text = count.toString())
    }
}
