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

import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Typography
import androidx.compose.ui.text.font.FontWeight

// M3 baseline 档位与 Material 3 Expressive 官方字阶一致（15 档，字号/行高/字重见 docs/design.md），
// 直接取库默认；但当前 material3 版本的 Typography 里 15 个 *Emphasized 槽位仍等于 baseline
// （源码注释 TODO: replace with Expressive typography default），两端都不会自动给出 Expressive
// 层级，必须在这里显式接入，否则组件想引用 emphasized 档拿到的只是普通字重。
private val Baseline = Typography()

/**
 * Material 3 Expressive 双层字阶：baseline 沿用官方 15 档，emphasized 同字号、同行高，
 * 只把字重升一档——这是 M3E 的硬约束，保证 `bodyMedium` 与 `Typography.bodyMediumEmphasized`
 * 互换时列表行高不跳动。
 *
 * 升档映射（对齐官方 type scale 表）：
 * - display* / headline* / titleLarge / body*：Regular(400) → Medium(500)
 * - titleMedium / titleSmall / label*：Medium(500) → Bold(700)
 *
 * 700 一档在中文环境按 SemiBold(600) 落地：macOS PingFang SC 没有原生 Bold 字面，
 * 桌面 JVM 走系统字体同样缺 700，落到 700 会触发合成加粗、汉字笔画糊连；600 已足够拉开
 * 与 baseline 500 的层级（同 `docs/design.md` 卡片标题 17sp SemiBold 的既有口径）。
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
val Typography = Typography(
    // baseline 15 档全部沿用库默认（与 M3E 官方字阶的 baseline 一致），只接入 emphasized。
    displayLargeEmphasized = Baseline.displayLarge.copy(fontWeight = FontWeight.Medium),
    displayMediumEmphasized = Baseline.displayMedium.copy(fontWeight = FontWeight.Medium),
    displaySmallEmphasized = Baseline.displaySmall.copy(fontWeight = FontWeight.Medium),
    headlineLargeEmphasized = Baseline.headlineLarge.copy(fontWeight = FontWeight.Medium),
    headlineMediumEmphasized = Baseline.headlineMedium.copy(fontWeight = FontWeight.Medium),
    headlineSmallEmphasized = Baseline.headlineSmall.copy(fontWeight = FontWeight.Medium),
    titleLargeEmphasized = Baseline.titleLarge.copy(fontWeight = FontWeight.Medium),
    titleMediumEmphasized = Baseline.titleMedium.copy(fontWeight = FontWeight.SemiBold),
    titleSmallEmphasized = Baseline.titleSmall.copy(fontWeight = FontWeight.SemiBold),
    bodyLargeEmphasized = Baseline.bodyLarge.copy(fontWeight = FontWeight.Medium),
    bodyMediumEmphasized = Baseline.bodyMedium.copy(fontWeight = FontWeight.Medium),
    bodySmallEmphasized = Baseline.bodySmall.copy(fontWeight = FontWeight.Medium),
    labelLargeEmphasized = Baseline.labelLarge.copy(fontWeight = FontWeight.SemiBold),
    labelMediumEmphasized = Baseline.labelMedium.copy(fontWeight = FontWeight.SemiBold),
    labelSmallEmphasized = Baseline.labelSmall.copy(fontWeight = FontWeight.SemiBold),
)
