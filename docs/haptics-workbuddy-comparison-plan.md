# WorkBuddy 震动反馈对比与知乎M 触感优化方案

> 状态：已执行（2026-12-18）。静态研究 + 代码落地；真机验收待用户许可后执行，执行记录见 §八。
> 研究对象：`C:\Users\KLsing\Downloads\com.tencent.workbuddy.app.apk`（`com.tencent.workbuddy.app` 2.13.0 / versionCode 1307 / minSdk 24 / targetSdk 36）。
> 方法：APK 解包 + jadx 反编译 `classes*.dex` + Flutter `libapp.so` 字符串表与引擎类检查 + RN `assets/index.android.bundle` 静态扫描。未安装到设备，未操作真机。
> 关联：`docs/haptics-research.md`（知乎M 现有触觉调研与 2026-12-04 裁决）。

## 一、结论速览

1. **技术路线同源**：WorkBuddy 的 UI 触觉走 Flutter `HapticFeedback` → 引擎 `PlatformPlugin` → `decorView.performHapticFeedback(constant)`；知乎M 走 Compose `LocalHapticFeedback` → `HapticFeedbackConstantsCompat` → `ViewCompat.performHapticFeedback`。两者都使用系统 View 触觉常量，都受系统「触摸振动」开关约束，都未在 UI 层自定义 `VibrationEffect` 波形。
2. **WorkBuddy 是「强度阶梯」模型**：随包 Dart 字符串中明确出现 `lightImpact` / `mediumImpact` / `heavyImpact` / `selectionClick` 四种参数；引擎还内置 success/warning/error 三类通知触觉，但 App 字符串未使用。其实际可用粒度比知乎M少。
3. **知乎M 是「语义事件」模型且更新**：已使用 `Confirm` / `Reject` / `ToggleOn` / `ToggleOff` / `GestureThresholdActivate` / `SegmentTick` / `SegmentFrequentTick` 等 Android 13/14 语义常量，并带三级回退；比 WorkBuddy 的四个旧常量更细。
4. **真正值得优化的是「用错类型」和「文案失配」**：知乎M 有 9 处把 `LongPress` 当作双击或手势阈值反馈（`ArticleScreen` 6 处、`AnswerVerticalOverscroll` 2 处、`CommentScreen` 1 处），与 `FeedPullToRefresh` 已用 `GestureThresholdActivate` 不一致；设置页「触感反馈」说明只写了 3 种触发，远小于实际接线范围。这比照搬 WorkBuddy 的 API 更有收益。
5. **不照搬的部分**：不引入 WorkBuddy 的 RN `Vibration` 任意时长/波形路径，不绕过系统触觉开关，不新增第三方依赖，不给高频滚动/tab 切换/卡片整体按压加震。

## 二、WorkBuddy 2.13.0 静态取证

### 2.1 Flutter 引擎映射（`classes2.dex` 反编译）

`io.flutter.plugin.platform.PlatformPlugin` 的 `k(oa.e)` 把 Flutter 触觉类型直接映射到 `decorView.performHapticFeedback(int)`：

| Flutter 类型（引擎枚举） | Android 常量 | 常量值 | 备注 |
| --- | --- | ---: | --- |
| `STANDARD` | `LONG_PRESS` | 0 | Flutter 标准震动路径 |
| `LIGHT_IMPACT` | `VIRTUAL_KEY` | 1 | 轻按 |
| `MEDIUM_IMPACT` | `KEYBOARD_TAP` | 3 | 中档 |
| `HEAVY_IMPACT` | `CONTEXT_CLICK` | 6 | 重档 |
| `SELECTION_CLICK` | `CLOCK_TICK` | 4 | 选择刻度 |
| `SUCCESS_NOTIFICATION` | `CONFIRM` | 16 | 仅 `SDK_INT >= 30`，低版本直接 no-op |
| `WARNING_NOTIFICATION` | `KEYBOARD_TAP` | 3 | 仅 `SDK_INT >= 30`，低版本直接 no-op |
| `ERROR_NOTIFICATION` | `REJECT` | 17 | 仅 `SDK_INT >= 30`，低版本直接 no-op |

结论：WorkBuddy 的触觉全部依赖系统 `View.performHapticFeedback`；没有 `Vibrator` 调用进入 Flutter 触觉通道。

### 2.2 App 实际词汇与设置（`libapp.so` 字符串表）

可证实的字符串：

