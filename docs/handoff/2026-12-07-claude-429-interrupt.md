# 跨设备接手提示词 · 2026-12-07 Claude 中断（继续开发 + 断链审阅 + 正文跳动）

> 用法：在新设备拉取分支后，把下面「提示词正文」整段发给接手 Agent。
> 分支：`handoff/2026-12-05-login-redesign`
> 远端：`origin` = `https://gitee.com/klsing/zhihu-lite.git`
> 本次现场提交：**无**（会话刚起步即中断，零代码改动，分支与远端一致 = `9b875514`）

---

## 一、为什么有这份文档

2026-12-07，Claude Code CLI（v2.1.337）开始处理本项目，会话于约 15:26 被
`429 · OpenCode Go usage limit reached (5-hour)` 硬中断
（提示约 3h52m 后重置，即约 19:18）。

**本次中断没有留下任何代码改动**——会话只执行了「取回 gitee」这一步就撞上限额。
因此本项目**无需 push**，但任务本身完全没做完，需要这份文档让另一台设备（或限额重置后）
从头接手。

中断时派出的 3 个审计子代理**全部因 429 失败、零输出**：
- 「审计错误处理与更新检查链路」
- 「审计 AIGC 与推荐偏好链路」
- 「审计屏蔽与类型过滤链路」

（另有 1 个后台任务成功：`Build lite debug with local Gradle`，exit 0。）

---

## 二、新设备拉取

```bash
git -c http.sslVerify=false clone https://gitee.com/klsing/zhihu-lite.git
cd zhihu-lite
git switch handoff/2026-12-05-login-redesign
git log --oneline -4
```

本地已有仓库：

```bash
git -c http.sslVerify=false fetch origin
git switch handoff/2026-12-05-login-redesign
git pull --ff-only
```

当前分支最新提交（与远端完全一致，无未推提交）：

- `9b875514` docs: 记录 1.0.0 已发布与更新通道复核结果
- `9b03cd7a` docs: 记录 1.0.0 full 变体装机与最终包（d9ddc3b）校验值
- `d9ddc3bd` docs: 隐私政策补充 full 变体 NLP 模型下载去向并记录已知限制
- `123a5544` docs: 更新 1.0.0 最终包校验值与 instrument 全量结论
- `61a23d16` fix: 修复详情栏换页后朗读播放器不收起并校准真机 instrument 用例

---

## 三、提示词正文

