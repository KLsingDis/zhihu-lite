# 这也 二次开发 PRD（v2）

> 状态：需求范围已定稿；当前实现进度以 `docs/roadmap.md` 与 `docs/gap-closure-plan-1.2.4.md` 为准（本文保留原始需求与历史阶段记录）。2026-12-17 起产品范围收敛为 Android 与 Android 平板适配，Windows / Linux 桌面版本已移除。
> 基线：zly2006/zhihu-plus-plus `7554ed31`（master，0.32.1 / 752）
> 许可证：AGPL-3.0（仅 v3）

## 1. 背景

上游客户端功能完整，但日常使用暴露六类体验问题：断网/请求失败提示不清、错误文案直接透出英文、首页娱乐化内容过多、部分列表屏蔽回答者不生效、AIGC 内容识别形同虚设、无法表达「我想看什么」。同时产品层需要改名、改 UI、优化动效与交互反馈。

本 PRD 覆盖：功能补丁 F1–F6 + 视觉改造 U1–U4 + 性能约束 NFR。

## 2. 目标与范围

### 2.1 功能需求

| 编号 | 问题 | 目标 |
| --- | --- | --- |
| F1 | 没有网络提示不清晰 | 断网、超时、服务端错误、登录过期分别给出中文说明与重试入口 |
| F2 | 错误提示都是英文 | 用户可见的报错一律中文，原始异常只放在「详情」里 |
| F3 | 娱乐化推荐比较多 | 视频/想法/热榜可单独隐藏，本地推荐对娱乐类降权 |
| F4 | 没有屏蔽回答者/屏蔽问题 | 作者与单条内容都能屏蔽，且屏蔽后处处生效 |
| F5 | AIGC 识别效果差 | 端侧规则判定 + 卡片标记，可配置阈值与过滤强度 |
| F6 | 没有自定义推荐偏好 / 不感兴趣 | 兴趣话题白名单 + 类型/作者权重 + 负反馈 |

### 2.2 界面与交互

| 编号 | 内容 | 目标 |
| --- | --- | --- |
| U1 | 改名换标 | 应用名「这也」，`applicationId` 改为 `com.klsing.zhihu`，图标与启动图重做 |
| U2 | 视觉改版 | 遵循 Google Material 3 设计语言（动态取色 + Expressive 圆角/色块），先覆盖首页、内容详情、设置三块 |
| U3 | 动效优化 | 中等强度：页面转场、列表增删、卡片→详情共享元素、底部弹层 |
| U4 | 反馈优化 | 点击反馈（涟漪/触觉）、操作结果轻动效、统一错误/空态/离线提示 |

## 3. 发行与合规

- 公开分发渠道：GitHub Release（APK 直装）。
- **改名策略**：只改用户可见身份 `applicationId`（`com.klsing.zhihu` / lite 加 `.lite`）、`app_name`、图标、主题名。
  - Kotlin 包名 `com.github.zly2006.zhihu` 保持不变。理由：532 个 `.kt` 文件、6 个源集、3 个 Gradle `namespace`，全量换包会让后续按 upstream release 合并时每次都产生全库冲突，与「保留 upstream、按 release 合并」的决策冲突。
  - 该取舍写入 README 与 `CHANGELOG.md`，说明衍生关系。
- 移除遥测（启动次数、启动时间、IP、哈希账号 ID）及相关上报域名。
- 保留 AGPL-3.0 LICENSE、上游版权声明与文件头；关于页与 README 标明上游地址与本仓库源码地址。
- 新增 `CHANGELOG.md`，按版本列出相对上游的改动。
- 提供隐私政策页面：不收集数据、本地存储内容清单（屏蔽列表、浏览记录、行为信号、AIGC 判定记录）。
- 不出现「知乎官方」「知乎++ 官方」等表述。

## 4. 功能需求详述

### F1 网络与错误提示

现状：`PaginationViewModel.errorHandle()` 直接把 `e.message` 展示给用户；Ktor 未安装 `HttpTimeout`；分页链路未调用 `raiseForStatus()` 就解析 JSON，导致断网与 5xx 被统一误报为「您可能已被风控，请重新登录」；全库没有联网状态监听。

需求：

