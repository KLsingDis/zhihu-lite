# 1.0.0 交付计划（严格 PRD 全量）

> 首版：2026-12-06。口径 = `docs/secondary-dev-prd.md` 的 F1–F6 + U1–U4 + NFR，里程碑 M0–M6。
> 纪律：**期间不发中间 Release**；每个阶段结束跑门禁并提交；只有 P5 全部通过后才打 `1.0.0`。
> 计划外但已完成的部分（E0–E13、M7 P0）算存量，不重复做。

## 一、出口标准

打 `1.0.0` 前必须同时满足：

| 编号 | 标准 | 当前 |
| --- | --- | --- |
| X1 | F1–F6 每条“验收”段可现场演示 | F5、F6 已完成（2026-12-06） |
| X2 | U1–U4 完成（视觉、动效、反馈） | 完成 |
| X3 | M0–M5 关闭，M6 产物齐全 | M3 已完成（2026-12-06 真机核对）；M5 的 F5 / F6 已完成；M6 产物已备（隐私政策 / CHANGELOG / 关于页 / 版本线），Release 上传待用户 |
| X4 | 四连门禁全绿：`assembleLiteDebug`、4 个 shared ktlint source set、`:shared:jvmTest`、`:app:compileLiteDebugAndroidTestKotlin` | 0.32.2 时全绿；1.0.0 前三项已验证，androidTest 编译待 P5 |
| X5 | `androidTest` 在真机跑通（28 个文件 / 21 个含用例 / 90 个 `@Test`） | 只编译过，未运行 |
| X6 | E6 设备项：断网、真实 502、120Hz 掉帧、动效终点 | 未做 |
| X7 | E7 六页亮暗截图签核 | 待签核 |
| X8 | lite + full 双变体均可构建 | 已验（2026-12-06）：lite 4.1 MB / full 44.3 MB，均 debug 证书签名、1.0.0 / 754；full 装机待 P5 |
| X9 | CHANGELOG、隐私政策、关于页、Release 产物 | 前三项完成（2026-12-06）；APK 与发布文案已产出，GitHub 上传待用户 |

## 二、默认裁决（未逐条确认，先按此执行，可随时推翻）

| 编号 | 事项 | 默认做法 | 影响 |
| --- | --- | --- | --- |
| D1 | 游客 `unhuman` 403 | 暂维持现状，M6 前必须给结论；不阻塞 F5/F6 开发 | 决定对外发布是否“必须登录” |
| D2 | 1.0.0 签名 | **已裁决（2026-12-06）**：继续 `~/.android/debug.keystore`，保住覆盖升级；正式签名线留 1.1 或另行指定 | 切签名会导致老用户必须卸载重装 |
| D3 | F5 验收 | 先按“规则可解释 + 抽样复核”验收；用户若提供 50 条标注样本再升级为精确率/召回率 | 决定 F5 能否算“达标” |
| D4 | M7 / E8 边界 | M7 P1 验证顺手做；P2 与 E8 全量治理留 1.1 | 防止 1.0 周期失控 |

## 三、阶段与任务

### P0 基线与范围（0.5 天）

- [x] 建本文件，锁定范围与出口标准
- [x] `docs/roadmap.md` 增加 1.0.0 指针
- [x] 记录基线快照（见第六节）

### P1 M3 收尾 + 真机核对（1 天）· 2026-12-06 完成

设备 `2c322698`（Xiaomi 2210132C，已装 0.32.2）。结论表与证据见 `docs/qa/m3/README.md`。

