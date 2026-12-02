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

import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.compose.AsyncImage
import coil3.compose.LocalPlatformContext
import coil3.network.NetworkHeaders
import coil3.network.httpHeaders
import coil3.request.ImageRequest
import com.github.zly2006.zhihu.data.DataHolder
import com.github.zly2006.zhihu.data.Feed
import com.github.zly2006.zhihu.data.FeedDisplayItem
import com.github.zly2006.zhihu.data.navDestination
import com.github.zly2006.zhihu.data.officialBadge
import com.github.zly2006.zhihu.data.prepareNavigation
import com.github.zly2006.zhihu.data.sourceLabel
import com.github.zly2006.zhihu.data.target
import com.github.zly2006.zhihu.navigation.Account
import com.github.zly2006.zhihu.navigation.LocalNavigator
import com.github.zly2006.zhihu.navigation.NavDestination
import com.github.zly2006.zhihu.platform.UserMessageDuration
import com.github.zly2006.zhihu.platform.rememberSettingsStore
import com.github.zly2006.zhihu.platform.rememberUserMessageSink
import com.github.zly2006.zhihu.theme.AppFeedMetrics
import com.github.zly2006.zhihu.theme.AppTokens
import com.github.zly2006.zhihu.theme.LocalUiStyle
import com.github.zly2006.zhihu.theme.UiStyle
import com.github.zly2006.zhihu.theme.liquidGlassSemanticTokens
import com.github.zly2006.zhihu.ui.LocalSelectedContentDestination
import com.github.zly2006.zhihu.ui.subscreens.PREF_FONT_SIZE
import com.github.zly2006.zhihu.ui.subscreens.PREF_LINE_HEIGHT
import com.github.zly2006.zhihu.util.parseEmphasizedHtmlTextWithTheme
import com.github.zly2006.zhihu.viewmodel.QUALITY_FILTER_MODE_PREFERENCE_KEY
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.basic.Card as MiuixCard
import top.yukonga.miuix.kmp.basic.CardDefaults as MiuixCardDefaults

/**
 * 信息流卡片。
 *
 * 内容排列统一走「时间线」布局（左头像列 + 右内容列，作者在最上），三套 UI 风格只在容器材质上有区别：
 * Material3 / Liquid Glass 用分割线或卡片，Miuix 用分组卡片。
 *
 * 修改这个组件时要同步复核 `showFeedThumbnail`、`feedCardStyle`、`duo3_card_appearance`、
 * `duo3_card_layout` 和 `duo3_card_large_title` 对各信息流入口的影响。
 */
