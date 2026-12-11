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
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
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
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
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
import com.github.zly2006.zhihu.navigation.Article
import com.github.zly2006.zhihu.navigation.LocalNavigator
import com.github.zly2006.zhihu.navigation.NavDestination
import com.github.zly2006.zhihu.platform.UserMessageDuration
import com.github.zly2006.zhihu.platform.rememberSettingsStore
import com.github.zly2006.zhihu.platform.rememberUserMessageSink
import com.github.zly2006.zhihu.theme.AppFeedMetrics
import com.github.zly2006.zhihu.theme.AppTokens
import com.github.zly2006.zhihu.theme.LocalReduceMotion
import com.github.zly2006.zhihu.ui.LocalContentDetailPrefetcher
import com.github.zly2006.zhihu.ui.LocalSelectedContentDestination
import com.github.zly2006.zhihu.ui.articleSharedAvatarKey
import com.github.zly2006.zhihu.ui.articleSharedTitleKey
import com.github.zly2006.zhihu.ui.icons.AppIcons
import com.github.zly2006.zhihu.ui.icons.MoreVert
import com.github.zly2006.zhihu.ui.sharedFeedElement
import com.github.zly2006.zhihu.ui.subscreens.PREF_FONT_SIZE
import com.github.zly2006.zhihu.ui.subscreens.PREF_LINE_HEIGHT
import com.github.zly2006.zhihu.util.parseEmphasizedHtmlTextWithTheme
import com.github.zly2006.zhihu.viewmodel.QUALITY_FILTER_MODE_PREFERENCE_KEY
import com.github.zly2006.zhihu.viewmodel.filter.AigcSettings

