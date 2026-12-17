# 全局测试方案（2026-12）

> 状态：历史执行记录（最近一轮为 2026-12-12 1.1.0 final 构建）；当前缺口清单与补全优先级见 `docs/gap-closure-plan-1.2.4.md`，后续批次执行时继续更新本文“执行记录”。
>
> 范围：Android 真机为主，Windows 桌面 JVM、Rust 模块、浏览器扩展为补充；真实平板 / 折叠屏标阻塞。
>
> 关联：`docs/roadmap.md`、`docs/engineering.md`、`docs/design.md`、`docs/tablet-adaptation.md`、`docs/motion-e13-plan.md`。

## 一、目标与出口

目标不是“跑一遍”，而是建立可重复、有证据、能回归的测试体系，同时清掉 roadmap 上的验证欠账。

出口标准：

- P0（崩溃、丢数据、登录失效）为零。
- P1（核心路径不可用、视觉阻断）为零。
- roadmap 验证项（E6 / E7 / M3 / M7 / E13 等）逐项有结论：通过，或明确阻塞并写清缺什么。
- 每个缺陷有复现步骤、证据、修复提交和红→绿测试。
- 最终报告能回答“这版能不能发、还差什么”。

## 二、环境基线

### 2.1 设备

| 项 | 值 |
| --- | --- |
| 机型 | Xiaomi M2012K11AC（Redmi K40 / alioth） |
| 系统 | Android 13 / API 33，MIUI V816.0.10.0.TKHCNXM |
| 屏幕 | 1080×2400，440dpi，支持 60/90/120Hz |
| 刷新率 | `SurfaceFlinger` 实测周期 8.33ms，当前 120Hz |
| Root | 无（`su` 不存在，`verifiedbootstate=green`） |
| 输入注入 | `adb shell input tap` / `uiautomator dump` 实测可用 |
| 已装应用 | `com.klsing.zhihu.lite`，0.32.1（752），DEBUGGABLE |
| 签名 | 已装 APK 证书 SHA-256 `7B:AA:8F:10…`（换机密钥里的旧 debug keystore） |
| 登录态 | 已登录，`files/account.json` 约 4.1KB |

### 2.2 构建环境

| 项 | 值 |
| --- | --- |
| 仓库 | `E:\代码块\zhihu-lite`（ASCII junction：`C:\work\zhihu-lite`） |
| 分支 / 基线 | `master`，`dcfe0411`（已装包来自 `a752a50`，B0 会重建覆盖） |
| Gradle | 9.7.1；`~/.gradle` 通过 junction 落在 `E:\toolchains\gradle-home` |
| JDK | 构建工具链 17；测试 launcher 21，位于 `E:\toolchains\jdk-21.0.13.1+2` |
| Android SDK | `platforms;android-37.0`、`build-tools;37.0.0`；SDK root 为 `C:\android-sdk-pelvicfloor` junction，实体在 `E:\toolchains\android-sdk-pelvicfloor` |
| adb | 37.0.0 |
| 辅助 | Python 3.12，`av` 19.0.2，OpenCV 4.11；无 ffmpeg / scrcpy / 本机 emulator；Rust 工具链可用（2026-12-16 复核，full 变体已构建） |

### 2.3 账号与数据安全

- 测试前用 `run-as` 备份 `files/`、`shared_prefs/`、`databases/`。
- 真实数据只读；点赞 / 收藏 / 关注等可撤销轻量写允许，测后清理。
- 不发布回答 / 想法，不修改资料，不打印 Cookie。
- 截图、录屏、日志可能含信息流内容，只存本地 evidence 目录，不入库。

## 三、覆盖范围

### 3.1 平台与变体

- Android 真机：主执行面。
- Android API 36 模拟器：CI mock instrument 分片；本机未装 emulator。
- Windows 桌面 JVM：键鼠、Esc、右键、hover、窗口缩放。
- 变体：lite（主）、full（冒烟）、debug（开发）、release（发布 / 覆盖安装）、benchmark。

