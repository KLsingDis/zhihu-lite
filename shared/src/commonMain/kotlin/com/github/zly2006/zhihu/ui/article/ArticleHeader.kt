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

package com.github.zly2006.zhihu.ui.article

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.util.lerp
import coil3.compose.AsyncImage
import com.github.zly2006.zhihu.navigation.Article
import com.github.zly2006.zhihu.navigation.ArticleType
import com.github.zly2006.zhihu.navigation.LocalNavigator
import com.github.zly2006.zhihu.navigation.Person
import com.github.zly2006.zhihu.navigation.Question
import com.github.zly2006.zhihu.theme.AppTheme
import com.github.zly2006.zhihu.ui.articleSharedAvatarKey
import com.github.zly2006.zhihu.ui.articleSharedTitleKey
import com.github.zly2006.zhihu.ui.components.AppIconButton
import com.github.zly2006.zhihu.ui.components.AuthorBadge
import com.github.zly2006.zhihu.ui.icons.AppIcons
import com.github.zly2006.zhihu.ui.icons.ArrowBack
import com.github.zly2006.zhihu.ui.icons.Block
import com.github.zly2006.zhihu.ui.icons.MoreVert
import com.github.zly2006.zhihu.ui.primitives.Icon
import com.github.zly2006.zhihu.ui.primitives.Surface
import com.github.zly2006.zhihu.ui.primitives.Text
import com.github.zly2006.zhihu.ui.sharedFeedElement
import com.github.zly2006.zhihu.util.formatCompactCount
import com.github.zly2006.zhihu.util.formatFullDateTime
import com.github.zly2006.zhihu.viewmodel.ArticleViewModel

internal const val ARTICLE_NEAR_TOP_THRESHOLD_DP = 240
internal const val ARTICLE_TOP_SNAP_THRESHOLD_DP = 88

internal data class ArticleNearTopState(
    /** 文档流大头部（标题 + 作者介绍）顺滑显现进度：1 = 完全在顶部可见，0 = 已滑入深读区。 */
    val headerRevealProgress: Float,
    /** 顶部紧凑单行栏小标题渐显进度：0 = 在顶部不重复显示，1 = 深读中清晰可见。 */
    val compactTitleAlpha: Float,
)

internal fun smoothStep01(x: Float): Float {
    val t = x.coerceIn(0f, 1f)
    return t * t * (3f - 2f * t)
}

/**
 * 计算长文滚动到距顶 [scrollY] 时，文档流大头部与顶部紧凑单行栏的交接进度。
 *
 * - 在深读区（`scrollY >= thresholdPx`）：顶部只保留紧凑单行栏，`compactTitleAlpha = 1f`，
 *   长文往回滑时不会弹出大块头部遮挡正文。
 * - 接近顶端（`scrollY <= thresholdPx`）：紧凑小标题渐隐，文档流大头部带平滑透明度与微位移浮现。
 */
internal fun computeArticleNearTopProgress(
    scrollY: Int,
    thresholdPx: Float,
): ArticleNearTopState {
    if (thresholdPx <= 0f) {
        return ArticleNearTopState(headerRevealProgress = 1f, compactTitleAlpha = 0f)
    }
    val ratio = (scrollY.coerceAtLeast(0) / thresholdPx).coerceIn(0f, 1f)
    val headerReveal = smoothStep01(1f - ratio)
    val compactRatio = ((ratio - 0.55f) / 0.45f).coerceIn(0f, 1f)
    return ArticleNearTopState(
        headerRevealProgress = headerReveal,
        compactTitleAlpha = smoothStep01(compactRatio),
    )
}

/**
 * 惯性停止时若停在近顶半遮区（0 < scrollY < snapThresholdPx）且并非正在向下快速滑离顶部，
 * 返回 true 提示外层吸附回顶端 `0`。
 */
internal fun shouldSnapArticleHeaderToTop(
    scrollY: Int,
    snapThresholdPx: Float,
    remainingVelocityY: Float,
): Boolean {
    if (scrollY <= 0 || snapThresholdPx <= 0f) return false
    if (scrollY >= snapThresholdPx) return false
    return remainingVelocityY >= -150f
}

/**
 * 文章详情页轻量紧凑单行顶栏（固定 64dp + 状态栏留白）。
 *
 * 长文中段往回滑时仅保留这一行返回/标题/菜单，绝不掉出大块标题遮挡阅读视线。
 */
