# 全局登录与未登录态改造计划

> 状态：P1/P2 已实现并过门禁（`handoff/2026-12-05-login-redesign`），P3 真机验收待设备
> 范围：登录页 + 所有未登录入口 + 需要登录的操作拦截
> 不在范围：登录协议、账号存储、已登录页面视觉、设置页分组重排

## 1. 目标

把现在“登录页顶部三个并排大按钮 + 各页面各写一套未登录提示”的做法，收敛成三件事：

1. **一个登录页**：标题栏 + 分段选择三种登录方式，下面只展示当前方式的表单。
2. **一个 LoginGate**：账户页、关注、通知等未登录入口共用同一张入口卡。
3. **一个登录拦截弹层**：赞同、收藏、关注、评论等动作在未登录时弹同一个提示，点“去登录”进入登录页。

## 2. 现状问题

- `LoginScreen` 没有顶部标题栏和返回，三个 `AppButton/AppOutlinedButton` 等宽并排，文字长、层级重。
- 手机号面板里又重复一次“手机号登录”大标题。
- 账户页未登录只有一个设置行，信息量太低。
- 关注、通知未登录直接走错误态，没有“为什么登录”的说明。
- 赞同、收藏、关注、评论未登录时多数直接请求失败，错误文案不统一。

## 3. 组件与接口

### 3.1 LoginScreen

- 新增 `onNavigateBack: () -> Unit` 参数；`ZhihuMain` 传 `navController.popBackStack()`。
- 外层改为 `AppScaffold` + `AppTopAppBar`：
  - 标题“登录知乎”。
  - 左侧返回 `AppIconButton`，`contentDescription = "返回"`。
- 方法选择改为 `AppSegmentedChoice`：
  - 选项标签：`手机号` / `扫码` / `网页`。
  - 保留 `login_mode_phone`、`login_mode_qr`、`login_mode_web` 三个 testTag。
  - 选中态沿用组件默认的 `secondaryContainer`，不再用主色大按钮。
- 内容区：
  - 顶部一句说明“登录后同步关注、收藏、通知和阅读记录。”
  - `PhoneLoginPane` 去掉重复的 headline，只保留协议说明和表单。
  - QR 面板补一句“打开知乎 App 扫一扫”。
  - Web 面板保留 WebView，顶部加一句“备用方式”说明。
  - 内容区加 `imePadding()`，键盘弹出时按钮不被挡。
- 登录须知两步仍保留，外面套同一套 `AppScaffold`，返回可退出。

### 3.2 LoginGate

新增 `shared/src/commonMain/kotlin/com/github/zly2006/zhihu/ui/components/LoginGate.kt`。

```kotlin
@Composable
fun LoginGate(
    onLogin: () -> Unit,
    modifier: Modifier = Modifier,
    title: String = "登录知乎",
    description: String = "同步关注、收藏、通知和阅读记录",
    showBenefits: Boolean = true,
    compact: Boolean = false,
)
```

- `Surface` + `AppTokens.shapes.large` + `surfaceContainerLow` + 1dp `outlineVariant` 描边。
- 左侧 56dp 圆形头像位，`primaryContainer` 底 + `AppIcons.Person`。
- 标题 `headlineSmall`，说明 `bodyMedium` + `onSurfaceVariant`。
- 可选三个能力标签：关注动态 / 收藏夹 / 消息通知，用 `FlowRow` 或 `Row` 小胶囊。
- 主按钮 `AppButton` 全宽“登录”。
- `compact = true` 时缩小内边距、隐藏能力标签，用于关注/通知空态。

### 3.3 登录拦截弹层

- 在 `navigation/LoginNavigation.kt` 增加：

```kotlin
data class LoginPromptRequest(val actionLabel: String)
fun requestLoginPrompt(actionLabel: String)
```

- `ZhihuMain` 收集请求并展示 `MyModalBottomSheet`：
  - 标题“登录后才能$actionLabel”。
  - 说明“登录后可赞同、评论、收藏和关注，操作会同步到你的知乎账号。”
  - 主按钮“去登录” → `requestLoginNavigation()`。
  - 次按钮“取消”。
- 同一个 host 服务所有页面，页面只调用 `requestLoginPrompt("赞同")`。

## 4. 接入点

| 位置 | 改动 |
| --- | --- |
| `AccountSettingScreen` | 未登录时用 `LoginGate` 替换单个“登录知乎”设置行；设置分组继续保留 |
| `FollowScreen` | 未登录时两个 tab 都显示 `LoginGate`（compact），不再请求和报错 |
| `NotificationScreen` | 未登录时显示 `LoginGate`，不请求消息接口 |
| `ArticleScreen` | 赞同、收藏前检查 `account.login`；未登录调用 `requestLoginPrompt("赞同"/"收藏")` |
| `PeopleScreen` | 关注、屏蔽前检查登录；未登录调用 `requestLoginPrompt("关注"/"屏蔽")` |
| `CommentScreen` | 提交评论前检查登录；未登录调用 `requestLoginPrompt("评论")` |