### 3.2 模块

- `app`、`shared`、`shared-local-db`、`desktopApp`、`benchmark`
- `sentence_embeddings`（full 变体冒烟）
- `rs-zse-sign`、`rs-hf-tokenizer`（`cargo test`）
- `misc/chrome-open-on-pc`（配合“在电脑打开”）

### 3.3 功能面

主页、关注、热榜、日报、历史、搜索、通知与私信、回答 / 文章 / 想法 / 问题 / 用户 / 话题 / 视频、评论与段评、阅读播放 / TTS、收藏、写作、导出 / 分享 / 在电脑打开、完整设置树、屏蔽 / 不感兴趣 / 内容类型、登录与账号切换、更新与关于。

### 3.4 质量维度

功能、UI / 视觉、动效、显示与适配、UX 清晰度、无障碍、性能、稳定性、兼容性、隐私与发布。

### 3.5 非目标

真实平板 / 折叠屏、Android 13 以下真机、full 变体 NLP 深度验证、未授权的账号内容发布。

## 四、测试分层

| 层 | 内容 | 入口 | 证据 |
| --- | --- | --- | --- |
| L0 构建与静态 | `assembleLiteDebug`、4 个 shared ktlint source set、`jvmTest`、`compileLiteDebugAndroidTestKotlin`、desktop 编译 | Gradle | 终端输出、测试报告 |
| L1 单元 / JVM | 现有 79 + 32 个测试；缺陷回归测试；`ImageComposeScene` 渲染核对 | `:shared:jvmTest` | JUnit XML、临时截图（核对后删） |
| L2 mock instrument | 21 个 androidTest 类，定向跑；全量交给 CI 分片 | `connectedLiteDebugAndroidTest` / `am instrument` | 测试报告、失败堆栈 |
| L3 真实数据 instrument | `zhpp_data_mode=real`，先恢复 `account.json` | `am instrument -e zhpp_data_mode real` | 报告 + 账号备份记录 |
| L4 ADB 端到端 | testTag + uiautomator + `input tap/swipe` + 截图 | `llm_test_helper.py`、项目脚本 | 截图、dump、步骤日志 |
| L5 动效帧级 | `screenrecord` + Python `av` / OpenCV 抽帧，算位移、透明度、白帧、终点 | adb + 脚本 | 录屏、帧图、数值 |
| L6 性能 | Macrobenchmark 冷启动 / 滚动；`gfxinfo framestats`；`meminfo`；SurfaceFlinger | Gradle + adb | P50 / P90 / P99、jank%、PSS |
| L7 探索式 UX | `picky-user` subagent（新用户 / 老用户） | skill + 截图 | 5–10 条意见、memory 记录 |
| L8 稳定性 | monkey、30 分钟导航 soak、进程死亡恢复、断网 / 弱网切换 | adb | 崩溃 / ANR 日志、PSS 曲线 |
| L9 显示 / 无障碍 | 明暗、动态取色、字体、密度 / 尺寸、横屏 / 分屏、600 / 840 / 1200dp、TalkBack | 设置项 + `wm size` / `wm density` | 截图矩阵、对比度检查 |
| L10 发布 / 更新 | release 包、签名、覆盖安装、检查更新、APK 体积、无 DEBUGGABLE、隐私 | Gradle + GitHub Release | 安装日志、`dumpsys package`、页面截图 |

## 五、用例矩阵

