# 震动反馈（Haptics）调研：在哪里加、怎么加

> 状态：调研完成，裁决已定（2026-12-04）。用户指令「帮我研究一下震动动效，看看在哪里添加比较好，做调研」。实现并入 E14-d（`docs/ui-e14-plan.md` §九）；裁决记录见 §九。
> 关联：`docs/secondary-dev-prd.md` U4（L197-202，反馈承诺）、`docs/ui-e14-plan.md`（E14 分期）、`docs/design.md`（这也语言）。
> 证据口径：本地 Gradle 缓存二进制（javap / 字符串扫描）+ compose-multiplatform-core jb-main 与 androidx 源码交叉核对，索引见 §十。

## 一、结论速览

1. **零新依赖可做**：commonMain `LocalHapticFeedback` 在 Android 原生有效——13 种语义类型、老 API 自动回退、免 VIBRATE 权限、自动跟随系统「触摸振动」开关。
2. **桌面 JVM 与 macOS 在 CMP 1.12.2 均为 no-op**（二进制级证据）。macOS 触觉不做：用户无支持打算与计划（2026-12-04 裁决）。
3. **现状缺口**：全 app 仅 3 处长按震动；PRD U4.1「主要按钮与卡片点击触觉 + 设置可关」、U4.2「成功轻触觉」均未兑现。
4. **推荐架构**：主题根一次性门控（ThemeManager 状态模式 + `CompositionLocalProvider`），新增偏好键默认开；业务消费点零散接入，存量 3 处自动被门控覆盖。
5. **选点原则**：低频确认类（阈值跨越、刷新确认、提交结果、菜单打开）优先；高频按压类克制；tab 切换 / 滚动 / 翻页不加。
6. 第三方库 multihaptic 倾向否决（依赖成本 > 收益，见 §八）。

## 二、现状盘点（代码事实）

| 位置 | 现状 |
| --- | --- |
| `ui/components/DraggableRefreshButton.kt` L122 | 拖动起始 `LongPress`（存量，保留） |
| `ui/CommentScreen.kt` L327 | 长按 `LongPress`（存量，保留） |
| `ui/RenderMarkdown.kt` L137 | 长按 `LongPress`（存量，保留） |
| `ui/components/UiComponentSupport.kt` L294/L352 | 图片查看器刻意 `NoopHapticFeedback`（有意设计，不动） |
| `ui/components/FeedPullToRefresh.kt` L68-88 | M3 `PullToRefreshBox`；material3-desktop 1.10.0-alpha05 的 15 个 pulltorefresh 类扫描无任何 Haptic 引用 → **阈值震动需自加** |
| `ui/ZhihuMain.kt` L239-241 | 重选当前 tab → `scrollToTopTrigger++`，无触觉；双击刷新状态机属 E14-b 待建 |
| PRD U4.1（L199） | 「所有主要按钮与卡片可点击区域启用 LocalHapticFeedback，设置项可关闭」——未兑现 |
| PRD U4.2（L200） | 「点赞/收藏/关注成功时…一次轻触觉」——未兑现 |

## 三、平台能力矩阵（CMP 1.12.2）

### Android：有效，主战场

- 实现链：compose ui `DefaultHapticFeedback(view)` → `HapticFeedbackConstantsCompat` 常量 → `ViewCompat.performHapticFeedback`（jb-main `HapticFeedback.android.kt`；本地实际解析工件 `androidx.compose.ui:ui-android:1.12.1` 的 `DefaultHapticFeedback.class` 含全部类型 getter 与 ViewCompat 引用，交叉证实）。
- **免 VIBRATE 权限**：走 `View.performHapticFeedback` 路径，与 `Vibrator` API 无关。
- **跟随系统**：系统「触摸振动」（`Settings.System.HAPTIC_FEEDBACK_ENABLED`）关闭时自动 no-op；view 级 `hapticFeedbackEnabled` 同样生效。app 内开关是第二层门，两层都开才振。
- 项目 SDK：minSdk 27 / targetSdk 35 / compileSdk 37（`app/build.gradle.kts` L47-52）。
- 13 类型映射与回退（`HapticFeedbackConstantsCompat.getFeedbackConstantOrFallback`，androidx 源码）：

