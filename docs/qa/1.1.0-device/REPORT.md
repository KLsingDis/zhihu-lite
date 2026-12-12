# 1.1.0 真机验收报告（final 构建，2026-12-12）

> 本文件是本轮唯一入库的验收产物：纯文本、去标识。截图、dump、帧数据全部留在 `E:\Temp\opencode\zhihu-qa\20261212-1.1.0-final\`，不进仓库。
> 判定原则：装上了不等于视觉通过，文件存在不等于内容正确；做不了的写「未验」，不写通过。
> 旧 1.1.0 draft 的 APK（SHA-256 `38dd9a38…54d00d`）与 2026-12-11 首轮证据已作废；本报告只对 final 重建包负责。

## 一、被测对象与环境

| 项 | 值 |
| --- | --- |
| 应用 | `com.klsing.zhihu.lite`（这也 lite） |
| 被测包 | 本地重建 `qingyue-lite-final.apk`，4,246,925 B，SHA-256 `7E99784231FDF319588B436C3FFB0EF2C5B5D18403A58B37ED851CF5CAE8440F` |
| 构建基线 | `master` @ `4fb72922`，含 `5bd79045`（顶部下拉切换上一个回答） |
| 版本 | versionCode `10100` / versionName `1.1.0`；关于页显示 `1.1.0 release, 4fb7292`；非 DEBUGGABLE |
| 签名 | `~/.android/debug.keystore`，V3，证书 SHA-256 `7baa8f10…9428fab`；`apksigner verify` 通过，`zipalign -c -p 4` 退出码 0 |
| 设备 | Xiaomi 2210132C，Android 16（API 36），HyperOS；adb 序列号 `56ab…`（全串只在本地证据） |
| 显示 | 物理 1440×3200 / 覆盖 1080×2400 @ 420dpi；竖屏 0° |
| 登录态 | 已登录（报告中脱敏为「<用户昵称>」） |
| 证据根 | `E:\Temp\opencode\zhihu-qa\20261212-1.1.0-final\` |
| 发布状态 | 2026-12-12 20:07 已正式发布（`KLsingDis/zhihu-lite`，tag `1.1.0` → `4fb72922`，资产 `qingyue-lite.apk` 与本包 SHA-256 一致） |
| 计划 | 同目录 `plan.md`（S0–S12） |

## 二、结论总表

| 出口 | 结论 | 一句话依据 |
| --- | --- | --- |
| S0 基线快照 | **通过** | 夜间、亮度、触觉、旋转、动画缩放、分辨率逐项落 `S0-snapshot.txt` |
| S1 签名与包校验 | **通过** | SHA-256 与本地包一致；V3 证书链与 1.0.0 同身份；`zipalign` 通过 |
| S2 覆盖安装与数据保留 | **通过** | `install -r` → `Success`；versionCode 10100；firstInstallTime 未变、lastUpdateTime 变新；登录态保留 |
| S3 E7 十二张（页面集 A） | **通过** | `check_shots.py` 退出码 0；12 张 1080×2400；每张竖屏、无输入法、无弹窗；六组配对中五组文本完全一致 |
| S4 输入栏 inset + sheet | **通过** | 输入栏距屏底 84px=32dp（手势条 16dp + 内边距 16dp）；sheet 上滑为内容滚动、下滑可关闭、圆角约 20dp |
| S5 评论四态 | **部分通过** | 正常 / 空 / 错误三态与断网恢复闭环；**加载中态未取证**；离线进入评论页会出现带原始异常文本的 snackbar（既有代码路径） |
| S6 触觉 2×2 | **通过** | 四象限与预期矩阵一致；另留 AOSP 键反例与两次最终开启复跑 |
| S7 帧数据 | **通过** | 滚动 / 下拉刷新 / 双击点赞均无 >33ms 长帧；点赞 13→14 后已复原为 13 |
| S8 launcher 掩膜 | **通过** | 桌面截图 + 图标 bounds 裁剪：squircle 掩膜下蓝底铺满、白狐居中，无方角/白边/裁切 |
| S9 顶部下拉切上一个回答 | **行为通过，id 精确往返未宣称** | 13 赞同回答 → 底部上滑到 7 赞同回答 → 顶部下拉回到 13 赞同回答 |
| S10 系统复原 | **通过** | 旋转、触觉、动画缩放、飞行模式、Wi‑Fi 逐项回到目标值；夜间与分辨率维持既有基线 |
| S12「检查更新」 | **部分通过** | 应用内已能匿名判定「已经是最新版本」（404 消失）；「发现新版本 → 下载 → 安装」因系统拒绝降级未验 |

## 三、S0 基线快照 — 通过

`S0-snapshot.txt` 记录（被测包安装前）：

- 夜间模式 `yes`（用机基线，未改动）；亮度 `37` / 模式 `1`；字体缩放 `1.0`。
- `haptic_feedback_enabled=1`、`haptic_feedback_disable=0`；三档动画缩放为默认 `1`（S10 复核）。
- `accelerometer_rotation=0`、`user_rotation=0`、`rotation=lock 0`；覆盖分辨率 1080×2400 @ 420dpi。
- 飞行模式关闭，已登录前台为 `MainActivity`。

## 四、S1/S2 覆盖安装与数据保留 — 通过

1. **命令**
   ```powershell
   & $ADB install -r "$EV\qingyue-lite-final.apk"
   & $ADB shell dumpsys package com.klsing.zhihu.lite
   ```
2. **原始输出**：`S2-install.txt`（`Performing Streamed Install` / `Success`）、`S2-post-install.txt`、`S2-pkg-flags.txt`。
   - 安装后 `versionCode=10100` / `versionName=1.1.0`。
   - `lastUpdateTime=2026-12-12 19:17:59`；实际用户记录 `firstInstallTime=2026-12-10 01:11:56` 未变（同段另有一条 1970 占位记录，未参与判定）。
   - `flags` 中**没有** `DEBUGGABLE`；签名版本 3；登录态保留。
3. **判据**：`Success`；versionCode 精确 10100；firstInstallTime 保持 1.0.0 首装时间；lastUpdateTime 变新；非 DEBUGGABLE；登录态不掉。
4. **负向控制**：卸载重装会把 firstInstallTime 变成当天 —— 未发生；安装未生效则 versionCode / lastUpdateTime 不变 —— 两者均已变化且版本号精确匹配。
5. **反例说明**：同版本号的任意 1.1.0 构建也能满足上述字段，因此另以包 SHA-256 与待发布资产逐字节比对（`7E997842…440F`，4,246,925 B）排除。

## 五、S3 E7 十二张亮暗 — 通过（页面集 A）

1. **页面集（裁决 A）**：`01/07 首页`、`02/08 关注`、`03/09 日报`、`04/10 搜索`、`05/11 设置`、`06/12 详情`；热榜不参与判定。
2. **命令**
   ```powershell
   & $ADB shell cmd uimode night yes|no
   pwsh -File shot.ps1 -Name 01-home-light -Dir $EV\e7
   python docs/qa/tools/check_shots.py "$EV\e7"
   ```
3. **原始输出**：`e7/` 下 12 张 PNG + `e7/log.txt`；判定器 `OK 12 张全通过（尺寸/亮度/暗亮一致性/去重判定）`，`exit=0`。
   - 每张截图前断言：`mCurrentOrientation=0`、`mInputShown=false`、`popup=False`、`dialog=False`。
   - 搜索页暗色曾拍到输入法弹出的一帧，已隐藏输入法后重拍；最终入库的 `10-search-dark.png` 为 `mInputShown=false`。
4. **配对指纹**：`S3-pair-fingerprint.txt` 六组中五组 `same=True`（关注 / 日报 / 搜索 / 设置 / 详情）；首页仅差「14/15 分钟前更新」相对时间文案，页面主体一致。
5. **判据**：`check_shots.py` 的 `EXPECTED` 与页面集 A 同步（含 `03-daily-*`、`09-daily-*`）；校验尺寸、暗色亮度上限、亮色近黑占比、近似纯色判废、SHA-256 去重；退出码 0。
6. **负向控制**：脚本对缺图、多图、命名不符、重复图直接报错；本轮曾拍出「日报沿用关注页」的废图，被去重判定拦下后重拍。

## 六、S4 输入栏 inset 与 sheet — 通过

### 6.1 输入栏 inset（数值判定）

1. **命令**：`uiautomator dump` 取评论页输入区元素 bounds；同一时刻读 `dumpsys window` 导航栏 frame。
2. **原始输出**：`txt/S5-inset.txt`、`txt/navbar-probe.txt`。
   - 最低可点输入区元素底边 `y=2316`；屏幕高 `2400`。
   - 导航栏 frame `[0,2358][1080,2400]`，bottom inset `42`（16dp）；`navigation_mode=2`（手势）。
3. **判据与计算**：输入栏距屏幕底 `2400 − 2316 = 84px = 32dp`；其中 16dp 为系统手势区，16dp 为输入栏自身内边距 → 不重叠、无双倍留白。
4. **反例说明**：若系统手势区实际不是 42px，余量会随之变化；同一时段同一窗口底边为 2358，与该假设一致，且 `dumpsys window` 已单独存档。

### 6.2 Sheet 行为

1. **命令**：文章「更多选项」打开 sheet → `input swipe` 上滑 / 下滑 → 每步 `uiautomator dump` + 截图。
2. **原始输出**：`txt/S4-sheet-hashes.txt`、`txt/S4-sheet-scroll-diff.txt`。
   - `sheet1` 与 `sheet1b` 字节级相同（`6FED3CFB…EE206`），说明打开态稳定。
   - 上滑后首项「总结本篇」由 `y=610` 移到 `y=316`，列表整体上移 294px；再上滑一次仅差 1px（`sheet2-up` vs `sheet3-up2`），**没有越界或无限滚动**。
   - 下滑一次后回到文章详情结构，sheet 关闭。
3. **圆角与配色**：`txt/S4-sheet-corners.txt` 显示圆角过渡带 48–56px（约 18–21dp，按 420dpi），sheet 面色 `#191D22`，外层 `#090A0D`；`e8/S4-sheet-*.png` 为截图。
4. **判据**：上滑只滚动内容不越界；下滑可关闭；圆角可见；sheet 不顶满全屏。
5. **负向控制**：若手势未被注入，dump 不会出现 294px 的一致位移，也不会在第二次上滑后停住；实测两次都发生了变化且第二次仅 1px，排除「没注入」。

