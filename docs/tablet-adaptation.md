# 大屏适配（M7）

这份文档管三件事：**现状到底什么样**、**外部规范怎么要求**、**我们已经定了什么**。改任何分栏、断点、导航形态之前先读这里；结论变了就改这里，不要只在提交说明里写。

> 2026-12-17 更新：Windows / Linux 桌面版本已移除，本文件后续仅服务 Android 平板 / 折叠屏适配；文中涉及桌面窗口、桌面键鼠等历史决策项不再执行。

## 一、探针结论（2026-12-03）

问题：`org.jetbrains.compose.material3.adaptive` 能否与本项目 force 到 `1.10.0-alpha05` 的 material3 共存。

| 项 | 结果 |
| --- | --- |
| 引入版本 | `1.3.0`（当前 KMP 稳定版；`1.4.0-alpha01` 为预览） |
| 实际需要的 artifact | `adaptive` + `adaptive-layout` + `adaptive-navigation`（三个都要，缺一个就只是 core） |
| material3 版本 | 仍解析为 `1.10.0-alpha05`（forced），**没有被降级**；adaptive 与 material3 各自按 atomic group 约束解析 |
| 编译 | `:shared:compileKotlinJvm` 通过 |
| Android 打包 | `assembleLiteDebug` 通过 |

**关键限制**：JetBrains 的 KMP adaptive 只发布 core / layout / navigation 三个 artifact，**没有 `adaptive-navigation-suite`**，因此 `NavigationSuiteScaffold` / `NavigationSuiteType` 不存在。能用的只有：

- `currentWindowAdaptiveInfo()`、`WindowAdaptiveInfo`（core）
- `ListDetailPaneScaffold`、`SupportingPaneScaffold`、`ThreePaneScaffoldNavigator`（layout）
- `rememberListDetailPaneScaffoldNavigator`、`BackNavigationBehavior`（navigation）

**结论**：引入 adaptive 1.3.0；但大屏导航栏不能指望 `NavigationSuiteScaffold`，必须用 material3 自带 `NavigationRail` 自己写。探针文件 `AdaptiveProbe.kt` 已删除，不留在仓库里。

## 二、现状审计（代码事实）

| 项 | 现状 | 问题 |
| --- | --- | --- |
| 唯一自适应规则 | `width >= 840.dp && width > height`（`AdaptiveListDetail.kt`），且要设备 capable + 偏好开启 | Android 侧 `isTablet = smallestScreenWidthDp >= 600`，**600–839dp 平板被判成平板却永远进不了双栏** |
| 双栏详情路由 | 只接 `Article` / `Pin` / `CommentHolder` | `Question` / `Person` / `Topic` / `Search` 仍是左栏替换，右栏留着上一条内容 |
| 内容最大行宽 | 全库没有。`ArticleScreen` 正文只有 16dp 横向 padding | 1280dp 屏双栏右栏约 843dp，正文拉成超长行 |
| 大屏导航 | 仍是 80dp 底部 `NavigationBar`；全库 0 处 `NavigationRail` / drawer | 横屏浪费 80dp 高度与横向空间 |
| 断点定义 | 600（Android tablet）、840（分栏）、320/480（最小栏宽）分散硬编码 | 两个"真相"，新增页面无法复用 |
| 自适应依赖 | 无 `material3-adaptive`；`material3-window-size-class` 有缓存但 0 使用 | 见第一节，已补 |
| 输入设备 | 无键盘快捷键、无 hover、无右键、无指针图标 | 平板接键鼠时只有 Compose 默认滚动 |
| 固定尺寸风险 | `VotersSheet.height(520.dp)`、`CommentScreen.height(240.dp)`、`QrLogin.size(260.dp)`、设置页多处固定宽 | 短横屏或 320dp 左栏可能溢出 |
| 测试 | 3 个纯函数阈值测试 + 仪器测试 400→1000dp 冒烟 | 无 600/839/840 边界，无桌面/大屏 golden |
| 文档 | 只有「横屏双栏布局」开关；PRD 明确不做桌面专项优化 | 无平板专项规范 |

## 三、外部规范（有来源）

