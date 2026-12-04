/*
 * 这也 - 基于 Zhihu++ 的二次开发版本。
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
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.compose.AsyncImage
import coil3.request.ImageRequest
import com.github.zly2006.zhihu.data.DataHolder
import com.github.zly2006.zhihu.data.FeedDisplayItem
import com.github.zly2006.zhihu.data.navDestination
import com.github.zly2006.zhihu.data.officialBadge
import com.github.zly2006.zhihu.data.sourceLabel
import com.github.zly2006.zhihu.data.target
import com.github.zly2006.zhihu.navigation.Account
import com.github.zly2006.zhihu.navigation.Article
import com.github.zly2006.zhihu.navigation.LocalNavigator
import com.github.zly2006.zhihu.platform.rememberSettingsStore
import com.github.zly2006.zhihu.theme.AppFeedMetrics
import com.github.zly2006.zhihu.theme.AppTokens
import com.github.zly2006.zhihu.ui.articleSharedAvatarKey
import com.github.zly2006.zhihu.ui.articleSharedTitleKey
import com.github.zly2006.zhihu.ui.icons.AppIcons
import com.github.zly2006.zhihu.ui.icons.MoreVert
import com.github.zly2006.zhihu.ui.primitives.Icon
import com.github.zly2006.zhihu.ui.primitives.Surface
import com.github.zly2006.zhihu.ui.primitives.Text
import com.github.zly2006.zhihu.ui.sharedFeedElement
import com.github.zly2006.zhihu.ui.subscreens.PREF_FONT_SIZE
import com.github.zly2006.zhihu.ui.subscreens.PREF_LINE_HEIGHT
import com.github.zly2006.zhihu.util.parseEmphasizedHtmlTextWithTheme
import com.github.zly2006.zhihu.viewmodel.QUALITY_FILTER_MODE_PREFERENCE_KEY

/**
 * 信息流条目的杂志式单列解剖（E14-a）：眉题 → 标题 hero → 摘要 + 右缩略图 → 底部署名行。
 *
 * 容器材质（分割线 / 卡片）由 [FeedCard] 决定，本文件只管内容排列。
 * [heightBudget] 为真（有 maxHeight 上限、约束有界）时：分割线容器经 [modifier] 传
 * `weight(1f, fill=false)`，摘要行也挂同档 weight，把解剖纳入「上限减发丝线」的预算，
 * 截断只发生在摘要区。为假（想法图卡豁免上限）时不挂任何纵向 weight：主轴无界时
 * Row/Column 测量策略给加权子件的目标空间是 mainAxisMin（fill=false 即 0），
 * 挂 weight 会把整棵子树压到 0 高，内容必须取自然高度。
 * 眉题类型词复用 `Feed.Target.description()` 的穷尽推导（FeedTargetDescriptionTest 覆盖），
 * target 为 null（广告 / 未知）时不造词。类型词每卡只出现一次（眉题）：来源文案以类型词
 * 结尾时合并染蓝不追加，署名行 details 为纯计数（用户裁决 2026-12-04）。眉题与署名行属 chrome 层，
 * 固定字阶，不随 PREF_FONT_SIZE / PREF_LINE_HEIGHT 阅读缩放；标题与摘要随。
 */