## 七、S5 评论四态 — 部分通过

| 态 | 结论 | 证据 |
| --- | --- | --- |
| 正常 | 通过 | `e8/S5-comment-normal.png`（39,037 B）+ `xml/S5-comment-normal.xml`（10 条文本含评论正文） |
| 空 | 通过 | `e8/S5-comment-empty.png`（11,577 B）+ `xml/S5-comment-empty.xml`（「还没有评论」） |
| 错误 | 通过 | `e8/S5-comment-error.png`（14,471 B）+ `xml/S5-comment-error.xml`（「无法加载评论 / 请检查 Wi-Fi 或移动网络是否已连接，然后重试 / 重试 / 查看详情」） |
| 加载中 | **未验** | 冷启动与离线打开均走缓存，连拍未捕获稳定骨架屏；不放宽判据 |

- **断网负向控制**：`S5-offline-proof.txt` 记录 `airplane=1`、`Active default network: none`、`ping: unknown host www.zhihu.com`；此时错误态渲染正确，点「重试」仍为错误态（`txt/S5-comment-error-retry.txt`）。
- **恢复**：`S5-online-proof.txt` 记录 `airplane=0`、`Active default network: 491`、`ping` 2/2 成功；再点「重试」加载出评论（`txt/S5-comment-recovered.txt`、`e8/S5-comment-recovered.png` 41,986 B）。
- **已知问题（既有代码路径）**：从问题页在断网状态直接点评论入口，会先进入错误态并弹出 snackbar：`加载失败: Unable to resolve host "www.zhihu.com": No address assoc...`（`e8/S5-loading-spinner-1.png`）。来源为 `QuestionScreen.kt:225` 的 `showShortMessage("加载失败: ${e.message}")`，把原始异常文本暴露给用户；本轮未改动，登记为已知问题。
- **判据**：正常 / 空 / 错误三态文案与入口齐全；断网时错误态可复现、恢复网络后可重试成功；加载中态单列未验。