1. 请求超时：连接 10s、读 20s、整体 30s，超时归类为「网络超时」。
2. 错误分类：无网络 / 超时 / 服务端错误 / 登录过期 / 风控 / 数据解析失败 / 未知。
3. 统一错误组件：图标 + 中文标题 + 一句原因 + 「重试」按钮；整屏用于首屏失败，列表底部行内用于翻页失败；操作类失败用 Snackbar。
4. 断网时首屏直接提示「当前无网络连接」，不发起请求；网络恢复后自动可重试。
5. 原始异常文本收进可展开的「详情」，默认不展示。
6. 修复分页链路：先 `raiseForStatus()` 再解析 JSON，5xx/断网不再落到「风控」分支。

验收：

- 飞行模式下打开首页：显示「当前无网络连接」与重试按钮，不出现英文。
- 服务端返回 502：显示「知乎服务器暂时不可用（502）」。
- 断网且已有缓存：先展示缓存，顶部提示离线。
- 所有入口（首页、关注、热榜、搜索、问题页、评论、通知）使用同一套组件。

### F2 中文化

现状：`strings.xml` 只有 `app_name`，全部提示为 Compose 内硬编码；约 90 处直接把异常 message 拼进中文句子。

需求：

1. 建立错误文案映射层：异常类型 → 中文标题 + 中文原因，集中在公共模块，供各页面复用。
2. 用户可见的错误只输出映射后的中文；英文原文仅进日志与「详情」。
3. 平台消息通道补全：桌面端当前只有 `println`，需提供可见的 Snackbar/Toast 载体。
4. 本次不引入多语言（values-en 等），非目标。

验收：全量页面走查，UI 上无英文异常文本；`${e.message}` 展示点全部改为映射调用。

### F3 内容类型与娱乐化

现状：本地推荐对视频（`zvideo`）、想法（`pin`）给正分，Trending 再乘 1.2；没有按类型隐藏的开关；想法流没有质量规则；LOCAL 模式绕过全部过滤。

需求：

1. 新增内容类型开关：视频、想法、热榜、盐选、广告，默认全部保持现状（不影响老用户）。
2. 开关对首页（Web / 安卓 / 本地 / 混合）全部生效；修复 LOCAL 模式绕过过滤的问题。
3. 本地推荐打分加入类型权重：关闭的类型权重 0，开启的类型默认 1.0；娱乐类（视频/想法）默认 0.8 且可调。
4. 被隐藏的内容计入「屏蔽记录」，可查原因。

验收：关闭「视频」后首页与本地推荐均不再出现视频；屏蔽记录可见「内容类型过滤」条目。

### F4 屏蔽作者与屏蔽内容

现状：卡片菜单已有「按关键词屏蔽 / 屏蔽用户 / 屏蔽提问者 / 屏蔽「话题」」四项，作者维度写入 `BlockedUser`（`shared-local-db/.../filter/BlockedUser.kt`）；首页、搜索、问题页、评论生效；关注页、热榜、独立想法流不过滤；热榜卡片没有菜单。**没有「屏蔽这个问题/这条内容」的能力**：只能屏蔽提问者，无法只屏蔽单个问题或单条回答。

需求：

1. 补全作者过滤：关注列表、热榜、想法流、LOCAL 推荐都接入统一过滤管线。
2. 热榜卡片增加菜单，支持屏蔽作者。
3. 回答详情页作者区提供「屏蔽该回答者」入口。
4. **新增内容级屏蔽**：卡片菜单与详情页提供「屏蔽这个问题 / 屏蔽这条回答 / 屏蔽这条想法」。
   - 新增实体 `BlockedContent(contentId, contentType, title, authorName, createdAt)`，与 `BlockedUser` 同库，走 Room 迁移（版本号 +1，非破坏性新增表）。
   - 过滤管线按 `contentId` 判定，命中即在所有列表隐藏，与作者屏蔽共用同一移除路径。
   - 支持「撤销」（Snackbar 5 秒内可恢复），也支持在屏蔽列表里取消。
5. 屏蔽记录展示原因、对象（作者 / 内容 / 关键词 / 话题）、时间，并支持取消屏蔽。
6. 屏蔽设置页新增「已屏蔽内容」分页，按时间倒序，可搜索。

