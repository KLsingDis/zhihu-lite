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

package com.github.zly2006.zhihu.util

import coil3.ImageLoader
import coil3.PlatformContext
import coil3.request.crossfade

/**
 * 三端统一的图片加载器基线：crossfade 渐入，避免列表缩略图与 markdown 配图从占位到真图硬切。
 *
 * Android 入口在此基线上叠加内存/磁盘缓存参数（见 MainActivity）；桌面 / macOS 入口
 * 以 `PlatformContext.INSTANCE` 调本函数并注册 `SingletonImageLoader`。
 * 网络引擎由各平台 source set 提供（coil-network-ktor3 系列），commonMain 不绑定引擎。
 */
fun appImageLoaderBuilder(context: PlatformContext): ImageLoader.Builder =
    ImageLoader
        .Builder(context)
        .crossfade(true)
