# 1.2.0 本机模拟器验收报告（2026-12-15）

> 证据目录：`E:\Temp\opencode\zhihu-qa\20261215-1.2.0-emulator\`（截图 27 张 + UI dump，不入库）。
> 判定原则：没登录取不到数据的核心功能一律写「未验」，不以「装上了」冒充通过。

## 一、被测对象与环境

| 项 | 值 |
| --- | --- |
| 设备 | 本机 AVD `pixel36`，`emulator-5554`，`sdk_gphone64_x86_64`，Android 16（API 36） |
| 显示 | 1080×2400 @ 420dpi，竖屏，手势导航 |
| 被测包 | `zhihu-lite.apk`（4,246,787 B，SHA-256 `6529f52e…c44ff`）与 `zhihu-full.apk`（44,427,156 B，SHA-256 `cc018f75…60158`），与 GitHub Release `1.2.0` 资产逐字节一致 |
| 版本 | 两包均 `versionName=1.2.0` / `versionCode=10200`，无 `DEBUGGABLE`；关于页显示 `1.2.0 release, 39674be` |
| 登录态 | 全新安装游客态；无可用知乎账号，未登录 |
| 网络 | 知乎接口对游客返回 `unhuman` 403；`huggingface.co` 在模拟器内无法解析（`unknown host`） |

## 二、结论总表

| 项 | 结论 | 依据 |
| --- | --- | --- |
| Lite 安装与启动 | **通过** | `adb install -r` Success；冷启动进入免责声明 → 登录页 → 先逛逛 → 主页；无崩溃/ANR |
| Full 安装与启动 | **通过（兼容层）** | `arm64-v8a` 包在 x86_64 模拟器经原生桥安装成功；冷启动、游客进入、关于页版本正常，无崩溃 |
| 版本与签名 | **通过** | 关于页 `1.2.0 release, 39674be`；`dumpsys package` 无 DEBUGGABLE；签名证书与 1.1.0 一致 |
| 主题切换与持久化 | **通过** | 外观页切「暗色」立即生效并提示「已切换到暗色」；强杀重启后仍为暗色；已恢复「自动」 |
| 设置页视觉与圆角分组 | **通过** | 亮/暗两套外观页、账号页、系统更新页、推荐过滤页无遮挡/溢出；分组卡片 20dp 圆角 |
| 设置搜索 | **通过** | 输入 `GitHub` 只命中「GitHub Token / 系统与更新」 |
| 屏蔽关键词增删（Lite） | **通过** | 添加 `testblock` 后统计 0→1 且列表出现；删除后回到 0；测试数据已清理 |
| Full 端侧能力入口 | **部分通过** | 「NLP 智能屏蔽」页、AIGC 内容识别页可进入并正常渲染；模型加载失败（`Connection reset`），未能验证加载/推理/耗时 |
| 检查更新 | **未通过（环境受限）** | 页面显示「检查更新失败，点击重试」；同时段 GitHub 匿名 API 返回 403 rate limit，非 1.2.0 回归，未能验证成功提示 |
| 信息流卡片（Stitch 优化） | **未验** | 游客首页被知乎 403 `unhuman` 拦截，无卡片可看 |
| 悬浮球安全留白/避让/拖拽/隐藏态 | **未验** | 需进入文章回答页或收藏随机/朗读队列，均被登录拦截 |
| AI 总结流式/停止/缓存/错误文案 | **未验** | 文章页深链也弹「需要登录」，无内容可总结 |
| 端侧 NLP 耗时基线/关键词提取屏蔽 | **未验** | 无登录内容 + 模拟器无法下载模型（203 MB） |

## 三、已执行步骤与证据

1. **安装/版本**：`adb install -r` 两包均 `Success`；`dumpsys package` 确认版本、ABI、非 debuggable；账号页与关于页截图/XML：`03-account.*`、`20-full-account.*`。
2. **游客态**：首次启动免责声明 `01-launch.*`；确认并「先逛逛」后主页进入「请求被拒绝（风控验证）」错误态 `02-home.*`、`09-relaunch-dark-persist.*`；深链 `https://www.zhihu.com/question/19558026` 弹「需要登录」`08-deeplink-question.*`。
3. **主题**：亮色→暗色即时切换与 Toast `06-appearance-dark.*`；强杀重开仍暗色 `10-account-dark.png`；恢复「自动」后回到亮色 `27-restored-auto.*`。
4. **设置树**：外观与阅读体验含信息流缩略图/信息流样式实时选项 `07-appearance-dark-scrolled.*`；系统与更新 `04-system.png`；推荐系统与内容过滤及屏蔽列表 `12-13-recommend-dark-*.png`、`14-blocklist.*`。
5. **设置搜索**：`26b-settings-search.*`。
6. **屏蔽关键词**：`15-add-keyword.*` → `17-keyword-added.*`（统计 1、列表 `testblock`）→ 删除后统计 0、空态「暂无精确匹配关键词」。
7. **Full 变体**：`18-full-launch.*`、`20-full-account.*`；AIGC 识别页 `22-full-aigc.*`；NLP 智能屏蔽页 `24-full-nlp.*`，状态「加载失败 / Connection reset」，`logcat` 同时出现 `MainActivity: Failed to initialize NLP embedding model`。
8. **崩溃检查**：全程 `logcat` 无 `FATAL EXCEPTION`、无 `ANR in com.klsing.*`。

## 四、仍缺口与建议

- **缺登录态**：1.2.0 的核心改动（信息流卡片、悬浮球、AI 总结、端侧推理）都依赖登录后内容。需要在一台已登录真机（Xiaomi 2210132C）或给模拟器提供登录态后补验；本报告不替这些项签通过。
- **缺模型网络**：模拟器无法解析/连接 `huggingface.co`，full 变体首次下载 203 MB 模型失败；端侧推理耗时基线仍需在能访问模型源的设备上测。
- **检查更新环境**：GitHub 匿名 API 当前 403 rate limit，检查更新失败属外部限流；待限流恢复或用 GitHub Token 复测。
- **环境复原**：Lite 主题已恢复「自动」，测试关键词已删除；两个包保留在模拟器，证据截图不入库。
