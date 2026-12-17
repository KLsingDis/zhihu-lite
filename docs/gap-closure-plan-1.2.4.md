# 1.2.4 后缺失项审计与补全方案

> 审计基线：`master` @ `efdf0002`（`1.2.4` 正式发布后，2026-12-16）。
> 审计范围：Android lite/full、桌面 JVM（Windows / Linux）、构建/发布链路、验证证据与现行文档。
> 2026-12-17 更新：Windows / Linux 桌面版本已移除，当前产品范围仅 Android（含 Android 平板 / 折叠屏）；本文件中桌面反馈、桌面发布物、桌面大屏等 G3/G9–G11 项随之关闭为不适用，JVM target 仅保留作共享层单测宿主。
> 用法：本文件是当前缺口的唯一清单；完成一项就更新「状态」列并在 `docs/roadmap.md` 记一笔。已明确不做的非目标（多语言、WebView 正文、信息流多列网格等）不计入缺失项；服务端 `unhuman` 风控、知乎官方底栏取证等外部不可控项单列在文末。

## 一、缺失项清单

### A. 功能与体验缺口（PRD 尚未闭环）

| 编号 | 缺失项 | 现状与证据 | 影响 | 优先级 |
| --- | --- | --- | --- | --- |
| G1 | 错误文案未全面走 `UserFacingError` | `QuestionScreen.kt:225`、`PeopleScreen.kt:709`、`BlocklistSettingsScreen.kt:198`、`ContentBlockActions.kt:258`、`RecommendationPreferencesScreen.kt:136`、`IdentityManagementScreen.kt:173`、`ArticleViewModel.kt:446` 等处仍把 `e.message` 直接拼进用户提示；full 的 `NLPKeywordManagementScreen.kt` 仍多处直接 `Toast.makeText(... e.message)`；1.1.0 真机报告也记录了「断网点评论弹出原始异常snackbar」 | 英文异常、堆栈细节泄露，PRD F1/F2 与「UI 无英文」出口未闭环 | P1 |
| G2 | 离线横幅只覆盖部分列表 | `AppOfflineBanner` 仅见于 `HomeScreen` / `FollowScreen`；热榜、搜索、问题、想法、通知、评论等有缓存内容的页面仍只有错误文案或整页错误态，PRD F1「所有入口同一套组件」未完成 | 断网时同一应用不同页面提示形态不一致 | P1 |
| G3 | 桌面端操作反馈不可见 | `JvmPlatformCapabilities.kt:230-239` 的 `rememberUserMessageSink` 只 `println` 并尝试调用 macOS 专用的 `terminal-notifier`；Windows / Linux 用户点操作后看不到任何应用内反馈；`AppScaffold.snackbarHost` 几乎无人传参（全局只有 `UndoMessageHost` 使用自有 snackbar） | 桌面端错误/成功/撤销提示静默丢失，PRD F2.3 / U4.3 未完成 | P1 |
| G4 | F5 AIGC 样本评估未完成 | `docs/roadmap.md` M5 标「样本待补」；`docs/release-1.0-plan.md` D3 把 50 条标注样本降级为抽样复核；`AigcSettings.kt:46-47` 因误伤率未证明而默认关闭 | 只能默认关闭，无法证明可默认开启；PRD F5 验收缺报告 | P2 |
| G5 | full 端侧模型缺手动导入与多源回退 | `SentenceEmbeddingManager.kt:59-64` 固定从 `huggingface.co` 下载 `model_O4.onnx` / `tokenizer.json`；`NLPKeywordManagementScreen.kt:409-437` 只有加载/重试状态；1.0.0 真机已实测直连超时且无手动导入入口（`docs/qa/test-plan.md:249`） | full 的 NLP 语义屏蔽在部分网络下不可用 | P1 |
| G6 | 推荐偏好备份不完整 | `BlocklistBackup.kt` 只备份 `topicPreferences` / `authorPreferences`，不含 `ContentTypeWeights`（存 `SettingsStore`），也不含 `NotInterestedRecord`；PRD F6.5 要求白名单与权重可导入导出 | 换机后类型权重丢失；负反馈不可迁移属于需裁决项 | P1/P2 |
| G7 | 详情页「不感兴趣」与列表状态联动仍弱 | `docs/roadmap.md:377` 记录详情页点「不感兴趣」只写记录与提示，无法移除返回栈里的列表条目；且无不感兴趣管理页 | 详情页操作后的即时反馈不一致（可接受则关闭该项） | P2 |