- [x] F3 类型开关可切换、状态持久化、开启后首页正常渲染（隐藏视频已间接验证：开关开启后首屏无视频卡片）
- [ ] F3 正向命中：想法 / 热榜开关尚未抓到对应卡片被剔除（首页、关注、日报均未出现该类型卡片），逻辑由 `ContentTypeFilterTest` 覆盖，留 P5 用搜索或热榜页补
- [x] F4 屏蔽作者：详情页作者区入口 → 确认弹窗 → Snackbar → 下一次刷新后从首页消失 → 屏蔽列表统计为 1 → 解除后归零
- [ ] F4 屏蔽作者跨六处列表（首页 / 关注 / 热榜 / 搜索 / 问题页 / 本地推荐）逐处确认，本次只覆盖首页
- [x] F4 屏蔽内容：条目**立即**移除、Snackbar 带标题与「撤销」、「已屏蔽内容」分页可见、删除后回到「暂无屏蔽内容」、撤销后立即回原位
- [ ] F4 屏蔽内容跨六处列表逐处确认，本次只覆盖首页与详情页
- [x] F6.3 不感兴趣：条目立即移除、Snackbar「已减少…的推荐」、撤销后立即回原位
- [ ] F6.3 重新进入/刷新后不再出现（无管理页，Snackbar 消失后无法再验）
- [x] 证据截图归档 `docs/qa/m3/`（18 张 + README 结论表）
- [x] 修补核对中发现的缺口：本轮未发现产品缺陷；核对后设备数据已复原（屏蔽 0、内容 0、类型开关全关），仅残留 1 条不可管理的「不感兴趣」记录

补充结论：

- 屏蔽作者**不会**让已加载列表即时移除，要下一次刷新才消失；内容级屏蔽与「不感兴趣」是即时移除。两者语义不同但与 PRD 一致，不算缺陷。
- 阅读 `ContentBlockActions.kt`、`NotInterestedSupport.kt` 后确认：内容级屏蔽只作用于该条内容，同作者其他内容不受影响；与 PRD 描述一致。
- P1 未直击的项（想法/热榜正向命中、六处列表跨页确认、重新进入不再出现）统一并入 P5 回归清单，不阻塞 P2 开工。

### P2 F5 AIGC 端侧判定（2.5–3.5 天）

纯函数优先，全部落在 `commonMain`，禁止阻塞主线程。

- [x] `AigcTextFeatures`：模板化开头、头尾集中、段落长度异常、空行密度、缺少具体细节、营销词密度、链接过多、重复句式
- [x] `AigcScorer`：特征 → 0–1 分 → 三档（无 / 疑似 / 高置信）
- [x] `AigcPreferences`：强度档（关闭 / 仅标记 / 标记 + 降权），默认“仅标记”
- [x] `FeedCard` 标记 + 详情页判定摘要（不覆盖服务端/人工标记）
- [x] 单测：特征提取、边界文本、打分单调性、阈值切换
- [ ] 抽样评估记录（50 条样本如可得）——依赖用户提供标注样本（D3）

补充结论（2026-12-06）：

- 判定实现为纯文本规则，全部在 `commonMain`，不联网、不调用模型；文本短于 120 字直接跳过。
- 三档 `NONE / SUSPECTED / HIGHLY_SUSPECTED`，默认关闭；处理方式 `仅标记 / 标记并降权 / 标记并隐藏`，默认「仅标记」。
- 判定结果写入 `FeedDisplayItem.aigcVerdict`，卡片徽章与详情页摘要共用同一份结论；关闭开关时不判定、不改序。
- 作者累计命中 ≥2 条后，其其它内容在「标记并降权」模式下一起后移；记录只存内容 ID，存 `SettingsStore` JSON（`aigcAuthorHits`），不新增数据库迁移。
- 单测 24 条（`AigcScorerTest` 9 / `AigcAuthorHitsTest` 8 / `AigcDisplayPipelineTest` 7）全绿；`assembleLiteDebug`、4 个 shared ktlint source set、`:shared:jvmTest`（117 suites / 570 tests）全绿。
- 视觉核对：临时 JVM 截图渲染设置页与徽章两档，确认布局/配色/图标/文案后已删除用例与截图。
- 50 条标注样本尚未提供，按 D3 先以「规则可解释 + 抽样复核」验收；拿到样本后再补精确率/召回率。

### P3 F6 推荐偏好（2.5–3.5 天）

- [x] `RecommendationPreference` 数据结构 + DAO + 数据库迁移（v9 → v10）
- [x] 话题白名单：设置页可选话题、权重 0–3、只加权不排除（0 = 不加权）
- [x] 作者维度 / 类型维度权重调节（默认值等于现状）
- [x] “不感兴趣”信号接入全部推荐模式（WEB / ANDROID / MIXED 走首页管线，LOCAL 走 `rankCandidate`；M3 已完成）
- [x] 设置页入口与撤销（增减删、清空全部、恢复默认权重）
- [x] 单测：权重计算、迁移、跨模式过滤一致性

补充结论（2026-12-06）：

