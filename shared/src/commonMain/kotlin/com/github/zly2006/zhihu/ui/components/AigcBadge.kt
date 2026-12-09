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

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.github.zly2006.zhihu.data.AigcLevel
import com.github.zly2006.zhihu.data.AigcVerdict
import com.github.zly2006.zhihu.theme.AppTheme
import com.github.zly2006.zhihu.theme.AppTokens
import com.github.zly2006.zhihu.ui.icons.AppIcons
import com.github.zly2006.zhihu.ui.icons.ErrorOutline
import com.github.zly2006.zhihu.ui.icons.Info
import com.github.zly2006.zhihu.ui.primitives.Icon
import com.github.zly2006.zhihu.ui.primitives.Surface
import com.github.zly2006.zhihu.ui.primitives.Text

/**
 * 卡片上的端侧 AIGC 标记。
 *
 * 只做「提示」，不替代内容本身：疑似用中性容器色，高度疑似才用错误色，
 * 避免把规则法的判断渲染成确定结论。文案里带「疑似」二字，
 * 让用户一眼知道这是机器推测而不是官方处罚。
 */
@Composable
fun AigcBadge(
    verdict: AigcVerdict?,
    modifier: Modifier = Modifier,
    compact: Boolean = true,
) {
    val level = verdict?.level ?: return
    if (level == AigcLevel.NONE) return
    val highlySuspected = level == AigcLevel.HIGHLY_SUSPECTED
    val container = if (highlySuspected) {
        AppTheme.colors.errorContainer
    } else {
        AppTheme.colors.secondaryContainer
    }
    val content = if (highlySuspected) {
        AppTheme.colors.onErrorContainer
    } else {
        AppTheme.colors.onSecondaryContainer
    }
    val label = if (highlySuspected) "高度疑似 AIGC" else "疑似 AIGC"
    Surface(
        modifier = modifier.semantics { contentDescription = label },
        shape = AppTokens.shapes.extraSmall,
        color = container,
        contentColor = content,
    ) {
        Row(
            modifier = Modifier.padding(
                horizontal = if (compact) 4.dp else 6.dp,
                vertical = if (compact) 1.dp else 2.dp,
            ),
            horizontalArrangement = Arrangement.spacedBy(2.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                imageVector = if (highlySuspected) AppIcons.ErrorOutline else AppIcons.Info,
                contentDescription = null,
                modifier = Modifier.size(if (compact) 12.dp else 14.dp),
            )
            Text(
                text = if (compact) "AIGC" else label,
                style = AppTheme.type.labelSmall,
                fontWeight = FontWeight.Medium,
            )
        }
    }
}
