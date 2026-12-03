# Phosphor Icons

应用内全部矢量图标的来源。

- 项目：Phosphor Icons（<https://github.com/phosphor-icons/core>）
- 版本：2.1.1
- 许可：MIT，见同目录 `LICENSE`

## 使用方式

`tools/icons/phosphor/{regular,fill}/` 是从上游 `assets/` 中挑选并**原样复制**的 SVG。
`tools/icons/manifest.json` 维护「旧 Material 图标名 → Phosphor 图标名 + 分类 + 是否生成 Fill 版」的映射。
`tools/gen_icons.mjs` 把 SVG 的 path 数据转成 Kotlin `ImageVector`，输出到
`shared/src/commonMain/kotlin/com/github/zly2006/zhihu/ui/icons/`。

生成命令（在工作区根目录执行，需要 Node.js 18+）：

```bash
node tools/gen_icons.mjs
```

## 规则

- 生成文件禁止手改；改图标请改 `manifest.json` 并重新生成。
- 新增 SVG 时同时更新本文件与 `manifest.json`，并确认上游版本仍是 2.1.1。
- 只在「选中 / 已激活」语义下使用 `*Fill` 实心版本。
- 上游 MIT 许可要求保留版权声明，`LICENSE` 不得删除。