### B. 平台、兼容与桌面/大屏缺口

| 编号 | 缺失项 | 现状与证据 | 影响 | 优先级 |
| --- | --- | --- | --- | --- |
| G8 | `targetSdk` 仍为 35 | `app/build.gradle.kts:52` 为 `targetSdk = 35`；`docs/qa/test-plan.md:186` 已记 M6 要升 36 并回归行为变更 | 落后一档 Android target，系统行为/上架合规风险 | P1 |
| G9 | 桌面发布物未持续交付 | 最新 Release 仅 `zhihu-lite.apk` / `zhihu-full.apk`；README 写「桌面端由 CI 构建，是否随版本提供以 Releases 页面为准」；诊断时 GitHub Release 无 Windows/Linux 包 | 桌面用户只能自行构建；须么补发布链路，要么把「仅源码」写死 | P2 |
| G10 | 大屏 / 桌面 P2 backlog | `docs/tablet-adaptation.md`：Q16 设置页双栏不做、Q18 分栏宽度拖拽不持久化、Q21 桌面窗口位置/大小不记忆；P1 真平板/折叠屏核对未做 | 大屏体验停留在 P0 可用，不是完整体验 | P2 |
| G11 | 桌面输入设备体验不完整 | `docs/tablet-adaptation.md` 只做了 Esc/右键最小集；hover 态沿用默认、方向键遍历/滚动未做、相机扫码页横屏与窗口缩放重排未验 | 桌面键盘深度用户可用但不够顺 | P2 |

### C. 发布、工程与安全缺口

| 编号 | 缺失项 | 现状与证据 | 影响 | 优先级 |
| --- | --- | --- | --- | --- |
| G12 | 正式发布仍用 debug keystore 签名 | 所有 1.x Release 使用 `~/.android/debug.keystore`（`androiddebugkey` / 公开默认口令），`docs/release-1.0-plan.md` D2 只是暂缓正式签名线 | 公开分发的 APK 可被同密钥伪造；离开发版机或密钥泄露直接失守 | P0（需先定迁移策略） |
| G13 | 自有仓库 CI 实际不跑 | `.github/workflows/build.yml` 等 job 都带 `github.repository == 'zly2006/zhihu-plus-plus'` 守卫；fork/本仓 push 不走自动门禁，1.2.x 发版全靠本地手工命令 | 回归/发版步骤靠记忆，出错无自动拦截 | P1 |
| G14 | 发版链路全手工且无脚本化校验 | 目前靠人工改 5 个文件、手工设环境变量构建、复制重命名资产、`gh release create`、再补 roadmap 提交；易漏版本号/签名/哈希/标签一致性 | 重复劳动，易出现资产与 commit 不一致 | P1 |
| G15 | 旧 draft Release 与依赖告警未清理 | `gh release list` 仍见 `0.32.2` / `1.0.0` / `1.1.0` / `1.2.0` 的 Draft；构建时 Skiko 出现 `0.144.6 -> 0.150.2` 版本不一致告警（coil 3.5.0 期望较旧版本） | 发版页有无效草案；依赖冲突未来可能升级成运行时异常 | P2 |
| G16 | 文档状态大面积漂移 | `secondary-dev-prd.md:3` 仍写「待实现」、M1/M2 勾选仍是当时状态；`roadmap.md:5` 仍写「当前交付目标 1.0.0，期间不发中间 Release」；阻塞项仍保留「full 变体本机不可编译」等已解除条目；`docs/qa/test-plan.md` 顶部仍写「执行中」且设备/版本基线停在旧条目；顶层 AGENTS 仍写「本机与远端都没有可用 Android 设备/AVD」而多份报告已有真机记录 | 下一位接手者按旧状态判断，重复排查或做出错误决策 | P1 |

