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

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.movableContentOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import com.github.zly2006.zhihu.platform.rememberSettingsStore
import com.materialkolor.PaletteStyle
import com.materialkolor.dynamicColorScheme
import top.yukonga.miuix.kmp.theme.ColorSchemeMode
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.theme.ThemeController

private val DarkColorScheme = xColorScheme(dark = true)

private val LightColorScheme = xColorScheme(dark = false)

/**
 * 由 X 调色板派生的完整 Material3 配色。
 *
 * 只在拿不到平台动态取色时使用（桌面端、Android 11 及以下，或用户关闭动态取色），
 * 因此必须覆盖全部角色；只改 primary 会让次要容器、错误色等回落到 Material 默认的
 * 紫色基线，暗色下表现为「背景明明是黑的，卡片和按钮却泛紫」。
 */
private fun xColorScheme(dark: Boolean): ColorScheme = if (dark) {
    darkColorScheme(
        primary = XBlue,
        onPrimary = Color.White,
        primaryContainer = XBlueContainerDim,
        onPrimaryContainer = XBlueOnContainerDim,
        inversePrimary = XBlueDim,
        secondary = XTextSecondaryDim,
        onSecondary = XBackgroundDim,
        secondaryContainer = XSurfaceContainerHighDim,
        onSecondaryContainer = XTextDim,
        tertiary = XLikePink,
        onTertiary = Color.White,
        tertiaryContainer = Color(0xFF4A0F28),
        onTertiaryContainer = Color(0xFFFBD3E2),
        background = XBackgroundDim,
        onBackground = XTextDim,
        surface = XBackgroundDim,
        onSurface = XTextDim,
        surfaceVariant = XSurfaceContainerDim,
        onSurfaceVariant = XTextSecondaryDim,
        surfaceTint = XBlue,
        inverseSurface = XTextDim,
        inverseOnSurface = XTextLight,
        error = XRedDim,
        onError = Color(0xFF3A0A0F),
        errorContainer = Color(0xFF5C1319),
        onErrorContainer = Color(0xFFFBD3D6),
        outline = XOutlineDim,
        outlineVariant = XDividerDim,
        scrim = Color.Black,
        surfaceBright = XSurfaceContainerHighestDim,
        surfaceDim = XSurfaceContainerLowestDim,
        surfaceContainer = XSurfaceContainerDim,
        surfaceContainerHigh = XSurfaceContainerHighDim,
        surfaceContainerHighest = XSurfaceContainerHighestDim,
        surfaceContainerLow = XSurfaceContainerLowDim,
        surfaceContainerLowest = XSurfaceContainerLowestDim,
    )
} else {
    lightColorScheme(
        primary = XBlue,
        onPrimary = Color.White,
        primaryContainer = XBlueContainerLight,
        onPrimaryContainer = XBlueOnContainerLight,
        inversePrimary = Color(0xFF7CC7F7),
        secondary = XTextSecondaryLight,
        onSecondary = Color.White,
        secondaryContainer = XSurfaceContainerHighLight,
        onSecondaryContainer = XTextLight,
        tertiary = XLikePink,
        onTertiary = Color.White,
        tertiaryContainer = Color(0xFFFCE0EC),
        onTertiaryContainer = Color(0xFF5C0A2E),
        background = XBackgroundLight,
        onBackground = XTextLight,
        surface = XBackgroundLight,
        onSurface = XTextLight,
        surfaceVariant = XSurfaceContainerLowLight,
        onSurfaceVariant = XTextSecondaryLight,
        surfaceTint = XBlue,
        inverseSurface = XTextLight,
        inverseOnSurface = XSurfaceContainerLowLight,
        error = XRedLight,
        onError = Color.White,
        errorContainer = Color(0xFFFDE8EA),
        onErrorContainer = Color(0xFF8B0F18),
        outline = XOutlineLight,
        outlineVariant = XDividerLight,
        scrim = Color.Black,
        surfaceBright = XBackgroundLight,
        surfaceDim = XSurfaceContainerHighestLight,
        surfaceContainer = XSurfaceContainerLight,
        surfaceContainerHigh = XSurfaceContainerHighLight,
        surfaceContainerHighest = XSurfaceContainerHighestLight,
        surfaceContainerLow = XSurfaceContainerLowLight,
        surfaceContainerLowest = XBackgroundLight,
    )
}

