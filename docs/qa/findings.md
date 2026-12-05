# 真机测试发现（随测试追加）

> 只记录已在当前版本、当前设备复现的问题。证据在 `E:\Temp\opencode\zhihu-qa\<日期>\`。
>
> 环境：Redmi K40 / Android 13 / `0.32.1 debug, dcfe041` / 120Hz。

## Q-001 应用内检查更新 404，历史页漏出英文原文

- 级别：P1（发布/更新通道；同时违反 F2「UI 无英文异常」）
- 复现：
  1. 打开账号页 → 系统与更新 → 检查更新。
  2. 或启动后进入历史页，等待自动检查更新。
- 实际：
  - 系统页按钮变为「检查更新失败，点击重试」（中文，可接受）。
  - 历史页 Snackbar 显示 `检查更新失败: HTTP error: 404 Not Found on h...`（英文原文）。
  - 桌面端请求 `https://api.github.com/repos/KLsingDis/zhihu-lite/releases/latest` 返回 404；仓库 `releases` 与 `tags` 列表均为空。
- 期望：
  - 没有可用 release 时显示「当前没有可用更新」或「暂时无法获取更新信息」，不显示英文异常。
  - 原始异常只进「详情」/日志。
- 可能原因：
  - `KLsingDis/zhihu-lite` 当前没有任何 release/tag（与 roadmap E13 的 0.32.1 发版记录不一致，release 可能已被删除或重建仓库）。
  - `AccountSettingScreen` 的 Snackbar 直接拼接 `updateState.message`，未走 `UserFacingError`。
- 证据：`b1-history.png`、`b1-update-check2.png`、`releases` API 404。
- 处理：M6 发版前必须先定「release 是否重建/补发」；代码侧把更新错误统一走中文映射，404 归类为「暂无更新」或「更新源不可用」。

## Q-002 AIGC 标记文案仍称「发送到我们的服务器」

- 级别：P2（合规文案，M6 范围）
- 位置：系统与更新 → 启用 AIGC 标记。
- 实际：说明写「会把你正在浏览的内容发送到我们的服务器」。
- 与 E9 品牌/隐私收敛、README「不收集数据」的表述冲突；roadmap E9 已记录为存疑文案，未处理。
- 期望：M6 合规阶段改为端侧判定/明确数据去向，或删除该入口。

## Q-003 信息流预取大量 403（观察项）

- 级别：P3（未确认用户可见影响）
- 现象：logcat `ContentDetailCache` 对多条回答详情预取返回 `HTTP 403`，响应为「请您登录后查看更多专业优质内容」/`need_login=true`；已打开的文章本身可正常加载。
- 判断：可能是知乎接口风控/预取策略，不是本次改动引入；需要对比上游或关闭预取验证。
- 处理：先记录，不阻塞；若详情页出现空白或频繁「登录后查看」，升级为 P1。

## Q-004 底栏 tab crossfade 疑似退化为单帧硬切（待代码级确认）

- 级别：P1（E13 动效承诺；用户可感知）
- 复现：
  1. 主页 → 关注（相邻）；主页 → 历史（隔 2+ 页）。
  2. `screenrecord` 原生帧，`tools/qa/analyze_frames.py` 抽帧。
- 实际：
  - 底栏选中态瞬时切换；相邻页只看到 1 帧极淡叠影，随后内容在约 8ms 内换成目标页。
  - 120fps 帧序列中没有连续的 200ms alpha 渐变；跨页切换没有可见渐变。
  - 对照：pager 横滑与页面滚动能被录到连续 120fps 帧，说明不是录屏完全丢帧。
- 期望：点击后来源页 1→0、目标页 0→1 连续约 200ms，无空间位移、无白屏（E13 出口）。
- 可能原因（待代码级定位）：
  - `graphicsLayer` 内读取 `crossfadeMachine.current/progress` 未按预期触发逐帧重绘；
  - `scrollToPage` 与 `Animatable` 的启动时序导致 fade 被跳过；
  - `beyondViewportPageCount` / 页面重建使来源页在 fade 前已被替换。
- 证据：`motion-tab3.mp4`、`motion-tab-adj.mp4`、对应 `frames/`、`metrics.json`。
- 处理：先补一个能捕获该现象的测试（JVM 截图或 instrument），再决定修法；在代码级确认前不宣称 E13 通过或失败。

## Q-005 窄屏内容 push/pop 仍为硬切（E13 §8 已知缺口复现）

- 级别：P2（已知 gate bug，roadmap 已记录不修）
- 复现：主页点卡片进详情，返回。
- 实际：内容区硬换出，无横向空间转场；录屏抽帧未见中间位移帧。
- 期望：与 E13 §8 修复候选一致（补 `isLargeLandscape` 守卫后恢复 ~270ms 空间滑动）。
- 证据：`motion-push.mp4`、`motion-push/frames/`。
- 处理：待用户裁决；若修，需回归返回栈 / 听读 / 评论 pane / deeplink。

## Q-006 M7 大屏双栏未确认（疑似详情 pane 落错）

