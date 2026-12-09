# 性能基线（JVM 侧）

这份文档只记一件事：**在这台机器、这份输入上，各阶段到底花多少时间**。它是 E4 所有优化的对照物——没有这里的数字，就不承认任何"变快了"。

## 一、入口与环境

- 用例：`shared/src/jvmTest/kotlin/com/github/zly2006/zhihu/perf/JvmPerfBaselineTest.kt`
- 门控：默认跳过，`JVM_PERF_BASELINE=1` 才执行（它测耗时而不是正确性，不该拖慢日常门禁）
- 渲染方式：`ImageComposeScene(390, 768, Density(1f))`，每个样本新建场景，`render()` 后 `close()`；走「组合 → 测量 → 布局 → 绘制」全链，用 Skia 软件渲染

| 项 | 值 |
| --- | --- |
| 系统 | Windows 11 |
| JDK（测试 launcher） | 21.0.13.1+2 |
| Gradle / AGP | 9.7.1 / 9.5.1 |
| Kotlin | 2.4.0 |
| Compose Multiplatform | 1.12.2 |
| material3-desktop | 1.10.0-alpha05 |

## 二、口径与限制（先读这段再看数字）

1. 报表给 `median / p90 / min / max`，样本量写在 `n=`。
2. **首个样本含 JIT 预热**，同一指标 p90 常是中位数的 2–20 倍；结论看中位数与最小值，不看单次。
3. 比较前后必须 `--rerun-tasks` 跑多轮（本页 markdown 一项就是 5 轮取散布范围）。差异小于 2ms 视为噪声，不记作优化。
4. JVM 软件渲染 ≠ 设备帧率。这里的数字只能做**同机前后对比**，不能换算成"真机 60fps"。
5. `feed_first_frame` 把主题加载也算在内（模拟冷启动）；`phase_*` 系列则预加载主题，只计渲染。

## 三、基线数据（2026-12-03）

| 指标 | 输入 | n | 中位 (ms) | p90 | min |
| --- | --- | --- | --- | --- | --- |
| `feed_first_frame` | 10 张卡片，含主题加载 | 9 | 29.7 | 36.9 | 24.0 |
| `startup_snapshot_decode` | 2963 字符 / 10 条 | 50 | 0.20 | 0.33 | 0.08 |
| `markdown_html_to_ast` | 36461 字符真实回答 HTML | 21 | 9.79 | 14.31 | 4.07 |
| `markdown_html_ksoup_only` | 同上，只做 Ksoup 建树 | 21 | 0.92 | 1.28 | 0.70 |

`markdown_html_to_ast` 跨 5 轮的中位数散布为 **7.66 / 8.27 / 10.46 / 8.69 / 13.78**，说明这台机器上 ±30% 的漂移是常态。

## 四、首帧阶段拆分

预加载主题，390×768，单列 `LazyColumn`：

| 指标 | 含义 | 中位 (ms) | 结论 |
| --- | --- | --- | --- |
| `phase_theme_load` | 主题装配（light/dark 交替） | 0.005 | 只在启动发生一次，不按帧计价 |
| `phase_empty_scene` | 空场景渲染 | 9.0–9.6 | Compose/Skia 固定地板，任何页面都躲不掉 |
| `phase_shell_topbar` | 空场景 + 顶栏 | 12.1–14.2 | 增量约 3–5ms |
| `phase_shell_navbar` | 空场景 + 底栏 | 12.8–15.0 | 增量约 4–5ms（E3 的 `Crossfade` 未带来回归） |
| `phase_shell_full` | 顶栏 + 底栏 | 13.0–15.0 | 两者基本可叠加 |
| `phase_feed_cards` 1 卡 | 壳 + 卡片 | 21.9–23.9 | 首张卡约 +8ms |
| `phase_feed_cards` 5 卡 | 同上 | 30.0–33.9 | |
| `phase_feed_cards` 10 卡 | 同上 | 28.3–33.2 | 与 5 卡持平：已超出屏幕，未全量组合 |
| `phase_feed_cards` 20 卡 | 同上 | 26.5–28.8 | 仍不随卡数增长 |
| `phase_cards_textless` 5 卡 | 同结构、无文字 | 18.5–20.7 | 文字排版约占 10–12ms / 5 卡 ≈ 2ms/卡 |
| `phase_card_text_parse` | 10 张卡的标题+摘要纯解析 | 0.08 | 文本解析不是瓶颈，成本在 `Text` 排版与测量 |