/**
 * 用用户选择的背景色重算整个层叠体系。
 *
 * 只替换 `background` / `surface` 会让 `surfaceContainer*`、`outlineVariant` 仍停在原
 * 配色的中性色上：暗色下把背景改成纯黑后，卡片仍是一片泛紫的灰，分割线也还是原来的
 * 色阶。这里按 M3 的层叠关系从新背景色重新推导，层级越靠上混入 `onSurface` 越多
 * （亮色变深、暗色变亮）；`onSurface` 本身也跟随背景明暗翻转，避免选了浅色背景还在用白字。
 *
 * 纯黑不能按比例推导：`onSurface` 是近白色时，4% 的混合在纯黑上只有个位数通道差，
 * 卡片会直接融进背景。X 的纯黑模式本来就用一组固定的灰阶，这里直接采用。
 */
private fun ColorScheme.withBackground(background: Color): ColorScheme {
    if (background == this.background) return this
    if (background.luminance() < 0.003f) {
        return copy(
            background = background,
            onBackground = XTextDim,
            surface = background,
            onSurface = XTextDim,
            surfaceBright = XSurfaceContainerHighestLightsOut,
            surfaceDim = background,
            surfaceContainerLowest = XSurfaceContainerLowestLightsOut,
            surfaceContainerLow = XSurfaceContainerLowLightsOut,
            surfaceContainer = XSurfaceContainerLightsOut,
            surfaceContainerHigh = XSurfaceContainerHighLightsOut,
            surfaceContainerHighest = XSurfaceContainerHighestLightsOut,
            surfaceVariant = XSurfaceContainerLightsOut,
            onSurfaceVariant = XTextSecondaryDim,
            outline = XOutlineDim,
            outlineVariant = XDividerLightsOut,
        )
    }
    val onBackground = if (background.luminance() > 0.5f) XTextLight else XTextDim

    // 逐通道混合，不用 Compose 的 lerp：它走 Oklab，在深色端会把 4%~13% 的层级差
    // 压到几乎不可见（#15202B 上测得的卡片只比背景亮 7）。
    fun mix(from: Color, to: Color, fraction: Float): Color = Color(
        red = from.red + (to.red - from.red) * fraction,
        green = from.green + (to.green - from.green) * fraction,
        blue = from.blue + (to.blue - from.blue) * fraction,
        alpha = 1f,
    )
    return copy(
        background = background,
        onBackground = onBackground,
        surface = background,
        onSurface = onBackground,
        surfaceBright = if (background.luminance() > 0.5f) background else mix(background, onBackground, 0.10f),
        surfaceDim = background,
        surfaceContainerLowest = background,
        surfaceContainerLow = mix(background, onBackground, 0.04f),
        surfaceContainer = mix(background, onBackground, 0.07f),
        surfaceContainerHigh = mix(background, onBackground, 0.10f),
        surfaceContainerHighest = mix(background, onBackground, 0.13f),
        surfaceVariant = mix(background, onBackground, 0.05f),
        onSurfaceVariant = mix(onBackground, background, 0.35f),
        outline = mix(background, onBackground, 0.35f),
        outlineVariant = mix(background, onBackground, if (background.luminance() > 0.5f) 0.07f else 0.12f),
    )
}

