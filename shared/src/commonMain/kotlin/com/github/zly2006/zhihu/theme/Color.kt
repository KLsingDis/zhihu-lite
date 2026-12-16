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
 * 「这也」身份色与语义色。
 *
 * 完整色板（primary/secondary/tertiary/中性灰阶全族）由品牌蓝种子经 tonal 派生，
 * 见 Palette.kt（tools/gen_palette.mjs 生成）。这里只保留两类手写常量：
 * 种子本身，与不跟随种子 / 动态取色的状态语义色。
 */

/** 品牌蓝种子（用户裁决「蓝色保持不变」）。亮色 primary 钉死此值，其余角色由它派生。 */
val BrandBlue = Color(0xFF1D9BF0)

// 语义色：与主题种子色无关，亮暗同一色值，只表达状态。

/** 成功 / 进行中，例如朗读。 */
val AppSuccess = Color(0xFF00BA7C)

/** 收藏、警告一类需要独立于主色的暖色强调。 */
val AppWarning = Color(0xFFFF7A00)

/** 删除、危险操作。 */
val AppDanger = Color(0xFFF4212E)

/** 「喜欢」粉，只用于喜欢语义（AppTokens.semantic.like）。 */
val AppLike = Color(0xFFF91880)

// 二级预览正文高对比色（解决暗色摘要发闷灰字问题，对比度 > 11.4:1）。
// 不进 ColorScheme：它表达「预览正文」这一语义层，由主题根经 LocalBodyTextColor 下发。
val BodyTextLight = Color(0xFF2E3138)
val BodyTextDark = Color(0xFFD7DCE6)
val BodyTextOled = Color(0xFFDCE1EB)

// 帖子操作行亮色专用色组（1.2.2 已发布视觉，深色走主题角色）。
val ArticleActionPageBackgroundLight = Color(0xFFF5F7FA)
val ArticleActionPillBackgroundLight = Color(0xFFE0EDFF)
val ArticleActionContentLight = Color(0xFF154066)