@Composable
internal fun FeedCardAnatomy(
    item: FeedDisplayItem,
    modifier: Modifier = Modifier,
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
    /** 有 maxHeight 上限（约束有界）才启用摘要行 weight 预算；想法图卡为假，见文件头注释。 */
    heightBudget: Boolean,
    /**
     * AIGC 疑似标签（F5，Q14=C 醒目层）。feed 级信号尚未供给（现只有文章级后端投票，
     * enableAigcMarking 默认关），M5 接线前恒 null；非 null 时渲染在眉题行右端。
     */
    aigcLabel: String? = null,
) {
    val settings = rememberSettingsStore()
    val fontSizePercent = remember { settings.getInt(PREF_FONT_SIZE, 100) }
    val lineHeightPercent = remember { settings.getInt(PREF_LINE_HEIGHT, 160) }
    val typeWord = item.feed?.target?.description()
    val sourceLabel = item.feed
        ?.sourceLabel
        .takeUnless { item.isFiltered }
        ?.takeIf { showSourceLabel && it.isNotBlank() }
    val visiblePinImages = pinImages.takeIf { showFeedThumbnail && !item.isFiltered }.orEmpty()
    val thumbnail = thumbnailModel?.takeIf { showFeedThumbnail && !item.isFiltered }
    val summary = item.summary?.takeIf { it.isNotBlank() }
    val hasSummaryRow = summary != null || thumbnail != null
    // 眉题唯一类型词（用户裁决 2026-12-04）：来源文案以类型词结尾时合并进眉题染蓝、
    // 不再追加「 · 类型」；署名行 details strip 类型前缀只留计数——类型词每卡只出现一次。
    val mergedType = typeWord?.takeIf { sourceLabel != null && sourceLabel.endsWith(it) }
    val eyebrowSource = if (mergedType != null) sourceLabel?.removeSuffix(mergedType) else sourceLabel
    // 署名只留纯计数：取 target.detailsText strip 类型前缀；不采 item.details 拼接的
    // actionText 后缀（来源/动作已由眉题承载，首页「推荐」等属噪声）。target null 回退 item.details。
    val bylineDetails = item.feed?.target?.detailsText?.let { base ->
        typeWord?.let { base.removePrefix("$it · ") } ?: base
    } ?: item.details
    // E11-5 共享元素键：目标为 Article 的条目才挂接；navDestination 每次访问都
    // 解码 JSON，键按 item 记忆一次。与文章页 articleShared*Key 同一推导口径。
    // 头像键随层级翻转挂到底部署名行（原左头像列），标题仍走 crossfade。
    val sharedArticle = remember(item) { item.navDestination as? Article }
    val sharedTitleKey = sharedArticle?.let(::articleSharedTitleKey)
    val sharedAvatarKey = sharedArticle?.let(::articleSharedAvatarKey)
    val bodyStyle = MaterialTheme.typography.bodyMedium.copy(
        fontSize = 15.sp * fontSizePercent / 100,
        lineHeight = 15.sp * fontSizePercent / 100 * lineHeightPercent / 100,
    )

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = horizontalPadding, vertical = verticalPadding),
    ) {
        if (typeWord != null || sourceLabel != null || aigcLabel != null) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    modifier = Modifier.weight(1f, fill = false),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    if (!eyebrowSource.isNullOrEmpty()) {
                        Text(
                            text = eyebrowSource,
                            style = eyebrowStyle(),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false),
                        )
                    }
                    if (sourceLabel != null && typeWord != null && mergedType == null) {
                        Text(
                            text = " · ",
                            style = eyebrowStyle(),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    if (typeWord != null) {
                        // 类型词用蓝墨水签名：刊物的安静层级，但一眼可辨内容形态。
                        Text(
                            text = typeWord,
                            style = eyebrowStyle(),
                            color = MaterialTheme.colorScheme.primary,
                        )
                    }
                }
                if (aigcLabel != null) {
                    Spacer(Modifier.width(metrics.metaGap))
                    FeedAigcBadge(aigcLabel)
                }
            }
            Spacer(Modifier.height(metrics.eyebrowGap))
        }
        FeedTitle(
            item = item,
            fontSizePercent = fontSizePercent,
            sharedKey = sharedTitleKey,
        )
        if (hasSummaryRow) {
            Spacer(Modifier.height(metrics.titleGap))
            // weight(fill=false)：maxHeight 上限触发时 Column 先测完眉题 / 标题 / 署名行
            // （均不加权），剩余空间才给摘要区——截断只发生在摘要，元数据行永不被切
            // （ui-e14-plan §5.2 高度上限口径）。无界时不挂 weight（见文件头注释）。
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .then(if (heightBudget) Modifier.weight(1f, fill = false) else Modifier),
            ) {
                Text(
                    text = parseEmphasizedHtmlTextWithTheme(summary ?: ""),
                    style = bodyStyle,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                if (thumbnail != null) {
                    Spacer(Modifier.width(metrics.avatarGap))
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
        }
        if (visiblePinImages.isNotEmpty()) {
            Spacer(Modifier.height(metrics.titleGap))
            PinFeedImages(images = visiblePinImages)
        }
        Spacer(Modifier.height(metrics.metaGapTop))
        FeedBylineRow(
            item = item,
            details = bylineDetails,
            metrics = metrics,
            sharedAvatarKey = sharedAvatarKey,
            showMenu = showMenu,
            onShowMenuChange = onShowMenuChange,
            menuItems = menuItems,
        )
    }
}

