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

import androidx.compose.foundation.LocalIndication
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialExpressiveTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MotionScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedback
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import com.github.zly2006.zhihu.platform.rememberReduceMotionEnabled
import com.github.zly2006.zhihu.platform.rememberSettingsStore

/**
 * 默认身份配色 = 品牌蓝种子 [BrandBlue] 经 tonal 派生的完整色板（Palette.kt，
 * tools/gen_palette.mjs 生成），必须覆盖全部角色；只改 primary 会让次要容器、
 * 错误色等回落到 Material 默认的紫色基线。
 *
 * 动态取色只接管强调族，中性层恒用种子派生灰阶：Material You 的 Monet 会把
 * `background` / `surface*` / `outline*` 一起染上壁纸色相，结果是「用户换了壁纸，
 * 信息流的灰阶也跟着泛色」，纸面分层观感随之消失。这里只取动态配色的
 * primary / secondary / tertiary 及其容器与前景色，其余角色（含 error）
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

/**
 * 可选 OLED 纯黑档：在种子派生暗色板上把纸面层压到纯黑（省电 + 纯黑观感），
 * 强调族、文字色与语义色仍是种子派生值，不另起一套手写色板。
 *
 * 容器阶梯按纯黑起点重排（0 / 10 / 17 / 25 / 34 通道），保证卡片与背景仍有
 * design.md 要求的可见层级差；outlineVariant 同步压暗，避免纯黑底上出现亮划线。
 */
private val DarkOledColorScheme: ColorScheme = SeedDarkColorScheme.copy(
    background = Color(0xFF000000),
    surface = Color(0xFF000000),
    surfaceTint = Color(0xFF000000),
    surfaceDim = Color(0xFF000000),
    surfaceContainerLowest = Color(0xFF000000),
    surfaceContainerLow = Color(0xFF0A0D10),
    surfaceContainer = Color(0xFF111418),
    surfaceContainerHigh = Color(0xFF191D22),
    surfaceContainerHighest = Color(0xFF22262B),
    surfaceBright = Color(0xFF2A2E33),
    outlineVariant = Color(0xFF2E3339),
    scrim = Color.Black,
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
    // 触觉总门：关闭时 LocalHapticFeedback 换成静默实例，全部接线点一次生效。
    // 与 reduce-motion 相互独立（haptics-research §九.5）；系统「触摸振动」是它上面的第一层门。
    val platformHaptic = LocalHapticFeedback.current
    val hapticEnabled = ThemeManager.getHapticEnabled()
    val haptic = remember(platformHaptic, hapticEnabled) {
        if (hapticEnabled) platformHaptic else SilentHapticFeedback
    }
    CompositionLocalProvider(
        LocalReduceMotion provides reduceMotion,
        LocalHapticFeedback provides haptic,
    ) {
        ZhihuMaterialTheme(darkTheme = darkTheme, content = content)
    }
}

// 触觉关闭时的静默实例。不从 ui.components 引同构对象，避免 theme 反向依赖 UI 层。
private object SilentHapticFeedback : HapticFeedback {
    override fun performHapticFeedback(hapticFeedbackType: HapticFeedbackType) {
        // 无操作。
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
    val baseScheme = when {
        // OLED 档只在暗色下生效，亮色仍走种子派生亮板。
        isOledDark -> DarkOledColorScheme
        darkTheme -> SeedDarkColorScheme
        else -> SeedLightColorScheme
    }
    val baseColorScheme = when {
        // 动态取色只让强调族跟壁纸，中性层仍是种子派生灰阶，避免信息流表面被壁纸色污染。
        useDynamicColor && platformDynamicColorScheme != null -> mergeDynamicAccents(platformDynamicColorScheme, baseScheme)
        else -> baseScheme
    }
    // 摘要正文色：比 onSurfaceVariant 高一档对比度，避免暗色摘要发闷（> 11.4:1）。
    val bodyTextColor = when {
        isOledDark -> BodyTextOled
        darkTheme -> BodyTextDark
        else -> BodyTextLight
    }

    // 根节点换成 Expressive 主题：注入 MotionScheme.expressive()，组件的官方
    // 动效（弹层、按钮状态、指示条）走带轻微过冲的弹簧，而不是 standard() 的
    // 平滑曲线——后者在视觉上接近「没有动效」。AppTokens.spatialSpec() /
    // effectsSpec() 也从这里取同一份 spec，业务代码不自己拼 spring 参数。
    CompositionLocalProvider(LocalBodyTextColor provides bodyTextColor) {
        MaterialExpressiveTheme(
            colorScheme = baseColorScheme,
            motionScheme = MotionScheme.expressive(),
            typography = Typography,
            shapes = AppTokens.shapes,
        ) {
            // M3 主题根内部会把 LocalIndication 设成 ripple；在 content 里再覆盖一次，
            // 全 app 的 foundation clickable 默认走自有墨色反馈（去涟漪，design.md §反馈）。
            // 显式传 ripple() 的 M3 组件在迁移期仍混排，属 transient，随 E14 分期收敛。
            // 焦点环色在组合期捕获（Node draw 里读不到 internal 的 LocalColorScheme）。
            val primary = MaterialTheme.colorScheme.primary
            val inkIndication = remember(primary) { InkIndication(primary) }
            CompositionLocalProvider(LocalIndication provides inkIndication) {
                content()
            }
        }
    }
}

@Composable
expect fun currentSystemInDarkTheme(): Boolean

@Composable
expect fun platformDynamicColorScheme(darkTheme: Boolean): ColorScheme?

@Composable
expect fun PlatformSystemBarEffect(darkTheme: Boolean)
