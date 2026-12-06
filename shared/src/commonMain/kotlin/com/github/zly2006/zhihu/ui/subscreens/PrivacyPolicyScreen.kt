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

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.github.zly2006.zhihu.navigation.LocalNavigator
import com.github.zly2006.zhihu.ui.components.AppCard
import com.github.zly2006.zhihu.ui.components.AppIconButton
import com.github.zly2006.zhihu.ui.components.AppLargeTopAppBar
import com.github.zly2006.zhihu.ui.components.AppScaffold
import com.github.zly2006.zhihu.ui.icons.AppIcons
import com.github.zly2006.zhihu.ui.icons.ArrowBack

object PrivacyPolicyTestTags {
    const val ROOT = "privacyPolicy:root"
    const val SCROLL = "privacyPolicy:scroll"
}

/**
 * 一条隐私政策条款：[paragraphs] 按顺序渲染，每个元素一段。
 */
internal data class PrivacyPolicySection(
    val title: String,
    val paragraphs: List<String>,
)

/**
 * 隐私政策正文。
 *
 * 这里是 App 内唯一的事实来源，与仓库根目录的 `PRIVACY.md` 必须保持一致；
 * 改任意一处都要同步另一处，否则用户看到的条款和仓库里的对外声明会对不上。
 */
internal val privacyPolicySections: List<PrivacyPolicySection> = listOf(
    PrivacyPolicySection(
        title = "这份政策管什么",
        paragraphs = listOf(
            "「这也」是基于 Zhihu++ 二次开发的开源第三方知乎客户端（AGPL-3.0-only），不是知乎官方产品。",
            "本应用没有运营方服务器，没有账号体系，不收集你的个人数据用于统计、广告或画像。" +
                "本页与仓库根目录的 PRIVACY.md 内容一致。",
        ),
    ),
    PrivacyPolicySection(
        title = "我们不做的事",
        paragraphs = listOf(
            "· 不接入统计、广告或第三方崩溃监控 SDK，也没有自动上传使用记录、崩溃日志的链路。",
            "· 不建立用户画像，不做跨应用追踪，不读写其它应用的数据。",
            "· 不出售、出租或共享本机数据，不在后台自动上传浏览记录。",
        ),
    ),
    PrivacyPolicySection(
        title = "只保存在本机的数据",
        paragraphs = listOf(
            "· 知乎登录凭据（Cookie）与已保存账号：用于免重复登录与多账号切换。",
            "· 浏览历史、阅读进度与打开记录：用于本地历史与推荐排序。",
            "· 屏蔽规则、「不感兴趣」记录、推荐偏好、AIGC 判定设置：用于内容过滤与排序。",
            "· 界面设置（明暗、字号、动效等）：用于恢复你的偏好。",
            "· 你主动导出的备份文件：保存在你选择的位置。",
            "以上数据都在应用私有存储里，不会离开设备，除非你主动导出、分享或开启 AIGC 标记。" +
                "卸载应用或在系统设置中「清除数据」会删除全部本地数据，已导出的文件需要你自行删除。",
        ),
    ),
    PrivacyPolicySection(
        title = "联网请求去向",
        paragraphs = listOf(
            "所有请求由你的设备直接发出，不经过本项目的中转服务器：",
            "1. 知乎官方接口（*.zhihu.com）：读取内容，以及你触发的登录、点赞、收藏、评论等写操作。" +
                "登录凭据只发给知乎，其处理规则适用知乎自身的隐私政策。",
            "2. 图片与媒体 CDN：加载正文图片、头像、视频封面。",
            "3. GitHub API（api.github.com/repos/KLsingDis/zhihu-lite）：「检查更新」读取 Release 信息。" +
                "若你在设置里填了 GitHub Token，它只保存在本机且只用于该请求。",
            "4. NLP 模型下载（仅完整版，且需你在「屏蔽管理 → NLP 智能屏蔽」点「加载模型」）：" +
                "从 huggingface.co 下载 text2vec-base-chinese 的 ONNX 模型与 tokenizer 文件；" +
                "只有模型文件的下载请求，不会上传你的内容或账号信息。",
            "5. AIGC 标记服务（默认关闭）：只在你自己开启后使用，见下一节。",
        ),
    ),
    PrivacyPolicySection(
        title = "可选的 AIGC 标记（默认关闭）",
        paragraphs = listOf(
            "在「设置 → 系统与更新 → 启用 AIGC 标记」中开启后，当你查看内容的标记状态、主动标记某篇内容、" +
                "或为已读内容累计标记积分时，本应用会把下列数据发送到 aigc-vote.ai.fintechedu.cn：",
            "· 内容 ID、内容类型、标题、正文 HTML、内容更新时间。",
            "· 作者标识的哈希值（不发送作者明文 ID）。",
            "· 你的知乎公开身份：用户 ID、昵称、主页 token、头像 URL。",
            "· 阅读证据（打开时间、前台停留时长、最大滚动比例）与匿名客户端 ID。",
            "「设置 → 推荐过滤 → AIGC 内容识别」里的端侧打分只在本机按文本特征计算，不联网、不上传任何数据。" +
                "上传的数据只用于汇总标记结果与计算积分，不用于广告或向你推荐内容；" +
                "关闭该开关后相关请求会全部停止，也不会补发此前未发送的记录。" +
                "该服务由第三方运营，已提交记录的删除需向该服务方提出。",
        ),
    ),
    PrivacyPolicySection(
        title = "权限说明",
        paragraphs = listOf(
            "· 网络、网络状态、Wi-Fi 状态：访问知乎与检查更新。",
            "· 相机：扫描二维码登录。",
            "· 存储 / 读取图片：保存图片、导出与导入备份。",
            "· 安装未知应用：下载并安装本应用的更新包。",
            "· 震动、前台服务、唤醒锁：朗读与后台播放的提示与保活。",
            "拒绝上述权限只会影响对应功能，不影响其余页面使用。",
        ),
    ),
    PrivacyPolicySection(
        title = "第三方内容与未成年人",
        paragraphs = listOf(
            "知乎的正文、评论、图片、视频等著作权归原作者或知乎所有；本应用只做展示与本地过滤，" +
                "不对第三方页面的数据处理负责。",
            "本应用不面向 14 周岁以下儿童单独提供服务。本应用自身不收集个人信息，" +
                "监护人如需清除未成年人使用产生的本机数据，卸载应用或清除应用数据即可。",
        ),
    ),
    PrivacyPolicySection(
        title = "政策变更与联系方式",
        paragraphs = listOf(
            "政策更新会提交在本仓库的 PRIVACY.md 与 App 内本页，并随版本发布；" +
                "涉及上传范围、第三方的重大变更会在更新说明中单独提示。",
            "唯一反馈渠道：GitHub Issues（KLsingDis/zhihu-lite）。" +
                "本应用不设邮箱、客服或工单系统，请勿相信其它渠道以本应用名义索取个人信息。",
        ),
    ),
)