| ID | 模块 | 重点用例 | 证据 |
| --- | --- | --- | --- |
| A | 启动 / 主壳 | 冷启动、缓存恢复、tab 切换、返回栈、进程死亡恢复、旋转 | 录屏、启动耗时、截图 |
| B | 首页 / 关注 / 热榜 / 日报 / 历史 | 刷新、分页、骨架屏、空 / 错 / 离线、缓存 + 横幅、屏蔽、类型开关、不感兴趣、撤销 | 截图、dump、日志 |
| C | 搜索 | 建议、结果、分类、受限用户、中文查询、deeplink | 截图、dump |
| D | 详情 | 回答 / 文章 / 想法 / 问题 / 用户 / 话题 / 视频；Markdown、公式、代码、表格、图片、视频；投票 / 收藏 / 分享 / 导出；回答切换 | 截图、导出文件实际内容 |
| E | 评论 | 分页、回复、点赞、段评、从评论进用户页再返回的上下文 | 截图、滚动位置 |
| F | 通知 / 私信 | 四类通知、未读、分页、轮询、发送（需授权） | 截图、接口日志 |
| G | 写作 | 回答 / 想法编辑器、草稿、发布（需授权） | 截图 |
| H | 收藏 / 历史 / 阅读播放 | 收藏夹、历史、TTS、播放队列、进度恢复 | 截图、音频状态 |
| I | 设置 | 每个入口可进、开关重启后保持、设置搜索、动态取色、字号、减少动效、更新、许可、关于 | 截图、prefs 前后对比 |
| J | 登录 / 账号 | 扫码、相机权限、退出、马甲切换 | 截图（不打印 Cookie） |
| K | 导出 / 分享 / 在电脑打开 | 文件落盘、长图非空白、剪贴板、Chrome 扩展收藏夹 | 实际文件、扩展页面截图 |
| L | 深链 | `https://www.zhihu.com/...`、`zhihu://...` 的 answer / article / question / people / topic / pin / search / comment | `am start` 日志、截图 |
| M | 显示 / 适配 | 明暗、动态色、字体、密度、横屏、分屏、600 / 839 / 840 / 1200dp、rail / 双栏 / 三栏 | 截图矩阵 |
| N | 无障碍 | 48dp 点击区、contentDescription、对比度、TalkBack 基本走查 | 截图、扫描结果 |
| O | 性能 | 冷 / 热启动、信息流滚动、文章长文滚动、120Hz、内存 | Macrobenchmark、gfxinfo、meminfo |
| P | 稳定性 | monkey 1 万事件、30 分钟 soak、断网 / 弱网、低内存 | 崩溃 / ANR、PSS |
| Q | 发布 / 更新 | release 构建、签名、覆盖安装、应用内检查更新、APK 体积、隐私 | 安装日志、版本页 |

## 六、动效专项

| 交互 | 预期 | 判定 |
| --- | --- | --- |
| 底栏 tab 点击 | ~200ms 原位 crossfade，无空间位移、无白屏 | 录屏抽帧，相邻帧 alpha 渐变、位置不变 |
| 底栏横滑 | 纯空间跟手，不淡化 | 帧位移连续，无 alpha 突变 |
| 页面 push / pop | 横向 spatial + 淡入淡出 | 已知窄屏 gate bug，本轮必须定论 |
| 卡片→文章共享元素 | 标题 `sharedBounds`、头像 `sharedElement`，文本不拉伸 | 帧图检查起终点与中间态 |
| 长文顶栏 enterAlways | 下滑收起、上滑展开、跟手 | 逐帧检查顶栏高度连续 |
| 底栏 auto-hide | 滑动隐藏 / 恢复，布局不跳 | 帧图检查底部内边距 |
| 下拉刷新 | 指示器跟手、松手回弹 | 录屏 |
| 对话框 / 底部弹层 | 0.9→1 放大、遮罩同步 | 帧图 |
| 列表增删 | 淡入 + 8dp 上移，移除有过渡 | 录屏 |
| 骨架呼吸 | 900ms、0.06→0.12 | 帧图 / 代码核对 |
| 评论回复回弹 | 过冲 spring 保留 | 录屏 |
| 减少动效 | `animator_duration_scale=0` 时 spatial 直接跳变，effects 保留 | A/B 录屏 |
| 图片淡入 | 三端 Coil crossfade 对称 | 录屏 |
| 旋转 / 分屏 / 进程恢复 | 不闪白、不丢上下文 | 录屏 + 截图 |
| 预测性返回（Android 13） | 系统返回手势预览正常 | 录屏；不支持则记录 |