验收：屏蔽某个问题后，首页、关注、热榜、搜索、问题页、本地推荐均不再出现该问题；同作者的其他内容仍然可见；撤销后立即恢复。

### F5 AIGC 识别

现状：只有登录用户手动「标记疑似 AIGC」，数据上报远端服务器，仅在详情页显示「N 人认为包含 AIGC」；不参与过滤；lite 版无任何能力。

需求：

1. 端侧规则判定（lite 可用）：基于文本特征打分，例如模板化开头结尾、段落长度过于均匀、空泛排比、缺乏具体细节、营销词密度。
2. 结果分三档：疑似、高度疑似、未命中；卡片显示标记，详情页显示判定依据摘要。
3. 可配置：开关、阈值、处理方式（仅标记 / 降权 / 隐藏）。
4. 作者维度聚合：同一作者多次命中则降低其内容权重。
5. 保留原有人工标记，与自动判定分开呈现。

验收：

- 准备不少于 50 条人工标注样本，报告准确率与误伤率基线，误伤率可接受后再默认开启。
- 开关关闭时行为与上游一致。
- 判定过程不联网。

### F6 推荐偏好（话题白名单 + 负反馈）

现状：设置项全是负向屏蔽；本地推荐权重硬编码。**「不感兴趣」完全不存在**：全库搜不到该文案，卡片菜单没有该操作。底层倒是有一条半成品通道——`LocalRecommendationEngine.recordRecommendationFeedback(contentId, reason, feedback)` 接受负值（测试里用过 `-1.0`），但**生产代码没有任何调用方**，只在 `UserBehaviorAnalyzerTest` 里出现；且只影响 LOCAL 模式的排序，不影响 Web/安卓推荐，也不隐藏当前条目。

需求：

1. 新增「兴趣话题」设置：选择话题并设置权重（0–3），命中加权但不排除其他内容。
2. 新增权重调节：作者维度（关注/少看）、话题维度、内容类型维度（回答/文章/视频/想法），默认值保持现状。
3. **新增「不感兴趣」入口**：卡片菜单 + 详情页溢出菜单（长按卡片亦可）。
   - 立即从当前列表移除该条，Snackbar 提供「撤销」。
   - 写入负反馈：内容级 `-1.0` 走既有 `recordRecommendationFeedback`；同时按作者/话题各记一次弱负信号（权重低于显式屏蔽）。
   - **只降权，不隐藏同类内容**：负信号作用于排序权重，不改变该作者/话题其他内容的可见性；被点击的那一条本身从当前列表移除。
   - 在 WEB / ANDROID / LOCAL / MIXED 四种推荐模式下都生效：前三种作为本地后置过滤与降权信号，LOCAL 通过既有反馈通道参与打分。
4. 提供「更多类似」卡片操作，写回正向行为信号。
5. 白名单与权重支持导入导出，与屏蔽词共用备份机制。

验收：对某条内容点「不感兴趣」后，该条立即消失且可撤销；同类内容在后续推荐中排序下降但不会消失；切到其他推荐模式后该条也不再出现。

## 5. 界面改造详述

### 现状与切入点

- 已存在半成品设计系统：`theme/Theme.kt` 三套风格（Material3 / Miuix / LiquidGlass）热切换；`ui/components/` 下已有语义组件层 `AppScaffold`、`AppTopBar`、`AppButtons`、`AppControls`、`FeedCard`、`SettingItem`。
- 缺统一 token：只有 Liquid Glass 有 Dp token（`theme/AppTokens.kt:74-102`），Material3 走默认 `Shapes()`，业务代码大量硬编码 dp。
- 结构不一致：首页顶栏自绘（`HomeScreen.kt:497-670`）、关注页无顶栏（`FollowScreen.kt:131`）、热榜页无 Scaffold（`HotListScreen.kt:64`）。

### U1 改名与品牌

1. `app/build.gradle.kts`：`applicationId` → `com.klsing.zhihu`；lite 保持 `.lite` 后缀；`app.versionName` 改为自有版本线（从 `1.0.0` 起）。
2. `values/strings.xml` → `这也`；`values-zh/strings.xml` 同步。
3. 新图标（自适应图标前景/背景）、启动图、关于页 logo。
4. `Theme.Zhihu` 主题名保留（被 manifest 引用），不额外改 XML 主题名以免引入无收益改动。

