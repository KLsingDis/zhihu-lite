# 1.2.3 全局审阅与优化方案

> 基线：`master` @ `417f8001`，`app.versionName=1.2.2`（versionCode 10202）。
> 目标版本：`1.2.3`（versionCode 10203）。
> 本方案已经独立视角对抗性审阅并吸收必须改项（发版顺序、Actions 抢跑、镜像披露、下载闭环、跨平台残留、验收命令）。

## 一、目标

1. **UI 一致性优化**：统一按钮文字居中与字阶、设置页分组/描述/跨平台可见性、清理业务层裸色与冗余补丁。
2. **无用功能和描述删除**：删除经代码检索确认没有运行时消费者、上游服务已不可用或仅增加隐私面的功能与文案。
3. **获取/下载更新优化**：检查更新与 APK 下载接入镜像回退，下载增加进度、失败保留与 SHA-256 校验。
4. **发布**：版本升至 `1.2.3`，跑门禁，构建 lite/full 签名包，推送 Gitee/GitHub 并发布 GitHub Release。

## 二、已核实事实

- `AppButton` 系列（`ui/components/AppButtons.kt:193-222`）的 `Surface` 内部 `Row` 没有撑满宽度，`fillMaxWidth()` 的按钮文字实际停在左侧，登录页「确认/下载官方 App」、系统与更新页「检查更新」等全宽按钮受影响。`ui/primitives/Surface.kt` 的 `Box` 没有向内容传播 min 约束，也没有统一的 `labelLarge` 文本样式。
- `SystemAndUpdateSettingsScreen.kt` 的更新按钮/检查按钮用 `Modifier.padding(0.dp, 4.dp)` 手动垫高度，且使用全限定名 `com.github...AppOutlinedButton`。
- `ArticleBottomActionBar.kt:57-59` 在业务层直接写 `Color(0xFFF5F7FA/E0EDFF/154066)`，绕过 `theme/` token。
- 无运行时消费者的死设置与代码：
  - `use_custom_nav_host`、`enable_predictive_back`（只有设置页读写，`docs/ai-ui-design-guide.md:90-91` 也注明“实现效果前先查读取点”）。
  - `cn_download_url` /「使用国内网盘加速下载」：GitHub Release API 的 asset 响应没有该字段，`gh release view 1.2.2` 实测无该字段，按钮永远不会显示。
  - `CrashReporter.kt` / `CrashReporting.kt` 全库无任何调用点，指向已 502 的第三方域名。
- 产品决定下线（非“无消费者”，已在审阅中更正）：
  - `githubToken`：运行时确实被更新器读取，但普通用户填令牌门槛高、明文落盘且需要隐私政策解释；改为镜像 API 回退 + 403 重试，删除 UI/读取，并在启动时清除遗留值。
  - `checkNightlyUpdates` 与 Nightly 流程：`gh release list --repo KLsingDis/zhihu-lite` 当前无 `nightly` release，且 fork 的 GitHub Actions 全部失败；按产品决定下线。
  - 远程 AIGC 标记：上游服务 `aigc-vote.ai.fintechedu.cn` 实测 HTTP 502，默认关闭，核心行为是把正文 HTML 与知乎公开身份上传第三方；删除客户端能力并保留端侧 AIGC 识别（F5）。
- Android-only 设置在桌面/macOS 也显示：动态取色（`platformDynamicColorScheme` 在 JVM 恒返回 null）、触感反馈（桌面无触觉）、防沉迷提醒（仅 `MainActivity` 启动 `ContinuousUsageReminderManager`）。
- 镜像实测（本机 2026-12-16）：
  - `https://ghfast.top/`、`https://gh-proxy.com/`、`https://gh-proxy.org/` 对 1.2.2 APK 均返回 200 并完整下载 4,246,787 B；`ghfast.top` 的 API 返回 403，只能做下载镜像。
  - `https://gh-proxy.com/https://api.github.com/repos/KLsingDis/zhihu-lite/releases/latest` 返回 200 且 7033 B JSON，可作为 API 回退。
  - Gitee 仓库页面返回 403、Gitee API releases 返回 404：无公开 Gitee Release 可作下载源，因此采用 GitHub 代理镜像。