## 七、显示与适配专项

| 维度 | 档位 |
| --- | --- |
| 主题 | 亮 / 暗 |
| 取色 | 默认 X 调色板 / 动态取色开 |
| 字体 | 1.0 / 1.3 / 2.0 |
| 显示尺寸 | 默认 / `wm size` 小 / 大；密度 440 / 360 / 280 |
| 方向 | 竖屏 / 横屏 / 分屏 / 小窗 |
| 宽度档 | 390 / 600 / 839 / 840 / 1200dp（`wm size` + `wm density` 模拟） |
| 系统栏 | 手势导航 / 三键 / 刘海挖孔 |
| 内容 | 长标题、长正文、超宽图、代码块、LaTeX、表格、emoji、视频 |

> `wm size/density` 只能验证布局与断点，不能替代真实平板 / 折叠屏的铰链与输入设备，这部分仍标阻塞。

## 八、执行批次

| 批次 | 内容 | 出口 |
| --- | --- | --- |
| B0 | 环境恢复：keystore、SDK 37、JDK 21、ASCII junction、账号备份、门禁、覆盖安装 | 能构建、能覆盖安装、登录态在 |
| B1 | 基线回归：L0 / L1 / L2 定向 + 20 条核心路径冒烟 + 首屏 / 滚动 / 动效基线 | 有基线数字和截图 |
| B2 | 验证债：E6 断网 / 真实错误 / 120Hz 掉帧、E7 六页明暗签核、M3 屏蔽链路、M7 断点 / 横屏、E13 窄屏转场定论、E8 审计 | 每项通过或明确阻塞 |
| B3 | 全量功能 / UI / 显示矩阵：矩阵 A–L | P0 / P1 清零或已修 |
| B4 | 动效 / 性能 / 稳定性：O / P + 第六节 | 动效表逐项判定、jank / 内存有数 |
| B5 | 显示 / 无障碍 / UX / 发布：M / N / Q + picky-user | 最终报告可签核 |

## 九、证据与判定

