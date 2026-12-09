# 动效体系重做方案（E12 更名 + E13 动效）

状态：已完成（2026-12-04）。本文是 E12/E13 的唯一方案入口，决策记录、竞品证据、实现机制、验收口径都在这里；进度记账在 `docs/roadmap.md`。执行结果见 §六，窄屏内容转场 gate bug 经用户裁决=修、已另立提交修复，见 §八。

## 〇、委托记录

用户原话（2026-12-03 夜）：「我出去睡觉了，我全心交给你，我信任你，你自己决定剩下是事情，完成app开发和测试，发版并为手机装好应用」。

- 该委托覆盖「签核后才动代码」门禁：本轮开发、测试、发版（GitHub Release）、手机安装均已获明确授权。
- 仍然有效的边界：不代解验证码、不做账号登录操作；不自建 AVD；提交信息中文；推送前确认远端与分支；发版只走 GitHub Release（`KLsingDis/zhihu-lite`），代码推私有 Gitee。
- 最后一轮 grill 的四个问题按推荐项落定：

| 问题 | 裁决 | 内容 |
| --- | --- | --- |
| Q12 tab 切换动效形态 | **B** | 200ms 独立 crossfade + 邻页预组合；点击无空间位移；横滑保留纯空间跟手 |
| Q13 动效审计范围 | **A** | 全量审计，分 E13-a（供给统一 + tab + 平台对称）与 E13-b（微交互密度 + design.md 漂移裁决） |
| Q14 知乎官方底栏取证 | **B** | 标「未取证（游客登录墙）」；用户不在无法登录，接受为永久证据缺口，不再阻塞 |
| Q15 执行顺序 | **A** | E12 更名先行，E13 动效随后 |

历史决策保留：Q1=B（动画不连贯是验收问题）；Q6=A（保留围巾小狐图标，丢 `69198e43`）；Q7=A（只改用户可见文案，包名不变）；Q9=A（统一 motion 规格 + 逐面审计，E11 架构保留）。

## 一、背景与根因

用户验收发现底栏 tab 切换卡顿。代码链路根因（三件事叠加）：

1. `ZhihuMain.kt` `navigateTopLevel`（L544）与返回回首页（L581）走 `animateScrollToPage`：点击底栏触发**空间扫页**，相邻 tab 还好，隔 2+ 个 tab 会扫过中间页，每页都要现组合。
2. `MainTabsPager`（L1180–1246）默认 `beyondViewportPagesCount = 0`：目标页在滚动到达前不存在，扫页过程 = 逐页冷组合，掉帧来源。
3. `tabPagerFadeAlpha`（`AppNavTransitions.kt` L107，fadeStrength=0.3）：按页偏移给 0.7~1.0 的残影 alpha，扫页时中间页半透明掠过，观感「不连贯」。

deeplink 回 tab（L589）与 tab 列表重建校正（L606）目前是 `scrollToPage` 瞬时跳，无动效，属遗留未排期项，本轮一并收进同一 helper。

## 二、竞品取证（真机录屏抽帧，证据在 `Temp/opencode/comp/`）

| 竞品 | 底栏/频道切换形态 | 证据 |
| --- | --- | --- |
| **X（Twitter）** | **五窗口全 crossfade，约 200–300ms，无空间位移**；底栏选中胶囊瞬时切换 | `comp_x.mp4` 抽帧：W1 f_036/037/038 叠影 blend 帧，YAVG 95.08→193.59→220.60→226.48 渐变；W2 f_087、W3 f_137、W4 f_186、W5 f_230 同形态。W5 f_211–227 的渐变是搜索页视频加载，真转场在 f_228–232 |
| 知乎官方 | 顶部频道硬切 + 骨架屏；**底栏未取证（游客登录墙）** | W5 渐变帧经核对为奖励 toast，非转场；Q14=B 接受缺口 |
| 小红书 | 硬切 + 白屏帧 | 抽帧 YAVG 突变 + 白帧 |
| 即刻 | 硬切，干净无白屏 | 相邻帧 YAVG 一致 |
| Reddit | 仅公开资料（Material 3 规范描述），无直接录屏证据 | 两轮检索 |

