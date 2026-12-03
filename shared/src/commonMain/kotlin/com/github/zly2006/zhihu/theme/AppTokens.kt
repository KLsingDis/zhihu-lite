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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

@Immutable
data class AppColors(
    val primary: Color,
    val onPrimary: Color,
    val primaryContainer: Color,
    val onPrimaryContainer: Color,
    val secondary: Color,
    val secondaryContainer: Color,
    val onSecondaryContainer: Color,
    val background: Color,
    val surface: Color,
    val surfaceContainer: Color,
    val surfaceContainerHigh: Color,
    val surfaceContainerLow: Color,
    val surfaceVariant: Color,
    val onSurface: Color,
    val onSurfaceVariant: Color,
    val outline: Color,
    val outlineVariant: Color,
    val error: Color,
    val onError: Color,
)

@Immutable
data class AppText(
    val headlineSmall: TextStyle,
    val titleLarge: TextStyle,
    val titleMedium: TextStyle,
    val titleSmall: TextStyle,
    val bodyLarge: TextStyle,
    val bodyMedium: TextStyle,
    val bodySmall: TextStyle,
    val labelLarge: TextStyle,
    val labelMedium: TextStyle,
    val labelSmall: TextStyle,
)

@Immutable
data class AppIconTiles(
    val blue: Color = Color(0xFF007AFF),
    val teal: Color = Color(0xFF30B0C7),
    val orange: Color = Color(0xFFFF9500),
    val purple: Color = Color(0xFFAF52DE),
    val red: Color = Color(0xFFFF3B30),
    val neutral: Color = Color(0xFF8E8E93),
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
    val lg: Dp = 20.dp,
    val xl: Dp = 28.dp,
    /** 输入框圆角。比 `md` 大一级，比卡片小一级，和 M3 文本域观感一致。 */
    val field: Dp = 16.dp,
)

/**
 * 动效时长阶梯（毫秒）。
 *
 * 只用于非交互动画（骨架呼吸、首屏渐入）与需要显式时长的可组合项；
 * 交互式位移/形变不要用这里的数字，走 [AppMotion.spatial] 读官方 `MotionScheme`。
 */
@Immutable
data class AppMotion(
    /** 即时反馈：按下高亮、涟漪。 */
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
 * 信息流条目的尺寸。取值参考 X（Twitter）的时间线：左头像列 + 右内容列，
 * 分割线只铺内容列宽。信息流、关注、热榜、搜索共用同一套间距。
 */
@Immutable
data class AppFeedMetrics(
    val avatarSize: Dp = 40.dp,
    val avatarGap: Dp = 12.dp,
    val rowPaddingH: Dp = 16.dp,
    val rowPaddingV: Dp = 12.dp,
    /** 卡片样式下容器内边距，比分割线样式略小。 */
    val cardPadding: Dp = 14.dp,
    /** 分割线粗细。0.3dp 在高 dpi 屏上几乎不可见，统一用 1dp。 */
    val hairline: Dp = 1.dp,
    val thumbnailSize: Dp = 88.dp,
    val thumbnailCorner: Dp = 12.dp,
    val metaGap: Dp = 6.dp,
    /** 更多按钮的触控区，Material 最小点击尺寸为 40dp。 */
    val iconButtonSize: Dp = 40.dp,
) {
    /** 分割线起始缩进 = 左边距 + 头像 + 间距，与 X 一致。 */
    val dividerInset: Dp
        get() = rowPaddingH + avatarSize + avatarGap
}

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

object AppTokens {
    /** 全局间距阶梯。 */
    val spacing: AppSpacing = AppSpacing()

    /** 全局圆角阶梯。 */
    val radius: AppRadius = AppRadius()

    /** 信息流条目尺寸（头像、行距、分割线缩进等）。 */
    val feed: AppFeedMetrics = AppFeedMetrics()

    /** 分组表单尺寸（设置页行高、分组标题、分割线）。 */
    val form: AppFormMetrics = AppFormMetrics()

    /** 设置页图标底色，六色固定，不随主题切换。 */
    val iconTiles: AppIconTiles = AppIconTiles()

    /** 动效时长阶梯，仅供非交互动画与显式时长使用。 */
    val motion: AppMotion = AppMotion()

    /** 全圆形状：按钮、胶囊、筛选 chip、头像。 */
    val pill: Shape = CircleShape

    /** Material3 的 `Shapes`，全部由 [radius] 派生。 */
    val shapes: Shapes = Shapes(
        extraSmall = RoundedCornerShape(radius.xs),
        small = RoundedCornerShape(radius.sm),
        medium = RoundedCornerShape(radius.md),
        large = RoundedCornerShape(radius.lg),
        extraLarge = RoundedCornerShape(radius.xl),
    )

    /**
     * 位移/形变/尺寸变化的官方 spring，泛型以支持 `animateContentSize`、`animateItem` 等
     * IntSize / IntOffset 动画。业务代码不自己拼 spring 参数。
     */
    @Composable
    @ReadOnlyComposable
    @OptIn(ExperimentalMaterial3ExpressiveApi::class)
    fun <T> spatialSpec(): FiniteAnimationSpec<T> = MaterialTheme.motionScheme.defaultSpatialSpec()

    /** 更快的位移 spring，用于列表项入列、指示条跟手。 */
    @Composable
    @ReadOnlyComposable
    @OptIn(ExperimentalMaterial3ExpressiveApi::class)
    fun <T> fastSpatialSpec(): FiniteAnimationSpec<T> = MaterialTheme.motionScheme.fastSpatialSpec()

    /** 淡入淡出、颜色、透明度的官方 effects spec。 */
    @Composable
    @ReadOnlyComposable
    @OptIn(ExperimentalMaterial3ExpressiveApi::class)
    fun <T> effectsSpec(): FiniteAnimationSpec<T> = MaterialTheme.motionScheme.defaultEffectsSpec()

    val colors: AppColors
        @Composable @ReadOnlyComposable
        get() {
            val cs = MaterialTheme.colorScheme
            return AppColors(
                primary = cs.primary,
                onPrimary = cs.onPrimary,
                primaryContainer = cs.primaryContainer,
                onPrimaryContainer = cs.onPrimaryContainer,
                secondary = cs.secondary,
                secondaryContainer = cs.secondaryContainer,
                onSecondaryContainer = cs.onSecondaryContainer,
                background = cs.background,
                surface = cs.surface,
                surfaceContainer = cs.surfaceContainer,
                surfaceContainerHigh = cs.surfaceContainerHigh,
                surfaceContainerLow = cs.surfaceContainerLow,
                surfaceVariant = cs.surfaceVariant,
                onSurface = cs.onSurface,
                onSurfaceVariant = cs.onSurfaceVariant,
                outline = cs.outline,
                outlineVariant = cs.outlineVariant,
                error = cs.error,
                onError = cs.onError,
            )
        }

    val text: AppText
        @Composable @ReadOnlyComposable
        get() {
            val ty = MaterialTheme.typography
            return AppText(
                headlineSmall = ty.headlineSmall,
                titleLarge = ty.titleLarge,
                titleMedium = ty.titleMedium,
                titleSmall = ty.titleSmall,
                bodyLarge = ty.bodyLarge,
                bodyMedium = ty.bodyMedium,
                bodySmall = ty.bodySmall,
                labelLarge = ty.labelLarge,
                labelMedium = ty.labelMedium,
                labelSmall = ty.labelSmall,
            )
        }
}