### D. 验证与性能证据缺口（多为设备阻塞，不是代码写完了）

| 编号 | 缺失项 | 现状与证据 | 影响 | 优先级 |
| --- | --- | --- | --- | --- |
| G17 | 1.2.3 / 1.2.4 无真机冒烟 | 1.2.3 的更新镜像回退/进度/SHA 校验、1.2.4 的扩展 FAB 居中与输入框居中、隐私政策版本页均只有 JVM/构建验证 | 新版本首次装机行为未被真实设备证明 | P1 |
| G18 | 「发现新版本 → 下载 → 安装」完整链路未验 | `docs/roadmap.md:446`：1.1.0 时因系统拒绝降级未走通；现在线上已有 `1.2.3` 与 `1.2.4` 两个连续版本，具备直接验证条件 | 更新器正链路仍只有单测与代码证据 | P1 |
| G19 | Macrobenchmark 从未跑 | `docs/roadmap.md:436`：设备已具备（API 29+）但 `docs/perf-baseline.md` 第六节命令未执行；Android 冷启动/帧率只有 JVM 数字 | 不能证明 Android 性能目标 | P1 |
| G20 | E6 断网、真实 502、120Hz 滚动掉帧仍未实测 | `docs/roadmap.md:435` 剩余缺口；后续仅有 1.1.0 final 的部分帧数据，Macrobenchmark/120Hz 专项未做 | E4/E6 出口未闭环 | P1 |
| G21 | 多个真机观感/交互缺口未核 | `docs/roadmap.md:438-448`：窄屏 push/pop 返回栈/听读/评论 pane/deeplink 回归、E14 共享元素头像观感、通知页加载态、下一回答悬浮球避让、AI 总结流式/停止/缓存、端侧 ONNX 耗时基线；1.1.0 报告缺评论加载中态与 120fps 录屏 | 已知改动停留在 JVM/代码级证据 | P2 |
| G22 | 平板/折叠真机与桌面安装包未验 | `docs/tablet-adaptation.md` P1/P2、`docs/qa/test-plan.md` B2/B3 大量条目；桌面窗口任意缩放/键鼠事件/相机扫码横屏未走完 | M7 只有 JVM 截图与探针证据 | P2 |
| G23 | 无障碍、字体 2.0 等质量矩阵未收口 | `docs/qa/test-plan.md` B5 的显示 / 无障碍 / UX 批次未完成；1.0.1 只抽样到字体 1.3 | 无障碍与极端显示未保证 | P2 |

### E. 已接受的非目标 / 外部阻塞（不算补全任务，需保持文档声明）

- macOS / iOS 已按用户裁决移除，不再列为缺失项；只保留「Android + 桌面 JVM」。
- 知乎官方底栏切换形态因登录墙未取证（Q14=B 已接受）。
- 游客态 `unhuman` 人机验证与高频风控属服务端策略，客户端只保留网页版验证引导；不承诺绕过。
- 多语言、WebView 正文渲染、账号多开、模型训练/远程推理、白名单「只保留」模式等均为 PRD 明确非目标。

## 二、补全方案（按迭代推进）

### 迭代 0：把账本对齐，先消灭「假缺口」（0.5 天，立即做）

