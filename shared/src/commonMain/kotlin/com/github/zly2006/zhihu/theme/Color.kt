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

import androidx.compose.ui.graphics.Color

/*
 * X（Twitter）调色板。
 *
 * 应用身份色是 X 蓝 [XBlue]，链接、按钮、选中态都从它派生；浅色 / dim 暗色两档各自
 * 成组。未开启 Material You 动态取色时（桌面端、Android 11 及以下，或用户
 * 主动关闭），Material3 兜底配色由这组常量派生，不再回落到 Material 默认的紫色基线。
 */

/** X 身份蓝（浅色与暗色同一色值）。 */
val XBlue = Color(0xFF1D9BF0)

/** X 蓝的深一档，用于浅色下的反色强调。 */
val XBlueDim = Color(0xFF1A8CD8)

/** X 的「喜欢」粉，只用于第三强调色。 */
val XLikePink = Color(0xFFF91880)

// 语义色：与主题种子色无关，亮暗同一色值，只表达状态。

/** 成功 / 进行中，例如朗读。 */
val XSuccess = Color(0xFF00BA7C)

/** 收藏、警告一类需要独立于主色的暖色强调。 */
val XWarning = Color(0xFFFF7A00)

// 浅色

val XBackgroundLight = Color(0xFFFFFFFF)
val XSurfaceContainerLowLight = Color(0xFFF7F9F9)
val XSurfaceContainerLight = Color(0xFFF2F5F6)
val XSurfaceContainerHighLight = Color(0xFFECF0F1)
val XSurfaceContainerHighestLight = Color(0xFFE6EBED)
val XTextLight = Color(0xFF0F1419)
val XTextSecondaryLight = Color(0xFF536471)
val XOutlineLight = Color(0xFFCFD9DE)
val XDividerLight = Color(0xFFEFF3F4)
val XRedLight = Color(0xFFF4212E)
val XBlueContainerLight = Color(0xFFD7EEFC)
val XBlueOnContainerLight = Color(0xFF0A3D5C)
val XInversePrimaryLight = Color(0xFF7CC7F7)
val XTertiaryContainerLight = Color(0xFFFCE0EC)
val XOnTertiaryContainerLight = Color(0xFF5C0A2E)
val XErrorContainerLight = Color(0xFFFDE8EA)
val XOnErrorContainerLight = Color(0xFF8B0F18)

// 暗色（X dim）

val XBackgroundDim = Color(0xFF15202B)
val XSurfaceContainerLowestDim = Color(0xFF101A24)
val XSurfaceContainerLowDim = Color(0xFF1A242F)
val XSurfaceContainerDim = Color(0xFF1E2732)
val XSurfaceContainerHighDim = Color(0xFF263340)
val XSurfaceContainerHighestDim = Color(0xFF2C3A48)
val XTextDim = Color(0xFFF7F9F9)
val XTextSecondaryDim = Color(0xFF8B98A5)
val XOutlineDim = Color(0xFF6B7A88)
val XDividerDim = Color(0xFF38444D)
val XRedDim = Color(0xFFFF5C67)
val XBlueContainerDim = Color(0xFF0B3A55)
val XBlueOnContainerDim = Color(0xFFCFE9FB)
val XOnErrorDim = Color(0xFF3A0A0F)
val XTertiaryContainerDim = Color(0xFF4A0F28)
val XOnTertiaryContainerDim = Color(0xFFFBD3E2)
val XErrorContainerDim = Color(0xFF5C1319)
val XOnErrorContainerDim = Color(0xFFFBD3D6)

// M3E 炭灰（Charcoal）中性暗色表面与高对比三级文字阶梯
val M3eBackgroundCharcoal = Color(0xFF111318)
val M3eSurfaceContainerLowestCharcoal = Color(0xFF0C0E12)
val M3eSurfaceContainerLowCharcoal = Color(0xFF191C22)
val M3eSurfaceContainerCharcoal = Color(0xFF1E2128)
val M3eSurfaceContainerHighCharcoal = Color(0xFF282B33)
val M3eSurfaceContainerHighestCharcoal = Color(0xFF323640)
val M3eTextCharcoal = Color(0xFFF1F3F9)
val M3eTextSecondaryCharcoal = Color(0xFF939AA8)
val M3eOutlineCharcoal = Color(0xFF6B7280)
val M3eDividerCharcoal = Color(0xFF2D313B)

// 可选 OLED 纯黑档表面
val M3eBackgroundOled = Color(0xFF000000)
val M3eSurfaceContainerLowestOled = Color(0xFF000000)
val M3eSurfaceContainerLowOled = Color(0xFF0E1014)
val M3eSurfaceContainerOled = Color(0xFF15181E)
val M3eSurfaceContainerHighOled = Color(0xFF1F232B)
val M3eSurfaceContainerHighestOled = Color(0xFF282C36)
val M3eDividerOled = Color(0xFF242830)

// 二级预览正文高对比色（解决暗色摘要发闷灰字问题，对比度 > 11.4:1）
val M3eBodyTextLight = Color(0xFF2E3138)
val M3eBodyTextDark = Color(0xFFD7DCE6)
val M3eBodyTextOled = Color(0xFFDCE1EB)