- **断点口径四套混用是雷区**：M3 设计文档五档（600/840/1200/1600）、`window-core` 的 `BREAKPOINTS_V2`、`material3-window-size-class` 三档、`currentWindowAdaptiveInfo()` 三档。**本项目只认一套**：`currentWindowAdaptiveInfo()`（已随 adaptive 引入）。
- **官方推荐**：Medium（600–839）单栏；Expanded（840+）列表 / 详情双栏；≥1200 才考虑第三栏（supporting pane 固定 360dp）。
- **Android 16（API 36）**：sw≥600dp 忽略 `screenOrientation` 锁；Play 2026-08 起要求 targetSdk 36。本项目本轮不升 targetSdk，只在 M7 处理 `CaptureActivity` 的 portrait 锁兜底。
- **竞品规律**：内容型（B 站、小红书）底栏 + 多列网格；工具型（Slack、Notion、Gmail）侧栏 + 列表 + 详情；**没有一家把评论做成公开可核实的第三栏**。

## 四、已定决策

| # | 决策 |
| --- | --- |
| Q1 | 单开 M7，执行顺序在 E5 之后、M3 功能项之前；M3 的屏蔽 / 推荐偏好顺延 |
| Q2 | 引入 `material3.adaptive:1.3.0`（探针通过）；**全项目只留一处断点定义**，以 `currentWindowAdaptiveInfo()` 为准，不再出现 600/840 两个真相 |
| Q3 | 分档推进：P0 横屏 900–1280dp → P1 竖屏平板 800–900dp + 折叠屏展开 → P2 ≥1600dp 与桌面任意缩放 |
| Q4 | ≥600dp 把底部 80dp 导航栏换成侧边 rail；compact 才用底栏（M3 官方口径） |
| Q5 | 必做：正文 / 列表最大行宽 + 居中，双栏路由补齐 Question / Person / Topic / Search；做：≥1200dp 评论 supporting pane（360dp，可折叠）；**不做**：信息流多列网格；设置页双栏可选、本轮不阻塞；写作分栏不做 |
| Q6 | 输入设备最小集：Esc 返回、hover 态、右键 = 长按菜单；不做方向键遍历 / Space 翻页 / Ctrl+滚轮缩放 |
| Q7 | 大屏默认自动双栏；原「横屏双栏布局」开关降级为「强制单栏」覆盖项 |
| Q8 | 本轮不升 targetSdk（保持 35）；M7 处理 `CaptureActivity` 的 portrait 锁兜底；targetSdk 36 留给 M6 |
| Q9 | **壳层自研**：adaptive 只取 `currentWindowAdaptiveInfo()`（断点）与 `HingeInfo`（铰链）；双栏、第三栏、导航全部保留自研实现，不换 `ListDetailPaneScaffold` |
| Q10 | 断点引入高度档位：高度 Compact（<480dp）一律降级为手机形态（底栏 + 单栏）；双栏仍要求宽 > 高；竖屏平板 840–900dp 保持单栏 |
| Q11 | 正文最大行宽 **720dp 居中**；图片、代码块不超宽，超宽图等比缩放、点开看大图 |
| Q12 | ≥840dp 的单栏列表最大 **840dp 居中**；600–839dp 不限宽 |
| Q13 | rail 形态：**96dp、icon + 文字标签、固定不展开**（material3 `NavigationRail` 自建） |
| Q14 | 旧「横屏双栏布局」key 一次性迁移：旧 `true` → 自动，旧 `false` → 强制单栏，保留用户意图 |
| Q15 | 折叠屏最小避让：铰链遮挡区当间距，不做双屏独立布局 |
| Q16 | 设置页双栏本轮不做，记 backlog |
| Q17 | 截图矩阵：390×844 / 800×1280 / 1280×800 × 信息流/正文/设置 × 明暗 = **18 张** |
| Q18 | 分栏宽度保留 1/3 比例 + 320/480 最小约束；可拖拽记 backlog |
| Q19 | 评论 supporting pane：≥1200dp 且右栏为 Article/Pin 时**默认展开**，360dp 固定宽，栏头折叠按钮，折叠偏好写设置记忆 |
| Q20 | `CaptureActivity` 直接**删除 portrait 锁**，横屏扫码页不溢出列入代码审查项（相机页面进不了 JVM 截图） |
| Q21 | 桌面窗口加默认尺寸 1280×800；位置/大小记忆归 P2 backlog |

## 五、目标窗口矩阵

