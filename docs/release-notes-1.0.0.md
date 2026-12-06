## 这也 1.0.0

首个里程碑版本。按 `docs/secondary-dev-prd.md` 的 F1–F6、U1–U4 与 M0–M6 全量交付：登录与游客态、内容屏蔽、内容过滤、视觉与动效、端侧 AIGC 判定、推荐偏好、合规与发版。

安装包：`qingyue-lite.apk`（推荐，含全部功能）、`qingyue-full.apk`（含完整依赖的实验变体，仅 arm64-v8a）。
覆盖安装可保留登录态与本地数据；数据库 v9 → v10 会自动迁移。

## What's Changed

- feat: 端侧 AIGC 内容识别——本机按文本特征打「疑似 / 高度疑似」标记，默认关闭，可选仅标记 / 降权 / 隐藏
- feat: 推荐偏好——类型权重、话题白名单、作者三态（更多 / 默认 / 少看），设置页可逐条撤销
- feat: 卡片与详情页新增「更多类似」，写入话题与作者正向权重，本地推荐额外回写推荐引擎
- feat: 关于页新增「隐私政策」，全文离线可读；设置搜索同步收录
- feat: 屏蔽规则备份升到 v4，包含话题与作者偏好，旧版备份仍可导入
- 版本号 1.0.0（versionCode 754）

**Full Changelog**: https://github.com/KLsingDis/zhihu-lite/compare/0.32.2...1.0.0

### 已知限制

- 游客态信息流可能被知乎服务端风控拦截（`unhuman`，HTTP 403）；登录后正常，客户端不做绕过。
- macOS 原生宿主与 iOS 目标未在 1.0.0 验证；Android 与桌面 JVM 为已验目标。
- 窄屏内容 push/pop 无空间转场，属既有导航缺口。
- 完整版（full）的 NLP 智能屏蔽需在「屏蔽管理 → NLP 智能屏蔽」手动点「加载模型」，首次从 `huggingface.co` 下载约 100MB 的 ONNX 模型与 tokenizer。网络无法访问 huggingface.co 时（如中国大陆直连）会显示「Connect timeout has expired / 加载失败」，此时该功能不可用，其余功能不受影响。
