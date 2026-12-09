# 接手提示词 · 2026-12-05 登录与未登录态改造

> 用法：在新设备拉取分支后，把下面「提示词正文」整段发给接手 Agent。
> 分支：`handoff/2026-12-05-login-redesign`
> 远端：`origin` = `https://gitee.com/klsing/zhihu-lite.git`

## 新设备拉取

```bash
git clone https://gitee.com/klsing/zhihu-lite.git
cd zhihu-lite
git switch handoff/2026-12-05-login-redesign
git log --oneline -4
```

如果本地已有仓库：

```bash
git fetch origin
git switch handoff/2026-12-05-login-redesign
git pull --ff-only
```

当前分支最新提交：

- `ab4f13a5` feat: 未登录态统一入口卡片与写操作登录拦截（P1 + P2）
- `7e14e9b5` feat: 未登录态引导——账户页登录卡片与历史页游客态（cherry-pick）
- `d1c09f3d` feat: 登录方式改用分段单选控件（cherry-pick）
- `416b92d5` docs: 新增登录态改造的换设备接手提示词

## 提示词正文

```text
你现在接手「这也」（zhihu-lite，upstream: zly2006/zhihu-plus-plus）的登录与未登录态改造。
工作目录：仓库根目录。当前分支：handoff/2026-12-05-login-redesign。
远端 origin 是 Gitee 私有仓库，禁止直接 push master，继续在当前分支提交或开 PR。

一、先读这些文件，不要先改代码
1. AGENTS.md
2. docs/engineering.md
3. docs/roadmap.md
4. docs/design.md
5. docs/open-design/login-redesign-plan.md
6. docs/open-design/mockups/login-flow.html
7. docs/open-design/DESIGN.md
8. docs/qa/report-2026-12-05.md
9. docs/qa/findings.md

二、当前已完成，不要重复做
- 回答/日报首帧性能优化：ContentDetailCache in-flight 合并、回答稳定头像/简介/计数、日报缓存与前 4 条预取、点击 loading、骨架列表、内容过滤节流。
- 恢复「回答滑到底部继续上滑 → 预览/切换下一个回答」，保留原「下一个回答」FAB；未恢复翻页设置组、音量键翻页、横向切回答、双击动作。
- OpenDesign 试点 A 已完成：DESIGN.md、回答/日报/设置/登录四张 mockup、5 维 critique。
- 2026-12-05 真机 QA 已完成：主路径、离线/错误、暗色、M7 rail 模拟、M3 不感兴趣、字体 1.3、更新检查 404。
- 以上代码和文档已提交并推送到 handoff/2026-12-05-login-redesign。

三、本次要做的任务
按 docs/open-design/login-redesign-plan.md 实施：
P1：登录页 + LoginGate + 账户/关注/通知接入
P2：全局登录拦截弹层 + 赞同/收藏/关注/评论接入
P3：真机验收、暗色/字体 1.3/横屏检查、文档与截图归档

硬性边界：
- 登录页三种方式仍是 手机号 / 扫码 / 网页，不增不减。
- 登录页顶部加返回和标题「登录知乎」，三种方式用 AppSegmentedChoice，标签缩短为「手机号 / 扫码 / 网页」。
- 保留 login_mode_phone、login_mode_qr、login_mode_web 三个 testTag。
- 账户页未登录用 LoginGate 替换单个「登录知乎」设置行。
- 关注、通知未登录显示同一张 LoginGate，不再直接请求和报错。
- 赞同、收藏、关注、评论未登录时弹同一个底部弹层；「去登录」进入登录页，「取消」留在原地。
- 游客仍可看首页、搜索、日报、评论列表；只在写操作时拦截。
- 已登录路径完全不变。
- 不碰登录协议、账号存储、已登录页面视觉、设置页分组重排。

四、实现提示
- 登录状态统一读 rememberAccountSettingsAccountState().value.login。
- 账号状态未加载完成时不要闪「未登录」gate；必要时先显示骨架或沿用现有加载态。
- LoginGate 放在 shared/src/commonMain/kotlin/com/github/zly2006/zhihu/ui/components/LoginGate.kt。
- 全局拦截请求可以扩展现有 navigation/LoginNavigation.kt，在 ZhihuMain 统一 host 一个 MyModalBottomSheet。
- LoginScreen 增加 onNavigateBack，ZhihuMain 传 navController.popBackStack()。
- 登录页内容区加 imePadding()，WebView 面板要占满 Scaffold 剩余高度。
- 新 testTag：login_gate_root、login_gate_login、login_prompt_sheet、login_prompt_confirm、login_prompt_cancel。
- 纯展示层不写单测；登录方式标签和拦截文案用真机/截图验收。

五、门禁（全绿才能提交）
export JAVA_HOME=<JDK 21>
export ANDROID_HOME=<Android SDK>
./gradlew assembleLiteDebug
./gradlew :shared:ktlintCommonMainSourceSetCheck :shared:ktlintAndroidMainSourceSetCheck :shared:ktlintJvmMainSourceSetCheck :shared:ktlintJvmTestSourceSetCheck
./gradlew :shared:jvmTest
./gradlew :app:compileLiteDebugAndroidTestKotlin

六、真机验收
1. 退出登录后账户页显示 LoginGate，点登录进入新登录页。
2. 登录页三种方式可切换，手机号/扫码/网页面板都能显示；返回可退出。
3. 关注、通知未登录显示同一张 gate，不再出现英文/网络错误。
4. 未登录点赞、收藏、关注、发评论都弹同一个底部弹层；「去登录」进入登录页，「取消」留在原地。
5. 登录后以上路径恢复原行为，不出现 gate 或弹层。
6. 暗色、字体 1.3、窄屏/横屏各看一遍。

七、已知问题，不要误判
- 应用内「检查更新」当前 404，因为 KLsingDis/zhihu-lite 还没有 Release；这是 M6 的事，不是本次回归。
- Macrobenchmark 仍被 R8 运行时类冲突阻塞（Trace/LazyKt/Intrinsics/VerifyError）。
- 没有 mac/tablet/Rust 工具链，M7 真平板和 Rust 测试只能标阻塞。
- 新设备如果没有旧 debug keystore，安装会报签名不一致；先 uninstall com.klsing.zhihu.lite 再装，或恢复旧 keystore。
- 不要用「构建通过」冒充设备验证；设备级结论必须写真机结果。

八、交付方式
- 在当前分支提交，中文提交信息，一个提交只做一件事。
- 完成后 push 到 origin/handoff/2026-12-05-login-redesign，不要 push master。
- 交付时逐条对账 P1/P2/P3：做了什么、没做什么、为什么。
- 附真机截图路径和门禁输出摘要。
```