- `gh release view 1.2.2` 的 APK asset 带 `digest: sha256:...`，可用于完整性校验；Android 安装时再做签名校验。
- 当前 `docs/qa/1.2.0-emulator/REPORT.md` 记录匿名 GitHub API 曾 403 rate limit；镜像 API 回退用于缓解该情形，删除 Token 后的失败路径保留中文错误提示。
- GitHub Actions：`.github/workflows/build.yml` 在 push `master`/tag 时自动跑 Nightly/Release（近期 run 均 failure）。本次修改为仅手动触发并限定上游仓库，避免与手动 `gh release create` 抢跑或产出 `qingyue-*` 混淆资产。
- 发布资产前缀已经是 `zhihu-lite.apk` / `zhihu-full.apk`，`versionCode` 由 `MAJOR*10000+MINOR*100+PATCH` 从 `gradle.properties` 派生；`GIT_HASH` 由构建时 `HEAD` 写入，因此必须先提交版本再构建，tag 指向构建提交。

## 三、改动方案

### A. 按钮与全局 UI 一致性

1. **按钮文字居中**（`ui/primitives/Surface.kt` + `ui/components/AppButtons.kt`）
   - 给 `primitives.Surface` 增加 `propagateMinConstraints: Boolean = false`，传到底层 `Box`；默认不变。
   - `ButtonSurface` 使用 `propagateMinConstraints = true`，并用 `ProvideTextStyle(AppTheme.type.labelLarge.copy(textAlign = TextAlign.Center))` 包裹内容。全宽按钮真正居中，窄按钮仍按内容包裹。
   - 删除更新页四处 `Modifier.padding(0.dp, 4.dp)` 垫高，统一由 `ButtonSurface` 的 `ContentPadding` 控制；截图核对 40dp 最小高度观感；统一 import `AppOutlinedButton`；同步更新页旧 KDoc。
2. **文章操作行颜色收口到 token**
   - 不改变 1.2.2 已发布视觉：把 `#F5F7FA / #E0EDFF / #154066` 移到 `theme/Color.kt` 命名常量，经 `AppTokens` 暴露亮色操作行色组，`ArticleBottomActionBar.kt` 不再出现裸 `Color(0xFF...)`。深色仍走主题角色。
3. **设置页一致性**
   - 账号页搜索框 `RoundedCornerShape(24.dp)` → `AppTokens.pill`。
   - 设置页描述收紧：去掉只复述标题的空话，统一品牌说法（「内置品牌蓝色板」替代「X 蓝色板」），`分享操作` 的「Android分享」改为「系统分享」；更新横幅标题改为单行「发现新版本 X」。
   - 开发者页中文统一：「Color Scheme」→「配色预览」（含 `ColorSchemeScreen` 标题）、「刷新Token」→「刷新 Token」、「手动设置Cookie」→「手动设置 Cookie」（含弹窗标题）、「签名请求」→「签名 GET 请求」。
   - 账号页入口描述同步实际内容：「外观与阅读体验」→「主题、阅读、导航与交互」，「系统与更新」→「更新与提醒」。
   - Android-only 项只在 Android 显示：动态取色、触感反馈、防沉迷分组；对应 `SettingsSearchScreen` 索引同步按 `platformName == "Android"` 条件过滤。
4. **文档同步**：`docs/design.md` 补按钮字阶/居中约定；`docs/ai-ui-design-guide.md` 删已移除设置并同步入口说明。

### B. 无用功能与描述删除

1. **删除死设置与相关代码**
   - 外观页删除「技术性导航设置」整组（`use_custom_nav_host`、`enable_predictive_back`），同步删 `SettingsSearchScreen` 两条索引及文档。
   - 系统与更新页删除 GitHub Token、Nightly 开关及其输入/描述；`GithubRelease.kt` 删除 token 参数与 `fetchNightlyZhihuRelease`；Android/JVM/Native 更新器删除 Nightly 分支、`isNightly` 字段与 UI 显示。
   - 删除 `cn_download_url`、`cnDownloadUrl` 字段与网盘加速按钮/说明；Release 无 APK 时仍保留夸克链接外跳兜底。
   - 启动时一次性清除遗留偏好键：`githubToken`、`enableAigcMarking`、`aigcVoteClientId`、`aigcVoteServerUrl`、`checkNightlyUpdates`、`use_custom_nav_host`、`enable_predictive_back`、`allowCrashReport`、`crashReportInstallId`（放在 `ThemeManager.loadOnce` 调用链，覆盖 Android 显式 load 的情况）。
