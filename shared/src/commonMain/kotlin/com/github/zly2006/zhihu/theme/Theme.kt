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
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import com.github.zly2006.zhihu.platform.rememberSettingsStore
import com.materialkolor.PaletteStyle
import com.materialkolor.dynamicColorScheme

private val DarkColorScheme = xColorScheme(dark = true)

private val LightColorScheme = xColorScheme(dark = false)

/**
 * 由 X 调色板派生的完整 Material3 配色，也是应用的默认身份配色。
 *
 * 用户主动开启动态取色时由系统壁纸色覆盖；用户自选其它种子色时改走 `Fidelity` 派生。
 * 必须覆盖全部角色；只改 primary 会让次要容器、错误色等回落到 Material 默认的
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
        tertiaryContainer = XTertiaryContainerDim,
        onTertiaryContainer = XOnTertiaryContainerDim,
        background = XBackgroundDim,
        onBackground = XTextDim,
        surface = XBackgroundDim,
        onSurface = XTextDim,
        surfaceVariant = XSurfaceContainerDim,
        onSurfaceVariant = XTextSecondaryDim,
        // X 的卡片只靠灰阶分层，不叠加主色着色（M3 tonal elevation 会往表面叠蓝）。
        surfaceTint = XBackgroundDim,
        inverseSurface = XTextDim,
        inverseOnSurface = XTextLight,
        error = XRedDim,
        onError = XOnErrorDim,
        errorContainer = XErrorContainerDim,
        onErrorContainer = XOnErrorContainerDim,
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

    ZhihuMaterialTheme(darkTheme = darkTheme, content = content)
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun ZhihuMaterialTheme(
    darkTheme: Boolean,
    content: @Composable () -> Unit,
) {
    val useDynamicColor = ThemeManager.getUseDynamicColor()
    val customColor = ThemeManager.getCustomColor()
    val customBackgroundColor = ThemeManager.getBackgroundColor()
    val platformDynamicColorScheme = platformDynamicColorScheme(darkTheme)

    val baseColorScheme = when {
        // 动态取色只让强调族跟壁纸，中性层仍是 X 灰阶，避免信息流表面被壁纸色污染。
        useDynamicColor && platformDynamicColorScheme != null ->
            mergeDynamicAccents(platformDynamicColorScheme, if (darkTheme) DarkColorScheme else LightColorScheme)
        // 默认身份色直接用 X 手工调好的完整调色板，保留 X 的中性表面（#15202B 等）；
        // 只有用户自选了其它种子色时才按 Fidelity 派生，避免把 X 蓝洗成灰蓝。
        !useDynamicColor && customColor == XBlue -> if (darkTheme) DarkColorScheme else LightColorScheme
        !useDynamicColor -> {
            dynamicColorScheme(
                seedColor = customColor,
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

    // 根节点换成 Expressive 主题：注入 MotionScheme.expressive()，组件的官方
    // 动效（弹层、按钮状态、指示条）走带轻微过冲的弹簧，而不是 standard() 的
    // 平滑曲线——后者在视觉上接近「没有动效」。AppTokens.spatialSpec() /
    // effectsSpec() 也从这里取同一份 spec，业务代码不自己拼 spring 参数。
    MaterialExpressiveTheme(
        colorScheme = colorScheme,
        motionScheme = MotionScheme.expressive(),
        typography = Typography,
        shapes = AppTokens.shapes,
        content = content,
    )
}

@Composable
expect fun currentSystemInDarkTheme(): Boolean

@Composable
expect fun platformDynamicColorScheme(darkTheme: Boolean): ColorScheme?

@Composable
expect fun PlatformSystemBarEffect(darkTheme: Boolean)