1. 新增本文件作为唯一缺口索引，在 `docs/roadmap.md` 顶部挂链；以后每项修完改状态并更新 roadmap。
2. 修订 `docs/secondary-dev-prd.md`：顶部改「范围已定稿，实现进度以 roadmap 为准」，把 M1/M2 的旧未完成项改为指向 roadmap/发布记录，删掉与当前裁决冲突的手工标记（如已移除的人工 AIGC 标记、已删 macOS/iOS）。
3. 修订 `docs/roadmap.md`：
   - 顶部「当前交付目标」改为当前版本线与「1.2.4 为最新已发布稳定版」；
   - 阻塞项表删除或标注已解除项（full 可编译、旧更新通道 404、已完成的 1.1.0 走查等）；
   - 所有仍有效的设备缺口统一改成引用本文件 G17–G23，不再散落多张表。
4. 同步 `docs/qa/test-plan.md` 的状态/基线（设备型号、版本号、已执行批次），避免新人按 1.0.0 阶段状态执行。
5. 验收：`rg -n "待实现|0.32.1|无 cargo|full 变体本机不可编译|期间不发中间 Release" docs` 对当前状态描述零命中（历史记录段落保留并显式标注「历史」）。

### 迭代 1：发布工程与安全底座（约 1 周，建议作为 1.3.0 前置）

1. **正式签名线（G12，需用户先裁决）**
   - 决策 A：继续用现有 debug 身份完成 1.x，2.0 前另行发布「签名迁移公告 + 卸载重装指引」；
   - 决策 B：立即生成离线保存的正式 release keystore（RSA 4096，备份两份，不进仓库），在下一个版本说明「需卸载旧版重装」并提供导出备份/恢复步骤。
   - 无论哪种，代码侧改为优先读取 `keystore.properties` / CI secrets，禁止默认口令写死进文档；`apksigner` 校验证书 SHA-256 写入发版日志。
2. **恢复自有 CI 门禁（G13）**
   - 为本仓新建 `ci.yml`：push/PR 跑 `assembleLiteDebug`、4 个 ktlint source set、`:shared:jvmTest`、`:app:compileLiteDebugAndroidTestKotlin`、`:desktopApp:compileKotlin`、`node tools/check_m3_imports.mjs`；上游 `my-build-action.yml` 保留或不再依赖；
   - 验收：本仓一次 push/PR 能看到 6 项任务实际执行且失败会红。
3. **发版脚本化（G14）**
   - 提供 `tools/release.ps1` / `tools/release.sh`（或等价 Gradle task）：读版本、检查干净工作区、构建 lite/full release、验签与 `GIT_HASH`、复制资产名、生成 SHA-256、调用 `gh release create`、输出待补 roadmap 段落；
   - 验收：用该脚本能重建 1.2.4 同等校验输出，且人工只需填入发布说明与最终推送确认。
4. **targetSdk 36（G8）**
   - 升 `targetSdk = 36`，跑 Android 16 行为回归矩阵：edge-to-edge、预测性返回、通知权限、大屏方向、16KB page size、前台服务/媒体按钮；`assembleLiteDebug` + 真机/CI API 36 验证；
   - 验收：release APK `aapt2 dump badging` 显示 `targetSdkVersion:'36'`，回归清单逐项通过或写清阻塞。
5. **发布清洁（G15 小项）**
   - 删除或归档旧 Draft Release；对齐 Skiko/Coil 版本或不兼容告警处理；在依赖说明中写清处理选择。

### 迭代 2：错误文案、离线横幅与桌面反馈统一（约 1 周，1.3.0 主体）

1. **全量错误提示收口（G1）**
   - 在 `ui/` 提供统一 `showUserFacingError` / `toUserFacingMessage` 调用规约：用户直接看到文案只走 `UserFacingError` 中文主文案，原始异常进日志/详情；
   - 按 `rg 'show(Short|Long)Message\(.*\.message'` 列表逐文件清零，覆盖 Question、People、Blocklist、RecommendationPreferences、IdentityManagement、ArticleViewModel、ContentBlockActions、Topic、DeveloperSettings、full 的 NLP 页（把裸 Toast 换成语义反馈）；
   - 回归已知 1.1.0 真机问题：问题页评论加载失败不再吐原始异常。
