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

package com.github.zly2006.zhihu.theme

import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateOf
import com.github.zly2006.zhihu.platform.SettingsStore
import com.github.zly2006.zhihu.theme.ThemeMode

const val DARK_SURFACE_STYLE_PREFERENCE_KEY = "darkSurfaceStyle"

/**
 * 暗色模式表面基底档位：默认「这也」炭灰基底（E14 种子色板暗色层），或纯黑 OLED 档。
 */
enum class DarkSurfaceStyle(
    val label: String,
) {
    CHARCOAL("炭灰"),
    OLED_BLACK("纯黑 OLED"),
}

data class ThemeSnapshot(
    // X 配色是应用身份色，动态取色是用户主动开启的选项。
    val useDynamicColor: Boolean = false,
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    // 触觉独立于动效：reduce-motion 不联动触觉（haptics-research §九.5）。
    val hapticEnabled: Boolean = true,
    val darkSurfaceStyle: DarkSurfaceStyle = DarkSurfaceStyle.CHARCOAL,
)

object ThemeManager {
    private val useDynamicColor = mutableStateOf(false)
    private val themeMode = mutableStateOf(ThemeMode.SYSTEM)
    private val hapticEnabled = mutableStateOf(true)
    private val darkSurfaceStyle = mutableStateOf(DarkSurfaceStyle.CHARCOAL)

    /** 是否已经有调用方显式加载过主题偏好；见 [loadOnce]。 */
    private var loaded = false

    @Composable
    fun getUseDynamicColor(): Boolean = useDynamicColor.value

    @Composable
    fun getThemeMode(): ThemeMode = themeMode.value

    @Composable
    fun getHapticEnabled(): Boolean = hapticEnabled.value

    @Composable
    fun getDarkSurfaceStyle(): DarkSurfaceStyle = darkSurfaceStyle.value

    var isDarkTheme: Boolean = false
        private set

    @Composable
    fun isDarkTheme(): Boolean {
        val isDark = resolveDarkTheme(themeMode.value, currentSystemInDarkTheme())
        isDarkTheme = isDark
        return isDark
    }

    fun load(snapshot: ThemeSnapshot) {
        useDynamicColor.value = snapshot.useDynamicColor
        themeMode.value = snapshot.themeMode
        hapticEnabled.value = snapshot.hapticEnabled
        darkSurfaceStyle.value = snapshot.darkSurfaceStyle
        loaded = true
    }

    /**
     * 各平台入口不一定都会显式加载主题（桌面此前就漏了，
     * 用户改完主题重启后一直用默认值）。主题第一次组合时兜底读取一次持久化设置；
     * 已经显式 [load] 过的平台不会被覆盖，测试里预置的快照也不会被磁盘内容顶掉。
     */
    fun loadOnce(settings: SettingsStore) {
        purgeRemovedPreferences(settings)
        if (loaded) return
        load(readThemeSnapshot(settings))
    }

    fun snapshot(): ThemeSnapshot = ThemeSnapshot(
        useDynamicColor = useDynamicColor.value,
        themeMode = themeMode.value,
        hapticEnabled = hapticEnabled.value,
        darkSurfaceStyle = darkSurfaceStyle.value,
    )

    fun setUseDynamicColor(useDynamic: Boolean) {
        useDynamicColor.value = useDynamic
    }

    fun setThemeMode(mode: ThemeMode) {
        themeMode.value = mode
    }

    fun setHapticEnabled(enabled: Boolean) {
        hapticEnabled.value = enabled
    }

    fun setDarkSurfaceStyle(style: DarkSurfaceStyle) {
        darkSurfaceStyle.value = style
    }
}

/** 1.2.3 下线功能遗留的偏好键，启动时一次性清除（含旧 GitHub Token 与 AIGC 上传配置）。 */
private val REMOVED_PREFERENCE_KEYS = listOf(
    "githubToken",
    "enableAigcMarking",
    "aigcVoteClientId",
    "aigcVoteServerUrl",
    "checkNightlyUpdates",
    "use_custom_nav_host",
    "enable_predictive_back",
    "allowCrashReport",
    "crashReportInstallId",
    "macosQuitOnWindowClose",
)

internal fun purgeRemovedPreferences(settings: SettingsStore) {
    REMOVED_PREFERENCE_KEYS.forEach(settings::remove)
}

/**
 * 从持久化设置读取主题偏好。
 *
 * 历史版本的 customThemeColor / backgroundColorLight / backgroundColorDark
 * 已随外观收敛删除：这些键不再被读取，旧值留在偏好里是惰性垃圾，不做迁移。
 */
fun readThemeSnapshot(settings: SettingsStore): ThemeSnapshot {
    val themeMode = try {
        ThemeMode.valueOf(settings.getString("themeMode", ThemeMode.SYSTEM.name))
    } catch (_: IllegalArgumentException) {
        ThemeMode.SYSTEM
    }
    val darkSurfaceStyle = try {
        DarkSurfaceStyle.valueOf(settings.getString(DARK_SURFACE_STYLE_PREFERENCE_KEY, DarkSurfaceStyle.CHARCOAL.name))
    } catch (_: IllegalArgumentException) {
        DarkSurfaceStyle.CHARCOAL
    }
    return ThemeSnapshot(
        useDynamicColor = settings.getBoolean("useDynamicColor", false),
        themeMode = themeMode,
        hapticEnabled = settings.getBoolean("hapticFeedbackEnabled", true),
        darkSurfaceStyle = darkSurfaceStyle,
    )
}

fun resolveDarkTheme(
    themeMode: ThemeMode,
    systemDarkTheme: Boolean,
): Boolean = when (themeMode) {
    ThemeMode.LIGHT -> false
    ThemeMode.DARK -> true
    ThemeMode.SYSTEM -> systemDarkTheme
}
