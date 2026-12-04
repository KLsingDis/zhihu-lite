# E14 全局 UI 重设计方案：自建「这也」设计语言（C 档）

> 状态：方案定稿 v2（2026-12-04）。用户指令「根据 m3e 抛去原版参考和约束去做」+ Q18 裁决 **C 全自建语言**，覆盖 v1（X 借鉴框架内的自主层重设计）。
> 进度记账在 `docs/roadmap.md` E14；本文是唯一方案入口：决策记录、语言定义、组件清单、刷新范式、分期、影响面、验收都在这里。
> 前置阅读：`docs/design.md`（将被重写为这也语言文档）、`docs/ui-redesign-x.md`（决策已全部作废，保留作历史推导）、`docs/secondary-dev-prd.md`（产品论点来源）。

## 一、要回答的问题

**「都是知乎第三方客户端，为什么用这也、不用知乎++？」**

功能军备竞赛必输：数据源相同、功能集重叠，上游随时抄走。抄不走的只有产品论点，和把论点做进骨架的视觉身份。论点（Q6=A+C）：

1. **A「你想看的知乎」**：替你把关、内容掌控（PRD F3 反娱乐化、F4 屏蔽补全、F5 AIGC 判定、F6 偏好/负反馈）。
2. **C「最好看的知乎客户端」**：设计溢价本身是卖点。

v1 方案在 M3 组件语法内做自主层；用户质疑「同一个 Google 设计风格难区分」后，裁决升级到 **C：全部可见组件词汇自建**，整个 app 划过去都不像 Material。M3E 保留为看不见的物理管道（motion scheme、tonal 派生算法、无障碍模式），这同时满足「根据 m3e」与「抛去原版参考和约束」两条指令。

**纠错记录**：早期成本陈述「放弃 M3 会让 E13 动效管道和 M7 大屏适配作废」说过头了。E13 crossfade 是纯状态机 + pager 透明度逻辑，M7 断点/分栏是自有布局代码，两者都不依赖 M3 组件，C 档下原样保留。真实代价见 §十二。

## 二、决策记录（grill-me 访谈，2026-12-04）

| 问 | 裁决 | 说明 |
| --- | --- | --- |
| Q1 改动深度 | B 骨架+皮都动 | 后被 Q18=C 升级覆盖 |
| Q3 文案 | 按知乎原生口径 | 赞同/收藏/不感兴趣照旧，不造新术语 |
| Q5 神圣约束 | 全保留 | 账号数据/路由树/设置偏好键/E13 动效供给/M7 大屏逻辑/三端共享架构不动 |
| Q6 产品论点 | A+C | 内容掌控 + 设计溢价 |
| Q8 验收 | 5 秒盲测 | ≥1 结构差异 + 一句话说出「为什么用你」 |
| Q9 第一屏载体 | A 杂志式单列 | 首页是扁平排序推荐流（PaginationViewModel），digest 分区与数据模型打架 |
| Q10 导航形态 | A 保留底栏 tab 模型 | tab 集合/路由不变；形态完全自由（C 档下不再受 M3 NavigationBar 规格束缚） |
| Q11 蓝色 | 保留 #1D9BF0 | 用户原话「蓝色保持不变」；执行为种子色，色板改为 tonal 派生（§八） |
| Q12 字阶身份 | B 全无衬线拉大字阶对比 | 全仓库无自定义字体，衬线需三端打包 Noto Serif CJK，成本否决 |
| Q13 图标 | C 两者都动 | app 内图标换质感 + 品牌小狐质感重绘（概念与名字保留）；后裁决覆盖：小狐用用户定稿原画不改画（见 §七 item 7） |
| Q14 A/C 冲突 | C 分层裁决 | 负向质量信号醒目（「替你把关」的视觉证据），中性信息安静 |
| Q15 刷新范式 | A 新闻 app 全套（用户自提，吸收） | 下拉保留 + 单击回顶部沿用开关 + 双击当前 tab 刷新全部 feed tab |
| Q16 悬浮球 | A 只删 feed 页（推荐吸收） | 首页/关注×2/热榜删；文章详情刷新球、收藏夹「随机浏览」球（功能入口，语义非刷新）、朗读播放条球保留 |
| Q17→Q18 基座档位 | **C 全自建语言** | 用户在 corrected 代价表面前显式选 C；B（身份面自建）/A（M3E 自主层）被否 |

## 三、C 档执行口径：词汇自建，物理白名单

**架构分层**（自建全部可见词汇，M3 只剩三类白名单管道）：

| 层 | 内容 | M3 关系 |
| --- | --- | --- |
| L0  invisible 管道 | Compose foundation/runtime/animation、`MaterialExpressiveTheme` 主题根（motion scheme + 色彩传输）、material3-adaptive 窗口度量（M7）、Coil | 保留 |
| L1 适配层 | `theme/`：token 门面 + 种子色板派生 + 自有 Indication；`ui/primitives/`：Text/Icon/Surface/Divider 基元（foundation 实现，同名换 import） | 唯一 M3 接触点 |
| L2 自建组件库 | `ui/components/`：现有 App* 包装层内部全部换成自建实现 | 零 M3 组件 |
| L3 业务页面 | 只 import L1/L2；残留的 M3 直连（§六清单）逐期清理 | 零 M3 import |

**白名单物理管道**（不可见力学，保留 M3 实现、外观 100% 换自有）：

- sheet 拖拽锚点与平台窗口集成（M3 `SheetState` / `ModalBottomSheetProperties` 只出现在 `ui/components/AppSheetState.kt` 与 `MyModalBottomSheet.kt`，四端 `ModalBottomSheetDialog` actuals 收 `AppModalBottomSheetProperties`）——外观经 shape/containerColor/scrimColor/dragHandle 槽位全换，业务层用 `AppSheetState` / `AppModalBottomSheetProperties`；
- 顶栏折叠 nested-scroll（`TopAppBarScrollBehavior`/`rememberTopAppBarState`）——bar 外观自建，M3 类型只在 `ui/components/AppTopBarDefaults.kt` 内充当力学引擎，业务层用 `AppTopBarState` / `AppTopBarScrollBehavior` 读 heightOffset；
- 下拉刷新力学（`PullToRefreshBox`）——indicator 槽位换自有；
- snackbar 队列状态（`SnackbarHostState`）——host 外观自建；
- 菜单弹窗定位（`DropdownMenu` Popup 力学）——容器/行外观经参数与自有行内容全换；暴露式下拉的锚点与宽度匹配收在 `AppExposedDropdownMenuBox` 内，业务层不接触 `ExposedDropdownMenuAnchorType`；
- 动态取色（`dynamicLight/DarkColorScheme`，Android 12+ 可选项，只接管强调族）。

**非目标**：删除 material3 依赖本身。sheet 平台集成与 adaptive 度量仍需要它，删库零身份收益、纯增风险。

**可执行门禁**：新增 import 白名单检查脚本（`tools/check_m3_imports.*`），白名单 = L1 适配层 + 上述物理管道文件；业务代码出现白名单外 `androidx.compose.material3.*` import 即门禁红。白名单随分期收缩，E14-f 定稿。

## 四、「这也」设计语言定义

隐喻：**纸面、墨字、蓝批注**。内容是要读的刊物，蓝色是编辑的批注墨，交互反馈是纸面受压。

