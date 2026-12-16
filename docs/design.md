# 设计系统：「这也」语言

> 状态：E14-0 语言基座已提交（签核通过），E14-a…f 迁移进行中。迁移期新旧组件混排属 transient，按期序收敛（见 §十二）。
> 方案唯一入口：`docs/ui-e14-plan.md`（C 档全自建语言的决策记录、分期、验收）。本文是语言规范；具体数值以 `theme/AppTokens.kt`、`theme/Palette.kt` 为准，本文与代码冲突时以代码为准并同步修正本文。

**隐喻：纸面、墨字、蓝批注。** 内容是要读的刊物，蓝色是编辑的批注墨，交互反馈是纸面受压。这套语言回答「都是知乎第三方客户端，为什么用这也」：内容掌控（替你把关）+ 设计溢价（最好看的知乎客户端）。

架构分层（M3 只剩看不见的物理管道）：

| 层 | 内容 | M3 关系 |
| --- | --- | --- |
| L0 物理管道 | Compose foundation/runtime/animation、`MaterialExpressiveTheme` 主题根（motion scheme + 色彩传输）、material3-adaptive 窗口度量、Coil | 保留 |
| L1 适配层 | `theme/`（token 门面 + 种子色板 + InkIndication）、`ui/primitives/`（Text/Icon/Surface/HorizontalDivider） | 唯一 M3 接触点 |
| L2 语义组件 | `ui/components/` 的 App* 组件，内部为自建实现 | 零 M3 组件（白名单边界除外） |
| L3 业务页面 | 只 import L1/L2 | 零 M3 import（E14-f4a 已达成） |

可执行门禁：`node tools/check_m3_imports.mjs`，白名单外文件出现 `androidx.compose.material3.*` import 即红（白名单 `tools/m3_import_whitelist.txt`，随分期收缩）。

## 一、原则

1. **信息优先**：装饰服务于可读性。层级靠字号、字重、留白和底色差，不靠阴影和描边堆叠。
2. **一致**：同类信息在首页、关注、热榜、搜索、历史里长得一样。卡片、行、标题、间距都走同一份 token。
3. **有反馈**：每个可点区域在按下、成功、失败时都有可见响应；无响应的地方不放可点样式。
4. **克制**：动效解释空间关系，不做装饰性表演。一次交互只用一个主动效。
5. **层级：内容→人**（E14 新增）。眉题（来源/话题·类型）→ hero 标题 → 摘要 → 底部署名行。作者从主角变署名，直接承载「替你把关」论点。

## 二、颜色

### 取色来源：种子 tonal 派生

品牌蓝种子 **#1D9BF0**（`BrandBlue`，用户裁决「蓝色保持不变」）。完整色板由种子经 M3E 原生 tonal 派生算法（`SchemeTonalSpot`，contrast 0.0）产出，vendored 在 `theme/Palette.kt`，生成器 `tools/gen_palette.mjs`（`cd tools && npm install && node gen_palette.mjs`）。算法是 M3E 的工具，派生结果是我们自己的色板；X 手抄常量已废弃。

| 情形 | 规则 |
| --- | --- |
| 亮色默认 | 种子派生；**primary 钉死种子色值**（TonalSpot 原生给 tone40 深蓝，违背「蓝色不变」裁决） |
| 暗色默认 | 全族 tonal 派生；primary 为 tone80 浅蓝（#9CCBFB），是暗色下的品牌蓝表达 |
| 动态取色开启（Android 12+） | 只取壁纸的强调族（primary/secondary/tertiary 及其容器）；中性层仍为种子派生灰阶 |
| 桌面 / 原生 | 无壁纸取色，直出种子色板 |

**纸面分层**：`surfaceTint = surface`，tonal elevation 叠加恒等——表面只靠 `surfaceContainer*` 档位底色分层，不叠主色。暗色底是中性近黑（#101418），不再是 X dim 蓝灰（#15202B）；亮色底是微蓝白（#F7F9FF），不再是纯白。这是「抛去 X 参考」的直接后果，已经用户签核。

派生不变量由 `ThemeColorSchemeTest` 单测守护（primary 钉种子、surfaceTint 恒等、暗底更暗、容器阶梯单调）。

### 语义角色

业务代码不写死色值，统一走 `AppTheme.colors` 语义角色（角色名沿用 M3 是传输管道，色值是我们的）：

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
| 强调操作、眉题类型词、底栏眉线、焦点环 | `primary` |
| 错误 | `error` / `onErrorContainer` |