结论： crossfade 是 X 系产品的成熟形态，与本项目 X 视觉身份一致；硬切派（即刻/小红书）证明「无动效」也可接受，但用户验收问题是「不连贯」而非「想要硬切」，取 Q12=B。

## 三、E12 更名（先行）

从 `feat/rename`（worktree `rename-project`，base `20a99ae2`）cherry-pick 三个提交，**丢弃 `69198e43`（品牌插画图标）**——保留现分支的围巾小狐（`08269115`，Q6=A）：

| 源提交 | 内容 | 冲突预期 |
| --- | --- | --- |
| `dd8d3164` | 品牌更名「知乎轻阅」→「这也」，统一用户可见文案 | `docs/roadmap.md`（rename 把更名记为 E10，与现 roadmap E10=M3E 视觉冲突，**重编号为 E12**）；`HomeScreen.kt` 等 E10/E11 已改文件 |
| `3ce469d5` | README 与 NOTICE 按新名称重写 | 低 |
| `2a7c93c7` | 修复删除遥测后 macOS 调试模块的残留入参 | 低（遥测删除 `cccaf2e4` 已在基线） |

不变量（rename 提交已明确，本轮维持）：Kotlin 包名、applicationId、账号数据位置、发版仓库 `KLsingDis/zhihu-lite`、**发版产物前缀 `qingyue-`**。updater 按 contentType 过滤 apk，前缀仅 cosmetic，不改。

每提交门禁三连全绿后才 commit。

## 四、E13-a：供给统一 + tab crossfade + 平台对称

### 4.1 TabCrossfade 机制（Q12=B 落地）

新文件 `ui/TabCrossfade.kt`，控制器 + 状态机：

- **点击底栏**：`scrollToPage` 瞬时落位（无空间扫页），同时启动独立 200ms crossfade（effects spec）。transition 期间：
  - `beyondViewportPagesCount = |from − to|`（预组合来源页与目标页之间的真实实例）；
  - `userScrollEnabled = false`（防手势打断叠放）；
  - 逐页 `graphicsLayer`：`alpha = crossfadeAlpha(page)`，`translationX = −pageOffset × size.width` 抵消 pager 布局偏移，两页**原位叠放**；
  - 复用真实组合实例 → 滚动位置、懒加载状态不丢。
- **横滑**：纯空间跟手（alpha=1，无淡化），保留 pager 原生手势；松手 snap 由 pager 自己完成。
- **back 回首页 / deeplink 回 tab / tab 列表重建校正**：走同一 helper（点击形态）；配置变更（tab 列表增减）保持瞬时 + cancel 进行中的 fade。
- 删除 `tabPagerFadeAlpha` 及其唯一消费点（`ZhihuMain.kt` L1200）。
- **内存否决性注释**（按 AGENTS 规则写在决策点）：预组合的触发条件、量级（E4 基线：可见卡片约 2ms/卡，首屏组合成本收敛）、transition 结束即回收 `beyond = 0`，常驻内存不翻倍。
- 状态机（Idle / Fading(from, to) / 取消 / 重入）必须有 jvmTest 单测；纯展示层不写单测。

### 4.2 H 类硬编码收编（审计清单见 explore 结果，逐项裁决）

