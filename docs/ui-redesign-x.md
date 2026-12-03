# UI 重做方案：借 X（Twitter）的时间线语言

> 对应 PRD 的 U2（改 UI）。本文只讲"信息怎么排、间距怎么给、颜色怎么收"，
> 不涉及功能新增。落地顺序见最后一节。
>
> 现状更新：Miuix 与 Liquid Glass 两套风格已按决策删除（`docs/roadmap.md` E1），
> 文中提到"三套风格 / 玻璃材质"的段落是当时的对照记录，当前只有单一 Material 3 外观。

## 一、现在为什么不好看

不是配色问题，是三件事叠在一起。

1. **信息层级是倒的。** `FeedCard` 的 `divider` 样式（默认值）先给 16sp 粗标题，
   再给 20dp 小头像 + 作者名，最后才是正文。用户扫列表时先读到一句被截断的标题，
   不知道是谁写的、值不值得看。X 的顺序是"人 → 内容"，头像 40dp 在最左边。
2. **每条都在一个盒子里。** 卡片样式是 `elevation = 2.dp` + `CardDefaults.shape`(12dp)
   + 外层再套 16dp padding，卡片里还有 8dp padding。分割线样式则用 `0.3.dp`
   全宽细线——在高 dpi 屏上几乎不可见，于是整屏看起来是"一坨字糊在一起"。
   要么线看得见，要么不要线，0.3dp 是最差的选择。
3. **视觉噪音多。** 顶栏是一个 38dp 高的灰色胶囊搜索框 + 4dp 阴影（M3）；
   摘要右缩略图用 `weight(1f)` 抢走 1/3 宽度，正文被压成窄条；
   作者名 14sp 灰色、正文 14sp、详情 12sp，三个字号挤在一起，没有对比。

## 二、X 借鉴什么，不借鉴什么

**借鉴（结构和节奏）：**

- 左头像列 + 右内容列，头像 40dp，顶部对齐，不与内容同行居中。
- 作者名粗体 + 灰色次要信息接在同一行（`作者 · 1.2 万赞同 · 12 分钟前`）。
- 分割线只做"内容列宽"，从内容左缘起（不从屏幕左边起），1dp 可见但安静。
- 全站只有 3 档字号（标题 20 / 正文 15 / 次要 13），靠字重和颜色分主次。
- 按钮是等距图标，触控区最小 40dp，图标本身 18–20dp。
- 列表无卡片、无阴影；点击反馈是轻微的底色变化，不是大面积水波纹。

**不借鉴（会破坏知乎内容形态）：**

- 不做"全站只有黑白蓝"。动态取色（Monet）保留为可选项，默认仍用 X 蓝身份色；
  X 的克制来自结构和中性表面，不来自把强调色砍掉。
- 不做只有图标的操作栏强行塞赞/评论数——信息流接口只给一段
  `details` 文本，解析数字容易错。先做灰色 meta 行，等 F6 做负反馈时再一起补。
- 不把正文做成 15sp 无标题的长文。知乎的标题是有效信息，保留，只是降级为
  "引用式标题"（17sp 半粗，最多 2 行）。

## 三、新增 token（`AppTokens`）

```kotlin
@Immutable
data class AppFeedMetrics(
    val avatarSize: Dp = 40.dp,       // 头像
    val avatarGap: Dp = 12.dp,        // 头像与内容列间距
    val rowPaddingH: Dp = 16.dp,      // 行左右外边距
    val rowPaddingV: Dp = 12.dp,      // 行上下内边距
    val hairline: Dp = 1.dp,          // 分割线粗细（0.3dp 不可见，弃用）
    val thumbnailSize: Dp = 88.dp,    // 右侧缩略图
) {
    /** 分割线起始缩进 = 左边距 + 头像 + 间距，与 X 一致。 */
    val dividerInset: Dp get() = rowPaddingH + avatarSize + avatarGap
}
```

字号不进 token，直接用 `MaterialTheme.typography` 的 titleMedium / bodyMedium /
labelMedium 三档，避免再造一套。

分组列表（设置页）另有一组尺寸，保证三种风格的同一个设置页节奏一致：

