# 缺失项补全 · 执行提示词、方案与对抗性审阅

> 审计基线：`efdf0002`（1.2.4 发布记录）；当前执行基线：`9d4a7d1b`（缺口清单提交，见 `docs/gap-closure-plan-1.2.4.md`）
> 本轮执行范围：不依赖新设备操作与用户拍板的代码/文档缺口。
> 2026-12-17 更新：Windows / Linux 桌面版本已移除，G3 桌面反馈与 G9–G11 桌面项不再适用；JVM target 仅作共享层单测宿主。

## 一、全栈工程师提示词

```text
你是一名资深全栈工程师，熟悉 Kotlin Multiplatform、Compose Multiplatform、
Android（Gradle/R8/APK）与桌面 JVM。当前仓库是「知乎lite」二次开发版，
基线为 1.2.4 正式发布后的 master。

任务：阅读 docs/gap-closure-plan-1.2.4.md 与 docs/gap-closure-execution-plan.md，
按其中「本轮执行范围」完成缺口补全，不要越界做需要用户拍板或设备操作的事项。

硬约束：
1. 遵守仓库 AGENTS.md：先定位再改；核心逻辑必须有单测；纯展示层不写永久单测；
   不新增 Material 3 业务 import（node tools/check_m3_imports.mjs 必须通过）；
   中文提交信息；不操作手机/模拟器；不 force push；不擅自 push。
2. 保持现有行为与兼容性：旧版本备份/偏好要能继续读取；已有文案、路由、偏好键不要无故改名。
3. 错误文案收口标准：用户直接看到的短提示不再拼接原始异常 message，
   改为 UserFacingError 的中文主文案；原始异常只进入日志或可展开详情。
4. 桌面端反馈标准：Windows / Linux 桌面也能看到应用内提示条，不再只 println 或调用 macOS 的 terminal-notifier。
5. 推荐偏好备份标准：BlocklistBackup 增加类型权重字段，旧 JSON 缺字段时可正常导入且不覆盖现有值。
6. 每次改动后跑门禁：assembleLiteDebug、4 个 shared ktlint source set、:shared:jvmTest、
   :app:compileLiteDebugAndroidTestKotlin、:desktopApp:compileKotlin、node tools/check_m3_imports.mjs。
7. 收尾时更新本文件状态/证据，并如实列出没做的与阻塞项。
```

## 二、执行方案（本轮范围）

### 范围与不做什么

本轮只做四个可在本机闭环的缺口：**G16 文档状态对齐**、**G1 错误文案统一**、**G3 桌面端可见反馈**、**G6 推荐偏好备份补全**。

本次明确不做：G2 离线横幅全列表扩展（下一轮，涉及多页缓存策略逐一核对）；G4 需要用户标注样本；
G5 full 模型导入与镜像（下一轮）；G7 需裁决；G8 targetSdk 36 与 G12 签名迁移、G13/G14 仓库/云端发版、
G17–G23 设备与性能验证均需要设备、用户拍板或远端操作，保持阻塞记录。

### 1. G16 文档状态对齐

- `docs/secondary-dev-prd.md` 顶部状态改为「范围已定稿；当前实现状态以 roadmap 与缺口方案为准」，移除/改写当前与事实冲突的「待实现」措辞；对 M1/M2 的历史勾选保留但标注历史记录，不再当作当前待办。
- `docs/roadmap.md`：顶部当前交付目标改为 1.2.4 稳定线；阻塞项表中已解除的条目（full 可编译、旧更新 404 等历史项若仍列有效阻塞）标注历史或移入历史段；保留 1.2.4 发布记录。
- `docs/qa/test-plan.md`：顶部状态与执行记录基线纠正为「历史执行记录 + 当前缺口见 gap-closure-plan-1.2.4.md」，避免把 1.0.0/1.1.0 阶段状态当成现行状态。
- `AGENTS.md`（项目级）：核对「本机与远端都没有可用 Android 设备/AVD」与后续真机记录矛盾，改成「未经用户明确许可不得操作设备；需要设备验证的写阻塞项」。
- 本文件更新各项状态与验证结果。

### 2. G1 错误文案统一

- `UserFacingError.kt`：
  - 新增空标记接口 `UserReadableException`：应用自有、message 本来就是中文可直接展示的异常实现它；
    首批 `UnknownImageFormatException`、`ZhihuLoginTokenException`、`ZhihuIdentityApiException`、
    `QrLoginRiskControlException`、`QrLoginRequestException`、`SummaryServiceException`。
  - `toUserFacingError()` 在 HTTP/解析/网络分类后、兜底前识别该标记：仅当 message 含中文时返回 title 为空的 `UserFacingError`，保留原中文提示与 detail；英文 message 仍走中文兜底。
  - 定死扩展 `fun Throwable.toUserFacingMessage(): String = toUserFacingError().toSingleLine()`；需要保留调用点前缀时使用 `.toUserFacingError().message`，不产生「加载失败：加载失败：…」。