### U2 视觉改版

设计语言：整体借 X（Twitter）的时间线信息架构，材质仍由三套既有风格决定（`docs/ui-redesign-x.md` 为详细方案）。

原则：**结构统一，材质各自保留。** 三套风格共用「左头像列 + 右内容列、作者在最上、动作在右」的时间线结构；Material3 保留动态取色，Miuix 保留分组卡材质，Liquid Glass 保留玻璃浮层。不新增第 4 套风格。

1. 扩展 `theme/AppTokens.kt`：新增全局 `spacing`（4/8/12/16/24/32）与 `radius`（8/12/16/20/28）token，Material3 与 Miuix 分支都从这里取；`Theme.kt:124`、`:211` 的默认 `Shapes()` 改为 token 派生。信息流另有 `AppFeedMetrics`，设置页另有 `AppFormMetrics`。
2. 顶栏收敛：首页标题行、关注 TabRow、热榜三处统一到 `FeedTopBar`（52dp 标题行 + 状态栏留白 + 可选右侧动作组），保留各自业务内容（搜索/通知图标、Tab、刷新按钮）。首页默认分支为「这也」标题 + 搜索/通知图标。
3. `FeedCard` 重写为时间线：作者行 / 标题 / 摘要 / 缩略图按 X 的信息层级排列，`divider` 样式即时间线（E9 已删除 `duo3_card_layout`，时间线为唯一卡片布局）。
4. 设置页：`SettingItem` 行高、分组标题、分割线对齐 `AppFormMetrics`；取值行统一右对齐值与箭头，行间用统一分割线串成一张分组卡。
5. 详情页：标题排版、作者区、正文容器留白按阅读优化；WebView 正文渲染为废弃路径，本次不投入。
6. 新增通用骨架屏组件（基于 `ui/article/ArticleLoadingPlaceholder.kt` 的呼吸效果抽成 `AppSkeleton`），用于首页、关注、热榜、搜索首屏。

### 动效与反馈的现状数据（改造依据）

- 转场参数在多个宿主重复维护：`ZhihuMain.kt:546-549`、`:724-735`、`app/.../ZhihuMainAndroidContent.kt:69-84`、`jvmMain/.../DesktopZhihuMain.kt:223-238`（桌面版已移除），全部硬编码 300ms。
- 全库 `tween(`/`spring(` 约 68 处，时长散落硬编码（180/220/240/280/300/420/900），`AppTokens.kt` 里没有任何 duration/easing token。
- `indication = null` 约 13 处（`AppTabs.kt:115,151,214,247`、`AppButtons.kt:286,375,514,560,838`、`AppControls.kt:175,251` 等），导致点击涟漪在三套 UiStyle 下表现不一致。
- `UserMessageSink` 调用约 202 处、分布 45 个文件；另有约 25 处裸 `Toast.makeText` 绕过通道（full 变体 NLP 页 21 处、`VideoPlayerActivity.kt` 4 处）。
- `AppScaffold` 早已预留 `snackbarHost` 槽位（`AppScaffold.kt:54,99`），但全仓无人传入，Android 实际全走 Toast。

### U3 动效

强度：中等。目标 60fps 打底，120Hz 设备不掉帧。

0. 先建统一动效 token（`AppTokens.kt` 新增 `MotionTokens`：`fast=120ms` / `normal=200ms` / `emphasized=300ms`，三条 easing + 两条 spring），并把四个宿主的转场抽成共享 `AppNavTransitions`。

1. 页面转场：沿用 `ZhihuMain.kt:724-735` 的 300ms 横向滑动，补齐 `MainTabs` 内部 tab 切换的淡入淡出，避免闪白。
2. 卡片→详情共享元素：`SharedTransitionLayout` + Navigation Compose 支持，把标题与封面从卡片过渡到详情页；Android 与桌面启用。
3. 列表增删：`Modifier.animateItem()` 用于信息流插入/移除（屏蔽生效时的移除要有过渡，不能突然跳）。
4. 底部弹层：`MyModalBottomSheet` 统一 250ms 进出场曲线。
5. 按压反馈：`AppButton` 系列统一 `animateFloatAsState` 缩放（0.97）+ 涟漪，时长 120ms。