1. **层级：内容→人**。眉题（来源/话题 · 类型）→ hero 标题 → 摘要 → 底部署名行（头像+作者+赞同数）。作者从主角变署名，直接承载 A 论点。
2. **字阶：四档对比**。hero 22sp SemiBold / 正文 15sp / 元数据 13sp / 眉题 12sp。字重上限 600（E10 裁决：中文 700 在桌面/macOS 合成加粗糊笔画）。系统字体，零打包成本。
3. **蓝墨水签名**（自有母题，蓝从按钮色升级为排版语言）：
   - 眉题中的内容类型词（回答/文章/想法/视频）用 `primary` 蓝；
   - 底栏选中态 = 图标上方 **蓝色眉线**（2dp×20dp 短横线，刊物「当前栏目」记号）+ Fill 图标（onSurface）+ 蓝色标签（primary）；未选中 Bold 描边灰（onSurfaceVariant）；tab 行指示器统一同源眉线（20dp×3dp，选中 tab 中心下方）。E14-b 代码已落地（底栏/rail 共享 `AppNavigationItemContent`，AppTabs 指示器），形态已签核（2026-12-04，§十三.2）；
   - 键盘焦点环 = 2dp 蓝描边（桌面无障碍）。
4. **形状**：沿用 `AppRadius` 档位（E2 expressive 资产，数值不动），语义注释重写为自有口径；卡片 20dp、缩略图 12dp、控件全圆 pill。
5. **动效**：E13 供给原样（`MotionScheme` spring、`AppTokens.spatialSpec/effectsSpec`、`LocalReduceMotion`、TabCrossfade）。自建组件一律消费 token spec，禁止裸时长。减少动效承诺不变。
6. **反馈：去涟漪**。主题根把 `LocalIndication` 换成自有 Indication：按下 = 墨色 tint 加深（无涟漪扩散）、hover = 浅 tint（桌面）、focus = 蓝环。这是全 app 一次性「去 Material 味」的最大单点。减少动效时退 snap。按压反馈可见性须签核（Android 用户肌肉记忆变化）。
7. **图标**：Phosphor Regular→Bold 全组重生成（`tools/gen_icons.mjs` L311 字重一行改 + vendoring Bold SVG）；选中态 `*Fill` 语义不变；duotone 需生成器加 opacity 支持，列为可选 spike。品牌小狐：用户裁决用定稿原画、不改画不重绘（原画像素不动，仅按桶统一缩放 + 自适应安全区整幅缩进 6dp/边，露边由取样原画四角的 `#53C5F7` 补齐）；launcher / 应用内 logo / 桌面图标一次换入，monochrome 层删除（彩色定稿无法不改画派生单色），母版 1024 原样入仓。
8. **色板**：蓝种子 #1D9BF0 不变，X 手抄常量废弃，改种子 tonal 派生（§八）。
9. **文案**：知乎原生口径；唯一新造词「疑似 AI 生成」（F5 新功能，原生无对应词，待签核）。

## 五、FeedCard 新解剖（杂志式单列）

### 5.1 结构图

```
┌ 20 ┬──────────────────────────────────────────────────────┐
│    │ 眉题：来源/话题 · 类型词(蓝)      [负向质量徽章]      │  12sp SemiBold
│    │ 标题 hero（22sp，≤2 行，行高 1.3）                    │  主角，onSurface
│    │ 摘要（15sp，≤3 行，行高随阅读设置）    ┌────────┐    │  onSurfaceVariant
│    │                                        │ 96×96  │    │  右缩略图，12dp 圆角
│    │                                        └────────┘    │
│    │ (24dp 头像) 作者名(13sp) · 徽章 · 1.2万赞同   [⋯]    │  底部元数据行，40dp 触控
└────┴──────────────────────────────────────────────────────┘
      ← 分割线全宽，1dp outlineVariant
```

### 5.2 逐元素规格（对照现状 `FeedCard.kt`，690 行，本期顺带拆文件）

| 元素 | 现状 | 新版 | 理由 |
| --- | --- | --- | --- |
| 左头像列 | 40dp 永远占位（L368-410） | **删除**；头像降底部元数据行 24dp 圆形 | 层级翻转主刀；首字回退块规则保留（不挂共享元素） |
| 作者行 | 卡片第一行，15sp 粗名+徽章+details+⋯ | 降为**底部元数据行**：24dp 头像 + 13sp Medium 名 + compact 徽章 + 13sp 灰计数 details（strip 类型前缀，眉题唯一类型词，用户裁决 2026-12-04）+ ⋯（40dp 触控） | 作者变署名 |
| 标题 | 17sp SemiBold ≤2 行 | **22sp SemiBold ≤2 行，行高 1.3** | 字阶对比 |
| 眉题行 | 可选来源行 13sp（仅 showSourceLabel） | **12sp SemiBold**：来源/话题 + 类型词（蓝）；类型从 `feed.target` 推导，**纯逻辑须单测**；无法识别的类型不显示类型词，不造词 | 刊物眉题 + 蓝墨水签名 |
| 摘要/缩略图 | 15sp ≤3/4 行 + 右 88dp | 15sp ≤3 行；缩略图 88→**96dp** | feed 接口只给小尺寸缩略图 URL，不做全宽大图（放大必糊） |
| 想法九宫格 | ≤9 图 3 列 | 保留，位置不变 | 想法形态不动 |
| 分割线 | 68dp 缩进只铺内容列 | **全宽** 1dp | 左列没了，缩进语义消失 |
| 容器双样式 | divider（默认）/ card（16dp 圆角+发丝边） | 保留双样式与 `feedCardStyle` 偏好键；card 内解剖同步换新，圆角走 token 20dp | Q5 设置键不动 |
| 高度上限 | maxHeight 240dp（想法图卡豁免） | **280dp**，想法图卡仍豁免 | 截断只允许发生在摘要行数，不允许切掉元数据行 |
| 选中态 | secondaryContainer 0.55 铺满 | 不变 | |
| 字号/行高偏好 | PREF_FONT_SIZE/PREF_LINE_HEIGHT 缩放标题与摘要 | 不变；眉题与元数据行不随缩放（chrome 层） | 阅读偏好只管内容层 |
| 共享元素 | 标题 sharedBounds + 头像 sharedElement（E11） | 键与推导口径不变；**头像挂键移底部元数据行** | 真机回归项；降级预案=头像不挂键只留标题 crossfade |
| 按压反馈 | M3 涟漪 | 自有 Indication 墨色 tint | §四.6 |

### 5.3 质量信号分层（Q14=C）

| 信号 | 呈现 | 位置 |
| --- | --- | --- |
| AIGC 疑似（F5） | **醒目**：warning 色小徽章「疑似 AI 生成」 | 眉题行右端 |
| 质量屏蔽条目（isFiltered） | **醒目**：现有遮罩/降透明度形态保留 | 整卡 |
| 内容类型、话题/来源 | **安静**：12sp 眉题文字（类型词蓝） | 眉题行 |
| 官方徽章 | 安静：compact 随作者名 | 底部元数据行 |

## 六、组件自建清单（事实盘点：99 文件 import M3，107 符号，87 文件在 commonMain）

**迁移缝 = 现有 App* 包装层**。业务页面大多已走包装（AGENTS.md 规则），包装内部换自建实现，业务侧只换 import。

