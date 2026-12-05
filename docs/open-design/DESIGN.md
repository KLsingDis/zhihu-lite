# 这也 · DESIGN.md（OpenDesign 适配层）

> 这是给 OpenDesign / 设计 agent 读的**便携设计契约**。
> 真正的 source of truth 是：
> - `docs/design.md`（设计系统说明）
> - `shared/src/commonMain/kotlin/com/github/zly2006/zhihu/theme/AppTokens.kt`（数值）
> - `shared/src/commonMain/kotlin/com/github/zly2006/zhihu/theme/Color.kt`（X 调色板）
>
> 如果本文件与上述文件冲突，以代码为准，并同步修正本文件。HTML mockup 只能近似，
> 不能替代 Compose 真机截图。
>
> 已知偏差：`docs/design.md` 写「信息流卡片 / 分组容器 20dp」，但代码实际使用
> `AppTokens.shapes.large` = 16dp。本文件按代码写 16dp，`docs/design.md` 待单独修正。

## 1. 视觉主题

**信息优先的 X 时间线 + Material 3 Expressive。**

- 单一强调蓝 `#1D9BF0`；状态色只表达语义，不跟随主题色。
- 层级靠字号、字重、留白、`surfaceContainer*` 灰阶差，不靠阴影和描边堆叠。
- 大圆角、连续曲率、克制的动效；不做装饰性表演。
- 亮色和暗色都是 X 身份色，不用第三方品牌色。

## 2. 颜色

### 亮色

| 角色 | 值 |
| --- | --- |
| primary / onPrimary | `#1D9BF0` / `#FFFFFF` |
| background / onBackground | `#FFFFFF` / `#0F1419` |
| surfaceContainerLow | `#F7F9F9` |
| surfaceContainer | `#F2F5F6` |
| surfaceContainerHigh | `#ECF0F1` |
| surfaceContainerHighest | `#E6EBED` |
| onSurfaceVariant | `#536471` |
| outline / outlineVariant | `#CFD9DE` / `#EFF3F4` |
| primaryContainer / onPrimaryContainer | `#D7EEFC` / `#0A3D5C` |
| error | `#F4212E` |

### 暗色（X dim）

| 角色 | 值 |
| --- | --- |
| primary / onPrimary | `#1D9BF0` / `#FFFFFF` |
| background / onBackground | `#15202B` / `#F7F9F9` |
| surfaceContainerLow | `#1A242F` |
| surfaceContainer | `#1E2732` |
| surfaceContainerHigh | `#263340` |
| surfaceContainerHighest | `#2C3A48` |
| onSurfaceVariant | `#8B98A5` |
| outline / outlineVariant | `#6B7A88` / `#38444D` |
| primaryContainer / onPrimaryContainer | `#0B3A55` / `#CFE9FB` |
| error | `#FF5C67` |

### 语义色（亮暗同值，不跟随种子色）

| Token | 值 | 用途 |
| --- | --- | --- |
| success | `#00BA7C` | 朗读中、成功 |
| danger | `#F4212E` | 删除、危险 |
| bookmark | `#FF7A00` | 已收藏 |
| like | `#F91880` | 喜欢 |
| warning | `#FF7A00` | 提醒 |

## 3. 排版

中文系统字体栈：`-apple-system, "PingFang SC", "Noto Sans CJK SC", "Microsoft YaHei", sans-serif`。
数字/代码可用等宽字体，但正文不混用。

| 层级 | 字号 / 字重 | 行高 | 用途 |
| --- | --- | --- | --- |
| 页标题 | 26sp / 700 | 1.2 | 首页、关注、热榜、设置页标题 |
| 文章标题 | 26sp / 700 | 1.25 | 回答/文章详情标题 |
| 卡片标题 | 17sp / 600 | 1.4 | 信息流标题，最多 3 行 |
| 正文 | 15sp / 400 | 1.6 | 回答、文章 |
| 作者名 | 15sp / 600 | 1.4 | 卡片作者行 |
| 次要信息 | 13sp / 400 | 1.4 | 时间、赞同数、来源 |
| 分组标题 | 13sp / 600 | 1.4 | 设置页分组 |
| 说明文字 | 13sp / 400 | 1.5 | 设置项描述 |

长文本必须给上限并省略，不许把卡片撑成整屏；正文允许自然换行。
强调优先用 `*Emphasized` 字重（500/600），不要手写 700 造成中文笔画糊。

