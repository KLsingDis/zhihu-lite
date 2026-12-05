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

package com.github.zly2006.zhihu.account

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.github.zly2006.zhihu.platform.rememberExternalUrlOpener
import com.github.zly2006.zhihu.ui.components.AppAlertDialog
import com.github.zly2006.zhihu.ui.components.AppButton
import com.github.zly2006.zhihu.ui.components.AppIconButton
import com.github.zly2006.zhihu.ui.components.AppOutlinedButton
import com.github.zly2006.zhihu.ui.components.AppScaffold
import com.github.zly2006.zhihu.ui.components.AppSegmentedChoice
import com.github.zly2006.zhihu.ui.components.AppTextButton
import com.github.zly2006.zhihu.ui.components.AppTopAppBar
import com.github.zly2006.zhihu.ui.icons.AppIcons
import com.github.zly2006.zhihu.ui.icons.ArrowBack

enum class LoginMethod(
    val label: String,
    val tag: String,
) {
    Phone("手机号", "login_mode_phone"),
    Qr("扫码", "login_mode_qr"),
    Web("网页", "login_mode_web"),
}

expect val supportedLoginMethods: List<LoginMethod>

@Composable
expect fun QrLoginPane(onLoginSuccess: (String) -> Unit)

@Composable
expect fun WebLoginPane(onLoginSuccess: (String) -> Unit)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LoginScreen(
    onLoginComplete: () -> Unit,
    onNavigateBack: () -> Unit,
    onContinueAsGuest: () -> Unit,
) {
    val openExternalUrl = rememberExternalUrlOpener()
    var noticeStep by rememberSaveable {
        mutableIntStateOf(0)
    }
    var selectedMethod by rememberSaveable(supportedLoginMethods) {
        mutableStateOf(supportedLoginMethods.first())
    }
    var loggedInUsername by remember { mutableStateOf<String?>(null) }
    val onLoginSuccess: (String) -> Unit = { username -> loggedInUsername = username }
    // 手机号面板自带协议说明，其它方式在这里补一句用途，避免三块内容层级不一致。
    val methodHint = when (selectedMethod) {
        LoginMethod.Phone -> null
        LoginMethod.Qr -> "打开知乎 App 扫一扫。"
        LoginMethod.Web -> "备用方式：在页面里用知乎账号登录。"
    }

    AppScaffold(
        modifier = Modifier.fillMaxSize(),
        topBar = {
            AppTopAppBar(
                title = { Text("登录知乎") },
                navigationIcon = {
                    AppIconButton(onClick = onNavigateBack) {
                        Icon(AppIcons.ArrowBack, contentDescription = "返回")
                    }
                },
                actions = {
                    AppTextButton(
                        onClick = onContinueAsGuest,
                        modifier = Modifier.testTag("login_guest"),
                    ) {
                        Text("先逛逛")
                    }
                },
            )
        },
    ) { innerPadding ->
        if (noticeStep < LOGIN_NOTICE_COUNT) {
            val notice = loginNotices[noticeStep]
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
            ) {
                LoginNoticeScreen(
                    stepTag = "login_notice_step_${noticeStep + 1}",
                    message = notice.message,
                    secondaryButtonText = notice.secondaryButtonText,
                    onSecondaryAction = {
                        when (noticeStep) {
                            0 -> openExternalUrl("https://www.zhihu.com/app/")
                            1 -> openExternalUrl("https://www.zhihu.com/term/zhihu-terms")
                        }
                    },
                    onConfirm = { noticeStep++ },
                )
            }
        } else {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .imePadding()
                    .padding(horizontal = 24.dp, vertical = 16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                Text(
                    text = "登录后同步关注、收藏、通知和阅读记录。",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )

                // 登录方式互斥单选：用分段控件保持 40dp 单行，避免三个按钮被 weight 压窄后中文换行撑高。
                AppSegmentedChoice(
                    options = supportedLoginMethods.map { it to it.label },
                    selected = selectedMethod,
                    onSelect = { selectedMethod = it },
                    tagFor = { it.tag },
                )

                methodHint?.let { hint ->
                    Text(
                        text = hint,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                ) {
                    when (selectedMethod) {
                        LoginMethod.Phone -> PhoneLoginPane(onLoginSuccess)
                        LoginMethod.Qr -> QrLoginPane(onLoginSuccess)
                        LoginMethod.Web -> WebLoginPane(onLoginSuccess)
                    }
                }
            }
        }
    }

    loggedInUsername?.let { username ->
        AppAlertDialog(
            onDismissRequest = onLoginComplete,
            title = { Text("登录成功") },
            text = { Text("欢迎回来，$username") },
            confirmButton = {
                AppTextButton(onClick = onLoginComplete) {
                    Text("确定")
                }
            },
        )
    }
}

@Composable
private fun LoginNoticeScreen(
    stepTag: String,
    message: String,
    secondaryButtonText: String,
    onConfirm: () -> Unit,
    onSecondaryAction: () -> Unit,
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .testTag(stepTag),
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(24.dp),
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = message,
                    style = MaterialTheme.typography.bodyLarge,
                    textAlign = TextAlign.Center,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 24.dp),
                )
            }
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                AppOutlinedButton(
                    onClick = onSecondaryAction,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("login_notice_secondary_action"),
                ) {
                    Text(secondaryButtonText)
                }
                AppButton(
                    onClick = onConfirm,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("login_notice_confirm"),
                ) {
                    Text("确认")
                }
            }
        }
    }
}

private data class LoginNotice(
    val message: String,
    val secondaryButtonText: String,
)

private const val LOGIN_NOTICE_COUNT = 2

private val loginNotices = listOf(
    LoginNotice(
        message = "我清楚，本应用由开源社区开发和维护，不由知乎官方开发并运营，也不受到知乎官方的承认或支持，使用本应用的一切后果由我本人承担。我可以在 https://www.zhihu.com/app/ 下载官方应用。",
        secondaryButtonText = "下载官方 App",
    ),
    LoginNotice(
        message = "在使用本应用的过程中，我承诺遵守知乎使用协议 https://www.zhihu.com/term/zhihu-terms 。我保证在使用过程中不侵犯知乎及其他作者的著作权，使用本应用产生的一切输出仅用于个人浏览和备份，不会进行传播等其他影响作者著作权的行为。",
        secondaryButtonText = "查看协议",
    ),
)