2. **删除远程 AIGC 标记与死崩溃上报**
   - 删除 `data/AigcVoteModels.kt`、`util/CrashReporting.kt`、`androidMain/.../util/CrashReporter.kt`。
   - 删除 `PlatformCapabilities.isAigcVoteSupported` expect/actual（Android/JVM/macOS/iOS）与 `AigcVoteEnvironment` 接口、`PaginationEnvironment` 继承项及 Android 实现中的客户端/设备 ID/URL/`close()` 逻辑。
   - 删除 `ArticleViewModel` 中 AIGC 投票相关全部状态与方法：`updateAigcReadProgress`、`isAigcFlagEvidenceReady`、`loadAigcFlagStatus`、`syncAigcReadEventIfEligible`、`submitAigcFlag`、`currentAigcReadEvidence`、`aigcSupportVoterCount`、`zhihuaiAigcSupportVoterCount` 等；删除 `ArticleScreen` 滚动采集/加载 effect、`606-608` 展示、`ArticleActionsMenu` 菜单项、`ArticleScreenOverlays`/`ArticleSheets` 的 `AigcFlagSheet`。
   - 删除系统与更新页「启用 AIGC 标记」开关与设置搜索条目、隐私搜索关键词「AIGC 上传」；保留端侧 AIGC 识别（`AigcScorer`/`AigcBadge`/推荐过滤 AIGC 页）。
   - `PRIVACY.md` 与 `PrivacyPolicyScreen.kt` 同步改写：删除 AIGC 上传节与 GitHub Token 描述，新增镜像节点披露（见下）；生效日期/适用版本更新为 `2026-12-16` / `1.2.3 及以后`。
3. **删除仓库内无消费者服务目录**
   - `aigc-vote-server/` 仅服务已删除的远程标记，客户端零引用；一并删除（可从 git 历史恢复）。

### C. 更新检查与下载优化

1. **API 镜像回退**（`commonMain/.../updater/GithubRelease.kt`）
   - 主地址 `https://api.github.com/repos/KLsingDis/zhihu-lite/releases/latest`；遇到非 2xx、超时、网络异常或 JSON 解析失败时回退 `https://gh-proxy.com/` + 主地址；`CancellationException` 原样抛出不触发回退；校验返回的 `tagName` 非空。
   - `GithubAsset` 增加 `digest: String?`；解析 `sha256:<hex>` 存入 `AndroidReleaseDownloadInfo.sha256`。
2. **下载候选、进度、校验与失败回退**
   - `githubReleaseDownloadCandidates(url)`：GitHub 资源镜像优先 `ghfast.top` → `gh-proxy.com` → `gh-proxy.org` → 官方 URL；非 GitHub URL 只返回自身。
   - `UpdateState.UpdateAvailable` / `SystemUpdateState.UpdateAvailable` 增加 `sha256: String?` 与 `downloadError: String?`；`SystemUpdateDownloader.download(url, sha256)` 签名同步三端。下载失败保留 `UpdateAvailable` 并填 `downloadError`，横幅不消失，按钮变「重新下载」并显示错误文案。
   - 下载中状态 `Downloading(progress: Float?)`；Android 实现按字节进度节流更新（约 1% 或 200ms），未知长度显示不确定进度；UI 按钮显示「下载中 N%」并渲染 `AppLinearProgressIndicator`。
   - Android 下载逐候选尝试：`HttpURLConnection`（connect 10s / read 30s、跟随跳转、检查 2xx）、校验 ZIP/APK 魔数 `PK\u0003\u0004`、流式 SHA-256 与释放资产摘要比对；任一失败删除临时文件并尝试下一候选；全部失败返回中文错误「更新下载失败，请检查网络后重试」。
   - 将候选选择/失败回退抽取为 commonMain 可测逻辑；`commonTest` 覆盖：镜像顺序、非 GitHub URL、摘要解析、首候选失败回退、魔数非法/摘要不一致（文件被清理且继续下一候选）、全部失败。JVM 侧另用临时 `HttpServer`/或逻辑测试做反向验证（篡改摘要必须失败）。
3. **UI 文案**：更新页显示「自动尝试加速镜像，失败后回退 GitHub」；「查看完整更新日志」保持官方 Releases 页。

### D. CI 与发布流程防抢跑

- 修改 `.github/workflows/build.yml`：仅保留 `workflow_dispatch`，并给三个 job 增加 `github.repository == 'zly2006/zhihu-plus-plus'` 守卫；fork 不再因 push master/tag 自动创建 Nightly 或 `qingyue-*` Release。
- 发版顺序：**先提交全部源码/文档/版本提交 → 从干净 HEAD 构建签名 release 包 → 校验包内 `GIT_HASH` 等于 HEAD → 推送 origin/GitHub master → 打 tag 指向构建提交并推送 → 手动创建 GitHub Release → 发布后补 roadmap 记录提交并推送**。
- 签名构建：显式设置 `signingKey`（`~/.android/debug.keystore` base64）、`keyAlias`、`keyStorePassword`、`keyPassword`；Lite/Full 必须分两次 Gradle 调用（`assembleLiteRelease`、`assembleFullRelease`），分别产出并校验。
- 若 full 工具链/构建失败，不发布半成品；按阻塞处理，记录原因。

