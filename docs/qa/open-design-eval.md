# OpenDesign 能否赋能「这也」（zhihu-lite）评估

> 评估对象：https://github.com/nexu-io/open-design
> 评估时间：2026-12-05
> 结论：**可以赋能，但定位是设计侧车，不是代码依赖，也不是性能修复工具。**

## 一、它是什么

OpenDesign 是一个本地优先的 **AI 设计工作区**（TypeScript / Next.js / Electron），核心产物是
HTML/CSS 原型、设计系统、Deck、图片和 HyperFrames 视频；通过 skills / MCP / CLI 连接
Claude Code、Codex、Cursor、OpenCode 等编码 agent。

- 许可证：Apache-2.0，和本项目的 AGPL-3.0 不冲突。
- 不是库：没有 Compose/Kotlin 运行时 API，不能直接接入 Gradle 构建。
- 渲染面：HTML iframe / 浏览器；不是 Android Compose 预览。
- 强项：`DESIGN.md` 设计契约、151 套品牌设计系统、mobile-app / prototype 模板、
  5 维 critique、插件/技能市场、发布素材（PPT/PDF/MP4）。
- 弱项：代码迁移面向 React/Next/Vue 等 Web 栈；Compose/KMP 无原生支持；
  设计系统自带的是通用品牌，不是本项目的 X 蓝 + M3 Expressive。

## 二、能力匹配

| 能力 | 对本项目的价值 | 说明 |
| --- | --- | --- |
| `DESIGN.md` 设计契约 | **高** | 把 `docs/design.md` + `AppTokens.kt` 变成可被 agent 读取的单一契约；可用于审计、原型、review |
| mobile-app HTML 原型 | **高（探索）/ 中（落地）** | 可快速做「首页信息流 / 回答首帧 / 日报阅读」高保真 mockup；仍需手工翻译成 Compose |
| 5 维 critique / design-review | **中** | 主要评审 HTML artifact；需要把截图包成 HTML 或先做原型，不能直接吃 Android 截图 |
| 代码迁移 `od-code-migration` | **低（Compose）** | 需要 `buildCommand`/`testCommand`，目标是 Web 栈；不要把本仓库交给它“自动改 Compose” |
| 发布 / 营销素材 | **高** | HyperFrames 视频、Deck、Release 图、商店截图、Chrome 扩展落地页 |
| CI / 运行时 | **无** | 不要加进 Android 构建或 CI；它是独立设计工具 |

## 三、建议试点（不先改代码）

### 方案 A：轻量试点（推荐，约 1–2 小时，不安装）

1. 从 `docs/design.md` + `AppTokens.kt` 生成一份 **`DESIGN.md` 适配层**（不复制 token，
   只引用本仓库的 source of truth）。
2. 用 `mobile-app` 模板手工/让 agent 做 3 张 HTML mockup：
   - 首页 → 回答的首帧（摘要 / 骨架 / 全文三种状态）；
   - 日报列表 → 日报文章首帧；
   - 设置页 / 信息流卡片（作为对照）。
3. 用 `critique` 的 5 维 rubric 自评，和真机截图并排对比，输出一份“该不该改”的决策记录。
4. 不安装、不接 CI、不改产品代码。

### 方案 B：完整试点（约半天，安装 Windows 桌面版）

1. 安装 OpenDesign Windows x64 桌面版（或 `od mcp install opencode` 接 OpenCode）。
2. 建项目，放入上面的 `DESIGN.md` + 真机截图。
3. 用 mobile-app / prototype 生成 3 张屏幕，跑 critique，导出截图/HTML。
4. 只把**结论**带回 Compose，代码仍手写；不把 OpenDesign 产物提交进仓库。
5. 评估是否长期保留为设计评审工具。

## 四、风险与边界

- **设计漂移**：OpenDesign 的模板是 Web/iPhone 视觉，容易做出“很像但不是 M3 Expressive”的稿；
  必须用自定义 `DESIGN.md` 锁定 X 蓝、8 档圆角、双层字阶、动效 token。
- **品牌资产**：内置设计系统来自第三方品牌，不能把品牌 logo/字体/素材直接搬进 App。
- **数据隐私**：真机截图含信息流内容；上云模型前要脱敏，优先本地模型/本地 agent。
- **工具重量**：Electron/Node 24/pnpm，和 Android 构建无关；不要放进仓库依赖。
- **中文排版**：模板默认西文字体；中文要换成系统字体并检查行高/字重。
- **不解决性能**：本轮首页/日报的慢是网络预取、缓存和 Compose 首帧问题，OpenDesign 帮不上；
  它只能帮助决定“首帧应该长什么样”。

## 五、建议

- 先做 **方案 A**：产出 `DESIGN.md` + 3 张 mockup + critique 结论，成本低、可回退。
- 如果 mockup 对 E8/E7 的视觉决策有实际帮助，再考虑方案 B（安装桌面版）。
- 不把 OpenDesign 加入 Android 构建、CI 或运行时；它是设计评审/原型工具，不是产品依赖。

## 六、试点 A 产出（2026-12-05）

已按方案 A 完成，不安装桌面端：

- `docs/open-design/DESIGN.md`：从 `docs/design.md` + `AppTokens.kt` + `Color.kt` 抽出的便携设计契约。
- `docs/open-design/mockups/article-first-frame.html`：回答首帧 A/B（现状跳变）与 C/D（稳定头部 + 同构骨架）。
- `docs/open-design/mockups/daily-first-frame.html`：日报点击 loading、解析前骨架、预取命中三态。
- `docs/open-design/mockups/settings.html`：设置页平铺分组 vs 搜索常驻 + 常用前置。
- `docs/open-design/critique.md`：5 维评分、逐图问题、是否进入实现的结论。
- `docs/open-design/index.html`：三张原型的入口页，可在 OpenCode 内置浏览器直接看。

验证：三张原型在内置浏览器渲染无 console error，亮/暗两套颜色均可用。
边界：原型只用于对照评审，不替代 Compose 真机截图；`styles.css` 里的装饰性渐变/阴影不属于 token。