## 八、S6 触觉 2×2 — 通过

系统层以 MIUI 真实键 `settings get/put system haptic_feedback_disable 0|1` 为准；App 层为「外观与阅读体验 → 触感反馈」。触发动作统一为设置页「搜索界面显示热搜」开关连点两次（净状态不变），测量窗口内只取 `com.klsing.zhihu.lite (uid=10310)` 的 `dumpsys vibrator_manager` 记录。

| 组 | 系统 | App | 窗口 | 结果 | 证据 |
| --- | --- | --- | --- | --- | --- |
| A | 开（`disable=0`） | 开 | 19:33:59–19:34:04 | **2 次真实播放**：90ms、90ms，均有 `start` | `txt/S6-A-sys0-appon.txt` |
| B | 开 | 关 | 19:34:19–19:34:23 | **0 次** | `txt/S6-B-sys0-appoff.txt` |
| C | 关（`disable=1`） | 开 | 19:34:38–19:34:42 | **2 次请求但被系统丢弃**：duration 2ms / 0ms，均无 `start` | `txt/S6-C-sys1-appon.txt` |
| D | 关 | 关 | 19:35:03–19:35:07 | **0 次** | `txt/S6-D-sys1-appoff.txt` |
| A2 | 开 | 开（复原后复跑） | 19:35:44–19:35:48 | **2 次真实播放**：90ms、91ms | `txt/S6-A2-final-on.txt` |