| 档 | 尺寸 | 本轮要求 |
| --- | --- | --- |
| P0 | 横屏平板 900–1280dp 宽 | rail + 双栏 + 正文限宽 + 评论 supporting pane |
| P1 | 竖屏平板 800–900dp 宽、折叠屏展开 | 单栏 / 双栏按断点自动切换，600–839dp 规则理顺 |
| P2 | ≥1600dp、桌面窗口任意缩放 | 同壳复用；桌面窗口默认尺寸与状态记忆另记 backlog |

## 六、断点规则（定稿）

唯一来源是 `ui/adaptive/AppWindowSizeClass.kt`（读 `LocalWindowInfo.current.containerDpSize` 取真实容器尺寸，铰链读 `currentWindowAdaptiveInfoV2()`）；项目内只允许这个封装读窗口尺寸，其他代码一律读 `LocalAppWindowSizeClass`。

> 备注：`currentWindowAdaptiveInfo()` / `currentWindowDpSize()` 已标记弃用，落地时改用 `LocalWindowInfo.containerDpSize` + `currentWindowAdaptiveInfoV2()`。断点阈值仍按本表计算，不跟随库的档位下界，因为 `WindowSizeClass.minWidthDp` 是档位下界（Expanded 恒为 840），拿它比「宽 > 高」会在竖屏平板上判错。

| 规则 | 条件 |
| --- | --- |
| 手机形态（底栏 + 单栏） | 宽度 Compact（<600dp），**或**高度 Compact（<480dp，横屏手机） |
| rail（96dp，icon+label） | 宽度 ≥600dp 且高度非 Compact |
| 双栏 | 宽度 ≥840dp 且宽 > 高 且高度非 Compact 且未开「强制单栏」 |
| 第三栏（评论 360dp） | 宽度 ≥1200dp 且在双栏中、右栏为 Article/Pin |
| 单栏列表限宽 | 仅 ≥840dp 时 840dp 居中；600–839dp 不限 |
| 正文限宽 | 所有形态统一 720dp 居中 |

## 七、P0 实现拆分

1. **断点封装**：一个文件读 `LocalWindowInfo.containerDpSize`（铰链用 `currentWindowAdaptiveInfoV2()`），输出宽度档、高度档、是否折叠铰链；删除 `ZhihuMainAndroidContent` 的 600dp `isTablet` 判定。✅ 已完成
2. **rail**：新增语义组件 `AppNavigationRail`（96dp icon+label），`ZhihuMain` 按断点切换底栏 / rail。✅ 已完成（宽屏主 tab 由 rail 承担导航，底栏退出组合；rail 宽度从内容区扣除）
3. **内容限宽**：正文 720dp 居中（`ArticleScreen`）；≥840dp 单栏列表 840dp 居中（`PaginatedList` 外层）。✅ 已完成（`Modifier.contentMaxWidth`：对外仍报满宽，只把内容收窄居中，保住滚动语义与 testTag 位置）
4. **双栏路由补齐**：`isDetailPaneDestination()` 加 `Question` / `Person` / `Topic` / `Search`，从左侧列表打开时进右栏 NavController。✅ 已完成（右栏 NavHost 同步注册四个 route；右栏正在读文章 / 想法时，问题 / 用户 / 话题仍进左栏，保住 issue #680 的左右对照契约）
5. **评论 supporting pane**：≥1200dp 默认展开 360dp，栏头折叠按钮，偏好写设置。✅ 已完成（第三栏用 `CommentScreenComponent` 的 `SupportingPane` 呈现，子评论在栏内切换；折叠写 `commentSupportingPaneExpanded`，正文评论按钮可重新展开；「栏打开时禁用翻页」的联动随翻页组删除一并移除）
6. **折叠屏避让**：`HingeInfo` 遮挡区当间距。✅ 已完成（`currentOccludingHingeWidth()` 作为分栏线最小宽度，列表计算、拖拽与浮层偏移共用同一宽度；无铰链时仍是 16dp）
7. **设置迁移**：旧双栏 key → 「强制单栏」key（Q14 映射），设置页文案同步改。✅ 已完成（`readForceSingleColumn()` 首次读取时迁移并删除旧 key；开关改为「强制单栏」，默认关闭即自动分栏；设置搜索同步）
8. **杂项**：`CaptureActivity` 删 portrait 锁；桌面 `Window` 默认 1280×800。✅ 已完成（扫码页横屏交给系统；JVM 桌面首启 1280×800）
9. **输入设备最小集**（Q6）：Esc 返回、可点元素 hover 态、右键 = 长按菜单；不做方向键遍历 / Space 翻页 / Ctrl+滚轮缩放。✅ 已完成（Esc 沿用 Compose Multiplatform 桌面 BackHandler：`BackNavigationEventInput` 把 Esc KeyDown 映射为返回，未改代码；新增 `Modifier.secondaryClickAsLongPress` 只接管鼠标次键，接入评论图片、设置页版本号、图片查看器三处（悬浮翻页按钮曾是其第四处消费者，已随翻页组删除）；其余可点元素用 M3 默认 indication）
10. **测试**：`AdaptiveListDetailTest` 扩 600/839/840/1200 与高度 Compact 边界；18 张截图人工核对后删除用例。✅ 已完成（断点边界落在 `AppWindowSizeClassTest`：599/600、839/840、1199/1200、479/480 与铰链/限宽常量；截图核对记录见下）