已登录路径完全不改；`HomeScreen` 继续允许游客推荐。

## 5. 状态与边界

- 登录状态统一读 `rememberAccountSettingsAccountState().value.login`。
- 若账号状态尚未加载完成，先不显示 gate，避免启动瞬间闪一下“未登录”；账号页保持现有加载行为。
- 登录成功后仍走现有 `onLoginComplete -> popBackStack()`。
- 登录页返回：`onNavigateBack` 由导航栈提供，不直接退出 App。
- 桌面端与 Android 共用同一套 `LoginGate` 和拦截弹层。

## 6. 测试与验收

- 保留所有现有 testTag，新增：
  - `login_gate_root`
  - `login_gate_login`
  - `login_prompt_sheet`
  - `login_prompt_confirm`
  - `login_prompt_cancel`
- 门禁：
  - `./gradlew assembleLiteDebug`
  - 4 个 shared ktlint source set
  - `:shared:jvmTest`
  - `:app:compileLiteDebugAndroidTestKotlin`
- 真机验收：
  1. 退出登录后账户页显示 LoginGate，点登录进入新登录页。
  2. 登录页三种方式可切换，手机号/扫码/网页面板都能显示；返回可退出。
  3. 关注、通知未登录显示同一张 gate，不再出现英文/网络错误。
  4. 未登录点赞、收藏、关注、发评论都弹同一个底部弹层；“去登录”进入登录页，“取消”留在原地。
  5. 登录后以上路径恢复原行为，不出现 gate 或弹层。
- 纯展示层不写单测；登录方式标签和拦截文案用真机/截图验收。

## 7. 分期

1. **P1**：LoginScreen 改造 + LoginGate + 账户/关注/通知接入。
2. **P2**：全局拦截弹层 + 赞同/收藏/关注/评论接入。
3. **P3**：真机验收、暗色/字体 1.3/横屏检查、文档与截图归档。

## 8. 对立面

- **过度拦截**：游客仍应能看首页、搜索、日报、评论列表；只在写操作时拦截。
- **启动闪烁**：账号状态未就绪时不能把已登录用户误判为未登录。
- **返回栈**：登录页必须能返回原页面，不能把登录页做成新的根。
- **WebView 高度**：网页登录在 Scaffold + 顶栏下仍要占满剩余空间。
- **测试破坏**：三个 `login_mode_*` tag 必须保留，避免已有自动化失效。

## 9. 实施记录

- P1/P2 代码已提交：`ab4f13a5 feat: 未登录态统一入口卡片与写操作登录拦截`（在此之前还有两个 cherry-pick：`d1c09f3d` 分段单选、`7e14e9b5` 账户页登录卡片与历史页游客态）。
- 落地位置：
  - `ui/components/LoginGate.kt`：`LoginGate` + `LoginPromptSheet` + 5 个新 testTag。
  - `navigation/LoginNavigation.kt`：`requestLoginPrompt(actionLabel)` 与 `LoginPromptRequest`。
  - `ui/ZhihuMain.kt`：根级宿主弹层，确认后 `requestLoginNavigation()`。
  - 接入点：账户页、关注、通知用 `LoginGate`；文章赞同/反对/收藏、用户页关注/屏蔽、评论提交用 `requestLoginPrompt`。
- 门禁结果：`assembleLiteDebug`、4 个 shared ktlint source set、`:shared:jvmTest`、`:app:compileLiteDebugAndroidTestKotlin` 全绿（Windows 本机）。
- 离屏渲染核对：用临时 JVM 用例（`runDesktopComposeUiTest` + `captureToImage`，按规范在核对后删除用例与截图）渲染登录页与 `LoginGate` 暗色形态。结果：分段控件三标签单行不换行、说明与提示行层级清楚、手机号表单间距正常、二维码面板居中；`LoginGate` 非 compact（头像 / 标题 / 能力标签 / 全宽按钮）与 compact（隐藏标签、缩小头像）两形态间距均衡。
- P3 真机验收（2026-12-05，Xiaomi M2012K11AC / Android 13 / 1080×2400）：
  - 五条验收在登录态与游客态各走一遍，全部通过：账户/关注/通知 gate、登录页三方式切换与返回、赞同/收藏/关注/评论统一弹层、「去登录」与「取消」行为、恢复登录后原路径无 gate。
  - 暗色 + 字体 1.3 复验通过：退出确认弹窗、游客 `LoginGate`、首次游客登录引导（`login_notice_step_1` + `login_guest`）、「先逛逛」后加载真实信息流、关注 gate 均正常；引导每会话只出现一次。
  - 横屏（2320×1080）复验通过：退出确认弹窗、游客 `LoginGate`、登录页三方式均无遮挡；手机号面板可滚动，验证码与提交按钮可达；网页方式 WebView 正常加载。
  - 截图归档：`docs/qa/login-redesign-p3/`。
