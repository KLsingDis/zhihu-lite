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

package com.github.zly2006.zhihu.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import com.github.zly2006.zhihu.account.rememberZhihuAccountStore
import com.github.zly2006.zhihu.navigation.Account
import com.github.zly2006.zhihu.navigation.Collections
import com.github.zly2006.zhihu.navigation.LocalNavigator
import com.github.zly2006.zhihu.navigation.Person
import com.github.zly2006.zhihu.navigation.requestLoginNavigation
import com.github.zly2006.zhihu.platform.rememberPlainTextClipboard
import com.github.zly2006.zhihu.platform.rememberSettingsStore
import com.github.zly2006.zhihu.platform.rememberSystemUrlOpener
import com.github.zly2006.zhihu.platform.rememberUserMessageSink
import com.github.zly2006.zhihu.reading.isReadingPlayerSupported
import com.github.zly2006.zhihu.theme.AppTokens
import com.github.zly2006.zhihu.ui.components.AppAlertDialog
import com.github.zly2006.zhihu.ui.components.AppFilledTonalIconButton
import com.github.zly2006.zhihu.ui.components.AppIconButtonDefaults
import com.github.zly2006.zhihu.ui.components.AppScaffold
import com.github.zly2006.zhihu.ui.components.AppTextButton
import com.github.zly2006.zhihu.ui.components.SettingGroupDividerStyle
import com.github.zly2006.zhihu.ui.components.SettingIconPresentation
import com.github.zly2006.zhihu.ui.components.SettingItem
import com.github.zly2006.zhihu.ui.components.SettingItemGroup
import com.github.zly2006.zhihu.ui.components.SettingRowKind
import com.github.zly2006.zhihu.ui.components.secondaryClickAsLongPress
import com.github.zly2006.zhihu.ui.icons.AppIcons
import com.github.zly2006.zhihu.ui.icons.ArrowOutward
import com.github.zly2006.zhihu.ui.icons.Bookmark
import com.github.zly2006.zhihu.ui.icons.Code
import com.github.zly2006.zhihu.ui.icons.FilterAlt
import com.github.zly2006.zhihu.ui.icons.Groups
import com.github.zly2006.zhihu.ui.icons.KeyboardArrowRight
import com.github.zly2006.zhihu.ui.icons.Logout
import com.github.zly2006.zhihu.ui.icons.Palette
import com.github.zly2006.zhihu.ui.icons.Person
import com.github.zly2006.zhihu.ui.icons.QrCodeScanner
import com.github.zly2006.zhihu.ui.icons.Search
import com.github.zly2006.zhihu.ui.icons.Settings
import com.github.zly2006.zhihu.ui.icons.SwitchAccount
import com.github.zly2006.zhihu.ui.icons.VolumeUp
import com.github.zly2006.zhihu.ui.subscreens.SystemUpdateState
import com.github.zly2006.zhihu.ui.subscreens.rememberSystemUpdateState
import com.github.zly2006.zhihu.util.Log
import kotlinx.coroutines.CancellationException
import org.jetbrains.compose.resources.painterResource
import zhihu.shared.generated.resources.Res
import zhihu.shared.generated.resources.ic_launcher_foreground
import zhihu.shared.generated.resources.ic_license_24dp

const val ACCOUNT_SETTINGS_SCROLL_TAG = "accountSettings.scroll"
const val ACCOUNT_SETTINGS_LOGIN_ITEM_TAG = "accountSettings.loginItem"
const val ACCOUNT_SETTINGS_PROFILE_HEADER_TAG = "accountSettings.profileHeader"
const val ACCOUNT_SETTINGS_PROFILE_NAME_TAG = "accountSettings.profileName"
const val ACCOUNT_SETTINGS_SCAN_TAG = "accountSettings.scan"
const val ACCOUNT_SETTINGS_SHORTCUT_SUBSCRIPTIONS_TAG = "accountSettings.shortcutSubscriptions"
const val ACCOUNT_SETTINGS_APPEARANCE_TAG = "accountSettings.appearance"
const val ACCOUNT_SETTINGS_READING_TAG = "accountSettings.reading"
const val ACCOUNT_SETTINGS_RECOMMEND_TAG = "accountSettings.recommend"
const val ACCOUNT_SETTINGS_SEARCH_TAG = "accountSettings.search"
const val ACCOUNT_SETTINGS_SYSTEM_TAG = "accountSettings.system"
const val ACCOUNT_SETTINGS_DEVELOPER_TAG = "accountSettings.developer"
const val ACCOUNT_SETTINGS_LICENSES_TAG = "accountSettings.licenses"
const val ACCOUNT_SETTINGS_IDENTITY_MANAGEMENT_TAG = "accountSettings.identityManagement"

