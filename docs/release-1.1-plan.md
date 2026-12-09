# 1.1.0 交付计划（E14 合并 + E7/E8 收口）

> 状态：已过对抗性审阅（v2，2026-12-09），按本文执行
> 分支基线：`feat/brand-simplify`（`94479f45`）← 合入 `master`（`9b875514`）
> merge-base：`6c8cebc7`（2026-12-04 02:25）
> v2 修订：合并改为单批原子提交（原「三批次」会让 4 个文件返工两遍）；止损线改为 `merge --abort`/reset；M3 白名单只允许加 1 条并写明理由；补 androidTest 门禁；更正 M3 违规文件数 9、图标核验口径、版本号消费点。

## 一、目标与范围

一句话：**把 12-04 之后 master 上的全部产品改动搬进 E14 的新骨架，出一个能覆盖安装的 1.1.0。**

必须达成（缺一不可）：

1. `feat/brand-simplify` 合入 master 全部 32 个提交，折线不丢代码。
2. 合并后 `node tools/check_m3_imports.mjs` 绿，且白名单只新增 1 条（`AnswerVerticalOverscroll.kt`，理由见 3.3）。
3. 门禁五连全绿（含 androidTest 编译）。
4. 图标为 12-04 定稿原画（`98dcf8fd` 那版），出包后拆 APK 复核 `mipmap-anydpi-v26` 与 `drawable-nodpi`。
5. 版本号 `1.1.0` / `versionCode 10100`，可覆盖安装 1.0.0（754）。
6. E7 签核状态、E8 回收清单在本文落地：能做的做，做不了的显式标阻塞。

不在本次范围：

- 线上 Releases 空窗回填（用户已明确「无所谓」，不重传 1.0.0）。
- 应用内「检查更新」正向命中（需要线上有更高的 Release，本次无发布，**标阻塞，不当出口条件**）。
- M7 P1/P2；F5 50 条标注样本；真实 502 构造。
- 换签名线（继续 `~/.android/debug.keystore`）。

## 二、版本号（已定：1.1.0）

| 项 | 取值 |
| --- | --- |
| versionName | `1.1.0`（用户裁决） |
| versionCode | `10100` = `MAJOR×10000 + MINOR×100 + PATCH` |
| 硬约束 | `10100 > 754`、`1.1.0 > 1.0.0` |

实现（**单点派生，禁止三处各写一份公式**）：

1. 根 `build.gradle.kts` 里放一个解析函数：读 `app.versionName`，拆三段，算 versionCode；格式不合法直接 `error()` 让构建失败，不回退默认值。
2. 消费点（已核实，共 4 处，不是 3 处）：
   - `app/build.gradle.kts`：现在读 `app.versionCode` + `app.versionName` → 改成读派生值。
   - `macosApp/build.gradle.kts`：读两者 → 派生。
   - `macosUiDebug/build.gradle.kts`：读两者 → 派生。
   - `desktopApp/build.gradle.kts`：**只读 versionName**，不需要改。
   - `misc/build-dmg.sh`：读 `app.versionName`，且支持 `-Papp.versionName` 覆盖 → 只核对，不改。
3. `gradle.properties` 删 `app.versionCode` 行，只留 `app.versionName=1.1.0`。
4. `.github/workflows/bump-version.yml`：删除。理由：上游残留，逻辑是 `CURRENT_CODE+1` 后 `git push origin master`，与派生公式冲突、且会推错远端（我们代码在 Gitee）。**这是 CI 变更，已由本次「按推荐执行」授权**，在提交说明里写明。
5. `CHANGELOG.md` 增 1.1.0 段。措辞纪律：**不写「1.0.0 是短命版本」**，改写成「本项目版本线按里程碑推进，不承诺 semver 兼容承诺；1.0.0 与 1.1.0 的 UI 骨架不同，升级后外观变化较大」。

## 三、合并执行（单批、原子）

### 3.0 为什么是单批

合并期间索引里有 unmerged 条目，`git commit` 会拒绝——**没法「解完一批提交一批」**。硬拆批次只会让 `LoginScreen` / `ArticleScreen` / `OnlineHistoryScreen` 先丢 E14 结构、再做 M3 迁移重写一遍。所以：一次解完，一笔合并提交。

执行前必备：

```bash
git status                       # 必须干净
git stash list                   # 记下 stash@{0}（它挂在 master 上，不在本分支）
git log -1 --format=%h           # 记下 94479f45，作为 reset 锚点
```

若工作区不干净，先提交或 stash，禁止带脏工作区合并。

### 3.1 冲突面（已核实）

24 文件 / 54 处：代码与测试 19 文件 49 处、文档 4 文件 5 处、`.gitignore` 1 处。

