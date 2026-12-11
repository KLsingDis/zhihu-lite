# 设计系统

面向单一 Material 3 Expressive 外观。Miuix 与 Liquid Glass 两套风格已按决策移除，`UiStyle` 抽象随之删除（见 `docs/roadmap.md` E1）。

改任何视觉或动效前先读这一页；具体数值以 `theme/AppTokens.kt` 与 `theme/Color.kt` 为准，本文与代码冲突时以代码为准并同步修正本文。

## 一、原则

1. **信息优先**：装饰服务于可读性。层级靠字号、字重、留白和底色差，不靠阴影和描边堆叠。
2. **一致**：同类信息在首页、关注、热榜、搜索、历史里长得一样。卡片、行、标题、间距都走同一份 token。
3. **有反馈**：每个可点区域在按下、成功、失败时都有可见响应；无响应的地方不放可点样式。
4. **克制**：动效解释空间关系，不做装饰性表演。一次交互只用一个主动效。

## 二、颜色

### 语义角色

统一使用 M3 语义角色，业务代码不写死色值：

| 场景 | 角色 |
| --- | --- |
| 页面底 | `surface` |
| 卡片 / 分组行 | `surfaceContainerLow` |
| 浮起元素（弹层、菜单） | `surfaceContainerHigh` |
| 主文字 | `onSurface` |
| 预览正文（信息流摘要） | `AppTokens.bodyTextColor()`（亮 `#2E3138` / 暗 `#D7DCE6` / OLED `#DCE1EB`） |
| 次要文字（作者、时间、来源） | `onSurfaceVariant` |
| 分割线 | `outlineVariant` |
| 选中态 | `secondaryContainer` / `onSecondaryContainer` |
| 强调操作 | `primary` |
| 错误 | `error` / `onErrorContainer` |

### 取色来源

默认直接产出 X 调色板；动态取色是可选项，且只接管强调族。

| 情形 | 规则 |
| --- | --- |
| 默认（未开启动态取色） | 直出 X 调色板 `#1D9BF0` + 中性灰阶 |
| 动态取色开启（Android 12+） | 只取壁纸的强调族（`primary` / `secondary` / `tertiary` 及其容器）；中性层仍为 X 灰阶 |
| 桌面 / 原生 | 无壁纸取色，直出 X 调色板 |

暗色层级必须保持可见的通道差：卡片与背景至少相差 6~10 个通道值。默认暗色基底为 M3E 炭灰（`#111318` / `#191C22` / `#1E2128` / `#282B33`），并支持切换纯黑 OLED 档（`#000000`）。自定义主题色已随外观收敛删除，见 `docs/roadmap.md` E9。

### 语义色

状态色表达的是语义而不是品牌，统一从 `AppTokens.semantic` 取，**不跟随种子色 / 动态取色**，亮暗主题用同一套值：

| Token | 值 | 用途 |
| --- | --- | --- |
| `success` / `onSuccess` | `#00BA7C` / `#FFFFFF` | 朗读中、成功提示 |
| `danger` / `onDanger` | `#F4212E` / `#FFFFFF` | 删除、危险操作 |
| `bookmark` / `onBookmark` | `#FF7A00` / `#FFFFFF` | 收藏已选中 |
| `like` / `onLike` | `#F91880` / `#FFFFFF` | 喜欢（`tertiary` 同步指向它） |
| `warning` / `onWarning` | `#FF7A00` / `#FFFFFF` | 需要留意的提示 |

## 三、形状

统一从 `AppTokens.shapes` 取，禁止写裸 `RoundedCornerShape(16.dp)`。档位与 Material 3 Expressive 官方 8 档一致。

| 档 | 圆角 | 用在哪 |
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

Expressive 的"软"来自大圆角和连续曲率，不来自阴影。

输入框用 `AppTokens.radius.field`（16dp，与 `large` 同值的独立语义位），和 Expressive 文本域观感一致。全圆不是阶梯里的一档，从 `AppTokens.pill` 取 `CircleShape`。

## 四、动效

### 供给

Material3 风格在根节点使用 `MaterialExpressiveTheme`，全局一份 `MotionScheme.expressive()`：

- **spatial**（位移、形变、尺寸变化）：用 `AppTokens.spatialSpec()`
- **effects**（淡入淡出、颜色、透明度）：用 `AppTokens.effectsSpec()`
- 列表项入列、指示条跟手这类要更快的位移用 `AppTokens.fastSpatialSpec()`

三者都是 `@Composable` 泛型函数（`<T> FiniteAnimationSpec<T>`），内部读
`MotionScheme` 的 `defaultSpatialSpec()` / `defaultEffectsSpec()` / `fastSpatialSpec()`，
因为 `animateItem`、`animateContentSize` 需要 `IntOffset` / `IntSize` 的 spec，
不能用写死 `Float` 的属性。spatial 两档另读 `LocalReduceMotion`，减少动效时退化为 `snap()`（见下文）。