2. **离线横幅全列表接入（G2）**
   - 抽取统一分页错误/缓存场景：有缓存且离线/超时 → 顶部 `AppOfflineBanner`；空列表错误 → `AppErrorState` + 重试；热榜、搜索、问题、想法、通知、评论逐页接入并补 JVM/单测。
3. **应用内消息通道（G3）**
   - 把 `UserMessageSink` 扩展为语义接口并接上 `AppScaffold`/根布局的 `AppSnackbarHost`；桌面 Windows/Linux 至少提供窗口内 Snackbar/横幅（不再依赖 macOS `terminal-notifier`）；
   - 保留 Android Toast 兼容或统一迁移，Undo 仍走全局 `UndoMessageHost`；验收：桌面渲染 JVM 用例能断言消息文本可见，Android 至少编译与行为测试通过。
4. 验收：PRD F1/F2/U4.3 的验收条目逐条有对应测试/证据，`docs/qa/test-plan.md` 更新。

### 迭代 3：full 模型、推荐偏好与 AIGC 样本补全（约 1 周，1.3.0/1.3.1）

1. **full 模型管理（G5）**
   - 增加离线文件手动导入（选本地 `model_O4.onnx` / `tokenizer.json` 并校验大小/哈希/可加载）；下载改为多源候选（官方 + 镜像，失败回退）、重试/进度/取消、校验失败清理；同步隐私政策披露新增下载源；错误文案走中文；
   - 验收：断网时可手动导入成功加载；直连超时自动回退或给出可操作中文指引；`:app:compileFullDebugKotlin` + `assembleFullRelease` 通过。
2. **推荐偏好备份补全（G6）**
   - 将 `ContentTypeWeights` 加入 `BlocklistBackup`（带默认值与向后兼容），导入覆盖现有值；`NotInterestedRecord` 若用户决定要迁移，则单独字段/开关导出，否则在文档明确「不导出」；
   - 补导入导出 round-trip 单测与 UI 摘要文案。
3. **AIGC 50 条样本评估（G4）**
   - 建 `docs/aigc-sample-eval.md` + 小工具/脚本：收集并标注 ≥50 条（人工/疑似 AIGC/边界各若干），用 `AigcScorer` 输出混淆矩阵、误伤率、精确率基线；由用户复核标注；
   - 只有误伤率达标才讨论把默认开关改为开；否则维持默认关并保留报告。
4. G7 详情页不感兴趣联动：若要补，记录详情进来源并让返回列表刷新/移除；若决定接受现状，在本文件标「已裁决不修」并关闭。

### 迭代 4：验证债与性能基线（依赖用户给设备许可，约 1–2 天操作量）

1. **1.2.4/1.3.0 真机冒烟（G17）**：覆盖写回答/写想法右侧按钮、输入框、更新页、隐私政策页；留证据路径与版本/签名/系统信息。
2. **更新完整链路（G18）**：先安装 GitHub Release `1.2.3` → 应用内检查发现 `1.2.4`（后续用新版本）→ 下载（分别验证官方/镜像、断网失败重试）→ 校验 → 安装覆盖；记录日志与截图。
3. **Macrobenchmark 与 E6（G19/G20）**：执行 `docs/perf-baseline.md` 第六节命令；补断网、真实 502、120Hz 滚动掉帧的实机数据；把结果写回 `docs/perf-baseline.md` / `docs/roadmap.md`。
4. **其余真机观感（G21–G23）**：按 `docs/qa/test-plan.md` B2/B3/B5 未勾项逐项跑，能过的标 pass，缺执行面的继续标 blocked 并写清缺什么（不要用「构建通过」替代）。
5. 结论：每个条目只能落 `pass / fail / blocked-not-run`，fail 的按 G 编号回到对应迭代修复。

### 迭代 5：平台体验与发布扩展（P2，可按用户优先级裁剪）