@OptIn(ExperimentalSharedTransitionApi::class)
@Composable
fun FeedCard(
    item: FeedDisplayItem,
    modifier: Modifier = Modifier,
    readingQueueSourceId: String? = null,
    maxHeight: Dp = 240.dp,
    thumbnailUrl: String? = null,
    horizontalPadding: Dp = 16.dp,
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
    val duo3CardAppearance = remember { settings.getBoolean("duo3_card_appearance", false) }
    val duo3CardLayout = remember { settings.getBoolean("duo3_card_layout", false) }
    val duo3CardLargeTitle = remember { settings.getBoolean("duo3_card_large_title", true) }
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
    val uiStyle = LocalUiStyle.current
    val isLiquidGlass = uiStyle == UiStyle.LiquidGlass
    val isMiuix = uiStyle == UiStyle.Miuix
    val glassTokens = liquidGlassSemanticTokens()
    val metrics = AppTokens.feed
    val maxHeightModifier = if (showPinImages || duo3CardLayout) Modifier else Modifier.heightIn(max = maxHeight)

    if (isMiuix) {
        Box(
            modifier = modifier
                .fillMaxWidth()
                .semantics { selected = isSelected }
                .then(maxHeightModifier)
                .padding(horizontal = 12.dp, vertical = 6.dp),
        ) {
            MiuixCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { performClick(item) },
                cornerRadius = 16.dp,
                colors = MiuixCardDefaults.defaultColors(
                    color = if (isSelected) selectedContainerColor else MiuixTheme.colorScheme.surfaceContainer,
                ),
            ) {
                FeedTimeline(
                    item = item,
                    metrics = metrics,
                    horizontalPadding = metrics.cardPadding,
                    verticalPadding = metrics.cardPadding,
                    showFeedThumbnail = showFeedThumbnail,
                    thumbnailModel = thumbnailModel,
                    pinImages = pinImages,
                    showMenu = showMenu,
                    onShowMenuChange = { showMenu = it },
                    menuItems = menuItems,
                    authorAtBottom = duo3CardLayout,
                    largeTitle = duo3CardLargeTitle,
                    showSourceLabel = showSourceLabel,
                )
            }
        }
    } else if (feedCardStyle == "divider") {
        Column(
            modifier = modifier
                .fillMaxWidth()
                .semantics { selected = isSelected }
                .then(if (isSelected) Modifier.background(selectedContainerColor) else Modifier)
                .then(maxHeightModifier)
                .clickable { performClick(item) },
        ) {
            FeedTimeline(
                item = item,
                metrics = metrics,
                horizontalPadding = horizontalPadding,
                verticalPadding = metrics.rowPaddingV,
                showFeedThumbnail = showFeedThumbnail,
                thumbnailModel = thumbnailModel,
                pinImages = pinImages,
                showMenu = showMenu,
                onShowMenuChange = { showMenu = it },
                menuItems = menuItems,
                authorAtBottom = duo3CardLayout,
                largeTitle = duo3CardLargeTitle,
                showSourceLabel = showSourceLabel,
            )
            HorizontalDivider(
                modifier = Modifier.padding(start = dividerInsetFor(item, horizontalPadding, metrics)),
                thickness = metrics.hairline,
                color = if (isLiquidGlass) {
                    glassTokens.separator
                } else {
                    MaterialTheme.colorScheme.outlineVariant
                },
            )
        }
    } else {
        Box(
            modifier = modifier
                .fillMaxWidth()
                .semantics { selected = isSelected }
                .then(maxHeightModifier)
                .padding(horizontal = horizontalPadding, vertical = 8.dp),
        ) {
            Card(
                colors = if (isSelected) {
                    CardDefaults.cardColors(containerColor = selectedContainerColor)
                } else if (isLiquidGlass) {
                    CardDefaults.cardColors(containerColor = glassTokens.groupedSurface)
                } else if (duo3CardAppearance) {
                    CardDefaults.cardColors().copy(
                        containerColor = MaterialTheme.colorScheme.surfaceBright,
                    )
                } else {
                    CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                    )
                },
                shape = RoundedCornerShape(if (duo3CardAppearance) 24.dp else AppTokens.radius.lg),
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { performClick(item) },
                // 时间线要靠留白和细线分层，不用阴影；卡片样式用底色区分层级。
                elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
            ) {
                FeedTimeline(
                    item = item,
                    metrics = metrics,
                    horizontalPadding = if (duo3CardAppearance) 16.dp else metrics.cardPadding,
                    verticalPadding = metrics.cardPadding,
                    showFeedThumbnail = showFeedThumbnail,
                    thumbnailModel = thumbnailModel,
                    pinImages = pinImages,
                    showMenu = showMenu,
                    onShowMenuChange = { showMenu = it },
                    menuItems = menuItems,
                    authorAtBottom = duo3CardLayout,
                    largeTitle = duo3CardLargeTitle,
                    showSourceLabel = showSourceLabel,
                )
            }
        }
    }
}

/** 分割线缩进：有头像时对齐内容列，没有头像（例如质量屏蔽条目）时只留行边距。 */
private fun dividerInsetFor(
    item: FeedDisplayItem,
    horizontalPadding: Dp,
    metrics: AppFeedMetrics,
): Dp = if (item.hasAuthorAvatar) {
    horizontalPadding + metrics.avatarSize + metrics.avatarGap
} else {
    horizontalPadding
}

private val FeedDisplayItem.hasAuthorAvatar: Boolean
    get() = avatarSrc != null && authorName != null

/**
 * 时间线条目的内容：作者行、标题、摘要 + 缩略图、想法图片。
 *
 * 默认作者在左上角；`authorAtBottom = true` 时退回「内容在前、作者在后」的旧排版，
 * 只有显式打开 `duo3_card_layout` 的用户会走到这条路径。
 */
