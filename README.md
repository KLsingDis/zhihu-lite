# 知乎lite

第三方知乎客户端，基于开源项目 [Zhihu++](https://github.com/zly2006/zhihu-plus-plus) 二次开发。
过滤广告与推广内容，界面采用自建「这也」设计语言，支持明暗主题，并对平板与宽屏做了初步适配。

> 「知乎lite」是独立维护的修改版，与知乎官方无关，也不代表上游作者。详见[免责声明](#免责声明)。

## 下载

安装包发布在 [GitHub Releases](https://github.com/KLsingDis/zhihu-lite/releases)，应用内的「检查更新」读取的也是这里；检查失败时会回退镜像 API，Android 下载安装包会依次尝试 GitHub 加速镜像并在失败后回退官方源，下载后按 Release 摘要校验。

| 版本 | 说明 |
| --- | --- |
| Lite | 体积更小。 |
| Full | 包含上游的端侧智能内容过滤（基于本地 AI 模型），体积更大。 |

Android 直接安装 APK。桌面端（Windows、Linux）与 macOS 版本由 CI 构建，是否随版本提供安装包以 Releases 页面为准。

## 截图

下图为上游 Zhihu++ 的界面，只用来说明功能范围。「知乎lite」的信息流、顶栏与设置页已经重新设计，实际外观以应用为准。

| 首页 | 关注 | 日报 | 个人主页 | 文章 |
| --- | --- | --- | --- | --- |
| ![首页截图](fastlane/metadata/android/zh-CN/images/phoneScreenshots/1_home.jpg) | ![关注截图](fastlane/metadata/android/zh-CN/images/phoneScreenshots/2_follow.jpg) | ![日报截图](fastlane/metadata/android/zh-CN/images/phoneScreenshots/3_daily.jpg) | ![个人主页截图](fastlane/metadata/android/zh-CN/images/phoneScreenshots/4_people.jpg) | ![文章截图](fastlane/metadata/android/zh-CN/images/phoneScreenshots/5_article.jpg) |

## 功能

- **浏览**：首页推荐、关注、热榜、知乎日报、搜索；回答、文章、想法、问题页与个人主页。
- **评论与通知**：查看和回复评论、点赞；查看通知。
- **阅读**：朗读内容、LaTeX 公式渲染、调节字号；回答页可跳转到下一个回答。
- **导出**：导出为 PDF、图片、Markdown 或 HTML，支持导出整个收藏夹。
- **屏蔽**：屏蔽词（支持正则）、屏蔽用户与话题、按类型隐藏内容、「不感兴趣」；已屏蔽的内容可以在设置里查看和恢复。
- **在电脑打开**：把当前内容发送到私密收藏夹，再用浏览器扩展在电脑上打开（[说明](docs/open-on-pc.md)）。
- **外观**：明暗主题，可选动态取色。
- **登录**：手机验证码登录、扫码登录、手动填写 Cookie。

## 与上游的差异

「知乎lite」沿用 Zhihu++ 的账号、网络与数据层，改动集中在界面和内容控制：

- 信息流改为单列时间线，首页、关注、热榜共用统一顶栏，加载时显示骨架屏。
- 界面采用自建「这也」设计语言与品牌蓝种子色板；外观设置提供主题、阅读、导航与交互选项。
- 新增内容级屏蔽：可屏蔽单条内容、按类型隐藏、标记「不感兴趣」，并能在设置里查看和恢复。
- 平板、折叠屏与桌面宽屏下使用侧边导航与双栏布局。
- 网络与解析错误改为中文提示，并区分离线、无内容等状态。
- 删除了上游的匿名遥测、社区入口、公告与徽章、翻页手势、远程 AIGC 标记和多种界面风格，正文不再使用 WebView 渲染。
- 更新检查与下载支持镜像回退；移除 GitHub Token 与 Nightly 开关，下载安装包带进度与 SHA-256 校验。
- 界面图标改用 [Phosphor Icons](https://phosphoricons.com/)。

## 隐私

- **账号数据保存在本机**，不上传到任何第三方服务器，也不向第三方上传账号或浏览内容。
- **网络请求主要发往知乎**：内容、图片和账号操作都通过知乎的接口完成。
- **检查与下载更新会访问 GitHub 及加速镜像**：只请求公开 Release 版本信息与安装包，不包含账号信息；镜像节点会看到 IP 与请求地址，详见 [PRIVACY.md](PRIVACY.md)。
- **公式字体按需下载**：渲染 LaTeX 公式时，字体会从公共镜像站下载，请求不包含账号信息。
- **没有使用统计**：应用不含统计、广告或自动崩溃上报链路。

## 构建

需要 JDK 与 Android SDK。本项目在本机使用 JDK 21 验证。

```bash
./gradlew assembleLiteDebug                                   # Android 调试包（lite）
./gradlew :desktopApp:packageReleaseDistributionForCurrentOS # 当前系统的桌面安装包
./gradlew :macosApp:packageReleaseMacosApp                    # macOS 应用，需在 macOS 上执行
```

`full` 变体额外依赖端侧句向量能力，构建前需要 Android NDK 29、Rust 工具链与 `cargo-ndk`：

```bash
rustup target add aarch64-linux-android
cargo install cargo-ndk
./gradlew assembleFullDebug                                 # 与 lite 分开一次调用
```

`full` 只提供 `arm64-v8a`（与 `rs-hf-tokenizer` 的编译目标一致）；其余设备请用 `lite`。

开发流程与提交前检查见 [AGENTS.md](AGENTS.md) 和 [docs/engineering.md](docs/engineering.md)。

## 致谢

「知乎lite」基于 [Zhihu++](https://github.com/zly2006/zhihu-plus-plus) 开发，大部分功能来自上游。感谢上游作者 [zly2006](https://github.com/zly2006)，以及所有为 Zhihu++ 贡献过代码和反馈的开发者与用户。

## 许可证

本作品以 [GNU Affero General Public License v3.0](LICENSE) 发布，与上游相同。所基于的上游版本和版权信息见 [NOTICE](NOTICE)。

## 免责声明

- 本项目是第三方客户端，与知乎（北京智者天下科技有限公司）无关联，未获其授权或背书。「知乎」是其权利人的商标。
- 本项目独立维护，与上游作者没有隶属关系，上游作者不为本项目提供支持。
- 使用本项目带来的后果由使用者自行承担。