|  tier | 组件 | 现状载体 | 自建口径 |
| --- | --- | --- | --- |
| T1 基元 | Text/Icon/Surface/HorizontalDivider/Badge/Progress | M3 直连（Text 69 文件、Icon 54、Surface 28） | `ui/primitives/` 同名自建（foundation BasicText/Image/Box），业务侧仅换 import；Progress 自绘 |
| T2 控件 | AppButton 系 9 个、AppSwitch/Checkbox/RadioButton/Slider/FilterChip/SegmentedButton、AppTextField/OutlinedTextField | `AppButtons.kt`/`AppControls.kt` 包 M3 | 全部 foundation 自建：clickable/draggable/BasicTextField + 自有外观与状态色；四态矩阵逐个验收 |
| T3 导航 | AppMainNavigationBar/AppNavigationRail/AppTopAppBar 系 3/AppTab 系 4/FeedTopBar/AppScaffold | 包 M3 NavigationBar/Rail/TopAppBar/Tab/Scaffold | **完全自建**（身份关键）：底栏蓝色眉线选中态；rail 同源语言；顶栏外观自建、折叠力学白名单；Scaffold 用 foundation Box+insets 自建。**E14-b 已落地**：AppScaffold=primitives Surface+SubcomposeLayout（contentWindowInsets 默认 foundation systemBars，放弃 M3 的 union(displayCutout) 差异；floatingActionButtonPosition 零消费方已删）；AppTopBar 自建单行/大顶栏，TwoRowsTopAppBar 折叠力学 internal 化保留；AppTabs 移植 TabBaselineLayout+眉线指示器 |
| T4 弹层 | AppAlertDialog/AppDropdownMenu 系/MyModalBottomSheet/SettingItem 系 4/snackbar host/DatePicker（DailyScreen）/PullToRefresh indicator | `AppOverlays.kt`/`MyModalBottomSheet.kt`/平台 actuals | Dialog 用 foundation Dialog 自建；菜单外观全换、Popup 力学白名单；sheet 外观全换、锚点力学白名单；**MyModalBottomSheet 现用 M3 internal API（DraggableAnchors/Strings/getString，L58-61）是欠债，本期清偿**；DatePicker 日历网格自建、日期状态纯逻辑自有；snackbar host 自建（含 macosMain 平台文件） |
| T5 物理白名单 | sheet 锚点/平台窗口、顶栏折叠、下拉力学、snackbar 队列、菜单定位、动态取色、adaptive 度量 | §三清单 | 保留，外观槽位全换 |