注意两处与旧版的差异：`tertiary` 现在是种子派生的第三强调（紫调），**不再指向喜欢粉**；喜欢粉只走 `AppTokens.semantic.like`。`error` 角色是派生红（亮 #BA1A1A / 暗 #FFB4AB），删除等危险操作用 `semantic.danger`（#F4212E）。

暗色层级必须保持可见的通道差：卡片与背景至少相差 6~10 个通道值。默认暗色基底为种子派生中性近黑（`#101418` / `#181C20` / `#1D2024` / `#272A2F` / `#32353A`），并支持切换纯黑 OLED 档（`#000000`，容器阶梯从暗色板派生、不另起手写色板，见 `theme/Theme.kt` 的 `DarkOledColorScheme`）。自定义主题色已随外观收敛删除，见 `docs/roadmap.md` E9。

### 语义色

状态色表达语义而不是品牌，统一从 `AppTokens.semantic` 取，**不跟随种子色 / 动态取色**，亮暗同一套值：

| Token | 值 | 用途 |
| --- | --- | --- |
| `success` / `onSuccess` | `#00BA7C` / `#FFFFFF` | 朗读中、成功提示 |
| `danger` / `onDanger` | `#F4212E` / `#FFFFFF` | 删除、危险操作 |
| `bookmark` / `onBookmark` | `#FF7A00` / `#FFFFFF` | 收藏已选中 |
| `like` / `onLike` | `#F91880` / `#FFFFFF` | 喜欢 |
| `warning` / `onWarning` | `#FF7A00` / `#FFFFFF` | 需要留意的提示（含「疑似 AI 生成」徽章） |

### 对比度口径

品牌蓝底白字对比度 ≈ 3.0:1：只允许用于按钮等大字/粗体短标签（AA 大字档），**正文禁止白字蓝底**；这是品牌保真权衡，与旧版同口径。暗色 primary（浅蓝）配深蓝字（#003354）对比度充足。正文与背景 ≥ 4.5:1、次要文字 ≥ 3:1 的承诺不变（§十）。

## 三、反馈：去涟漪（InkIndication）

全 app 一次性「去 Material 味」的最大单点。主题根在 `MaterialExpressiveTheme` 的 content 内把 `LocalIndication` 换成 `theme/InkIndication.kt`：

| 状态 | 表现 |
| --- | --- |
| 按下 | 墨色（`LocalContentColor`）tint **0.10**，无涟漪扩散；纸面受压 |
| hover（桌面） | 浅 tint **0.06**；按下时让位给按压层 |
| 键盘焦点 | **2dp 品牌蓝描边环**，沿组件圆角走（`LocalInkShape`），内缩半描边宽不被外层 clip 切掉；环色与容器色（`LocalInkContainer`，Surface/Switch/Chip 提供）WCAG 对比 < 2 时（primary 底按钮 / FAB / Switch 开轨）环内侧加 **1dp 内容色衬线**保证可辨（E14-c 裁决：同色容器加衬环，浅色容器保持单蓝环） |
| 减少动效 | alpha 过渡退 snap |

- alpha 过渡走 `AppTokens.motion.instant`（50ms）；实现为 `IndicationNodeFactory` + Modifier.Node，draw 内零堆分配（Color 是 value class，焦点环 Stroke 按描边宽缓存）。
- tint 尊重外层 clip：组件先 `clip(shape)` 再 `clickable`。
- 显式传 `ripple()` 的 M3 组件已随 E14 分期清出业务面与组件库；白名单里的力学边界不暴露点击外观。
- 按压反馈可见性已经用户签核（Android 肌肉记忆变化）；不满意可回调 tint 强度。

## 四、形状

统一从 `AppTokens.shapes` / `AppTokens.radius` 取，禁止写裸 `RoundedCornerShape(16.dp)`。档位数值沿用 E2 资产，语义是自有口径：

| 档 | 圆角 | 用在哪 |
| --- | --- | --- |
| extraSmall | 4dp | 徽标、小标签 |
| small | 8dp | 输入框内元素 |
| medium | 12dp | 缩略图、菜单项 |
| large | 16dp | 分组卡、浮层工具条 |
| extraLarge | 20dp | 信息流卡片（card 样式）、弹层、对话框 |
| largeIncreased | 24dp | 大对话框、底部弹层 |
| extraLargeIncreased | 28dp | 全屏浮层顶部、评论面板顶角 |
| extraExtraLarge | 32dp | 特大型沉浸式容器 |
| full | 50% | 按钮、胶囊、筛选 chip、头像（`AppTokens.pill`） |