### U4 反馈

1. 点击反馈：主按钮按压启用 `LocalHapticFeedback`（2026-12-04 裁决收敛：卡片整体按压不加；范围/门控/接线见 `docs/haptics-research.md`，E14-d 落地），设置项可关闭（新键 `hapticFeedbackEnabled` 默认开，跟随系统触摸振动开关）；清理 13 处 `indication = null`，统一走 `AppTokens` 的 ripple。
2. 操作结果轻动效：点赞/收藏/关注成功时图标 scale 弹一下（`animateFloatAsState` 弹簧）+ 一次轻触觉，不再用 Toast 播报成功。
3. 统一消息通道：把 `UserMessageSink` 扩成语义接口（`notifySuccess` / `notifyError` / `notifyUndo`），实现层接 `AppScaffold` 预留的 `snackbarHost` 槽位，Snackbar 支持「撤销」（取消屏蔽、取消不感兴趣）；逐步替换 202 处调用点与 25 处裸 Toast。
4. 错误/空态/离线：与 F1/F2 共用同一组件族（`AppErrorState` / `AppEmptyState` / `AppOfflineBanner`）。

## 6. 非功能需求（NFR）

1. **流畅性**：信息流滚动掉帧率（jank frame）< 5%（Android 中端机，Perfetto/`dumpsys gfxinfo` 取证）；动画期间不触发整页重组。
2. **高刷支持**：动画与滚动在 120Hz 设备上以系统刷新率为准，不使用固定帧步进；帧预算按 8.3ms 设计，禁止在动画每帧读取 Compose state 造成的无效重组。
3. **降级**：Android 12 以下禁用 Liquid Glass 模糊（已有 `isRuntimeShaderSupported()` 守卫，需扩展到新动效）；低端机（`Build.VERSION.SDK_INT < 31` 或内存等级 low）自动降为轻量动效。
4. **启动**：冷启动时间相对基线不劣化超过 10%。
5. **体积**：lite 变体 APK 相对基线增长 < 1MB。
6. **动效可关闭**：设置内提供「减少动效」开关，跟随系统 `Settings.Global.ANIMATOR_DURATION_SCALE == 0` 时自动关闭。

## 7. 非目标

- 不做多语言（values-en 等）。
- 不训练或下发模型，不依赖远程推理服务。
- 不重做 WebView 正文渲染（废弃路径）。
- 不做账号多开、下载、桌面端专项优化。
- 不承诺白名单「只保留」模式。
- 不做全站 20+ 页面逐页重设计，仅首页 / 详情 / 设置三块 + 随 token 自动收敛的页面。

## 8. 里程碑

| 里程碑 | 内容 | 出口标准 |
| --- | --- | --- |
| M0 | 工具链（JDK 17/21、SDK 37）+ 基线构建 | `assembleLiteDebug` 成功率 100% |
| M1 | 改名（U1）+ token（U2.1）+ 错误/中文化（F1/F2） | 应用名/包名生效；飞行模式与 502 提示正确；UI 无英文 |
| M2 | 顶栏收敛 + FeedCard + 骨架屏（U2.2–U2.6） | 三个 tab 头部形态一致；首屏有骨架屏 |
| M3 | 屏蔽补全（作者 + 内容）+ 内容类型开关（F4/F3） | 各列表屏蔽生效；内容级屏蔽可撤销；类型开关全模式生效 |
| M4 | 动效与反馈（U3/U4） | 共享元素转场可用；Snackbar 支持撤销；120Hz 掉帧率达标 |
| M5 | 推荐偏好 + AIGC 判定（F6/F5） | 白名单与「不感兴趣」生效；AIGC 样本报告达标 |
| M6 | 合规与发布 | CHANGELOG、隐私政策、关于页、GitHub Release 产物 |

每个里程碑结束必须执行：`./gradlew assembleLiteDebug` → `./gradlew ktlintFormat` → 代码 review → 等待批准后提交。

