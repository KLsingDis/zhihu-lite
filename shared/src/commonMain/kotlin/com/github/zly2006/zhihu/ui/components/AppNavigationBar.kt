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
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.github.zly2006.zhihu.theme.AppTokens
import com.github.zly2006.zhihu.ui.primitives.Icon
import com.github.zly2006.zhihu.ui.primitives.Surface
import com.github.zly2006.zhihu.ui.primitives.Text

/** 底部导航栏的一个 tab。 */
class AppNavigationItem(
    val label: String,
    val icon: ImageVector,
    val unselectedIcon: ImageVector = icon,
    val selected: Boolean,
    val tag: String,
    val onClick: () -> Unit,
)

/** 底栏标准高度（不含系统手势区）。带文字的导航栏是 80dp，压到 64dp 会挤掉文字的行高。 */
val AppNavigationBarHeight: Dp = 80.dp

/**
 * 底栏 / 侧栏共用的导航项内容（E14-b，plan §四.3）：
 * 图标上方蓝色眉线 20×2dp（选中淡入，未选中保留槽位防跳动）+ Fill/描边图标 Crossfade + 12sp 标签。
 * 选中 = 墨色图标 + 蓝标签；未选中 = 灰描边图标 + 灰标签。总高 48dp。
 */
@Composable
internal fun AppNavigationItemContent(item: AppNavigationItem) {
    val indicatorAlpha by animateFloatAsState(
        targetValue = if (item.selected) 1f else 0f,
        animationSpec = AppTokens.effectsSpec(),
        label = "navigationIndicator",
    )
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Box(
            modifier =
                Modifier
                    .size(width = 20.dp, height = 2.dp)
                    .clip(RoundedCornerShape(1.dp))
                    .alpha(indicatorAlpha)
                    .background(MaterialTheme.colorScheme.primary),
        )
        Spacer(Modifier.height(4.dp))
        Crossfade(
            targetState = item.selected,
            animationSpec = tween(durationMillis = AppTokens.motion.fast),
            label = "navigationIcon",
        ) { selected ->
            Icon(
                imageVector = if (selected) item.icon else item.unselectedIcon,
                contentDescription = null,
                tint =
                    if (selected) {
                        MaterialTheme.colorScheme.onSurface
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    },
            )
        }
        Spacer(Modifier.height(2.dp))
        Text(
            text = item.label,
            style = TextStyle(fontSize = 12.sp, fontWeight = FontWeight.Medium, lineHeight = 16.sp),
            color =
                if (item.selected) {
                    MaterialTheme.colorScheme.primary
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                },
            maxLines = 1,
        )
    }
}

/**
 * 主壳底部导航栏（E14-b 自建）。
 *
 * foundation selectable + selectableGroup 提供 Role.Tab 与 selected 语义，
 * 按压反馈走主题根注入的 InkIndication。保留 `nav_tab_<destination>` 测试 tag
 * 与相同的点击/重选语义；[bottomPadding] 是系统手势区，留空在 80dp 行下方。
 */
@Composable
fun AppMainNavigationBar(
    items: List<AppNavigationItem>,
    bottomPadding: Dp,
) {
    Surface(
        color = MaterialTheme.colorScheme.surfaceContainer,
        modifier = Modifier.height(AppNavigationBarHeight + bottomPadding),
    ) {
        Column {
            Row(
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .height(AppNavigationBarHeight)
                        .selectableGroup(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                items.forEach { item ->
                    Box(
                        modifier =
                            Modifier
                                .weight(1f)
                                .fillMaxHeight()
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
            Spacer(Modifier.height(bottomPadding))
        }
    }
}
