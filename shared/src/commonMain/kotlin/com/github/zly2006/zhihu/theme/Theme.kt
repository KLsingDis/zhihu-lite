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

import androidx.compose.material3.ColorScheme
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialExpressiveTheme
import androidx.compose.material3.MotionScheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
import com.github.zly2006.zhihu.platform.rememberReduceMotionEnabled
import com.github.zly2006.zhihu.platform.rememberSettingsStore

private val DarkCharcoalColorScheme = xColorScheme(dark = true, oled = false)
private val DarkOledColorScheme = xColorScheme(dark = true, oled = true)
private val LightColorScheme = xColorScheme(dark = false, oled = false)

/**
 * 由 M3E 中性炭灰 / OLED 灰阶与 X 身份强调色派生的完整 Material3 配色。
 *
 * 用户主动开启动态取色时，仅强调族由系统壁纸色覆盖（见 [mergeDynamicAccents]），
 * 中性层仍是这里的 M3E 炭灰 / OLED 灰阶。
 */
private fun xColorScheme(dark: Boolean, oled: Boolean): ColorScheme = if (dark) {
    darkColorScheme(
        primary = XBlue,
        onPrimary = Color.White,
        primaryContainer = XBlueContainerDim,
        onPrimaryContainer = XBlueOnContainerDim,
        inversePrimary = XBlueDim,
        secondary = M3eTextSecondaryCharcoal,
        onSecondary = if (oled) M3eBackgroundOled else M3eBackgroundCharcoal,
        secondaryContainer = if (oled) M3eSurfaceContainerHighOled else M3eSurfaceContainerHighCharcoal,
        onSecondaryContainer = M3eTextCharcoal,
        tertiary = XLikePink,
        onTertiary = Color.White,
        tertiaryContainer = XTertiaryContainerDim,
        onTertiaryContainer = XOnTertiaryContainerDim,
        background = if (oled) M3eBackgroundOled else M3eBackgroundCharcoal,
        onBackground = M3eTextCharcoal,
        surface = if (oled) M3eBackgroundOled else M3eBackgroundCharcoal,
        onSurface = M3eTextCharcoal,
        surfaceVariant = if (oled) M3eSurfaceContainerOled else M3eSurfaceContainerCharcoal,
        onSurfaceVariant = M3eTextSecondaryCharcoal,
        // 卡片只靠灰阶分层，不叠加主色着色（M3 tonal elevation 会往表面叠蓝）。
        surfaceTint = if (oled) M3eBackgroundOled else M3eBackgroundCharcoal,
        inverseSurface = M3eTextCharcoal,
        inverseOnSurface = XTextLight,
        error = XRedDim,
        onError = XOnErrorDim,
        errorContainer = XErrorContainerDim,
        onErrorContainer = XOnErrorContainerDim,
        outline = M3eOutlineCharcoal,
        outlineVariant = if (oled) M3eDividerOled else M3eDividerCharcoal,
        scrim = Color.Black,
        surfaceBright = if (oled) M3eSurfaceContainerHighestOled else M3eSurfaceContainerHighestCharcoal,
        surfaceDim = if (oled) M3eSurfaceContainerLowestOled else M3eSurfaceContainerLowestCharcoal,
        surfaceContainer = if (oled) M3eSurfaceContainerOled else M3eSurfaceContainerCharcoal,
        surfaceContainerHigh = if (oled) M3eSurfaceContainerHighOled else M3eSurfaceContainerHighCharcoal,
        surfaceContainerHighest = if (oled) M3eSurfaceContainerHighestOled else M3eSurfaceContainerHighestCharcoal,
        surfaceContainerLow = if (oled) M3eSurfaceContainerLowOled else M3eSurfaceContainerLowCharcoal,
        surfaceContainerLowest = if (oled) M3eSurfaceContainerLowestOled else M3eSurfaceContainerLowestCharcoal,
    )
} else {
    lightColorScheme(
        primary = XBlue,
        onPrimary = Color.White,
        primaryContainer = XBlueContainerLight,
        onPrimaryContainer = XBlueOnContainerLight,
        inversePrimary = XInversePrimaryLight,
        secondary = XTextSecondaryLight,
        onSecondary = Color.White,
        secondaryContainer = XSurfaceContainerHighLight,
        onSecondaryContainer = XTextLight,
        tertiary = XLikePink,
        onTertiary = Color.White,
        tertiaryContainer = XTertiaryContainerLight,
        onTertiaryContainer = XOnTertiaryContainerLight,
        background = XBackgroundLight,
        onBackground = XTextLight,
        surface = XBackgroundLight,
        onSurface = XTextLight,
        surfaceVariant = XSurfaceContainerLowLight,
        onSurfaceVariant = XTextSecondaryLight,
        surfaceTint = XBackgroundLight,
        inverseSurface = XTextLight,
        inverseOnSurface = XSurfaceContainerLowLight,
        error = XRedLight,
        onError = Color.White,
        errorContainer = XErrorContainerLight,
        onErrorContainer = XOnErrorContainerLight,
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
 * 动态取色只接管强调族，中性层恒用 X 灰阶。
 *
 * Material You 的 Monet 会把 `background` / `surface*` / `outline*` 一起染上壁纸色相，
 * 结果是「用户换了壁纸，信息流的灰阶也跟着泛色」，X 的分层观感随之消失。这里只取
 * 动态配色的 primary / secondary / tertiary 及其容器与前景色，其余角色（含 error）
 * 全部保留 [base] —— 中性层与语义色不随壁纸变化。
 */
internal fun mergeDynamicAccents(dynamic: ColorScheme, base: ColorScheme): ColorScheme = base.copy(
    primary = dynamic.primary,
    onPrimary = dynamic.onPrimary,
    primaryContainer = dynamic.primaryContainer,
    onPrimaryContainer = dynamic.onPrimaryContainer,
    inversePrimary = dynamic.inversePrimary,
    secondary = dynamic.secondary,
    onSecondary = dynamic.onSecondary,
    secondaryContainer = dynamic.secondaryContainer,
    onSecondaryContainer = dynamic.onSecondaryContainer,
    tertiary = dynamic.tertiary,
    onTertiary = dynamic.onTertiary,
    tertiaryContainer = dynamic.tertiaryContainer,
    onTertiaryContainer = dynamic.onTertiaryContainer,
)

@Composable
fun ZhihuTheme(
    content: @Composable () -> Unit,
) {
    // 兜底加载：Android 在 MainActivity 里已经显式 load 过，桌面 / macOS / 扫码等入口
    // 可能没有，不读一次就会丢掉用户保存的主题，重启后回落默认值。
    val settings = rememberSettingsStore()
    remember(settings) { ThemeManager.loadOnce(settings) }

    val darkTheme = ThemeManager.isDarkTheme()

    PlatformSystemBarEffect(darkTheme)

    // 减少动效信号只在主题根读一次（Android 侧带 ContentObserver），spec 层经 local 读取。
    val reduceMotion = rememberReduceMotionEnabled()
    CompositionLocalProvider(LocalReduceMotion provides reduceMotion) {
        ZhihuMaterialTheme(darkTheme = darkTheme, content = content)
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun ZhihuMaterialTheme(
    darkTheme: Boolean,
    content: @Composable () -> Unit,
) {
    val useDynamicColor = ThemeManager.getUseDynamicColor()
    val darkSurfaceStyle = ThemeManager.getDarkSurfaceStyle()
    val isOledDark = darkTheme && darkSurfaceStyle == DarkSurfaceStyle.OLED_BLACK
    val platformDynamicColorScheme = platformDynamicColorScheme(darkTheme)
    val fallbackScheme = when {
        isOledDark -> DarkOledColorScheme
        darkTheme -> DarkCharcoalColorScheme
        else -> LightColorScheme
    }

    val baseColorScheme = when {
        // 动态取色只让强调族跟壁纸，中性层仍是 M3E 炭灰 / OLED 灰阶，避免信息流表面被壁纸色污染。
        useDynamicColor && platformDynamicColorScheme != null ->
            mergeDynamicAccents(platformDynamicColorScheme, fallbackScheme)
        else -> fallbackScheme
    }
    val bodyTextColor = when {
        isOledDark -> M3eBodyTextOled
        darkTheme -> M3eBodyTextDark
        else -> M3eBodyTextLight
    }

    // 根节点换成 Expressive 主题：注入 MotionScheme.expressive()，组件的官方
    // 动效（弹层、按钮状态、指示条）走带轻微过冲的弹簧，而不是 standard() 的
    // 平滑曲线——后者在视觉上接近「没有动效」。AppTokens.spatialSpec() /
    // effectsSpec() 也从这里取同一份 spec，业务代码不自己拼 spring 参数。
    CompositionLocalProvider(LocalM3eBodyTextColor provides bodyTextColor) {
        MaterialExpressiveTheme(
            colorScheme = baseColorScheme,
            motionScheme = MotionScheme.expressive(),
            typography = Typography,
            shapes = AppTokens.shapes,
            content = content,
        )
    }
}

@Composable
expect fun currentSystemInDarkTheme(): Boolean

@Composable
expect fun platformDynamicColorScheme(darkTheme: Boolean): ColorScheme?

@Composable
expect fun PlatformSystemBarEffect(darkTheme: Boolean)