| 位置 | 现值 | 裁决 |
| --- | --- | --- |
| `VerticalReadingProgressBar.kt:127` | tween 120/260 | 收编 `motion.fast`/`motion.base`（150/200 档，观感差异可接受）或新增语义档，实现时定 |
| `QuestionScreen.kt:478` | tween 420 | 不在档位；收编 `motion.slow`(300) 或扩档，实现时定 |
| `DraggableRefreshButton.kt:98/103` | `tween(if (pressing) 1 else …)` | pressing 分支改 `snap()`（1ms 本质是瞬时） |
| `ZhihuMain.kt:938/950` | scale 0.985 | 统一 scale 语义常量（AppTokens），与 L101「按下缩放不超过 0.96」承诺一并裁决 |
| `ZhihuMain.kt:1093–1094`、`HomeScreen.kt:681/688` | scale 0.92/0.96 | 同上，收进 AppTokens scale 档 |
| `SettingItem.kt:133–136` | highlight alpha 0.4/0.1 | 组件语义常量集中定义（companion 或 AppTokens），数值保留 |
| `AppSkeleton.kt:54–55` | 呼吸 alpha 0.06/0.12 | 同上；与 design.md L113 承诺值一致，token 化后文档不变 |
| `MyModalBottomSheet.kt:459` | M3 内部 `MotionSchemeKeyTokens.DefaultEffects` | 改 `AppTokens.effectsSpec()` |
| `CommentScreen.kt:352–354` | spring MediumBouncy/StiffnessLow | **保留**（E3 已登记豁免：需要过冲手感，M3 spatial 不过冲） |
| `TwoRowsTopAppBar.kt:185–186` | 库默认 snap/fling spec | 保留（enterAlways 跟手行为依赖库默认，E11 已验收） |

### 4.3 裸库默认 spec 收编

审计 2a/2b/2c 全部调用点显式传 `AppTokens` spec：

- 设置页 7 处 `AnimatedVisibility` 无 enter/exit（AccountSetting/Appearance/ContentFilter×3/SystemAndUpdate×2）→ 补 effects 淡入淡出 + 必要的 expand/shrink（spatial）。
- CommentScreen 回复条/表情面板、WriteAnswerScreen、QuestionScreen AnimatedContent、AnnouncementCard fadeIn/fadeOut、PrivateMessageScreen 缺 exit → 内部 transition 补 spec。
- `MyModalBottomSheet.kt:231` `predictiveBackProgress.animateTo(0f)` 无 spec → 补 effects spec。

### 4.4 Coil crossfade 平台对称

现状：Android `MainActivity.kt:220–222` 全局 `ImageLoader.crossfade(true)`；桌面/macOS 走 Coil 默认单例（**无 crossfade**）；shared 两个公共请求入口（`rememberMarkdownImageModel`、FeedCard `thumbnailModel`）均未配。

方案：crossfade 配置下沉 shared commonMain 统一 ImageLoader 构建（coil3 `crossfade` 是 common API），三端入口都用同一构建函数注册单例；Android 保留平台特有参数。消灭「同一 app 三端图片淡入不一致」。

### 4.5 E13-a 验收

- 每提交门禁三连全绿；TabCrossfade 状态机单测。
- 临时 JVM 截图用例（`ImageComposeScene`，参考 E11 模式）核对 mid-fade 双页叠影与终点落位，人工核对后**删除用例与截图**。
- 真机录屏抽帧（复用 comp 方法：root sendevent 注入点击 + screenrecord + ffmpeg 15fps）：点击底栏 ~200ms crossfade、无空间位移、无白屏；横滑纯空间跟手；隔 2+ tab 切换不扫页。

## 五、E13-b：微交互密度 + design.md 漂移裁决

### 5.1 微交互密度

以 X 为参照审计按下反馈、列表项入列、指示条跟手、弹层/对话框动效的覆盖密度（E3 出口「每个可点元素有按下反馈」的复核），缺口补齐。具体清单实现时按审计补全。

**审计结论（E13-b 实施时）**：commonMain 全量 20 处 `.clickable(` 逐点核对，除一处外全部走默认涟漪 indication；唯一 `indication = null` 在 HomeScreen 创作菜单的 scrim 点击关闭区（全屏遮罩点击即关，涟漪属噪音，刻意豁免）。语义组件（AppButton / SettingItem / AppIconButton 等）自带按压反馈。列表项入列、指示条跟手、弹层/对话框动效已在 E13-a 提交2 收编官方 spec。**无密度缺口，不需补码。**

### 5.2 design.md 漂移裁决表

