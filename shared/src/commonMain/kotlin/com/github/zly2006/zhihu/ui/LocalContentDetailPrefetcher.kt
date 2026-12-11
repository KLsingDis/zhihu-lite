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
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE. See the
 * GNU Affero General Public License for more details.
 *
 * You should have received a copy of the GNU Affero General Public License
 * along with this program. If not, see <https://www.gnu.org/licenses/>.
 */

package com.github.zly2006.zhihu.ui

import androidx.compose.runtime.staticCompositionLocalOf
import com.github.zly2006.zhihu.navigation.NavDestination

/**
 * 卡片按下即预取详情正文（E12-4）。
 *
 * 详情页 `loadArticle` 走同一个 `ContentDetailCache`，会 join 这里发起的 in-flight 请求，
 * 把「列表摘要 → 完整正文」的替换提前到页面转场期间，减少进入正文后的高度重排。
 * 平台没有提供实现时（桌面 / macOS / 测试宿主）保持 null，行为与之前完全一致。
 */
val LocalContentDetailPrefetcher = staticCompositionLocalOf<((NavDestination) -> Unit)?> { null }
