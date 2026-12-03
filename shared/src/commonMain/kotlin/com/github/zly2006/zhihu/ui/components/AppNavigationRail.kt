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
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import com.github.zly2006.zhihu.theme.AppTokens
import com.github.zly2006.zhihu.ui.adaptive.NAVIGATION_RAIL_WIDTH

/**
 * 大屏主壳侧边导航栏。
 *
 * 96dp 固定宽度、图标在上文字在下，不展开也收不起（Q13）。选中项用实心图标，
 * 未选中项用 [AppNavigationItem.unselectedIcon]，与底栏 [AppMainNavigationBar]
 * 共用同一套 [AppNavigationItem] 语义和 `nav_tab_<destination>` 测试 tag。
 *
 * 高度铺满内容区；系统栏避让交给 [NavigationRail] 默认的 `windowInsets`。
 */
@Composable
fun AppNavigationRail(
    items: List<AppNavigationItem>,
    modifier: Modifier = Modifier,
) {
    NavigationRail(
        containerColor = MaterialTheme.colorScheme.surfaceContainer,
        modifier = modifier
            .width(NAVIGATION_RAIL_WIDTH)
            .fillMaxHeight(),
    ) {
        items.forEach { item ->
            NavigationRailItem(
                selected = item.selected,
                onClick = item.onClick,
                label = { Text(item.label) },
                alwaysShowLabel = true,
                colors = NavigationRailItemDefaults.colors(),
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
