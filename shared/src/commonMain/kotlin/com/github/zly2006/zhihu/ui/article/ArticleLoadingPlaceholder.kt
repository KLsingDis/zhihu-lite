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

package com.github.zly2006.zhihu.ui.article

import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.github.zly2006.zhihu.theme.AppTokens
import com.github.zly2006.zhihu.ui.components.AppSkeleton

/** 标题、作者和正文共用的轻微呼吸占位；绘制细节由 [AppSkeleton] 统一实现。 */
@Composable
internal fun ArticleLoadingPlaceholder(modifier: Modifier = Modifier) {
    AppSkeleton(
        modifier = modifier,
        shape = AppTokens.shapes.extraSmall,
    )
}

/**
 * 赞同 / 评论计数还没拿到时的占位：宽度按三位数字预留，数字到位后按钮不会左右抽动。
 * 计数未知时不能渲染 0——0 会被当成真实值，「0 → 实际值」的跳变正是 E12-5 之一。
 */
@Composable
internal fun ArticleCountPlaceholder(modifier: Modifier = Modifier) {
    ArticleLoadingPlaceholder(
        modifier = modifier.size(width = 24.dp, height = 12.dp),
    )
}