- 每条用例记录：环境（commit、变体、签名、系统版本、刷新率、字体 / 密度）、步骤、预期、实际、证据路径、状态（pass / fail / blocked / not-run）。
- 证据目录：`E:\Temp\opencode\zhihu-qa\<日期>\`，不进仓库。
- 缺陷分 P0–P3；P0 / P1 必须修复并补红→绿测试；P2 进 backlog；P3 记录。
- 不以“构建通过”“代码看起来对”作为设备验证证据；mock 证据和真机证据分开标注。

## 十、缺陷与开发闭环

1. P0 / P1 缺陷按模块修，先红后绿，补回归测试；修完重跑对应批次。
2. E8 UI 一致性：只修测试中发现的阻断项；完整 E8 排在 M6 之后。
3. E13 窄屏内容转场：修复候选已验证有效，属导航形态变更，需拍板后另立提交，并回归返回栈 / 听读 / 评论 pane / deeplink。
4. 剩余小项：launcher 图标、Markdown 无尺寸图片跳动、deeplink 回 tab 瞬时跳。
5. 测试收口后优先 M6 合规发版。

## 十一、M6 前置提醒

- 签名迁移：正式发版需自有 keystore，与当前设备 debug 身份不同，覆盖安装会失败。需要先决定沿用旧 key 还是换新 key + 一次卸载重装。
- API 36 执行面：M6 要升 targetSdk 36，当前真机 API 33，CI 有 API 36。测试阶段未装模拟器，M6 需补 API 36 设备或依赖 CI。
- 行为变更：edge-to-edge、预测性返回、大屏方向限制、通知权限、16KB page size 等需单独回归。
- 合规物料：CHANGELOG、隐私政策页、关于页、版本线 1.0.0、Release 产物与更新通道，与代码改动分开提交。

## 十二、执行记录

### 2026-12-05 / B0

- 设备：Redmi K40 / Android 13 / MIUI V816.0.10.0 / 1080×2400 / 120Hz 面板。
- 签名：本机 `debug.keystore` 备份后，恢复附件旧 keystore；证书 SHA-256 与已装包一致（`7B:AA:8F:10…`）。
- 账号：`run-as` 备份 `files/`、`shared_prefs/`、`databases/`（约 1.4MB）；覆盖安装后 `accounts[0].session.login=true`，登录态保留。
- 环境：SDK 37 + build-tools 37 + JDK 21；SDK 实体迁到 `E:\toolchains\android-sdk-pelvicfloor`，C 盘 junction 保留 `C:\android-sdk-pelvicfloor`；`~/.gradle` junction 到 `E:\toolchains\gradle-home`；仓库 ASCII junction `C:\work\zhihu-lite`。
- 构建：`assembleLiteDebug` 成功，15m48s。
- 门禁：4 个 shared ktlint source set + `:shared:jvmTest` + `:app:compileLiteDebugAndroidTestKotlin` 全绿，7m。
- 安装：`adb install -r` 成功；版本 `0.32.1 debug, dcfe041`；应用可启动，登录态保留。

### 2026-12-05 / B1

- 核心路径冒烟：主页、关注、日报、历史、账号、详情、搜索、外观设置、系统与更新、评论/划线片段均能打开，无崩溃。
- 断网：飞行模式启动显示「无法连接网络」+ 中文说明 + 重试 + 查看详情；恢复网络后重试可回到信息流。PASS。
- 更新检查：仓库当前无 release/tag，`/releases/latest` 404；系统页显示中文重试，历史页 Snackbar 漏出英文原文。见 `findings.md` Q-001。
- 动效：底栏 tab crossfade 抽帧未见连续 200ms 渐变（见 Q-004，待代码级确认）；窄屏 push/pop 仍为硬切（Q-005，已知）。
- E7 暗色：主页 / 关注 / 账号 / 外观 / 搜索 / 详情六页已抓；暗色层级、文字对比、卡片分组正常。热榜 tab 被用户设置隐藏，未纳入本次六页；需用户签核。
- M7：`wm size 1200x800` + `wm density 160` 下出现 96dp rail；打开详情后文章落在左侧 pane、右侧空白，未确认「列表 + 详情」双栏（见 Q-007，待真机/AVD 复核）。已恢复 `wm size reset`、`wm density reset` 与竖屏。
- 设备恢复：`ui_night_mode=1`、`animator_duration_scale=1`、`heads_up_notifications_enabled=1`、`airplane_mode_on=0`、`zen_mode=0`、`wm size/density` 已重置；最终安装 `0.32.1 debug, dcfe041`，账号 `login=true`。
- M3「不感兴趣」：卡片菜单生效，Snackbar 显示「已减少…的推荐」+ 撤销；因错过撤销窗口，用 B0 备份回滚 app 数据，确认未留下负反馈记录。
- 字体 1.3：主页与外观设置无裁切/重叠，已恢复 1.0。
- Macrobenchmark：测试 APK 签名已修；Gradle connected 任务会卸载 app 并被 MIUI 拦截，手动 instrumentation 又撞 `Trace` / `LazyKt` / `Intrinsics` 缺失与 `VerifyError`，本轮标阻塞（Q-007）。期间 app 曾被卸载，已从 B0 备份恢复。
- 清理：benchmark 测试 APK、`/sdcard/qa`、`/data/local/tmp` 备份 tar 已删除。
- 遗留：M3 屏蔽作者/内容、instrument 定向用例、无障碍、字体 2.0、M7 真机复核、Macrobenchmark 基础设施。
- 证据目录：`E:\Temp\opencode\zhihu-qa\20261205-113930\`。

### 2026-12-05 / 首帧与预取优化（开发轮）

- 问题：首页进回答先出摘要、全文到达时头像闪空；日报点击要先请求/解析目标，进入慢。
- 改动：
  - `ContentDetailCache` 并发合并；文章页改用 `getOrFetchContentDetail`。
  - 首页卡片点击预取详情；`Article` 路由携带赞同/评论数，首帧底栏不再从 0 跳。
  - 列表预填的头像/简介/badge 不重复赋值；标题/作者名仍以详情为准。
  - 日报目标按 storyId 缓存，首屏预取前 4 条目标并顺带预取正文；点击 loading；首屏骨架。
  - Question/Pin 详情接入同一缓存。
  - 内容过滤对已有 content/raw 的条目跳过详情请求，过滤请求限 2 并发。
- 验证：`assembleLiteDebug`、4 个 ktlint source set、`:shared:jvmTest`、androidTest 编译全绿。
- 设备观察（中间构建）：首页→回答首帧已有正文且头像不闪空；日报→文章约 300ms 进入页面。
- 未闭环：最终构建未装机复测（设备被用户占用）；内容过滤彻底去网络化需单独评审。

### 2026-12-06 / 1.0.0 P5 真机 instrument 全量

- 设备：Redmi K40 / Android 13 / MIUI V816 / 1080×2400 / 440dpi（横屏可用高度约 350dp）。
- 执行方式：`adb shell am instrument -w -r com.klsing.zhihu.lite.test/com.github.zly2006.zhihu.ZhihuInstrumentedTestRunner`，全量 90 条，结果 `OK (90 tests)`（约 3.5 分钟）。`connectedLiteDebugAndroidTest` 不可用：会重装并重置 `appops`，失败时还会卸载包清数据。
- MIUI 拦截：`MIUIOP(10021)` 默认 `ignore`，会 `Abort background activity starts` 导致 instrument 卡死；执行前必须 `adb shell appops set com.klsing.zhihu.lite 10021 allow`。
- MIUI 安装：`adb install` 返回 `INSTALL_FAILED_USER_RESTRICTED` 时，需在手机「USB 安装提示」点「继续安装」；实测有效坐标 `(310, 2255)`（`y=2288` 落在手势区无效）。
- 三条历史失败定性（均已修复，修复提交 `61a23d16`）：
  - `SystemBarsInstrumentedTest#darkThemeStatusBarIsEdgeToEdge`：mock 默认信息流路由按完整 URL 精确匹配，`include` 新增 `target.author.badge_v2` 后失配，`ZhihuMockApi` 返回 404，`showDebugErrorDialog` 弹窗遮住被测界面。改为按基础地址前缀匹配（覆盖 recommend / hot-lists / notifications recent / read_history / moments_v3 / moments / localhost）。`showDebugErrorDialog` 自 #334 起 release 也会弹原始 JSON + 「复制 curl」，属既有行为，1.0.0 不改。
  - `ReadingPlayerUiInstrumentedTest#outsideDetailPlayerCompactsForBackgroundGestureWithoutSwallowingNavigation`：Android 恒启用 `enableLandscapeListDetail`，搜索等页面走 `detailNavController`，主栈 `navEntry` 不变，原先只监听 `navEntry` 的收起逻辑不触发，手动展开的播放器停留展开态。`ZhihuMain` 改为同时监听 `detailEntry?.id`，恢复 #550「离开阅读页即收起」。
  - `ZhihuMainNavigationInstrumentedTest#questionOpenedFromArticleRemainsInLandscapeListPane`：双栏要求高度非 Compact（≥480dp）且宽 > 高，手机横屏高度不足以分栏，原用例必然退化成单栏。用例改为显式给出 1000×600dp 布局尺寸（与同类分栏用例一致），产品断点不放宽。