### M1 进度

> 以下为 2026-12-03 阶段记录，保留历史上下文；后续实现与验证状态以 `docs/roadmap.md` 和发布记录为准。

已完成（待提交）：

- [x] U1 改名：`applicationId` → `com.klsing.zhihu`（lite 为 `.lite`），`strings.xml` 四处 `app_name` → 这也（2026-12-03 更名后重新实测）。`aapt2 dump badging` 实测 `package: name='com.klsing.zhihu.lite'`、`application-label:'这也'`、`application-label-zh:'这也'`。
- [x] F2 错误提示中文化：新增 `shared/.../util/UserFacingError.kt`（10 类错误 + 中文主文案 + 原始异常只进详情），`PaginationViewModel` 用 `userFacingError` 结构化状态替代裸英文异常文本，`errorMessage` 改为 `toSingleLine()` 以自动惠及 Home/Follow/HotList/Search/Comment/Topic。
- [x] F1 错误态与离线提示：新增 `ui/components/AppErrorState.kt`（`AppErrorState` + `AppOfflineBanner`），`PaginatedList` 新增 `emptyContent` 槽位（空列表不再无限转圈），首页接入 `HOME_ERROR_STATE_TAG` 并可重试；已有内容时改为顶部 `AppOfflineBanner`（仅断网/超时，`HOME_OFFLINE_BANNER_TAG`），不再用整页错误态顶掉列表。
- [x] U2.1 token：`AppTokens` 新增 `spacing`（4/8/12/16/24/32）与 `radius`（8/12/16/20/28），`AppTokens.shapes` 由 `radius` 派生；`Theme.kt` 两处 Material3（含 Miuix 兜底）`Shapes()` 改为 `AppTokens.shapes`，Liquid Glass 保留 `LiquidGlassShapes`。`AppErrorState` 的 dp 已改走 `AppTokens.spacing`，作为 token 的首个使用样例。
  - 副作用：Material3 全站默认圆角由 4/8/12/16/28 变为 8/12/16/20/28，按钮、卡片、对话框会整体变圆（Expressive 方向）。已用 `:shared:jvmTest` 全量用例（含 `UiStyleTest`、`UiStyleComponentsJvmTest` 三风格渲染）回归，无失败。
- [x] 错误分类修正：`fetchJson` 先 `raiseForStatus()`；空 body / 缺 `data` 字段由 `EmptyResponseException` 映射为「数据格式异常」，不再误报「您可能已被风控，请重新登录」。
- [x] 超时基线：`installZhihuCommonClientConfig` 增加 `HttpTimeout`（connect 10s / socket 30s，不设 `requestTimeoutMillis`，避免掐断 SSE）。
- [x] 单元测试：`shared/src/commonTest/.../UserFacingErrorTest.kt` 10 个用例，`:shared:jvmTest` 通过。
- [x] 渲染层验证（替代整机验证的当前最强证据）：`shared/src/jvmTest/.../AppErrorStateJvmTest.kt` 3 个用例，用项目已有的 `runComposeUiTest` 真实排版/绘制 `AppErrorState` 与 `AppOfflineBanner`：
  - 断网（`UnknownHostException`）在 Material3 / Miuix / Liquid Glass 三套风格下都渲染「无法连接网络」+ 中文说明，英文异常类名默认不存在于语义树，点「重试」回调真的触发，展开「查看详情」后才出现 `UnknownHostException`。
  - 502（`HttpStatusException`）渲染「知乎服务器出错 / 服务端返回 502，通常过一会就好。」并提供重试。
  - 已有内容 + 超时：`AppOfflineBanner` 与列表内容同时可见（不顶掉内容），横幅文案为「请求超时 · 网络响应太慢…」，重试可点。
  - 人工核对了离屏截图（断网态、502 态各一张）：中文字形正常、图标/按钮/间距无重叠；截图仅用于核对，未留在仓库。
  - 全量结果：`suites=105 tests=466 failures=0`。

未完成：