**业务页 M3 直连清理**（包装层之外的残留，逐期随触碰迁移，E14-f 扫尾）：ArticleScreen、FollowScreen（Badge/BadgedBox/TabRowDefaults）、DailyScreen（DatePicker 全家）、CommentScreen（ExposedDropdownMenuBox）、CollectionBrowseScreen、PinScreen、WritePinScreen、AccountSettingScreen、account/*（LoginScreen/QrLogin/PhoneLoginPane）、markdown/RenderMarkdown、util/HtmlText、util/ProvideContentColorTextStyle、AdaptiveListDetail、AnswerEndorsementChip、article/ArticleActionsMenu、article/ArticleSheets、ZhihuMain（ScaffoldDefaults）。

**平台文件**（macOS 本机不可编译，改动最小化 + 阻塞记账）：四端 `ModalBottomSheetDialog.*.kt`（收 `AppModalBottomSheetProperties`，M3 properties 的转换只在 `AppSheetState.kt`）、`MacosUserMessageHost.kt`（snackbar 外观）、`PlatformTheme.*.kt`/`AndroidThemeSupport.kt`（色板派生接线）。

**测试迁移**：`JvmPerfBaselineTest`（harness 现渲染 M3 NavigationBar，随组件迁移并记录测量口径连续性）、`ThemeColorSchemeTest`（色板派生纯逻辑，重写断言）、`QrLoginPaneTest`/`AppErrorStateJvmTest`（harness import 迁移）、`ReadingPlayerUiInstrumentedTest`（刷新球锚点迁移，§七）。

## 七、刷新范式（Q15=A / Q16=A，新闻 app 标准）

- **下拉刷新**：保留（FeedPullToRefresh/PullToRefreshBox 全覆盖），indicator 换自有蓝墨弧。
- **单击当前 tab**：回顶部，沿用 `tapToScrollToTopEnabled` 开关与 `scrollToTopTrigger`（ZhihuMain L239/L730），不变。
- **双击当前 tab（新增）**：~300ms 窗口内第二次点击 = 回顶部 + 刷新，对全部 feed tab 生效（首页/关注/热榜/日报）；不受回顶部开关限制；同 tab 重选本就不触发 E13 crossfade，无冲突。**双击窗口判定是纯时间窗状态机，须单测**。桌面鼠标双击同逻辑，三端一致。
- **删 feed 悬浮球 ×5**：HomeScreen/FollowScreen×2/HotListScreen/SearchScreen 的 DraggableRefreshButton 移除（搜索页为清单外第 5 处，用户裁决 2026-12-04 并入：push 页面非底栏 tab、已有 FeedPullToRefresh 兜底）；位置偏好键（`fabRefresh-x/-y` 等）按 E9 先例成惰性垃圾（不读不写不迁移）。悬浮球是上游知乎++的标志性元素，删除本身即强第一眼差异。
- **保留球 ×3 + debug 球 ×1**：文章详情刷新球、收藏夹「随机浏览」球（COLLECTION_BROWSE_RANDOM_REFRESH_BUTTON_TAG，功能入口语义非刷新）、朗读播放条球；外观随新语言换质感。HomeScreen「copyAll」球为 debug-only 开发者工具（isDebuggable 门控，release 不可见，复制调试数据唯一入口），用户裁决保留。
- **androidTest 锚点迁移**：ReadingPlayerUiInstrumentedTest 现用 HOME_REFRESH_BUTTON_TAG 定位播放条，迁移到底栏 `nav_tab_*` tag。
- **触觉接线后置**：下拉阈值 tick（#1）与双击刷新 Confirm（#2）的锚点在本期组件，但 b 期只做结构迁移，触觉统一在 E14-d 接线（`docs/haptics-research.md` §五/§九裁决）。

**落地口径（E14-b，2026-12-04）**：双击状态机 `TopLevelDoubleTapDetector`（windowMillis=300、时钟可注入、命中即消费两锚点——三连击只触发一次，commonTest 8 例）。ZhihuMain onClick 判定序：先无条件记录锚点 → 未选中走 onSelect → 已选中且双击且 feed tab（首页/关注/热榜/日报）走 `refreshTrigger++` → 否则按回顶开关走 onReselectCurrent（双击不受回顶开关限制）。4 页消费 refreshTrigger：cached Int + `LaunchedEffect(refreshTrigger, isActive)`，仅活跃页回顶+刷新（Follow 双子页各自门控，Daily 走 doRefresh）；scrollToTopTrigger effect 统一改 HotList 范本（action 门外算、isActive 门、cached 恒更新）。删球 ×5 已落地：4 个刷新球 tag 全仓删除零引用，copyAll 球改 `isDebuggable` 门控；ReadingPlayerUiInstrumentedTest 锚点迁移到 `nav_tab_account`（断言语义保留）。push 路由（composable<HotList>/<Follow>/<Daily>）不传 refreshTrigger，双击刷新只覆盖 pager 内 4 页。`showRefreshFab` 开关 UI 与搜索条目已删（E14-c），偏好键保留（Q5 不动既有键）。白名单删 3 行（ZhihuMain/HotListScreen/DraggableRefreshButton 现零 M3 import）。

## 八、Token 与色板变更

### 8.1 AppFeedMetrics（`AppTokens.kt`，语义注释删「参考 X」口径）

| Token | 现值 | 新值 |
| --- | --- | --- |
| avatarSize | 40dp | **24dp**（语义=署名头像） |
| avatarGap | 12dp | **8dp** |
| rowPaddingH | 16dp | **20dp** |
| rowPaddingV | 12dp | **16dp** |
| thumbnailSize | 88dp | **96dp** |
| dividerInset | 68dp 缩进 | **删除**（全宽；消费者 FeedCard/FeedSkeletonList） |
| 新增 eyebrowGap / titleGap / metaGapTop | — | 4 / 8 / 12dp |
| cardPadding / hairline / thumbnailCorner / iconButtonSize / metaGap | 14/1/12/40/6dp | 不变 |

字阶：卡片标题 17→**22sp**；作者名 15sp SemiBold→**13sp Medium**；新增眉题 **12sp SemiBold**（行高 16sp）；正文 15sp、次要 13sp 不变。主题根双层字阶（E10）不动。间距/形状/动效档位沿用。

**落地口径（E14-a）**：容器 = `primitives.Surface(onClick)`（card 形态）/ Column+clickable（divider 形态）；divider 形态解剖挂 `weight(1f, fill=false)` 把 1dp 发丝线纳入高度预算，摘要行同档 weight，截断只压摘要。**高度预算仅在有 maxHeight 上限时启用**：LazyColumn 条目主轴约束无界，Row/Column 测量策略给加权子件的目标空间是 mainAxisMin（fill=false 即 0），想法图卡豁免上限若仍挂 weight 会把整棵子树压到 0 高（截图取证：文字全灭、图块在 y=0 重叠）；故豁免时容器与摘要行都不挂纵向 weight，内容取自然高度（否决性结论注释在 `FeedCard.kt`）。FeedCard 签名不变仅默认值改：maxHeight 240→280.dp、horizontalPadding→`AppTokens.feed.rowPaddingH`（PeopleScreen 3 处 4.dp override 不受影响）。想法图件形态沿用旧版（1 图 1/3 宽、2–4 单行等分、≥5 九宫格 take(9)+N）。类型词去重（用户裁决 2026-12-04）：眉题唯一类型词——来源文案以类型词结尾时合并进眉题染蓝、不追加「 · 类型」；署名行 details 取 `target.detailsText` strip「类型 · 」前缀只留计数，不采 `item.details` 拼接的 actionText 后缀（来源/动作已由眉题承载），消解关注流三重重复。

### 8.2 色板：X 手抄 → 种子 tonal 派生（`Color.kt` 重写）

- **种子 #1D9BF0 不变**（用户「蓝色保持不变」）；primary/secondary/tertiary/neutral/neutralVariant 全族由种子经 M3 tonal 派生算法产出（算法是 M3E 原生工具，派生结果是我们的色板），浅色/暗色各一套，替代 X 手抄常量与 X dim 暗色。
- **语义色值保留**（success #00BA7C / warning #FF7A00 / danger #F4212E / like #F91880，亮暗同值、不跟种子），常量改名去 X 前缀（XSuccess→AppSuccess 等），`AppSemanticColors` 结构不变。
- 动态取色可选项不变（只接管强调族）；`ThemeColorSchemeTest` 重写为派生断言（纯逻辑单测）。
- **签核门**：E14-0 落地前出亮/暗新旧对照截图，用户点头才提交（灰阶与暗色底会整体偏移，这是「抛去 X 参考」的直接后果，蓝主色相不变）。

## 九、分期（7 期，各自独立提交、门禁全绿、临时 JVM 截图核对后即删）

> 工期诚实口径：C 档按月计。每期结束 app 可运行可发布；期间存在 transient 不一致（新 feed + 旧控件），按期序收敛，E14-f 全局走查清零。

| 期 | 内容 | 关键验收 |
| --- | --- | --- |
| **E14-0 语言基座** | design.md 重写为这也语言；`ui/primitives/` 基元；自有 Indication（去涟漪）+ 主题根注入；token 门面；种子色板派生 + 字阶表 | 门禁；亮暗色板对照签核；按压/hover/focus 反馈签核；基元白名单外零 M3 import |
| **E14-a feed 身份** | AppFeedMetrics 新值；FeedCard 自建重写（拆容器/解剖/想法图三件）；眉题类型推导（单测）；质量信号分层；骨架屏镜像；共享元素挂键迁移 | 门禁；首页/热榜/想法卡/长标题/屏蔽条目截图核对；feed_first_frame 同机况背靠背 A/B 无 >10% 回归（已落地：23.464→19.089ms，−18.6%；旧基线 29.7/21.080 随机况漂移，判定口径见 §8.1 与 roadmap） |
| **E14-b 导航与刷新范式** | 底栏/rail/顶栏/Scaffold 自建（蓝色眉线选中态）；双击刷新状态机（单测）；删 feed 球 ×5（含搜索页，裁决 2026-12-04）；androidTest 锚点迁移；位置键惰性化 | 门禁；底栏亮暗截图；E13 crossfade/横滑/减少动效真机不回归；双击刷新真机验收。**状态：代码已落地（含单测 8 例、锚点迁移、白名单收缩）；眉线截图签核通过（2026-12-04）；真机验收通过（2026-12-04，Xiaomi 2210132C：眉线选中态、双击刷新回顶+拉新，证据包签核）** |
| **E14-c 控件与设置页** | T2 控件全自建；SettingItem 系内部换新（结构/偏好键不动）；设置页走查 | 门禁；每控件四态矩阵（default/pressed/disabled/error+selected）截图核对；桌面焦点/键盘走查。**状态：代码已落地（15 控件自建、SettingItem 换新、23 文件迁移、app 2 处补漏）；run9 矩阵全绿 + 键盘走查 9/9，10 张关键截图签核通过（2026-12-04），临时用例与截图已删；5 缺陷像素实证闭环、衬环裁决落地；真机走查通过（2026-12-04：账号页 SettingItem/搜索框/品牌 logo、外观页分段/开关/滑杆/pill 按钮），full/macOS 阻塞记 roadmap** |
| **E14-d 弹层与反馈** | Dialog/菜单/sheet/snackbar/DatePicker/下拉 indicator 自建外观；MyModalBottomSheet internal API 欠债清偿；macosMain snackbar 平台文件；**触觉落地**（调研定稿 `docs/haptics-research.md`，用户裁决 2026-12-04：P0 全 + P1 + 主按钮按压轻 tick，卡片整体按压不加；主题根门控 + 新键 `hapticFeedbackEnabled` 默认开、跟随系统触摸振动；b 期锚点 #1 下拉阈值 / #2 双击刷新在本期接线；macOS 触觉不做） | 门禁；弹层亮暗截图；sheet 拖拽/嵌套滚动真机回归；触觉四象限真机取证（系统开关 × app 开关，须物理手指，adb 注入 tap 不触发手势触觉）；macOS 缺口记 roadmap。**状态：d1 触觉门控与接线、d2 弹层外观自建、d3 sheet 重建均已提交；d3 外观签核通过（2026-12-04，24dp 顶角 + `surfaceContainerHigh` 亮暗两图）；待真机触觉四象限（物理手指）与 sheet 拖拽/嵌套滚动回归** |
| **E14-e 图标与品牌** | Phosphor Bold 全组重生成 + 全 app 核对；品牌图标换用户定稿原画（已落地，不改画） | AppIconsTest 过；18/20/24dp 三尺寸截图核对（粗描边不糊，个别回退 Regular 并注记 manifest）；品牌部分出口=原画各桶 JVM 截图核对（已过）+ launcher 真机掩膜观感签核通过（2026-12-04，HyperOS squircle 裁切放大无裁切）。**状态：Bold 全组重生成已落地，105 属性（94 描边 + 11 实心）；18/20/24dp 亮暗四图签核通过（2026-12-05），无图标需要回退 Regular；临时用例与截图已删** |
| **E14-f 收口与验收** | 业务页 M3 直连扫尾；import 白名单门禁定稿；ui-redesign-x.md 重写收口；六页亮暗真机走查；5 秒盲测 | 盲测两条全过；白名单外零 M3 import；roadmap 收口。**状态：f1 已落地（2026-12-05，`AppTheme` token 门面 + 4 基元换 import，白名单 119→111 条）；f2 已落地（badge 与下拉刷新统一、顶栏色彩与折叠力学类型自有化、下拉锚点与箭头自有化、sheet 状态与属性自有化、列表行自有化，白名单 111→83 条，业务层 `ListItem` / `TopAppBarDefaults` / `pulltorefresh` 直连清零）；f3 已落地（平台面三个 Activity 与 lite/full 四屏迁自有组件，视频播放器新增自绘轨道与 20dp 触控槽，测试面脚手架换基元与 `AppButton`/`AppAlertDialog`，白名单 83→73 条）；f4a 已落地（2026-12-05：14 个业务页清 opt-in 残留、36 个组件/基元完成 token 与基元迁移，白名单 73→32 条）；f4b 文档收口已落地（`ui-redesign-x.md` 重写为「这也」收口记录，plan / design / guide / roadmap 同步）；真机走查与盲测仍受设备/素材阻塞** |

**落地口径（E14-d，2026-12-04）**：d1 触觉——新增 `hapticFeedbackEnabled` 默认开，主题根把 `LocalHapticFeedback` 换成静默实例，关闭时全部接线点一次生效；与 reduce-motion 相互独立，系统「触摸振动」是其上第一层门。P0 接线：下拉到位阈值、双击刷新、菜单展开、赞/收藏/关注结果（ViewModel 无组合上下文，显式传入门控实例；Confirm 只在 try 末尾发一次防双发）；P1：设置开关带方向 ToggleOn/ToggleOff，档位滑杆跨段 SegmentFrequentTick，连续滑杆与同档内不发；P2：主按钮（AppButton/FAB/扩展 FAB）按压轻 tick，次要按钮与图标按钮不发；卡片与 Surface.onClick 不加触觉，macOS 不做。d2 弹层——`AppAlertDialog`、菜单项、`AppSnackbar`、`AppDatePickerDialog` 与下拉指示器外观自建，日期网格纯逻辑落在 `calendarGrid` 并有单测，macosMain snackbar 平台文件同步换外观，M3 只留 Popup/队列/下拉力学与 Popup 定位白名单。d3 sheet——见 §十三.7。剩余为设备级验收，不阻塞其余期。

**落地口径（E14-e，2026-12-05）**：`tools/gen_icons.mjs` 默认字重由 Regular 改 Bold，下载路径与本地文件名统一为 `<name>-bold.svg` / `<name>-fill.svg`（`svgPath` 按字重拼后缀），94 个 Bold SVG vendoring 进 `tools/icons/phosphor/bold/`；`manifest.json` 补回 d2 曾手改生成文件补入的 `KeyboardArrowLeft`（`caret-left`），生成结果与清单一致、无手改漂移。生成后注册表 105 项（94 描边 + 11 实心），`AppIconsTest` 的画布/重名/无 Material Icons 三条约束全部通过。视觉用临时 JVM 用例渲染全量网格与 18/20/24dp@2.75x 尺寸条（亮暗各一组），核对结果为无图标需回退 Regular，签核后用例与截图已删除，不留测试与产物。

**落地口径（E14-f1，2026-12-05）**：新增 `theme/AppTheme.kt` 作为 L1 token 门面，`colors` / `type` / `shapes` 只转发 M3 主题传输管道（`@ReadOnlyComposable`），色板派生与字阶表仍归 `ZhihuTheme`；业务层 45 个文件的 `MaterialTheme.colorScheme/typography/shapes` 统一改为 `AppTheme.*`。`Text` / `Icon` / `Surface` / `HorizontalDivider` 四个基元按「同名换 import」迁到 `ui/primitives/`（43 个 commonMain 业务文件），基元 `Text` 的 AnnotatedString 重载补 `inlineContent` 参数（评论页与通知页的内联表情依赖它，签名语义与 M3 一致）。白名单同步收缩：9 个已无 M3 import 的文件出列、`AppTheme.kt` 入列，条目 119→111，`check_m3_imports` 0 stale。剩余直连（`Badge/BadgedBox`、`pulltorefresh`、`ExposedDropdownMenu` 系、`rememberModalBottomSheetState`、`ListItem`、`TopAppBarDefaults`）留 f2。

**落地口径（E14-f2a，2026-12-05）**：新增 `ui/components/AppBadge.kt`（`AppBadge` / `AppBadgedBox`），按 M3 无 ruler 分支的解析值移植偏移数学（圆点 6dp、胶囊 16dp、有内容偏移 12/14dp、圆点 6/6dp），`AppBadge(text: String?)` 以参数替代 M3 的 content lambda；HomeScreen、FollowScreen、NotificationScreen 共 5 个角标换用。新增 `AppPullToRefresh`（落在 `ui/components/FeedPullToRefresh.kt`），统一 `InkPullIndicator` 外观并把「越过阈值」触觉接线收进来，`FeedPullToRefresh` 改为委托它；CollectionBrowse / Daily / Notification / NotificationTimeline / PrivateMessage 五个直连页面迁移，业务层 `pulltorefresh` 直连清零。`AppBadge` 与 M3 `Badge` 用临时 JVM 用例同屏渲染（图标 24dp、头像 56dp、文本三种锚点，圆点 / 1 / 99+ / 8 / 12 五种角标，亮暗各一组，density 2x），逐像素比对 0 差异，签核后用例与截图已删。

**落地口径（E14-f2b，2026-12-05）**：新增 `ui/components/AppTopBarDefaults.kt`，把顶栏的色彩槽位、折叠状态与默认值收成本项目类型：`AppTopBarColors`（6 个槽位，含 `subtitleContentColor`）、`AppTopBarState`（包装 M3 state，写入仍由其 setter 钳制到 `[heightOffsetLimit, 0]`）、`rememberAppTopBarState()`、`AppTopBarScrollBehavior`（自有 interface）、`AppTopBarDefaults`（insets / contentPadding / 64·112·136·152dp / `topAppBarColors()` / `exitUntilCollapsedScrollBehavior` / `enterAlwaysScrollBehavior`）。`exitUntilCollapsed` 与 `enterAlways` 都包装 M3 行为以保折叠与吸附零力学漂移，两行顶栏的定制 `EnterAlwaysScrollBehavior` 直接实现自有 interface，因此 `TopAppBarState` 的钳制语义只保留在包装的 setter 里。`AppTopBar.kt` 与 `TwoRowsTopAppBar.kt` 全量换自有类型、`MaterialTheme.typography` → `AppTheme.type`；15 个业务文件把 `TopAppBarDefaults.*` 换成 `AppTopBarDefaults.*`，11 个非 dropdown 文件移除 `ExperimentalMaterial3Api` opt-in 与 import。等价性用临时 JVM 用例核对：亮暗各一组下 6 个色彩槽位与 M3 `topAppBarColors()` 默认值逐项相等，四个高度与 contentPadding 与 M3 token 一致，跑过后用例已删。白名单同步：11 个已无 M3 import 的文件出列（含 `AppTopBar.kt`）、`AppTopBarDefaults.kt` 入列，条目 111→100，`check_m3_imports` 0 stale。

**落地口径（E14-f2c，2026-12-05）**：`ui/components/AppOverlays.kt` 新增 `AppExposedDropdownMenuBox` + 作用域 `AppExposedDropdownMenuBoxScope`：锚点定位、宽度匹配与弹窗焦点力学仍走 M3 `ExposedDropdownMenuBox`（plan §三 T5 白名单），但业务层不再接触 `ExposedDropdownMenuAnchorType`、`ExposedDropdownMenuDefaults` 与 M3 的 scope 类型。锚点类型统一为 `PrimaryNotEditable`（本项目下拉全是只读展示 + 选择），`menuAnchor(enabled = false)` 保留「只复用锚点、展开由行内动作决定」的评论页用法；菜单外观与 `AppDropdownMenu` 同槽位，箭头新增 `AppDropdownChevron`（`AppIcons.KeyboardArrowDown`、24dp、展开静态 `rotate(180f)`，与 M3 `TrailingIcon` 的旋转语义一致，图形换成本项目注册表）。7 处下拉迁移（外观 2、内容过滤 2、系统更新 1、评论页 1、马甲号选择 1）；顺带补迁 f1 漏掉的 `CommentAccountSelector`（`MaterialTheme.*` → `AppTheme.*`、四个基元换 import），并把 5 个已无 M3 import 的文件移出白名单（100→95）。箭头用临时 JVM 用例按真实 `SettingItem + AppOutlinedTextField` 组合渲染亮暗 × 收/展，并同屏放 M3 默认箭头作对照：收展方向、24dp 槽位、跟随文本色均正确，签核后用例与截图已删。

**落地口径（E14-f2d，2026-12-05）**：新增 `ui/components/AppSheetState.kt` 作为 sheet 自有类型边界文件，M3 `SheetState` 的 opt-in 只留在这一处（`@file:OptIn`）。`AppSheetState` 用转发类而非 typealias（typealias 会把 `ExperimentalMaterial3Api` 的 opt-in 要求传播到每个使用者，已实测）：对外只暴露业务用到的 `isVisible` / `hasExpandedState` / `requireOffset()` / `show()` / `hide()`，力学与锚点仍走 `internal val m3State`；`rememberAppModalBottomSheetState(skipPartiallyExpanded)` 语义与 M3 同名参数一致。`AppModalBottomSheetProperties` 是 `@Immutable data class`（返回键 / 点击遮罩两布尔，默认值对齐 M3），`internal fun toPlatform()` 负责转成 M3 类型。`MyModalBottomSheet` 公共签名换成自有类型、去掉公共 `@ExperimentalMaterial3Api`（改为函数级 `@OptIn`），内部用 `m3State` 别名访问 `settle` / `offset` / `isAnimationRunning` 等 internal 力学，平台 dialog 调用点做 `properties.toPlatform()`；`MacosModalBottomSheetDialog` 的 expect/四端 actual 也改收 `AppModalBottomSheetProperties`，因此业务侧与平台侧都不再出现 M3 properties。业务迁移 7 个文件：`WriteAnswerScreen`、`WritePinScreen`、`ArticleActionsMenu`、`ArticleSheets`（2 处）、`CommentScreenComponent`（2 处）、`WriteContentPreviewSheet`、`SegmentHighlight` 的 `rememberModalBottomSheetState` / `ModalBottomSheetProperties` 换自有类型并删 `@OptIn`，同时把 `MaterialTheme.*` 与 `Text` / `Icon` / `Surface` / `HorizontalDivider` 换 `AppTheme.*` / 基元；`ReadingPlayerBar` 的 sheet 与主题引用同步迁移，`ListItem` / `ListItemDefaults` 留给 ListItem 批次。白名单同步：11 个已无 M3 import 的文件出列（7 个业务文件 + 4 端 dialog actuals）、`AppSheetState.kt` 入列，条目 95→85，`check_m3_imports` 0 stale。类型层改动，外观与力学零变化，不另做截图签核；sheet 拖拽/嵌套滚动仍待真机补看。

**落地口径（E14-f2e，2026-12-05）**：新增 `ui/components/AppListItem.kt`，`ListItem` 的自有实现——`primitives.Surface` 承载容器色/内容色/tonal/shadow，内容区用 `MultiContentMeasurePolicy` 复刻 M3 测量策略（1/2/3 行 56/72/88dp、水平 16dp、leading/trailing 各 16dp 内间距、3 行顶内边距 12dp 且顶对齐、1/2 行垂直居中、辅助行 intrinsic 高 >30sp 按 3 行处理、宽度有界时铺满）。与 M3 的差别只在类型面：容器/头部/辅助/眉题/leading/trailing 六色与两个 elevation 显式传参，字阶固定 headline=`bodyLarge`、supporting=`bodyMedium`、overline/trailing=`labelSmall`，业务侧不再接触 `ListItemColors` / `ListItemDefaults`。迁移 3 个文件 6 处：`BlocklistSettingsScreen`（关键词 / 用户 / 话题 / 屏蔽内容 4 处）、`ReadingPlayerBar` 队列项（保留 `secondaryContainer` / `surfaceContainerLow` 自定义容器色）、`VotersSheet` 投票者行（顺带清掉 `MaterialTheme` / `Text` 与 `@OptIn(ExperimentalMaterial3Api)` 残留，改 `AppTheme` + 基元 `Text`）。几何等价用临时 JVM 用例与 M3 `ListItem` 同屏对照：1 行 / 2 行带头像+尾图标 / 3 行 / 多行辅助行 / 自定义 `titleSmall`+`bodySmall` 五种场景，`diffPixels=0`、子元素坐标完全一致，签核后用例与截图已删。白名单同步：3 个已无 M3 import 的文件出列、`AppListItem.kt` 入列（只读 `LocalContentColor`，与其它 L2 组件同口径），条目 85→83，`check_m3_imports` 0 stale；业务层 `ListItem` 直连清零（`app/src/full/.../NLPKeywordManagementScreen.kt` 仍在白名单，随 f3 平台面处理）。

**落地口径（E14-f3，2026-12-05）**：平台面与测试面迁到自有组件。`VideoPlayerActivity`：`TopAppBar` → `AppTopAppBar` + `AppTopBarDefaults.topAppBarColors`、`IconButton` → `AppIconButton`、`DropdownMenu` / `DropdownMenuItem` → `AppDropdownMenu` / `AppDropdownMenuItem`（保留深灰容器色与 8dp 圆角）、`Slider` → `AppSlider`（新增可选 `track` 槽位承载自绘 8dp 缓存/进度双色轨道，`slotHeight = 20.dp` 收紧紧凑浮层的触控槽；thumb 与手势逻辑不变）、`Surface` / `Text` / `Icon` → 基元，删两处 `@OptIn(ExperimentalMaterial3Api::class)`。`QRCodeScanActivity`：`MaterialTheme.*` → `AppTheme.*`，`Text` / `Icon` → 基元，删 opt-in。`WebviewActivity`：`Surface` → 基元。lite / full 各两个屏幕（`NLPKeywordManagementScreen`、`SentenceSimilarityTestScreen`）：`Text` → 基元；full 的 NLP 另把 `ListItem` → `AppListItem`、`HorizontalDivider` / `Icon` / `MaterialTheme` 换自有；full 的 SentenceSimilarity 顺带修 `TopAppBarDefaults` → `AppTopBarDefaults` 类型不匹配（原文件已是 `AppTopAppBar` 却仍传 M3 默认值，full 变体此前从未编译过）。测试面：`QrLoginPaneTest` 的 `MaterialTheme {}` → `ZhihuTheme {}`，`AppErrorStateJvmTest` 与 `ZhihuMainNavigationInstrumentedTest` 的 `Text` / `Button` / `AlertDialog` 换基元与 `AppButton` / `AppAlertDialog`。`JvmPerfBaselineTest` 与 `ArticleScreenInstrumentedTest` 刻意保留 M3：前者 M3 `NavigationBar` 是成本对照组，后者需要自定义 M3 色板（`outlineVariant = Magenta`）验证分隔线取色；两处都在类注释写明理由并留在白名单。白名单 83→73 条（10 个文件出列），`check_m3_imports` 0 stale。视频播放器 20dp 槽滑动条与 36dp 工具栏按钮外观待真机补看。

**落地口径（E14-f4a，2026-12-05）**：白名单定稿，分两段做完。第一段清纯 opt-in 残留：14 个业务页（`HomeScreen`、`SearchScreen`、`TopicScreen`、`QuestionScreen`、`PinScreen`、`FollowScreen`、`CollectionScreen`、`CollectionBrowseScreen`、`CollectionContentScreen`、`OnlineHistoryScreen`、`AccountSettingScreen`、`ArticleScreen`、`BlockedFeedHistoryScreen`、`ColorSchemeScreen`）删除已无 M3 符号依赖的 `ExperimentalMaterial3Api` / `ExpressiveApi` import 与 `@OptIn`。第二段做组件层迁移：36 个 `ui/components` 与 `ui/primitives` 文件把 `MaterialTheme.colorScheme` / `typography` / `shapes` 换成 `AppTheme.colors` / `.type` / `.shapes`，`Text` / `Icon` / `Surface` 换 `ui/primitives` 同名基元，3 个只剩 opt-in 的弹窗组件删注解。`AppTheme.*` 是 `@ReadOnlyComposable` 直接转发 `MaterialTheme.*`，基元与 M3 同名同签名，因此本期是纯名字面迁移、零视觉变化，按类型层改动口径不另做截图签核。白名单 73→32 条（30 个文件 + 2 行说明），只剩三类：L1 适配层（`theme/` 全部、`ui/primitives/`、`util/ProvideContentColorTextStyle.kt`、平台主题 actuals、主题色板单测）、承担不可见力学的组件边界（`AppWindowSizeClass` 窗口度量、`AppScaffold` insets、`AppTopBarDefaults` / `TwoRowsTopAppBar` 折叠、`AppSheetState` / `MyModalBottomSheet` 锚点、`AppOverlays` 下拉锚点与菜单定位、`AppSnackbar` / `UndoMessageHost` 队列、`AppButtons` / `AppControls` / `AppListItem` / `AppTabs` / `AppTextFields` 的主题传输管道、`FeedPullToRefresh` 下拉力学、`MacosUserMessageHost` 平台 snackbar），以及刻意保留 M3 的两个测试（`JvmPerfBaselineTest` 的成本对照、`ArticleScreenInstrumentedTest` 的自定义色板）。`check_m3_imports` 0 stale；`assembleLiteDebug`、4×ktlint、`:shared:jvmTest` 全绿。

**落地口径（E14-f4b，2026-12-05）**：文档收口。`docs/ui-redesign-x.md` 从「借 X 时间线语言」整篇重写为「这也」收口记录，只保留三件事：推翻了什么（X 骨架能抄结构、抄不来身份）、现在是什么（内容→人的层级、22/15/13/12 四档字阶、`#1D9BF0` 种子派生、Expressive 形状与 E13 动效、去涟漪按压与触觉分级）、代码地图与三类白名单口径；文末保留「从 X 方案里仍成立的结论」与「明确作废」两张清单，避免后续把已推翻的 68dp 缩进、三档字号重新捡回来。同批同步：`design.md` 迁移状态表把 E14-d/e/f 从「待做」改为实际落地状态，`ai-ui-design-guide.md` 的视觉体系、动态取色说明、已删开关段与新增 UI 检查清单四处旧 M3 口径改为「这也」+ 白名单门禁，`roadmap.md` E14 行补 f4a/f4b。至此 E14 代码面与文档面收口完成，剩余为设备级走查与 5 秒盲测。

## 十、验收口径

1. **5 秒盲测（最终出口）**：没看过的人并排看两个 app 首页截图，①立刻说出「不是同一个」并指出 ≥1 **结构**差异；②一句话说出这也「为什么用你」。对照图从上游 GitHub README/Release 取证（仓库内现无上游截图），取不到请用户提供，**不得用本 fork 旧截图冒充上游**。
2. **门禁**：`assembleLiteDebug` + 4×ktlint + `:shared:jvmTest` + **import 白名单检查**；动 androidTest 引用面加跑 `:app:compileLiteDebugAndroidTestKotlin`。
3. **测试纪律**：纯展示层不写单测；双击窗口状态机、眉题类型推导、色板派生、日期状态等纯逻辑必须有单测。
4. **组件状态完整性**：每个自建控件过四态矩阵 + 桌面焦点/键盘；无响应的地方不放可点样式（design.md 契约延续）。
5. **真机**（Xiaomi 2210132C 通道已打通，操作前须用户许可）：共享元素 hero 迁移、底栏 crossfade、双击刷新、sheet 拖拽、按压反馈观感、滚动掉帧。设备级缺口照实记 roadmap，不得用构建冒充。
6. **性能**：自建 Indication 禁止每帧分配；E14-a 前后跑 `JvmPerfBaselineTest` 对比 `feed_first_frame`（口径见 `docs/perf-baseline.md`），harness 迁移记录测量连续性。

## 十一、影响面

**文档**：`docs/design.md` 重写为这也语言文档（E14-0）；`docs/ui-redesign-x.md` 全部决策作废（已加横幅，E14-f 重写收口）；`docs/roadmap.md` E14 行随分期更新。

**代码**（99 文件 M3 import 面）：`theme/`（Color/AppTokens/Theme/Type + 平台 actuals）、`ui/primitives/`（新增）、`ui/components/`（包装层内部重建 + FeedCard 拆分）、业务页直连清理（§六清单）、`tools/gen_icons.mjs` + `tools/icons/`、launcher/启动图素材、import 检查脚本（新增）。

**明确不动**：`NavDestination.kt` 路由树、全部设置偏好键（含 feedCardStyle/tapToScrollToTopEnabled/dynamicColor；球位置键惰性化）、账号数据、E13 动效供给（MotionScheme/spec 函数/TabCrossfade/LocalReduceMotion）、M7 断点与分栏逻辑、三端共享架构（commonMain 承载组件，平台 actual 只动物理必需处）。

## 十二、风险与真实代价（C 档代价表，用户已知情选择）

| 风险/代价 | 处置 |
| --- | --- |
| 工期按月计 | 7 期各自独立可发布；身份关键面（feed/导航）前置，先拿盲测收益 |
| 交互原语自建（按压/焦点/无障碍/触控区） | Indication 与基元在 E14-0 一次做对；四态矩阵逐控件验收；foundation 提供手势/焦点/语义底座，不重造物理 |
| macOS 盲区（本机不可编译） | 平台文件改动最小化（sheet Properties 白名单保留、snackbar 仅换外观）；缺口照实记 roadmap 阻塞 |
| 去涟漪改变 Android 肌肉记忆 | 墨色 tint 必须清晰可见；E14-0 反馈对照签核，不满意可回调 tint 强度 |
| transient 不一致（迁移期新旧混排） | 期序按可见面分组；每期内部自洽；E14-f 走查清零 |
| 色板整体偏移（灰阶/暗色底） | E14-0 亮暗对照签核门；蓝主色相不变 |
| sheet internal API 欠债 | E14-d 清偿；若力学重建成本失控，白名单保留 M3 锚点实现并注记（外观仍全自有） |
| 共享元素头像挂键迁移观感 | E14-a 真机回归；降级预案=头像不挂键只留标题 crossfade |
| 280dp 上限截断超长标题卡 | 最长标题用例截图核对；截断只允许在摘要行数 |
| Bold 描边 18dp 发糊 | 三尺寸核对；个别回退 Regular 注记 manifest |
| 每卡文本布局成本上升 | 基线对比 >10% 回归即定位，不许无基线数字宣布完成 |
| ~~品牌重绘签核阻塞~~ 已解除：用户裁决用定稿原画不改画，品牌部分已落地 | E14-e 剩 Phosphor Bold，可单独排期，不阻塞其余期 |
| 窄屏内容转场 gate bug（motion-e13-plan.md §八） | 用户裁决=修，已另立提交落地（六处修复 + JVM 取证）；不并入 E14 |

## 十三、待用户签核项

1. E14-0：亮暗色板新旧对照；去涟漪按压反馈对照。
2. ~~E14-b：底栏蓝色眉线选中态形态（含 tab 行统一眉线指示器）~~ 已签核（2026-12-04）：临时 JVM 亮暗四图（底栏双选中态 + 固定/可滚动 tab 行）呈现通过，临时用例与截图已删。
3. ~~E14-c：控件四态矩阵 + 桌面焦点/键盘走查 + 焦点环同色衬环裁决~~ 已签核（2026-12-04）：run9 矩阵全绿，10 张关键亮暗截图呈现通过（用户「落账提交」），临时用例与截图已删；衬环裁决落地 design.md §三。
4. ~~「疑似 AI 生成」徽章文案（唯一新造词）~~ 已签核（2026-12-04 用户裁决：文案定稿「疑似 AI 生成」，M5 feed 级信号接线后渲染）。
5. ~~品牌小狐质感候选（2–3 选 1）~~ 已裁决（2026-12-04）：用户定稿原画直接用、不改画，已换入全部图标面；launcher 真机掩膜观感同日签核（见第 6 项）。
6. ~~E14-b/c 真机验收包（眉线选中态/双击刷新/账号页/外观控件/launcher 掩膜）~~ 已签核（2026-12-04，Xiaomi 2210132C · API 36 · HyperOS V816）：5 项证据呈现通过，临时截图已删；附带发现更新通道 404 复现记 roadmap 阻塞项。
7. ~~E14-d：sheet 新外观（24dp 顶角 + `surfaceContainerHigh` 纸面 + 自有拖拽手柄 + 中文 a11y）~~ 已签核（2026-12-04）：临时 JVM 亮暗两图（`shared/build/e14d3-visual/`）呈现通过，临时用例与截图已删。
8. E14-d 真机验收包：对话框/菜单/snackbar/日期选择/下拉指示器亮暗观感、sheet 拖拽与嵌套滚动不回归、触觉四象限（系统开关 × app 开关，须物理手指）——待设备与用户在场。
9. 5 秒盲测的盲测人与上游对照图来源。

## 十四、外部案例追踪（M3E 参考源，2026-12-04 核实）

Q18=C 口径下这些源只作**物理与布局案例**参考：可见词汇仍 100% 自建，不抄 M3E 组件外观；动效一律消费 E13 token，禁止从案例引入裸时长。

| 源 | 是什么 | 对本项目的用法 |
| --- | --- | --- |
| MYAL（<https://myal.vercel.app/app>） | Material You App List，1168 个 app 的索引站；Tag filters 可勾 `MD3E`，另有 FOSS 开关与 Hide archived。数据源仓库 <https://github.com/nyas1/Material-You-app-list> | 每期开工前按分类筛 MD3E+FOSS 的内容类 app 做形态对照。已核实的高相关案例：Summit for Lemmy（idunnololz/summit-for-lemmy，feed+导航）、Heron（tunjid/heron，Bluesky）、MonoGram（monogram-android/monogram，Telegram）、Flare（DimensionDev/Flare）、Ilay for Reddit（bennybar/LuliReddit） |
| sameerasw/android-common | MIT。Essentials/AirSync 生态的**模式知识库**（Markdown 指南+代码片段，不是可直接依赖的组件库）；topics 含 m3e / material-expressive | 对照自建组件的布局策略：`ui/layout/swipe-navigation.md`（返回手势）、`ui/components/toolbar/floating-toolbar.md` 与 `top-app-bar.md`（E14-b 顶栏）、`ui/components/sheets/`（E14-d 弹层）、`ui/components/pickers/picker.md`（分段选择）、`ui/theme.md`。注意：`native-progressive-blur.md` 面向 Compose 1.13+（本项目 1.12.2，暂只作前瞻）；`liquid-ripple.md` 是 Android-only AGSL 且本项目已去涟漪，只作物理参考 |

追踪节奏：E14 各期（a–f）开工时各查一次新增 MD3E 案例；发现与「这也」语言冲突的形态记入当期决策，不默认采纳。

**a 期核查（2026-12-04）**：MYAL 按 MD3E+FOSS 重筛内容类 app，无新增高相关 feed 案例（Summit/Heron/MonoGram/Flare/Ilay 仍为对照集）；无与「这也」语言冲突的新形态，本期无采纳项。