```kotlin
@Immutable
data class AppFormMetrics(
    val rowPaddingH: Dp = 16.dp,      // 行左右内边距
    val rowPaddingV: Dp = 10.dp,      // 行上下内边距
    val rowMinHeight: Dp = 32.dp,     // 单行内容最小高度 → 约 52dp 行高
    val groupTitleHorizontal: Dp = 8.dp,
    val groupTitleTop: Dp = 8.dp,
    val groupTitleBottom: Dp = 6.dp,
    val hairline: Dp = 1.dp,          // M3 实线；玻璃/Miuix 仍用 0.5dp 发丝线
    val dividerInset: Dp = 16.dp,     // 分割线与行内文字起点对齐
)
```

## 四、`FeedCard` 时间线解剖

```
┌ 16 ┬────────────────────────────────────────────────────────┐
│    │ (40) 头像  作者名(15,W700) · 徽章 · 1.2万赞同    [⋯]   │  ← 40dp 触控
│    │            标题(17,W600) 最多 2 行           ┌────┐    │
│    │            摘要(15, 行高 1.5) 最多 4 行      │88×88│   │
│    │                                              └────┘    │
└────┴────────────────────────────────────────────────────────┘
      ← 分割线从这里开始（68dp 缩进），1dp
```

- 行高 ≈ 12 + 40 + 12；有标题/图片时自然撑高。
- `⋯` 从底部 details 行移到作者行右端，触控区 40dp（现在 24dp，点不中）。
- 选中态用 `secondaryContainer.copy(alpha = 0.35f)` 铺满整行，替代现在的整卡变色。
- 摘要在无缩略图时占满内容列；有缩略图时右侧 88dp 方块、12dp 圆角、顶部对齐。

## 五、首页顶栏

现在：`Surface(shadowElevation = 4.dp)` 里放一个 38dp 灰色胶囊搜索框 + 头像。

改成：一行 52dp，左边标题「知乎轻阅」`titleLarge` W700，
右边两个 40dp 图标按钮（搜索、通知）。没有阴影、没有胶囊。

不新增账号按钮：账号面板目前只在 `duo3HomeAccount` 分支渲染，加一个点了没反应的按钮比不加更糟。

搜索从"占一整条的高亮框"降级为一个图标，页面立刻少一块灰色。
搜索入口的测试 tag（`HOME_SEARCH_BUTTON_TAG`）保留在图标按钮上，现有用例不用改。

滚动时标题淡出/缩小属于动效阶段（见第六节），第一版先静态。

## 附：关注 / 热榜顶栏与骨架屏

关注页、热榜页原来各自处理状态栏留白（关注是给 TabRow 加 top padding，热榜干脆没有标题）。
现在三页共用 `FeedTopBar`：一行 52dp，标题 `titleLarge` W700，`topInset` 由调用方传
`innerPadding.calculateTopPadding()`。材质由风格决定——Material3 `surface`，
Miuix `chromeSurface(floating = false)`，Liquid Glass 把右侧动作组收进一块浮空玻璃胶囊。

首屏加载态统一换成列表骨架（`FeedSkeletonList`）：

- 行结构 = 40dp 头像 + 文本列（作者行 12dp、标题两行 16dp、来源行 12dp），
  行内边距、头像间距、分割线缩进全部取自 `AppFeedMetrics`，和真实卡片对齐。
- 整列只跑一条动画时钟（`rememberSkeletonAlpha()`），透明度在 `drawBehind` 里读，
  动画帧不触发重组。
- 只在「列表为空且还有下一页」时渲染：真·空列表和错误态不会被骨架盖住。
- 热榜条目没有头像，传 `showAvatar = false`，文本列直接占满整行。

## 六、暗色与主题色

暗色不是"把浅色调暗"，层级关系必须重算，否则卡片会融进背景。

