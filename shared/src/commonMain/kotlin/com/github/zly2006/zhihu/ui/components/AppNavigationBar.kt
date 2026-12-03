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

import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.height
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.github.zly2006.zhihu.theme.AppTokens

/** 底部导航栏的一个 tab。 */
class AppNavigationItem(
    val label: String,
    val icon: ImageVector,
    val unselectedIcon: ImageVector = icon,
    val selected: Boolean,
    val tag: String,
    val onClick: () -> Unit,
)

/** 底栏标准高度（不含系统手势区）。M3 带文字的导航栏是 80dp，压到 64dp 会挤掉文字的行高。 */
val AppNavigationBarHeight: Dp = 80.dp

/**
 * 主壳底部导航栏。
 *
 * 选中项用实心图标，未选中项用 [AppNavigationItem.unselectedIcon]（通常是描边图标），
 * 与 M3 导航栏的「选中实心 / 未选中描边」约定一致。
 * 保留 `nav_tab_<destination>` 测试 tag 与相同的点击/重选语义。
 */
@Composable
fun AppMainNavigationBar(
    items: List<AppNavigationItem>,
    bottomPadding: Dp,
) {
    NavigationBar(
        containerColor = MaterialTheme.colorScheme.surfaceContainer,
        modifier = Modifier.height(AppNavigationBarHeight + bottomPadding),
    ) {
        items.forEach { item ->
            NavigationBarItem(
                selected = item.selected,
                onClick = item.onClick,
                label = { Text(item.label) },
                alwaysShowLabel = true,
                colors = NavigationBarItemDefaults.colors(),
                icon = {
                    Crossfade(
                        targetState = item.selected,
                        animationSpec = tween(durationMillis = AppTokens.motion.fast),
                        label = "navigationIcon",
                    ) { selected ->
                        Icon(
                            imageVector = if (selected) item.icon else item.unselectedIcon,
                            contentDescription = null,
                        )
                    }
                },
                modifier = Modifier.testTag(item.tag),
            )
        }
    }
}
