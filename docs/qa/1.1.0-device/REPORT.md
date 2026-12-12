# 1.1.0 真机验收报告（2026-12-11 ~ 2026-12-12）

> 本文件是本轮唯一入库的验收产物：纯文本、去标识。截图、dump、帧数据全部留在 `E:\Temp\opencode\zhihu-qa\20261211-1.1.0\`，不进仓库。
> 判定原则：装上了不等于视觉通过，文件存在不等于内容正确；做不了的写「未验」，不写通过。

## 一、被测对象与环境

| 项 | 值 |
| --- | --- |
| 应用 | `com.klsing.zhihu.lite`（知乎轻阅 lite） |
| 被测包 | GitHub Release `1.1.0` 的 `qingyue-lite.apk`，4,229,746 B，SHA-256 `38dd9a38…54d00d` |
| 版本 | versionCode `10100` / versionName `1.1.0`；设备内「关于」显示 `1.1.0 debug, 27679e5` |
| 设备 | Xiaomi 2210132C，Android 16（API 36），HyperOS；adb 序列号 `56ab…`（全串见证据文件） |
| 显示 | 物理 1440×3200 / 覆盖 1080×2400 @ 420dpi；竖屏锁定 0° |
| 登录态 | 已登录（昵称在报告中脱敏为「<用户昵称>」） |
| 构建 | 本轮未重新构建，被测包即发布资产 |
| 证据根 | `E:\Temp\opencode\zhihu-qa\20261211-1.1.0\` |
| 计划 | `docs/qa/1.1.0-device-resume-plan.md`（O1–O7 / S0–S9） |

## 二、结论总表

| 出口 | 结论 | 一句话依据 |
| --- | --- | --- |
| O1 覆盖安装与数据保留 | **通过** | `install -r` → `Success`；versionCode 10100；firstInstallTime 未变、lastUpdateTime 变新；登录态与「强制单栏」标记都在 |
| O2 E7 十二张 | **通过（页面集 A）** | `check_shots.py` 退出码 0；12 张 1080×2400；同页亮暗首 3 条文本一致 |
| O3 E8 三项 | **部分通过** | 评论三态 + inset + sheet 通过；**加载中态未取证**，错误态缺断网负向控制存档 |
| O4 触觉 2×2 | **通过** | 四象限按矩阵命中/不命中；反例（AOSP 键不生效）留档 |
| O5 launcher 掩膜 | **未验** | 1.1.0 构建上未重拍；12-04 签核基于旧构建，不挪用 |
| O6 帧数据 | **部分通过** | 滚动 934 帧 Janky 0.21%、刷新 442 帧 Janky 0%；但存在 1 个 123.7ms 长帧，未达「无单帧 >100ms」；双击点赞未取证 |
| O7 复原与归档 | **部分通过** | 归档与仓库边界合规；App 内两项已复原；**系统侧复原因设备掉线未执行** |
| 附加：顶部下拉切上一个回答（`5bd79045`） | **行为通过，顺序一致性未验** | 三次触发均切换到另一条回答；`695 → 751` 未回到先前的 3006，无法复测 |
| 附加：底栏实心底（`82ad40ed`） | **通过（像素）** | 暗色底栏 `#111417`、亮色 `#ECEEF4`；autoHide 隐藏后同色无残留条 |
| 「检查更新」正向命中 | **未验（已裁决不做）** | 需发一个更高版本 Release 污染更新通道，代价大于价值 |

## 三、O1 覆盖安装与数据保留 — 通过

1. **命令原文**
   ```powershell
   & $ADB install -r "$EV\qingyue-lite.apk"
   & $ADB shell dumpsys package com.klsing.zhihu.lite | Select-String 'versionCode|versionName|firstInstallTime|lastUpdateTime'
   ```
2. **原始输出**：`S2-install.txt`（`Performing Streamed Install` / `Success`，`$LASTEXITCODE=0`）、`S2-pre-install.txt`、`S2-post-install.txt`、`S2-login-check.txt`、`S1-marker-on.png`、`S1-marker-persist.png`、`S2-after-upgrade.png`。
   - 安装前：`lastUpdateTime=2026-12-11 13:18:21`。
   - 安装后：`lastUpdateTime=2026-12-11 22:21:15`，`firstInstallTime=2026-12-10 01:11:56` 未变，`versionCode=10100` / `versionName=1.1.0`。
   - 登录态：`S2-login-check.txt` 首段为昵称与「查看收藏夹 / 查看关注订阅」，未掉登录。
   - 持久标记：`S1-marker-on.png` 打开「强制单栏」→ `am force-stop` → 重启后 `S1-marker-persist.png` 仍为开。