另有一批**双方都改但 git 自动合并成功**的文件，风险最高（无冲突标记 ≠ 语义正确）：

`ZhihuMain.kt`（含 5 个新路由）、`CommentScreen.kt`、`PinScreen.kt`、`QuestionScreen.kt`、`ContentFilterSettingsScreen.kt`、`SystemAndUpdateSettingsScreen.kt`、`ArticleViewModel`、`PaginationViewModel`、`ZhihuMainNavigationInstrumentedTest.kt` 等约 14 个。

处理纪律：这些文件**逐个 `git diff 6c8cebc7..master -- <file>` 与 `git diff 6c8cebc7..94479f45 -- <file>` 对照读**，确认 master 的新行为在 E14 结构里仍成立（尤其 5 个新路由是否进入 E14 导航表、是否复用 `AppNavTransitions`）。

### 3.2 解冲突的判定顺序

1. **文档 4 文件 5 处**（`roadmap` / `design` / `ui-redesign-x` / `ai-ui-design-guide`）：两端都保留——master 的功能事实并入，E14 的设计语言不退回。
2. **`.gitignore`**：取并集。
3. **图标：只核对，不动手。** 合并结果应自动为 C 版（见 3.4）。
4. **代码 19 文件 49 处**：一律「E14 结构 + master 行为」。E14 结构指语义组件、`AppTokens`、`AppNavTransitions`；master 行为指登录门控、冷启动缓存优先、卡片标题通栏、首帧优化、F5/F6。
5. **解冲突时同步完成 M3 合规**，不留到后面返工。

### 3.3 三处必须在解冲突时当场决定的地方

| 位置 | 矛盾 | 决定 |
| --- | --- | --- |
| `AppTokens.kt` + `FeedCard.kt` | master 的「标题通栏、作者行下移」与 E14 卡片几何互斥 | **以 master 布局为准**，用 E14 token 重新表达（不恢复硬编码圆角/色值）。理由：用户要的是 master 的信息密度改进，E14 只提供实现方式 |
| `SettingsSearchScreen.kt` | master 新增 `showRefreshFab` 搜索项，E14 已删该能力（`295706ca` 移除首页刷新按钮） | **取 E14**：搜到该项等于导向已删能力，属 master 侧的旧索引残留。删除该项并在提交说明记一笔 |
| `LoginScreen.kt` | 两边各写了一遍登录改造（E14 有 Phone/Qr/Web 三模式 + notice，master 有 LoginGate/游客态） | **E14 视觉与模式结构 + master 的登录态/游客态/写操作拦截逻辑**；`LoginGate.kt` 改为 E14 弹层实现 |

### 3.4 图标

合并结果（干跑已核）：`mipmap-anydpi-v26/ic_launcher.xml` = `e3b23eda`、`drawable-nodpi/ic_launcher_foreground.png` = `f574fa72`、旧三份矢量（app foreground/monochrome、composeResources foreground）自动删除。

注意：`app/src/main/ic_launcher-master.png` 与 `ic_launcher-playstore.png` **不在 `res` 下、不参与打包**，核它们等于没核。真正要核的是 APK 里的 `res/mipmap-anydpi-v26/ic_launcher.xml` + `res/drawable-nodpi/ic_launcher_foreground.png`，且**没有** `ic_launcher_monochrome.xml`。

### 3.5 M3 迁移（9 个违规文件，不是 10）

| 文件 | 行数 | 处理 |
| --- | --- | --- |
| `RecommendationPreferencesScreen.kt` | ~600 | 改写成 `SettingItemGroup` + `AppSwitch` + `AppAlertDialog` |
| `AnswerVerticalOverscroll.kt` | ~476 | **加入白名单**（见下） |
| `AigcSettingsScreen.kt` | ~296 | 设置项 → `SettingItem*` |
| `PrivacyPolicyScreen.kt` | ~246 | `AppScaffold` + `Text` 基元 |
| `LoginGate.kt` | ~207 | E14 弹层（`AppAlertDialog` / sheet） |
| `AigcBadge.kt` | 91 | E14 `Surface` + `Text` 基元 |
| `LoginScreen.kt` | — | 取 E14 版本（本来无 M3 import），移植 master 逻辑 |
| `ArticleScreen.kt` | — | 同上 |
| `OnlineHistoryScreen.kt` | — | 同上 |

`NotificationScreen.kt` **不违规**（审阅已核实），不需要为 M3 重写。

**白名单只允许 +1 条**：`AnswerVerticalOverscroll.kt`。理由：它是不可见的滚动力学（与 `sheet` 锚点、下拉力学同类），符合 `docs/design.md` 对白名单「承担不可见力学的组件边界」的定义；改写成自绘会改变手感，属无收益风险。写入 `tools/m3_import_whitelist.txt` 时附一行注释说明用途。

