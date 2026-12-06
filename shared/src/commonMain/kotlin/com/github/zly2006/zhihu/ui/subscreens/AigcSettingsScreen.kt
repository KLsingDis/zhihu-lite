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

package com.github.zly2006.zhihu.ui.subscreens

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.github.zly2006.zhihu.navigation.LocalNavigator
import com.github.zly2006.zhihu.platform.rememberSettingsStore
import com.github.zly2006.zhihu.ui.components.AppIconButton
import com.github.zly2006.zhihu.ui.components.AppLargeTopAppBar
import com.github.zly2006.zhihu.ui.components.AppScaffold
import com.github.zly2006.zhihu.ui.components.AppSegmentedChoice
import com.github.zly2006.zhihu.ui.components.AppSlider
import com.github.zly2006.zhihu.ui.components.SettingItem
import com.github.zly2006.zhihu.ui.components.SettingItemGroup
import com.github.zly2006.zhihu.ui.components.SettingItemWithSwitch
import com.github.zly2006.zhihu.ui.icons.AppIcons
import com.github.zly2006.zhihu.ui.icons.ArrowBack
import com.github.zly2006.zhihu.viewmodel.filter.AigcAction
import com.github.zly2006.zhihu.viewmodel.filter.AigcAuthorHitIndex
import com.github.zly2006.zhihu.viewmodel.filter.AigcScorer
import com.github.zly2006.zhihu.viewmodel.filter.AigcSettings
import com.github.zly2006.zhihu.viewmodel.filter.loadAigcAuthorHitIndex
import com.github.zly2006.zhihu.viewmodel.filter.putAigcSettings
import com.github.zly2006.zhihu.viewmodel.filter.saveAigcAuthorHitIndex
import com.github.zly2006.zhihu.viewmodel.filter.toAigcSettings
import kotlin.math.roundToInt

object AigcSettingsTestTags {
    const val ROOT = "aigcSettings:root"
    const val SCROLL = "aigcSettings:scroll"
    const val ENABLED = "aigcSettings:enabled"
    const val SUSPECT_SLIDER = "aigcSettings:suspectSlider"
    const val HIGH_SLIDER = "aigcSettings:highSlider"
    const val AUTHOR_RESET = "aigcSettings:resetAuthorHits"
}