- `HapticFeedbackType.lightImpact`
- `HapticFeedbackType.mediumImpact`
- `HapticFeedbackType.heavyImpact`
- `HapticFeedbackType.selectionClick`
- `HapticFeedback.vibrate`（Flutter 触觉通道方法名，所有 `HapticFeedback.*` 调用共用）
- 设置文案：`触感反馈`（UTF-16LE）、`Haptic Feedback`
- 偏好键/标识：`settings_haptic_enabled`、`mine-preferences-haptic-switch`
- 日志字段：`hapticEnabled:`

未出现的字符串：`successNotification` / `warningNotification` / `errorNotification` 等参数；即引擎虽内置通知类映射，随包 App 没有走这些分支。

可得出：

- WorkBuddy 有用户可关闭的「触感反馈」开关；`mine-preferences-haptic-switch` 暗示位于「我的 → 偏好设置」的开关，但默认值和具体 UI 位置未在静态分析中核实。
- 未能从字符串反推出每个交互对应哪种 `Impact`（Dart AOT 符号已混淆，调用点无法可靠定位）；因此本方案只比较其**能力集与通道映射**，不臆测它的具体触发点。

### 2.3 RN 层（`assets/index.android.bundle`）

- 随包 bundle 中只有 TDesign 的 `ConfigProvider` → `HapticsContextProvider`（`onHaptics` prop）基础设施；未见调用方使用 `onHaptics`。
- React Native 原生 `com.facebook.react.modules.vibration.VibrationModule` 支持 `VibrationEffect.createOneShot` 与 `createWaveform`，但 5.4MB 的随包 JS bundle 中只有 Vibration 包装器定义，没有产品代码调用 `.vibrate(...)`。
- Manifest 声明了 `android.permission.VIBRATE`，这可能是 RN 模块或推送/其他 SDK 的遗留声明，不能据此判定 UI 触觉用了自定义震动。

**范围限制**：只覆盖随包 assets/dex/so 的静态证据；未验证实际每处交互的手感、时长与波形，也未覆盖联网下发的动态 bundle/插件。

## 三、与知乎M现状对比

### 3.1 架构与体验对比

| 维度 | WorkBuddy 2.13.0 | 知乎M 现状 | 结论 |
| --- | --- | --- | --- |
| UI 框架 | Flutter + RN 混合（主触觉在 Flutter 通道） | Kotlin Multiplatform + Compose（仅 Android 产品） | 单栈更简单 |
| 触觉通道 | `PlatformPlugin` → `decorView.performHapticFeedback` | `Compose LocalHapticFeedback` → `HapticFeedbackConstantsCompat` → `ViewCompat.performHapticFeedback` | 同源，均跟随系统 |
| API 更新度 | 四个旧常量（0/1/3/4/6）；通知类仅有引擎映射且 <30 no-op | 13 种语义类型 + <30/<34 回退 | 知乎M更兼容、更细 |
| 用户开关 | 有 `settings_haptic_enabled` / `触感反馈` / `Haptic Feedback` | 有 `hapticFeedbackEnabled`（默认 true）+ 设置项「触感反馈」，主题根门控全部调用点 | 结构对等 |
| 设计模型 | 强度阶梯（light / medium / heavy）+ selection | 行为语义（Confirm / Reject / Toggle / Threshold / Segment / Menu / LongPress） | 语义更适合结果反馈，但接线需一致 |
| 自定义波形 | 随包 UI 层未见 | 未使用，走系统 View 常量 | 双方都不该为「高级感」贸然引入波形 |
| 设置说明 | 未验证 | 仅写「下拉到位、双击刷新、开关切换」 | 明显失配，需更新 |
| 存量误用 | 不可比（无源码调用点） | 9 处 `LongPress` 被用于双击/阈值 | 需修正 |

### 3.2 类型映射对照（按等价意图）

