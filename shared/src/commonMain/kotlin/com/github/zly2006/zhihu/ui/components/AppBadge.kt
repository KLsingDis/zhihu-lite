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

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.FirstBaseline
import androidx.compose.ui.layout.LastBaseline
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.layoutId
import androidx.compose.ui.unit.dp
import com.github.zly2006.zhihu.theme.AppTheme
import com.github.zly2006.zhihu.ui.primitives.Text

/** 无内容圆点角标直径；带内容角标的最小边长与水平内边距。 */
private val BadgeDotSize = 6.dp
private val BadgeLargeSize = 16.dp
private val BadgeHorizontalPadding = 4.dp

/**
 * 角标相对锚点的偏移，数值沿用 M3 Badge 口径以保持 E14 前后的角标观感一致：
 * 有内容时水平贴齐、垂直上探；纯圆点时整颗落在锚点右上角内。
 */
private val BadgeWithContentHorizontalOffset = 12.dp
private val BadgeWithContentVerticalOffset = 14.dp
private val BadgeDotOffset = 6.dp

private const val BADGE_ANCHOR_LAYOUT_ID = "anchor"
private const val BADGE_LAYOUT_ID = "badge"

/**
 * 「这也」角标：自建圆点与数字胶囊，替代 M3 `Badge`。
 *
 * 尺寸、圆角与偏移沿用 M3 token，视觉与迁移前一致；只去掉 M3 组件依赖。
 * [text] 为 null 画纯圆点（未读点），否则画承载短文本的胶囊（未读数）。
 */
@Composable
fun AppBadge(
    modifier: Modifier = Modifier,
    text: String? = null,
    containerColor: Color = AppTheme.colors.error,
    contentColor: Color = AppTheme.colors.onError,
) {
    if (text == null) {
        Box(
            modifier = modifier
                .defaultMinSize(BadgeDotSize, BadgeDotSize)
                .background(containerColor, CircleShape),
        )
    } else {
        Box(
            modifier = modifier
                .defaultMinSize(BadgeLargeSize, BadgeLargeSize)
                .background(containerColor, RoundedCornerShape(percent = 50))
                .padding(horizontal = BadgeHorizontalPadding),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = text,
                color = contentColor,
                style = AppTheme.type.labelSmall,
                maxLines = 1,
                softWrap = false,
            )
        }
    }
}

/**
 * 「这也」角标容器：把 [badge] 贴在锚点 [content] 的右上角，替代 M3 `BadgedBox`。
 *
 * 布局口径复刻 M3：锚点占满容器并作为基线来源；角标按自身宽度判定是圆点还是胶囊，
 * 再按对应偏移摆放，锚点尺寸不受角标影响。
 */
@Composable
fun AppBadgedBox(
    badge: @Composable BoxScope.() -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit,
) {
    Layout(
        modifier = modifier,
        content = {
            Box(
                modifier = Modifier.layoutId(BADGE_ANCHOR_LAYOUT_ID),
                contentAlignment = Alignment.Center,
                content = content,
            )
            Box(modifier = Modifier.layoutId(BADGE_LAYOUT_ID), content = badge)
        },
    ) { measurables, constraints ->
        val badgePlaceable = measurables
            .first { it.layoutId == BADGE_LAYOUT_ID }
            // 高度给松约束：角标不该把锚点行高撑大，文字只需按自身行高排布。
            .measure(constraints.copy(minHeight = 0))
        val anchorPlaceable = measurables.first { it.layoutId == BADGE_ANCHOR_LAYOUT_ID }.measure(constraints)

        layout(
            width = anchorPlaceable.width,
            height = anchorPlaceable.height,
            alignmentLines = mapOf(
                FirstBaseline to anchorPlaceable[FirstBaseline],
                LastBaseline to anchorPlaceable[LastBaseline],
            ),
        ) {
            val hasContent = badgePlaceable.width > BadgeDotSize.roundToPx()
            val horizontalOffset =
                if (hasContent) BadgeWithContentHorizontalOffset else BadgeDotOffset
            val verticalOffset =
                if (hasContent) BadgeWithContentVerticalOffset else BadgeDotOffset

            anchorPlaceable.placeRelative(0, 0)
            badgePlaceable.placeRelative(
                x = anchorPlaceable.width - horizontalOffset.roundToPx(),
                y = -badgePlaceable.height + verticalOffset.roundToPx(),
            )
        }
    }
}
