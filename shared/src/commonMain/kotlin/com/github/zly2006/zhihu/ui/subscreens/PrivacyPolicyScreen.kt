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
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.github.zly2006.zhihu.navigation.LocalNavigator
import com.github.zly2006.zhihu.theme.AppTheme
import com.github.zly2006.zhihu.ui.components.AppCard
import com.github.zly2006.zhihu.ui.components.AppCardDefaults
import com.github.zly2006.zhihu.ui.components.AppIconButton
import com.github.zly2006.zhihu.ui.components.AppIconButtonDefaults
import com.github.zly2006.zhihu.ui.components.AppLargeTopAppBar
import com.github.zly2006.zhihu.ui.components.AppScaffold
import com.github.zly2006.zhihu.ui.components.AppTopBarDefaults
import com.github.zly2006.zhihu.ui.icons.AppIcons
import com.github.zly2006.zhihu.ui.icons.ArrowBack
import com.github.zly2006.zhihu.ui.primitives.Icon
import com.github.zly2006.zhihu.ui.primitives.Text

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
            "「知乎lite」是基于 Zhihu++ 二次开发的开源第三方知乎客户端（AGPL-3.0-only），不是知乎官方产品。",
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
            "· 屏蔽规则、「不感兴趣」记录、推荐偏好、端侧 AIGC 判定设置：用于内容过滤与排序。",
            "· 界面设置（明暗、字号、动效等）：用于恢复你的偏好。",
            "· 你主动导出的备份文件：保存在你选择的位置。",
            "以上数据都在应用私有存储里，不会离开设备，除非你主动导出或分享。" +
                "卸载应用或在系统设置中「清除数据」会删除全部本地数据，已导出的文件需要你自行删除。",
        ),
    ),
    PrivacyPolicySection(
        title = "联网请求去向",
        paragraphs = listOf(
            "所有请求由你的设备直接发出，不经过本项目自建的中转服务器：",
            "1. 知乎官方接口（*.zhihu.com）：读取内容，以及你触发的登录、点赞、收藏、评论等写操作。" +
                "登录凭据只发给知乎，其处理规则适用知乎自身的隐私政策。",
            "2. 图片与媒体 CDN：加载正文图片、头像、视频封面。",
            "3. GitHub API 与更新镜像：api.github.com/repos/KLsingDis/zhihu-lite 用于「检查更新」读取 Release 信息；" +
                "主地址失败时会改走 gh-proxy.com 代理同一公开地址。两者只请求公开版本信息，不发送账号、Cookie 或浏览内容；" +
                "代理节点会看到你的 IP 与请求 URL。",
            "4. 更新安装包下载（仅 Android 应用内下载）：依次尝试 ghfast.top、gh-proxy.com、gh-proxy.org 等 GitHub 加速镜像，" +
                "失败后回退 GitHub 官方地址。只下载公开的 APK 文件，不携带账号信息；镜像节点会看到你的 IP 与请求 URL。" +
                "安装包会按 GitHub Release 提供的 SHA-256 摘要校验，安装时再由 Android 校验应用签名。",
            "5. NLP 模型下载（仅完整版，且需你在「屏蔽管理 → NLP 智能屏蔽」点「加载模型」）：" +
                "从 huggingface.co 下载 text2vec-base-chinese 的 ONNX 模型与 tokenizer 文件；" +
                "只有模型文件的下载请求，不会上传你的内容或账号信息。",
            "端侧 AIGC 内容识别只在本机按文本特征计算，不联网、不上传任何数据。",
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
@Composable
fun PrivacyPolicyScreen() {
    val navigator = LocalNavigator.current
    val scrollState = rememberScrollState()
    val scrollBehavior = AppTopBarDefaults.exitUntilCollapsedScrollBehavior()

    AppScaffold(
        modifier = Modifier
            .fillMaxSize()
            .nestedScroll(scrollBehavior.nestedScrollConnection)
            .testTag(PrivacyPolicyTestTags.ROOT),
        containerColor = AppTheme.colors.surfaceContainer,
        topBar = {
            AppLargeTopAppBar(
                title = { Text("隐私政策") },
                navigationIcon = {
                    AppIconButton(
                        onClick = navigator.onNavigateBack,
                        colors = AppIconButtonDefaults.iconButtonColors(
                            containerColor = AppTheme.colors.surfaceVariant,
                            contentColor = AppTheme.colors.onSurfaceVariant,
                        ),
                    ) {
                        Icon(AppIcons.ArrowBack, contentDescription = "返回")
                    }
                },
                scrollBehavior = scrollBehavior,
                colors = AppTopBarDefaults.topAppBarColors(
                    containerColor = AppTheme.colors.surfaceContainer,
                    scrolledContainerColor = AppTheme.colors.surfaceContainerHigh,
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
                text = "生效日期：2026-12-17 · 适用版本：1.2.5 及以后",
                style = AppTheme.type.bodySmall,
                color = AppTheme.colors.onSurfaceVariant,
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
        colors = AppCardDefaults.cardColors(
            containerColor = AppTheme.colors.surfaceContainerLow,
        ),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(
                text = section.title,
                style = AppTheme.type.titleMedium,
                color = AppTheme.colors.onSurface,
            )
            section.paragraphs.forEach { paragraph ->
                Text(
                    text = paragraph,
                    style = AppTheme.type.bodyMedium,
                    color = AppTheme.colors.onSurfaceVariant,
                )
            }
        }
    }
}