3. **判据**：`Success` 且退出码 0；versionCode 精确 `10100`；firstInstallTime 保持 1.0.0 首装时间；lastUpdateTime 变新；登录态与「强制单栏」标记同时保留。
4. **负向控制**：若是卸载重装，firstInstallTime 会变成当天 —— 未发生；若是安装未生效，versionCode/lastUpdateTime 不变 —— 实测变新且版本号精确匹配，空输出判失败。
5. **反例说明**：同版本号的其他 1.1.0 构建覆盖安装也会保留 firstInstallTime。本轮用被测包 SHA-256 与发布资产逐字节比对（`38dd9a38…54d00d`，本地 `qingyue-lite.apk` 同 4,229,746 B）排除。
6. **执行/复核**：设备侧执行于 12-11 22:21（同一执行者会话）；本报告会话按 `S2-*.txt` 原文重读复核，非独立人工复核（见 §十三）。

## 四、O2 E7 六页亮暗 12 张 — 通过（页面集 A）

1. **命令原文**
   ```powershell
   & $ADB shell cmd uimode night yes|no
   pwsh -File shot.ps1 -Name 01-home-light -Dir $EV\e7
   python docs/qa/tools/check_shots.py "$EV\e7"
   ```
2. **原始输出**：`e7/` 下 12 张 PNG（286,565 ~ 1,068,699 B）+ `e7/log.txt`；判定器本次复跑输出 `OK 12 张全通过（尺寸/亮度/暗亮一致性/去重判定）`，`exit=0`。
   - 页面集（裁决 A）：`01/07 首页`、`02/08 关注`、`03/09 日报`、`04/10 搜索`、`05/11 设置`、`06/12 详情`；热榜按裁决不进判定。
   - 每张截图前断言（`log.txt` 逐行）：`mCurrentOrientation=0`、`mInputShown=false`、`popup=False`、`dialog=False`。
   - 配对指纹：同一页亮/暗 dump 的前 3 条文本逐条一致（首页 / 关注 / 日报 / 搜索 / 设置 / 详情六组全一致）。
3. **判据**：`check_shots.py` 的 `EXPECTED` 与页面集 A 同步（含 `03-daily-*`、`09-daily-*`），校验尺寸 1080×2400、暗色平均亮度上限、亮色近黑占比上限、近似纯色判废、SHA-256 去重；退出码 0。
4. **负向控制**：脚本对缺图、多图、命名不符、重复图直接报错；本轮曾拍出「日报沿用关注页」的废图（同一 SHA），被去重判定拦下后重拍。
5. **反例说明**：尺寸/亮度判定无法证明页面内容正确，故另取配对文本指纹；指纹只覆盖首屏前 3 条，长页下半部分不在证据内。
6. **执行/复核**：截图执行 12-11 深夜；判定脚本于 12-12 由本报告会话独立复跑。

## 五、O3 E8 三项 — 部分通过

### 5.1 评论页四态

| 态 | 结论 | 证据 |
| --- | --- | --- |
| 正常 | 通过 | `e8/S5-comment-normal.png` + `S5-comment-normal.xml`（10 条文本含评论正文） |
| 空 | 通过 | `e8/S5-comment-empty.png` + `S5-comment-empty.xml`（「暂无评论」） |
| 错误 | 渲染通过，负向控制未存档 | `e8/S5-comment-error.png` + `S5-comment-error.xml`（「无法加载评论 / 请检查 Wi-Fi 或移动网络是否已连接，然后重试 / 重试 / 查看详情」） |
| 加载中 | **未验** | `e8/S5-loading-*.png` 连拍到的均为已加载或骨架同一帧，拿不到稳定瞬态；不放宽判据 |

- **错误态说明**：错误文案与重试/详情入口渲染正确；但当时「确实断网」的负向控制（`Active default network=none`、`ping` 失败）输出未落文件，因此只记「渲染通过」，不宣称「断网错误态已闭环」。

### 5.2 输入栏 inset（数值判定）