- 验证后：lite release（1.0.0 / 754 / `GIT_HASH=61a23d1`）重新覆盖安装；四连门禁 + `:shared:jvmTest` 全绿。

### 2026-12-06 / 1.0.0 P5 full 变体装机与隐私政策补正

- full 包（`com.klsing.zhihu`，1.0.0 / 754 / `GIT_HASH=d9ddc3b`）装机：MIUI 对首次安装新包名弹「USB 安装提示」，脚本轮询 `mCurrentFocus` 命中 `com.miui.permcenter.install.AdbInstallActivity` 后点「继续安装」（本次有效坐标 `(313, 2180)`）即成功；同包二次覆盖安装不再弹窗。
- 冒烟：冷启动进免责声明页 →「确认」→「先逛逛」进游客态；首页 403（D1 已知限制），账号页显示「1.0.0 release, d9ddc3b」，无 `FATAL`。
- 变体能力：full 的「推荐系统与内容过滤 → 管理屏蔽列表」出现 lite 没有的「NLP 智能屏蔽」tab，确认 `isBlocklistNlpSupported` 开关生效。
- 实测缺口：该页「Transformer 模型」首次加载会从 `huggingface.co` 下载 `text2vec-base-chinese` 的 `model_O4.onnx` 与 `tokenizer.json`，本机直连超时，状态显示「加载失败 / Connect timeout has expired」，应用无手动导入入口。该下载原本不在隐私政策「联网请求去向」里，已补为第 4 条（`PRIVACY.md` 与 App 内隐私政策页同步），CHANGELOG 与 1.0.0 release notes 写入已知限制。
- 证据：`build/release-1.0.0/qa-evidence/full-account-1.0.0.png`、`full-nlp-model-load-failed.png`、`privacy-policy-1.0.0-lite.png`。
- 复验：隐私政策改动后从 `d9ddc3bd` 重出 lite / full，两个包 manifest 校验到 `d9ddc3b`；lite 覆盖安装后隐私政策页第 4 条渲染正常。