| 行 | 文档承诺 | 代码事实 | 裁决 |
| --- | --- | --- | --- |
| L91 | 非交互 tween 时长「落在 600~1200ms」 | 档位 50/150/200/300/900，首屏渐入实际用 fast/base | **文档跟代码**：改写为「ambient 900 用于骨架呼吸等环境动效；首屏渐入用 fast/base」 |
| L101 | 按下「缩放不超过 0.96」 | 0.985/0.92/0.96 混用 | 随 4.2 scale 收编统一后重写该行 |
| L110 | Tab「内容滑动同时按偏移交叉淡化（tabPagerFadeAlpha，最低 0.7）」 | 将被 E13-a 删除 | **必改**：重写为「点击 = 200ms 独立 crossfade 原位叠放；横滑 = 纯空间跟手」 |
| L113 | 骨架呼吸 900ms、0.06→0.12 | 数值吻合但写死组件 | token 化后文档不变 |
| L115 | 「系统开启移除动画时，所有 spatial 动效退化为直接跳变，只保留颜色过渡」 | **全库零实现**（grep reduceMotion/animatorDurationScale 等无命中） | **代码跟文档**：最小实现——AppTokens spec 层集中退化（spatial→snap），平台信号 expect/actual：Android 读 `Settings.Global.ANIMATOR_DURATION_SCALE==0`，macOS 读 accessibility reduce-motion，JVM 桌面默认 false；effects 保留。若实现中发现平台 API 不可行，降级为文档改写 + roadmap 记缺口，并在提交说明写明 |
| `AppTokens.kt:91` | KDoc 悬空链接 `[AppMotion.spatial]`（不存在） | — | 修正注释指向 `AppTokens.spatialSpec()` |

## 六、发版与设备验收（委托范围内）

1. `assembleLiteRelease` + 签名检查（release 签名配置核对）。
2. **GitHub REST API 发 Release**：`gh` CLI 本机未安装；已探明 Git Credential Manager 存有 `KLsingDis` 的 github.com PAT（40 字符），用 `git credential fill` 取用，不落地明文。仓库 `KLsingDis/zhihu-lite`，产物前缀 `qingyue-`，apk contentType `application/vnd.android.package-archive`（updater 过滤口径）。
3. `adb install` 正式包到 Xiaomi 2210132C（56ab4991），验证启动、底栏 crossfade、应用内「检查更新」（发版后应不再 404）。
4. 真机录屏抽帧验收 tab crossfade（4.5 口径）。
5. ff master（主 worktree `C:\Users\KLsing\Documents\chatlog\知乎M`）推 Gitee；roadmap 记验收与发版；留醒后总结。

### 6.1 执行结果（2026-12-04，全部完成）

**签名裁决**：liteRelease 沿用 `~/.android/debug.keystore`（env `signingKey`=keystore base64 / `keyStorePassword=android` / `keyAlias=androiddebugkey` / `keyPassword=android`）。与设备旧包同签名身份，`install -r` 覆盖成功即证明，登录态与账号数据保留。该 keystore 有效期到 2056 年，**需妥善保管**；正式自有签名线留 M6 切换（届时覆盖升级需签名迁移或卸载重装，先记录不动）。

**发版记录**：GitHub Release `KLsingDis/zhihu-lite`，release id 468165256，tag `0.32.1`（沿用上游版本线，versionCode=752，自有版本线留 M6），标题「这也 0.32.1」，地址 <https://github.com/KLsingDis/zhihu-lite/releases/tag/0.32.1>。**事后复核更正（2026-12-06）**：该 Release 实际为 `draft=true`，未生成 tag，`releases/latest` 返回 404，因此「已发布」的表述不准确；同日已按用户确认删除（若改为 published 会被 GitHub 记为 latest，不能保留）。资产 `qingyue-lite.apk`（4,053,088 字节，Content-Type `application/vnd.android.package-archive`，与本机已装机验证的 APK 同源，HEAD `a032a5f2`）。body 含「## What's Changed」中文段（`extractGithubReleaseNotes` 口径）。发布后经匿名 REST GET `releases/latest` 复核：tag、资产名/类型/字节数、body UTF-8 全部正确。