| 意图 | WorkBuddy 可走类型 → 常量 | 知乎M 现状 → 常量 | 评价 |
| --- | --- | --- | --- |
| 主按钮轻按 | `lightImpact` → `VIRTUAL_KEY`(1) | `VirtualKey` → `VIRTUAL_KEY`(1) | 完全等价，保留 |
| 离散选择 / 滑杆跨步 | `selectionClick` → `CLOCK_TICK`(4) | `SegmentFrequentTick`（API34+ 原生，<34 回退 `CLOCK_TICK`） | 同源，知乎M API34+ 更细 |
| 下拉/阈值跨越 | 无专用 threshold API，只能用 impact/selection 近似 | 下拉：`GestureThresholdActivate`（API34+，<34 回退 `CONTEXT_CLICK`）；**上下 overscroll / 横滑阈值却用了 `LongPress`** | 需统一为 `GestureThresholdActivate` |
| 双击确认/操作触发 | 只能近似 `mediumImpact` → `KEYBOARD_TAP`(3) | **6 处双击动作用了 `LongPress`(0)** | 需改为 `Confirm`（API30+；<30 回退 `VIRTUAL_KEY`） |
| 成功确认 | 引擎有 `SUCCESS_NOTIFICATION` 但 App 未用；实际只有旧 impact | `Confirm`（API30+，<30 回退 `VIRTUAL_KEY`） | 保留 |
| 拒绝/失败 | 引擎有 `ERROR_NOTIFICATION` 但 App 未用；实际只有旧 impact | `Reject`（API30+，<30 回退 `LongPress`） | 保留 |
| 菜单展开/重反馈 | `heavyImpact` → `CONTEXT_CLICK`(6) | `ContextClick` → `CONTEXT_CLICK`(6) | 等价，保留 |
| 长按菜单/进入拖拽 | 无 Flutter LongPress API（标准 vibrate 走 `LONG_PRESS`） | `LongPress` → `LONG_PRESS`(0) | 保留在真正的长按/拖拽入口 |
| 设置开关 | 只能借用旧常量 | `ToggleOn` / `ToggleOff`（API34+，<34 分别回退 `CONTEXT_CLICK` / `CLOCK_TICK`） | 知乎M更贴切，保留 |

### 3.3 知乎M代码事实与问题清单

1. `ui/ArticleScreen.kt` L256/270/285/289/293/297：`handleBodyDoubleTap` 的 6 个双击动作全部发 `HapticFeedbackType.LongPress`。双击不是长按，重震语义错误，也偏离 WorkBuddy 的轻/中档思路。
2. `ui/components/AnswerVerticalOverscroll.kt` L191/284：上下拖拽越界阈值用 `LongPress`，与 `FeedPullToRefresh` 的 `GestureThresholdActivate` 不一致。
3. `ui/CommentScreen.kt` L328：横滑距离阈值触发也用 `LongPress`，同样应归入阈值类。
4. `ui/components/DraggableRefreshButton.kt` L187（拖起）与 `markdown/RenderMarkdown.kt` L139（图片长按）是真正的长按/进入拖拽，保留 `LongPress`。
5. `ui/subscreens/AppearanceSettingsScreen.kt` L1029：设置说明「下拉到位、双击刷新、开关切换时轻微振动」漏掉主按钮按压、菜单展开、滑杆跨步、sheet 吸附、点赞/收藏/关注结果、双击正文动作等实际接线，且未写关闭后的静默语义。
6. 通用离散选择控件 `AppControls.kt` 的 `AppSegmentedChoice`、`AppCheckbox`、`AppRadioButton` 以及 `AppOverlays.kt` 的 `AppDropdownMenuItem` 目前没有触觉；而 WorkBuddy 明确具备 `selectionClick` 能力。是否补点需要先审计调用方，避免与父级反馈双发。
7. 现有门控架构（`Theme.kt` 捕获 `LocalHapticFeedback` 并在 `hapticFeedbackEnabled=false` 时替换 `SilentHapticFeedback`）工作正常，不需要改。

## 四、优化方案

### 目标与非目标

**目标**：

- 让每个触觉调用与「用户实际做了什么」在语义和强度上匹配；
- 保留知乎M在 Android 13/14+ 的细分语义常量优势，等效处向 WorkBuddy 的轻/中/重直觉对齐；
- 把用户可见的设置说明改准确；
- 只改必要文件，不引入新依赖、不新增权限、不写自定义波形。

**非目标 / 明确不做**：

- 不引入 WorkBuddy 的 RN `Vibration` 或任意毫秒数/波形震动；
- 不绕过系统「触摸振动」开关；
- 不给滚动、tab 切换、pager 翻页、卡片整体按压、图片查看器加触觉（沿用 2026-12-04 裁决）；
- 不为触觉新增包装层或抽象框架（保持 `LocalHapticFeedback` + Compose 类型直连，避免「只转发一次」的 helper）。

### P0：行为修正（建议先做，范围小而确定）