### 2026-12-07 / 1.0.0 发版与更新通道

- 渠道：`KLsingDis/zhihu-lite`，tag `1.0.0` 指向 `main`，release id 471783226，标题「这也 1.0.0」，正文为 `docs/release-notes-1.0.0.md` 去掉一级标题与 `Full Changelog` 行（`0.32.2` 已无 tag，compare 链接会 404）。
- 附件：`qingyue-lite.apk` 4,102,228 字节（asset id 843732536）、`qingyue-full.apk` 44,316,469 字节（asset id 843732856），与本地包 SHA-256 一致。
- 匿名 API 复核（未带 token）：`releases/latest` → tag `1.0.0`、`draft=false`、`prerelease=false`；两个附件 `content_type` 均为 `application/vnd.android.package-archive`、`size` 与本地一致；`releases.atom` 已收录。
- 对照：发布前同一接口返回 `[]`，`tags` 也为空，网页端仅一个 `0.32.2` 残留草案——上次记录的「0.32.2 已发布」在当前仓库状态里不成立，已在 `docs/roadmap.md` 更正。
- 未验：应用内「检查更新」真机复核。设备 `2c322698` 执行时不在线（`adb devices` 为空），接回后需补：覆盖安装 lite release → 设置 → 系统与更新 → 检查更新，预期「已经是最新版本」；若要验正向命中，需装低版本包再看是否提示 1.0.0。


### 2026-12-09 / 1.1.0 合并门禁（本机，无设备）