底栏对照（同为 5 个 tab）：M3 原生 `NavigationBarItem` 13.8ms vs 我们的 `AppMainNavigationBar` 12.7ms，差异在噪声内。

**读法**：首帧的成本结构是「固定地板 9ms + 壳 4–6ms + 可见卡片×2ms」，与卡片总数无关。要压首帧只能压单卡成本或减少首屏可见卡数，压"数据量"没用。

### E14-a 前后对照（2026-12-04，同机况背靠背 A/B）

跑法：`git stash -u` 回 HEAD 跑全量 BEFORE → `pop` 恢复改动立即背靠背跑全量 AFTER，两轮均 `--rerun-tasks` 全量 `JvmPerfBaselineTest`。**单测复测（冷 JIT）不可与全量基线比**：单独复测 median 31.114ms 按此口径作废。

| 指标 | BEFORE | AFTER | Δ |
| --- | --- | --- | --- |
| `feed_first_frame` median | 23.464 | 19.089 | −18.6% |
| `feed_first_frame` p90 / min | 25.543 / 21.419 | 20.673 / 17.539 | 全分布下移 |
| `phase_feed_cards` 10 卡 | 26.019 | 21.293 | −18.2% |
| `phase_shell_full`（未改代码，对照） | 11.019 | 10.809 | −1.9% |
| `navbar_app`（未改代码，对照） | 9.899 | 8.468 | −14.5% |

判定：无回归。对照指标（navbar/markdown/decode 均未改代码）两轮间漂移 −4%~−15%，证实机器状态敏感；首测 AFTER 24.425ms（对原始 BEFORE 21.080 为 +15.9%）判机器噪声离群值作废，由干净 A/B 取代。对原始 BEFORE 21.080（旧机况；§三表 29.7 为更早口径）AFTER 亦 −9.4%，三个基线口径全过 >10% 回归门。

## 五、已证伪的假设（2026-12-03，`MdAst.extractInlineChildren`）

- **假设**：`extractInlineChildren` 对每个空白文本节点都 `take(index)` / `drop(index + 1)` 出全量子列表并递归 `hasInlineContent()`，节点多时是 O(n²)，可能是 HTML→AST 7ms 的主因。
- **改动**：改为一次右向左扫描定位 `lastInlineIndex`，再正向单遍收集，语义等价、复杂度线性。
- **复测**（5 轮 `--rerun-tasks`，n=21，同一份 36KB 输入）：7.66 / 8.27 / 10.46 / 8.69 / 13.78 ms，与基线 7.7–8.3 无差别。
- **结论**：真实回答 HTML 里空白文本节点很少，二次项没有形成实际成本。**改动已回退**，不保留没有证据的 diff。
- **剩余定位**：总耗时 8–10ms 中 Ksoup 建树只占约 1ms，其余 7ms 在 `convertNodesToBlocks` 的逐节点处理里（`text()`、`selectFirst()`、`classNames()` 等）。下一步必须先做函数级采样，再改；在拿到采样结果前不动这段代码。

## 六、Android 设备基线：模块就绪，等设备运行

`benchmark` 模块（`com.android.test`，flavor 与 app 对齐）已建好并通过编译与 R8，本机无设备，实际运行标阻塞。

