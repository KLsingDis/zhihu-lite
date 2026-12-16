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

package com.github.zly2006.zhihu.ui.subscreens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.text.LinkAnnotation
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.withLink
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import com.github.zly2006.zhihu.navigation.LocalNavigator
import com.github.zly2006.zhihu.platform.platformName
import com.github.zly2006.zhihu.platform.rememberExternalUrlOpener
import com.github.zly2006.zhihu.platform.rememberSettingsStore
import com.github.zly2006.zhihu.theme.AppTheme
import com.github.zly2006.zhihu.theme.AppTokens
import com.github.zly2006.zhihu.ui.components.AppButton
import com.github.zly2006.zhihu.ui.components.AppDropdownChevron
import com.github.zly2006.zhihu.ui.components.AppDropdownMenuItem
import com.github.zly2006.zhihu.ui.components.AppExposedDropdownMenuBox
import com.github.zly2006.zhihu.ui.components.AppIconButton
import com.github.zly2006.zhihu.ui.components.AppIconButtonDefaults
import com.github.zly2006.zhihu.ui.components.AppLargeTopAppBar
import com.github.zly2006.zhihu.ui.components.AppLinearProgressIndicator
import com.github.zly2006.zhihu.ui.components.AppOutlinedButton
import com.github.zly2006.zhihu.ui.components.AppOutlinedTextField
import com.github.zly2006.zhihu.ui.components.AppScaffold
import com.github.zly2006.zhihu.ui.components.AppTextButton
import com.github.zly2006.zhihu.ui.components.AppTopBarDefaults
import com.github.zly2006.zhihu.ui.components.SettingItem
import com.github.zly2006.zhihu.ui.components.SettingItemGroup
import com.github.zly2006.zhihu.ui.components.SettingItemWithSwitch
import com.github.zly2006.zhihu.ui.icons.AppIcons
import com.github.zly2006.zhihu.ui.icons.ArrowBack
import com.github.zly2006.zhihu.ui.icons.ArrowOutward
import com.github.zly2006.zhihu.ui.primitives.Icon
import com.github.zly2006.zhihu.ui.primitives.Surface
import com.github.zly2006.zhihu.ui.primitives.Text
import com.github.zly2006.zhihu.util.ContinuousUsageReminderPolicy
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

internal const val CONTINUOUS_USAGE_REMINDER_INTERVAL_MINUTES_KEY = "continuousUsageReminderIntervalMinutes"
internal const val MACOS_QUIT_ON_WINDOW_CLOSE_PREFERENCE_KEY = "macosQuitOnWindowClose"

/**
 * 系统、更新与提醒设置页。
 *
 * 页面展示更新横幅、下载进度/安装/跳过版本操作和防沉迷提醒；更新相关状态与动作由细粒度平台能力提供，
 * 防沉迷间隔写入 [CONTINUOUS_USAGE_REMINDER_INTERVAL_MINUTES_KEY]，改动时要同时考虑 Android 更新管理器和 Desktop 运行时。
 */