- 按扫描命令结果逐个替换 `shared/src/{commonMain,androidMain,jvmMain}` 与 `app/src/{main,full}` 中进入用户可见文案的原始异常拼接
  （覆盖 `showShortMessage` / `showLongMessage` / `showMessage` / `Toast.makeText` / `errorMessage` / `votersError` / `pollErrorMessage` / `resultMessage` / `ModelState.Error` / `SystemUpdateState.Error` 等）；
  应用自有中文异常走 `toUserFacingMessage()`，其余走中文映射，不保留英文原文在用户提示中。
- 原始异常排查：调用点保留原日志/错误状态；短提示不展示原始异常文本，符合 `AGENTS.md`「原始异常只进查看详情/日志」。full 模型错误 `SentenceEmbeddingManager` 一并改为中文映射（消除 `Connect timeout has expired` 直出）。
- full 页 `NLPKeywordManagementScreen` 直接拼 `e.message` 的 Toast 定死改为 `Toast.makeText(context, e.toUserFacingMessage(), ...)`，不改控件体系。
- 新增回归单测（`shared` JVM 静态扫描源码，覆盖 `commonMain/androidMain/jvmMain` 与 `app/src/main/full` 生产源码，排除 test 目录）：
  扫描规则覆盖 `${...message}`、`message ?: `、`+ ...message`、`Toast.makeText` 及各类 `errorMessage/votersError/pollErrorMessage/resultMessage/ModelState.Error/SystemUpdateState.Error` 赋值；
  白名单仅允许应用自有中文异常分支（`e is UnknownImageFormatException` 等）与 `UserFacingError` 自身，并做一次人为注入违规的反向验证后恢复。
- 验收：新增单测先红后绿；full 额外独立跑 `:app:compileFullDebugKotlin` 与 `:app:compileFullReleaseKotlin`（不冒充 lite 门禁）；`rg` 复核 full 无残留；门禁全绿。

### 3. G3 桌面端可见反馈

- 在 `shared/src/commonMain/.../ui/components/AppSnackbar.kt`（已在 M3 白名单）增加对外可用的 `AppMessageHostState(scope)` 与 `AppMessageHost(state, modifier)`：
  实现 `showJob?.cancel()` + `currentSnackbarData?.dismiss()` 的新消息顶旧消息状态机，支持短/长提示；业务页不接触 Material 3 类型，不改白名单。
- `shared/src/jvmMain/.../platform/` 消息总线为可注入/可清空的有缓冲 `Channel`（UNLIMITED），事件携带 `UserMessageDuration`；
  `DesktopUserMessageSink` 同时 override `showShortMessage` / `showLongMessage` / `showMessage`；`rememberUserMessageSink()` 委托给非 composable 工厂，便于单测。
- 移除对 macOS `terminal-notifier` 的依赖，只保留 `println` + 总线。
- 在 `DesktopZhihuMain` 根部包一层 `Box`，收集总线事件并调用 `AppMessageHostState`，`AppMessageHost` 放**顶部居中**（留出状态栏/顶栏间距），
  与 `ZhihuMain` 已有的底部 `UndoMessageHost` 分槽显示，不改共享 `ZhihuMain` 结构、不抢撤销条底部位。
- 新增持久单测：总线短/长语义与缓冲（未收集前多条、连续多条）、`AppMessageHostState` 顶替状态机（新消息覆盖旧消息）；临时 JVM UI 用例核对渲染后删除并记录证据。
- 验收：JVM 测试通过、桌面编译通过、`check_m3_imports` 不新增白名单。

### 4. G6 推荐偏好备份补全

- `BlocklistBackup.kt`：
  - 版本号升 5；新增 `TypeWeightBackup(answer, article, question, video, pin)`（5 个字段无默认值，避免半截 JSON 静默补默认）。
  - 编码增加可选 `settingsStore: SettingsStore?`：只要传入就**始终写入** `contentTypeWeights`（含默认权重），保证默认权重 round-trip 也能覆盖目标设备自定义值。
  - 导入增加可选 `settingsStore: SettingsStore?`：**version ≤ 4 或缺字段** 时不动现有权重（旧备份兼容）；**version ≥ 5 且带字段** 时校验 5 个值有限且在 `MIN_WEIGHT..MAX_WEIGHT`，两位舍入后覆盖；任一值非法则整段拒绝并保持现有值。
  - 摘要追加明确状态：`类型权重 已恢复 / 未包含 / 无效 / 跳过`，失败时不报已恢复。
  - `NotInterestedRecord` 本轮不导出：在 `docs/gap-closure-plan-1.2.4.md` 与 `docs/roadmap.md` 明确「负反馈记录暂不随备份迁移，待后续裁决」，G6 标为「类型权重已补；负反馈待裁决」而非全闭环。
