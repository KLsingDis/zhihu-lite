/*
 * 知乎轻阅 - 基于 Zhihu++ 的二次开发版本。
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

package com.klsing.zhihu.benchmark

import androidx.benchmark.macro.CompilationMode
import androidx.benchmark.macro.FrameTimingMetric
import androidx.benchmark.macro.StartupMode
import androidx.benchmark.macro.junit4.MacrobenchmarkRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.uiautomator.By
import androidx.test.uiautomator.Direction
import androidx.test.uiautomator.Until
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * 信息流滚动帧耗时基线（E4）。需要 API 29+ 设备；本机无设备，模块只保证编译就绪。
 *
 * 用 [CompilationMode.Full]（全量 AOT）逼近有 Baseline Profile 的稳态表现；
 * 没有 Profile 时若用 None，JIT 会让帧耗时系统性偏高，失去对照价值。
 *
 * 信息流容器靠 `By.scrollable(true)` 定位——Compose 的 testTag 默认不进
 * UiAutomator 的 resource-id，不依赖具体 testTag 更稳；若首屏出现多个可滚动
 * 容器，取第一个即可，真机调参时再收紧。
 */
@RunWith(AndroidJUnit4::class)
class FeedScrollBenchmark {
    @get:Rule
    val benchmarkRule = MacrobenchmarkRule()

    @Test
    fun feedScroll() =
        benchmarkRule.measureRepeated(
            packageName = StartupBenchmark.TARGET_PACKAGE,
            metrics = listOf(FrameTimingMetric()),
            iterations = 5,
            startupMode = StartupMode.WARM,
            compilationMode = CompilationMode.Full(),
            setupBlock = {
                pressHome()
                startActivityAndWait()
                // 等首屏信息流出现，最多 10s；超时让用例失败并保留现场
                device.wait(Until.hasObject(By.scrollable(true)), 10_000)
            },
        ) {
            val feed =
                device.findObject(By.scrollable(true))
                    ?: error("找不到可滚动的信息流容器")
            feed.setGestureMargin(device.displayWidth / 5)
            repeat(5) {
                feed.fling(Direction.DOWN)
                device.waitForIdle()
            }
            repeat(2) {
                feed.fling(Direction.UP)
                device.waitForIdle()
            }
        }
}
