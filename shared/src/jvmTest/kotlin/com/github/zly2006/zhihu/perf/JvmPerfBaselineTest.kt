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

package com.github.zly2006.zhihu.perf

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Text
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import com.fleeksoft.ksoup.Ksoup
import com.github.zly2006.zhihu.data.FeedDisplayItem
import com.github.zly2006.zhihu.markdown.htmlToMdAst
import com.github.zly2006.zhihu.navigation.LocalNavigator
import com.github.zly2006.zhihu.navigation.Navigator
import com.github.zly2006.zhihu.theme.ThemeManager
import com.github.zly2006.zhihu.theme.ThemeMode
import com.github.zly2006.zhihu.theme.ThemeSnapshot
import com.github.zly2006.zhihu.theme.ZhihuTheme
import com.github.zly2006.zhihu.ui.LocalSelectedContentDestination
import com.github.zly2006.zhihu.ui.components.AppMainNavigationBar
import com.github.zly2006.zhihu.ui.components.AppNavigationItem
import com.github.zly2006.zhihu.ui.components.FeedCard
import com.github.zly2006.zhihu.ui.components.FeedTopBar
import com.github.zly2006.zhihu.ui.decodeFeedStartupSnapshot
import com.github.zly2006.zhihu.ui.encodeFeedStartupSnapshot
import com.github.zly2006.zhihu.ui.icons.AppIcons
import com.github.zly2006.zhihu.ui.icons.Home
import com.github.zly2006.zhihu.util.parseEmphasizedHtmlText
import java.io.File
import kotlin.test.Test

/**
 * JVM 侧性能基线。用固定输入测三个阶段，结果只对这台机器与这份输入成立。
 *
 * 默认跳过（`JVM_PERF_BASELINE=1` 才跑），因为它测的是耗时而不是正确性，
 * 混进日常 `jvmTest` 会拖慢门禁并放大 CI 抖动。数据记在 `docs/perf-baseline.md`。
 *
 * M3 对照必须留着：本基线测的就是「M3 NavigationBar + NavigationBarItem」与
 * AppMainNavigationBar 的成本差，迁到自有组件会让对照组消失。
 */
class JvmPerfBaselineTest {
    private fun enabled() = System.getenv("JVM_PERF_BASELINE") == "1"

    @Test
    fun startupSnapshotDecode() {
        if (!enabled()) return
        val items = sampleFeedItems(10)
        val serialized = requireNotNull(encodeSnapshot(items)) { "snapshot encode failed" }

        repeat(30) { decodeSnapshot(serialized) }
        val samples = measureMillis(50) { decodeSnapshot(serialized) }
        report("startup_snapshot_decode", samples, "chars=${serialized.length} items=${items.size}")
        require(decodeSnapshot(serialized).size == items.size) { "decode returned wrong item count" }
    }

    @Test
    fun htmlToMarkdownAst() {
        if (!enabled()) return
        val html = File("../app/src/androidTest/assets/issue-495-answer.html").readText()

        repeat(3) { astOf(html, it) }
        val samples = measureMillis(21) { iteration -> astOf(html, iteration) }
        report("markdown_html_to_ast", samples, "htmlChars=${html.length}")

        // 拆分：Ksoup 建树 vs 我们自己的节点转换。
        repeat(3) { Ksoup.parseBodyFragment("$html<!-- ksoup -->") }
        val ksoupSamples = measureMillis(21) { iteration ->
            Ksoup.parseBodyFragment("$html<!-- ksoup-$iteration -->")
        }
        report("markdown_html_ksoup_only", ksoupSamples, "htmlChars=${html.length}")
    }

    @Test
    fun feedFirstFrame() {
        if (!enabled()) return
        val items = sampleFeedItems(10)

        repeat(3) { renderFeed(items, it) }
        val samples = measureMillis(9) { iteration -> renderFeed(items, iteration) }
        report("feed_first_frame", samples, "cards=${items.size} sizePx=390x768")
    }

