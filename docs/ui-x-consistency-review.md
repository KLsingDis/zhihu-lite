# UI 一致性审阅与 X 配色统一方案（E7）

> 状态：**待批准**。批准前不改颜色代码。
>
> 范围：颜色层。形状、动效、页面脚手架属于 E8（见第七节），不在本次实施范围。
>
> 统计基线：`1600415f` + 当前工作树；统计范围 `shared/src/{commonMain,androidMain,jvmMain}`，`macosMain` 未纳入（与 JVM 侧同源，改动会同步）。行号以当前工作树为准。

## 一、结论

颜色层的问题不是"色值选得不好"，而是三件事：

1. **默认值把 X 调色板架空了。** 动态取色默认开启，Android 12+ 上 Monet 全量覆盖 `xColorScheme`，X 中性表面从未真正生效；用户关掉动态取色后又被 `PaletteStyle.Fidelity` 二次派生，X 蓝被洗成灰蓝。
2. **颜色没有单一出口。** 553 处直读 `MaterialTheme.colorScheme`（这部分改装配链即可全局生效），但另有 154 处颜色字面量、6 处 `harmonize()`、两套互不一致的投票蓝；这些点换主题色时不会跟随，同一个"收藏"在同一屏里也会出现两种橙色。
3. **文档与实现互相矛盾。** `design.md` / `ui-redesign-x.md` 仍把"动态取色默认开、关时 Fidelity"写成事实，代码已经相反。

X 的观感来自"中性表面分层 + 单一强调蓝"，不是来自把界面刷成蓝。E7 的目标就是让这句话在代码里成立。

## 二、审阅方法