/**
 * 信息流卡片。
 *
 * 内容排列：来源标签（可选）→ 标题通栏 → 头像 + 作者/摘要两列。
 * 标题永远在最上，作者信息退到头像行，长标题不会被头像列挤窄。
 * 容器材质由 `feedCardStyle` 决定：分割线或卡片。
 *
 * 修改这个组件时要同步复核 `showFeedThumbnail` 和 `feedCardStyle` 对各信息流入口的影响。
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
    val cardInteractionSource = remember { MutableInteractionSource() }
    val isCardPressed by cardInteractionSource.collectIsPressedAsState()
    // 按下即预取正文：详情页 loadArticle 会 join 同一个 in-flight 请求，把摘要→正文的
    // 替换提前到页面转场期间，减少落位后的高度重排（E12-4）。平台未注入实现时为空。
    val prefetchContentDetail = LocalContentDetailPrefetcher.current
    LaunchedEffect(isCardPressed) {
        if (!isCardPressed || prefetchContentDetail == null || item.isFiltered) return@LaunchedEffect
        item.navDestination?.let(prefetchContentDetail)
    }
    val reduceMotion = LocalReduceMotion.current
    val cardPressScale by animateFloatAsState(
        targetValue = if (isCardPressed && !reduceMotion) 0.985f else 1f,
        animationSpec = AppTokens.fastSpatialSpec(),
        label = "feedCardPressScale",
    )
    val cardCornerRadius by animateDpAsState(
        targetValue = if (isCardPressed && !reduceMotion) AppTokens.radius.xl else AppTokens.radius.lg,
        animationSpec = AppTokens.fastSpatialSpec(),
        label = "feedCardPressCorner",
    )

    if (feedCardStyle == "divider") {
        Column(
            modifier = modifier
                .fillMaxWidth()
                .semantics { selected = isSelected }
                .then(if (isSelected) Modifier.background(selectedContainerColor) else Modifier)
                .then(maxHeightModifier)
                .graphicsLayer {
                    scaleX = cardPressScale
                    scaleY = cardPressScale
                }.clickable(
                    interactionSource = cardInteractionSource,
                    indication = androidx.compose.foundation.LocalIndication.current,
                ) { performClick(item) },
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
                showSourceLabel = showSourceLabel,
            )
            HorizontalDivider(
                modifier = Modifier.padding(start = horizontalPadding),
                thickness = metrics.hairline,
                color = MaterialTheme.colorScheme.outlineVariant,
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
            val dynamicCardShape = RoundedCornerShape(cardCornerRadius)
            Card(
                colors = if (isSelected) {
                    CardDefaults.cardColors(containerColor = selectedContainerColor)
                } else {
                    CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                    )
                },
                shape = dynamicCardShape,
                modifier = Modifier
                    .fillMaxWidth()
                    .graphicsLayer {
                        scaleX = cardPressScale
                        scaleY = cardPressScale
                    }
                    // X 的卡片靠 1dp 发丝边和底色分层，不加阴影；按压时在官方 16dp(large)↔20dp(extraLarge) 档位形变。
                    .border(1.dp, MaterialTheme.colorScheme.outlineVariant, dynamicCardShape)
                    .clickable(
                        interactionSource = cardInteractionSource,
                        indication = androidx.compose.foundation.LocalIndication.current,
                    ) { performClick(item) },
                // 时间线要靠留白和细线分层，不用阴影；卡片样式用底色区分层级。
                elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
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
                    showSourceLabel = showSourceLabel,
                )
            }
        }
    }
}

/**
 * 时间线条目的内容：标题通栏在最上，其下是头像 + 作者行、摘要 + 缩略图、想法图片。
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
    showSourceLabel: Boolean,
) {
    val settings = rememberSettingsStore()
    val fontSizePercent = remember { settings.getInt(PREF_FONT_SIZE, 100) }
    val lineHeightPercent = remember { settings.getInt(PREF_LINE_HEIGHT, 160) }
    val sourceLabel = item.feed?.sourceLabel.takeUnless { item.isFiltered }
    val visiblePinImages = pinImages.takeIf { showFeedThumbnail && !item.isFiltered }.orEmpty()
    val thumbnail = thumbnailModel?.takeIf { showFeedThumbnail && !item.isFiltered }
    // E11-5 共享元素键：目标为 Article 的条目才挂接；navDestination 每次访问都
    // 解码 JSON，键按 item 记忆一次。与文章页 articleShared*Key 同一推导口径。
    val sharedArticle = remember(item) { item.navDestination as? Article }
    val sharedTitleKey = sharedArticle?.let(::articleSharedTitleKey)
    val sharedAvatarKey = sharedArticle?.let(::articleSharedAvatarKey)
    val bodyStyle = MaterialTheme.typography.bodyMedium.copy(
        fontSize = 15.sp * fontSizePercent / 100,
        lineHeight = 15.sp * fontSizePercent / 100 * lineHeightPercent / 100,
    )

    Column(modifier = Modifier.fillMaxWidth()) {
        if (showSourceLabel) {
            FeedCardSourceLabel(
                sourceLabel = sourceLabel,
                modifier = Modifier.padding(
                    start = horizontalPadding,
                    top = verticalPadding,
                    bottom = 2.dp,
                ),
            )
        }
        val hasTitle = item.title.isNotEmpty()
        if (hasTitle) {
            FeedTitle(
                item = item,
                fontSizePercent = fontSizePercent,
                sharedKey = sharedTitleKey,
                modifier = Modifier.padding(
                    start = horizontalPadding,
                    end = horizontalPadding,
                    top = if (showSourceLabel) 2.dp else verticalPadding,
                ),
            )
        }
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(
                    start = horizontalPadding,
                    end = horizontalPadding,
                    top = when {
                        hasTitle -> 0.dp
                        showSourceLabel -> 2.dp
                        else -> verticalPadding
                    },
                    bottom = verticalPadding,
                ),
            verticalAlignment = Alignment.Top,
        ) {
            FeedAuthorAvatar(item, metrics, sharedAvatarKey)
            Column(modifier = Modifier.weight(1f)) {
                FeedAuthorLine(
                    item = item,
                    metrics = metrics,
                    nameStyle = authorNameStyle(),
                    showMenu = showMenu,
                    onShowMenuChange = onShowMenuChange,
                    showAigcBadge = settings.getBoolean(AigcSettings.ENABLED_KEY, false),
                    menuItems = menuItems,
                )
                Row(modifier = Modifier.fillMaxWidth()) {
                    Text(
                        text = parseEmphasizedHtmlTextWithTheme(item.summary ?: ""),
                        style = bodyStyle,
                        color = AppTokens.bodyTextColor(),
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
    sharedKey: String? = null,
) {
    val avatarSrc = item.avatarSrc
    val authorName = item.authorName
    // 头像列永远占位：加载失败或没有头像时退回首字底色块，
    // 否则正文会向左跳一格，列表看起来忽宽忽窄。
    // 首字回退态不挂共享元素：文章页对应位置是网络头像，两者互变会飞一块色块过去。
    Box(
        modifier = Modifier
            .padding(end = metrics.avatarGap)
            .size(metrics.avatarSize)
            .sharedFeedElement(sharedKey.takeIf { avatarSrc != null && authorName != null }),
        contentAlignment = Alignment.Center,
    ) {
        if (avatarSrc != null && authorName != null) {
            AsyncImage(
                model = avatarSrc,
                contentDescription = "Avatar",
                modifier = Modifier
                    .fillMaxSize()
                    .clip(CircleShape),
                contentScale = ContentScale.Crop,
            )
        } else {
            Surface(
                modifier = Modifier.fillMaxSize(),
                shape = CircleShape,
                color = MaterialTheme.colorScheme.surfaceContainerHighest,
                contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Text(
                        text = authorName?.take(1) ?: "知",
                        style = MaterialTheme.typography.titleMedium,
                    )
                }
            }
        }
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
    showAigcBadge: Boolean,
    menuItems: @Composable ColumnScope.(dismissMenu: () -> Unit) -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Row(
            modifier = Modifier.weight(1f),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            val authorName = item.authorName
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
                if (showAigcBadge && item.aigcVerdict?.isHit == true) {
                    Spacer(Modifier.width(4.dp))
                    AigcBadge(item.aigcVerdict)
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
    fontSizePercent: Int,
    sharedKey: String? = null,
    modifier: Modifier = Modifier,
) {
    if (item.title.isEmpty()) return
    val baseSize = 17.sp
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
        modifier = modifier
            .padding(bottom = 4.dp)
            .sharedFeedElement(sharedKey, crossFade = true),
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
                imageVector = AppIcons.MoreVert,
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
                    .background(MaterialTheme.colorScheme.scrim.copy(alpha = 0.55f)),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = "+$remainingCount",
                    // 遮罩上的文字属于内容层，按图片可比对性固定用白色，不跟主题语义色。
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
