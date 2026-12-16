/*
 * Zhihu++ - Free & Ad-Free Zhihu client for all platforms.
 * Copyright (C) 2024-2026, zly2006 <i@zly2006.me>
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published by
 * the Free Software Foundation (version 3 only).
 *
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 * GNU Affero General Public License for more details.
 *
 * You should have received a copy of the GNU Affero General Public License
 * along with this program.  If not, see <https://www.gnu.org/licenses/>.
 */

package com.github.zly2006.zhihu.theme

import androidx.compose.animation.core.FiniteAnimationSpec
import androidx.compose.animation.core.snap
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * 语义色：表达状态而不是品牌。刻意不跟随种子色 / 动态取色，亮暗同一色值，
 * 避免「用户换主题后错误色变成绿色」这类失控。
 */
@Immutable
data class AppSemanticColors(
    val success: Color = AppSuccess,
    val onSuccess: Color = Color.White,
    val danger: Color = AppDanger,
    val onDanger: Color = Color.White,
    val bookmark: Color = AppWarning,
    val onBookmark: Color = Color.White,
    val like: Color = AppLike,
    val onLike: Color = Color.White,
    val warning: Color = AppWarning,
    val onWarning: Color = Color.White,
)

/**
 * 全局间距阶梯。新增页面不要再写裸 dp。
 * 取值刻意保持 4 的倍数，保证与 M3 的触控最小尺寸对齐。
 */
@Immutable
data class AppSpacing(
    val xxs: Dp = 4.dp,
    val xs: Dp = 8.dp,
    val sm: Dp = 12.dp,
    val md: Dp = 16.dp,
    val lg: Dp = 24.dp,
    val xl: Dp = 32.dp,
)

/**
 * 全局圆角阶梯，M3 `Shapes` 由它派生。
 *
 * Expressive 的"软"来自大圆角，所以档位比早期版本整体收紧一档：
 * 徽标 4、缩略图 8、菜单 12、卡片/弹层 20、大对话框 28。
 * 输入框单独用 [field]，按钮/胶囊/头像一律走 `AppTokens.pill`（全圆）。
 */
@Immutable
data class AppRadius(
    val xs: Dp = 4.dp,
    val sm: Dp = 8.dp,
    val md: Dp = 12.dp,
    val lg: Dp = 16.dp,
    val xl: Dp = 20.dp,
    val lgInc: Dp = 24.dp,
    val xlInc: Dp = 28.dp,
    val xxl: Dp = 32.dp,
    /** 输入框圆角。独立语义位，数值与 [lg] 同档；Expressive 文本域观感就是 16dp。 */
    val field: Dp = 16.dp,
)

/**
 * 动效时长阶梯（毫秒）。
 *
 * 只用于非交互动画（骨架呼吸、首屏渐入）与需要显式时长的可组合项；
 * 交互式位移/形变不要用这里的数字，走 [AppTokens.spatialSpec] 读官方 `MotionScheme`。
 */
@Immutable
data class AppMotion(
    /** 即时反馈：按下墨色 tint。 */
    val instant: Int = 50,
    /** 小范围状态切换：图标切换、指示条。 */
    val fast: Int = 150,
    /** 常规过渡：淡入淡出、颜色。 */
    val base: Int = 200,
    /** 页面级过渡：弹层、对话框。 */
    val slow: Int = 300,
    /** 环境动画：骨架呼吸、轮播驻留。 */
    val ambient: Int = 900,
)

/**
 * 缩放档位。浮层覆盖用 [overlay] 的微缩放（几乎无感知），
 * 菜单/播放器等小部件进出用 [menuEnter] / [menuExit]；退场比进场收敛得更大一点，加快视觉消失。
 */
@Immutable
data class AppScale(
    /** 浮层式页面覆盖（搜索页）的微缩放。 */
    val overlay: Float = 0.985f,
    /** 小部件进场起始缩放。 */
    val menuEnter: Float = 0.92f,
    /** 小部件退场目标缩放。 */
    val menuExit: Float = 0.96f,
)

/**
 * 信息流条目的尺寸。标题通栏在最上，作者行与摘要退到头像右侧；
 * 分割线从行边距起铺满行宽。信息流、关注、热榜、搜索共用同一套间距。
 */
@Immutable
data class AppFeedMetrics(
    /** 署名头像（底部元数据行），不再是左头像列。 */
    val avatarSize: Dp = 24.dp,
    val avatarGap: Dp = 8.dp,
    val rowPaddingH: Dp = 20.dp,
    val rowPaddingV: Dp = 16.dp,
    /** 卡片样式下容器内边距，比分割线样式略小。 */
    val cardPadding: Dp = 14.dp,
    /** 分割线粗细。0.3dp 在高 dpi 屏上几乎不可见，统一用 1dp。 */
    val hairline: Dp = 1.dp,
    val thumbnailSize: Dp = 96.dp,
    val thumbnailCorner: Dp = 12.dp,
    val metaGap: Dp = 6.dp,
    /** 眉题行与标题的间距。 */
    val eyebrowGap: Dp = 4.dp,
    /** 标题与摘要的间距。 */
    val titleGap: Dp = 8.dp,
    /** 摘要区与底部署名行的间距。 */
    val metaGapTop: Dp = 12.dp,
    /** 更多按钮的触控区，Material 最小点击尺寸为 40dp。 */
    val iconButtonSize: Dp = 40.dp,
)

/**
 * 分组表单（设置页等）的尺寸。分组标题、行高与分割线在这里统一定义，
 * 容器材质与圆角从 `AppTokens` 取，避免不同设置页的节奏不一致。
 */