| 内容 | 位置 |
| --- | --- |
| 冷启动用例（`StartupTimingMetric`，COLD ×10，`CompilationMode.None`） | `benchmark/src/main/java/com/klsing/zhihu/benchmark/StartupBenchmark.kt` |
| 信息流滚动用例（`FrameTimingMetric`，WARM ×5，`CompilationMode.Full` 逼近有 Profile 的稳态） | `benchmark/src/main/java/com/klsing/zhihu/benchmark/FeedScrollBenchmark.kt` |
| app 侧 `benchmark` buildType（initWith release + debug 签名 + `profileable shell`） | `app/build.gradle.kts`、`app/src/benchmark/AndroidManifest.xml` |
| 测试模块 R8 规则（含 androidx.test 反射保持与缺失类 dontwarn） | `benchmark/proguard-rules.pro` |

有 API 29+ 设备后的运行命令：

```powershell
./gradlew :benchmark:connectedLiteBenchmarkAndroidTest
```

两个已踩过的坑（详见 CLAUDE.md）：

- `com.android.test` 模块的 R8 **不读** `buildType.proguardFiles`，必须用 `testProguardFiles`，否则 missing-class 的 dontwarn 全部无效。
- shared 的 full/lite source set 靠任务名前缀（`assemble|compile|...Full/Lite`）接线；直接调用 `:benchmark:minifyLiteBenchmarkWithR8` 这类不匹配前缀的任务会让 `:shared:compileAndroidMain` 缺 actual 而失败，验证时一律走 `:benchmark:assembleLiteBenchmark`。

| 指标 | 状态 |
| --- | --- |
| 冷启动耗时（`StartupTimingMetric`）、首帧 `frameDurationCpuMs` | 用例就绪，待 API 29+ 设备 |
| 滚动卡顿（`FrameTimingMetric`，P50/P90/P99） | 用例就绪，待设备 |
| 120Hz 下的动效终点与掉帧 | 待设备 |

## 七、怎么重跑

```powershell
Set-Location C:\Users\KLsing\zhihu-pp
$env:JAVA_HOME="C:\Users\KLsing\.toolchains\jdk-21.0.13.1+2"
$env:ANDROID_HOME="C:\Users\KLsing\.android-sdk"
$env:JVM_PERF_BASELINE="1"
./gradlew :shared:jvmTest --tests "com.github.zly2006.zhihu.perf.JvmPerfBaselineTest" --rerun-tasks -q
```

结果在 `shared/build/test-results/jvmTest/TEST-com.github.zly2006.zhihu.perf.JvmPerfBaselineTest.xml` 的 `<system-out>` 里，每行以 `PERF ` 开头。多轮复测时重复执行上面的命令，取中位数的分布而不是单轮值。

## 八、冷启动缓存优先（stale-while-revalidate，2026-12-06）

目标不是把网络请求变快，而是把「用户看到第一屏内容」与「网络第一页到达」解耦：启动先渲染上次会话的首屏快照，网络结果到了再把新内容排到前面。

### 做法