@Composable
private fun FeedTimeline(
    item: FeedDisplayItem,
    metrics: AppFeedMetrics,
    horizontalPadding: Dp,
    verticalPadding: Dp,
    showFeedThumbnail: Boolean,
    thumbnailModel: ImageRequest?,
    pinImages: List<DataHolder.Pin.ContentImage>,
    showMenu: Boolean,
    onShowMenuChange: (Boolean) -> Unit,
    menuItems: @Composable ColumnScope.(dismissMenu: () -> Unit) -> Unit,
    authorAtBottom: Boolean,
    largeTitle: Boolean,
    showSourceLabel: Boolean,
) {
    val settings = rememberSettingsStore()
    val fontSizePercent = remember { settings.getInt(PREF_FONT_SIZE, 100) }
    val lineHeightPercent = remember { settings.getInt(PREF_LINE_HEIGHT, 160) }
    val sourceLabel = item.feed?.sourceLabel.takeUnless { item.isFiltered }
    val visiblePinImages = pinImages.takeIf { showFeedThumbnail && !item.isFiltered }.orEmpty()
    val thumbnail = thumbnailModel?.takeIf { showFeedThumbnail && !item.isFiltered }
    val bodyStyle = MaterialTheme.typography.bodyMedium.copy(
        fontSize = 15.sp * fontSizePercent / 100,
        lineHeight = 15.sp * fontSizePercent / 100 * lineHeightPercent / 100,
    )

    Column(modifier = Modifier.fillMaxWidth()) {
        if (showSourceLabel) {
            FeedCardSourceLabel(
                sourceLabel = sourceLabel,
                modifier = Modifier.padding(
                    start = horizontalPadding + if (authorAtBottom) 0.dp else metrics.avatarSize + metrics.avatarGap,
                    top = verticalPadding,
                    bottom = 2.dp,
                ),
            )
        }
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(
                    start = horizontalPadding,
                    end = horizontalPadding,
                    top = if (showSourceLabel) 2.dp else verticalPadding,
                    bottom = verticalPadding,
                ),
            verticalAlignment = Alignment.Top,
        ) {
            if (!authorAtBottom) {
                FeedAuthorAvatar(item, metrics)
            }
            Column(modifier = Modifier.weight(1f)) {
                if (!authorAtBottom) {
                    FeedAuthorLine(
                        item = item,
                        metrics = metrics,
                        nameStyle = authorNameStyle(),
                        showMenu = showMenu,
                        onShowMenuChange = onShowMenuChange,
                        menuItems = menuItems,
                    )
                }
                FeedTitle(
                    item = item,
                    largeTitle = largeTitle,
                    fontSizePercent = fontSizePercent,
                )
                Row(modifier = Modifier.fillMaxWidth()) {
                    Text(
                        text = parseEmphasizedHtmlTextWithTheme(item.summary ?: ""),
                        style = bodyStyle,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = if (thumbnail != null) 3 else 4,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                    if (thumbnail != null) {
                        Spacer(modifier = Modifier.width(metrics.avatarGap))
                        AsyncImage(
                            model = thumbnail,
                            contentDescription = "Thumbnail",
                            modifier = Modifier
                                .size(metrics.thumbnailSize)
                                .clip(RoundedCornerShape(metrics.thumbnailCorner)),
                            contentScale = ContentScale.Crop,
                        )
                    }
                }
                PinFeedImages(
                    images = visiblePinImages,
                    modifier = Modifier.padding(top = 8.dp),
                )
                if (authorAtBottom) {
                    FeedAuthorLine(
                        item = item,
                        metrics = metrics,
                        nameStyle = authorNameStyle(),
                        showMenu = showMenu,
                        onShowMenuChange = onShowMenuChange,
                        menuItems = menuItems,
                        modifier = Modifier.padding(top = 8.dp),
                        showAvatar = true,
                    )
                }
            }
        }
    }
}

@Composable
private fun authorNameStyle(): TextStyle = MaterialTheme.typography.bodyMedium.copy(
    fontSize = 15.sp,
    fontWeight = FontWeight.Bold,
)