1. **桌面/大屏 backlog（G9–G11）**：先与用户裁决桌面是否随 Release 发 Windows/Linux 安装包——要发就接 CI 出包 + Release 上传 + 启动冒烟；不要发就把 README/路线图改成「桌面仅源码构建」。随后按 `docs/tablet-adaptation.md` 补设置页双栏、分栏拖拽持久化、窗口位置/大小记忆、hover/右键、扫码横屏/缩放重排，并在真平板/折叠屏验收。
2. 清理旧 Draft、更新 CHANGELOG/README 与隐私政策；保持 `docs/roadmap.md` 只记录当前状态与有效阻塞。

## 三、优先级与依赖摘要

| 顺序 | 内容 | 依赖 | 建议版本 |
| --- | --- | --- | --- |
| 0 | 文档状态对齐 + 缺口索引 | 无 | 立即 |
| 1 | 正式签名决策、CI、发版脚本、targetSdk 36、旧 Draft 清理 | 签名方案需用户拍板；CI secrets | 1.3.0 前置 |
| 2 | G1 错误文案、G2 离线横幅、G3 桌面反馈 | 无（可与迭代 1 并行部分） | 1.3.0 |
| 3 | G5 full 模型导入/回退、G6 备份补全、G4 AIGC 样本 | 样本需用户复核；完整包需 Rust 工具链（本机现可用） | 1.3.0/1.3.1 |
| 4 | G17–G23 验证与性能债 | 用户设备许可；Macrobenchmark 设备 | 每个版本前滚动执行 |
| 5 | G7 不感兴趣联动裁决、G9–G11 桌面/大屏 backlog | 用户优先级裁决 | 1.x 后续 |

## 四、需要用户拍板/提供的输入

1. **签名迁移**：1.x 继续沿用当前 debug 身份，还是切正式 keystore 并做一次卸载重装迁移（影响老用户覆盖升级）。
2. **设备与模拟器操作许可**：G17–G23 需要允许在真机上安装、点击、抓日志与截图；没有许可就持续标 blocked，不算完成。
3. **桌面安装包**：是否将 Windows/Linux 桌面包纳入 Release，还是明确只提供 Android APK + 桌面源码。
4. **AIGC 样本**：是否由我们抽样生成候选、你复核标注 ≥50 条的 3 类标签。
5. **G7 不感兴趣**：详情页操作是否必须联动返回列表，还是接受仅写记录与提示。

## 五、执行进展（2026-12-17）

本轮按 `docs/gap-closure-execution-plan.md` 完成本机可执行批次；详细命令与证据见该文件「执行记录」。

| 项 | 状态 | 说明 |
| --- | --- | --- |
| G1 错误文案统一 | 已补（本机验证） | `UserReadableException` + `toUserFacingMessage()`；用户提示不再拼原始 `.message`；源码扫描回归测试 + 反向验证；full 独立编译通过 |
| G3 桌面端可见反馈 | 已补（本机验证） | 通用 `AppMessageHostState/AppMessageHost` + 桌面消息总线；`DesktopZhihuMain` 顶部居中显示；总线/状态机单测 + 临时渲染核对通过；移除 `terminal-notifier` 依赖 |
| G6 推荐偏好备份 | 类型权重已补；负反馈待裁决 | v5 `contentTypeWeights` 显式导出/校验/恢复，旧备份不覆盖；`NotInterestedRecord` 暂不随备份迁移（明确不导出，后续单独裁决） |
| G16 文档状态对齐 | 已完成 | PRD / roadmap / test-plan / AGENTS 当前状态修正，历史段落保留并标注 |
| G2 离线横幅全列表 | 待下一轮 | 需逐页处理缓存/错误策略，本轮未动 |
| G4 / G5 / G7 / G8–G15 / G17–G23 | 仍待办或阻塞 | 依赖用户拍板、设备、样本或外部操作，保持原优先级与阻塞说明 |