/** 眉题：12sp SemiBold，chrome 层固定字阶。 */
@Composable
private fun eyebrowStyle(): TextStyle = MaterialTheme.typography.bodyMedium.copy(
    fontSize = 12.sp,
    lineHeight = 16.sp,
    fontWeight = FontWeight.SemiBold,
)

/** 署名作者名：13sp Medium（原 15sp Bold 作者行降为署名）。 */
@Composable
private fun bylineNameStyle(): TextStyle = MaterialTheme.typography.bodyMedium.copy(
    fontSize = 13.sp,
    fontWeight = FontWeight.Medium,
)

@Composable
private fun metaStyle(): TextStyle = MaterialTheme.typography.bodyMedium.copy(
    fontSize = 13.sp,
)

/** 标题 hero：22sp SemiBold ≤2 行，行高 1.3；共享元素走 crossfade（两端字阶不同，不拉伸）。 */
@Composable
private fun FeedTitle(
    item: FeedDisplayItem,
    fontSizePercent: Int,
    sharedKey: String?,
) {
    if (item.title.isEmpty()) return
    val baseSize = 22.sp
    Text(
        text = parseEmphasizedHtmlTextWithTheme(item.title),
        style = MaterialTheme.typography.titleMedium.copy(
            fontSize = baseSize * fontSizePercent / 100,
            lineHeight = baseSize * 1.3f * fontSizePercent / 100,
            fontWeight = FontWeight.SemiBold,
        ),
        maxLines = 2,
        color = MaterialTheme.colorScheme.onSurface,
        overflow = TextOverflow.Ellipsis,
        modifier = Modifier.sharedFeedElement(sharedKey, crossFade = true),
    )
}

/**
 * 底部署名行：24dp 头像 + 13sp Medium 名 + compact 徽章 + 13sp 灰计数 details + ⋯（40dp 触控）。
 * [details] 已 strip 类型前缀（眉题唯一类型词裁决），只留赞同/评论等计数。
 *
 * 更多菜单始终存在，保证任何条目都能「屏蔽用户 / 屏蔽话题」。
 */
@Composable
private fun FeedBylineRow(
    item: FeedDisplayItem,
    details: String,
    metrics: AppFeedMetrics,
    sharedAvatarKey: String?,
    showMenu: Boolean,
    onShowMenuChange: (Boolean) -> Unit,
    menuItems: @Composable ColumnScope.(dismissMenu: () -> Unit) -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        FeedBylineAvatar(item, metrics, sharedAvatarKey)
        Spacer(Modifier.width(metrics.avatarGap))
        Row(
            modifier = Modifier.weight(1f),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            val authorName = item.authorName
            if (authorName != null) {
                Text(
                    text = authorName,
                    style = bylineNameStyle(),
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
            if (details.isNotEmpty()) {
                if (authorName != null) {
                    Spacer(Modifier.width(metrics.metaGap))
                }
                Text(
                    text = details,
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

/**
 * 署名头像：24dp 圆形，永远占位——加载失败或没有头像时退回首字底色块，
 * 保证所有条目作者名起点对齐（屏蔽条目走「知」首字回退）。
 * 首字回退态不挂共享元素：文章页对应位置是网络头像，两者互变会飞一块色块过去。
 */
@Composable
private fun FeedBylineAvatar(
    item: FeedDisplayItem,
    metrics: AppFeedMetrics,
    sharedKey: String?,
) {
    val avatarSrc = item.avatarSrc
    val authorName = item.authorName
    Box(
        modifier = Modifier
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
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = authorName?.take(1) ?: "知",
                        style = MaterialTheme.typography.bodyMedium.copy(fontSize = 12.sp, lineHeight = 16.sp),
                    )
                }
            }
        }
    }
}

/**
 * 信息流条目右下角的更多菜单。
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

/**
 * AIGC 疑似小徽章（Q14=C 醒目层）：warning 实色胶囊，眉题行右端。
 * feed 级信号由 M5（F5）供给，当前不可达；文案签核见 ui-e14-plan §十三。
 */
@Composable
private fun FeedAigcBadge(label: String) {
    Surface(
        shape = AppTokens.pill,
        color = AppTokens.semantic.warning,
        contentColor = AppTokens.semantic.onWarning,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium.copy(
                fontSize = 11.sp,
                lineHeight = 14.sp,
                fontWeight = FontWeight.SemiBold,
            ),
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
        )
    }
}