| HapticFeedbackType | 原生常量（最低 API） | API<30 回退 | API<34 回退 |
| --- | --- | --- | --- |
| LongPress | LONG_PRESS (0) | — | — |
| VirtualKey | VIRTUAL_KEY (1) | — | — |
| KeyboardTap | KEYBOARD_TAP (3) | — | — |
| ContextClick | CONTEXT_CLICK (23) | — | — |
| TextHandleMove | TEXT_HANDLE_MOVE (27) | — | — |
| GestureEnd | GESTURE_END (30) | CONTEXT_CLICK | — |
| Confirm | CONFIRM (30) | VIRTUAL_KEY | — |
| Reject | REJECT (30) | LONG_PRESS | — |
| ToggleOn | TOGGLE_ON (34) | — | CONTEXT_CLICK |
| ToggleOff | TOGGLE_OFF (34) | — | CLOCK_TICK |
| GestureThresholdActivate | GESTURE_THRESHOLD_ACTIVATE (34) | — | CONTEXT_CLICK |
| SegmentTick | SEGMENT_TICK (34) | — | CONTEXT_CLICK |
| SegmentFrequentTick | SEGMENT_FREQUENT_TICK (34) | — | CLOCK_TICK |

→ minSdk 27 设备上**所有类型都有震动**，老设备语义降级（如 Confirm 变普通按键 tick）但不消失。
→ compose 类型集**没有** `GestureThresholdDeactivate` / `DragStart`：拉回阈值下方的「取消」tick 只能用 ContextClick 或不加；拖动起始沿用 LongPress（现状即如此）。

### 桌面 JVM：no-op（二进制证据）

`ui-desktop-1.12.2.jar` 内 `androidx/compose/ui/platform/DefaultHapticFeedback.class`（Compiled from `DefaultHapticFeedback.skiko.kt`）javap 反编译：单例 object，`performHapticFeedback` 方法体仅一条 `return`。桌面无震动，调用无害。

### macOS：no-op（证据）；触觉不做

- macosMain 共享 skiko 层；jb-main `compose/ui/ui/src/macosMain/.../platform/` 仅 TextInput/Clipboard/UriHandler 三文件，无 haptic 实现；本地 `ui-macosArm64Main-1.12.2.klib` 全字符串扫描无 `NSHapticFeedbackManager` / `performFeedback` 引用。
- 裁决（2026-12-04）：用户没有支持 macOS 触觉的打算和计划，自接方案删除。macOS 端调用保持 no-op，无害。

### iOS：非本项目目标平台，不评估。

## 四、设计原则（Android 官方 haptics 指南 + 本项目约束）

1. **clear > rich > buzzy**：离散事件用短促 crisp tick，不用长震/嗡嗡震。
2. **动作导向常量优先**：`HapticFeedbackConstants` 语义常量保证跨设备一致 + 平台自动回退；自定义 `VibrationEffect` 是 premium 路线，一期不做（§八）。
3. **频率 × 强度**：高频交互（滚动、tab 切换、pager 翻页、卡片整体按压）不加；低频确认（刷新触发、提交结果、阈值跨越、菜单打开）值得加。
4. **跟随系统**：不绕过 `HAPTIC_FEEDBACK_ENABLED`；设置项文案写明「跟随系统触摸振动开关」。
5. **时机**：手势触觉在手势当下发（press / 阈值跨越瞬间），结果触觉在结果落地时发（成功回调里），避免异步延迟感。
6. **与 E13 动效供给独立**：haptics 不动 MotionScheme/spec/TabCrossfade/LocalReduceMotion（Q5）。reduce-motion 与触觉独立，已裁决（§九.5：减少动效 ≠ 减少触觉）。

## 五、候选点表（在哪里加）

分级：P0 = 低频高价值手势/结果类；P1 = 控件状态类；P2 = 高频按压类（克制）。

