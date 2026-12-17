# AGENTS.md

知乎lite（upstream: zly2006/zhihu-plus-plus，AGPL-3.0）的二次开发工程入口。任何人或 agent 接手前先读完这一页，再按“开工前必读”跳到对应文档。

Kotlin Multiplatform + Compose Multiplatform，产品面向 Android（含 Android 平板 / 折叠屏适配）。JVM target 仅保留为共享层单元测试宿主，不再提供 Windows / Linux 桌面版本。

## 文档索引

| 文档 | 管什么 | 什么时候读 |
| --- | --- | --- |
| `docs/engineering.md` | 开发流程、门禁、验收标准、review 清单 | 每次开工、每次提交前 |
| `docs/roadmap.md` | 里程碑、当前进度、阻塞项 | 开工前确认本次属于哪个 M |
| `docs/design.md` | 设计系统：色板、形状、动效、间距、组件语义 | 改任何视觉或动效之前 |
| `docs/perf-baseline.md` | JVM 侧性能基线、阶段拆分、已证伪的优化假设 | 改性能相关代码之前 |
| `docs/tablet-adaptation.md` | 大屏 / 平板：现状审计、外部规范、M7 决策与待定项 | 改断点、分栏、导航形态、大屏页面之前 |
| `docs/secondary-dev-prd.md` | 需求范围与出口标准（F1–F6 / U1–U4） | 确认“要做的是不是需求里的事” |
| `docs/ui-redesign-x.md` | 时间线信息架构的具体方案与已定决策 | 改信息流、顶栏、设置页 |
| `docs/ai-ui-design-guide.md` | 导航模型、设置项影响图、组件清单 | 改页面结构、加设置项、动导航 |
| `CLAUDE.md` | 踩坑经验库（上游积累 + 本项目实践） | 改到它提到的模块时 |
| `.agents/skills/*/SKILL.md` | 特定任务的专用流程（复现、UI 测试治理、性能回归审查等） | 任务命中 skill 描述时 |

规则冲突时的优先级：本次对话的明确要求 > 本文件 > `docs/engineering.md` > `CLAUDE.md` > 其他文档。工具能力与规则冲突时以实际工具为准，并在提交说明里写明偏差。

## 开工前必读

- 改 UI / 视觉 / 动效 → `docs/design.md` + `docs/ui-redesign-x.md`，并查 `shared/src/commonMain/kotlin/com/github/zly2006/zhihu/theme/AppTokens.kt`。
- 改导航 / 页面结构 / 设置项 → `docs/ai-ui-design-guide.md`，先读 `navigation/NavDestination.kt`。
- 改性能相关 → `docs/engineering.md` 的“性能验收”一节，先建基线再动手。
- 碰上游合并面 → 只改新增模块与共享组件，避开平台 adapter 的历史包袱（`duo3` 实验组已随 E9 删除）。
- 任务属于 `.agents/skills/` 里某个 skill 的场景 → 先读该 `SKILL.md` 再动手。

## 门禁

按顺序执行，全绿才能提交：

```bash
# 1. 构建
./gradlew assembleLiteDebug

# 2. 静态检查（只跑 shared 的 4 个 source set；全量 ktlintCheck 会因 KSP 生成文件误报）
./gradlew :shared:ktlintCommonMainSourceSetCheck :shared:ktlintAndroidMainSourceSetCheck \
          :shared:ktlintJvmMainSourceSetCheck :shared:ktlintJvmTestSourceSetCheck

# 3. 测试
./gradlew :shared:jvmTest
```

- 改动 full 变体源码时另跑 `./gradlew :app:compileFullDebugKotlin`（与 lite 任务分开调用）；发版前另跑 `:app:compileLiteDebugAndroidTestKotlin`、`node tools/check_m3_imports.mjs`。
- 视觉改动额外要求：用临时 JVM 截图用例渲染真实页面组件，人工核对后**删除用例与截图**，不留在提交里。
- 纯展示层（主题、配色、布局、组件外观）**不写单测**；核心逻辑（解析、状态机、数据变换）必须有单测。
- 未经用户明确许可不得操作设备；设备级验证（断网、真实错误响应、120Hz 掉帧、动效终点）缺执行面时只能标为阻塞项并写进 `docs/roadmap.md`，不得用“构建通过”冒充设备验证。

## 代码落地规则

- 按职责拆文件。单文件超过约 800 行时，下一次改动必须顺手拆，禁止继续往里堆。
- 不写只转发一次的包装层（helper、client、adapter）。扇自己一巴掌，还想留再留。
- UI 一律走 `ui/components/` 的语义组件（`AppScaffold`、`AppTopAppBar`、`AppButton`、`AppCard`、`SettingItem*` 等），业务页面不直接依赖原生 Material 3 控件。
- 新增用户可见文案先写中文；错误文案统一经 `util/UserFacingError.kt`，原始异常只进“查看详情”。
- 删除能力前先确认它是否仍被路由、设置项或测试引用，并在提交说明里写清影响面。
- 性能相关的否决性结论（例如“某个看起来更自然的实现会让内存翻倍”）必须写在该决策点的代码注释里，附触发条件与量级。

## 提交与发布

- 提交信息用中文，类型按**相对基线的产品变化**判定：新增用户可见选项/入口 = `feat`，既有承诺行为回归 = `fix`。
- 一个提交只做一件事；跨模块但不可拆的原子变更允许合并，说明里写清为什么不可拆。
- `origin` 是私有 Gitee 仓库，`upstream` 是原作者 GitHub；源码同时同步到发版仓库 `KLsingDis/zhihu-lite` 的 `master`，安装包只走 GitHub Release，应用内「检查更新」指向它。
- 提交前跑完门禁；推送前确认远端和目标分支。

## 执行面边界

- 未经明确许可不操作手机（安装、点击、截图、抓日志都算）。
- 不自建 AVD、不擅自启 dev server。
- 不把本地 seed、启动初始化或源码改动当作线上数据写入。
- 需要设备或外部服务才能闭环的验收，写清缺什么，不要宣布完成。
