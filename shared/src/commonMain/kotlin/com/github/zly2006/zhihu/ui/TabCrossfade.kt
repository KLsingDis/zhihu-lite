/*
 * 这也 - 基于 Zhihu++ 的二次开发版本。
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

package com.github.zly2006.zhihu.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.pager.PagerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import com.github.zly2006.zhihu.theme.AppTokens
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlin.math.abs

/**
 * 底栏 tab 点击的独立 crossfade（E13-a，Q12=B）。
 *
 * 竞品取证（抽帧证据见 `docs/motion-e13-plan.md`）：X 五个窗口切换全部是约 200–300ms 的
 * crossfade、无空间位移。旧实现三件事叠加造成卡顿：`animateScrollToPage` 空间扫页、
 * `beyond=0` 逐页冷组合、`tabPagerFadeAlpha` 半透明残影。本实现改为：
 *
 * - **点击**：`scrollToPage` 瞬时落位，独立 200ms tween 驱动来源页淡出 / 目标页淡入；
 *   fade 期 `beyond=|from−to|` 预组合真实实例（滚动位置、懒加载状态不丢），
 *   `userScrollEnabled=false` 防手势打断叠放；逐页 `graphicsLayer` 的 `translationX`
 *   抵消 pager 布局偏移，来源页与目标页**原位叠放**，无空间位移。
 * - **横滑**：idle 态所有页 alpha=1，纯空间跟手，pager 原生手势与 snap 不变。
 * - **结束**：[TabCrossfadeMachine.completeTransition] 回收 `beyond=0`，
 *   常驻页实例数与改动前一致。
 *
 * 这版 foundation（1.12.2）没有 `PageTransition` API（E11-4 已取证两侧 jar），
 * crossfade 用 graphicsLayer 手动实现；状态机与动画驱动分离，纯逻辑可在 jvmTest 直接驱动。
 */
class TabCrossfadeMachine {
    /** 一次进行中的切换。[generation] 是同一性守卫：重入 / 取消后旧 transition 的写入一律失效。 */
    class Transition(
        val from: Int,
        val to: Int,
        val generation: Int,
    )

    /** 进行中的切换；null = idle（横滑或静止）。快照可观察，组合期读它驱动 beyond / userScrollEnabled。 */
    var current: Transition? by mutableStateOf(null)
        private set

    /** crossfade 进度 0→1。绘制期在 graphicsLayer 里读，动画帧只触发重绘、不触发重组。 */
    var progress: Float by mutableFloatStateOf(1f)
        private set

    private var nextGeneration = 0

    val isFading: Boolean get() = current != null

    /**
     * fade 期的预组合半径。
     *
     * 内存否决性结论（E4 基线，`docs/perf-baseline.md`：首帧 = 地板 9ms + 壳 4–6ms + 可见卡 × ~2ms）：
     * - 触发条件：仅点击 crossfade 期间（≤200ms）非零。相邻 tab 切换只预组合来源 / 目标两页真实实例，
     *   零额外页；隔 2+ tab 跳转瞬时预组合中间页，7 tab 全跨度最坏一次性组合全部页
     *   （每页首组合约 15–25ms），成本集中在 fade 起始帧，换取 fade 全程零冷组合。
     * - 回收：completeTransition / cancel 立即归 0，常驻只有当前页，内存不翻倍。
     * - 被否决的替代方案：常驻 `beyond≥1`。它让常驻页实例翻倍，且启动首帧多付一页
     *   「壳 + 可见卡」的组合成本（E4 量级同上），不得为「平滑」改回常驻预组合。
     */
    val beyondViewportPageCount: Int get() = current?.let { abs(it.from - it.to) } ?: 0

    /** 开启新切换；同页重选返回 null（no-op，回顶部由调用方独立路径处理），不打断进行中的 fade。 */
    fun beginTransition(from: Int, to: Int): Transition? {
        if (from == to) return null
        val transition = Transition(from, to, nextGeneration++)
        current = transition
        progress = 0f
        return transition
    }

    /** 推进进度；旧 transition（已被重入 / 取消替换）的写入返回 false 且不生效。 */
    fun advance(transition: Transition, progress: Float): Boolean {
        if (current !== transition) return false
        this.progress = progress.coerceIn(0f, 1f)
        return true
    }

    /** 正常结束：回收 beyond、恢复全不透明。旧 transition 的完成请求返回 false。 */
    fun completeTransition(transition: Transition): Boolean {
        if (current !== transition) return false
        progress = 1f
        current = null
        return true
    }

    /** 显式取消（配置变更 / 组合销毁）：任何进行中的 fade 立即失效，页面恢复 idle 排版。 */
    fun cancel() {
        current = null
        progress = 1f
    }

    /** 逐页 alpha：来源页 1−p、目标页 p、其余 0；idle 全 1（横滑纯空间，不淡化）。 */
    fun alphaFor(page: Int): Float {
        val transition = current ?: return 1f
        return when (page) {
            transition.from -> 1f - progress
            transition.to -> progress
            else -> 0f
        }
    }
}

/**
 * 动画驱动层：自持 Job + 同一性守卫，防重入竞态。
 *
 * 重入时序：[switchTo] 先 `beginTransition` 换新 transition，再 cancel 旧 Job；
 * 旧 Job 的清理只允许 cancel「自己那次」transition（`current === transition` 守卫），
 * 不会误清已开启的新 fade。
 */
@OptIn(ExperimentalFoundationApi::class)
class TabCrossfadeController(
    private val pagerState: PagerState,
    private val scope: CoroutineScope,
) {
    val machine = TabCrossfadeMachine()
    private var job: Job? = null

    /** 点击形态切换：先等一帧让 HorizontalPager 预组合来源/目标页，再瞬时落位并执行 200ms 独立 crossfade。 */
    fun switchTo(targetPage: Int) {
        val transition = machine.beginTransition(pagerState.currentPage, targetPage) ?: return
        job?.cancel()
        job = scope.launch {
            val progress = Animatable(0f)
            try {
                // 修复 Q-004：beginTransition 触发 beyondViewportPageCount 更新后，必须等一帧让
                // HorizontalPager 完成来源页与目标页的双页组合，否则同帧 scrollToPage 会直接切走未组合页。
                withFrameNanos { }
                // 等帧期间被新的 switchTo 顶替（current 已指向新 transition）或整体取消：
                // 这里不能动 machine，否则会误杀新一次 fade，直接安静退出。
                if (machine.current !== transition) return@launch
                pagerState.scrollToPage(targetPage)
                progress.animateTo(
                    targetValue = 1f,
                    animationSpec = tween(
                        durationMillis = AppTokens.motion.base,
                        easing = FastOutSlowInEasing,
                    ),
                ) {
                    machine.advance(transition, value)
                }
                machine.completeTransition(transition)
            } catch (cancellation: CancellationException) {
                if (machine.current === transition) machine.cancel()
                throw cancellation
            }
        }
    }

    /** 配置变更（tab 列表增减）：页索引可能已失效，取消进行中的 fade，校正由调用方瞬时完成。 */
    fun cancel() {
        job?.cancel()
        job = null
        machine.cancel()
    }
}

@Composable
@OptIn(ExperimentalFoundationApi::class)
fun rememberTabCrossfadeController(pagerState: PagerState): TabCrossfadeController {
    val scope = rememberCoroutineScope()
    return remember(pagerState, scope) { TabCrossfadeController(pagerState, scope) }
}