- **静态盘点**：`MaterialTheme.colorScheme`、`Color(0x........)`、`Color.White/Gray/Black`、`harmonize(`、`tween(`、`RoundedCornerShape(n.dp)` 的逐文件统计。
- **真机基线**：改前六页（主页 / 关注 / 搜索 / 账号 / 详情 / 设置）× 亮暗，另加内容过滤、热榜、卡片菜单与撤销、详情页菜单。截图在
  `C:\Users\KLsing\AppData\Local\Temp\opencode\shots\baseline\`（`00`–`59`）。
- **组件抽查**：`FeedCard`、`SettingItem`、`CommentScreen`、`ArticleActionsMenu`、`ArticleAnswerPreview`、`Theme`。

## 三、现状盘点

### 3.1 主题装配链

`theme/Theme.kt` 的 `ZhihuMaterialTheme` 有四个分支：

| 条件 | 结果 | 问题 |
| --- | --- | --- |
| 动态取色开 + 平台可用 | 系统 Monet 全量配色 | 中性层也被壁纸色污染，X 的灰阶失效 |
| 动态取色关 + 种子色 = `XBlue` | `xColorScheme` 直出 | 当前工作树已实现（未提交） |
| 动态取色关 + 自选种子色 | `Fidelity` 派生 | 用户选什么就是什么，符合预期 |
| 动态取色开 + 平台不可用 | `xColorScheme` | 桌面端 / Android 11- 的兜底 |

遗留问题：

- `surfaceTint = XBlue`（`Theme.kt:64`、`:103`）。M3 的 tonal elevation 仍会往 `Surface`/`Card` 上叠蓝，X 的卡片应该只靠灰阶分层。
- `Theme.kt` 内部还有 10 个一次性字面量（`tertiaryContainer = 0xFF4A0F28`、`0xFFFBD3E2`、`inversePrimary = 0xFF7CC7F7`、两套 errorContainer 等），不在 `Color.kt` 里，改色时要翻装配文件。
- `AppTokens.colors` / `AppTokens.text` 是零调用的转发封装（`grep` 结果为空），只是把 `MaterialTheme.colorScheme` 抄一遍。
- 没有语义色出口：`success` / `danger` / `bookmark` / `like` 只能写死，直接被 3.3 的字面量利用。

### 3.2 读取面

`MaterialTheme.colorScheme` 共 **553 处**，前 12 个文件：

| 文件 | 处数 |
| --- | --- |
| `ui/CommentScreen.kt` | 37 |
| `ui/ArticleScreen.kt` | 30 |
| `ui/PinScreen.kt` | 24 |
| `ui/components/SettingItem.kt` | 24 |
| `ui/BlocklistSettingsScreen.kt` | 24 |
| `ui/components/ExportDialogComponent.kt` | 21 |
| `ui/subscreens/DeveloperSettingsScreen.kt` | 20 |
| `ui/SearchScreen.kt` | 19 |
| `ui/PeopleScreen.kt` | 19 |
| `ui/NotificationScreen.kt` | 18 |
| `ui/components/BlockByKeywordsDialogContent.kt` | 16 |
| `ui/subscreens/AppearanceSettingsScreen.kt` | 16 |

结论：553 处直读是**资产**不是债务——装配链改对，全部自动跟随。真正的债是绕过 `colorScheme` 的 154 处字面量。

### 3.3 硬编码颜色

`Color(0x________)` 共 **154 处**，按性质分类：

| 类别 | 处数 | 位置 | 处置 |
| --- | --- | --- | --- |
| X 调色板本体 | 34 | `theme/Color.kt` | 保留，是唯一色源 |
| 装配链内一次性容器色 | 10 | `theme/Theme.kt` | E7-1 收进 `Color.kt` |
| 盐选 / 认证徽章表 | 84 | `ui/AnswerEndorsementChip.kt` | **豁免**：业务品牌色，不参与主题 |
| 取色器预设 / 背景预设 | 11 | `ColorPickerDialog.kt`(5)、`AppearanceSettingsScreen.kt`(6) | **豁免**：预设本身就是要给人挑的颜色 |
| 语义色与强调色违规 | 9 | 见下表 | E7-2 收口 |

9 处违规：

| 位置 | 现值 | 语义 | 目标 |
| --- | --- | --- | --- |
| `ArticleScreen.kt:752` | `#F57C00` | 已收藏 | `AppTokens.semantic.bookmark` |
| `ArticleScreen.kt:893` | `#F57C00` + `harmonize` | 已收藏（另一处） | 同上，与 `:752` 统一 |
| `ArticleScreen.kt:920` | `#4CAF50` + `harmonize` | 朗读中 | `AppTokens.semantic.success` |
| `CollectionDialogComponent.kt:201` | `#F57C00` | 已收藏 | `AppTokens.semantic.bookmark` |
| `article/ArticleActionsMenu.kt:97` | `#3671EE` | 未选中的赞同 | `primary` |
| `article/ArticleActionsMenu.kt:98` | `#628DF7` | 同上（暗色） | `primary`，删掉双轨 |
| `article/ArticleAnswerPreview.kt:105` | `#40B6F6` | 赞同按钮底 | `primary` |
| `article/ArticleAnswerPreview.kt:111` | `#40B6F6` | 同上 | `primary` |
| `CommentScreen.kt:1814` | `#66CCFF` | 正文链接 | `primary` |

`harmonize()` 共 4 处调用 + 2 个 import（`ArticleScreen.kt:175`、`ArticleActionsMenu.kt:91`），全部删除。它的作用是把固定色往种子色拽一点，在"主色只有一个"之后只会制造第二档蓝。

`Color.White / Gray / Black`（去掉 `theme/` 与徽章表）：

| 位置 | 现值 | 上下文 | 处置 |
| --- | --- | --- | --- |
| `ArticleScreen.kt:753/805/845/898/921` | `White` | 彩底上的文字/图标 | 跟随语义容器取 `onBookmark` / `onSuccess` / `onPrimary` |
| `ArticleActionsMenu.kt:113` | `White` | 赞同底色上的字 | `onPrimary` |
| `SettingItem.kt:510` | `White` | 图标块字色 | 见 3.3.1 |
| `CommentScreen.kt:270/1841` | `Gray` | 次要图标/文字 | `onSurfaceVariant` |
| `ArticleScreen.kt:1026/1032/1190` | `Gray` | 时间戳等 | `onSurfaceVariant` |
| `ArticleAnswerPreview.kt:189` | `Gray` | 次要文字 | `onSurfaceVariant` |
| `FeedCard.kt:689/694` | `Black 0.55` / `White` | 图片角标遮罩 | `scrim.copy(alpha)`；遮罩上的白图标属内容层，保留并注明 |
| `ShareDialogComponent.kt:90` | `Black 0.5` | 弹层遮罩 | `MaterialTheme.colorScheme.scrim.copy(alpha = 0.5f)` |
| `UiComponentSupport.kt:287` | `Black` | 大图查看器全屏底 | **豁免**：内容层，X 的看图也是纯黑 |