输入框用 `AppTokens.radius.field`（16dp 独立语义位）。纸面的「软」来自大圆角与留白，不来自阴影。

1.1.0 已把阶梯值上的裸圆角全部换成 `AppTokens.radius.*`。仍保留 4 处非阶梯值，属刻意的局部几何而非遗漏：`AppNavigationBar.kt` 指示器 1dp、`ShareDialogComponent.kt` 分享卡片 2dp、`NotificationTimelineScreen.kt` 时间线节点 14dp、`PinScreen.kt` 收藏夹卡片 18dp。新增代码仍应走 token；确需非阶梯值时在提交说明里写明理由。

## 五、动效

### 供给（E13，原样保留）

主题根 `MaterialExpressiveTheme` 注入全局一份 `MotionScheme.expressive()`：

- **spatial**（位移、形变、尺寸变化）：`AppTokens.spatialSpec()`
- **effects**（淡入淡出、颜色、透明度）：`AppTokens.effectsSpec()`
- 更快位移（列表项入列、指示条跟手）：`AppTokens.fastSpatialSpec()`

三者都是 `@Composable` 泛型函数，内部读 `MotionScheme` 官方 spec；不自造 spring 参数。需要显式时长时取 `AppTokens.motion`：fast/base（150/200ms）、页面级弹层 slow（300ms）、环境动效 ambient（900ms）。

页面栈转场收敛在 `ui/AppNavTransitions.kt`；卡片→文章共享元素收敛在 `ui/AppSharedTransition.kt`（共享键由 `Article(type, id)` 派生，`remember(item)`；首字回退块不挂键）。大屏分栏详情栏在作用域外自动退化普通转场。

### 交互映射

| 交互 | 动效 |
| --- | --- |
| 按下 | InkIndication 墨色 tint（§三）；按压跟手位移用 `snap()`；缩放档只用于浮层覆盖与小部件进出场（`AppTokens.scale`），基础按压不做缩放；信息流卡片例外，保留 `fastSpatialSpec()` 的 `0.985f` 微缩，圆角固定 `AppTokens.shapes.extraLarge`、不做档位形变；减少动效开启时退化为 `snap()` |
| 页面转场（进详情） | 横向 spatial spring 滑入 + effects 淡入，退出的页面同步淡出 |
| 卡片→文章共享元素 | 标题 `sharedBounds` 交叉淡化（文本不拉伸）、作者头像 `sharedElement` hero 缩放；E14-a 头像挂键移底部署名行（降级预案=不挂键）；两端类型必须一致，卡片头像为首字回退块时不挂键（色块不飞向网络头像），无匹配伙伴的页面照常普通转场 |
| 回答切换 | 新页从手势方向滑入 + 淡入，旧页朝反方向滑走 + 淡出；默认方向退场从「不退出」改为淡出（方向映射见 `AppNavTransitions.articleSwitchEnter/Exit`） |
| 页面返回 | 反向 spatial spring 滑出，被返回的页面 effects 淡入 |
| 列表项出现 | effects 淡入 + 8dp 上移，只在首屏 |
| 下拉刷新 | 指示器跟手（E14-d 换自有蓝墨弧），松手后 effects 回弹 |
| 底部弹层 | spatial 上滑，遮罩 effects 同步淡入 |
| 对话框 | spatial 放大 0.9→1，与遮罩同步 |
| Tab 切换 | 指示条 spatial 移动；点击 = 200ms 独立 crossfade（`ui/TabCrossfade.kt`：来源/目标页原位叠放、无空间位移，fade 期预组合真实实例、结束即回收）；横滑 = 纯空间跟手、不淡化（这版 foundation 无 `PageTransition` API，手动 graphicsLayer 实现） |
| 双击当前 tab（E14-b） | ~300ms 窗口内第二次点击 = 回顶部 + 刷新全部 feed tab；不受回顶部开关限制 |
| 长文顶栏折叠 | 64dp 轻量紧凑单行顶栏 + 文档流固定槽位大头部：长文中段往回滑时仅保留单行返回与标题不遮挡正文；滑入距顶 `<= 240dp` 区间后，顶栏小标题淡出，大标题与用户介绍顺滑浮现归位（`< 88dp` 惯性归顶吸附） |
| 正文双击 | 可配置手势（默认双击赞同不误撤赞 + 触点 M3E 弹簧微动效与轻触觉），兼容段评划线与长按选词 |
| Snackbar | spatial 从底部滑入，可撤销 |
| 骨架呼吸 | tween 900ms 反向无限，透明度 0.06→0.12 |