@Composable
fun ZhihuTheme(
    content: @Composable () -> Unit,
) {
    val settings = rememberSettingsStore()
    remember(settings) {
        ThemeManager.syncUiStyleIfUninitialized(
            settings.getString(UI_STYLE_PREFERENCE_KEY, UiStyle.Material3.prefValue),
        )
    }
    val effectiveStyle = ThemeManager.getUiStyle().resolveEffective()
    val darkTheme = ThemeManager.isDarkTheme()

    PlatformSystemBarEffect(darkTheme)

    // movableContentOf：切换 UI 风格时保持内容子树与导航栈、滚动位置、输入草稿不重建。
    val preserved = remember {
        movableContentOf<@Composable () -> Unit> { it() }
    }

    CompositionLocalProvider(LocalUiStyle provides effectiveStyle) {
        when (effectiveStyle) {
            UiStyle.Material3 -> ZhihuMaterialTheme(darkTheme = darkTheme) {
                preserved(content)
            }
            UiStyle.Miuix -> ZhihuMiuixTheme(darkTheme = darkTheme) {
                preserved(content)
            }
            UiStyle.LiquidGlass -> ZhihuLiquidGlassTheme(darkTheme = darkTheme) {
                preserved(content)
            }
        }
    }
}

@Composable
private fun ZhihuMaterialTheme(
    darkTheme: Boolean,
    content: @Composable () -> Unit,
) {
    val useDynamicColor = ThemeManager.getUseDynamicColor()
    val customBackgroundColor = ThemeManager.getBackgroundColor()
    val platformDynamicColorScheme = platformDynamicColorScheme(darkTheme)

    val baseColorScheme = when {
        useDynamicColor && platformDynamicColorScheme != null -> platformDynamicColorScheme
        !useDynamicColor -> {
            dynamicColorScheme(
                seedColor = ThemeManager.getCustomColor(),
                isDark = darkTheme,
                isAmoled = false,
                // Fidelity 保留用户所选色相的饱和度；TonalSpot 会把 X 蓝洗成灰蓝，
                // 用户选了主题色却看不出主题色。
                style = PaletteStyle.Fidelity,
            )
        }
        darkTheme -> DarkColorScheme
        else -> LightColorScheme
    }

    val colorScheme = baseColorScheme.withBackground(customBackgroundColor)

    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        shapes = AppTokens.shapes,
        content = content,
    )
}

@Composable
private fun ZhihuMiuixTheme(
    darkTheme: Boolean,
    content: @Composable () -> Unit,
) {
    val useDynamicColor = ThemeManager.getUseDynamicColor()
    val customColor = ThemeManager.getCustomColor()
    val themeMode = ThemeManager.getThemeMode()
    val monetAvailable = platformDynamicColorScheme(darkTheme) != null

    val controller = remember(themeMode, darkTheme, useDynamicColor, customColor, monetAvailable) {
        val monetMode = when (themeMode) {
            ThemeMode.SYSTEM -> ColorSchemeMode.MonetSystem
            ThemeMode.LIGHT -> ColorSchemeMode.MonetLight
            ThemeMode.DARK -> ColorSchemeMode.MonetDark
        }
        when {
            useDynamicColor && monetAvailable -> ThemeController(
                colorSchemeMode = monetMode,
                isDark = darkTheme,
            )
            !useDynamicColor -> ThemeController(
                colorSchemeMode = monetMode,
                keyColor = customColor,
                isDark = darkTheme,
            )
            else -> ThemeController(
                colorSchemeMode = when (themeMode) {
                    ThemeMode.SYSTEM -> ColorSchemeMode.System
                    ThemeMode.LIGHT -> ColorSchemeMode.Light
                    ThemeMode.DARK -> ColorSchemeMode.Dark
                },
                isDark = darkTheme,
            )
        }
    }

    MiuixTheme(controller = controller) {
        val mc = MiuixTheme.colorScheme
        val m3Base = if (darkTheme) darkColorScheme() else lightColorScheme()
        // 为尚未特化的 M3 组件、Markdown 渲染器和第三方库提供与 Miuix 一致的 ColorScheme 兜底。
        val fallbackColorScheme = m3Base.copy(
            primary = mc.primary,
            onPrimary = mc.onPrimary,
            primaryContainer = mc.primaryContainer,
            onPrimaryContainer = mc.onPrimaryContainer,
            secondary = mc.secondary,
            onSecondary = mc.onSecondaryVariant,
            secondaryContainer = mc.secondaryContainer,
            onSecondaryContainer = mc.onSecondaryVariant,
            tertiary = mc.primary,
            onTertiary = mc.onPrimary,
            tertiaryContainer = mc.tertiaryContainer,
            onTertiaryContainer = mc.onTertiaryContainer,
            background = mc.surface,
            onBackground = mc.onSurface,
            surface = mc.surface,
            onSurface = mc.onSurface,
            surfaceBright = mc.surfaceContainer,
            surfaceDim = mc.surface,
            surfaceVariant = mc.surfaceVariant,
            onSurfaceVariant = mc.onSurfaceSecondary,
            surfaceContainer = mc.surfaceContainer,
            surfaceContainerLow = mc.surface,
            surfaceContainerLowest = mc.surface,
            surfaceContainerHigh = mc.surfaceContainerHigh,
            surfaceContainerHighest = mc.surfaceContainerHighest,
            surfaceTint = Color.Transparent,
            scrim = Color.Black.copy(alpha = 0.32f),
            inversePrimary = mc.primary,
            inverseSurface = mc.onSurface,
            inverseOnSurface = mc.surface,
            outline = mc.outline,
            outlineVariant = mc.outline,
            error = mc.error,
            onError = mc.onError,
            errorContainer = mc.errorContainer,
            onErrorContainer = mc.onErrorContainer,
        )
        MaterialTheme(
            colorScheme = fallbackColorScheme,
            typography = Typography,
            shapes = AppTokens.shapes,
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(mc.surface),
            ) {
                content()
            }
        }
    }
}