- **判据**：只有「系统开 + App 开」应真实播放；「系统关」时 App 请求存在但系统不执行，也应视为符合预期；「App 关」时不应有请求。
- **负向控制**：每份 dump 的窗口前后都有本应用记录，证明「窗口内 0 次」不是 dump 失败或 uid 过滤错误。
- **反例留档（重要）**：AOSP 键 `haptic_feedback_enabled=0` 在 MIUI 上**不**抑制 App 振动（首轮 `S6-C` / `S6-C2` 有记录），不是 App 缺陷，是判定键选错；本轮最终以 `haptic_feedback_disable` 为准。
- **最终状态**：系统触觉恢复为 `haptic_feedback_enabled=1`、`haptic_feedback_disable=0`；App「触感反馈」为开（19:35 实测 `checked=true`）。
- **未验**：不评价手感（用户另立「触感设置重做」任务）。

## 九、S7 帧数据 — 通过

### 9.1 首页滚动 A / B

| 轮次 | gfxinfo | framestats（约 120 帧窗口） | >33ms |
| --- | --- | --- | --- |
| A | 388 帧，Janky 1（0.26%），P50 5 / P90 5 / P95 8 / P99 15ms | min 2.84 / p50 3.46 / p90 5.13 / p99 15.15 / **max 16.93ms** | **0** |
| B | 448 帧，Janky 1（0.22%），P50 5 / P90 5 / P95 6 / P99 22ms | min 2.92 / p50 3.41 / p90 3.92 / p99 5.38 / **max 6.72ms** | **0** |

- 证据：`txt/S7-scroll-gfxinfo.txt`、`txt/S7-scroll-framestats-summary.txt`、`txt/S7-scroll2-gfxinfo.txt`、`txt/S7-scroll2-framestats-summary.txt`。
- 判据：无单帧 >33ms；两轮均满足。

### 9.2 下拉刷新