## 4. 形状

| 档 | 圆角 | 用途 |
| --- | --- | --- |
| extraSmall | 4dp | 徽标、小标签 |
| small | 8dp | 输入框内元素、缩略图 |
| medium | 12dp | 小卡片、菜单项 |
| large | 16dp | 信息流卡片、分组卡、浮层工具条 |
| extraLarge | 20dp | 弹层、对话框 |
| largeIncreased | 24dp | 大对话框、底部弹层 |
| extraLargeIncreased | 28dp | 全屏浮层顶部、评论面板顶角 |
| extraExtraLarge | 32dp | 特大型沉浸式容器 |
| full | 50% | 按钮、胶囊、筛选 chip、头像 |

输入框用 16dp（独立语义位 `field`）；全圆从 `AppTokens.pill` 取，不要写 `RoundedCornerShape(50)`。

## 5. 间距与网格

- 间距阶梯：4 / 8 / 12 / 16 / 24 / 32dp。
- 页面左右边距 16dp；卡片内边距 12–16dp；同组元素 8dp；组间 24dp。
- 信息流：头像 40dp，头像列 + 12dp 间距，分割线从正文左边缘起（inset 68dp）。
- 设置页：行高约 52dp，图标块 36dp，分组容器 20dp。
- 正文最大行宽 720dp 居中；≥840dp 单栏列表最大 840dp 居中。

## 6. 组件

- `AppScaffold` / `AppTopAppBar` / `FeedTopBar` / `AppMainNavigationBar`
- `AppButton` / `AppIconButton` / `AppFloatingActionButton`
- `AppSwitch` / `AppCheckbox` / `AppRadioButton` / `AppSlider` / `AppSegmentedChoice`
- `AppCard` / `AppTextField` / `AppPrimaryTabRow`
- `AppAlertDialog` / `AppDropdownMenu` / `MyModalBottomSheet`
- `SettingItem*` / `FeedCard` / `AppSkeleton` / `AppErrorState` / `AppOfflineBanner`

关键尺寸：

| 位置 | 尺寸 |
| --- | --- |
| 底栏高度 | 80dp（不含系统手势区），必须有文字 |
| 信息流顶栏 | 64dp，标题 headlineSmall + Bold，左右 20dp |
| 信息流卡片 | 16dp 圆角（`AppTokens.shapes.large`），头像列固定占位，分割线从正文左边缘起 |
| 设置页图标块 | 36dp 圆角方块（`form.iconTileSize`），分组容器 16dp（`shapes.large`），开关行整行可点 |
| 开关滑块 | 开启画对勾，关闭不画图标 |

## 7. 动效

- 时长档：instant 50 / fast 150 / base 200 / slow 300 / ambient 900ms。
- 交互式位移/形变读 `MotionScheme.expressive()`；不手拼 spring 参数。
- 底栏点击 = 200ms 原位 crossfade，无空间位移；横滑 = 纯空间跟手。
- 卡片 → 详情共享元素：标题 `sharedBounds`、头像 `sharedElement`，两端类型必须一致。
- 长文顶栏 enterAlways：下滑收起、上滑展开、跟手。
- 减少动效：系统 `ANIMATOR_DURATION_SCALE == 0` 时 spatial → snap，effects 保留。

## 8. 状态契约

每个取数据的区域必须有四种状态：

| 状态 | 表现 |
| --- | --- |
| 加载（首次） | 骨架屏，结构与真实内容一致，不抖动 |
| 加载（已有内容） | 底部小指示器，内容保留 |
| 空 | 一句说明 + 一个可行动作 |
| 错误 | 中文主文案 + 重试 + 可展开技术详情 |
| 离线（已有内容） | 顶部横幅，不顶掉列表 |

错误态优先级高于骨架屏；有内容时优先横幅而非整页错误。

## 9. 禁止

- 业务页面直接使用原生 M3 控件绕过语义组件。
- 裸 dp 圆角、裸毫秒时长、裸 `Color(0xFF...)`（主题/状态色除外）。
- 用阴影表达层级；用底色差。
- 为了“高级感”引入紫色渐变、玻璃拟态堆叠、无意义微标签。
- 把 HTML mockup 的像素当成 Compose 的实现契约；以 Compose 真机截图和 `AppTokens` 为准。