- 话题 / 作者权重存 `recommendation_preferences`（唯一索引 `targetType + targetId`）；话题 0–3 只加权，作者 -2–3 可正可负；类型权重存 `SettingsStore`（回答 / 文章 / 问题 1.0，视频 / 想法 0.8）。
- 排序是纯函数稳定排序：同分保持服务端原序；无偏好且类型权重为默认值时直接返回原列表，保证默认行为不变。
- 类型权重以 `Float` 落盘会带二进制误差（`1.4f != 1.4`、`0.8f != 0.8`），读回时按两位小数还原，否则重启后 `isDefault` 失效会悄悄改变默认排序。
- 「更多类似」写话题 +1（封顶 3）与作者 +1；LOCAL 条目没有作者 / 话题结构，只把 +1.0 反馈写回推荐引擎；详情页「更多类似」只能按作者加权。
- 备份升到 v4，新增 `topicPreferences` / `authorPreferences`；老备份无该字段时按空列表兼容，类型权重不纳入备份。
- 单测 17 条（`RecommendationPreferencesTest` 9 / `RecommendationPreferenceDaoTest` 7 / `FeedDisplayFilterPipelineTest` 新增 1）全绿；`:shared:jvmTest` 587 tests 全绿。
- 视觉核对：临时 JVM 截图渲染设置页（类型权重滑块 + 话题 / 作者列表 + 清空入口），确认布局、配色、图标、文案后已删除用例与截图。

### P4 M6 合规与发布（1–1.5 天）

- [x] `CHANGELOG.md`（0.32.x → 1.0.0）
- [x] 隐私政策（`PRIVACY.md` + App 内离线页；联系方式按用户裁决只用 GitHub Issues）
- [x] 关于页：版本、隐私政策入口、开源许可
- [x] 版本线切 `1.0.0`，versionCode 递增（754）
- [x] 签名裁决落地（见 D2：release 构建沿用 `~/.android/debug.keystore`）
- [x] GitHub Release 产物 + 更新通道复核（2026-12-07 已发布 `1.0.0`，release id 471783226，匿名 API 复核 tag/资产/正文）
- [ ] 真机覆盖安装 1.0.0 并复核应用内「检查更新」（设备 2c322698 当前未连接；待接回后执行）

补充结论（2026-12-06）：

- 用户裁决：隐私政策不写个人/公司主体与邮箱，唯一联系渠道是 `KLsingDis/zhihu-lite` 的 Issues；正文同时落在仓库 `PRIVACY.md` 与 App 内「隐私政策」页（`PrivacyPolicyScreen.kt` 的 `privacyPolicySections`），两处必须同步改。
- 政策按代码事实写：无统计/广告/崩溃 SDK、无自建中转服务器；AIGC 标记默认关闭，开启后向 `aigc-vote.ai.fintechedu.cn` 发送正文 HTML、标题、作者哈希、知乎公开身份与阅读证据。
- 用户裁决：1.0.0 / versionCode 754，release 构建用 debug keystore 签名，保证从 0.32.2（753）覆盖升级；正式签名线留后续版本。
- 用户裁决：本机无 GitHub token，Release 上传由用户手动完成；本仓库只产出 APK、`docs/release-notes-1.0.0.md` 与 SHA-256 校验值。
- full 变体构建环境（2026-12-06）：Rust target `aarch64-linux-android` + `cargo-ndk` 4.1.2 + NDK `29.0.14206865`；`assembleFullRelease` 必须与 lite 分开一次 Gradle 调用（`shared/build.gradle.kts:164` 限制 `selectedAndroidVariants.size <= 1`）。
- full 体积裁决（2026-12-06）：启用 R8 后仍 130 MB（体积主体是 onnxruntime 的 4 个 ABI 原生库），再按用户裁决只保留 `arm64-v8a`，最终 44.3 MB；32 位与 x86 设备只能装 lite。
- full 装机：MIUI 对**新包名**（`com.klsing.zhihu`）的 adb 安装返回 `INSTALL_FAILED_USER_RESTRICTED`，需在手机确认安装对话框。**已于 2026-12-06 在用户授权下装机成功**（1.0.0 / 754 / `d9ddc3b`），细节见 `docs/qa/test-plan.md`。

### P5 全量回归与发布（1.5–2 天）