不自造 spring 参数。交互式位移/形变走官方 spec；需要显式时长时取 `AppTokens.motion`：
首屏渐入与显式过渡用 fast/base（150/200ms），页面级弹层用 slow（300ms），
骨架呼吸等环境动效用 ambient（900ms）。

页面栈转场收敛在 `ui/AppNavTransitions.kt` 一份实现里，Android / Desktop / macOS 的平台 adapter 不再自持转场代码（E11-4 前的三份 `tween(300)` 副本已删）。

卡片→文章的共享元素收敛在 `ui/AppSharedTransition.kt`：`SharedTransitionLayout` 只罩列表 NavHost，作用域与可见性经 `LocalSharedTransitionScope` / `LocalNavAnimatedVisibilityScope` 注入；共享键由 `Article(type, id)` 派生（`articleSharedTitleKey` / `articleSharedAvatarKey`），不能用 `navDestinationJson`（文章页重序列化不保证一致，且 `navDestination` getter 每次访问都解码 JSON，键必须 `remember(item)`）。大屏分栏的详情栏在作用域外，自动退化为普通转场，不需要额外开关。

### 交互映射

| 交互 | 动效 |
| --- | --- |
| 按下 | 形状/颜色即时反馈（涟漪/高亮），卡片按压时伴随 `fastSpatialSpec()` 微缩（`0.985f`）与圆角官方档位形变（`large 16dp` ↔ `extraLarge 20dp`）；减少动效开启时退化为 `snap()` |
| 页面转场（进详情） | 横向 spatial spring 滑入 + effects 淡入，退出的页面同步淡出 |
| 卡片→文章共享元素 | 标题 `sharedBounds` 交叉淡化（文本不拉伸）、作者头像 `sharedElement` hero 缩放；两端类型必须一致，卡片头像为首字回退块时不挂键（色块不飞向网络头像），无匹配伙伴的页面照常普通转场 |
| 回答切换 | 新页从手势方向滑入 + 淡入，旧页朝反方向滑走 + 淡出；默认方向退场从「不退出」改为淡出（方向映射见 `AppNavTransitions.articleSwitchEnter/Exit`） |
| 页面返回 | 反向 spatial spring 滑出，被返回的页面 effects 淡入 |
| 列表项出现 | effects 淡入 + 8dp 上移，只在首屏 |
| 下拉刷新 | 指示器跟手，松手后 effects 回弹 |
| 底部弹层 | spatial 上滑，遮罩 effects 同步淡入 |
| 对话框 | spatial 放大 0.9→1，与遮罩同步 |
| Tab 切换 | 指示条 spatial 移动；点击 = 200ms 独立 crossfade（`ui/TabCrossfade.kt`：来源/目标页原位叠放、无空间位移，fade 期预组合真实实例、结束即回收）；横滑 = 纯空间跟手、不淡化（这版 foundation 无 `PageTransition` API，手动 graphicsLayer 实现） |
| 长文顶栏折叠 | 64dp 轻量紧凑单行顶栏 + 文档流固定槽位大头部：长文中段往回滑时仅保留单行返回与标题不遮挡正文；滑入距顶 `<= 240dp` 区间后，顶栏小标题淡出，大标题与用户介绍顺滑浮现归位（`< 88dp` 惯性归顶吸附） |
| 正文双击 | 可配置手势（默认双击赞同不误撤赞 + 触点 M3E 弹簧微动效与轻触觉），兼容段评划线与长按选词 |
| Snackbar | spatial 从底部滑入，可撤销 |
| 骨架呼吸 | tween 900ms 反向无限，透明度 0.06→0.12 |

**减少动效**：系统开启「移除动画 / 减少动态效果」时（Android 读 `ANIMATOR_DURATION_SCALE==0`，ContentObserver 实时跟随；macOS/iOS 读辅助功能开关，随下次重组生效；JVM 桌面无系统信号，恒关），`AppTokens.spatialSpec()` / `fastSpatialSpec()` 集中退化为 `snap()`，effects（颜色/透明度）过渡保留。信号由主题根读取一次、经 `LocalReduceMotion` 注入，不在 spec 调用点重复读系统设置。边界：显式 `tween` 的空间动画（如私信气泡滑入）与第三方库内置动效不在集中退化范围内。

## 五、间距与排版

间距档位：4 / 8 / 12 / 16 / 24 / 32。页面左右边距 16dp，卡片内边距 12~16dp，同组元素 8dp，组间 24dp。

| 层级 | 字号 / 字重 | 用在哪 |
| --- | --- | --- |
| 大标题 | 26sp / Bold | 首页、关注、热榜的页标题 |
| 卡片标题 | 17sp / SemiBold | 信息流条目标题，最多 3 行 |
| 正文 | 15sp / Normal，行高 1.6 | 回答与文章 |
| 作者名 | 15sp / SemiBold | 卡片作者行 |
| 次要信息 | 13sp / Normal | 时间、赞同数、来源 |
| 分组标题 | 13sp / SemiBold，`onSurfaceVariant` | 设置页分组 |
| 说明文字 | 13sp / Normal，`onSurfaceVariant` | 设置项描述 |

长文本必须给上限并省略，不许把卡片撑成整屏；正文允许自然换行。

