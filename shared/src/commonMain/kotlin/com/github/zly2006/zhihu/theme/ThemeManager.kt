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

data class ThemeSnapshot(
    // X 配色是应用身份色，动态取色是用户主动开启的选项。
    val useDynamicColor: Boolean = false,
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    // 触觉独立于动效：reduce-motion 不联动触觉（haptics-research §九.5）。
    val hapticEnabled: Boolean = true,
)

object ThemeManager {
    private val useDynamicColor = mutableStateOf(false)
    private val themeMode = mutableStateOf(ThemeMode.SYSTEM)
    private val hapticEnabled = mutableStateOf(true)

    /** 是否已经有调用方显式加载过主题偏好；见 [loadOnce]。 */
    private var loaded = false

    @Composable
    fun getUseDynamicColor(): Boolean = useDynamicColor.value

    @Composable
    fun getThemeMode(): ThemeMode = themeMode.value

    @Composable
    fun getHapticEnabled(): Boolean = hapticEnabled.value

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
        loaded = true
    }

    /**
     * 各平台入口不一定都会显式加载主题（桌面和 macOS 此前就漏了，
     * 用户改完主题重启后一直用默认值）。主题第一次组合时兜底读取一次持久化设置；
     * 已经显式 [load] 过的平台不会被覆盖，测试里预置的快照也不会被磁盘内容顶掉。
     */
    fun loadOnce(settings: SettingsStore) {
        if (loaded) return
        load(readThemeSnapshot(settings))
    }

    fun snapshot(): ThemeSnapshot = ThemeSnapshot(
        useDynamicColor = useDynamicColor.value,
        themeMode = themeMode.value,
        hapticEnabled = hapticEnabled.value,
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
    return ThemeSnapshot(
        useDynamicColor = settings.getBoolean("useDynamicColor", false),
        themeMode = themeMode,
        hapticEnabled = settings.getBoolean("hapticFeedbackEnabled", true),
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