| # | 位置 | 触发时机 | 类型 | 频率 | 级 | 锚点 |
| --- | --- | --- | --- | --- | --- | --- |
| 1 | 下拉刷新阈值 | `distanceFraction` 上穿 1.0（回穿取消用 ContextClick 或不加） | GestureThresholdActivate | 低 | P0 | FeedPullToRefresh.kt L68-88，M3 无内置，自加监听 |
| 2 | 双击刷新确认 | 双击时间窗成立、刷新发起 | Confirm | 低 | P0 | ZhihuMain.kt L239-241，E14-b 状态机落地后接线 |
| 3 | 刷新球拖动起始 | 长按拖起 | LongPress | 低 | 存量 | DraggableRefreshButton.kt L122（已有） |
| 4 | 评论/正文长按 | 长按菜单 | LongPress | 低 | 存量 | CommentScreen.kt L327 / RenderMarkdown.kt L137（已有） |
| 5 | ⋯/负反馈菜单打开 | 菜单弹出瞬间 | ContextClick | 低 | P0 | ContentBlockActions.kt L427 及各卡片 ⋯ 入口 |
| 6 | 设置开关 | 拨动瞬间 | ToggleOn / ToggleOff | 低 | P1 | SettingItem.kt L334 SettingItemWithSwitch |
| 7 | 滑杆离散步 | 跨步瞬间 | SegmentFrequentTick | 中 | P1 | AppControls.kt L144 AppSlider；仅 steps>0 加，连续滑杆不加 |
| 8 | 提交成功/失败 | 结果落地回调 | Confirm / Reject | 低 | P0 | 点赞/收藏/关注成功（PRD U4.2）、失败 Reject |
| 9 | sheet 锚点跨越 | 拖拽吸附切换锚点 | SegmentTick | 低 | P1 | MyModalBottomSheet 锚点逻辑（E14-d 自建时顺手接） |
| 10 | 主按钮按压 | press 瞬间 | VirtualKey（轻 tick） | 高 | P2 | AppButtons；AppCard（AppControls.kt L222/241）与 primitives Surface.onClick **不加**（频率过高，与滚动冲突；已裁决） |
| 11 | tab 切换/滚动/翻页 | — | **不加** | 极高 | — | 官方指南明确反对高频 buzzy |
| 12 | 图片查看器 | — | **保持 Noop** | — | — | UiComponentSupport.kt L294 有意设计 |

## 六、门控架构（怎么加）

- **新偏好键** `hapticFeedbackEnabled`（默认 true）。Q5「不动既有键」约束下新增键属增量，允许。
- **设置项**：外观设置「交互」组（AppearanceSettingsScreen.kt L908），`SettingItemWithSwitch` 模式照抄 L885-894；description 写明跟随系统开关。
- **状态持有**：照 ThemeManager 模式（ThemeManager.kt L31-82）——`ThemeSnapshot` 加 `hapticEnabled: Boolean = true` 字段（带默认值，兼容现有截图 harness 的 `ThemeManager.load(ThemeSnapshot(...))` 调用）+ `mutableStateOf` + setter；设置页同时写 `settings.putBoolean` 与 `ThemeManager.setHapticEnabled`，主题根即时重组生效。
- **注入点**：Theme.kt L74 主题根，与 LocalReduceMotion 并排：先捕获平台默认 `val platform = LocalHapticFeedback.current`，再 `CompositionLocalProvider(LocalHapticFeedback provides gated, LocalReduceMotion provides reduceMotion)`；gated 在开关关闭时 no-op、开启时委托 platform。**全部消费点（含存量 3 处 LongPress）自动被门控**，业务代码无需各自读设置。
- **三端行为**：commonMain 门控三端一致生效；Android 实际震动，桌面/macOS no-op（macOS 触觉已裁决不做）。
- 图片查看器的 NoopHapticFeedback 在门控内层，保持原样。

## 七、真机验证法