| # | 文件 / 位置 | 现状 | 改为 | 理由 |
| --- | --- | --- | --- | --- |
| 1 | `ui/ArticleScreen.kt` `handleBodyDoubleTap` 6 处 | `LongPress` | `Confirm` | 双击是操作确认/触发，不是长按；避免重震 |
| 2 | `ui/components/AnswerVerticalOverscroll.kt` L191/L284 | `LongPress` | `GestureThresholdActivate` | 与下拉刷新阈值统一，过阈值只触发一次 |
| 3 | `ui/CommentScreen.kt` L328 | `LongPress` | `GestureThresholdActivate` | 同上，阈值语义 |
| 4 | `ui/subscreens/AppearanceSettingsScreen.kt` L1029 | 说明只列 3 项 | 改为覆盖实际范围并说明关闭/系统约束，例：「按钮按压、开关切换、下拉/双击刷新、点赞收藏等操作会提供轻微振动；关闭后全部静默，仍受系统『触摸振动』约束。」 | 消除文案与实现的失配 |
| 5 | `docs/haptics-research.md` | 现状盘点仍把 `CommentScreen` 等写作长按 | 同步修正盘点与本方案链接 | 文档跟代码对齐 |

保留不改：`DraggableRefreshButton` 的 `LongPress`（进入拖拽）、`RenderMarkdown` 的 `LongPress`（长按菜单）、`SettingItemWithSwitch` 的 `ToggleOn/Off`、`AppSlider` 的 `SegmentFrequentTick`、`FeedPullToRefresh` 的 `GestureThresholdActivate`、`MyModalBottomSheet` 的 `SegmentTick`、`AppDropdownMenu` 的 `ContextClick`、主按钮 `VirtualKey`、点赞/收藏/关注结果 `Confirm/Reject`、图片查看器 `NoopHapticFeedback`。

### P1：可选补点（对齐 WorkBuddy 的 selectionClick，需先确认）

候选点（按收益/风险排序，未确认前不动代码）：

1. `AppSegmentedChoice`：选中值变化且启用时发 `SegmentTick`（API34+ 原生，<34 回退 `ContextClick`）。低频离散选择，收益明确。
2. `AppDropdownMenuItem`：点击菜单项时发 `SegmentTick`，与菜单打开时的 `ContextClick` 区分「打开」和「选中」。
3. `AppCheckbox` / `AppRadioButton`：先审计调用方是否存在外层行点击或父级反馈；确认无重复后，复选建议 `ToggleOn/ToggleOff`、单选建议 `SegmentTick`。
4. 赞同/反对按钮的结果反馈：PRD U4.2 要求点赞/收藏/关注成功轻触觉；目前 `VoteUpCoordinator` 无结果触觉，只有双击正文时发手势触觉。若补，需定义与双击即时触觉的去重方案（避免「双击一次振两次」），不在 P0 内做。

### P2：真机对照调音（需明确许可后进行）

真机安装/操作按项目边界默认禁止，本方案不自动执行。获许可后：

1. 用物理手指在同一台小米设备上分别验证知乎M与 WorkBuddy 的等效操作；adb 注入 tap 不触发手势触觉，不可替代物理手指。
2. 用 `dumpsys vibrator_manager` 按时间窗 + uid 记录振动历史，比较时长/强度/波形；四象限沿用既有口径：系统层用 MIUI 键 `settings put system haptic_feedback_disable 0|1`（AOSP 键在 MIUI 上不抑制 App 振动，已有反例留档），App 层用「触感反馈」开关。
3. 重点核对：`Confirm` 与 WorkBuddy `mediumImpact` 在目标机型上的强度是否差太多；`AppDropdownMenu` 的 `ContextClick` 是否偏重；双击正文不再重震后手感是否合适；阈值跨越只触发一次、无双发。
4. 若设备对照发现某个语义常量的手感明显不合适，再单独修名单常量（只改调用点类型，不引入自定义波形）。

### 验证与门禁

- 必跑：`./gradlew assembleLiteDebug`、`:shared:ktlintCommonMainSourceSetCheck :shared:ktlintAndroidMainSourceSetCheck :shared:ktlintJvmMainSourceSetCheck :shared:ktlintJvmTestSourceSetCheck`、`:shared:jvmTest`。
- 静态自查：全局搜索 `HapticFeedbackType.`，确认 `LongPress` 只保留在真正的长按/拖起入口；无新增 `Vibrator`/`VibrationEffect`/权限声明。
- 触觉属于纯展示层交互，按仓库约定不为它新增单测；用现有测试做回归，用真机四象限+物理手指做验收。
- 未获设备许可时，真机项只能标为阻塞项，不以「构建通过」冒充设备验证。

## 五、待用户裁决

