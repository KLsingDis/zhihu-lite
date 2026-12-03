# 大屏适配（M7）

这份文档管三件事：**现状到底什么样**、**外部规范怎么要求**、**我们已经定了什么**。改任何分栏、断点、导航形态之前先读这里；结论变了就改这里，不要只在提交说明里写。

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

## 五、目标窗口矩阵

| 档 | 尺寸 | 本轮要求 |
| --- | --- | --- |
| P0 | 横屏平板 900–1280dp 宽 | rail + 双栏 + 正文限宽 + 评论 supporting pane |
| P1 | 竖屏平板 800–900dp 宽、折叠屏展开 | 单栏 / 双栏按断点自动切换，600–839dp 规则理顺 |
| P2 | ≥1600dp、桌面窗口任意缩放 | 同壳复用；桌面窗口默认尺寸与状态记忆另记 backlog |

## 六、待定（grill 第二轮）

1. 分栏宽度策略：固定 360–400dp / 1/3 比例 / 保留可拖拽？
2. 正文最大行宽数值：720dp 居中？图片、代码块等媒体是否允许超宽？
3. rail 形态：icon-only 80dp / icon+label 96dp / 可展开并记忆？
4. 评论 supporting pane 的打开、折叠、记忆行为。
5. 600–839dp 单栏时列表是否限宽。
6. 横屏手机（宽≥600 但高<480）用底栏还是 rail。
7. 设置页双栏是否本轮做。
8. JVM 截图验收的尺寸矩阵。

## 七、验收方式

- **本机无 AVD / 真机**：设备级行为（真实旋转、120Hz、键鼠事件、系统返回）只能标阻塞。
- 可做：JVM `ImageComposeScene` 在 900×1440、1280×800、1600×900 等尺寸下渲染真实页面组件，人工核对后删除用例与截图（与 E3 同一套做法）。
- 纯布局阈值（断点映射、栏宽计算）必须有纯函数单测，覆盖 600 / 839 / 840 / 1200 边界。
