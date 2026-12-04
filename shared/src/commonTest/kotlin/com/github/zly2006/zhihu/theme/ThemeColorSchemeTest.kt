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
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class ThemeColorSchemeTest {
    private val wallpaperAccents = lightColorScheme(
        primary = Color(0xFFAA0001),
        onPrimary = Color(0xFFAA0002),
        primaryContainer = Color(0xFFAA0003),
        onPrimaryContainer = Color(0xFFAA0004),
        inversePrimary = Color(0xFFAA0005),
        secondary = Color(0xFFAA0006),
        onSecondary = Color(0xFFAA0007),
        secondaryContainer = Color(0xFFAA0008),
        onSecondaryContainer = Color(0xFFAA0009),
        tertiary = Color(0xFFAA000A),
        onTertiary = Color(0xFFAA000B),
        tertiaryContainer = Color(0xFFAA000C),
        onTertiaryContainer = Color(0xFFAA000D),
        background = Color(0xFFBB0001),
        onBackground = Color(0xFFBB0002),
        surface = Color(0xFFBB0003),
        onSurface = Color(0xFFBB0004),
        surfaceVariant = Color(0xFFBB0005),
        onSurfaceVariant = Color(0xFFBB0006),
        surfaceTint = Color(0xFFBB0007),
        inverseSurface = Color(0xFFBB0008),
        inverseOnSurface = Color(0xFFBB0009),
        error = Color(0xFFBB000A),
        onError = Color(0xFFBB000B),
        errorContainer = Color(0xFFBB000C),
        onErrorContainer = Color(0xFFBB000D),
        outline = Color(0xFFBB000E),
        outlineVariant = Color(0xFFBB000F),
        scrim = Color(0xFFBB0010),
        surfaceBright = Color(0xFFBB0011),
        surfaceDim = Color(0xFFBB0012),
        surfaceContainerLowest = Color(0xFFBB0013),
        surfaceContainerLow = Color(0xFFBB0014),
        surfaceContainer = Color(0xFFBB0015),
        surfaceContainerHigh = Color(0xFFBB0016),
        surfaceContainerHighest = Color(0xFFBB0017),
    )

    private fun assertMerged(base: ColorScheme) {
        val merged = mergeDynamicAccents(wallpaperAccents, base)

        // 强调族跟随壁纸。
        assertEquals(wallpaperAccents.primary, merged.primary)
        assertEquals(wallpaperAccents.onPrimary, merged.onPrimary)
        assertEquals(wallpaperAccents.primaryContainer, merged.primaryContainer)
        assertEquals(wallpaperAccents.onPrimaryContainer, merged.onPrimaryContainer)
        assertEquals(wallpaperAccents.inversePrimary, merged.inversePrimary)
        assertEquals(wallpaperAccents.secondary, merged.secondary)
        assertEquals(wallpaperAccents.onSecondary, merged.onSecondary)
        assertEquals(wallpaperAccents.secondaryContainer, merged.secondaryContainer)
        assertEquals(wallpaperAccents.onSecondaryContainer, merged.onSecondaryContainer)
        assertEquals(wallpaperAccents.tertiary, merged.tertiary)
        assertEquals(wallpaperAccents.onTertiary, merged.onTertiary)
        assertEquals(wallpaperAccents.tertiaryContainer, merged.tertiaryContainer)
        assertEquals(wallpaperAccents.onTertiaryContainer, merged.onTertiaryContainer)

        // 中性层保持种子派生灰阶，不能被壁纸色污染。
        assertEquals(base.background, merged.background)
        assertEquals(base.onBackground, merged.onBackground)
        assertEquals(base.surface, merged.surface)
        assertEquals(base.onSurface, merged.onSurface)
        assertEquals(base.surfaceVariant, merged.surfaceVariant)
        assertEquals(base.onSurfaceVariant, merged.onSurfaceVariant)
        assertEquals(base.surfaceTint, merged.surfaceTint)
        assertEquals(base.surfaceBright, merged.surfaceBright)
        assertEquals(base.surfaceDim, merged.surfaceDim)
        assertEquals(base.surfaceContainerLowest, merged.surfaceContainerLowest)
        assertEquals(base.surfaceContainerLow, merged.surfaceContainerLow)
        assertEquals(base.surfaceContainer, merged.surfaceContainer)
        assertEquals(base.surfaceContainerHigh, merged.surfaceContainerHigh)
        assertEquals(base.surfaceContainerHighest, merged.surfaceContainerHighest)
        assertEquals(base.inverseSurface, merged.inverseSurface)
        assertEquals(base.inverseOnSurface, merged.inverseOnSurface)
        assertEquals(base.outline, merged.outline)
        assertEquals(base.outlineVariant, merged.outlineVariant)
        assertEquals(base.scrim, merged.scrim)

        // 语义色不跟随壁纸。
        assertEquals(base.error, merged.error)
        assertEquals(base.onError, merged.onError)
        assertEquals(base.errorContainer, merged.errorContainer)
        assertEquals(base.onErrorContainer, merged.onErrorContainer)
    }

    @Test
    fun mergeDynamicAccentsKeepsNeutralsInLightTheme() = assertMerged(lightColorScheme())

    @Test
    fun mergeDynamicAccentsKeepsNeutralsInDarkTheme() = assertMerged(darkColorScheme())

    // 种子色板派生不变量（Palette.kt 由 tools/gen_palette.mjs 生成；
    // 重新生成参数跑偏时在这里红，而不是等视觉走查）。

    @Test
    fun seedLightPrimaryIsPinnedToBrandBlue() {
        // 用户裁决「蓝色保持不变」：亮色 primary 钉死种子，不走 TonalSpot 的 tone40。
        assertEquals(BrandBlue, SeedLightColorScheme.primary)
    }

    @Test
    fun surfaceTintEqualsSurfaceInBothSchemes() {
        // 纸面分层不叠主色：tonal elevation 叠加恒等。
        assertEquals(SeedLightColorScheme.surface, SeedLightColorScheme.surfaceTint)
        assertEquals(SeedDarkColorScheme.surface, SeedDarkColorScheme.surfaceTint)
    }

    @Test
    fun darkSurfaceIsDarkerThanLightSurface() {
        assertTrue(SeedDarkColorScheme.surface.luminance() < SeedLightColorScheme.surface.luminance())
    }

    @Test
    fun darkPrimaryIsLighterThanLightPrimary() {
        // 暗色 primary 是 tone80 浅蓝（暗色下的品牌蓝表达），亮色钉死种子。
        assertTrue(SeedDarkColorScheme.primary.luminance() > SeedLightColorScheme.primary.luminance())
    }

    @Test
    fun surfaceContainerLadderIsMonotonic() {
        val light = SeedLightColorScheme
        assertTrue(light.surfaceContainerLowest.luminance() > light.surfaceContainerLow.luminance())
        assertTrue(light.surfaceContainerLow.luminance() > light.surfaceContainer.luminance())
        assertTrue(light.surfaceContainer.luminance() > light.surfaceContainerHigh.luminance())
        assertTrue(light.surfaceContainerHigh.luminance() > light.surfaceContainerHighest.luminance())

        val dark = SeedDarkColorScheme
        assertTrue(dark.surfaceContainerLowest.luminance() < dark.surfaceContainerLow.luminance())
        assertTrue(dark.surfaceContainerLow.luminance() < dark.surfaceContainer.luminance())
        assertTrue(dark.surfaceContainer.luminance() < dark.surfaceContainerHigh.luminance())
        assertTrue(dark.surfaceContainerHigh.luminance() < dark.surfaceContainerHighest.luminance())
    }
}
