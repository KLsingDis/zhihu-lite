/*
 * Zhihu++ - Free & Ad-Free Zhihu client for all platforms.
 * Copyright (C) 2024-2026, zly2006 <i@zly2006.me>
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as
 * published by the Free Software Foundation (version 3 only).
 *
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE. See the
 * GNU Affero General Public License for more details.
 *
 * You should have received a copy of the GNU Affero General Public License
 * along with this program. If not, see <https://www.gnu.org/licenses/>.
 */

package com.github.zly2006.zhihu.ui.article

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.github.zly2006.zhihu.data.AigcLevel
import com.github.zly2006.zhihu.platform.SettingsStore
import com.github.zly2006.zhihu.theme.AppTheme
import com.github.zly2006.zhihu.theme.AppTokens
import com.github.zly2006.zhihu.ui.primitives.Surface
import com.github.zly2006.zhihu.ui.primitives.Text
import com.github.zly2006.zhihu.util.formatFullDateTime
import com.github.zly2006.zhihu.viewmodel.ArticleViewModel
import com.github.zly2006.zhihu.viewmodel.filter.AigcScorer
import com.github.zly2006.zhihu.viewmodel.filter.toAigcSettings

@Suppress("UnusedReceiverParameter") // 确保竖式布局
@Composable
internal fun ColumnScope.ArticleDateTexts(
    viewModel: ArticleViewModel,
    showPublishedDate: Boolean,
) {
    if (showPublishedDate) {
        // createdAt 未到（deeplink 进入、无日期缓存恢复）时不渲染，修「发布于 1970」闪现；
        // 加载中用等高占位，详情返回后只换内容不涨行高。
        if (viewModel.createdAt > 0L) {
            Text(
                "发布于 " + formatFullDateTime(viewModel.createdAt),
                color = AppTheme.colors.onSurfaceVariant,
                fontSize = 11.sp,
            )
        } else if (viewModel.isLoading) {
            ArticleLoadingPlaceholder(
                Modifier
                    .width(140.dp)
                    .height(with(LocalDensity.current) { 15.sp.toDp() }),
            )
        }
    }
    // 列表预填只有 createdAt；updatedAt 要等详情确认，未到时不渲染「编辑于」，
    // 否则会先闪出一行 1970。
    if (viewModel.updatedAt > 0L && viewModel.createdAt != viewModel.updatedAt) {
        Text(
            "编辑于 " + formatFullDateTime(viewModel.updatedAt),
            color = AppTheme.colors.onSurfaceVariant,
            fontSize = 11.sp,
        )
    }
}

/**
 * 端侧 AIGC 判定摘要。
 *
 * 与上方的「N 人认为包含 AIGC」是两回事：那是平台侧的人工/投票标记，
 * 这里是本机规则跑出来的推测，必须分开呈现，避免用户把两者混为一谈。
 * 只在设置里开启识别后出现，未命中时不占位。
 */
@Composable
internal fun ArticleAigcAssessment(
    viewModel: ArticleViewModel,
    settings: SettingsStore,
) {
    val aigcSettings = settings.toAigcSettings()
    if (!aigcSettings.enabled) return
    val body = viewModel.content.ifBlank { viewModel.previewContent }
    val verdict = remember(viewModel.title, body) {
        AigcScorer.assess(
            title = viewModel.title,
            summary = viewModel.previewExcerpt,
            body = body,
            config = aigcSettings.scoringConfig,
        )
    }
    if (!verdict.isHit) return
    val highlySuspected = verdict.level == AigcLevel.HIGHLY_SUSPECTED
    Spacer(modifier = Modifier.height(8.dp))
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("article_aigc_assessment"),
        shape = AppTokens.shapes.small,
        color = if (highlySuspected) {
            AppTheme.colors.errorContainer
        } else {
            AppTheme.colors.secondaryContainer
        },
        contentColor = if (highlySuspected) {
            AppTheme.colors.onErrorContainer
        } else {
            AppTheme.colors.onSecondaryContainer
        },
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Text(
                text = if (highlySuspected) "端侧判定：高度疑似 AIGC" else "端侧判定：疑似 AIGC",
                style = AppTheme.type.labelLarge,
            )
            if (verdict.reasons.isNotEmpty()) {
                Text(
                    text = verdict.reasons.joinToString("；"),
                    style = AppTheme.type.bodySmall,
                )
            }
            Text(
                text = "由本机文本特征规则推测，仅供参考，不代表平台结论。",
                style = AppTheme.type.labelSmall,
            )
        }
    }
}