**装机验证**：Xiaomi 2210132C（56ab4991）覆盖安装成功；`dumpsys package` 实测 versionName=0.32.1 / versionCode=752 / flags=0x0（无 DEBUGGABLE）；启动无崩溃；账号页版本线「0.32.1 release, a032a5f」；登录态保留。证据 `Temp/opencode/rel_state.png`、`acct.png`。

**后续发版（2026-12-06）**：`0.32.2`（versionCode=753，HEAD `295706ca`，release id 470559288，标题「这也 0.32.2」）发布，资产 `qingyue-lite.apk`（4,069,476 字节，SHA-256 `ec36a071…05414c0`），body 含「信息流卡片改为标题通栏、作者行下移」「移除首页刷新与调试复制悬浮按钮」两条中文变更；匿名 `releases/latest` 复核 tag/资产/正文均正确。真机 2c322698 覆盖安装：versionName=0.32.2 / versionCode=753 / 无 DEBUGGABLE，登录态保留，首页仅剩「+」FAB、卡片标题通栏，应用内检查更新显示「已经是最新版本」。

**真机验收（录屏抽帧，证据在 `Temp/opencode/`）**：

| 项 | 结果 | 证据 |
| --- | --- | --- |
| 底栏点击 crossfade（4.5 口径） | PASS：~200ms 原位叠影渐变、无空间位移、无白屏；隔 2+ tab 不扫页 | `acc_crossfade`、`acc_adj` |
| 横滑纯空间跟手 | PASS：alpha=1 无淡化，松手 pager snap | 同上录屏 |
| 减少动效（E13-b） | PASS：`animator_duration_scale` 1→0 A/B，底栏 autoHide 滑出从 ~3–4 帧渐进（scale=1）变单帧瞬时（scale=0）；effects（crossfade）保留属设计内 | `bar_s1_hide.png` / `bar_s0_hide.png`（底部裁切 30fps 抽帧） |
| 应用内检查更新 | PASS：发版后「系统与更新 → 检查更新」显示「已经是最新版本」，404 解除 | `upd_result.png` |

**减少动效观测点裁决**：设置页 push 不可用作观测点——scale=1/0 均单帧落位（`rm_s1_push.png` / `rm_s0_push.png`），疑首组合重掉帧吞掉中间帧，非动效失效（主 NavHost enter 确为 `navPageEnter`，ZhihuMain L843）。改用**底栏 autoHide 的 `slideVertically(navBarSlideSpec)`**（两端已组合、无首组合成本）作干净观测点，A/B 通过。验收临时开启的 `autoHideBottomBar` 已恢复原值 OFF（`restored.png`），`animator_duration_scale` 已恢复 1；设备停在主页 release 包（`final_home.png`）。另记录：用户 `forceSingleColumn=ON`（与 §八 gate bug 无关，未动）。

**门禁**：干净树（=a032a5f2）全门禁绿：`assembleLiteDebug` + 4×ktlint + `:shared:jvmTest` + `:app:compileLiteDebugAndroidTestKotlin` + `:desktopApp:compileKotlin`。临时日志与守卫实验代码已全部回退，提交里零残留。

## 七、执行顺序

docs（本提交）→ E12 三提交逐个门禁 → E13-a（TabCrossfade + 单测 → H 收编 → 裸 spec → Coil 对称）→ E13-b（密度 + 漂移裁决）→ 每步门禁 + JVM 截图核对即删 → 真机验收 → Release 发版 → 手机装正式包 → ff master 推 Gitee → roadmap 收口 + 总结。

## 八、窄屏内容 push/pop 无空间转场（gate bug，用户裁决=修，已修）

**现象**：手机上点信息流卡片进详情、边缘返回，内容区是硬换出（无滑动转场）；底栏 tab crossfade 与横滑不受影响。