- 游客态问题与收敛（对照上游 `upstream/master` 与同类客户端）：
  - 上游只允许游客读 WEB 推荐（`allowGuestAccess = mode == WEB`），登录页「游客登录」写 `loginForRecommendation=false`，首页每会话提示登录一次，`need_login` 归到 `LOGIN_REQUIRED`。本仓库按同一策略实现。
  - 游客强制 WEB 推荐：非登录账号忽略 `recommendationMode` 设置（`HomeScreen`），避免安卓推荐接口要求登录 + 双路并发加速触发服务端风控，首页只剩骨架屏。
  - 保留 `d_c0`：新增 `ZhihuAccounts.guestSession`，退出登录 / 删除最后一个账号时只保留设备 Cookie `d_c0`；游客请求统一走 `ZhihuAccountClient`，让 `d_c0` 参与 `x-zse-96` 签名。改动前游客用独立客户端，缺少签名，公开接口更容易被判 anticrawl。
  - `need_login` 友好弹层：`HttpStatusException` 命中 `error.need_login` 或 `redirect` 中 `need_login=true` 时弹「需要登录 / 该功能需要登录后才能使用。」+「去登录」/「取消」，不再把原始 403 JSON 和调试信息展示给用户。
  - 错误态不再卡骨架屏：`PaginationViewModel.userFacingError` / `errorMessage` 改为 Compose 状态；`MixedHomeFeedViewModel` 在合并流无内容时接手子视图模型错误。首页失败改为展示 `home_error_state`（「请求被拒绝 / 知乎拒绝了这次请求，可能触发了风控验证。可以稍后重试，或到网页版完成验证。」）。
- 游客设备身份初始化（对照上游 `upstream/master` 的 `ZhihuAccountTransports.kt`，2026-12-06）：
  - 账号客户端装 `ZhihuGuestDeviceBootstrap` 插件：仅游客态、目标为 `zhihu.com` / `*.zhihu.com`、当前 Cookie 缺非空 `d_c0` 时，先 `GET https://www.zhihu.com/signin?next=%2F`（Referer `https://www.zhihu.com/`）再 `POST https://www.zhihu.com/udid`（Referer `https://www.zhihu.com/signin`、Origin `https://www.zhihu.com`，签名用已捕获的设备 Cookie），要求最终存在非空 `d_c0`。
  - `ZhihuAccountClient.request` 在取 Cookie 快照前也先补建，保证 `x-zse-96` 签名带上 `d_c0`。
  - 补建失败静默不阻塞请求，并设 5 分钟冷却（`GUEST_DEVICE_RETRY_INTERVAL`），避免风控期每个请求都重启握手。
  - 游客会话仍只持久化 `d_c0`（`toGuestDeviceSession()`）；新增的 `ZhihuAccountState.saveGuestSession()` 只更新 `guestSession`、保留已保存账号列表。
  - 单测覆盖 5 个场景：无 Cookie 触发握手、签名前就绪、已有 `d_c0` 跳过、失败冷却且请求可用、登录态不触发。
  - 真机复验（2026-12-06，`pm clear` 模拟全新安装）：`files/account.json` 自动出现非空 `d_c0`，设备身份初始化生效。
- 已知限制（服务端策略，本仓库不能绕过）：
  - 测试网络被知乎判 `unhuman` 人机验证（403 `from=anticrawl`、`redirect=…/account/unhuman?type=S6E3V1`）时，即使已有 `d_c0`，游客推荐接口仍返回 403；登录态重试后正常。此时只能展示风控提示并引导到网页版验证，不能靠客户端重试恢复。
  - 游客高频请求会触发服务端 anticrawl 升级，连 `api.zhihu.com/topstory/recommend` 也可能 403 / 断连。
- 门禁复跑（P3 提交前）：`assembleLiteDebug`、4 个 shared ktlint source set、`:shared:jvmTest` 全绿。
- macOS 侧 `LoginScreen` 调用点位于共享代码（`ZhihuMain.kt`），已随 common 源集编译；macOS 原生宿主仍无本机工具链，未做运行时验收。
