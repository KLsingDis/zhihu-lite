# E14 收口方案：40352、验证 Cookie、刷新球与全局走查

> 2026-12-05。用户睡觉前授权：彻底解决「网络环境存在异常」（40352），确认刷新按钮是否还在，走查全局动效与文字，然后合并、装机、发版。本文是先写方案再执行的记录；执行结果回填在文末。

## 1. 取证结论

### 1.1 40352 不是刷新令牌失效

真机 K40（`2c322698`）在 2026-12-05 08:55 启动时，`/topstory/recommend` 返回：

```json
{"error":{"need_login":true,"code":40352,"message":"系统监测到您的网络环境存在异常…"}}
```

同时 09:08 用设备上保存的同一个 refresh token 在 PC 侧执行真实续期，返回 `OK`，账号 id、access token、refresh token 与设备一致，并换到新的 `z_c0 / q_c0 / _xsrf / BEC`。把新 Cookie 写回设备并重启后，日志出现 `Zhihu mobile credentials renewed successfully`，首页恢复正常，40352 消失。

结论：08:55 是 `sign_in` 续期端点的一次瞬时风控，不是令牌失效。当前代码把这个瞬时失败当成「需要真人验证」直接弹窗，是体验问题的主因。

### 1.2 三个确定的实现缺陷

1. **失败也计入一分钟冷却**：`ZhihuAccountStore.refreshCredentials` 在每次实际尝试后写入冷却时间，失败同样计入。启动续期失败后，紧随其后的 40352 强制续期会在一分钟内被静默拒绝，直接走上层验证弹窗。
2. **续期失败没有重试**：`sign_in` 的瞬时风控通常几秒内恢复（09:08 实测同一令牌成功），代码只打一枪。
3. **验证页无条件合并 WebView Cookie**：`RiskControlVerificationScreen` 在每次 `onPageFinished` 都把 WebView 里的全部 Cookie 合并进账号会话，包括 `captcha_session_v2`、`captcha_ticket_v2`、`gdxidpyhxdE` 和短命的 `z_c0 / q_c0`。这会把本来可用的会话写坏，且没有做身份校验。

### 1.3 40353 是游客路径，不是 40352

设备设置 `loginForRecommendation=false` 时，首页环境故意使用游客客户端获取推荐流；但首页预取正文也复用了这个游客环境，于是 `www.zhihu.com/api/v4/answers/...` 以游客身份请求，超过游客额度后返回 40353「请您登录后查看更多专业优质内容」。首页卡片仍能显示，但正文预取失败并刷错误日志。这是上游同样存在的路径问题，本次一并修：正文预取始终优先走已登录账号，推荐流本身仍保持游客身份。

### 1.4 用户看到的「刷新按钮」

真机 UI dump 里首页右下角只有 `contentDescription="复制"` 的调试复制球（`HomeScreen.kt` 的 `DraggableRefreshButton`，仅 `isDebuggable` 显示）和「创作」FAB。E14-b 已删除列表刷新球；残留的是调试复制球。处理：不再对普通调试包显示，改为同时要求「开发者选项」开启，保留能力但不进入默认界面。

## 2. 修改清单

| 编号 | 文件 | 改动 |
| --- | --- | --- |
| A1 | `ZhihuAccountClient.kt` | 40352 强制续期不再被启动续期的一分钟冷却拦住；一次失败只放行一次强制重试 |
| A2 | `ZhihuAccountClient.kt` | 瞬时续期失败按 900ms、2500ms 退避重试，400/401 终态不重试 |
| B1 | `RiskControlPromptHost.kt` | 验证页只暂存 Cookie，点「完成」后先校验身份，校验通过才合并 |
| B2 | `RiskControlPromptHost.kt` | 合并时丢弃验证码临时 Cookie，避免污染账号会话 |
| C1 | `PaginationViewModel.kt` | `ZhihuApiEnvironment` 增加已登录客户端入口，正文预取显式走认证请求 |
| C2 | `AndroidPaginationEnvironment.android.kt` | 游客推荐环境下仍暴露已登录账号客户端，未登录时回退游客 |
| D1 | `HomeScreen.kt` | 调试复制球额外要求开发者选项开启 |

## 3. 验收

- `./gradlew assembleLiteDebug`
- `./gradlew :shared:ktlintCommonMainSourceSetCheck :shared:ktlintAndroidMainSourceSetCheck :shared:ktlintJvmMainSourceSetCheck :shared:ktlintJvmTestSourceSetCheck`
- `./gradlew :shared:jvmTest`
- `node tools\check_m3_imports.mjs`
- 新增永久回归：续期失败后 40352 可以立即再次续期、验证页 Cookie 过滤、认证正文预取选择账号客户端。
- 真机：覆盖安装后确认 40352 不再弹验证窗、首页/正文/评论可读、调试复制球默认不显示；逐页查看明暗两套的文字截断与动效。

## 4. 合并与发版

1. 分支 `feat/brand-simplify` 提交本次修复，中文提交信息。
2. 合并到 `master`，推送 `origin`（私有 Gitee）。
3. 版本从 `0.32.1 / 752` 升到 `0.33.0 / 753`。
4. 构建 `liteRelease`（沿用 `~/.android/debug.keystore`），覆盖安装 K40 验证登录态保留。
5. 发布 GitHub Release 到 `KLsingDis/zhihu-lite`，资产 `qingyue-lite.apk`。

## 5. 明确不能冒充完成的部分

- 真人滑块/点选验证码必须由用户本人完成；本次只保证「不需要验证时不再误弹」，不声称能代解验证码。
- 触觉四象限、5 秒盲测、部分 sheet 手势需要手指或对照图，睡眠期间无法完成，按阻塞项记录。
- 设备级断网、真实错误响应、120Hz 掉帧仍以真机实测为准，不用构建通过替代。

## 6. 执行记录（2026-12-05）

- 代码：`ZhihuAccountClient` 增加续期失败状态与退避重试；`ZhihuPhoneLoginClient` 区分可重试错误；`RiskControlPromptHost` 改为暂存 Cookie + 身份校验；`ZhihuApiEnvironment` 增加 `authenticatedAccountClient`，正文预取改走认证请求；首页调试复制球加开发者选项门槛。
- 新增永久回归 4 条：启动续期失败后 40352 仍可续期、400 终态不重试、验证 Cookie 过滤临时项、身份不一致不写回；另有 1 条确认游客环境正文请求改走登录客户端。
- 门禁：`assembleLiteDebug` 通过；`ktlint` 的 commonMain / androidMain / jvmMain / jvmTest 四个 source set 通过；`:shared:jvmTest` 通过；`node tools\check_m3_imports.mjs` 报告 0 条过期白名单。
- 未完成：真机覆盖安装后的弹窗、动效与文字走查，真人验证码与触觉反馈，均需用户本人参与。
