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

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil3.compose.LocalPlatformContext
import coil3.network.NetworkHeaders
import coil3.network.httpHeaders
import coil3.request.ImageRequest
import com.github.zly2006.zhihu.data.DataHolder
import com.github.zly2006.zhihu.data.Feed
import com.github.zly2006.zhihu.data.FeedDisplayItem
import com.github.zly2006.zhihu.data.navDestination
import com.github.zly2006.zhihu.data.prepareNavigation
import com.github.zly2006.zhihu.data.target
import com.github.zly2006.zhihu.navigation.LocalNavigator
import com.github.zly2006.zhihu.navigation.NavDestination
import com.github.zly2006.zhihu.platform.UserMessageDuration
import com.github.zly2006.zhihu.platform.rememberSettingsStore
import com.github.zly2006.zhihu.platform.rememberUserMessageSink
import com.github.zly2006.zhihu.theme.AppTokens
import com.github.zly2006.zhihu.ui.LocalSelectedContentDestination
import com.github.zly2006.zhihu.ui.primitives.HorizontalDivider
import com.github.zly2006.zhihu.ui.primitives.Surface

/**
 * 信息流卡片容器（E14-a 杂志式单列）。
 *
 * 内容解剖在 [FeedCardAnatomy]：眉题 → 标题 hero → 摘要 + 右缩略图 → 底部署名行。
 * 本文件只决定容器材质，由 `feedCardStyle` 选择：分割线（全宽发丝线）或卡片（20dp 圆角纸面）。
 * 高度上限只压缩摘要区，署名行永不被切；想法图卡豁免上限。
 *
 * 修改这个组件时要同步复核 `showFeedThumbnail` 和 `feedCardStyle` 对各信息流入口的影响。
 */
@Composable
fun FeedCard(
    item: FeedDisplayItem,
    modifier: Modifier = Modifier,
    readingQueueSourceId: String? = null,
    maxHeight: Dp = 280.dp,
    thumbnailUrl: String? = null,
    horizontalPadding: Dp = AppTokens.feed.rowPaddingH,
    menuItems: @Composable ColumnScope.(dismissMenu: () -> Unit) -> Unit = { _ -> },
    showSourceLabel: Boolean = false,
    /**
     * 默认点击行为：优先跳转到信息流条目的详情页；如果只能识别为外链则打开外链，否则提示暂不支持。
     */
    onClick: ((item: FeedDisplayItem, destination: NavDestination?) -> Unit)? = null,
) {
    val navigator = LocalNavigator.current
    val uriHandler = LocalUriHandler.current
    val userMessages = rememberUserMessageSink()
    val settings = rememberSettingsStore()
    val selectedDestination = LocalSelectedContentDestination.current
    var showMenu by remember { mutableStateOf(false) }
    val imageContext = LocalPlatformContext.current
    val thumbnailModel = remember(imageContext, thumbnailUrl) {
        thumbnailUrl?.takeIf { it.isNotBlank() }?.let {
            ImageRequest
                .Builder(imageContext)
                .data(it)
                // 样本图片在 off 上用默认 UA 返回 403，浏览器 UA 可正常返回原图。
                .httpHeaders(NetworkHeaders.Builder().set("User-Agent", "Mozilla/5.0").build())
                .build()
        }
    }
    val showFeedThumbnail = remember {
        settings.getBoolean("showFeedThumbnail", true)
    }
    val feedCardStyle = remember {
        settings.getString("feedCardStyle", "divider")
    }
    val pinImages = (item.feed?.target as? Feed.PinTarget)
        ?.content
        ?.filterIsInstance<DataHolder.Pin.ContentImage>()
        .orEmpty()
    val showPinImages = showFeedThumbnail && pinImages.isNotEmpty() && !item.isFiltered
    val isSelected = item.navDestination != null && item.navDestination == selectedDestination
    val selectedContainerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.55f)
    val performClick: (FeedDisplayItem) -> Unit = { clickedItem ->
        val destination = clickedItem.prepareNavigation(readingQueueSourceId)
        if (onClick != null) {
            onClick(clickedItem, destination)
        } else {
            destination?.let(navigator.onNavigate) ?: run {
                if (clickedItem.content?.startsWith("http") == true) {
                    uriHandler.openUri(clickedItem.content)
                } else {
                    userMessages.showMessage("暂不支持打开该内容", UserMessageDuration.Short)
                }
            }
        }
    }

    val metrics = AppTokens.feed
    val maxHeightModifier = if (showPinImages) Modifier else Modifier.heightIn(max = maxHeight)
    // 高度预算只在有 maxHeight 上限（约束有界）时启用。主轴无界时（LazyColumn 条目、
    // 想法图卡豁免上限）Row/Column 测量策略给加权子件的目标空间是 mainAxisMin，
    // fill=false 即 0——整棵子树会被压到 0 高（E14-a 截图曾因此想法卡文字全灭、
    // 图块在 y=0 重叠溢出）。故想法图卡不挂 weight，内容取自然高度。
    val heightBudget = !showPinImages

    if (feedCardStyle == "divider") {
        Column(
            modifier = modifier
                .fillMaxWidth()
                .semantics { selected = isSelected }
                .then(if (isSelected) Modifier.background(selectedContainerColor) else Modifier)
                .then(maxHeightModifier)
                .clickable { performClick(item) },
        ) {
            FeedCardAnatomy(
                item = item,
                // 分割线也占高度预算：解剖拿到「上限减发丝线」的约束，截断只发生在摘要区。
                modifier = if (heightBudget) Modifier.weight(1f, fill = false) else Modifier,
                heightBudget = heightBudget,
                metrics = metrics,
                horizontalPadding = horizontalPadding,
                verticalPadding = metrics.rowPaddingV,
                showFeedThumbnail = showFeedThumbnail,
                thumbnailModel = thumbnailModel,
                pinImages = pinImages,
                showMenu = showMenu,
                onShowMenuChange = { showMenu = it },
                menuItems = menuItems,
                showSourceLabel = showSourceLabel,
            )
            HorizontalDivider(thickness = metrics.hairline)
        }
    } else {
        // 卡片靠 1dp 发丝边和底色分层，不加阴影；圆角跟 Expressive 卡片档（20dp）。
        // Surface 基元自带 LocalInkShape：按压墨色与焦点环都被裁进圆角。
        Surface(
            onClick = { performClick(item) },
            modifier = modifier
                .fillMaxWidth()
                .semantics { selected = isSelected }
                .then(maxHeightModifier)
                .padding(horizontal = horizontalPadding, vertical = 8.dp),
            shape = AppTokens.shapes.extraLarge,
            color = if (isSelected) selectedContainerColor else MaterialTheme.colorScheme.surfaceContainerLow,
            border = BorderStroke(metrics.hairline, MaterialTheme.colorScheme.outlineVariant),
        ) {
            FeedCardAnatomy(
                item = item,
                metrics = metrics,
                horizontalPadding = metrics.cardPadding,
                verticalPadding = metrics.cardPadding,
                heightBudget = heightBudget,
                showFeedThumbnail = showFeedThumbnail,
                thumbnailModel = thumbnailModel,
                pinImages = pinImages,
                showMenu = showMenu,
                onShowMenuChange = { showMenu = it },
                menuItems = menuItems,
                showSourceLabel = showSourceLabel,
            )
        }
    }
}