- 接入三处调用：`UiSupportFiles.rememberBlocklistRuleImporter`（`rememberSettingsStore()`）、
  `AndroidUiRuntimes.rememberBlocklistRuleExporter`、`JvmUiRuntimes.rememberBlocklistRuleExporter`；导入后 `BlocklistSettingsScreen` 重新读取设置路径确认 `RecommendationPreferencesScreen` 返回时同步。
- 补测试：新 v5 含字段序列化、默认权重备份覆盖自定义权重、旧 v3/v4 缺字段不覆盖现有权重、非法值（空/超界/NaN）拒绝、摘要状态、其他 blocklist 数据不受影响；现有测试继续通过。
- 验收：`:shared:jvmTest` 全绿，`assembleLiteDebug` 等门禁全绿。

## 三、对抗性审阅结论（已回填并采纳）

独立审查结论为「改完再开工」，已采纳全部必须改：
1. G1 full 改动显式增加独立 `:app:compileFullDebugKotlin` 验证，不拿 lite 冒充 full。
2. G1 扫描范围扩到 `shared/src/{commonMain,androidMain,jvmMain}` + `app/src/{main,full}`，规则覆盖模板串、`?:`、跨行/赋值等，并做反向注入验证。
3. G1 增加 `UserReadableException` 标记接口保留应用自有中文异常，逐个列明，定死 `toUserFacingMessage()` 口径与测试。
4. G3 `AppMessageHostState` 自管 cancel/dismiss 顶替状态机；sink 保留短/长；抽出非 composable 工厂供测试。
5. G3 普通消息放顶部居中，与底部 `UndoMessageHost` 分槽；总线可注入/可清空/带缓冲并补生命周期测试。
6. G6 明确 v5 始终写字段、旧版缺字段不覆盖，补默认值覆盖和非法值测试。
7. G6 明确 `NotInterestedRecord` 待裁决不导出并在缺口清单/roadmap 落字；类型权重校验有限性与上下界。
8. G16 增加可复现验收命令和最终收尾：回写缺口清单、roadmap、执行记录，并覆盖 `无 Rust 工具链` 等陈旧表述。

对审阅「需要你定的」按默认拍板：v5 导出始终写入（默认权重也覆盖）；`NotInterestedRecord` 暂不导出；应用自有中文异常走标记接口；桌面普通消息顶部居中、撤销条保持底部。
其余建议已采纳：full 模型错误一并映射；full Toast 保留 Toast 但换中文；G1/G3/G6 串行执行避免文件冲突；执行记录附命令与退出码；G3 保留状态机单测与临时 UI 核对记录。

## 四、执行记录

执行日期：2026-12-17（基线 `9d4a7d1b`）。

### 4.1 G1 错误文案统一

- 实现：`UserFacingError.kt` 新增 `UserReadableException`、`Throwable.toUserFacingMessage()`，并保留异常链中的中文应用异常；`UnknownImageFormatException`、`ZhihuLoginTokenException`、`ZhihuIdentityApiException`、`QrLoginRiskControlException`、`QrLoginRequestException`、`SummaryServiceException` 实现标记。
- 替换范围：`shared/src/{commonMain,androidMain,jvmMain}` 与 `app/src/{main,full}` 中用户可见提示/错误字段/Toast，共 39 个文件（含 full 模型错误、NLP Toast、朗读、导出、登录、评论、收藏、每日、设置页等）。
- 测试：`UserFacingErrorTest` 新增中文标记异常、英文标记异常不泄漏、中文 `IllegalStateException` 保留、`toUserFacingMessage` 用例；`UserFacingMessageSourceTest` 静态扫描 5 个生产源码根目录。
- 反向验证：临时加入 `TemporaryRawMessageViolation.kt`（含 `sink.showShortMessage("失败：${e.message}")`）→ `:shared:jvmTest --tests ...UserFacingMessageSourceTest` 退出码 1、报 `FAILED` → 删除该文件后该测试恢复通过。
- 期间修正测试暴露的真实回归：`CollectionsViewModelTest.httpSuccessWithoutDeleteConfirmationIsRejected` 期望保留服务端/应用层中文错误「无权删除」，因此 `toUserFacingError()` 在兜底前保留应用层中文异常 message（新增单测覆盖），最终 672 tests / 0 failed。

