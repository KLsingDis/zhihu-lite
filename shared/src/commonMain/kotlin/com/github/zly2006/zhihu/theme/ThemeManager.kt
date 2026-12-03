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
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import com.github.zly2006.zhihu.platform.SettingsStore
import com.github.zly2006.zhihu.theme.ThemeMode

/** 旧版本遗留的默认种子色，仅用于一次性迁移判断。 */
internal const val LEGACY_DEFAULT_CUSTOM_COLOR: Int = 0xFF2196F3.toInt()

/** 旧版本遗留的默认暗色背景，仅用于一次性迁移判断。 */
internal const val LEGACY_DEFAULT_BACKGROUND_DARK: Int = 0xFF121212.toInt()

data class ThemeSnapshot(
    // X 配色是应用身份色，默认取 X 蓝派生；动态取色改成用户主动开启的选项。
    val useDynamicColor: Boolean = false,
    val customColor: Int = 0xFF1D9BF0.toInt(),
    val backgroundColorLight: Int = 0xFFFFFFFF.toInt(),
    val backgroundColorDark: Int = 0xFF15202B.toInt(),
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
)

object ThemeManager {
    private val useDynamicColor = mutableStateOf(false)
    private val customColorInt = mutableIntStateOf(0xFF1D9BF0.toInt())
    private val backgroundColorLight = mutableIntStateOf(0xFFFFFFFF.toInt())
    private val backgroundColorDark = mutableIntStateOf(0xFF15202B.toInt())
    private val themeMode = mutableStateOf(ThemeMode.SYSTEM)

    /** 是否已经有调用方显式加载过主题偏好；见 [loadOnce]。 */
    private var loaded = false

    @Composable
    fun getUseDynamicColor(): Boolean = useDynamicColor.value

    @Composable
    fun getCustomColor(): Color = Color(customColorInt.intValue)

    @Composable
    fun getBackgroundColor(): Color = if (isDarkTheme()) {
        Color(backgroundColorDark.intValue)
    } else {
        Color(backgroundColorLight.intValue)
    }

    @Composable
    fun getThemeMode(): ThemeMode = themeMode.value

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
        customColorInt.intValue = snapshot.customColor
        backgroundColorLight.intValue = snapshot.backgroundColorLight
        backgroundColorDark.intValue = snapshot.backgroundColorDark
        themeMode.value = snapshot.themeMode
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
        customColor = customColorInt.intValue,
        backgroundColorLight = backgroundColorLight.intValue,
        backgroundColorDark = backgroundColorDark.intValue,
        themeMode = themeMode.value,
    )

    fun setUseDynamicColor(useDynamic: Boolean) {
        useDynamicColor.value = useDynamic
    }

    fun setCustomColor(color: Color) {
        customColorInt.intValue = color.toArgb()
    }

    fun setBackgroundColor(color: Color, isDark: Boolean) {
        val colorInt = color.toArgb()
        if (isDark) {
            backgroundColorDark.intValue = colorInt
        } else {
            backgroundColorLight.intValue = colorInt
        }
    }

    fun setThemeMode(mode: ThemeMode) {
        themeMode.value = mode
    }
}

/**
 * 从持久化设置读取主题偏好，并执行旧默认值的一次性迁移。
 *
 * 旧版本把默认种子色 `#2196F3` / 默认暗色背景 `#121212` 写进了偏好并跨升级保留，
 * 升级后会继续渲染旧 Material 蓝。这里只迁移「恰好等于旧默认值」的键，
 * 用户真正自选过的颜色不动；迁移后再读到的就是新默认值，因此天然只发生一次。
 */
fun readThemeSnapshot(settings: SettingsStore): ThemeSnapshot {
    if (settings.getInt("customThemeColor", 0) == LEGACY_DEFAULT_CUSTOM_COLOR) {
        settings.putInt("customThemeColor", Color(0xFF1D9BF0).toArgb())
    }
    if (settings.getInt("backgroundColorDark", 0) == LEGACY_DEFAULT_BACKGROUND_DARK) {
        settings.putInt("backgroundColorDark", Color(0xFF15202B).toArgb())
    }
    val themeMode = try {
        ThemeMode.valueOf(settings.getString("themeMode", ThemeMode.SYSTEM.name))
    } catch (_: IllegalArgumentException) {
        ThemeMode.SYSTEM
    }
    return ThemeSnapshot(
        useDynamicColor = settings.getBoolean("useDynamicColor", false),
        customColor = settings.getInt("customThemeColor", 0xFF1D9BF0.toInt()),
        backgroundColorLight = settings.getInt("backgroundColorLight", 0xFFFFFFFF.toInt()),
        backgroundColorDark = settings.getInt("backgroundColorDark", 0xFF15202B.toInt()),
        themeMode = themeMode,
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