1. **命令**：`uiautomator dump` 取评论页输入区元素 bounds；屏幕 1080×2400。
2. **原始输出**：`S5-comment-normal.xml` —— 输入区最低可点元素（账号选择器）底边 `y=2316`；屏幕底边 `2400`。
3. **判据**：输入区与系统手势条（42px = 16dp）不重叠，且不出现双倍留白；间距应为 16dp 量级。
4. **计算**：`2400 − 2316 = 84px = 32dp`；其中 16dp 为手势条，16dp 为输入栏自身内边距 → 不重叠、无双倍留白。
5. **反例说明**：评论页 dump 根节点为全屏（`[0,0][1080,2400]`），若系统手势条实际高度不是 42px，余量会随之变化；同一时段另一页 dump 的窗口底边为 2358（差 42px），与该假设一致。
6. **缺口**：评论页同一时刻的 `dumpsys window` 帧未单独存档。

### 5.3 Sheet 行为

1. **命令**：进入回答「更多选项」sheet → `input swipe` 下滑 / 上滑 → 每步 `uiautomator dump`。
2. **原始输出**：`S5-sheet-before-swipe-up.xml` 与 `S5-sheet-after-swipe-up.xml` SHA-256 完全相同（`f7a6fc4a…92c1f6`）；`S5-sheet-after-swipe-down.xml`（17,684 B）回到文章详情结构；`e8/S5-sheet-corner.png` 为圆角局部像素。
3. **判据**：上滑不越界（结构无变化）、下滑可关闭（回到详情页）、圆角可见、渲染高度不顶满。
4. **负向控制**：若上滑真的越界，dump 会出现新增节点或 bounds 变化；实测两次 dump 字节级相同。
5. **反例说明**：字节相同也可能是「手势未被注入」。同批次下滑手势确实改变了页面（回到文章），说明注入有效。
6. **缺口**：全仓业务 sheet 均为 `skipPartiallyExpanded = true`，**无半展态**，本轮不验半展；「高度不顶满」只有截图局部（`S5-sheet-corner.png`），未做逐屏人工签核。

## 六、O4 触觉 2×2 — 通过

系统层以 MIUI 真实键 `settings get/put system haptic_feedback_disable 0|1` 为准；App 层为「外观与阅读体验 → 触感反馈」。触发动作统一为设置页开关切换（`SettingItem` ToggleOn/ToggleOff），测量窗口内只取 `com.klsing.zhihu.lite (uid=10310)` 的 `dumpsys vibrator_manager` 记录。

| 组 | 系统 | App | 测量窗口 | 结果 | 证据 |
| --- | --- | --- | --- | --- | --- |
| A | 开（`disable=0`） | 开 | 13:15:5x | **有记录** 13:15:53.422 `TEXTURE_TICK` | `S6-A2-sys1-appon.txt`（另有 12-11 21:36 起 63 条） |
| B | 开 | 关 | 13:08:40–13:08:45（三次切换） | **无记录**（窗口内为空，前一条为 13:06:17） | `S6-B-sys1-appoff.txt` |
| C | 关（`disable=1`） | 开 | 13:11:37–13:11:40 | **无记录**（前一条为 13:11:12） | `S6-C3-sysdisable1-appon.txt` |
| D | 关 | 关 | 13:14:00–13:14:05 | **无记录**（前一条为 13:13:39） | `S6-D-sys0-appoff.txt` |

- **判据**：只有「系统开 + App 开」不命中才算真缺陷；本轮四格与预期矩阵一致。
- **负向控制**：同一份 dump 内窗口前后都有本应用记录（13:13:39、13:15:53 等），证明「窗口内无记录」不是 dump 失败或 uid 过滤错误。
- **反例说明（重要）**：AOSP 键 `haptic_feedback_enabled=0` 在 MIUI 上**不**抑制 App 振动 —— `S6-C-sys0-appon.txt`（13:09:51.070）与 `S6-C2-sys0-appon-restart.txt`（13:11:10.646）都有记录。这不是 App 缺陷，是判定键选错；本轮最终以 `haptic_feedback_disable` 为准。
- **最终状态**：App 触感 = 开，`haptic_feedback_disable=0`，`haptic_feedback_enabled=1`（会话内实测；系统恢复未单独落文件）。
- **未验**：不评价手感（用户另立任务「触感设置重做」）。

## 七、O5 launcher 掩膜 — 未验