### 4.2 G3 桌面端可见反馈

- 实现：`AppSnackbar.kt` 新增 `AppMessageHostState`（cancel/dismiss 顶替 + 短 4s/长 10s 自管超时）与 `AppMessageHost`（放在已白名单文件内，业务页不接触 M3 类型）；`JvmPlatformCapabilities.kt` 新增可注入 `DesktopUserMessageBus`（unbounded Channel）与非 composable `desktopUserMessageSink` 工厂，`rememberUserMessageSink()` 委托给它并同时覆盖短/长/通用三条路径，移除 macOS `terminal-notifier`；`DesktopZhihuMain` 在根部 `Box` 收集总线并在顶部居中渲染 `AppMessageHost`，与底部 `UndoMessageHost` 分槽。
- 持久单测：`DesktopUserMessageSinkTest`（短/长/显式时长与未收集前缓冲）、`AppMessageHostStateTest`（新消息顶替、短/长超时）。
- 临时 UI 核对：`TempDesktopMessageHostUiTest` 渲染 `AppMessageHost` 并显示「桌面提示验证」断言可见，`:shared:jvmTest --tests ...TempDesktopMessageHostUiTest` 通过后已删除用例，不入仓库。

### 4.3 G6 推荐偏好备份补全

- 实现：`BlocklistBackup` 默认 version=5；`TypeWeightBackup` 必填 5 字段；`encodeBlocklistBackup` / `importBlocklistBackupFromJsonText` 增加可选 `settingsStore`；v5 始终导出权重，旧版/缺字段不覆盖，非有限或越界值整段拒绝，摘要输出 `类型权重 已恢复/未包含/无效/跳过`。`UiSupportFiles`、`AndroidUiRuntimes`、`JvmUiRuntimes` 三处接入 `SettingsStore`。
- `NotInterestedRecord`：本轮不导出，已在缺口清单与 roadmap 写明「暂不随备份迁移，待后续裁决」。
- 测试：`BlocklistBackupTest` 覆盖 v5 字段序列化；`RecommendationPreferenceDaoTest` 覆盖默认权重覆盖自定义权重、旧 v4 缺字段不覆盖、非法值拒绝；原有偏好 round-trip 与旧 JSON 兼容测试继续通过。

### 4.4 G16 文档状态对齐

- 更新 `docs/secondary-dev-prd.md`（状态改为范围定稿+当前进度索引，M1/M2 旧记录标注历史）、`docs/roadmap.md`（顶部当前状态、阻塞项 full 解除、1.2.4 后补全记录）、`docs/qa/test-plan.md`（历史执行记录状态与 Rust 工具链事实）、`AGENTS.md`（设备许可措辞保留禁止用构建冒充设备验证；源码同步说明）。
- 验收扫描：`rg -n "待实现|期间不发中间 Release|full 变体本机不可编译|无 Rust 工具链|状态：执行中" docs/secondary-dev-prd.md docs/roadmap.md docs/qa/test-plan.md AGENTS.md` 仅命中 `docs/roadmap.md` 1.1.0 历史记录一行，且该行已显式标注「历史记录，2026-12-16 已解除」；无现行状态描述漂移。

### 4.5 门禁命令与结果

| 命令 | 结果 |
| --- | --- |
| `./gradlew assembleLiteDebug :shared:ktlintCommonMainSourceSetCheck :shared:ktlintAndroidMainSourceSetCheck :shared:ktlintJvmMainSourceSetCheck :shared:ktlintJvmTestSourceSetCheck :shared:jvmTest :app:compileLiteDebugAndroidTestKotlin :desktopApp:compileKotlin` | exit 0，BUILD SUCCESSFUL；`jvmTest` 672 tests / 0 failed |
| `./gradlew :app:compileFullDebugKotlin`（独立调用） | exit 0，BUILD SUCCESSFUL |
| `./gradlew :app:compileFullReleaseKotlin`（独立调用） | exit 0，BUILD SUCCESSFUL |
| `node tools/check_m3_imports.mjs` | exit 0，31 files import material3，0 stale |

### 4.6 本轮未做（保留在缺口清单）

G2 离线横幅全列表、G4 AIGC 样本、G5 full 模型导入/镜像、G7 不感兴趣联动裁决、G8 targetSdk 36、G9–G11 桌面/大屏、G12 签名迁移、G13/G14 CI 与发版脚本、G15 旧 Draft/依赖告警、G17–G23 设备与性能验证。