| 环节 | 实现 |
| --- | --- |
| 快照编解码 | `ui/FeedStartupSnapshot.kt`：`encodeFeedStartupSnapshot` / `decodeFeedStartupSnapshot`，格式为 `{savedAtEpochMillis, items}`；只保留前 10 条并丢弃 `raw`，避免多态字段冲突与体积膨胀；兼容上一版的裸数组格式（视为时间未知，仍可用） |
| 磁盘读写 | `ui/FeedStartupCache.kt`：`readFeedStartupCache` / `writeFeedStartupCache`，在 `Dispatchers.Default` 执行，任何失败都按「没有缓存」处理；超过 24h（`FEED_STARTUP_CACHE_MAX_AGE_MILLIS`）按无缓存处理 |
| 缓存文件名 | 首页 `home_feed_startup_cache_<mode>_<accountScope>.json`；关注页 `feed_startup_cache_follow_recommend_<accountScope>.json` / `..._follow_dynamic_...`。空账号落 `guest`，换账号不串内容。旧的无账号维度文件名不迁移——它本身就分辨不出内容属于谁 |
| 上屏与重排 | `BaseFeedViewModel.showStartupCache` 只在列表为空时写入缓存并记住 `startupCacheSavedAtEpochMillis`；网络第一页到达后，单路模式用 `mergeFreshPageOverCached` 按服务端顺序把新页整体排到前面，MIXED 模式由 `MixedHomeFeedViewModel` 在 `joinAll` 后按对象身份判定新旧，调用 `finishStartupCacheRefresh` |
| 重复 key | 新对象顶替旧对象（`addDisplayItems` 原地替换），不再保留缓存里的旧对象——旧对象的 `raw` 已被快照丢弃，留着就再也拿不回来 |
| 写缓存时机 | 只写「当前首屏」`displayItems.take(10)`；`startupCacheSavedAtEpochMillis != null`（列表仍是缓存内容）时不重写，避免每次退后台都用新时间戳给旧缓存续命 |
| 刷新语义 | `autoRefreshHomeOnStartup` 现在只表示「启动后是否联网刷新」，不再表示「跳过缓存」；关掉它时展示缓存但不发请求，打开时（默认）缓存先上屏、随后静默刷新 |
| 清空时机 | 手动刷新、下拉刷新、重选 tab 刷新都会清掉 `startupCacheKeys` / `startupCacheSavedAtEpochMillis` 并清空列表，走原来的骨架屏 → 新内容路径 |
| 横幅优先级 | 有内容且请求失败 → 红色错误横幅（不再要求错误属于连接问题）；否则有缓存时间戳且有内容 → `FeedStaleCacheBanner`（「正在显示上次缓存 · X 前更新」，时间未知时只写「正在显示上次缓存」）。失败或空页不清 `savedAt`——内容确实还是旧的 |

### 同类产品对照

主流信息流客户端（知乎官方、微博、小红书、X/Twitter 一类）普遍采用同一模式：本地快照先出内容，请求回来后增量更新，失败时保留旧内容并提示。区别只在缓存粒度（整页/单卡）与是否展示「上次更新于 X」。本实现选择整页首屏快照 + 最多 10 条，理由是启动阶段只需要填满首屏，更深的缓存收益低于解码与内存成本。

### 设备实测（2026-12-06，设备 `2c322698`）

| 场景 | 结果 |
| --- | --- |
| 首页冷启动（force-stop 后 2.2s 截图） | 卡片、标题、摘要已在屏，顶栏通知角标随网络结果补上，无骨架屏 |
| 首页冷启动 5s | 图片、通知角标补齐，列表顺序保持缓存优先 |
| 首页冷启动 + 缓存横幅 | 缓存先上屏时顶部出现「正在显示上次缓存 · 刚刚更新」，约 6s 后联网成功横幅消失，新内容排到最前（MIXED 重排生效） |
| 关注 → 推荐（首次进入 1.2s 截图） | 缓存卡片已出，横幅为时间未知的「正在显示上次缓存」，联网后消失 |
| 关注 → 动态（冷启动后 1.2s 截图） | 缓存卡片已出，不再长时间停在骨架屏；正常加载时不出现横幅 |
| 飞行模式冷启动 | 缓存内容 + 红色错误横幅「无法连接网络 · 请检查 Wi-Fi 或移动数据是否可用，然后重试。」+ 重试按钮 |
| 恢复网络后点重试 | 错误横幅消失，内容刷新为新结果 |
| 缓存文件 | 确认新格式 `{"savedAtEpochMillis":...,"items":[...]}`，文件名为 `home_feed_startup_cache_mixed_<账号 id>.json`、`feed_startup_cache_follow_recommend_<账号 id>.json` |

已知限制：动态首次请求偶发被服务端重置（本机网络/风控），与缓存逻辑无关；无缓存时仍会走骨架屏。