1. P0 第 1 项：双击正文触觉是否同意从 `LongPress` 改为 `Confirm`？
2. P0 第 2/3 项：上下越界/横滑阈值是否同意统一为 `GestureThresholdActivate`？
3. P1：是否要给 `AppSegmentedChoice`、菜单项、复选框/单选框补 selection 类触觉（逐项确认）？
4. 是否允许后续在真机上安装/并排运行 WorkBuddy 做波形与手感 A/B？

## 六、预估变更文件（P0）

- `shared/src/commonMain/kotlin/com/github/zly2006/zhihu/ui/ArticleScreen.kt`
- `shared/src/commonMain/kotlin/com/github/zly2006/zhihu/ui/components/AnswerVerticalOverscroll.kt`
- `shared/src/commonMain/kotlin/com/github/zly2006/zhihu/ui/CommentScreen.kt`
- `shared/src/commonMain/kotlin/com/github/zly2006/zhihu/ui/subscreens/AppearanceSettingsScreen.kt`
- `docs/haptics-research.md`（同步盘点）
- `docs/haptics-workbuddy-comparison-plan.md`（本文件）

## 七、证据索引与限制

- APK 解包：`classes.dex`、`classes2.dex`、`assets/index.android.bundle`、`lib/arm64-v8a/libapp.so`、`res`。
- Flutter 映射：`classes2.dex` 反编译 `io/flutter/plugin/platform/o.java`（`k(oa.e)`）与 `io/flutter/plugin/platform/f.java`（枚举序）。
- App 词汇/设置：`libapp.so` 字符串表含 `HapticFeedbackType.lightImpact/mediumImpact/heavyImpact/selectionClick`、`HapticFeedback.vibrate`、`触感反馈`、`Haptic Feedback`、`settings_haptic_enabled`、`mine-preferences-haptic-switch`、`hapticEnabled:`；未含 success/warning/error 参数。
- RN 层：`assets/index.android.bundle` 仅 TDesign `HapticsContextProvider`/`onHaptics` 基建与 RN Vibration 包装器定义，无产品代码 `.vibrate(...)` 调用；原生 `com.facebook.react.modules.vibration.VibrationModule` 支持 `createOneShot`/`createWaveform` 但随包 JS 未调用。
- 限制：未安装运行、未取真机波形/手感；WorkBuddy 每个交互的具体触发点因 Flutter 符号混淆无法静态确认，以上仅对其能力集与通道映射下结论。

## 八、执行记录（2026-12-18）

### 已落地

- **P0-1 双击正文动作**：`ui/ArticleScreen.kt` `handleBodyDoubleTap` 6 处 `LongPress` → `Confirm`。
- **P0-2 上下越界阈值**：`ui/components/AnswerVerticalOverscroll.kt` 2 处 `LongPress` → `GestureThresholdActivate`。
- **P0-3 横滑阈值**：`ui/CommentScreen.kt` 1 处 `LongPress` → `GestureThresholdActivate`。
- **P0-4 设置说明**：`ui/subscreens/AppearanceSettingsScreen.kt` 文案改为覆盖实际范围并写明关闭静默与系统约束。
- **P1 离散选择补点**（按第一性原理只补独立、状态变化的控件反馈）：
  - `AppCheckbox`：切换时 `ToggleOn` / `ToggleOff`；
  - `AppRadioButton`：由未选中变为选中时 `SegmentTick`；
  - `AppSegmentedChoice`：选中变化时 `SegmentTick`，重复点击已选中段不再振动。
- **文档同步**：`docs/haptics-research.md` §二现状盘点修正并登记本方案。

### 未做及理由（第一性原理）

- `AppDropdownMenuItem` 不加条目点击触觉：`AppDropdownMenu` 展开已有 `ContextClick`，菜单项多为导航/动作入口而非状态选择，避免单次菜单操作双发；状态选择已由独立控件（Radio/Segmented）承担。
- `VoteUpCoordinator` 不补结果触觉：双击赞同已有即时手势 `Confirm`，再叠加异步结果会双发；普通赞同按钮属于图标按钮（既有裁决图标按钮不加触觉）。
- 不引入自定义波形 / RN Vibration / 新依赖，保持系统 View 触觉与既有门控。

### 门禁

- `./gradlew assembleLiteDebug`：通过。
- `./gradlew :shared:ktlintCommonMainSourceSetCheck :shared:ktlintAndroidMainSourceSetCheck :shared:ktlintJvmMainSourceSetCheck :shared:ktlintJvmTestSourceSetCheck`：通过。
- `./gradlew :shared:jvmTest`：通过。
- 真机触觉四象限 / 与 WorkBuddy 同机 A/B：**阻塞**，未获设备操作许可，未执行。