- [ ] **整机运行验证**：本机没有 AVD（`emulator` 包未安装、`emulator -list-avds` 为空，项目规范禁止自行创建），`off` 远端（`ubuntu@42.193.177.15`）上没有 Android SDK / adb / `off-avd-ci-debug` 脚本。因此「飞行模式断网」「真实 502 响应」尚未在 APK 上跑过，M1 出口标准中的这一条只有上方渲染层证据，需要用户提供可用设备或 AVD 后才能闭环。
- [x] 收尾清理两处仍会露英文的错误文案：`TopicScreen` 的话题详情/话题列表错误改为 `toUserFacingError(...).message`；`QrLogin` 的通用异常分支不再直接显示 `e.message`。
- [ ] 「UI 无英文」只覆盖本次新增的错误态/横幅、经 `UserFacingError` 的分页错误文案，以及话题页与登录页的错误分支；其余界面文案的全量审计属 M2（设置页、详情页等仍有未清点的英文残留）。
- [ ] 动效 token（`MotionTokens` 的 duration/easing/spring）尚未建，属 U3.0，随 M4 一起做。
- [ ] spacing/radius 目前只有 `AppErrorState` 与首页离线横幅两处消费；FeedCard、SettingItem、顶栏等仍在写裸 dp，随 M2 逐块替换。
- [ ] 离线横幅只接了首页信息流；关注、热榜、搜索等分页列表仍只有 `errorMessage` 文案，待后续按同一模式接入。
- [ ] 版本文号仍沿用上游 `0.32.1`，自有版本线（`1.0.0` 起）留到 M6 发布前切换。

### M2 进度（U2 视觉改版，进行中）

已完成：

- [x] U2.2 首页信息流：`FeedCard` 重写为时间线（`FeedTimeline` / `FeedAuthorAvatar` / `FeedAuthorLine` / `FeedTitle` / `FeedCardMenuBox` / `FeedCardSourceLabel`），三风格走同一结构、`divider` 分支即时间线；卡片底色改 `surfaceContainerLow` + `elevation = 0`，分割线 1dp `outlineVariant`，`largeTitle` 真正生效（19sp vs 17sp）。新增 `AppTokens.feed`（`AppFeedMetrics`）。
- [x] U2.3 首页顶栏（默认分支）：删除 38dp 灰胶囊与 4dp 阴影，改为 52dp 行 + 左标题「这也」+ 右搜索/通知 40dp 图标按钮；Liquid Glass 下两个图标共用一块浮空玻璃胶囊。既有 `HOME_*_TAG` 与通知徽标 tag 全部保留，账号面板仍只在 `duo3HomeAccount` 分支渲染，因此没有新增账号按钮（E9 已删除该分支，账号入口回到底栏）。
- [x] U2.4 回答页第一轮：返回键去掉灰色圆底；展开态作者名 15sp SemiBold、作者简介 13sp；赞同信息行统一 13sp 并同步预留高度；`ZhihuTwoRowsTopAppBar` 展开标题 `headlineSmall` + SemiBold、收起标题 17sp SemiBold（对齐时间线标题层级）。
- [x] U2.5 设置页：新增 `AppTokens.form`（`AppFormMetrics`）；分组标题统一 13sp SemiBold `onSurfaceVariant`（Material3 不再用 `primary`）；单行行高收敛到约 52dp；三风格都用行间分割线串成一张分组卡（Material3 1dp 实线、玻璃/Miuix 0.5dp 发丝线），Material3 行底色改 `surfaceContainerLow`；取值行在三风格下都显示右对齐的值与箭头。
- [x] U2.6 骨架屏与顶栏收敛：新增 `ui/components/AppSkeleton.kt` —— `rememberSkeletonAlpha()` 提供一条共享呼吸时钟（`tween(900)` 反向无限，透明度 0.06→0.12），`AppSkeleton` 在 `drawBehind` 里读 alpha（动画帧不触发重组），`FeedSkeletonList(itemCount, showAvatar)` 按 `AppFeedMetrics` 排成「头像列 + 文本列」，分割线缩进与 `FeedCard` 一致；`ArticleLoadingPlaceholder` 改为复用 `AppSkeleton`。新增 `ui/components/FeedTopBar.kt` —— 52dp 标题行 + `topInset` 状态栏留白 + 可选 `actions`，Material3 走 `surface`、Miuix 走 `chromeSurface(floating = false)`、Liquid Glass 把动作组收进浮空玻璃胶囊。首页默认分支、关注、热榜三处顶栏改为 `FeedTopBar`；关注/热榜两个子页与搜索三个分支的首屏接 `FeedSkeletonList`（仅 `items.isEmpty() && !isEnd` 时渲染，有错误时错误态优先）。