| 情形 | 做法 | 原因 |
| --- | --- | --- |
| 默认（未开启动态取色） | X 蓝 `#1D9BF0` + X 手工中性表面 `xColorScheme` | 应用身份色；旧版本默认种子色会一次性迁移，见下 |
| 主动开启动态取色 | 沿用壁纸色，独立成组 | 用户显式选择，覆盖默认身份色 |
| 自选非默认主题色 | 按 `PaletteStyle.Fidelity` 派生 | TonalSpot 会把 X 蓝洗成灰蓝 `#31628D`，用户选了主题色却看不出 |
| 自定义背景色 | 逐通道 sRGB 混合重算 `surfaceContainer*` / `outline*` / `onSurfaceVariant`，`onSurface` 随背景明暗翻转 | Compose 的 `lerp` 走 Oklab，深色端 4%~13% 的层差会被压到几乎不可见 |
| 纯黑背景 | 直接用 X lights-out 固定灰阶（`#16181C` / `#1C1F23` / `#22262B`），不按比例推导 | 近白 `onSurface` 混 4% 在纯黑上只有个位数通道差 |
| 默认暗色背景 | `#15202B`（X dim） | 与 `#000000` 视觉档位区分开 |

浅色默认背景保持 `#FFFFFF`；`outlineVariant` 按背景明暗取 0.07（浅）/ 0.12（深），保证深色下的分割线可见。

升级迁移：旧版本把默认种子色 `#2196F3`、默认暗色背景 `#121212` 写进了偏好。启动时只迁移"恰好等于旧默认值"的键（改为 `#1D9BF0` / `#15202B`），用户真正自选过的颜色保持不动；迁移后再读到的已是新值，因此只发生一次。

## 七、和三套 UI 风格的关系

原则：**结构统一，材质各自保留。**

| 风格 | 信息架构 | 材质 |
| --- | --- | --- |
| Material3 | 时间线 | 默认 X 身份色；动态取色为可选；只把分割线换成 `outlineVariant` |
| Miuix | 时间线 | 仍是 Miuix 分组卡片的圆角与底色，内层换成时间线排列 |
| Liquid Glass | 时间线 | 玻璃浮层保留，卡片内改成时间线（现在 `duo3CardLayout` 已强制走另一套排版） |

不新增第 4 套"极简"风格：三套已经够多了，再加一套等于把维护成本翻倍。

## 八、分期与验收（进度）

| 期 | 内容 | 验收 | 状态 |
| --- | --- | --- | --- |
| P1 | 首页信息流 + 顶栏 | 三风格离屏截图人工比对；`assembleLiteDebug` + 全量 `jvmTest`；不新增外观单测 | 已完成：`FeedCard` 时间线重排、52dp 顶栏图标行 |
| P2 | 回答页作者区、顶栏标题、次要信息行距 | 同上 | 已完成第一轮：作者区字号层级、返回键去灰底、两行顶栏标题收缩两档 |
| P3 | 设置页分组、行高、分隔线 | 同上 | 已完成：分组标题 13sp 灰、52dp 行高、三风格统一切线分隔线、取值行补值与箭头 |
| U2.6 | 骨架屏 + 关注/热榜顶栏收敛 | 同上（骨架与顶栏单独离屏截图核对 Material3 / Miuix） | 已完成：`AppSkeleton` / `FeedSkeletonList` / `FeedTopBar` 接入首页、关注、热榜、搜索 |
| U2.7 | 暗色与主题色校正 | 暗色单独离屏截图核对 dim / 纯黑 / 自定义背景三档，逐档取色验证层级差 | 已完成：X 调色板、逐通道混合、纯黑固定灰阶、`Fidelity` 保留饱和度 |
| P4 | 动效 token（时长/缓动）、按压反馈、tab 指示条、共享元素 | 录屏或逐帧截图 | 未开始 |

纯展示层不写单测（见工程化规范）；视觉核对用临时截图用例，核对完删除，
只保留必要的语义断言（`AppErrorStateJvmTest` 的三例）。

本轮验证记录：`assembleLiteDebug` 成功；`:shared:jvmTest` 105 suites / 466 tests 全过；
4 个 ktlint source set 全绿。设置页、骨架屏、`FeedTopBar` 均用临时 JVM 截图核对 Material3 与 Miuix
（JVM 上 Liquid Glass 会降级成 Material3，玻璃材质只能在设备上看）。

## 九、已定决策

1. 三页一起改，不再按 P1 单独试水。
2. 三套风格都套用时间线信息架构（结构统一、材质各自保留），不新增第 4 套风格。
3. `feedCardStyle` 的 `divider` 直接重做成时间线，不新增设置项。
4. 本轮不补图标操作栏（需要从 `raw` 解析赞/评论数），留到后续。
5. `duo3_card_layout` 保留为 beta 开关，只影响自愿开启者。