@Composable
fun SystemAndUpdateSettingsScreen(
    setting: String? = null,
) {
    val settings = rememberSettingsStore()
    val updateStateFlow = rememberSystemUpdateState()
    val checkForUpdate = rememberSystemUpdateChecker()
    val skipUpdateVersion = rememberSystemUpdateVersionSkipper()
    val downloadUpdate = rememberSystemUpdateDownloader()
    val installDownloadedUpdate = rememberDownloadedSystemUpdateInstaller()
    val openExternalUrl = rememberExternalUrlOpener()
    val navigator = LocalNavigator.current
    val highlightedSetting = setting.orEmpty()

    val scrollBehavior = AppTopBarDefaults.exitUntilCollapsedScrollBehavior()

    AppScaffold(
        modifier = Modifier.fillMaxSize().nestedScroll(scrollBehavior.nestedScrollConnection),
        containerColor = AppTheme.colors.surfaceContainer,
        topBar = {
            AppLargeTopAppBar(
                title = { Text("系统与更新") },
                navigationIcon = {
                    AppIconButton(
                        onClick = navigator.onNavigateBack,
                        colors = AppIconButtonDefaults.iconButtonColors(
                            containerColor = AppTheme.colors.surfaceVariant,
                            contentColor = AppTheme.colors.onSurfaceVariant,
                        ),
                    ) {
                        Icon(AppIcons.ArrowBack, contentDescription = "返回")
                    }
                },
                scrollBehavior = scrollBehavior,
                colors = AppTopBarDefaults.topAppBarColors().copy(
                    containerColor = AppTheme.colors.surfaceContainer,
                    scrolledContainerColor = AppTheme.colors.surfaceContainerHigh,
                ),
            )
        },
    ) { innerPadding ->
        val scrollState = rememberScrollState()
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(scrollState)
                .padding(innerPadding)
                .padding(vertical = 16.dp),
        ) {
            val updateState by updateStateFlow.collectAsState()
            val coroutineScope = rememberCoroutineScope()
            val showUpdateBanner = updateState is SystemUpdateState.UpdateAvailable ||
                updateState is SystemUpdateState.Downloading ||
                updateState is SystemUpdateState.Downloaded

            var availableUpdate: SystemUpdateState.UpdateAvailable? by remember { mutableStateOf(null) }
            LaunchedEffect(updateState) {
                val state = updateState
                if (state is SystemUpdateState.UpdateAvailable) {
                    availableUpdate = state
                }
            }

            AnimatedVisibility(
                visible = showUpdateBanner,
                enter = fadeIn(AppTokens.effectsSpec()) + expandVertically(AppTokens.spatialSpec()),
                exit = fadeOut(AppTokens.effectsSpec()) + shrinkVertically(AppTokens.spatialSpec()),
            ) {
                Surface(
                    color = AppTheme.colors.surfaceBright,
                    shape = AppTheme.shapes.large,
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp).padding(bottom = 16.dp),
                ) {
                    Column(modifier = Modifier.padding(16.dp, 12.dp)) {
                        val version = availableUpdate?.version.orEmpty()
                        Text(
                            text = if (version.isNotEmpty()) "发现新版本 $version" else "发现新版本",
                            style = AppTheme.type.titleLarge,
                        )

                        val releaseNotes = availableUpdate?.releaseNotes
                        if (releaseNotes != null) {
                            Spacer(modifier = Modifier.height(16.dp))
                            Surface(
                                color = AppTheme.colors.surfaceContainer,
                                shape = AppTheme.shapes.small,
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Column(modifier = Modifier.padding(12.dp, 8.dp)) {
                                    Text(
                                        "更新内容",
                                        style = AppTheme.type.titleMedium,
                                        color = AppTheme.colors.onSurface,
                                        modifier = Modifier.padding(bottom = 8.dp),
                                    )
                                    SelectionContainer {
                                        Text(
                                            buildAnnotatedString {
                                                val prRegex = Regex("https://github.com/KLsingDis/zhihu-lite/pull/(\\d+)")
                                                var lastIndex = 0
                                                prRegex.findAll(releaseNotes).forEach { matchResult ->
                                                    append(releaseNotes.substring(lastIndex, matchResult.range.first))
                                                    val prNumber = matchResult.groupValues[1]
                                                    withLink(LinkAnnotation.Url("https://github.com/KLsingDis/zhihu-lite/pull/$prNumber")) {
                                                        withStyle(
                                                            AppTheme.type.bodyMedium
                                                                .copy(color = AppTheme.colors.primary)
                                                                .toSpanStyle(),
                                                        ) {
                                                            append("#$prNumber")
                                                        }
                                                    }
                                                    lastIndex = matchResult.range.last + 1
                                                }
                                                append(releaseNotes.substring(lastIndex))
                                            },
                                            style = AppTheme.type.bodyMedium,
                                            color = AppTheme.colors.onSurfaceVariant,
                                        )
                                    }
                                    Spacer(modifier = Modifier.height(12.dp))
                                    AppTextButton(
                                        onClick = { openExternalUrl("https://github.com/KLsingDis/zhihu-lite/releases") },
                                        modifier = Modifier.align(Alignment.End),
                                    ) {
                                        Text("查看完整更新日志")
                                        Icon(
                                            AppIcons.ArrowOutward,
                                            null,
                                            Modifier.size(20.dp),
                                        )
                                    }
                                }
                            }
                        }

                        val downloadError = availableUpdate?.downloadError
                        if (!downloadError.isNullOrBlank()) {
                            Spacer(modifier = Modifier.height(12.dp))
                            Text(
                                text = downloadError,
                                style = AppTheme.type.bodyMedium,
                                color = AppTheme.colors.error,
                            )
                        }

                        val downloadingState = updateState as? SystemUpdateState.Downloading
                        if (downloadingState != null) {
                            Spacer(modifier = Modifier.height(12.dp))
                            val progress = downloadingState.progress
                            AppLinearProgressIndicator(
                                modifier = Modifier.fillMaxWidth(),
                                progress = progress?.let { { it } },
                            )
                        }

                        Spacer(modifier = Modifier.height(16.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(16.dp),
                        ) {
                            AppOutlinedButton(
                                onClick = {
                                    val state = updateState
                                    if (state is SystemUpdateState.UpdateAvailable) {
                                        skipUpdateVersion.skip(state.version)
                                    }
                                },
                                modifier = Modifier.weight(1f),
                                enabled = updateState !is SystemUpdateState.Downloading &&
                                    updateState !is SystemUpdateState.Downloaded,
                            ) {
                                Text("跳过此版本")
                            }

                            AppButton(
                                onClick = {
                                    coroutineScope.launch {
                                        when (val state = updateState) {
                                            is SystemUpdateState.UpdateAvailable -> downloadUpdate.download(
                                                state.downloadUrl,
                                                state.sha256,
                                            )
                                            is SystemUpdateState.Downloaded -> installDownloadedUpdate.install()
                                            else -> {}
                                        }
                                    }
                                },
                                modifier = Modifier.weight(1f),
                                enabled = updateState !is SystemUpdateState.Downloading,
                            ) {
                                val progress = (updateState as? SystemUpdateState.Downloading)?.progress
                                Text(
                                    when (updateState) {
                                        is SystemUpdateState.UpdateAvailable -> if (availableUpdate?.downloadError != null) {
                                            "重新下载"
                                        } else {
                                            "下载更新"
                                        }
                                        is SystemUpdateState.Downloading -> if (progress != null) {
                                            "下载中 ${(progress * 100).roundToInt()}%"
                                        } else {
                                            "下载中..."
                                        }
                                        is SystemUpdateState.Downloaded -> if (isApkUpdateInstallSupported) {
                                            "安装更新"
                                        } else {
                                            "暂不支持安装 APK 更新"
                                        }
                                        else -> "下载更新"
                                    },
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = "将自动尝试加速镜像，失败后回退 GitHub 官方源。",
                            style = AppTheme.type.bodySmall,
                            color = AppTheme.colors.onSurfaceVariant,
                        )
                    }
                }
            }

            if (platformName == "macOS") {
                var quitOnWindowClose by remember {
                    mutableStateOf(settings.getBoolean(MACOS_QUIT_ON_WINDOW_CLOSE_PREFERENCE_KEY, false))
                }
                SettingItemGroup {
                    SettingItemWithSwitch(
                        title = { Text("关闭窗口时退出应用") },
                        description = { Text("关闭最后一个窗口时同时退出 macOS 应用；默认关闭") },
                        checked = quitOnWindowClose,
                        onCheckedChange = {
                            quitOnWindowClose = it
                            settings.putBoolean(MACOS_QUIT_ON_WINDOW_CLOSE_PREFERENCE_KEY, it)
                        },
                        settingKey = MACOS_QUIT_ON_WINDOW_CLOSE_PREFERENCE_KEY,
                        highlightedKey = highlightedSetting,
                    )
                }
            }

            AnimatedVisibility(
                visible = !showUpdateBanner,
                enter = fadeIn(AppTokens.effectsSpec()) + expandVertically(AppTokens.spatialSpec()),
                exit = fadeOut(AppTokens.effectsSpec()) + shrinkVertically(AppTokens.spatialSpec()),
            ) {
                Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp)) {
                    AppButton(
                        onClick = {
                            coroutineScope.launch {
                                when (updateState) {
                                    is SystemUpdateState.NoUpdate,
                                    is SystemUpdateState.Error,
                                    is SystemUpdateState.Latest,
                                    -> {
                                        checkForUpdate.check()
                                        if (updateStateFlow.value is SystemUpdateState.UpdateAvailable) {
                                            scrollState.animateScrollTo(0)
                                        }
                                    }
                                    else -> { /* NOOP */ }
                                }
                            }
                        },
                        modifier = Modifier.fillMaxWidth().padding(bottom = 16.dp),
                        enabled = updateState !is SystemUpdateState.Checking,
                    ) {
                        Text(
                            when (updateState) {
                                is SystemUpdateState.NoUpdate -> "检查更新"
                                is SystemUpdateState.Checking -> "检查中..."
                                is SystemUpdateState.Latest -> "已是最新版本 · 点击重新检查"
                                is SystemUpdateState.Error -> "检查更新失败，点击重试"
                                else -> "检查更新"
                            },
                        )
                    }
                    (updateState as? SystemUpdateState.Error)?.let { error ->
                        Text(
                            text = friendlyUpdateErrorMessage(error.message),
                            modifier = Modifier.padding(horizontal = 4.dp, vertical = 0.dp),
                            style = AppTheme.type.bodyMedium,
                            color = AppTheme.colors.error,
                        )
                    }
                }
            }

            if (platformName == "Android") {
                var reminderExpanded by remember { mutableStateOf(false) }
                var reminderIntervalMinutes by remember {
                    mutableIntStateOf(
                        ContinuousUsageReminderPolicy.normalizeIntervalMinutes(
                            settings.getInt(
                                CONTINUOUS_USAGE_REMINDER_INTERVAL_MINUTES_KEY,
                                0,
                            ),
                        ),
                    )
                }
                val reminderOptions = listOf(
                    0 to "关闭",
                    15 to "每 15 分钟",
                    30 to "每 30 分钟",
                    60 to "每 1 小时",
                )

                SettingItemGroup(
                    title = "防沉迷",
                ) {
                    SettingItem(
                        title = { Text("防沉迷提醒") },
                        description = { Text("连续浏览达到间隔时提醒休息；退出后 5 分钟内重开仍视为连续使用。") },
                        settingKey = CONTINUOUS_USAGE_REMINDER_INTERVAL_MINUTES_KEY,
                        highlightedKey = highlightedSetting,
                        endAction = {
                            AppExposedDropdownMenuBox(
                                expanded = reminderExpanded,
                                onExpandedChange = { reminderExpanded = it },
                            ) {
                                AppOutlinedTextField(
                                    value = reminderOptions
                                        .find { it.first == reminderIntervalMinutes }
                                        ?.second ?: "关闭",
                                    onValueChange = {},
                                    readOnly = true,
                                    trailingIcon = {
                                        AppDropdownChevron(expanded = reminderExpanded)
                                    },
                                    modifier = Modifier
                                        .menuAnchor()
                                        .width(160.dp),
                                )
                                AppExposedDropdownMenu(
                                    expanded = reminderExpanded,
                                    onDismissRequest = { reminderExpanded = false },
                                ) {
                                    reminderOptions.forEach { (minutes, label) ->
                                        AppDropdownMenuItem(
                                            text = { Text(label) },
                                            onClick = {
                                                reminderIntervalMinutes = minutes
                                                settings.putInt(CONTINUOUS_USAGE_REMINDER_INTERVAL_MINUTES_KEY, minutes)
                                                reminderExpanded = false
                                            },
                                        )
                                    }
                                }
                            }
                        },
                    )
                }
            }
        }
    }
}