- 级别：P2（M7 验证缺口；模拟环境，需真机/AVD 复核）
- 复现：`wm size 1200x800` + `wm density 160`，重启应用，主页点卡片。
- 实际：出现 96dp rail（icon + 文字标签），`list_pane` 初始存在；打开文章后 `detail_pane` / `article_screen_root` 落在 [96,0][773,1184]，右侧 773–1200 空白，未见预期的「左列表 + 右详情」双栏。
- 可能原因：
  - `wm size/density` 模拟与真实平板窗口容器不一致；
  - `useSecondaryContentNavigation` / `isLargeLandscape` gate 在模拟尺寸下未按预期切换；
  - 详情路由在左栏打开（与 E13 §8 同源的 gate 问题）。
- 证据：`m7-wide-home.png`、`m7-wide-detail.png`、对应 dump。
- 处理：需要真实 840dp+ 平板/AVD 复核后再定性；不要用模拟截图直接判定 M7 失败。

## Q-007 Macrobenchmark 执行面双重阻塞（签名已修，R8 运行时未通）

- 级别：P1（性能验收执行面；部分修复，仍阻塞）
- 现象一（已修）：`:benchmark:connectedLiteBenchmarkAndroidTest` 构建成功，但安装 `benchmark-lite-benchmark.apk` 报 `INSTALL_PARSE_FAILED_NO_CERTIFICATES`；`apksigner verify` 报 `Missing META-INF/MANIFEST.MF`。
  - 根因：`benchmark` 模块自定义 buildType `benchmark` 没有继承 debug 签名。
  - 修复（保留）：`benchmark/build.gradle.kts` 增加 `signingConfig = signingConfigs.getByName("debug")`；`apksigner` 证书 SHA-256 与设备旧 debug key 一致（`7B:AA:8F:10…`）。
- 现象二（未修）：Gradle 的 connected 任务会先卸载 app，再安装时被 MIUI 拦截（`INSTALL_FAILED_USER_RESTRICTED: Install canceled by user`），**设备上的 app 会被卸载且装不回去**。本轮已用 B0 备份恢复。
  - 规避：手动 `adb install -r` 两个 APK + `am instrument`，可绕过卸载步骤。
- 现象三（未修）：手动 instrumentation 在 minified app + 同进程测试 APK 下连续失败：
  1. `NoClassDefFoundError: androidx.tracing.Trace`（测试 APK R8 未带）；
  2. app keep `Trace` 后：`NoClassDefFoundError: kotlin.LazyKt`；
  3. app keep `LazyKt` 后：`VerifyError: Superclass ... declared final`（两边独立混淆）；
  4. 测试 APK 改 `-dontobfuscate/-dontshrink` 后：`NoClassDefFoundError: kotlin.jvm.internal.Intrinsics`。
- 结论：当前「app benchmark 变体 minify + com.android.test 测试 APK」组合在 R8 下不可运行；需要单独决策（例如 app benchmark 变体不 minify、或为测试 APK 制定完整 keep/共享类方案），不能靠零散 keep 规则。
- 证据：`macrobenchmark.log`、`macrobenchmark-2.log`、`bench-startup*.txt`。
- 备注：签名修复保留；其余 R8 试验已回退。Macrobenchmark 本轮标阻塞。

## Q-008 设备与执行面缺口

- 本机无 Rust 工具链：`rs-zse-sign`、`rs-hf-tokenizer`、`aigc-vote-server` 的 `cargo test` 未执行，标阻塞。
- 本机无 emulator：API 36 设备行为只能依赖 CI；M6 升 targetSdk 36 前需补 API 36 执行面。
- 无真实平板/折叠屏：M7 的铰链、键鼠、真实断点只能靠 `wm size/density` 模拟，标部分阻塞。

## Q-009 内容过滤对每条卡片预取详情，403 风暴抢占用户导航

- 级别：P1（进入文章/日报慢的底层原因之一）
- 证据：logcat 同一秒内对整页 Feed 条目并发请求 `/api/v4/answers|articles`，大量
  `HTTP 403 Forbidden` / `need_login=true`，随后 `ContentFilterExtensions` 打印
  「Failed to fetch content details ... Using dummy content」。
- 根因：`FeedDisplayFilterPipeline` 为内容过滤（关键词/NLP/AIGC/付费等）对每个非关注
  条目调用 `contentDetailProvider.get(...)`，无并发上限；这些请求与用户点击后的详情
  请求共用网络和 `ContentDetailCache`。
- 本轮降压（已改）：
  - 已有 `item.raw` 或 `item.content` 的条目不再请求详情；
  - 过滤用的详情请求限制 2 并发（`Semaphore(2)`）；
  - `toFilterableContent` 在 raw 正文为空时回退到列表自带 `content`/`summary`。
- 未闭环：过滤语义仍依赖详情正文；彻底方案应让过滤只消费列表已有数据，或把
  「预取正文用于过滤」改为用户可见的显式设置。需要单独评审。
- 验证：JVM 过滤测试全绿；真机 403 日志需在最终包上重测（本轮设备被用户占用，未装最终包）。