### E. 测试与验收

- `commonTest` 更新：`GithubReleaseTest`（digest、变体选择、候选顺序、非 GitHub URL、夸克兜底、API 回退逻辑）、`UpdateDownloadLogicTest`（失败回退/魔数/摘要不匹配/全失败）、`ThemeManager` 遗留键清理测试。
- `jvmTest` 临时截图/布局用例（验证后删除）：渲染全宽 `AppButton`/`AppOutlinedButton`、登录页按钮、系统更新页（含下载中/下载失败态）、设置页；核对文字水平居中、按钮高度、设置页无死项。
- `app/src/androidTest` 编译面更新：`SettingsSearchScreenInstrumentedTest` 移除 GitHub Token 用例改为现有系统条目并同步期望列表；`ArticleScreenInstrumentedTest` 移除 `onAigcFlagRequest`；`ZhihuMockApi` 去掉 `cn_download_url`。
- 门禁（全绿才能提交）：
  ```bash
  ./gradlew assembleLiteDebug
  ./gradlew :shared:ktlintCommonMainSourceSetCheck :shared:ktlintAndroidMainSourceSetCheck :shared:ktlintJvmMainSourceSetCheck :shared:ktlintJvmTestSourceSetCheck
  ./gradlew :shared:jvmTest
  ./gradlew :app:compileLiteDebugAndroidTestKotlin
  ./gradlew :desktopApp:compileKotlin
  node tools/check_m3_imports.mjs
  ```
- 精确零残留断言（命令失败即退出非 0）：
  ```bash
  if rg -n "AigcVote|aigcVote|cnDownloadUrl|cn_download_url|fetchNightlyZhihuRelease|isAigcVoteSupported|use_custom_nav_host|enable_predictive_back|allowCrashReport|CrashReporter" shared/src app/src; then exit 1; fi
  ```
  （历史文档与 roadmap 记录除外；测试中的历史断言单独清除。）
- 发布校验命令：`aapt2 dump badging`（versionCode/versionName/label）、`apksigner verify --print-certs`（证书 SHA-256 `7baa8f10…428fab`）、`git cat-file -t <tag>` 与 `git rev-parse <tag>^{commit}`、`grep GIT_HASH`/strings 校验、匿名 `curl https://api.github.com/repos/KLsingDis/zhihu-lite/releases/latest`、资产 SHA-256 对比。

### F. 版本与文档

1. 更新 `gradle.properties` → `1.2.3`；新增 `CHANGELOG.md` 1.2.3 段与 `docs/release-notes-1.2.3.md`。
2. 更新 `README.md`（功能/隐私/差异描述）、`PRIVACY.md`、`docs/design.md`、`docs/ai-ui-design-guide.md`、`docs/roadmap.md`（发布后记录）。
3. 提交分组（中文）：
   - `fix(ui): 统一按钮文字居中与设置页细节`
   - `refactor: 删除失效设置、远程 AIGC 标记与遗留偏好`
   - `feat(update): 检查与下载接入镜像回退、进度与校验`
   - `ci: 禁止 fork 推送自动发布 Nightly 与 Release`
   - `docs: 同步 1.2.3 隐私、设计与使用文档`
   - `chore(release): 升级版本至 1.2.3 并同步发布文档`

## 四、风险与回滚

- 删除远程 AIGC 标记/死崩溃上报属能力移除：用户可在旧版本继续使用，git 历史可恢复；本轮前无默认启用且服务 502。
- 镜像为第三方代理：更新元数据与 APK 下载仅请求公开 Release 资源，不携带账号信息；APK 校验 GitHub API 摘要与 ZIP 魔数，安装仍由 Android 验证签名；镜像不可用自动回退官方；隐私政策披露三者。
- 按钮 `propagateMinConstraints` 只用于按钮 Surface，不改其他 Surface 默认行为。
- 发版产物只增不删；若构建或校验失败，不创建/不发布 Release。

## 五、非目标

- 不改动端侧 AIGC 识别（F5）与推荐过滤算法。
- 不恢复聊天/社区/遥测等上游已删能力。
- 不做 macOS/iOS 本机无法编译目标的真机验证（按仓库惯例记为阻塞）。
- 不操作实体手机；设备级冒烟仅用模拟器可用时执行，否则记为未执行。