@Composable
internal fun ArticleCompactTopBar(
    title: String,
    authorAvatarSrc: String,
    compactTitleAlpha: Float,
    onBackClick: () -> Unit,
    onMoreClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val statusBarHeight = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val containerColor = AppTheme.colors.surfaceContainer.copy(alpha = compactTitleAlpha.coerceIn(0f, 1f))
    Surface(
        modifier = modifier.fillMaxWidth(),
        color = containerColor,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = statusBarHeight)
                .height(64.dp)
                .padding(horizontal = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            AppIconButton(onClick = onBackClick) {
                Icon(AppIcons.ArrowBack, contentDescription = "返回")
            }
            Row(
                modifier = Modifier
                    .weight(1f)
                    .padding(horizontal = 4.dp)
                    .graphicsLayer { alpha = compactTitleAlpha },
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (authorAvatarSrc.isNotBlank()) {
                    AsyncImage(
                        model = authorAvatarSrc,
                        contentDescription = null,
                        modifier = Modifier
                            .size(22.dp)
                            .clip(CircleShape),
                        contentScale = ContentScale.Crop,
                    )
                    Spacer(Modifier.width(8.dp))
                }
                Text(
                    text = title,
                    style = AppTheme.type.titleMedium.copy(
                        fontSize = 16.sp,
                        fontWeight = FontWeight.SemiBold,
                    ),
                    color = AppTheme.colors.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            AppIconButton(onClick = onMoreClick) {
                Icon(AppIcons.MoreVert, contentDescription = "更多操作")
            }
        }
    }
}

/**
 * 文章详情页文档流固定槽位大头部。
 *
 * 所有槽位高度在首帧即锁定（56dp 作者介绍槽 + 24dp 元数据槽），确保异步全文返回时 0px 上下跳动；
 * 标题与头像内部挂接共享元素键，父容器应用近顶渐隐与轻微视差位移（仅在已滚动离开顶部时生效）。
 */
@Composable
internal fun ArticleDocumentHeader(
    article: Article,
    viewModel: ArticleViewModel,
    headerRevealProgress: Float,
    isScrolledPastZero: Boolean,
    onBlockAuthorClick: () -> Unit,
    showPublishedDate: Boolean,
    onVotersClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    val navigator = LocalNavigator.current
    val density = LocalDensity.current
    val contentLabel = when (article.type) {
        ArticleType.Answer -> "回答"
        ArticleType.Article -> "文章"
    }
    Column(
        modifier = modifier
            .fillMaxWidth()
            .graphicsLayer {
                if (isScrolledPastZero) {
                    alpha = lerp(0.15f, 1f, headerRevealProgress)
                    translationY = (1f - headerRevealProgress) * with(density) { -10.dp.toPx() }
                } else {
                    alpha = 1f
                    translationY = 0f
                }
            },
    ) {
        // 1. 标题槽：首帧即用路由预填标题，并挂接卡片->详情 sharedBounds。
        // 仅在正文仍处于顶部（!isScrolledPastZero）时保留共享元素键；已向下滚动离开顶部后，
        // 大标题已渐隐或滚出视口，返回时退化为普通淡出，避免大标题从屏幕外突然跳回卡片。
        val activeSharedTitleKey = articleSharedTitleKey(article).takeUnless { isScrolledPastZero }
        val activeSharedAvatarKey = articleSharedAvatarKey(article).takeUnless { isScrolledPastZero }
        val titleText = viewModel.title.ifBlank { article.title.takeUnless { it == "loading..." }.orEmpty() }
        if (titleText.isNotBlank()) {
            Text(
                text = titleText,
                style = AppTheme.type.headlineSmall.copy(
                    fontSize = 22.sp,
                    lineHeight = 30.sp,
                    fontWeight = FontWeight.SemiBold,
                ),
                color = AppTheme.colors.onSurface,
                // 卡片标题是 2 行 17sp，详情若不限行，sharedBounds 过渡期间两块不同行数的
                // 文本会同时可见（缩放 + 交叉淡化），看起来像标题「闪」了一下（E12-3）。
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier
                    .fillMaxWidth()
                    .let {
                        if (article.type == ArticleType.Answer && viewModel.questionId != 0L) {
                            it.clickable {
                                navigator.onNavigate(Question(viewModel.questionId, viewModel.title))
                            }
                        } else {
                            it
                        }
                    }.sharedFeedElement(activeSharedTitleKey, crossFade = true),
            )
        } else {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                ArticleLoadingPlaceholder(Modifier.fillMaxWidth().height(26.dp))
                ArticleLoadingPlaceholder(Modifier.fillMaxWidth(0.68f).height(26.dp))
            }
        }

        Spacer(Modifier.height(14.dp))

        // 2. 作者介绍固定槽（恒定 56dp 高，杜绝无简介/长简介导致的正文上下跳动）。
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(56.dp)
                .clickable(enabled = viewModel.authorId.isNotBlank() || viewModel.authorUrlToken.isNotBlank()) {
                    navigator.onNavigate(
                        Person(
                            id = viewModel.authorId,
                            urlToken = viewModel.authorUrlToken,
                            name = viewModel.authorName,
                        ),
                    )
                },
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (viewModel.authorAvatarSrc.isNotEmpty()) {
                // clip 必须挂在共享节点内侧：sharedElement 会把内容重绘到 overlay 层，
                // 节点外的 clip 对 overlay 不生效，过渡中会先飞出一块方形头像（E12-1）。
                AsyncImage(
                    model = viewModel.authorAvatarSrc,
                    contentDescription = "作者头像",
                    modifier = Modifier
                        .size(40.dp)
                        .sharedFeedElement(activeSharedAvatarKey)
                        .clip(CircleShape),
                    contentScale = ContentScale.Crop,
                )
            } else if (viewModel.isLoading) {
                ArticleLoadingPlaceholder(Modifier.size(40.dp).clip(CircleShape))
            } else {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(AppTheme.colors.surfaceContainerHighest),
                )
            }

            Spacer(Modifier.width(10.dp))

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.Center,
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (viewModel.authorName.isBlank() && viewModel.isLoading) {
                        ArticleLoadingPlaceholder(Modifier.width(96.dp).height(18.dp))
                    } else {
                        Text(
                            text = viewModel.authorName.ifBlank { "知乎用户" },
                            style = AppTheme.type.titleSmall.copy(
                                fontSize = 15.sp,
                                fontWeight = FontWeight.SemiBold,
                            ),
                            color = AppTheme.colors.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false),
                        )
                    }
                    if (viewModel.authorBadge != null) {
                        Spacer(Modifier.width(4.dp))
                        AuthorBadge(badge = viewModel.authorBadge, compact = false)
                    }
                }
                Spacer(Modifier.height(2.dp))
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(18.dp),
                    contentAlignment = Alignment.CenterStart,
                ) {
                    when {
                        viewModel.authorBio.isNotBlank() -> {
                            Text(
                                text = viewModel.authorBio,
                                style = AppTheme.type.bodySmall.copy(fontSize = 13.sp),
                                color = AppTheme.colors.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        viewModel.isLoading -> {
                            ArticleLoadingPlaceholder(
                                Modifier
                                    .fillMaxWidth(0.55f)
                                    .height(14.dp)
                                    .testTag("article_author_bio_skeleton"),
                            )
                        }
                        else -> {
                            Text(
                                text = "知乎$contentLabel",
                                style = AppTheme.type.bodySmall.copy(fontSize = 13.sp),
                                color = AppTheme.colors.onSurfaceVariant,
                                maxLines = 1,
                            )
                        }
                    }
                }
            }

            if (!viewModel.authorIsFollowing) {
                AppIconButton(
                    onClick = onBlockAuthorClick,
                    modifier = Modifier.testTag("article_block_author"),
                    enabled = viewModel.authorId.isNotBlank(),
                ) {
                    Icon(
                        AppIcons.Block,
                        contentDescription = "屏蔽该作者",
                        modifier = Modifier.size(20.dp),
                    )
                }
            }
        }

        Spacer(Modifier.height(6.dp))

        // 3. 元数据固定槽（恒高 24dp）：预填赞同人数 + 发布时间，加载完原位替换文案，0px 高度变化。
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(24.dp),
            contentAlignment = Alignment.CenterStart,
        ) {
            val voteText = viewModel.votersSocialText.ifBlank {
                viewModel.votersTotal?.let { "${formatCompactCount(it)} 人赞同了该$contentLabel" }
            }
            // 「置顶回答日期」开启时日期跟着赞同数固定在大头部；关闭时留给文末 DateTexts，
            // 保证同一份日期只出现一次。
            val datePart = if (showPublishedDate && viewModel.createdAt > 0L) {
                " · ${formatFullDateTime(viewModel.createdAt)}"
            } else {
                ""
            }
            val metaText = when {
                voteText != null -> voteText + datePart
                // 赞同数还没拿到但日期已知：先只写日期，避免出现「· 2024年…」这种孤儿分隔符。
                datePart.isNotBlank() -> datePart.removePrefix(" · ")
                else -> null
            }
            if (metaText == null) {
                // 计数未知时画骨架，绝不拿 0 顶替：0 是真实数值，先渲染再跳变就是 E12-5。
                // 加载结束后仍未知（网络失败）就留空槽，24dp 高度已被外层 Box 固定，不会推动正文。
                if (viewModel.isLoading) {
                    ArticleLoadingPlaceholder(
                        Modifier
                            .width(120.dp)
                            .height(12.dp)
                            .testTag("article_voters_skeleton"),
                    )
                }
            } else {
                Text(
                    text = metaText,
                    style = AppTheme.type.bodySmall.copy(fontSize = 13.sp),
                    color = AppTheme.colors.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = if (onVotersClick != null) {
                        Modifier.clickable(onClick = onVotersClick)
                    } else {
                        Modifier
                    },
                )
            }
        }
    }
}