/**
 * 账号与设置入口页。
 *
 * 已登录时顶部展示头像、昵称、重新登录和退出登录，下方保留收藏夹与关注订阅的快捷入口；
 * 未登录时只展示登录入口。下方设置区是外观、推荐过滤、系统更新、开发者选项和开源许可的统一入口，其中开发者选项通过连续点击版本号开启。
 *
 * 页面作为底部栏「账号」tab 展示，[innerPadding] 由主壳传入用于避让系统栏。
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AccountSettingScreen(
    innerPadding: PaddingValues,
    refreshAccountProfileOnEnter: Boolean = true,
    isActive: Boolean = true,
) {
    val navigator = LocalNavigator.current
    val accountStore = rememberZhihuAccountStore()
    val accountState = rememberAccountSettingsAccountState()
    val requestLogin = ::requestLoginNavigation
    val settings = rememberSettingsStore()
    val copyPlainText = rememberPlainTextClipboard()
    val openSystemUrl = rememberSystemUrlOpener()
    val userMessages = rememberUserMessageSink()
    val systemUpdateState = rememberSystemUpdateState()
    val versionInfo = rememberAppVersionInfo()
    val readingPlayerSupported = isReadingPlayerSupported
    val launchQrScanner = rememberAccountQrScanAction()

    var isDeveloper by remember { mutableStateOf(settings.getBoolean("developer", false)) }
    var clickTimes by remember { mutableIntStateOf(0) }
    var showLogoutDialog by remember { mutableStateOf(false) }
    val scrollState = rememberScrollState()
    LaunchedEffect(isDeveloper) {
        settings.putBoolean("developer", isDeveloper)
    }
    val liveData by accountState
    val data = liveData

    AppScaffold(
        modifier = Modifier.fillMaxSize(),
        contentWindowInsets = WindowInsets(0),
        containerColor = MaterialTheme.colorScheme.surfaceContainer,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .testTag(ACCOUNT_SETTINGS_SCROLL_TAG)
                .verticalScroll(scrollState)
                .padding(innerPadding),
        ) {
            LaunchedEffect(data.login, refreshAccountProfileOnEnter) {
                if (refreshAccountProfileOnEnter && data.login) {
                    try {
                        accountStore.client.refreshAndSaveProfile()
                    } catch (e: CancellationException) {
                        throw e
                    } catch (e: Exception) {
                        Log.e("AccountSettingScreen", "Failed to refresh account profile", e)
                        userMessages.showShortMessage("获取用户信息失败")
                    }
                }
            }

            if (data.login) {
                val profileCardModifier = Modifier.padding(16.dp, 0.dp, 16.dp, 16.dp)
                Row(
                    profileCardModifier
                        .testTag(ACCOUNT_SETTINGS_PROFILE_HEADER_TAG)
                        .clickable {
                            navigator.onNavigate(
                                Person(
                                    id = data.id,
                                    urlToken = data.urlToken ?: "",
                                    name = data.username,
                                ),
                            )
                        },
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    AsyncImage(
                        model = data.avatarUrl,
                        contentDescription = "头像",
                        modifier = Modifier
                            .size(64.dp)
                            .background(MaterialTheme.colorScheme.primaryContainer, CircleShape)
                            .clip(CircleShape),
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = data.username,
                        style = MaterialTheme.typography.headlineSmall,
                        modifier = Modifier.testTag(ACCOUNT_SETTINGS_PROFILE_NAME_TAG),
                    )
                    Spacer(Modifier.weight(1f))
                    if (launchQrScanner != null) {
                        AppFilledTonalIconButton(
                            onClick = launchQrScanner,
                            modifier = Modifier.size(40.dp).testTag(ACCOUNT_SETTINGS_SCAN_TAG),
                        ) {
                            Icon(AppIcons.QrCodeScanner, contentDescription = "扫码登录")
                        }
                        Spacer(Modifier.width(8.dp))
                    }
                    AppFilledTonalIconButton(
                        onClick = {
                            showLogoutDialog = true
                        },
                        modifier = Modifier.size(40.dp),
                        colors = AppIconButtonDefaults.iconButtonColors().copy(
                            containerColor = MaterialTheme.colorScheme.errorContainer,
                            contentColor = MaterialTheme.colorScheme.onErrorContainer,
                        ),
                    ) {
                        Icon(
                            AppIcons.Logout,
                            contentDescription = "退出登录",
                            modifier = Modifier.size(24.dp),
                        )
                    }
                }
            } else {
                // 未登录时不复用单行设置项：图标列会把仅有标题的行撑到 60dp，单独一行显得又高又空。
                // 改成头像占位 + 登录入口卡片，和已登录时的头像信息区保持同一视觉层级。
                Surface(
                    onClick = { requestLogin() },
                    modifier = Modifier
                        .padding(16.dp, 8.dp, 16.dp, 16.dp)
                        .fillMaxWidth()
                        .testTag(ACCOUNT_SETTINGS_LOGIN_ITEM_TAG),
                    shape = AppTokens.shapes.large,
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                ) {
                    Row(
                        modifier = Modifier.padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Box(
                            modifier = Modifier
                                .size(64.dp)
                                .background(MaterialTheme.colorScheme.primaryContainer, CircleShape),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                AppIcons.Person,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.size(36.dp),
                            )
                        }
                        Spacer(Modifier.width(16.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "登录知乎",
                                style = MaterialTheme.typography.titleMedium,
                            )
                            Text(
                                text = "登录后可同步收藏、关注和推荐",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Spacer(Modifier.width(12.dp))
                        Icon(
                            AppIcons.KeyboardArrowRight,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }

            if (data.login) {
                Spacer(Modifier.height(16.dp))
                SettingItemGroup(dividerStyle = SettingGroupDividerStyle.IconAligned) {
                    SettingItem(
                        title = { Text("查看收藏夹") },
                        icon = { Icon(AppIcons.Bookmark, null) },
                        rowKind = SettingRowKind.Navigation,
                        onClick = {
                            data.urlToken?.let { navigator.onNavigate(Collections(it)) }
                        },
                    )
                    SettingItem(
                        title = { Text("查看关注订阅") },
                        description = { Text("话题、问题、专栏和收藏夹") },
                        icon = { Icon(AppIcons.Groups, null) },
                        rowKind = SettingRowKind.Navigation,
                        modifier = Modifier.testTag(ACCOUNT_SETTINGS_SHORTCUT_SUBSCRIPTIONS_TAG),
                        onClick = {
                            navigator.onNavigate(
                                Person(
                                    id = data.id,
                                    urlToken = data.urlToken ?: "",
                                    name = data.username,
                                    jumpTo = "关注订阅",
                                ),
                            )
                        },
                    )
                }
            }

            Column(Modifier.padding(horizontal = 16.dp)) {
                Surface(
                    modifier = Modifier
                        .height(42.dp)
                        .testTag(ACCOUNT_SETTINGS_SEARCH_TAG),
                    shape = RoundedCornerShape(
                        24.dp,
                    ),
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    onClick = {
                        navigator.onNavigate(Account.SettingsSearch)
                    },
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            AppIcons.Search,
                            contentDescription = "搜索",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Text(
                            text = "搜索设置项",
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            style = MaterialTheme.typography.bodyLarge,
                        )
                    }
                }

                Spacer(Modifier.height(16.dp))
            }

            SettingItemGroup(dividerStyle = SettingGroupDividerStyle.IconAligned) {
                if (data.login) {
                    SettingItem(
                        title = { Text("身份管理") },
                        description = { Text("创建马甲号或切换当前账号") },
                        icon = { Icon(AppIcons.SwitchAccount, null) },
                        rowKind = SettingRowKind.Navigation,
                        modifier = Modifier.testTag(ACCOUNT_SETTINGS_IDENTITY_MANAGEMENT_TAG),
                        onClick = { navigator.onNavigate(Account.IdentityManagement) },
                    )
                }

                SettingItem(
                    title = { Text("外观与阅读体验") },
                    description = { Text("主题颜色、字体大小等") },
                    icon = { Icon(AppIcons.Palette, null) },
                    rowKind = SettingRowKind.Navigation,
                    modifier = Modifier.testTag(ACCOUNT_SETTINGS_APPEARANCE_TAG),
                    onClick = { navigator.onNavigate(Account.AppearanceSettings()) },
                )

                if (readingPlayerSupported) {
                    SettingItem(
                        title = { Text("朗读与播放") },
                        description = { Text("朗读内容、播放队列与条目过渡") },
                        icon = { Icon(AppIcons.VolumeUp, null) },
                        rowKind = SettingRowKind.Navigation,
                        modifier = Modifier.testTag(ACCOUNT_SETTINGS_READING_TAG),
                        onClick = { navigator.onNavigate(Account.ReadingSettings) },
                    )
                }

                SettingItem(
                    title = { Text("推荐系统与内容过滤") },
                    description = { Text("推荐、智能过滤、关键词屏蔽等") },
                    icon = { Icon(AppIcons.FilterAlt, null) },
                    rowKind = SettingRowKind.Navigation,
                    modifier = Modifier.testTag(ACCOUNT_SETTINGS_RECOMMEND_TAG),
                    onClick = { navigator.onNavigate(Account.RecommendSettings()) },
                )

                SettingItem(
                    title = { Text("系统与更新") },
                    description = { Text("GitHub、更新设置等") },
                    icon = { Icon(AppIcons.Settings, null) },
                    rowKind = SettingRowKind.Navigation,
                    modifier = Modifier.testTag(ACCOUNT_SETTINGS_SYSTEM_TAG),
                    onClick = { navigator.onNavigate(Account.SystemAndUpdateSettings()) },
                )

                AnimatedVisibility(
                    visible = isDeveloper,
                    enter = fadeIn(AppTokens.effectsSpec()) + expandVertically(AppTokens.spatialSpec()),
                    exit = fadeOut(AppTokens.effectsSpec()) + shrinkVertically(AppTokens.spatialSpec()),
                ) {
                    SettingItem(
                        title = { Text("开发者选项") },
                        icon = { Icon(AppIcons.Code, null) },
                        rowKind = SettingRowKind.Navigation,
                        modifier = Modifier.testTag(ACCOUNT_SETTINGS_DEVELOPER_TAG),
                        onClick = { navigator.onNavigate(Account.DeveloperSettings) },
                    )
                }
            }

            val updateState by systemUpdateState.collectAsState()
            LaunchedEffect(updateState) {
                if (updateState is SystemUpdateState.UpdateAvailable) {
                    val state = updateState as SystemUpdateState.UpdateAvailable
                    val versionType = if (state.isNightly) "Nightly版本" else "正式版本"
                    userMessages.showShortMessage("发现新$versionType ${state.version}")
                }
                if (updateState is SystemUpdateState.Error) {
                    userMessages.showLongMessage("检查更新失败: ${(updateState as SystemUpdateState.Error).message}")
                }
            }

            SettingItemGroup(
                title = "关于",
                dividerStyle = SettingGroupDividerStyle.IconAligned,
                footer = { Text("本软件仅供学习交流使用，应用内内容由知乎网站提供，著作权归其对应作者所有。") },
            ) {
                SettingItem(
                    title = { Text("这也") },
                    description = { Text("版本号：$versionInfo") },
                    iconPresentation = SettingIconPresentation.Avatar,
                    icon = {
                        Image(
                            painterResource(Res.drawable.ic_launcher_foreground),
                            contentDescription = null,
                            modifier = Modifier
                                .clip(CircleShape)
                                .size(32.dp),
                        )
                    },
                    modifier = Modifier
                        .combinedClickable(
                            enabled = true,
                            onClick = {
                                clickTimes++
                                if (clickTimes == 5) {
                                    clickTimes = 0
                                    isDeveloper = true
                                    userMessages.showShortMessage("开发者选项已解锁")
                                }
                            },
                            onLongClick = {
                                copyPlainText("version", versionInfo)
                                userMessages.showShortMessage("已复制版本号")
                            },
                        ).secondaryClickAsLongPress {
                            copyPlainText("version", versionInfo)
                            userMessages.showShortMessage("已复制版本号")
                        },
                )
                SettingItem(
                    title = { Text("项目协议") },
                    description = { Text("AGPL-3.0-only") },
                    icon = { Icon(painterResource(Res.drawable.ic_license_24dp), null) },
                    onClick = {
                        openSystemUrl("https://www.gnu.org/licenses/agpl-3.0.html")
                    },
                    endAction = {
                        Icon(
                            AppIcons.ArrowOutward,
                            null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    },
                )
                SettingItem(
                    title = { Text("开源许可") },
                    description = { Text("查看第三方组件许可证") },
                    icon = { Icon(painterResource(Res.drawable.ic_license_24dp), null) },
                    rowKind = SettingRowKind.Navigation,
                    modifier = Modifier.testTag(ACCOUNT_SETTINGS_LICENSES_TAG),
                    onClick = { navigator.onNavigate(Account.OpenSourceLicenses) },
                )
            }
        }
    }

    if (showLogoutDialog) {
        AppAlertDialog(
            onDismissRequest = { showLogoutDialog = false },
            title = { Text("退出登录") },
            text = {
                Text(
                    if (accountStore.accounts.size > 1) {
                        "确定退出并移除当前登录账号吗？退出后会自动切换到另一个已保存账号。"
                    } else {
                        "确定要退出登录吗？"
                    },
                )
            },
            confirmButton = {
                AppTextButton(
                    onClick = {
                        accountStore.clear()
                        showLogoutDialog = false
                    },
                ) {
                    Text("退出")
                }
            },
            dismissButton = {
                AppTextButton(onClick = { showLogoutDialog = false }) {
                    Text("取消")
                }
            },
        )
    }
}