@Composable
private fun metaStyle(): TextStyle = MaterialTheme.typography.bodyMedium.copy(
    fontSize = 13.sp,
)

@Composable
private fun FeedAuthorAvatar(
    item: FeedDisplayItem,
    metrics: AppFeedMetrics,
) {
    val avatarSrc = item.avatarSrc
    val authorName = item.authorName
    if (avatarSrc != null && authorName != null) {
        AsyncImage(
            model = avatarSrc,
            contentDescription = "Avatar",
            modifier = Modifier
                .padding(end = metrics.avatarGap)
                .size(metrics.avatarSize)
                .clip(CircleShape),
            contentScale = ContentScale.Crop,
        )
    }
}

/**
 * 作者 + 次要信息（赞同数、评论数）+ 更多菜单。
 *
 * 名字用粗体，次要信息用灰色跟在后面，形式和 X 的时间线一致；
 * 更多菜单始终存在，保证任何条目都能「屏蔽用户 / 屏蔽话题」。
 */
@Composable
private fun FeedAuthorLine(
    item: FeedDisplayItem,
    metrics: AppFeedMetrics,
    nameStyle: TextStyle,
    showMenu: Boolean,
    onShowMenuChange: (Boolean) -> Unit,
    menuItems: @Composable ColumnScope.(dismissMenu: () -> Unit) -> Unit,
    modifier: Modifier = Modifier,
    showAvatar: Boolean = false,
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Row(
            modifier = Modifier.weight(1f),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            val avatarSrc = item.avatarSrc
            val authorName = item.authorName
            if (showAvatar && avatarSrc != null && authorName != null) {
                AsyncImage(
                    model = avatarSrc,
                    contentDescription = "Avatar",
                    modifier = Modifier
                        .clip(CircleShape)
                        .size(20.dp),
                )
                Spacer(Modifier.width(8.dp))
            }
            if (authorName != null) {
                Text(
                    text = authorName,
                    style = nameStyle,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false),
                )
                val authorBadge = item.authorBadgeV2.officialBadge()
                if (authorBadge?.isUsefulInList == true) {
                    Spacer(Modifier.width(4.dp))
                    AuthorBadge(authorBadge, compact = true)
                }
            }
            if (item.details.isNotEmpty()) {
                if (authorName != null) {
                    Spacer(Modifier.width(metrics.metaGap))
                }
                Text(
                    text = item.details,
                    style = metaStyle(),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
            }
        }
        FeedCardMenuBox(
            item = item,
            showMenu = showMenu,
            onShowMenuChange = onShowMenuChange,
            menuItems = menuItems,
            metrics = metrics,
        )
    }
}

@Composable
private fun FeedTitle(
    item: FeedDisplayItem,
    largeTitle: Boolean,
    fontSizePercent: Int,
) {
    if (item.title.isEmpty()) return
    // largeTitle 只由 duo3_card_large_title 控制，默认关闭时不改动既有字号。
    val baseSize = if (largeTitle) 19.sp else 17.sp
    val style = MaterialTheme.typography.titleMedium
    Text(
        text = parseEmphasizedHtmlTextWithTheme(item.title),
        style = style.copy(
            fontSize = baseSize * fontSizePercent / 100,
            lineHeight = baseSize * 1.4f * fontSizePercent / 100,
            fontWeight = FontWeight.SemiBold,
        ),
        maxLines = 2,
        color = MaterialTheme.colorScheme.onSurface,
        overflow = TextOverflow.Ellipsis,
        modifier = Modifier.padding(top = 2.dp, bottom = 4.dp),
    )
}

/**
 * 信息流条目右上角的更多菜单。
 *
 * 卡片只负责菜单的展开、收起和通用设置项；页面业务动作由 [menuItems] 直接提供。
 */
