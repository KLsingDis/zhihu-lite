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

package com.github.zly2006.zhihu.desktop

import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Window
import androidx.compose.ui.window.application
import androidx.compose.ui.window.rememberWindowState
import coil3.PlatformContext
import coil3.SingletonImageLoader
import com.github.zly2006.zhihu.theme.ZhihuTheme
import com.github.zly2006.zhihu.ui.DesktopZhihuMain
import com.github.zly2006.zhihu.util.appImageLoaderBuilder

fun main() {
    System.setProperty("java.awt.im.style", "below-the-spot")
    // 与 Android 入口对称：统一 crossfade 渐入基线（util/AppImageLoader.kt）。
    SingletonImageLoader.setSafe {
        appImageLoaderBuilder(PlatformContext.INSTANCE).build()
    }
    application {
        Window(
            onCloseRequest = ::exitApplication,
            title = "知乎lite",
            // 桌面首启按 1280×800 展示双栏；会话内仍可自由缩放，跨会话记忆归 P2。
            state = rememberWindowState(width = 1280.dp, height = 800.dp),
            icon = painterResource("desktop-icon.png"),
        ) {
            ZhihuTheme {
                DesktopZhihuMain()
            }
        }
    }
}