    /**
     * 阶段拆分：首帧到底花在哪。
     *
     * 主题加载在真机只在启动时发生一次，不该按帧计价，所以这里把它单独测，并让后面的
     * 渲染样本在主题已加载的前提下跑。卡片数 0/1/5/10 用来算单卡边际成本——LazyColumn
     * 只组合可见项，卡数超过一屏后成本应当收敛，不收敛说明有全量组合。
     */
    @Test
    fun feedFirstFramePhases() {
        if (!enabled()) return

        val themeSamples = measureMillis(20) { iteration ->
            ThemeManager.load(ThemeSnapshot(themeMode = if (iteration % 2 == 0) ThemeMode.LIGHT else ThemeMode.DARK, useDynamicColor = false))
        }
        report("phase_theme_load", themeSamples, "mode=light/dark")

        ThemeManager.load(ThemeSnapshot(themeMode = ThemeMode.LIGHT, useDynamicColor = false))

        val emptySamples = measureMillis(9) { iteration -> renderShell(topBar = false, navBar = false, iteration = iteration) }
        report("phase_empty_scene", emptySamples, "sizePx=390x768")

        val topBarSamples = measureMillis(9) { iteration -> renderShell(topBar = true, navBar = false, iteration = iteration) }
        report("phase_shell_topbar", topBarSamples, "topBar only")

        val navBarSamples = measureMillis(9) { iteration -> renderShell(topBar = false, navBar = true, iteration = iteration) }
        report("phase_shell_navbar", navBarSamples, "navBar only")

        val shellSamples = measureMillis(9) { iteration -> renderShell(topBar = true, navBar = true, iteration = iteration) }
        report("phase_shell_full", shellSamples, "topBar+navBar")

        listOf(1, 5, 10, 20).forEach { count ->
            repeat(2) { iteration -> renderShell(topBar = true, navBar = true, cardCount = count, iteration = iteration) }
            val samples = measureMillis(9) { iteration -> renderShell(topBar = true, navBar = true, cardCount = count, iteration = iteration) }
            report("phase_feed_cards", samples, "cards=$count")
        }

        // 卡片内部再拆一刀：同样的容器、同样的行结构，只是不做文字排版。
        val textlessSamples = measureMillis(9) { iteration ->
            renderShell(topBar = true, navBar = true, cardCount = 5, textless = true, iteration = iteration)
        }
        report("phase_cards_textless", textlessSamples, "cards=5 no text")

        // 纯解析成本（不排版）：10 张卡 × 标题 + 摘要，看它在整帧里占多少。
        val title = "为什么年轻人开始重新喜欢上纸质书，而不是继续刷短视频？"
        val summary = "<em>短视频刷久了会有一种疲惫感</em>，翻书反而像一种主动的休息。上周去书店待了一下午，发现同龄人比想象中多，" +
            "而且大家买的书偏向散文和科普。&quot;信息密度&quot;这个词被提到很多次，和算法推荐给人的感觉正好相反。"
        val parseSamples = measureMillis(30) {
            repeat(10) {
                parseEmphasizedHtmlText(title, Color.Black)
                parseEmphasizedHtmlText(summary, Color.Black)
            }
        }
        report("phase_card_text_parse", parseSamples, "cards=10 title=$title+summary=${summary.length}")
    }

    /**
     * 底栏成本对比：同样是 5 个 tab，M3 原生 `NavigationBarItem` 与我们的
     * `AppMainNavigationBar`（图标槽里多一层 `Crossfade`）差多少。
     */
    @Test
    fun navBarCost() {
        if (!enabled()) return
        val labels = listOf("首页", "关注", "热榜", "消息", "我的")

        repeat(2) { renderNavBar(useAppComponent = false, labels = labels) }
        val m3Samples = measureMillis(9) { renderNavBar(useAppComponent = false, labels = labels) }
        report("navbar_m3_items5", m3Samples, "items=5")

        repeat(2) { renderNavBar(useAppComponent = true, labels = labels) }
        val appSamples = measureMillis(9) { renderNavBar(useAppComponent = true, labels = labels) }
        report("navbar_app_items5", appSamples, "items=5")
    }

    private fun renderNavBar(
        useAppComponent: Boolean,
        labels: List<String>,
    ) {
        val scene = ImageComposeScene(width = 390, height = 768, density = Density(1f)) {
            ZhihuTheme {
                Column(modifier = Modifier.fillMaxSize()) {
                    Spacer(modifier = Modifier.weight(1f))
                    if (useAppComponent) {
                        AppMainNavigationBar(
                            items = labels.mapIndexed { index, label ->
                                AppNavigationItem(
                                    label = label,
                                    icon = AppIcons.Home,
                                    selected = index == 0,
                                    tag = "nav_tab_$index",
                                    onClick = {},
                                )
                            },
                            bottomPadding = 0.dp,
                        )
                    } else {
                        NavigationBar {
                            labels.forEachIndexed { index, label ->
                                NavigationBarItem(
                                    selected = index == 0,
                                    onClick = {},
                                    icon = { Icon(AppIcons.Home, contentDescription = null) },
                                    label = { Text(label) },
                                )
                            }
                        }
                    }
                }
            }
        }
        scene.render()
        scene.close()
    }