**减少动效**：系统开启「移除动画 / 减少动态效果」时（Android 读 `ANIMATOR_DURATION_SCALE==0` 实时跟随；JVM 桌面恒关），`AppTokens.spatialSpec()` / `fastSpatialSpec()` 与 InkIndication alpha 过渡集中退化为 `snap()`，effects 过渡保留。信号由主题根读取一次、经 `LocalReduceMotion` 注入。边界：显式 `tween` 的空间动画与第三方库内置动效不在集中退化范围内。

## 六、间距与排版

间距档位：4 / 8 / 12 / 16 / 24 / 32（`AppTokens.spacing`）。页面左右边距 16dp，同组元素 8dp，组间 24dp。

### 字阶：四档对比（E14 目标）

| 层级 | 字号 / 字重 | 用在哪 |
| --- | --- | --- |
| hero 标题 | **22sp / SemiBold**，行高 1.3，≤2 行 | 信息流条目标题（E14-a 已落地） |
| 正文 / 摘要 | 15sp / Normal，摘要 ≤3 行 | 回答、文章、卡片摘要 |
| 元数据 | 13sp / Medium（作者）/ Normal（details） | 底部署名行、时间、赞同数 |
| 眉题 | **12sp / SemiBold**，行高 16sp | 来源/话题 + 类型词（蓝）（E14-a 已落地） |
| 大标题 | 26sp / Bold | 页标题（现状保留） |
| 分组标题 / 说明 | 13sp / SemiBold / Normal | 设置页 |

字重上限 **600**（E10 裁决：中文 700 在桌面 JVM 合成加粗糊笔画）。系统字体，零打包成本。长文本必须给上限并省略；截断只允许发生在摘要行数，不允许切掉元数据行。字号/行高偏好（PREF_FONT_SIZE/PREF_LINE_HEIGHT）只缩放内容层，眉题与元数据行不随缩放。类型词每卡只出现一次（眉题蓝）；署名行 details 为纯计数（E14-a 用户裁决）。

### Expressive 双层字阶（E10，不动）

主题根字阶在 `theme/Type.kt`：baseline 15 档沿用库默认（组件内部高度按它计算，不许改字号），emphasized 15 档同字号同行高、字重升一档（400→500，500→600）。要强调而不跳动优先引用 `AppTheme.type.*Emphasized`，别手写 `FontWeight.Bold`。当前 material3 版本的 `MaterialExpressiveTheme` 不自动给 emphasized 值，删掉 `Type.kt` 接线会静默退回 baseline。

### 信息流尺寸（AppFeedMetrics）

`FeedCard.kt` 当前结构：可选来源标签 → 标题通栏（17sp SemiBold）→ 24dp 头像 + Medium 作者行 + 元数据 + 更多菜单 → 15sp 摘要 + 96dp 缩略图。标题、作者头像行与摘要正文共用同一左对齐基准线：avatarSize 24dp、avatarGap 8、rowPaddingH 20 / V 16、cardPadding 14、thumbnailSize 96dp / 圆角 12、hairline 1dp（左右对称内缩 `rowPaddingH`）、eyebrowGap 4 / titleGap 8 / metaGap 6 / metaGapTop 12、iconButtonSize 40dp。高度上限 280dp，想法图卡豁免；豁免时容器与摘要行都不挂纵向 weight（主轴无界时 weight(fill=false) 会被测量策略压到 0 高，见 `FeedCard.kt` 注释）。

## 七、组件

### L1 基元（ui/primitives/，已落地）

`Text`（含 AnnotatedString 重载）、`Icon`（painter/ImageVector）、`Surface`（含 clickable 重载）、`HorizontalDivider`——foundation 实现，与 M3 同名同签名，业务侧迁移只换 import。内部读 M3 locals（LocalContentColor/LocalTextStyle/contentColorFor）属 L1 白名单。`Surface.tonalElevation` 仅为签名兼容保留（surfaceTint=surface 使叠加恒等）。Badge/Progress 基元随首个消费者落地（E14-c/d），不预建死代码。

### L2 语义组件（ui/components/）

业务页面只用语义组件：`AppScaffold`、`AppTopAppBar` / `AppLargeTopAppBar`、`FeedTopBar`、`AppMainNavigationBar`、`AppButton` / `AppIconButton` / `AppFloatingActionButton`、`AppSwitch` / `AppCheckbox` / `AppRadioButton` / `AppSlider` / `AppSegmentedChoice`、`AppCard`、`AppTextField`、`AppPrimaryTabRow`、`AppAlertDialog` / `AppDropdownMenu`、`MyModalBottomSheet`、`SettingItem*`、`FeedCard`、`AppSkeleton`、`AppErrorState`、`AppOfflineBanner`。

