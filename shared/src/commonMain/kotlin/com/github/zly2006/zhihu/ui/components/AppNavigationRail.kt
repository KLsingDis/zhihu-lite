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

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.github.zly2006.zhihu.ui.adaptive.NAVIGATION_RAIL_WIDTH
import com.github.zly2006.zhihu.ui.primitives.Surface

/**
 * 大屏主壳侧边导航栏（E14-b 自建）。
 *
 * 96dp 固定宽度、图标在上文字在下，不展开也收不起（Q13）。导航项内容与底栏
 * [AppMainNavigationBar] 共用 [AppNavigationItemContent]（眉线选中态），
 * 同一套 [AppNavigationItem] 语义和 `nav_tab_<destination>` 测试 tag。
 *
 * 高度铺满内容区；系统栏避让走内层 Column 的 systemBars insets，
 * 每项 64dp 槽位顶对齐（7 项 448dp + insets，600dp 横屏放得下）。
 */
@Composable
fun AppNavigationRail(
    items: List<AppNavigationItem>,
    modifier: Modifier = Modifier,
) {
    Surface(
        color = MaterialTheme.colorScheme.surfaceContainer,
        modifier =
            modifier
                .width(NAVIGATION_RAIL_WIDTH)
                .fillMaxHeight(),
    ) {
        Column(
            modifier =
                Modifier
                    .fillMaxHeight()
                    .windowInsetsPadding(WindowInsets.systemBars)
                    .selectableGroup(),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            items.forEach { item ->
                Box(
                    modifier =
                        Modifier
                            .fillMaxWidth()
                            .height(64.dp)
                            .testTag(item.tag)
                            .selectable(
                                selected = item.selected,
                                role = Role.Tab,
                                onClick = item.onClick,
                            ),
                    contentAlignment = Alignment.Center,
                ) {
                    AppNavigationItemContent(item)
                }
            }
        }
    }
}