- 本轮未执行 S8：设备在 S7 之后掉线（`adb devices` 空），launcher 截图与图标裁剪都没拍。
- 12-04 的掩膜签核基于当时构建，**不挪用作 1.1.0 结论**。1.1.0 只复核过 APK 内 adaptive-icon 资源与像素哈希（`res/BW.xml` → `res/V6.xml` inset 6dp → `res/Wn.png`，与仓库原画 `f574fa72` 一致，无 monochrome），资源层无变化，但真机掩膜未重验。
- 解除条件：设备接回后按计划 S8 重拍 `S8-launcher.png` + 按图标 bounds 裁剪。

## 八、O6 帧数据 — 部分通过

### 8.1 首页滚动（5 次 fling）

- 命令：`adb shell dumpsys gfxinfo com.klsing.zhihu.lite`、`... framestats`。
- 原始输出：`S7-scroll-gfxinfo.txt`、`S7-scroll-framestats.txt`。
- 实测：`Total frames rendered: 934`；`Janky frames: 2 (0.21%)`；P50 6ms / P90 16ms / P95 28ms / P99 44ms；`Missed Vsync 1`、`Slow UI thread 2`、`Frame deadline missed 2`。
- **长帧**：`framestats` 环形缓冲只保留最后 47 帧完整记录，其中最大帧间隔 **123.7ms**（1 帧，>100ms）。
- 判定：聚合指标良好，但**未达「无单帧 >100ms」硬指标** → 记「部分通过」，长帧登记为待复测项（疑似 fling 起始帧，无法回溯确认）。

### 8.2 首页下拉刷新

- 原始输出：`S7-refresh-gfxinfo.txt`。
- 实测：442 帧；`Janky frames: 0 (0.00%)`；P50 6ms / P90 11ms / P95 21ms / P99 61ms；Missed Vsync / Slow UI / Slow draw / deadline missed 全 0。
- 缺口：这一项只留了 `gfxinfo` 聚合，没有 `framestats`，单帧极值不可复核。

### 8.3 双击点赞 — 未验

- `S7-doubletap-framestats.txt` / `S7-doubletap-gfxinfo.txt` 有数据，但采集期间设备被 MIUI 强制转横屏，`input tap 540 1200` 落在正文外，`like-selected` 始终 false —— 双击手势没被触发，帧数据不对应点赞动效，**不作为通过证据**。
- 120fps 录屏同轮未得：本机 `screenrecord` 不支持 `--fps`（`unrecognized option`）。

## 九、O7 复原与归档 — 部分通过

**已复原项**

- App 内：「触感反馈」= 开（用户硬要求）；「强制单栏」= false（S1 标记回滚）。两项均为会话内实测，未单独落文件。
- 证据归档：全部留在 `E:\Temp\opencode\zhihu-qa\20261211-1.1.0\`，不进仓库。
- 仓库边界：本轮只新增本 REPORT + 文档同步，`git status` 干净。

**未执行的系统侧复原（设备掉线，`adb devices` 空）**

| 项 | 原值 / 目标 | 现状 |
| --- | --- | --- |
| `cmd window user-rotation` | `free` | 仍为 `lock 0` |
| `settings system accelerometer_rotation` | `1` | 未回写（期间被 MIUI 反复改回 1，最终值需复核） |
| `settings system user_rotation` | 原值 | 未回写 |
| `cmd uimode night` | `yes` | 未复核 |
| 亮度 / 自动亮度 | `41` / `1` | 本轮未改动，未复核 |
| 动画缩放 / 字体缩放 | 1 / 1.0 | 本轮未改动，未复核 |
| 飞行模式 | `0` | 已关闭（错误态测试后恢复），未落文件 |

**已知环境异常（不是 App 缺陷）**

- MIUI 多次把 `accelerometer_rotation` 改回 1 并转横屏。横屏时 `uiautomator dump` 返回 3312 字节空树、截图只剩黑底 + 图块，本轮多次「假故障」均由此产生。
- 两次前台被切走（「听真知」、小米应用商店），App 进程未死、crash buffer 无 `FATAL`。

## 十、附加验收

### 10.1 顶部下拉切换上一个回答（`5bd79045`）

- 实现：`ArticleAnswerNavigationState.navigateToPrevious()`（固定 `VERTICAL_PREVIOUS`），`ArticleScreen` 接回 `previousAnswer` / `onNavigatePrevious` 实参。
- 门禁：`assembleLiteDebug`、`shared` 四组 ktlint、`:shared:jvmTest` 全绿；`install -r` 覆盖到 `56ab…`。
- 真机序列（`txt/prev-*.txt` + `prev-*.png`）：
  1. 打开回答（3006 赞同）→ 顶部下拉，出现切换预览；
  2. 松手落到问题页（`875545 浏览 / 16 回答`）；
  3. 从问题页打开另一条回答（3940 赞同）→ 顶部下拉 → 回到 3006 回答；
  4. 上滑切下一条 → 695 赞同；
  5. 再次顶部下拉 → 751 赞同。
- 判定：三次触发都确实离开了当前回答、落在另一条回答上，无卡死、无预览态残留。
- **未验**：「上一条」的 id 一致性 —— 第 5 步没有回到第 3 步的 3006，而落到 751；知乎默认排序在服务端不保证前后相邻关系，设备已掉线无法复测，故只记行为通过，不宣称精确往返。

### 10.2 底栏实心底（`82ad40ed`）

- 像素证据（`fixbar/`，1080×2400）：
  - 暗色 `fix-dark-mid.png`：底栏 y=2310/2340 全为 `(17,20,24)` = `#111417`；y≥2360 为系统导航区 `(0,0,0)`。
  - 亮色 `fix-light-mid.png`：底栏 y=2310/2340 全为 `(236,238,244)` = `#ECEEF4`。
  - autoHide 隐藏态 `fix-autohide-hidden3.png`：y=2179/2200/2280/2350 均为 `(17,20,24)`，与页面底色同值 → 视觉上无「空条」残留。