#### 3.3.1 设置页图标块

`AppTokens.iconTiles` 六色（`#007AFF` / `#30B0C7` / `#FF9500` / `#AF52DE` / `#FF3B30` / `#8E8E93`）+ `SettingItem.iconTileColor` 参数，共 13 处调用（全部在 `AccountSettingScreen.kt`）。

这是全项目唯一还在用"彩色图标块"的地方。X 的设置页是一色灰图标。**建议直接删掉参数与六色**：`SettingItem` 图标块固定 `surfaceContainerHigh` 底 + `onSurfaceVariant` 字色，13 处调用点删参数。若担心设置页失去分组感，退路是把六色映射到三档中性灰，但这只是把例外藏起来。

### 3.4 组件与页面绕过（登记，E8 处理）

| 问题 | 量级 | 说明 |
| --- | --- | --- |
| `CommentScreen` 不用 `AppScaffold` | 37 处直读 + 0 处 `Scaffold`/`TopAppBar` | 全项目最大绕过者；错误态、加载态、顶栏都是手写 |
| 关注 / 热榜页无 `AppScaffold` | 2 页 | 与主页壳不一致 |
| 裸圆角 | 32 行（`RoundedCornerShape(n.dp)`） | 与 `AppTokens.radius` 的 4/8/12/20/28 并存 |
| 固定 `tween(300)` 转场 | JVM 9 行、macOS 9 行 | 不用 `AppTokens.*Spec()`，与 Expressive 主题脱节 |
| 裸字号 | 若干 | `11.sp` / `14.sp` 等 |

这些不影响"颜色统一"，但决定"UI 统一"，单独挂 E8。

### 3.5 文档矛盾

颜色相关 3 条（E7-3 已修）：

1. `docs/design.md` 配色表：动态取色默认开、关时 Fidelity —— 与"默认 X 直出、动态是选项"相反。
2. `docs/ui-redesign-x.md` 决策表与"不做全站只有黑白蓝"一段：仍把动态取色当默认卖点。
3. `docs/ui-redesign-x.md` 三风格表：Material3 行写"沿用动态取色"。

非颜色 6 条（E8 开场统一改）：`MotionScheme.standard()` 已换 `expressive()`；转场"共享元素"未实现；顶栏 64dp；圆角 token 与 50 处裸值；动效时长口径；"三套 UI 风格"叙述（`UiStyle` 已删；duo3 beta 例外已随 E9 整体删除）。

> 1.1.0 回归核对结论：`expressive()`、共享元素 `AppSharedTransition`、顶栏 64dp、motion 档位（50/150/200/300/900）四处文档与代码一致；圆角已 token 化（4 处非阶梯值留档）；"三套 UI 风格"只在 `secondary-dev-prd.md` 作为历史 PRD 留存。

## 四、目标配色

### 4.1 角色表（暗色默认取 X dim）

| 角色 | 亮色 | 暗色 | 用途 |
| --- | --- | --- | --- |
| `primary` / `onPrimary` | `#1D9BF0` / `#FFFFFF` | 同左 | 链接、主按钮、选中态、投票激活 |
| `background` / `onBackground` | `#FFFFFF` / `#0F1419` | `#15202B` / `#F7F9F9` | 页面底 |
| `surfaceContainerLow` | `#F7F9F9` | `#1A242F` | 信息流卡片 |
| `surfaceContainer` | `#F2F5F6` | `#1E2732` | 输入框、次级块 |
| `surfaceContainerHigh` | `#ECF0F1` | `#263340` | 图标块、悬浮层 |
| `onSurfaceVariant` | `#536471` | `#8B98A5` | 次要文字、图标、时间戳 |
| `outlineVariant` | `#EFF3F4` | `#38444D` | 分割线、卡片发丝边 |
| `error` | `#F4212E` | `#FF5C67` | 错误、危险 |

### 4.2 语义色（新增 `AppTokens.semantic`，不跟随种子色）