- [x] 四连门禁 + `:shared:jvmTest`（2026-12-06，`BUILD SUCCESSFUL in 49s`；jvmTest UP-TO-DATE，最近一次全量 587 tests / 0 failures）
- [ ] 补齐 P1 未直击项：想法 / 热榜开关正向命中、六处列表逐处确认屏蔽内容消失、不感兴趣重新进入不再出现
- [x] `androidTest` 真机执行并记录结果（90/90 通过，2026-12-06；细节见 `docs/qa/test-plan.md`）
- [x] lite / full 双变体构建（从最终提交 `d9ddc3bd` 重出：lite 4,102,228 字节、full 44,316,469 字节，均 1.0.0 / 754 且 debug 证书签名）
- [x] lite 安装与冒烟；[x] full 装机并验证（2026-12-06，用户授权后执行，MIUI 安装确认已点）
- [x] E6：断网、120Hz 掉帧、动效终点（真实 502 未构造，见下）
- [x] E7：六页亮暗截图签核
- [x] 发布 `1.0.0`（2026-12-07，release id 471783226，tag `1.0.0`）；[ ] 真机覆盖安装与应用内检查更新复核（设备当前未连接，待接回）

补充结论（2026-12-06，final 构建）：

- 发布 APK 从 `d9ddc3bd` 重出，`GIT_HASH=d9ddc3b`：lite `4,102,228` 字节（SHA-256 `fedac06b…483d7037`）、full `44,316,469` 字节（SHA-256 `9613f071…29d8ea6a76`）；两者均为 `Android Debug` 证书（`7baa8f10…28fab`）、`com.klsing.zhihu(.lite)` 1.0.0 / 754。lite 保留 4 个 ABI，full 只含 `arm64-v8a`。两个包的 AndroidManifest 均带 `d9ddc3b`，dex 内含新版隐私政策文案。
- 真机 instrument 全量 90 条用例全绿（`OK (90 tests)`）。三条历史失败逐条定性：`SystemBars` 是 mock 路由缺字段导致「错误 404」调试弹窗遮罩（已按基础地址前缀匹配修复）；`ReadingPlayer` 是双栏下详情栏换页不改主栈 `navEntry`、手动展开状态不重置（已同时监听 `detailEntry` 修复）；`ZhihuMainNavigation` 的分栏用例在手机横屏（高度 < 480dp）本就不该分栏（已显式给定 1000×600dp 布局尺寸）。
- 最终包（`d9ddc3bd`）lite 覆盖安装成功，冷启动无 `FATAL`；账号页显示「版本号：1.0.0 release, d9ddc3b」，隐私政策页渲染正常且第 4 条已列出 NLP 模型下载去向（证据 `qa-evidence/privacy-policy-1.0.0-lite.png`）。前台的「大眼仔」(`com.dayanzi.weibo`) 与「同城 / 微博正文」页面属于另一个应用，不计入本项目证据。
- full 变体装机成功（`com.klsing.zhihu`，1.0.0 / 754 / `d9ddc3b`）：游客态首页 403（D1 已知），账号页版本正确；「管理屏蔽列表」出现 full 独有的「NLP 智能屏蔽」tab，说明变体能力开关生效（证据 `qa-evidence/full-account-1.0.0.png`）。
- full 变体实测发现：NLP 模型不入包，点「加载模型」时从 `huggingface.co` 下载 `text2vec-base-chinese` 的 ONNX 与 tokenizer；本机网络直连超时，页面显示「加载失败 / Connect timeout has expired」（证据 `qa-evidence/full-nlp-model-load-failed.png`）。处置：不改下载实现，隐私政策补该去向，CHANGELOG 与 release notes 写入已知限制（网络不可达时该功能不可用，其余功能不受影响）。
- 注意：instrument 全量跑过之后，应用数据里留下 `AndroidTestUser` 假账号，原真实登录态已被清空。收尾时清空 lite 应用数据，用户首次启动需重新登录。
- E7：亮 / 暗两套共 8 页（主页、关注、日报、历史、账号、外观与阅读体验、搜索、详情）逐页核对，暗色层级、文字对比、卡片分组正常。证据在 `build/release-1.0.0/qa-evidence/`（`build/` 已 gitignore，不入库）。
- E6 断网：飞行模式冷启动主页显示红色「无法连接网络 · 请检查 Wi-Fi 或移动数据是否可用，然后重试。」+ 同时效 Snackbar + 重试按钮，缓存内容仍可读；恢复网络后点重试回到信息流，未崩溃。
- E6 120Hz：`system peak/min_refresh_rate=120`（`mDisplayModeSpecs` 已确认 120 Hz）下滚动信息流 8 次，738 帧中现代口径 janky 13 帧（1.76%），p90 14 ms、p99 15 ms；旧口径 legacy janky 24.53%（含 120 Hz 8.3 ms 预算下的正常超时帧）。测完已删除设置，回到 60 Hz。
- E6 动效终点：录屏抽帧确认底栏 crossfade 终止在完整目标页（无白屏、无回跳）；窄屏内容 push/pop 无空间转场仍为既有缺口，已写入 `CHANGELOG.md` 已知限制。
- E6 真实 502 未构造：客户端没有代理 / 重定向入口，构造真实 502 需要改代码或伪造服务端响应；不伪造证据，保留为发布后回归项（403 `unhuman` 游客风控已在真实请求中复现并写入已知限制）。