- 判定：正文不再从胶囊之间透出；隐藏后同色无接缝。

## 十一、未验 / 缺口清单

| 项 | 原因 | 补做条件 |
| --- | --- | --- |
| O5 launcher 掩膜（1.1.0 构建） | 设备掉线前未执行 S8 | 设备接回后重拍 + 按图标 bounds 裁剪 |
| 评论页加载中态 | 只能拍到已加载/骨架同一帧 | 后续用限速代理或冷启动连拍 |
| 错误态断网负向控制存档 | `Active default network` / `ping` 输出未落文件 | 重测时把两段输出写进证据 |
| 双击点赞帧数据 | 采集时设备被转横屏，坐标失效 | 锁竖屏后重测，并核对 `like-selected=true` |
| 120fps 微动效录屏 | 本机 `screenrecord` 无 `--fps` | 换支持该参数的工具链或设备 |
| 滚动长帧 123.7ms | `framestats` 仅留最后 47 帧，无法回溯 | 复测时先 `reset` 再单次 fling，缩短采集窗 |
| 下拉刷新单帧极值 | 只存了 `gfxinfo` 聚合 | 补 `framestats` |
| 「上一条回答」id 一致性 | 服务端默认排序 + 设备掉线 | 设备接回后在固定排序下复测 |
| 系统侧设置复原 | 设备掉线 | 接回后执行 `restore.ps1`（先 `-WhatIf`） |
| 「检查更新」正向命中 | 已裁决不做（需发更高版本 Release） | 下次正式发版后用旧包实测 |
| 热榜补充 2 张 | 非判定项，未拍 | 可选 |
| 触感手感评价 | 用户另立「触感设置重做」任务 | 不在本报告范围 |

## 十二、去标识与 redaction 清单

- 入库内容：本文件 + `docs/roadmap.md` / `docs/qa/test-plan.md` 同步段落；**不含任何截图、dump、日志、账号信息**。
- 设备序列号：报告中截断为 `56ab…`，全串只在本地证据文件里。
- 账号昵称：报告统一写「<用户昵称>」，`S2-login-check.txt` 原文留在本地。
- 截图内的知乎内容（问题标题、回答正文、赞同数）为公开内容，但会暴露阅读偏好，因此只留在 `E:\`；报告只引用与判定直接相关的最小片段（赞同数、页面文本指纹）。
- 本地证据目录含评论作者昵称与头像，不随仓库分发。

## 十三、复核缺口（如实记录）

- 设备侧操作与判定脚本首次执行是同一个执行者会话；本报告由后续会话按证据文件重读复核，并独立复跑了 `check_shots.py`（exit=0）与 `gfxinfo` 统计。
- **没有第二个人工作为复核者**；六字段中的「执行者与复核者不是同一次会话」只满足到「不同会话」，不满足「不同人」。这一点不掩盖。
- 本轮所有「通过」均可由 `E:\` 下文件复现；所有无法复现的（如触感手感、系统复原）已列入第十一节。