- 设备：Xiaomi 2210132C（56ab4991），已授权随做随验。**当前 adb devices 列表为空（未连接）**；API level 待连接后核实（小米 13 出厂 Android 13，若已升 HyperOS 则 API 35/36，SEGMENT_*/TOGGLE_* 原生生效，否则走回退）。
- adb 路径：`C:\Users\KLsing\.android-sdk\platform-tools\adb.exe`（不在 PATH）。
- 取证：app 内做手势 → `adb shell dumpsys vibrator_manager` 查振动历史；四象限对照：系统触摸振动开/关 × app 开关开/关。
- **注意**：adb 注入 tap 不触发 app 内手势触觉（kmp-skills 注记）；真机验证需物理手指或真实手势路径，勿把「注入点击不振」误判为实现失败。

## 八、成本与替代方案

| 路线 | 内容 | 成本 | 裁决倾向 |
| --- | --- | --- | --- |
| **推荐：零依赖** | commonMain LocalHapticFeedback + 主题根门控 + 设置键 + 候选点接线 | 估 10-15 文件；无新依赖、无权限变更；桌面/macOS 自动 no-op | 采纳 |
| A：multihaptic 库 | xfqwdsj/multihaptic（MIT），跨平台统一 haptics | 新依赖 + 三端 actual 维护 + 与 CMP 内置映射重叠；收益仅桌面震动 | 否决：桌面震动需求弱，macOS 无支持计划 |
| B：Android premium | VibrationEffect.Composition PRIMITIVE_CLICK/TICK/THUD（API 31+，`areAllPrimitivesSupported` 探测） | 需 VIBRATE 权限 + 绕过系统触摸振动开关（门控全责自负）+ 设备碎片化 | 一期不做；动作导向常量已够，未来追求质感再单独立项 |

## 九、裁决记录（2026-12-04，用户定稿）

1. **采纳子集**：P0 全（#1/2/5/8）+ P1（#6/7/9）+ 存量 3 处保留 + P2 仅主按钮按压（#10）。PRD U4.1「所有主要按钮与卡片」收敛为「主按钮」，卡片整体按压不加。
2. **落地期**：并入 E14-d（弹层与反馈期，PRD U4 同批落地）。#1/#2 锚点在 b 期组件，b 期只做结构迁移，d 期统一接线。
3. **默认值**：默认开；系统触摸振动开关是第一层门，系统关 = 不振。
4. **macOS 触觉**：不做。用户没有支持 macOS 触觉的打算和计划，自接方案删除。
5. **reduce-motion 联动**：独立（减少动效 ≠ 减少触觉；调研建议，用户未否决）。

## 十、证据索引

- 本地 `ui-desktop-1.12.2.jar` javap：skiko `DefaultHapticFeedback` no-op；`HapticFeedbackType$Companion` 恰好 13 类型。
- 本地 `androidx.compose.ui:ui-android:1.12.1` ui.aar（CMP 1.12.2 实际解析工件）：`DefaultHapticFeedback.class` 含 Confirm/Reject/Segment*/Toggle*/GestureThresholdActivate getter 与 `androidx/core/view/ViewCompat` 引用。
- 本地 `ui-macosArm64Main-1.12.2.klib` 字符串扫描：仅 commonMain hapticfeedback 接口包，无 NSHaptic 引用。
- 本地 `material3-desktop-1.10.0-alpha05.jar`：15 个 pulltorefresh 类无 Haptic 引用。
- jb-main `compose/ui/ui/src/androidMain/.../HapticFeedback.android.kt`：13 类型 → HapticFeedbackConstantsCompat 映射全文。
- jb-main `compose/ui/ui/src/commonMain/.../CompositionLocals.kt`：`LocalHapticFeedback = staticCompositionLocalWithComputedDefaultOf { LocalOwner.currentValue.hapticFeedBack }`。
- androidx `HapticFeedbackConstantsCompat.java`：`getFeedbackConstantOrFallback` 三级回退（<34 / <30 / <27）。
- androidx `ViewCompat.java` L1518-1526：performHapticFeedback 走 fallback，NO_HAPTICS 短路。
- Android 官方 haptics-principles：clear/rich/buzzy 分类、动作导向常量优先、频率×强度。
- kmp-skills kmp-compose-visuals：手势触觉 press 当下发、结果触觉落地发；adb 注入 tap 不触发系统默认震动。