`AppButton` / `AppFilledTonalButton` / `AppOutlinedButton` / `AppTextButton` 共用 `ButtonSurface`：字阶统一 `labelLarge` 且水平居中，`Surface` 向内容传播最小约束，因此 `fillMaxWidth()` 或 `weight()` 的全宽按钮文字居中，窄按钮仍按内容包裹。按钮最小高度 40dp，调用方不再在按钮文本上加 `padding` 垫高。`AppExtendedFloatingActionButton`（56dp 最小高，写回答 / 写想法右侧的预览、图片、草稿按钮）与 `AppTextField`（48dp 最小高）同样开启 `propagateMinConstraints`，避免内容在最小高度容器内顶端对齐。

迁移缝 = 现有 App* 包装层：包装内部换自建实现，业务页只换 import。分期见 §十二。设置类 2~4 项互斥单选一律 `AppSegmentedChoice`；下拉框只留给选项动态或 5 项以上场景。

### 图标

- 唯一来源 `ui/icons/` 的 `AppIcons`，Phosphor Icons 2.1.1（MIT），`tools/gen_icons.mjs` 生成。
- E14-e 全组 Regular→**Bold** 重生成；选中态 `*Fill` 语义不变。当前仍 Regular（迁移期）。
- 同一组并排入口统一描边或统一实心；视觉尺寸 24dp、viewport 256，缩放走 `Modifier.size()`。
- 禁止 `androidx.compose.material.icons` 与裸 `Icons.*`（`AppIconsTest` 静态拦截）。
- 新增/替换：改 `tools/icons/manifest.json` + SVG，跑生成器，不手改生成文件。第三方品牌 logo 保持原样。

### 蓝墨水签名（自有母题）

- 眉题中的内容类型词（回答/文章/想法/视频）用 `primary` 蓝；
- 底栏选中态 = 图标上方**蓝色眉线**（2dp×20dp）+ Fill 图标（onSurface）+ 蓝标签（primary）；未选中 Bold 描边灰（onSurfaceVariant）（E14-b 代码已落地，形态已签核 2026-12-04）；
- tab 行指示器 = 同源眉线（20dp×3dp primary 圆角条），叠在行底 divider 之上、选中 tab 中心下方；pager 联动时分数插值跟手（E14-b 代码已落地，随底栏一并签核通过 2026-12-04）；
- 键盘焦点环 = 2dp 蓝描边（§三）。

### 关键尺寸

| 位置 | 尺寸 |
| --- | --- |
| 底栏高度 | `AppNavigationBarHeight` = 80dp（不含系统手势区），必须有文字 |
| 信息流顶栏 | 64dp，标题 `headlineSmall` + Bold，左右 20dp |
| 信息流卡片 | 圆角 20dp，标题通栏在最上，头像与作者行、摘要正文共左对齐基准线，分隔线左右对称内缩 |
| 设置页图标块 | 36dp 圆角方块，分组容器 20dp，开关行整行可点 |
| 开关滑块 | 开启时画对勾，关闭态不画图标 |

## 八、状态契约

每个会取数据的区域必须同时定义四种状态，不允许只画「有数据」那一种：

| 状态 | 表现 |
| --- | --- |
| 加载（首次） | 骨架屏，结构与真实内容一致，不抖动 |
| 加载（已有内容） | 底部小指示器，内容保留 |
| 空 | 一句说明 + 一个可行动作 |
| 错误 | 中文主文案 + 重试按钮 + 可展开的技术详情 |
| 离线（已有内容） | 顶部横幅，不顶掉列表 |

错误态优先级高于骨架屏；有内容时优先横幅而非整页错误。

## 九、质量信号分层（Q14=C）

负向质量信号醒目（「替你把关」的视觉证据），中性信息安静：

| 信号 | 呈现 | 位置 |
| --- | --- | --- |
| AIGC 疑似（F5） | 醒目：warning 色小徽章「疑似 AI 生成」（文案待签核） | 眉题行右端 |
| 质量屏蔽条目 | 醒目：现有遮罩/降透明度形态保留 | 整卡 |
| 内容类型、话题/来源 | 安静：12sp 眉题文字（类型词蓝） | 眉题行 |
| 官方徽章 | 安静：compact 随作者名 | 底部元数据行 |