/**
 * 隐私政策页。
 *
 * 全文离线渲染，不依赖外部托管；入口在「关于 → 隐私政策」，也可从设置搜索直达。
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun PrivacyPolicyScreen() {
    val navigator = LocalNavigator.current
    val scrollState = rememberScrollState()
    val scrollBehavior = TopAppBarDefaults.exitUntilCollapsedScrollBehavior()

    AppScaffold(
        modifier = Modifier
            .fillMaxSize()
            .nestedScroll(scrollBehavior.nestedScrollConnection)
            .testTag(PrivacyPolicyTestTags.ROOT),
        containerColor = MaterialTheme.colorScheme.surfaceContainer,
        topBar = {
            AppLargeTopAppBar(
                title = { Text("隐私政策") },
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
                .testTag(PrivacyPolicyTestTags.SCROLL)
                .padding(
                    PaddingValues(
                        start = 16.dp,
                        end = 16.dp,
                        top = innerPadding.calculateTopPadding() + 16.dp,
                        bottom = innerPadding.calculateBottomPadding() + 16.dp,
                    ),
                ),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(
                text = "生效日期：2026-12-06 · 适用版本：1.0.0 及以后",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            privacyPolicySections.forEach { section ->
                PrivacyPolicySectionCard(section)
            }
        }
    }
}

@Composable
private fun PrivacyPolicySectionCard(section: PrivacyPolicySection) {
    AppCard(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        ),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(
                text = section.title,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
            )
            section.paragraphs.forEach { paragraph ->
                Text(
                    text = paragraph,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}