若执行中发现还有别的文件想进白名单：**停，记入「偏离记录」，不改白名单**。

## 四、E7 回收结论

| 项 | 状态 | 裁决 |
| --- | --- | --- |
| E7-1 装配链、默认 X 直出、动态取色降级 | 代码完成 | 核销 |
| E7-2 硬编码收口、`AppTokens.semantic`（`AppTokens.kt:192`） | 代码完成 | 核销 |
| E7-3 三份文档同步 | 完成 | 核销 |
| 六页亮暗截图签核 | 未闭环 | **E14 重写过整页视觉，旧签核作废**。1.1 构建上重出 12 张；无设备则按 AGENTS.md 记为 roadmap 阻塞项，**不作为 1.1 出口条件** |

## 五、E8 回收结论（八条，代码实测）

| # | 登记项 | 证据 | 裁决 |
| --- | --- | --- | --- |
| 1 | `CommentScreen` 接 `AppScaffold` + 四态契约 | 该文件无 `AppScaffold`（全库命中 36 个文件，不含它） | 未吸收 → 1.1 做 |
| 2 | `FollowScreen` / `HotListScreen` 接 `AppScaffold` | 同样不在命中列表 | 未吸收 → 1.1 做 |
| 3 | 共享 `AppNavTransitions` | `ui/AppNavTransitions.kt` 存在，`ZhihuMain` 两处 NavHost 全接入 | 已吸收 → 核销 |
| 4 | 裸圆角 / 裸字号收口 | `AppRadius` token 已有；合并后实测 32 处 `RoundedCornerShape(数字)`（排除 `app/`）、40 处 `fontSize = 数字.sp` | 部分吸收 → 1.1 收圆角 / 字号进 1.2（用户裁决 A） |
| 5 | 文档 6 处矛盾 | E14 重写三份文档，合并 master 后再生矛盾 | 合并后一次性回归核对 |
| 6 | 「减少动效」跟随 `ANIMATOR_DURATION_SCALE` | `ReduceMotion.android.kt` 读该开关 + `ContentObserver`，`LocalReduceMotion` 注入，token 退化 `snap()` | 已吸收 → 核销 |
| 7 | 删按压缩放，统一 state-layer | `AppButtons` / `AppControls` 无 `pressScale` / 缩放 `graphicsLayer`，走 `InkIndication` | 已吸收 → 核销（形状 morph 降为 1.2 观察项） |
| 8 | duo3 胶囊例外 | E9 已删 duo3 | 作废 |

净剩 4 项（1、2、4、5），全部进 1.1。

### 5.1 E8-4 收口口径（用户裁决 A，2026-12-09）

- **圆角**：1.1 做，零视觉替换。阶梯值映射 `4→radius.xs`、`8→radius.sm`、`12→radius.md`、`16→radius.lg`、`28→radius.xlInc`，共 28 处（13 个文件）。保留 4 处非阶梯值：`AppNavigationBar.kt` 1dp、`ShareDialogComponent.kt` 2dp、`NotificationTimelineScreen.kt` 14dp、`PinScreen.kt` 18dp。
- **字号**：进 1.2。E14 字阶（hero 22 / body 15 / meta 13 / eyebrow 12 / 页标题 26）非 M3 档位，直接换会改动已签核视觉，且无设备验证。1.2 先出语义字阶表 + 截图签核，再替换 40 处裸 `fontSize`。
- 裁决动机：1.1 的目标是「合并 + 出可覆盖安装的包」，圆角是纯 token 替换、零视觉风险；字号需要视觉决策，不应塞进发版前夜。

## 六、验收

### 6.1 门禁五连（缺一不算过）

```bash
./gradlew assembleLiteDebug
./gradlew :app:assembleLiteDebugAndroidTest        # 新增：合并后 instrument 必须编得过
./gradlew :shared:ktlintCommonMainSourceSetCheck :shared:ktlintAndroidMainSourceSetCheck \
          :shared:ktlintJvmMainSourceSetCheck :shared:ktlintJvmTestSourceSetCheck
./gradlew :shared:jvmTest
node tools/check_m3_imports.mjs
```

### 6.2 androidTest 的现实处理

master 改了 4 个 instrument 测试（`HomeNotificationPixel`、`ZhihuMainNavigation`、`ReadingPlayerUi`、`ZhihuMockApi`），`ReadingPlayerUi` 有 2 处冲突。

- 本机无设备 → **只编译不执行**（`assembleLiteDebugAndroidTest`）。
- 合并后卡片几何变了（标题通栏），像素类断言必然要跟着改；改不动就**删除该断言并记原因**，不允许留着必红的测试。
- 执行结果记入 roadmap 阻塞项，不假装跑过。

### 6.3 图标复核（拆包，在 Git Bash 里跑）