## 当前进度（2026-12-05，P1/P2 已完成）

- 代码：`ab4f13a5` 完成 P1 + P2。登录页改为带返回与标题的 Scaffold、分段单选、扫码/网页提示行；新增 `LoginGate` 与根级 `LoginPromptSheet`；账户页、关注、通知共用 gate；文章赞同/反对/收藏、用户页关注/屏蔽、评论提交接拦截弹层。
- 门禁（Windows 本机，JDK 21 + Android SDK）：`assembleLiteDebug`、4 个 shared ktlint source set、`:shared:jvmTest`、`:app:compileLiteDebugAndroidTestKotlin` 全绿。
- 未完成：真机五条验收、暗色 / 字体 1.3 / 横屏检查、真机截图归档（无可用设备，阻塞）；macOS 调试壳只改了 `LoginScreen` 调用签名，未在 mac 工具链编译。

## 旧设备环境备注（新设备可忽略）

- 旧设备：Windows，Redmi K40 `M2012K11AC`，Android 13 / API33，1080×2400，120Hz。
- 旧设备 JDK：`E:\toolchains\jdk-21.0.13.1+2`。
- 旧设备 Android SDK：`C:\android-sdk-pelvicfloor`。
- 旧设备 `GRADLE_USER_HOME`：`D:\DevCache\gradle`。
- 旧设备仓库路径是 ASCII junction `C:\work\zhihu-lite`，实际指向中文路径。
- 旧设备安装包：`app/build/outputs/apk/lite/debug/app-lite-debug.apk`。
- 旧设备登录态备份在旧机 `E:\Temp\opencode\zhihu-qa\20261205-113930\app-data-backup.tar`，不随仓库走。