### P0-10 截图核对记录

做法：临时用例 `shared/src/jvmTest/.../M7ScreenshotCapture.kt` 用 `ImageComposeScene` 按 390×844 / 800×1280 / 1280×800 三个尺寸 × 信息流 / 正文 / 设置三页 × 明暗渲染 18 张。壳体（rail、分栏宽度、分隔线、限宽）全部调用生产组件与生产函数；列表卡片用真实 `FeedCard`，但列表 / 正文 / 评论**内容是假数据**，正文顶栏用 `FeedTopBar` 近似（生产是 `ZhihuTwoRowsTopAppBar`：返回键 + 双行标题），评论栏未包含 `CommentScreenComponent` 的折叠按钮。核对完用例与图片均未入库。

另外补渲染 4 张 1920×1080（18 张矩阵里不含 ≥1600dp，而 1280×800 三栏的正文只剩 488dp，720dp 限宽在矩阵内不会生效，看不到居中效果）。

| 核对项 | 实测 |
| --- | --- |
| rail | 0–95px，96dp，icon + 文字标签，固定不展开，选中项实心图标 |
| 390×844 | 底栏 5 项 + 单栏；正文单列铺满；无 rail |
| 800×1280 | rail + 单栏（宽 839 以下不分栏，符合 Q10/Q12）；列表不限宽 |
| 1280×800 三栏 | 96 + 320 列表 + 16 分隔 + 488 正文 + 360 评论；分隔线为 16dp 内居中 1dp `outlineVariant` 线，不画把手（拖拽沿用既有实现、无持久化） |
| 1920×1080 | 列表内容 840dp 居中（588–1428）；右栏 965dp 内正文 720dp 居中；评论栏仍固定 360dp |
| 设置页 | 「强制单栏」标题与说明在三种宽度下完整显示，开关默认关闭；分组圆角与 16dp 内边距正常 |
| 明暗两套 | 对比度正常，未发现裁切、重叠或横向溢出（正文 720dp、列表 840dp 均按 Q11/Q12 生效） |

已知不修：设置页仍是整宽单列，1280dp 下行宽 1248dp 偏长——与 Q16「设置页双栏记 backlog」是同一项，本轮不动。

截图不能证明、仍标阻塞：折叠屏铰链遮挡、评论栏折叠按钮的真实交互、真实数据下的长标题 / 超宽图 / 代码块、hover 与右键菜单、相机扫码页横屏、窗口缩放过程中的重排。

P1：竖屏平板与折叠展开的实际行为核对（规则已在 P0 落地，P1 是验证与修补）。P2：≥1600dp 与桌面窗口状态记忆。

## 八、验收方式

- **本机无 AVD / 真机**：设备级行为（真实旋转、120Hz、键鼠事件、系统返回、相机扫码页）只能标阻塞。
- 可做：JVM `ImageComposeScene` 按 390×844 / 800×1280 / 1280×800 三个尺寸渲染信息流、正文详情、设置页，明 / 暗各一套共 18 张，人工核对后删除用例与截图（与 E3 同一套做法）。
- 纯布局阈值（断点映射、栏宽计算、限宽）必须有纯函数单测，覆盖 600 / 839 / 840 / 1200 与高度 480 边界。