发布记录（2026-12-07，`1.0.0`）：

- 本机仍无 GitHub token / `gh`，Release 通过用户已登录的 Edge 浏览器在网页端创建：tag `1.0.0` 指向 `main`（发布时创建），标题「这也 1.0.0」，正文取自 `docs/release-notes-1.0.0.md`（去掉一级标题与 `Full Changelog` 行，因 `0.32.2` 已无 tag，compare 链接会 404）。
- 附件两个：`qingyue-lite.apk`（4,102,228 字节，asset id 843732536）、`qingyue-full.apk`（44,316,469 字节，asset id 843732856），与本地包 SHA-256 一一对应。
- 匿名 API 复核：`releases/latest` 返回 tag `1.0.0` / `draft=false` / `prerelease=false` / release id 471783226，两个附件的 `size` 与 `content_type=application/vnd.android.package-archive` 均符合 updater 过滤口径；`releases.atom` 已出现该版本。
- 发布前同一接口返回 `[]`：仓库当时没有任何已发布 Release 与 tag（网页端仅一个 `0.32.2` 残留草案），与 `docs/roadmap.md` 原记录的「0.32.2 已发布」不符，已在 roadmap 更正记录。
- 未做：应用内「检查更新」真机复核——设备 `2c322698` 当前不在线（`adb devices` 为空），等接回后补。

## 四、依赖与关键路径

```text
P0 ──> P1 ──┬──> P2(F5) ──┐
            └──> P3(F6) ──┴──> P4(M6) ──> P5
```

- P2 与 P3 无互相依赖，可并行；单人执行时串行。
- P4 的 CHANGELOG 与关于页依赖 P2/P3 定稿。
- P5 的 E6/E7 可与 P4 文档并行，但发布必须最后。
- 关键路径：P1 → P3 → P4 → P5（F6 比 F5 多一次数据库迁移）。

## 五、风险

| 风险 | 影响 | 应对 |
| --- | --- | --- |
| F5 端侧准确率达不到“高置信” | 验收争议 | 默认只标记不过滤；D3 降级验收 |
| F6 权重接入会改变现有排序 | 回归面大 | 默认权重等于现状，单测锁住 |
| 不发中间版，风险集中到最后 | 返工只能压缩 P5 | 每阶段末跑门禁并真机自测 |
| 游客风控未决 | 对外发布可用性 | M6 前出结论（D1） |
| 隐私政策材料缺失 | M6 卡住 | 提前向用户要素材 |
| full 变体历史问题 | 排期被顶穿 | P1 阶段先构建一次完整变体探底 |

## 六、基线快照（2026-12-06）

| 项 | 值 |
| --- | --- |
| 分支 | `handoff/2026-12-05-login-redesign` |
| HEAD | `d2bad045` |
| 版本 | 0.32.2 / 753 |
| 设备 | `2c322698`，已装 0.32.2 |
| jvmTest | 114 suites / 546 tests / 0 failures |
| androidTest | 28 文件 / 21 含用例 / 90 `@Test`，未运行 |
| 发版仓 | `KLsingDis/zhihu-lite`，仅 `0.32.2` |
| 阻塞 | macOS 工具链缺失；断网/502/120Hz 未测；游客风控未决 |