| Token | 值 | 用途 |
| --- | --- | --- |
| `success` / `onSuccess` | `#00BA7C` / `#FFFFFF` | 朗读中、成功提示 |
| `danger` / `onDanger` | `#F4212E` / `#FFFFFF` | 删除、危险操作 |
| `bookmark` / `onBookmark` | `#FF7A00` / `#FFFFFF` | 收藏已选中 |
| `like` / `onLike` | `#F91880` / `#FFFFFF` | 喜欢（`tertiary` 同步指向它） |

### 4.3 使用规则

1. 主操作、链接、选中态、投票激活只用 `primary`，不做 `harmonize`、不设第二档蓝。
2. 状态色只用 `AppTokens.semantic`；业务品牌色（盐选/认证徽章）豁免。
3. 中性表面只用 `surfaceContainer*`；禁止 `Color.White/Gray/Black`（内容层遮罩与看图器除外，需就地注释）。
4. 遮罩统一 `scrim`；纯黑背景档已随 E9 外观收敛删除，暗色只有 X dim 一档。
5. 动态取色开启时，**只让强调族（primary/secondary/tertiary 及其容器）跟壁纸，中性层（background/surface*/outline*/onSurface*）恒为 X 灰阶**。

## 五、E7 实施方案

三个提交，每个提交独立过门禁。前一个不绿不进下一个。

### E7-1 装配链、默认值与 token

工作树里已有一版未提交实现（默认关动态取色、X 直出、旧默认值一次性迁移、Expressive 动效与转场——最后一项属 E8，见第八节待确认）。E7-1 在此基础上补齐：

| 改动 | 内容 |
| --- | --- |
| `surfaceTint` | 两套 scheme 都改为 `background`，去掉 M3 叠蓝 |
| `Theme.kt` 一次性色 | 10 个字面量移入 `Color.kt`（`XErrorContainer*`、`XTertiaryContainer*`、`XInversePrimary`），装配文件只引用常量 |
| `AppTokens.semantic` | 新增 `AppSemanticColors` + `XSuccess` / `XWarning`，`@Composable get()` 从 `ColorScheme` 组合 |
| 动态色中性层 | 新增纯函数 `mergeDynamicAccents(dynamic, base)`：取 Monet 的 `primary/secondary/tertiary` 族，其余角色用 `xColorScheme`。**这是映射逻辑，写单测**（亮暗两组，断言 background/surface/outline 不随种子变） |
| `iconTiles` | 按 3.3.1 删除六色与 `iconTileColor` 参数，13 处调用点同步 |
| 死封装 | 删除 `AppTokens.colors` / `AppTokens.text` 与 `AppColors` / `AppText`（零调用） |
| 设置文案 | 动态取色开关说明改为"默认自带 X 蓝；开启后跟随壁纸"；`自定义主题色` 仅在动态取色关闭时出现（已满足） |

门禁：`assembleLiteDebug`、4 个 ktlint source set、`:shared:jvmTest`。

### E7-2 硬编码收口

按 3.3 的三张表逐条替换：

- 9 处 hex → `semantic` / `primary`；
- 4 处 `harmonize()` + 2 个 import 删除；
- `White/Gray/Black` 按表替换，遮罩改 `scrim`；
- `FeedCard` 卡片底色保持 `surfaceContainerLow`，补 1dp `outlineVariant` 发丝边（几何与圆角不动）；`selectedContainerColor` 改为 `secondaryContainer.copy(alpha)` 保持不变，仅确认不被 `surfaceTint` 染蓝。

不改：徽章表、取色器预设、背景预设、看图器纯黑、图片遮罩上的白图标。

门禁同上。视觉核对：同一屏内"收藏"橙色只出现一种。

### E7-3 文档与 roadmap

- `docs/design.md`：配色表改为"默认 X 直出 / 动态为可选项 / 自选种子走 Fidelity"；补语义色表。
- `docs/ui-redesign-x.md`：决策表同步；删"动态取色是默认卖点"表述；三风格表 Material3 行改"默认 X 身份色"。
- `docs/roadmap.md`：挂 E7（三提交 + 验收状态），登记 E8 范围。
- 本文档保留为审阅记录。

门禁同上。

## 六、验收口径

**改后截图矩阵**（每页亮/暗各一张，与改前 `shots/baseline` 对照）：