### Expressive 双层字阶（E10）

主题根字阶在 `theme/Type.kt` 按 M3 Expressive 官方 30 档接线：baseline 15 档沿用库默认（与 M3E 一致，组件内部高度按它计算，不许改字号），emphasized 15 档**同字号、同行高，字重升一档**——display*/headline*/titleLarge/body* 400→500，titleMedium/titleSmall/label* 500→**SemiBold(600)**（官方是 700，中文在 macOS/桌面合成加粗会糊笔画，降到 600 与卡片标题口径一致）。要强调而不跳动（选中态标签、分段按钮文字）优先引用 `MaterialTheme.typography.*Emphasized`，别手写 `FontWeight.Bold`。当前 material3 版本的 `MaterialExpressiveTheme` 还不自动给 emphasized 值（库源码 TODO），删掉 `Type.kt` 的接线会静默退回 baseline。

## 六、组件

业务页面只用 `ui/components/` 下的语义组件：

`AppScaffold`、`AppTopAppBar` / `AppLargeTopAppBar`、`FeedTopBar`、`AppMainNavigationBar`、`AppButton` / `AppIconButton` / `AppFloatingActionButton`、`AppSwitch` / `AppCheckbox` / `AppRadioButton` / `AppSlider` / `AppSegmentedChoice`、`AppCard`、`AppTextField`、`AppPrimaryTabRow`、`AppAlertDialog` / `AppDropdownMenu`、`MyModalBottomSheet`、`SettingItem*`、`FeedCard`、`AppSkeleton`、`AppErrorState`、`AppOfflineBanner`。

设置类 2~4 项互斥单选一律用 `AppSegmentedChoice`（M3 Expressive 段形：`AppRadius.sm` 8dp 段角、选中项 secondaryContainer 底 + `labelLargeEmphasized`，不带勾选图标——勾选是多选语义）。下拉框只保留给选项集合动态或 5 项以上的场景（如应用启动默认页）。

### 图标

- 唯一来源是 `ui/icons/` 下的 `AppIcons`，图形来自 Phosphor Icons 2.1.1（MIT，`third_party/phosphor/`），由 `tools/gen_icons.mjs` 从 SVG 生成 `ImageVector`。
- 默认描边（Regular）；只有「选中 / 已激活 / 已收藏」语义才用 `*Fill` 实心版，例如底栏当前项、已收藏、已点赞、已喜欢。
- 同一组并排入口统一描边或统一实心，不许一行里混用（通知页四个分类入口即全描边）。
- 视觉尺寸统一 24dp、viewport 256；缩放走 `Modifier.size()`，不改 path。
- 禁止直接使用 `androidx.compose.material.icons` 与裸 `Icons.*`；`AppIconsTest` 会静态拦截旧引用。
- 新增或替换图标：改 `tools/icons/manifest.json` 并放入 SVG，跑 `node tools/gen_icons.mjs`，不手改生成文件。
- 第三方品牌 logo（GitHub / Discord / Telegram / 许可协议等）保持原样，不套用 Phosphor 风格。

### 关键尺寸

| 位置 | 尺寸 |
| --- | --- |
| 底栏高度 | `AppNavigationBarHeight` = 80dp（不含系统手势区），必须有文字，不许压到 64dp |
| 信息流顶栏 | 64dp，标题 `headlineSmall` + Bold，左右 20dp |
| 信息流卡片 | 圆角 20dp，标题通栏在最上，头像行退到标题下方，分线从行边距起 |
| 设置页图标块 | 36dp 圆角方块，分组容器 20dp，开关行整行可点 |
| 开关滑块 | 开启时画对勾，关闭态不画图标（避免"×"被读成不可用） |

### 状态契约

每个会取数据的区域必须同时定义四种状态，不允许只画"有数据"那一种：

| 状态 | 表现 |
| --- | --- |
| 加载（首次） | 骨架屏，结构与真实内容一致，不抖动 |
| 加载（已有内容） | 底部小指示器，内容保留 |
| 空 | 一句说明 + 一个可行动作 |
| 错误 | 中文主文案 + 重试按钮 + 可展开的技术详情 |
| 离线（已有内容） | 顶部横幅，不顶掉列表 |

错误态优先级高于骨架屏；有内容时优先横幅而非整页错误。

## 七、无障碍

- 可点区域至少 48dp × 48dp，图标按钮的可点范围可大于视觉尺寸。
- 正文与背景对比度 ≥ 4.5:1，次要文字 ≥ 3:1。
- 图标按钮必须有中文 `contentDescription`；装饰性图标用 `null`。
- 不靠颜色单独传达状态（错误、选中都同时改变图标或文字）。

## 八、禁止

- 禁止在业务页面直接使用原生 Material 3 控件绕过语义组件。
- 禁止写裸 dp 圆角、裸毫秒时长、裸 `Color(0xFF...)`（主题色与状态色除外）。
- 禁止用阴影表达层级；用底色差。
- 禁止给纯展示层补单测；视觉核对用临时截图用例，核对后删除。