- 合并：`feat/brand-simplify` 合入 `master`（`9b875514`），24 文件 / 54 处手工解冲突，整笔原子合并；全库冲突标记为 0。
- 版本：`gradle.properties` 的 `app.versionName=1.1.0` 单点派生，出包 `output-metadata.json` 实测 `versionCode 10100`、`versionName 1.1.0`；`bump-version.yml` 已删。
- 门禁：`assembleLiteDebug` 成功；`:app:assembleLiteDebugAndroidTest` 成功；`shared` 的 commonMain / androidMain / jvmMain / jvmTest 四组 ktlint 全绿；`:shared:jvmTest` 成功；`node tools/check_m3_imports.mjs` 报 33 files / 0 stale。
- 图标：APK 内 `res/mipmap-anydpi-v26/ic_launcher.xml`、`res/drawable-nodpi-v4/ic_launcher_foreground.png` 存在，`ic_launcher_monochrome.xml` 不存在，`res/` 无旧矢量 foreground；前景经 `ic_launcher_foreground_inset.xml` 等比缩进 6dp 进安全区。
- E8 收口：`CommentScreen` / `FollowScreen` / `HotListScreen` 接入 `AppScaffold`；28 处阶梯裸圆角换 token，4 处非阶梯值留档；文档矛盾回归核对通过。
- 未做（设备阻塞）：E7 六页亮暗 12 张重出、触觉四象限、sheet 拖拽、launcher 掩膜、覆盖安装、改造后的 inset 与圆角视觉核对；「检查更新」正向命中因线上无更高 Release 无法验证。均记入 `docs/roadmap.md` 阻塞项，不作 1.1.0 出口条件。（后于 12-12 final 构建补齐大部分，见下节。）

### 2026-12-12 / 1.1.0 真机验收（Xiaomi 2210132C / Android 16）

完整判定、六字段证据与缺口清单见 `docs/qa/1.1.0-device/REPORT.md`；本条只记可复用的方法与坑。

- 被测包以 final 重建为准：`qingyue-lite-final.apk` 4,246,925 B / SHA-256 `7E997842…440F`（基线 `master` @ `4fb72922`），`install -r` 后 firstInstallTime 保持 1.0.0 首装时间才算「覆盖」而非「重装」；旧 draft 包 `38dd9a38…54d00d` 与首轮证据已作废。
- 12 张截图判定用 `python docs/qa/tools/check_shots.py <dir>`（尺寸 / 亮度 / 暗亮一致性 / 去重），退出码 0 才算过；只数文件数量和体积不算证据。本轮页面集为「日报替换热榜」（默认底栏无热榜）。
- **触觉四象限的判定键**：MIUI 上必须用 `settings put system haptic_feedback_disable 0|1`；AOSP 键 `haptic_feedback_enabled=0` 实测**不**抑制 App 振动（有振动记录的反例已留档）。`dumpsys vibrator_manager` 是滚动历史，必须按测量时间窗过滤，并用窗口前后的同应用记录做负向控制。
- **横屏假故障**：MIUI 会反复把 `accelerometer_rotation` 改回 1 并转横屏；横屏时 `uiautomator dump` 返回 3312 字节空树、`screencap` 只剩黑底 + 图块。遇到「页面全黑、dump 空」先查 `dumpsys display | grep mCurrentOrientation`，不要记成 App 缺陷。
- 帧数据取 `dumpsys gfxinfo <pkg>` 的聚合行（`Total frames rendered` / `Janky frames: X (Y%)` / 分位数）；`framestats` 只保留最近约 120 帧，且同进程 `reset` 会连历史一起清，复测要「先 reset 再单次操作」。
- inset 数值判定：输入区元素底边到屏幕底的距离要扣掉系统手势条（本机 42px = 16dp），剩下的才是内边距；只看截图目测容易把「16dp 内边距」误判成「双倍留白」。
- 本轮已闭环（final 构建）：launcher 掩膜、双击点赞帧数据（13→14 后复原）、错误态断网负向控制（`airplane=1` + `ping` 失败 → 恢复网络重试成功）、系统侧设置复原、顶部下拉切上一个回答。
- 仍缺口：评论加载中态（冷启动与离线均走缓存，未捕获稳定骨架屏）、120fps 录屏（本机 `screenrecord` 无 `--fps`）；「上一条」id 精确往返不作为通过条件。
- 「检查更新」只能验到一半：1.1.0 已正式发布后，应用内点「检查更新」显示「已经是最新版本」（404 消失）；要验「发现新版本」必须降级到 1.0.0，但 `adb install -r -d` 与 `pm install -r -d` 都被系统以 `INSTALL_FAILED_VERSION_DOWNGRADE` 拒绝，未用 `pm uninstall -k` 绕过。