```bash
unzip -l app/build/outputs/apk/lite/debug/app-lite-debug.apk | grep ic_launcher
```

必须满足：有 `res/drawable-nodpi/ic_launcher_foreground.png` 与 `res/mipmap-anydpi-v26/ic_launcher.xml`；**没有** `ic_launcher_monochrome.xml`、**没有** `res/drawable/ic_launcher_foreground.xml`。

### 6.4 版本号复核

```bash
grep '^app.version' gradle.properties     # 只有 versionName=1.1.0
```

APK 内的 versionCode 用 Gradle 侧输出或 `aapt2 dump badging <sdk绝对路径>` 复核；拿不到 aapt 就核 `app/build/outputs/apk/lite/debug/output-metadata.json` 里的 `versionCode`。

### 6.5 真机走查（需用户许可，无设备即阻塞）

覆盖安装 1.0.0 → 1.1.0 不报降级；launcher 掩膜/安全区；E7 12 张；卡片标题通栏；冷启动先内容后刷新；上滑切回答；触觉四象限；sheet 拖拽终点。

「检查更新」正向命中本次**无法验证**（线上无更高 Release），写进 roadmap 阻塞项。

## 七、止损线

| 场景 | 动作 |
| --- | --- |
| 单个冲突文件解 3 轮仍编译不过 | 停，记入偏离记录，转下一个文件；全部过完再单独攻，仍不过则整笔 `git merge --abort` |
| 门禁连续 3 轮红且定位不到 | `git reset --hard 94479f45`（合并前记录锚点），保留 stash，重来 |
| 想往白名单加第 2 个文件 | 禁止；记偏离记录，接受门禁红并上报 |
| 合并后单文件 > 800 行 | 按 AGENTS.md 拆，不往里堆 |

**注意**：合并是一笔原子提交，不存在「回滚某一批」。所以合并前先确认 `94479f45` 可回到、工作区干净、无未推送的本地改动风险。

## 八、收尾

1. `stash@{0}`（挂在 master 上的 12-06 快照，4 文件 +212/−113）：与合并后代码逐处比对，确认被覆盖后丢弃，结论写进提交说明。**这是删除操作，执行前向用户报一次**。
2. `adbe814b`（429 中断文档）cherry-pick 进主线；其三个未完成审计（错误处理/更新通道、AIGC/推荐偏好、屏蔽与类型过滤）转为 1.2 的验收项跟踪。
3. 本地 `handoff/2026-12-05-login-redesign` 拉到 `adbe814b`。
4. 文档同步：`roadmap.md`（E7/E8/E14 状态 + 阻塞项）、`CHANGELOG.md`、`docs/qa/test-plan.md` 1.1 小节。
5. 提交信息中文，一个合并提交 + 若干独立提交（版本号、E8 收口、文档）；推送前确认远端与分支（`origin` = Gitee，目标 `feat/brand-simplify`）。

## 九、偏离记录

- **版本号与 E8 收口未拆成独立提交**：原计划写「一个合并提交 + 若干独立提交」，但 merge 未 `git commit` 前索引处于未合并态，无法分批提交。改为全部落入单笔原子合并提交，牺牲可读性换可回滚性（`git reset --hard 4e1d529d`）。
- **E8-4 只做圆角，字号进 1.2**：合并后实测裸圆角 32 处（非计划的 33）、裸字号 40 处（非计划的 47）。E14 已重定非 M3 字阶，换 typography 会改动已签核视觉且无设备验证，用户裁决 A：圆角零视觉替换现在做，字号 1.2 先出语义字阶表。
- **`SettingsSearchScreen` 刷新 FAB 搜索项**：取 E14（能力已随 E14-b 删除），master 的旧索引残留不保留。

## 十、执行日志

- 2026-12-09：`git merge master`，24 文件 / 54 处冲突全部手工解完，`git grep '^<<<<<<< '` 对 app/shared/docs 零命中。
- 2026-12-09：M3 合规迁移 5 个文件 + 白名单 `AnswerVerticalOverscroll.kt`（32→33）；`node tools/check_m3_imports.mjs` 报 33 files / 0 stale。
- 2026-12-09：版本号改造完成，`output-metadata.json` 实测 `versionCode 10100` / `versionName 1.1.0`。
- 2026-12-09：E8-1/2 完成（CommentScreen 四态 + 三页 `AppScaffold`）；E8-4 圆角 token 化 28 处。
- 2026-12-09：门禁五连全绿——`assembleLiteDebug` 2m31s、`:app:assembleLiteDebugAndroidTest`、4 组 ktlint、`:shared:jvmTest` 1m24s、M3 gate 0。
- 2026-12-09：APK 图标复核通过；E7/E8 设备项记入 `docs/roadmap.md` 阻塞表。
