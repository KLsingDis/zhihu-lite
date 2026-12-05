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
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE. See the
 * GNU Affero General Public License for more details.
 *
 * You should have received a copy of the GNU Affero General Public License
 * along with this program. If not, see <https://www.gnu.org/licenses/>.
 */

package com.github.zly2006.zhihu.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.github.zly2006.zhihu.navigation.LoginPromptRequest
import com.github.zly2006.zhihu.theme.AppTokens
import com.github.zly2006.zhihu.ui.icons.AppIcons
import com.github.zly2006.zhihu.ui.icons.Login
import com.github.zly2006.zhihu.ui.icons.Person

const val LOGIN_GATE_ROOT_TAG = "login_gate_root"
const val LOGIN_GATE_LOGIN_TAG = "login_gate_login"
const val LOGIN_PROMPT_SHEET_TAG = "login_prompt_sheet"
const val LOGIN_PROMPT_CONFIRM_TAG = "login_prompt_confirm"
const val LOGIN_PROMPT_CANCEL_TAG = "login_prompt_cancel"

/**
 * 未登录入口的统一卡片：账户页、关注、通知共用同一张卡，不再各写一套提示。
 *
 * [compact] 用于关注/通知这类空白态，缩小内边距并隐藏能力标签；[showBenefits] 只影响非 compact 形态。
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun LoginGate(
    onLogin: () -> Unit,
    modifier: Modifier = Modifier,
    title: String = "登录知乎",
    description: String = "同步关注、收藏、通知和阅读记录",
    showBenefits: Boolean = true,
    compact: Boolean = false,
) {
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .testTag(LOGIN_GATE_ROOT_TAG),
        shape = AppTokens.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Column(
            modifier = Modifier.padding(if (compact) 16.dp else 20.dp),
            verticalArrangement = Arrangement.spacedBy(if (compact) 12.dp else 16.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(if (compact) 44.dp else 56.dp)
                        .background(MaterialTheme.colorScheme.primaryContainer, AppTokens.pill),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        AppIcons.Person,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.size(if (compact) 24.dp else 30.dp),
                    )
                }
                Spacer(Modifier.width(if (compact) 12.dp else 16.dp))
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Text(
                        text = title,
                        style = if (compact) {
                            MaterialTheme.typography.titleMedium
                        } else {
                            MaterialTheme.typography.headlineSmall
                        },
                    )
                    Text(
                        text = description,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            if (showBenefits && !compact) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    LoginGateBenefit("关注动态")
                    LoginGateBenefit("收藏夹")
                    LoginGateBenefit("消息通知")
                }
            }

            AppButton(
                onClick = onLogin,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag(LOGIN_GATE_LOGIN_TAG),
            ) {
                Icon(AppIcons.Login, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text("登录")
            }
        }
    }
}

@Composable
private fun LoginGateBenefit(
    text: String,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier,
        shape = AppTokens.pill,
        color = MaterialTheme.colorScheme.secondaryContainer,
        contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelMedium,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
        )
    }
}

/**
 * 全局登录拦截弹层：赞同、收藏、关注、评论等写操作在未登录时弹同一个提示。
 *
 * 由 [com.github.zly2006.zhihu.ui.ZhihuMain] 在根级统一宿主，页面只负责发请求。
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LoginPromptSheet(
    request: LoginPromptRequest?,
    onDismiss: () -> Unit,
    onConfirm: () -> Unit,
) {
    if (request == null) return
    MyModalBottomSheet(
        onDismissRequest = onDismiss,
        modifier = Modifier.testTag(LOGIN_PROMPT_SHEET_TAG),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 24.dp, end = 24.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Text(
                text = "登录后才能${request.actionLabel}",
                style = MaterialTheme.typography.titleLarge,
            )
            Text(
                text = "登录后可赞同、评论、收藏和关注，操作会同步到你的知乎账号。",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            AppButton(
                onClick = onConfirm,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag(LOGIN_PROMPT_CONFIRM_TAG),
            ) {
                Text("去登录")
            }
            AppTextButton(
                onClick = onDismiss,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag(LOGIN_PROMPT_CANCEL_TAG),
            ) {
                Text("取消")
            }
        }
    }
}