/**
 * 端侧 AIGC 识别设置页。
 *
 * 三个可调项的顺序刻意固定为「开关 → 阈值 → 处理方式」：
 * 先决定要不要跑，再决定多敏感，最后才决定命中后怎么处置。
 * 默认关闭且处理方式默认「仅标记」，避免用户误以为客户端能替平台做处罚。
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun AigcSettingsScreen() {
    val navigator = LocalNavigator.current
    val settings = rememberSettingsStore()
    val scrollState = rememberScrollState()
    val scrollBehavior = TopAppBarDefaults.exitUntilCollapsedScrollBehavior()

    var current by remember { mutableStateOf(settings.toAigcSettings()) }
    var authorHitCount by remember {
        mutableStateOf(settings.loadAigcAuthorHitIndex().hits.size)
    }
    val persist: (AigcSettings) -> Unit = { updated ->
        current = updated
        settings.putAigcSettings(updated)
    }

    AppScaffold(
        modifier = Modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.surfaceContainer,
        topBar = {
            AppLargeTopAppBar(
                title = { Text("AIGC 内容识别") },
                navigationIcon = {
                    AppIconButton(
                        onClick = navigator.onNavigateBack,
                        colors = IconButtonDefaults.iconButtonColors(
                            containerColor = MaterialTheme.colorScheme.surfaceVariant,
                            contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                        ),
                    ) {
                        Icon(AppIcons.ArrowBack, contentDescription = "返回")
                    }
                },
                scrollBehavior = scrollBehavior,
                colors = TopAppBarDefaults.topAppBarColors().copy(
                    containerColor = MaterialTheme.colorScheme.surfaceContainer,
                    scrolledContainerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                ),
            )
        },
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(scrollState)
                .testTag(AigcSettingsTestTags.SCROLL)
                .padding(innerPadding)
                .padding(vertical = 16.dp),
        ) {
            SettingItemGroup(
                title = "识别开关",
                footer = {
                    Text(
                        text = "识别完全在本机按文本特征完成，不联网、不调用云端模型。规则法存在误伤，" +
                            "因此默认关闭；开关切换后需要重新加载列表才会重新判定。",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                    )
                },
            ) {
                SettingItemWithSwitch(
                    modifier = Modifier.testTag(AigcSettingsTestTags.ENABLED),
                    title = { Text("识别疑似 AIGC 内容") },
                    description = { Text("在信息流卡片上标记疑似由 AI 生成的回答和文章") },
                    checked = current.enabled,
                    onCheckedChange = { enabled -> persist(current.copy(enabled = enabled)) },
                )
            }

            SettingItemGroup(title = "判定阈值") {
                ThresholdRow(
                    tag = AigcSettingsTestTags.SUSPECT_SLIDER,
                    label = "疑似阈值",
                    description = "得分达到该值即标记为「疑似 AIGC」",
                    value = current.suspectThreshold,
                    valueRange = AigcSettings.MIN_THRESHOLD.toFloat()..AigcSettings.MAX_THRESHOLD.toFloat(),
                    enabled = current.enabled,
                    onValueChange = { value ->
                        // 两档阈值必须保持至少 0.05 的间距，否则「高度疑似」永远追不上「疑似」。
                        val suspect = value.toDouble().coerceAtMost(current.highThreshold - 0.05)
                        persist(current.copy(suspectThreshold = suspect))
                    },
                )
                ThresholdRow(
                    tag = AigcSettingsTestTags.HIGH_SLIDER,
                    label = "高度疑似阈值",
                    description = "得分达到该值才升级为「高度疑似 AIGC」",
                    value = current.highThreshold,
                    valueRange = AigcSettings.MIN_THRESHOLD.toFloat()..AigcSettings.MAX_THRESHOLD.toFloat(),
                    enabled = current.enabled,
                    onValueChange = { value ->
                        val high = value.toDouble().coerceAtLeast(current.suspectThreshold + 0.05)
                        persist(current.copy(highThreshold = high))
                    },
                )
            }

            SettingItemGroup(
                title = "命中后的处理",
                footer = {
                    Text(
                        text = "降权与隐藏只影响本机列表；关闭开关后内容恢复原样，已隐藏的条目需要重新加载列表才会回来。",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                    )
                },
            ) {
                Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)) {
                    AppSegmentedChoice(
                        options = AigcAction.entries.map { it to it.label },
                        selected = current.action,
                        onSelect = { action -> persist(current.copy(action = action)) },
                        enabled = current.enabled,
                        tagFor = { "aigcSettings:action:${it.key}" },
                    )
                    Text(
                        text = current.action.description,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(top = 8.dp),
                    )
                }
            }

            SettingItemGroup(title = "作者命中记录") {
                SettingItem(
                    title = { Text("已记录 $authorHitCount 位作者") },
                    description = {
                        Text(
                            "同一作者累计命中 ${AigcAuthorHitIndex.HITS_FOR_PENALTY} 条后，" +
                                "其其它内容在「标记并降权」模式下一起后移。记录只存内容 ID，不存正文。",
                        )
                    },
                )
                SettingItem(
                    modifier = Modifier.testTag(AigcSettingsTestTags.AUTHOR_RESET),
                    title = { Text("清空作者命中记录") },
                    description = { Text("清空后，作者的累计命中重新计数") },
                    enabled = authorHitCount > 0,
                    onClick = {
                        settings.saveAigcAuthorHitIndex(AigcAuthorHitIndex.EMPTY)
                        authorHitCount = 0
                    },
                )
            }

            SettingItemGroup(
                title = "判定依据",
                footer = {
                    Text(
                        text = "规则只统计文本表面特征，不理解语义。专业领域的高密度术语、翻译腔、以及刻意口语化的 AI 文本都可能误判；" +
                            "短于 ${AigcScorer.MIN_TEXT_LENGTH} 字的内容直接跳过，避免误伤短评。",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                    )
                },
            ) {
                FeatureLine("营销词与催互动话术", "如「赋能」「闭环」「建议收藏」「点赞关注」的密度")
                FeatureLine("模板化开头/结尾", "如「在当今社会」「随着……的发展」「综上所述」「希望本文对你有所帮助」")
                FeatureLine("段落均匀度", "多段落长度高度一致时更像批量生成")
                FeatureLine("空泛排比", "「不仅……而且」「首先……其次……最后」等套话的堆叠")
                FeatureLine("细节密度", "数字、单位、书名、英文词越少，越缺少真实经验感")
            }
        }
    }
}

@Composable
private fun ThresholdRow(
    tag: String,
    label: String,
    description: String,
    value: Double,
    valueRange: ClosedFloatingPointRange<Float>,
    enabled: Boolean,
    onValueChange: (Float) -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .testTag(tag)
            .padding(horizontal = 16.dp, vertical = 12.dp),
    ) {
        Text(
            text = "$label：${(value * 100).roundToInt()}%",
            style = MaterialTheme.typography.bodyLarge,
            color = if (enabled) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text(
            text = description,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        AppSlider(
            value = value.toFloat(),
            onValueChange = onValueChange,
            modifier = Modifier.padding(top = 4.dp),
            enabled = enabled,
            valueRange = valueRange,
        )
    }
}

@Composable
private fun FeatureLine(title: String, description: String) {
    Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) {
        Text(
            text = title,
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurface,
        )
        Text(
            text = description,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}