| 页面 | 看什么 |
| --- | --- |
| 主页信息流 | 卡片与背景能分层、无紫色残留、分割线可见、蓝只出现在链接/按钮 |
| 关注 / 热榜 | 同上，热榜排名色不与主色冲突 |
| 搜索 | 输入框聚焦态用 `primary`，占位符是 `onSurfaceVariant` |
| 账号 / 设置 | 图标块中性、开关选中色 = X 蓝、没有第二档蓝 |
| 详情页 | 收藏橙、朗读绿、投票蓝三色语义正确且互不串味 |
| 内容过滤 | 危险操作红、标签中性 |

判定：

1. 全屏强调色只有一个蓝（`#1D9BF0`）；
2. 暗色下卡片/输入框/悬浮层靠灰阶分层，不靠蓝色染色；
3. 语义色在亮暗两套下都清晰可辨，且不随种子色变化；
4. 链接可辨（不是纯黑也不发紫）。

**门禁与留痕**：

- 三个提交各自 `assembleLiteDebug` + 4 个 ktlint source set + `:shared:jvmTest` 全绿；
- 六页亮暗截图交用户签核，签核通过才算 E7 完成；
- 纯展示层不写单测；唯一单测是 `mergeDynamicAccents` 的映射逻辑；
- 临时截图用例与截图不进提交；
- 每个提交可独立 `git revert`。

## 七、E8 登记（UI 一致性治理，不在本次）

1. `CommentScreen` 接入 `AppScaffold`，补齐加载/空/错误/内容四态契约。
2. `FollowScreen` / `HotListScreen` 接入 `AppScaffold`。
3. 抽共享 `AppNavTransitions`，替换 JVM/macOS 各 9 行固定 `tween(300)`。
4. 32 处裸圆角换 `AppTokens.radius`；裸字号换 typography。1.1.0 已把阶梯值（4/8/12/16/28）全部 token 化，剩 4 处非阶梯值刻意保留（见 `docs/design.md` 第四节）；裸字号因 E14 已重定非 M3 字阶，进 1.2 先出语义字阶表再替换。
5. 文档其余 6 处矛盾统一改写（顶栏 64dp、圆角 token、motion 口径、三风格叙述、P4/snackbar、非交互口径）。1.1.0 已回归核对：`MotionScheme.expressive()`、共享元素实现、顶栏 64dp、motion 时长口径均与代码一致；圆角口径按上一条更新；「三套 UI 风格」只作为历史叙述留在 `secondary-dev-prd.md`（PRD 留存，不改写）；P4/snackbar 属 1.2 规划，非交互口径已由 E14 基元覆盖。
6. "减少动效"开关，跟随系统 `ANIMATOR_DURATION_SCALE`。
7. 删除按压缩放要求，统一 M3 Expressive state-layer + 形状 morph。
8. duo3 beta 保留，胶囊/药丸几何记为 beta 例外。（E9 已删除 duo3 实验组，该例外不复存在。）

## 八、待确认（批准前请拍板）

> 以下三项已拍板：① 工作树改动并入 E7-1，动效部分拆到 E8；② 暗色默认保持 `#15202B`，纯黑作为背景预设；③ 信息流卡片本次加 `outlineVariant` 发丝边。

1. **工作树里的未提交改动。** `Theme.kt` / `ThemeManager.kt` / `AndroidThemeSupport.kt` / `ZhihuMain.kt` / `AppearanceSettingsScreen.kt` / 三份 docs / `gradle.properties` 已有未提交修改（默认关动态取色、X 直出、旧默认值迁移、Expressive 动效与页面转场）。其中动效部分属 E8。请确认：并入 E7-1（我会把动效部分拆到 E8 单独提交），还是先还原只保留颜色部分。
2. **暗色默认背景。** 代码与已提交文档是 `#15202B`（X dim），此前口头决策提过 `#000000`。建议保持 `#15202B`，纯黑作为背景预设（lights-out 灰阶已实现）。若要默认纯黑，E7-1 一并改默认值和迁移值。
3. **信息流卡片是否本次加 `outlineVariant` 发丝边。** 只靠 `surfaceContainerLow` 也能分层，但暗色下对比更弱。建议加。

批准后按 E7-1 → E7-2 → E7-3 推进；每个提交跑完门禁再进入下一个。