    /**
     * 主题由调用方预先加载；这里只计「组合 → 测量 → 布局 → 绘制」。
     */
    private fun renderShell(
        topBar: Boolean,
        navBar: Boolean,
        cardCount: Int = 0,
        textless: Boolean = false,
        iteration: Int,
    ) {
        val items = if (textless) blankFeedItems(cardCount) else sampleFeedItems(cardCount)
        val scene = ImageComposeScene(width = 390, height = 768, density = Density(1f)) {
            ZhihuTheme {
                CompositionLocalProvider(
                    LocalNavigator provides Navigator(onNavigate = {}, onNavigateBack = {}),
                    LocalSelectedContentDestination provides null,
                ) {
                    if (!topBar && !navBar && cardCount == 0) {
                        Text(text = "empty $iteration")
                    } else {
                        Column(modifier = Modifier.fillMaxSize()) {
                            if (topBar) FeedTopBar(title = "首页 $iteration")
                            LazyColumn(modifier = Modifier.weight(1f)) {
                                itemsIndexed(items, key = { index, item -> "$iteration-${item.stableKey}-$index" }) { _, item ->
                                    FeedCard(item = item)
                                }
                            }
                            if (navBar) {
                                AppMainNavigationBar(
                                    items = listOf(
                                        AppNavigationItem(
                                            label = "首页",
                                            icon = AppIcons.Home,
                                            selected = true,
                                            tag = "nav_tab_home",
                                            onClick = {},
                                        ),
                                    ),
                                    bottomPadding = 0.dp,
                                )
                            }
                        }
                    }
                }
            }
        }
        scene.render()
        scene.close()
    }

    private fun astOf(
        html: String,
        iteration: Int,
    ) {
        htmlToMdAst("$html<!-- sample-$iteration -->")
    }

    private fun encodeSnapshot(items: List<FeedDisplayItem>): String? =
        encodeFeedStartupSnapshot(items, savedAtEpochMillis = 1)

    private fun decodeSnapshot(serialized: String): List<FeedDisplayItem> =
        decodeFeedStartupSnapshot(serialized).items

    /**
     * 用 [ImageComposeScene] 走一遍「组合 → 测量 → 布局 → 绘制」，比 `runComposeUiTest`
     * 干净：每个样本一个全新场景，没有测试框架的单次 setContent 限制。
     */
    private fun renderFeed(
        items: List<FeedDisplayItem>,
        iteration: Int,
    ) {
        ThemeManager.load(ThemeSnapshot(themeMode = ThemeMode.LIGHT, useDynamicColor = false))
        val scene = ImageComposeScene(width = 390, height = 768, density = Density(1f)) {
            ZhihuTheme {
                CompositionLocalProvider(
                    LocalNavigator provides Navigator(onNavigate = {}, onNavigateBack = {}),
                    LocalSelectedContentDestination provides null,
                ) {
                    Column(modifier = Modifier.fillMaxSize()) {
                        FeedTopBar(title = "首页 $iteration")
                        LazyColumn(modifier = Modifier.weight(1f)) {
                            itemsIndexed(items, key = { index, item -> "$iteration-${item.stableKey}-$index" }) { _, item ->
                                FeedCard(item = item)
                            }
                        }
                        AppMainNavigationBar(
                            items = listOf(
                                AppNavigationItem(
                                    label = "首页",
                                    icon = AppIcons.Home,
                                    selected = true,
                                    tag = "nav_tab_home",
                                    onClick = {},
                                ),
                            ),
                            bottomPadding = 0.dp,
                        )
                    }
                }
            }
        }
        scene.render()
        scene.close()
    }

    private fun sampleFeedItems(count: Int): List<FeedDisplayItem> = List(count) { index ->
        FeedDisplayItem(
            title = "第 ${index + 1} 条：为什么年轻人开始重新喜欢上纸质书？",
            summary = "短视频刷久了会有一种疲惫感，翻书反而像一种主动的休息。上周去书店待了一下午，发现同龄人比想象中多。",
            details = "1.2 万赞同 · 860 评论",
            feed = null,
            authorName = "样本作者 ${index + 1}",
            avatarSrc = null,
        )
    }

    /** 与 [sampleFeedItems] 同结构但不含文字，用来把「文字排版」从「容器绘制」里剥出来。 */
    private fun blankFeedItems(count: Int): List<FeedDisplayItem> = List(count) { index ->
        FeedDisplayItem(
            title = "",
            summary = "",
            details = "",
            feed = null,
            authorName = null,
            avatarSrc = null,
        )
    }

    private fun measureMillis(
        samples: Int,
        block: (Int) -> Unit,
    ): List<Double> = List(samples) { iteration ->
        val startedAt = System.nanoTime()
        block(iteration)
        (System.nanoTime() - startedAt) / 1_000_000.0
    }

    private fun report(
        name: String,
        samples: List<Double>,
        extra: String,
    ) {
        val sorted = samples.sorted()
        val median = sorted[sorted.size / 2]
        val p90 = sorted[(sorted.size * 0.9).toInt().coerceAtMost(sorted.size - 1)]
        println(
            "PERF $name medianMs=%.3f p90Ms=%.3f minMs=%.3f maxMs=%.3f n=%d %s"
                .format(median, p90, sorted.first(), sorted.last(), sorted.size, extra),
        )
    }
}