- [x] U2.7 暗色与主题色校正：`theme/Color.kt` 换成 X 调色板（`XBlue = #1D9BF0` + dim / lights-out 三组灰阶）；`Theme.kt` 的 `withBackground()` 改为逐通道 sRGB 混合（Compose `lerp` 走 Oklab，深色端把 4%~13% 的层差压到不可见），纯黑背景直接套 X 固定灰阶，`outlineVariant` 按背景明暗取 0.07/0.12，自定义色改用 `PaletteStyle.Fidelity`（TonalSpot 会把 X 蓝洗成 `#31628D` 灰蓝）；默认 seed 改 `#1D9BF0`、默认暗色背景改 `#15202B`，背景预设与取色器首选同步到 X 蓝。

验证：`assembleLiteDebug` 成功；`:shared:jvmTest` 105 suites / 466 tests 全过；4 个 ktlint source set 全绿。视觉核对用临时 JVM 截图用例（三风格 × 设置页 / 首页 / 回答页；骨架屏与顶栏单独渲染 Material3 / Miuix 两档；暗色单独核对 dim / 纯黑 / 自定义背景三档），核对后已删除；JVM 上 Liquid Glass 会降级成 Material3，玻璃材质仍需设备核对。

未完成：

- [ ] 设备级视觉核对（真机 120Hz 滚动、Liquid Glass 折射、飞行模式断网）仍缺执行面，同 M1 的整机验证缺口。
- [ ] 「UI 无英文」全量审计（设置页、详情页等）仍属 M2 剩余范围。

## 9. 风险

- 公开分发调用知乎非公开接口，存在被平台投诉或下架的风险。
- AIGC 规则法准确率有限，必须有样本评估与可回退开关。
- 上游更新频繁：推荐/过滤改造集中在新增模块；UI 改造集中在共享组件以降低冲突面（`duo3` 与 Liquid Glass 分支已分别随 E9、E1 删除）。
- 共享元素转场在 Navigation Compose 2.9 + Compose 1.11 上属新 API，需在 Android 与桌面分别验证。
- 顶栏收敛会触及首页自绘顶栏，是本次 UI 改造冲突面最大的单点。
- 分页末尾若服务端以 404 表示「没有更多」，`raiseForStatus()` 会把它当异常抛出并显示「内容不存在」错误态；此时列表已有内容，需要把首页错误态限制在首屏（`items.isEmpty()`）或把末尾 404 视为 `isEnd`。M1 已用 `emptyContent` 只在空列表渲染来兜住第一层，分页中的 404 仍待观察真实响应。

## 10. 决策记录

已确认：

1. 范围 = F1–F6 + U1–U4。
2. 公开发行，先只走 GitHub Release；合规五项全做。
3. 保留 `upstream` remote，按上游 release 手动合并。
4. 删除遥测及相关上报域名。
5. 推荐偏好采用组合方案：兴趣话题白名单（加权）+ 内容类型开关 + 作者/话题/类型权重调节。
6. 应用名「这也」（2026-12-03 由「知乎轻阅」更名；只改显示名，`applicationId`、Kotlin 包名、账号目录与发版仓库标识均不变）；`applicationId` `com.klsing.zhihu`；Kotlin 包名不变。
7. 视觉方向：Google Material 3 设计语言（非极简阅读风）。
8. 改造范围：首页 + 内容详情 + 设置（Q3=a）。
9. 动效强度：中等，含卡片→详情共享元素（Q4=b）。
10. 反馈范围：点击反馈 + 操作结果动效 + 错误/空态/离线，并要求流畅与高刷支持（Q5=a+b+c + NFR）。
11. 话题白名单只加权，不做「只保留」模式；「不感兴趣」只降同类权重，不隐藏同类内容（被点的那条本身从列表移除）。
12. AIGC 采用端侧规则判定，不接入远程模型服务。