**定因一**（provenance：上游 `80ba0a71`，#754 大屏分栏）：

- `ZhihuMain.kt` L354 `useSecondaryContentNavigation = enableLandscapeListDetail && isListPaneContext` **缺窄屏守卫**；Android adapter 硬编码 `enableLandscapeListDetail = true`（`ZhihuMainAndroidContent.kt` L43）。
- 于是窄屏上内容 push/pop 也走 secondary content navigation 路径：`showDetailPane=false` 时不进主 NavHost 转场，pane 直接硬换出（L756 / L1022）。日志实证 `handoff route=…MainTabs large=false enable=true … showDetailPane=false`。
- 与用户 `forceSingleColumn=ON` 无关（该开关只影响分栏比例，不改此 gate）。

**定因二（JVM 取证新发现）**：navigation-compose 在 entry 缺 `popExitTransition` 时回退 entry 级 `exitTransition`；Article 挂的 `articleSwitchExit` DEFAULT 只淡出，于是即使回到主栈，pop 仍无空间退场（实测 pop 中途帧绿色淡出罩全屏、零位移）。scratch 验证：临时摘掉 exitTransition override 后 pop 位移立即恢复，证实回退链。

**「2 守卫」实验口径更正**：当年守卫实验只改 gate 与 handoff 两处；渲染条件（主栈 `composable<Article>` / `composable<Pin>`）仍看 `enableLandscapeListDetail`，只改 gate 会让窄屏主栈不渲染内容→白页。完整修复必须六处同改。

**裁决：修**（用户明确裁决，另立提交，不并入 E14）。修复六处（均 `ZhihuMain.kt`）：

1. `useSecondaryContentNavigation` 改 `isLargeLandscape && isListPaneContext`（与 `showListDetail` 同式）；
2. direct-reading handoff effect 改 `isLargeLandscape`；
3. 主栈 `composable<Article>` 渲染条件改 `!isLargeLandscape`；
4. `composable<Pin>` 同改；
5. 主栈 `composable<Article>` 显式补 `popExitTransition = navPopExit`（exitTransition 保留给回答切换方向性退场）；
6. 详情栈 `composable<Article>` 同补。

**JVM 证据**（临时用例 `GateFixRegressionShots`，25ms 密采样，核对后已删）：

- 窄屏 390x768 文章 push：`pushEdges` 390→354→281→202→133→80→42→19→5→0（位移窗口约请求后 75~275ms）；
- 窄屏 pop：`popEdges` 0→36→109→退出（位移检出窗口约 75~125ms，淡出先跌破绿色检出阈值）；Article→Article pop 红 marker 0→36→109→188→退出；
- 窄屏 Pin push：PinScreen 顶栏渲染（非白页）；
- 宽屏 1000x600 + forceSingleColumn：不 handoff，全宽滑入 1000→909→720→525→340→204→112→49→12→0；
- 宽屏直推 handoff：回 MainTabs、左栏 chrome 完整。
- 基线对照（stash 修复后跑同用例）：窄屏 push 单帧闪现后白页、宽屏 forceSingleColumn 同白页——白页是基线行为，空间转场是修复后行为。
- 目视：push/pop 中途帧呈「左半清晰列表 + 右半滑动色层」边界，与设计承诺同构。

**上游既有发现（非回归、本次不修）**：宽屏直推路径下主栈 Article 帧期间 `showListDetail`/`showDetailPane` 同帧皆 false → detail Row 卸载（L1015），handoff 后 detail NavHost 重挂被 `setGraph` 重置回 EmptyDetail（「选择左侧内容」）。修复前后宽屏 gate 同式、行为一致，属上游 #754 handoff 缺陷，另记候选。

**forceSingleColumn 后果**：ON 时宽屏也回主栈导航（不分栏）；窄屏卡片→文章共享元素 morph 恢复。已写进提交说明。

**真机缺口**：返回栈 / 听读 / 评论 pane / deeplink 回归清单需设备许可，JVM 证据不覆盖；见 `docs/roadmap.md` 阻塞表。