@Immutable
data class AppFormMetrics(
    /** 行内左右内边距，也是文本起点到卡片边缘的距离。 */
    val rowPaddingH: Dp = 16.dp,
    /** 单行设置项的上下内边距，配合 [rowMinHeight] 得到约 52dp 行高。 */
    val rowPaddingV: Dp = 10.dp,
    /** 单行设置项的内容最小高度。 */
    val rowMinHeight: Dp = 32.dp,
    /** 分组标题左右缩进，与行内文字错开一级。 */
    val groupTitleHorizontal: Dp = 8.dp,
    val groupTitleTop: Dp = 8.dp,
    val groupTitleBottom: Dp = 6.dp,
    /** 行间分割线粗细。 */
    val hairline: Dp = 1.dp,
    /** 分割线与行内文字起点对齐时的左缩进。 */
    val dividerInset: Dp = 16.dp,
    /** 图标列宽。所有行一致，保证标题左边缘对齐。 */
    val iconSize: Dp = 40.dp,
    /** 图标底色方块边长，比分列窄一圈，留出呼吸。 */
    val iconTileSize: Dp = 36.dp,
)

/**
 * 系统「减少动效」信号，由主题根（Theme.kt）读取平台开关后注入一次。
 * 用 staticCompositionLocalOf：spec 调用点极多，动态 local 会让每个读取点都订阅失效。
 * 主题外默认 false（保留动效）。
 */
@Immutable
data class AppArticleActionColors(
    val pageBackground: Color,
    val pillBackground: Color,
    val content: Color,
)

val LocalReduceMotion = staticCompositionLocalOf { false }

/** 二级预览正文高对比文字色（亮 #2E3138 / 暗 #D7DCE6 / OLED #DCE1EB）。 */
val LocalBodyTextColor = staticCompositionLocalOf { BodyTextLight }

object AppTokens {
    /** 全局间距阶梯。 */
    val spacing: AppSpacing = AppSpacing()

    /** 全局圆角阶梯。 */
    val radius: AppRadius = AppRadius()

    /** 语义色：成功、危险、收藏、喜欢等状态固定色。 */
    val semantic: AppSemanticColors = AppSemanticColors()

    /** 帖子操作行亮色色组；深色由 ArticleActionPalette 走主题角色。 */
    val articleActionLight: AppArticleActionColors = AppArticleActionColors(
        pageBackground = ArticleActionPageBackgroundLight,
        pillBackground = ArticleActionPillBackgroundLight,
        content = ArticleActionContentLight,
    )

    /** 信息流条目尺寸（署名头像、行距、缩略图、眉题/标题/署名间距等）。 */
    val feed: AppFeedMetrics = AppFeedMetrics()

    /** 分组表单尺寸（设置页行高、分组标题、分割线）。 */
    val form: AppFormMetrics = AppFormMetrics()

    /** 动效时长阶梯，仅供非交互动画与显式时长使用。 */
    val motion: AppMotion = AppMotion()

    /** 缩放档位：浮层微缩放与小部件进出场。 */
    val scale: AppScale = AppScale()

    /** 全圆形状：按钮、胶囊、筛选 chip、头像。 */
    val pill: Shape = CircleShape

    /** Material3 的 `Shapes`，档位与 Material 3 Expressive 官方 8 档一致，全部由 [radius] 派生。 */
    @OptIn(ExperimentalMaterial3ExpressiveApi::class)
    val shapes: Shapes = Shapes(
        extraSmall = RoundedCornerShape(radius.xs),
        small = RoundedCornerShape(radius.sm),
        medium = RoundedCornerShape(radius.md),
        large = RoundedCornerShape(radius.lg),
        extraLarge = RoundedCornerShape(radius.xl),
        largeIncreased = RoundedCornerShape(radius.lgInc),
        extraLargeIncreased = RoundedCornerShape(radius.xlInc),
        extraExtraLarge = RoundedCornerShape(radius.xxl),
    )

    /** 二级预览正文文字色：对比度 > 11.4:1，高于次要元数据色 onSurfaceVariant。 */
    @Composable
    @ReadOnlyComposable
    fun bodyTextColor(): Color = LocalBodyTextColor.current

    /**
     * 位移/形变/尺寸变化的官方 spring，泛型以支持 `animateContentSize`、`animateItem` 等
     * IntSize / IntOffset 动画。业务代码不自己拼 spring 参数。
     * 系统开启减少动效时集中退化为 snap（design.md「减少动效」承诺）。
     */
    @Composable
    @ReadOnlyComposable
    @OptIn(ExperimentalMaterial3ExpressiveApi::class)
    fun <T> spatialSpec(): FiniteAnimationSpec<T> =
        if (LocalReduceMotion.current) snap() else MaterialTheme.motionScheme.defaultSpatialSpec()

    /** 更快的位移 spring，用于列表项入列、指示条跟手。减少动效时同样退化为 snap。 */
    @Composable
    @ReadOnlyComposable
    @OptIn(ExperimentalMaterial3ExpressiveApi::class)
    fun <T> fastSpatialSpec(): FiniteAnimationSpec<T> =
        if (LocalReduceMotion.current) snap() else MaterialTheme.motionScheme.fastSpatialSpec()

    /** 淡入淡出、颜色、透明度的官方 effects spec。 */
    @Composable
    @ReadOnlyComposable
    @OptIn(ExperimentalMaterial3ExpressiveApi::class)
    fun <T> effectsSpec(): FiniteAnimationSpec<T> = MaterialTheme.motionScheme.defaultEffectsSpec()

    /** 更快的 effects spec：scrim、退场等需要快速收敛的透明度动画。 */
    @Composable
    @ReadOnlyComposable
    @OptIn(ExperimentalMaterial3ExpressiveApi::class)
    fun <T> fastEffectsSpec(): FiniteAnimationSpec<T> = MaterialTheme.motionScheme.fastEffectsSpec()
}
