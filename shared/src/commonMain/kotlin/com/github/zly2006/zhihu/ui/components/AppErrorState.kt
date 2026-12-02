/*
 * 知乎轻阅 - 基于 Zhihu++ 的二次开发版本。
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

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CloudOff
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.WifiOff
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.github.zly2006.zhihu.theme.AppTokens
import com.github.zly2006.zhihu.util.UserFacingError
import com.github.zly2006.zhihu.util.UserFacingErrorKind

private fun UserFacingErrorKind.icon(): ImageVector = when (this) {
    UserFacingErrorKind.NoNetwork, UserFacingErrorKind.Timeout -> Icons.Outlined.WifiOff
    UserFacingErrorKind.BadResponse, UserFacingErrorKind.Parse -> Icons.Outlined.CloudOff
    else -> Icons.Outlined.ErrorOutline
}

/**
 * 占满可用区域的错误态。用于「首屏没有内容且加载失败」的情况，
 * 替代过去「空列表 + 一句英文 Toast」的表现。
 */
@Composable
fun AppErrorState(
    error: UserFacingError,
    modifier: Modifier = Modifier,
    onRetry: (() -> Unit)? = null,
) {
    var showDetail by remember(error) { mutableStateOf(false) }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = AppTokens.spacing.xl, vertical = AppTokens.spacing.xl + AppTokens.spacing.md),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Surface(
            shape = CircleShape,
            color = MaterialTheme.colorScheme.surfaceContainerHighest,
        ) {
            Icon(
                imageVector = error.kind.icon(),
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier
                    .padding(AppTokens.spacing.md)
                    .size(32.dp),
            )
        }

        Spacer(Modifier.height(AppTokens.spacing.md))

        Text(
            text = error.title,
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurface,
            textAlign = TextAlign.Center,
        )

        Spacer(Modifier.height(AppTokens.spacing.xs))

        Text(
            text = error.message,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )

        if (error.retryable && onRetry != null) {
            Spacer(Modifier.height(AppTokens.spacing.lg))
            AppFilledTonalButton(onClick = onRetry) {
                Icon(
                    imageVector = Icons.Outlined.Refresh,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp),
                )
                Spacer(Modifier.width(AppTokens.spacing.xs))
                Text("重试")
            }
        }

        if (!error.detail.isNullOrBlank()) {
            Spacer(Modifier.height(AppTokens.spacing.xxs))
            AppTextButton(onClick = { showDetail = !showDetail }) {
                Text(if (showDetail) "收起详情" else "查看详情")
            }
            if (showDetail) {
                Text(
                    text = error.detail,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Start,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = AppTokens.spacing.xxs),
                )
            }
        }
    }
}

/**
 * 贴在内容顶部的细横幅，用于「已有内容 + 本次刷新失败」，
 * 不遮挡内容，但让「现在断网了」这件事一眼可见。
 */
@Composable
fun AppOfflineBanner(
    error: UserFacingError,
    modifier: Modifier = Modifier,
    onRetry: (() -> Unit)? = null,
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        color = MaterialTheme.colorScheme.errorContainer,
        contentColor = MaterialTheme.colorScheme.onErrorContainer,
    ) {
        Row(
            modifier = Modifier.padding(start = AppTokens.spacing.md, end = AppTokens.spacing.xs, top = AppTokens.spacing.xs, bottom = AppTokens.spacing.xs),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                imageVector = error.kind.icon(),
                contentDescription = null,
                modifier = Modifier.size(18.dp),
            )
            Spacer(Modifier.width(AppTokens.spacing.sm))
            Text(
                text = "${error.title} · ${error.message}",
                style = MaterialTheme.typography.bodySmall,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
            if (onRetry != null) {
                AppTextButton(onClick = onRetry) {
                    Text("重试", style = MaterialTheme.typography.labelLarge)
                }
            }
        }
    }
}