```text
你现在接手「这也」（zhihu-lite，upstream: zly2006/zhihu-plus-plus）2026-12-07
被 429 中断的三项任务。
工作目录：仓库根目录。当前分支：handoff/2026-12-05-login-redesign。
远端 origin 是 Gitee 私有仓库，禁止直接 push master，继续在当前分支提交或开 PR。

一、先读这些文件，不要先改代码
1. docs/handoff/2026-12-07-claude-429-interrupt.md（本文）
2. docs/handoff/2026-12-05-login-redesign.md  ← 上一轮 handoff，含已完成清单与硬性边界
3. AGENTS.md
4. docs/engineering.md
5. docs/roadmap.md
6. docs/qa/findings.md

二、已完成，不要重复做
- 登录与未登录态改造 P1/P2 已完成并推送（见上一份 handoff，提交 ab4f13a5）：
  登录页 Scaffold + 分段单选 + 返回、LoginGate、根级 LoginPromptSheet、账户/关注/通知
  共用 gate、写操作统一拦截弹层。
- 1.0.0 已发布，更新通道已复核（最近 5 个提交均为 docs 收尾）。
- 本机门禁此前全绿：assembleLiteDebug、4 个 shared ktlint source set、:shared:jvmTest、
  :app:compileLiteDebugAndroidTestKotlin。
- 2026-12-07 会话**只做了 git fetch**，没有任何代码改动，不要去找「未提交的半成品」——不存在。

三、本次要做的任务（按用户原始指令，三项全部未完成）
任务A【未开始】继续未完成开发任务
  用户原话：「取回gitee，继续未完成开发任务」。
  指上一轮 handoff 的遗留项（docs/handoff/2026-12-05-login-redesign.md 的「当前进度」）：
  - 真机五条验收、暗色 / 字体 1.3 / 横屏检查、真机截图归档（当时因无可用设备阻塞）；
  - macOS 调试壳只改了 LoginScreen 调用签名，未在 mac 工具链编译。
  注意：1.0.0 已发布，若这些验收项已随发布完成，先核对再做，别重复。

任务B【未开始·需重跑】全局审阅：做了要求但没做完 / 做错了 / 明显断链
  用户原话：「审阅看做了要求，但是没做完，或者做错了，出现明显断链问题的情况」。
  2026-12-07 派出 3 个审计子代理，全部因 429 失败、零输出，必须重跑：
  1. 审计错误处理与更新检查链路
  2. 审计 AIGC 与推荐偏好链路
  3. 审计屏蔽与类型过滤链路
  产出要求：按「要求 → 实际实现 → 差距/断链 → 建议」列表，不要只给结论。

任务C【未开始·新 bug】正文上下跳动
  用户原话：「同时还遇到正文，正文会上下跳动」。
  完全未定位、未复现、未修复。接手后先复现（列表滚动/详情页/阅读页分别试），
  再判断是 LazyColumn 高度抖动、图片/骨架加载导致的 reflow、还是 IME/滚动锚点问题，
  定位后写进 docs/qa/，修复需附真机复现步骤与前后对比。

硬性边界
- 登录页三种方式仍是 手机号 / 扫码 / 网页，不增不减；保留 login_mode_phone /
  login_mode_qr / login_mode_web 三个 testTag。
- 不碰登录协议、账号存储、已登录页面视觉、设置页分组重排。
- 禁止 push master，只在 handoff/2026-12-05-login-redesign 提交。
- 不要用「构建通过」冒充设备验证；设备级结论必须写真机结果。

四、实现提示
- 审计类任务先读代码再下结论，逐条给出 文件:行号 证据。
- 正文跳动属展示层，优先怀疑重组/高度计算，别一上来改数据层。
- 纯展示层不写单测；UI 行为用真机/截图验收。

五、门禁（全绿才能提交）
export JAVA_HOME=E:/toolchains/jdk-21.0.13.1+2
export ANDROID_HOME=C:/android-sdk-pelvicfloor
export GRADLE_USER_HOME=D:/DevCache/gradle
./gradlew assembleLiteDebug
./gradlew :shared:ktlintCommonMainSourceSetCheck :shared:ktlintAndroidMainSourceSetCheck :shared:ktlintJvmMainSourceSetCheck :shared:ktlintJvmTestSourceSetCheck
./gradlew :shared:jvmTest
./gradlew :app:compileLiteDebugAndroidTestKotlin
# 2026-12-07 后台任务已验证 assembleLiteDebug 可在本机构建成功（exit 0）

六、已知问题，不要误判
- 应用内「检查更新」当前 404，因为 KLsingDis/zhihu-lite 还没有 Release；这是 M6 的事，
  不是本次回归（上一轮 handoff 已明确）。
- Macrobenchmark 仍被 R8 运行时类冲突阻塞（Trace/LazyKt/Intrinsics/VerifyError）。
- 没有 mac/tablet/Rust 工具链，M7 真平板和 Rust 测试只能标阻塞。
- 新设备若无旧 debug keystore，安装会报签名不一致；先 uninstall com.klsing.zhihu.lite 再装，
  或恢复旧 keystore。
- 旧设备登录态备份不随仓库走（旧机 E:\Temp\opencode\zhihu-qa\20261205-113930\app-data-backup.tar）。
- Gitee 推拉必须带 -c http.sslVerify=false（本机 schannel TLS 报错）。

七、交付方式
- 在当前分支提交，中文提交信息，一个提交只做一件事。
- 完成后 push 到 origin/handoff/2026-12-05-login-redesign，不要 push master。
- 交付时逐条对账任务 A/B/C：做了什么、没做什么、为什么。
- 附门禁输出摘要与真机截图路径。
```

---

## 四、当前进度快照（2026-12-07 15:50 保存现场时）

| 项 | 状态 |
|---|---|
| 任务A 继续未完成开发（真机验收等遗留） | ⬜ 未开始 |
| 任务B 三条链路审计（错误处理/更新检查、AIGC/推荐偏好、屏蔽/类型过滤） | ⬜ 3 个子代理全部 429 失败，零产出，需重跑 |
| 任务C 正文上下跳动 | ⬜ 未定位、未复现、未修复 |
| 代码改动 | **无**（分支与远端一致 = `9b875514`，无需 push） |
| 本文档 | ✅ 随本次提交 push |

## 五、环境备注

- JDK：`E:\toolchains\jdk-21.0.13.1+2`
- Android SDK：`C:\android-sdk-pelvicfloor`
- `GRADLE_USER_HOME`：`D:\DevCache\gradle`
- 安装包：`app/build/outputs/apk/lite/debug/app-lite-debug.apk`
- 真机（旧设备）：Redmi K40 `M2012K11AC`，Android 13 / API33，1080×2400，120Hz
- 仓库路径若用中文，可建 ASCII junction 规避（旧设备做法：`C:\work\zhihu-lite` → 实际中文路径）