- 494 帧，Janky 1（0.20%），P50 5 / P90 8 / P95 15 / P99 16ms。
- framestats 119 帧：min 2.4 / p50 4.09 / p90 15.83 / p99 16.74 / **max 22.37ms**；>16.67ms 有 2 帧，**>33ms 为 0**。
- 刷新确实更换了内容：`e8/S7-refresh-inflight.png` 与刷新后截图对比可见列表变化。
- 证据：`txt/S7-refresh-gfxinfo.txt`、`txt/S7-refresh-framestats-summary.txt`。

### 9.3 双击点赞

- 双击正文 `(540,1000)` 生效，赞同数 13 → 14（`xml/like-after4.xml`）。
- 120 帧，Janky 1（0.83%），P99 16ms；framestats 60 帧：p50 3.8 / p90 4.98 / p99 16.81 / **max 16.81ms**，>33ms 为 0。
- **复原**：`input tap 154 2248` 后赞同数回到 13，`vote-desc=赞同 selected=false`（`xml/like-restored.xml`、`txt/S7-like-restored.txt`）。
- 证据：`txt/S7-like-gfxinfo.txt`、`txt/S7-like-framestats-summary.txt`。
- 说明：本机 `screenrecord` 不支持 `--fps`，120fps 微动效录屏不可得；本轮以 framestats 单帧极值代替。

## 十、S8 launcher 掩膜 — 通过

- 桌面截图 `e8/S8-launcher-home.png`（1080×2400）；应用节点 `text=这也`、`bounds=[33,285][236,490]`（`txt/S8-icon-node.txt`）。
- 按 bounds 裁剪 `e8/S8-icon-crop.png`：squircle 掩膜下蓝底完全铺满，白狐前景居中，无方角、无白/黑边、无裁切；`e8/S8-icon-row1.png` 为同排上下文。
- 判定：PASS（`txt/S8-result.txt`）。与 12-04 签核结论一致，本轮在 final 构建上重新取证。

## 十一、S9 顶部下拉切上一个回答 — 行为通过

- 实现：`ArticleAnswerNavigationState.navigateToPrevious()` 固定 `VERTICAL_PREVIOUS`，`ArticleScreen` 接回 `previousAnswer` / `onNavigatePrevious`；与底部上滑 `navigateToNext()` 对称（阈值 `TRIGGER_THRESHOLD_DP=80`、`MAX_OVERSCROLL_DP=200`、`DAMPING_FACTOR=1.2`）。
- 真机序列：
  1. 回答 A（13 赞同，footer「发布于 2026-12-10 23:00:49 / IP 属地：北京」）→ 滚动到底 → 底部上滑 → 回答 B（7 赞同）。
  2. 回答 B 滚到顶 → 顶部下拉（`input swipe 540 430 540 1500 450`）→ 回到回答 A，底栏赞同数恢复为 13。
- 证据：`e8/S9-ans1.png`、`e8/S9-ans2.png`、`e8/S9-ansB-top.png`、`e8/S9-ansA-back.png`、`xml/S9-*.xml`、`txt/S9-result.txt`。
- **设计说明**：从信息流直接打开的第一条回答没有 `previousAnswer`，顶部下拉不会切换，属预期行为；双向能力通过「先下一条、再顶部下拉」验证。
- **未宣称**：「上一条」的精确 id 往返未做断言；知乎默认排序在服务端不保证相邻关系，本轮只证明「切换到另一条回答且可返回前一条」。
- 测试期间 19:46 有一次来电横幅，已用状态栏滑动清除；中断了一次 dump，不影响导航证据。

## 十二、S10 系统复原 — 通过

`S10-final-snapshot.txt`（2026-12-12 19:50:33）与 `txt/S10-result.txt`：

| 项 | 最终值 |
| --- | --- |
| 夜间模式 | `yes`（既有基线，未改动） |
| 飞行模式 / Wi‑Fi | `airplane_mode_on=0`、`wifi_on=1`（已恢复） |
| 系统触觉 | `haptic_feedback_enabled=1`、`haptic_feedback_disable=0` |
| 亮度 | `37` / 模式 `1`（未改动） |
| 动画缩放 | animator / transition / window 均为 `1` |
| 旋转 | `accelerometer_rotation=1`、`user_rotation=0`、`cmd window user-rotation free` |
| 显示 | `ROTATION_0`；覆盖 1080×2400 @ 420dpi（既有 override，未改动） |
| App | 触感反馈开；已装 `1.1.0 / 10100`；退回答页回主页 tab |