@Composable
private fun ZhihuLiquidGlassTheme(
    darkTheme: Boolean,
    content: @Composable () -> Unit,
) {
    MaterialTheme(
        colorScheme = liquidGlassColors(darkTheme),
        typography = LiquidGlassTypography,
        shapes = LiquidGlassShapes,
        content = content,
    )
}

private fun liquidGlassColors(dark: Boolean): ColorScheme {
    val background = if (dark) Color.Black else Color(0xFFF2F2F7)
    val surface = if (dark) Color(0xFF1C1C1E) else Color.White
    val ink = if (dark) Color.White else Color.Black
    val secondaryInk = if (dark) Color(0x99EBEBF5) else Color(0x992F2F35)
    val blue = if (dark) Color(0xFF0091FF) else Color(0xFF0088FF)
    val red = if (dark) Color(0xFFFF4245) else Color(0xFFFF383C)
    val separator = if (dark) Color(0x80545458) else Color(0x1F2F2F35)
    return (if (dark) darkColorScheme() else lightColorScheme()).copy(
        primary = blue,
        onPrimary = Color.White,
        primaryContainer = blue.copy(alpha = if (dark) 0.24f else 0.16f),
        onPrimaryContainer = ink,
        secondary = secondaryInk,
        onSecondary = surface,
        secondaryContainer = if (dark) Color(0xFF2C2C2E) else Color(0xFFE8E8ED),
        onSecondaryContainer = ink,
        tertiary = blue,
        onTertiary = Color.White,
        tertiaryContainer = blue.copy(alpha = if (dark) 0.20f else 0.12f),
        onTertiaryContainer = ink,
        error = red,
        onError = Color.White,
        errorContainer = red.copy(alpha = if (dark) 0.24f else 0.14f),
        onErrorContainer = red,
        inversePrimary = if (dark) Color(0xFF0088FF) else Color(0xFF0091FF),
        background = background,
        onBackground = ink,
        surface = background,
        onSurface = ink,
        surfaceBright = surface,
        surfaceDim = background,
        surfaceContainer = background,
        surfaceContainerLow = surface,
        surfaceContainerLowest = surface,
        surfaceContainerHigh = surface,
        surfaceContainerHighest = if (dark) Color(0xFF2C2C2E) else Color(0xFFE8E8ED),
        surfaceVariant = surface,
        onSurfaceVariant = secondaryInk,
        outline = secondaryInk.copy(alpha = 0.5f),
        outlineVariant = separator,
        surfaceTint = Color.Transparent,
    )
}

@Composable
expect fun currentSystemInDarkTheme(): Boolean

@Composable
expect fun platformDynamicColorScheme(darkTheme: Boolean): ColorScheme?

@Composable
expect fun PlatformSystemBarEffect(darkTheme: Boolean)