@Composable
private fun FeedCardMenuBox(
    item: FeedDisplayItem,
    showMenu: Boolean,
    onShowMenuChange: (Boolean) -> Unit,
    menuItems: @Composable ColumnScope.(dismissMenu: () -> Unit) -> Unit,
    metrics: AppFeedMetrics,
) {
    val navigator = LocalNavigator.current
    Box {
        AppIconButton(
            onClick = { onShowMenuChange(true) },
            modifier = Modifier.size(metrics.iconButtonSize),
        ) {
            Icon(
                imageVector = Icons.Default.MoreVert,
                contentDescription = "更多选项",
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(18.dp),
            )
        }
        AppDropdownMenu(
            expanded = showMenu,
            onDismissRequest = { onShowMenuChange(false) },
        ) {
            menuItems { onShowMenuChange(false) }
            AppDropdownMenuItem(
                text = { Text("外观设置") },
                onClick = {
                    onShowMenuChange(false)
                    navigator.onNavigate(Account.AppearanceSettings())
                },
            )
            if (item.isQualityFiltered) {
                AppDropdownMenuItem(
                    text = { Text("调整质量屏蔽") },
                    onClick = {
                        onShowMenuChange(false)
                        navigator.onNavigate(Account.RecommendSettings(QUALITY_FILTER_MODE_PREFERENCE_KEY))
                    },
                )
            }
        }
    }
}

@Composable
private fun PinFeedImages(
    images: List<DataHolder.Pin.ContentImage>,
    modifier: Modifier = Modifier,
) {
    when (images.size) {
        0 -> return
        1 -> {
            val image = images.single()
            AsyncImage(
                model = image.feedThumbnailUrl,
                contentDescription = "想法图片 1/1",
                modifier = modifier
                    .fillMaxWidth(1f / 3f)
                    .aspectRatio(1f)
                    .clip(RoundedCornerShape(8.dp))
                    .testTag("pin_feed_image_0"),
                contentScale = ContentScale.Crop,
            )
        }
        in 2..4 -> {
            Row(
                modifier = modifier
                    .fillMaxWidth()
                    .testTag("pin_feed_images"),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                images.forEachIndexed { index, image ->
                    PinFeedImage(
                        image = image,
                        index = index,
                        totalCount = images.size,
                        modifier = Modifier
                            .weight(1f)
                            .aspectRatio(1f),
                    )
                }
                repeat((3 - images.size).coerceAtLeast(0)) {
                    Spacer(
                        modifier = Modifier
                            .weight(1f)
                            .aspectRatio(1f),
                    )
                }
            }
        }
        else -> {
            val visibleImages = images.take(9)
            Column(
                modifier = modifier
                    .fillMaxWidth()
                    .testTag("pin_feed_images"),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                visibleImages.chunked(3).forEachIndexed { rowIndex, rowImages ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        rowImages.forEachIndexed { columnIndex, image ->
                            val index = rowIndex * 3 + columnIndex
                            PinFeedImage(
                                image = image,
                                index = index,
                                totalCount = images.size,
                                remainingCount = (images.size - 9).takeIf { index == 8 && it > 0 },
                                modifier = Modifier
                                    .weight(1f)
                                    .aspectRatio(1f),
                            )
                        }
                        repeat(3 - rowImages.size) {
                            Spacer(
                                modifier = Modifier
                                    .weight(1f)
                                    .aspectRatio(1f),
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PinFeedImage(
    image: DataHolder.Pin.ContentImage,
    index: Int,
    totalCount: Int,
    remainingCount: Int? = null,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(8.dp))
            .testTag("pin_feed_image_$index"),
    ) {
        AsyncImage(
            model = image.feedThumbnailUrl,
            contentDescription = "想法图片 ${index + 1}/$totalCount",
            modifier = Modifier.fillMaxSize(),
            contentScale = ContentScale.Crop,
        )
        if (remainingCount != null) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.55f)),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = "+$remainingCount",
                    color = Color.White,
                    style = MaterialTheme.typography.titleLarge,
                )
            }
        }
    }
}

internal val DataHolder.Pin.ContentImage.feedThumbnailUrl: String
    get() = thumbnail.ifBlank { url }

@Composable
private fun FeedCardSourceLabel(
    sourceLabel: String?,
    modifier: Modifier = Modifier,
) {
    val label = sourceLabel?.takeIf { it.isNotBlank() } ?: return
    Text(
        text = label,
        style = MaterialTheme.typography.bodyMedium.copy(fontSize = 13.sp),
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        modifier = modifier,
    )
}