## 十三、S12「检查更新」— 部分通过

1. **完整链路的前置条件**：要验证「发现新版本」，设备上必须是 1.0.0。
2. **降级尝试（失败）**：1.0.0 draft 资产 `qingyue-lite.apk`（4,102,228 B，SHA-256 `fedac06b…d7037`）；`adb install -r -d` 与 `adb shell pm install -r -d` 均返回
   `Failure [INSTALL_FAILED_VERSION_DOWNGRADE: Downgrade detected: Update version code 754 is older than current 10100]`。
   MIUI / Android 16 上 `-d` 不生效。未用 `pm uninstall -k` 绕过：会重置首次安装时间并承担数据风险，留给用户决定。
3. **替代验证（通过）**：在已装 1.1.0 上走「账号 → 系统与更新 → 检查更新」，按钮文案由「检查更新」变为「已经是最新版本」（`txt/s12-3-nodes.txt` → `txt/s12-4-nodes.txt`，`e8/S12-check-update.png`）。对照 2026-12-04 同入口在 draft 状态下弹 404 snackbar。
4. **判定**：发布通道匿名可达，404 根因（三个 Release 全是 draft）已消除；「发现新版本 → 下载 → 安装」单列未验。
5. **证据**：`txt/S12-check-update.txt`、`xml/s12-1.xml`～`s12-4.xml`。

## 十四、未验 / 缺口清单

| 项 | 原因 | 补做条件 |
| --- | --- | --- |
| 评论页加载中态 | 冷启动与离线均走缓存，未捕获稳定骨架屏 | 用限速代理或清缓存后冷启动连拍 |
| 120fps 微动效录屏 | 本机 `screenrecord` 无 `--fps` | 换支持该参数的工具链或设备 |
| 「上一条回答」id 精确往返 | 默认排序不保证相邻；本轮只做行为验证 | 固定排序下复测并记录回答 id |
| 「检查更新」完整链路（发现新版本 → 下载 → 安装） | 降级被系统拦截：`adb install -r -d` / `pm install -r -d` 均返回 `INSTALL_FAILED_VERSION_DOWNGRADE`（754 < 10100），无法在保留数据的前提下降级到 1.0.0 | 在允许降级的设备上复测，或接受 `pm uninstall -k` 后装 1.0.0 并走完链路 |
| 评论入口断网 snackbar 原始异常文案 | 既有 `QuestionScreen.kt:225` 路径，本轮未改 | 后续统一走 `UserFacingError`，原始异常只进「查看详情」 |
| 触感手感评价 | 用户另立「触感设置重做」任务 | 不在本报告范围 |
| 第二人独立复核 | 执行与复核为同一工作流的不同会话，无第二个人 | 需要时安排他人按证据文件复跑 |

## 十五、去标识与仓库边界

- 入库内容：本文件 + `docs/roadmap.md` / `docs/release-notes-1.1.0.md` 同步段落；**不含截图、dump、日志、账号信息**。
- 设备序列号：报告中截断为 `56ab…`，全串只在本地证据文件。
- 账号昵称：报告统一写「<用户昵称>」；回答作者名不入库，只保留赞同数与判定所需的页面结构。
- 本地证据目录含评论作者昵称与头像，不随仓库分发。

## 十六、复核说明

- 设备侧操作、截图与帧采集在同一执行会话完成；本报告由后续会话按证据文件重读，并独立复跑 `check_shots.py`（`exit=0`）与帧统计。
- **没有第二个人作为复核者**；「执行者与复核者不是同一次会话」只满足到「不同会话」，不满足「不同人」。这一点不掩盖。
- 本轮所有「通过」均可由 `E:\` 下文件复现；所有无法复现的（触感手感、加载中瞬态、检查更新完整链路）已列入第十四节。