## 十、无障碍

- 可点区域至少 48dp × 48dp，图标按钮可点范围可大于视觉尺寸。
- 正文与背景对比度 ≥ 4.5:1，次要文字 ≥ 3:1（品牌蓝底白字例外口径见 §二）。
- 图标按钮必须有中文 `contentDescription`；装饰性图标用 `null`。
- 不靠颜色单独传达状态（错误、选中都同时改变图标或文字）。
- 键盘焦点必须可见：InkIndication 2dp 蓝环（桌面）。

## 十一、禁止

- 禁止业务页面绕过语义组件直连 M3 控件；白名单外 M3 import 门禁红（`tools/check_m3_imports.mjs`）。
- 禁止写裸 dp 圆角、裸毫秒时长、裸 `Color(0xFF...)`（种子与语义色常量除外）。
- 禁止用阴影表达页面内层级；用底色差。
- 禁止给纯展示层补单测；视觉核对用临时截图用例，核对后删除。纯逻辑（状态机、推导、派生不变量）必须单测。
- 禁止手改 `theme/Palette.kt` 与 `ui/icons/` 生成文件；改生成器重跑。
- 按压/焦点反馈不得溢出容器几何：调用方 modifier 上的 interaction（clickable/toggleable/selectable 等）必须先 `.clip(容器形状)` 再接 Indication；`LocalInkShape` 必须匹配父容器 clip 几何，分段容器按段供形状（首/末段对应圆角、中段直角）。反例验收：IconToggle 按压底方形溢出 pill、Segmented 中段焦点环画出整 pill 圆角，均为几何不匹配（E14-c 已修，run8/run9 像素实证）。

## 十二、迁移状态（E14）

| 期 | 内容 | 状态 |
| --- | --- | --- |
| E14-0 语言基座 | 种子色板 + InkIndication + L1 基元 + import 门禁 + 本文重写 | **已提交（亮暗色板 + 去涟漪反馈签核通过）** |
| E14-a feed 身份 | FeedCard 杂志式单列重写、眉题类型推导、AppFeedMetrics 新值 | 已提交（门禁与性能 A/B 绿；11 场景截图核对通过；眉题唯一类型词裁决落地） |
| E14-b 导航与刷新 | 底栏/rail/顶栏/Scaffold 自建、双击刷新、删 feed 球 ×5 | 代码已落地（双击状态机单测 8 例、锚点迁移、白名单收缩）；眉线截图签核通过（2026-12-04），真机验收通过（2026-12-04：眉线选中态、双击刷新回顶+拉新） |
| E14-c 控件与设置页 | T2 控件全自建、SettingItem 内部换新 | 代码已落地（15 控件自建 + 23 文件迁移 + app 2 处补漏；5 缺陷像素实证闭环、键盘走查 9/9、衬环裁决落地 §三）；矩阵截图签核通过（2026-12-04），真机走查通过（2026-12-04：账号页 / 外观页控件），full 阻塞记 roadmap |
| E14-d 弹层与反馈 | Dialog/菜单/sheet/snackbar/DatePicker/下拉 indicator；sheet internal API 欠债清偿 | 已提交（d1 触觉门控与接线、d2 弹层外观自建、d3 sheet 重建与 internal API 清偿；24dp 顶角 + `surfaceContainerHigh` 亮暗两图签核通过 2026-12-04；真机触觉四象限与 sheet 拖拽/嵌套滚动回归阻塞待设备） |
| E14-e 图标与品牌 | Phosphor Bold 重生成、品牌图标换用户定稿原画 | 已提交（品牌图标：原画不改不重绘、monochrome 删除、launcher 真机掩膜观感签核通过 2026-12-04；Phosphor Bold：105 属性全组重生成，18/20/24dp 亮暗四图签核通过 2026-12-05，无图标需回退 Regular） |
| E14-f 收口 | 业务页 M3 直连扫尾、白名单定稿、文档收口、5 秒盲测 | f1–f4b 已提交：token 门面与 4 基元换 import、badge/下拉刷新/顶栏/下拉锚点/sheet/列表行自建、平台面与测试面迁移、白名单 119→32 定稿、文档收口；真机走查与盲测仍受设备/素材阻塞 |

迁移期 transient 已随 E14-f 清零：foundation clickable 全量走 InkIndication，业务面与组件库不再有显式 `ripple()` 的 M3 组件，图标统一 Phosphor Bold，色板只有「这也」一套。进度记账在 `docs/roadmap.md` E14。
