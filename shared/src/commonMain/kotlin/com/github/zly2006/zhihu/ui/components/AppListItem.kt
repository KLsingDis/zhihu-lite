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

package com.github.zly2006.zhihu.ui.components

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.LocalContentColor
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.layout.FirstBaseline
import androidx.compose.ui.layout.IntrinsicMeasurable
import androidx.compose.ui.layout.IntrinsicMeasureScope
import androidx.compose.ui.layout.LastBaseline
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.Measurable
import androidx.compose.ui.layout.MeasureResult
import androidx.compose.ui.layout.MeasureScope
import androidx.compose.ui.layout.MultiContentMeasurePolicy
import androidx.compose.ui.layout.Placeable
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.offset
import androidx.compose.ui.unit.sp
import com.github.zly2006.zhihu.theme.AppTheme
import com.github.zly2006.zhihu.ui.primitives.Surface
import com.github.zly2006.zhihu.util.ProvideContentColorTextStyle

/**
 * 「这也」列表行。[ListItem] 的自有实现，几何与 M3 逐像素对齐
 * （1 行 56dp / 2 行 72dp / 3 行 88dp，水平 16dp，插槽间距 16dp）。
 *
 * 与 M3 的差别只在类型面：颜色、字阶、高度都显式传入，业务侧不再接触
 * `ListItemColors` / `ListItemDefaults`。力学仍按 M3 的测量策略：
 *
 * - leading / trailing 各自带 16dp 内间距，内容区居中；
 * - 正文列（overline → headline → supporting）在 1/2 行时垂直居中，
 *   3 行（有眉题且有辅助行，或辅助行本身多行）时按 12dp 顶部内边距顶对齐；
 * - 行宽在宽度有界时铺满约束。
 */
@Composable
fun AppListItem(
    headlineContent: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    overlineContent: (@Composable () -> Unit)? = null,
    supportingContent: (@Composable () -> Unit)? = null,
    leadingContent: (@Composable () -> Unit)? = null,
    trailingContent: (@Composable () -> Unit)? = null,
    containerColor: Color = AppTheme.colors.surface,
    headlineColor: Color = AppTheme.colors.onSurface,
    supportingColor: Color = AppTheme.colors.onSurfaceVariant,
    overlineColor: Color = AppTheme.colors.onSurfaceVariant,
    leadingColor: Color = AppTheme.colors.onSurfaceVariant,
    trailingColor: Color = AppTheme.colors.onSurfaceVariant,
    tonalElevation: Dp = 0.dp,
    shadowElevation: Dp = 0.dp,
) {
    val headline: @Composable () -> Unit = {
        ProvideContentColorTextStyle(
            contentColor = headlineColor,
            textStyle = AppTheme.type.bodyLarge,
            content = headlineContent,
        )
    }
    val supporting: (@Composable () -> Unit)? = supportingContent?.let {
        {
            ProvideContentColorTextStyle(
                contentColor = supportingColor,
                textStyle = AppTheme.type.bodyMedium,
                content = it,
            )
        }
    }
    val overline: (@Composable () -> Unit)? = overlineContent?.let {
        {
            ProvideContentColorTextStyle(
                contentColor = overlineColor,
                textStyle = AppTheme.type.labelSmall,
                content = it,
            )
        }
    }
    val leading: (@Composable () -> Unit)? = leadingContent?.let {
        {
            Box(Modifier.padding(end = AppListItemLeadingEndPadding)) {
                CompositionLocalProvider(
                    LocalContentColor provides leadingColor,
                    content = it,
                )
            }
        }
    }
    val trailing: (@Composable () -> Unit)? = trailingContent?.let {
        {
            Box(Modifier.padding(start = AppListItemTrailingStartPadding)) {
                ProvideContentColorTextStyle(
                    contentColor = trailingColor,
                    textStyle = AppTheme.type.labelSmall,
                    content = it,
                )
            }
        }
    }

    Surface(
        modifier = Modifier.semantics(mergeDescendants = true) {}.then(modifier),
        shape = RectangleShape,
        color = containerColor,
        contentColor = headlineColor,
        tonalElevation = tonalElevation,
        shadowElevation = shadowElevation,
    ) {
        AppListItemLayout(
            headline = headline,
            overline = overline,
            supporting = supporting,
            leading = leading,
            trailing = trailing,
        )
    }
}

@Composable
private fun AppListItemLayout(
    leading: (@Composable () -> Unit)?,
    trailing: (@Composable () -> Unit)?,
    headline: @Composable () -> Unit,
    overline: (@Composable () -> Unit)?,
    supporting: (@Composable () -> Unit)?,
) {
    Layout(
        contents = listOf(headline, overline ?: {}, supporting ?: {}, leading ?: {}, trailing ?: {}),
        measurePolicy = AppListItemMeasurePolicy,
    )
}

private object AppListItemMeasurePolicy : MultiContentMeasurePolicy {
    override fun MeasureScope.measure(
        measurables: List<List<Measurable>>,
        constraints: Constraints,
    ): MeasureResult {
        val (headlineMeasurable, overlineMeasurable, supportingMeasurable, leadingMeasurable, trailingMeasurable) =
            measurables
        var currentTotalWidth = 0

        val looseConstraints = constraints.copy(minWidth = 0, minHeight = 0)
        val startPadding = AppListItemStartPadding
        val endPadding = AppListItemEndPadding
        val horizontalPadding = (startPadding + endPadding).roundToPx()

        // 测量存在循环依赖，用 intrinsic 测量打破：先拿到 leading/trailing 宽度，
        // 再推断辅助行宽度与行类型，最后才做正式测量。
        val intrinsicLeadingWidth =
            leadingMeasurable.firstOrNull()?.minIntrinsicWidth(constraints.maxHeight) ?: 0
        val intrinsicTrailingWidth =
            trailingMeasurable.firstOrNull()?.minIntrinsicWidth(constraints.maxHeight) ?: 0
        val intrinsicSupportingWidthConstraint =
            looseConstraints.maxWidth.subtractSafely(
                intrinsicLeadingWidth + intrinsicTrailingWidth + horizontalPadding,
            )
        val intrinsicSupportingHeight =
            supportingMeasurable
                .firstOrNull()
                ?.minIntrinsicHeight(intrinsicSupportingWidthConstraint) ?: 0
        val intrinsicListItemType =
            appListItemType(
                hasOverline = overlineMeasurable.firstOrNull() != null,
                hasSupporting = supportingMeasurable.firstOrNull() != null,
                isSupportingMultiline = isSupportingMultiline(intrinsicSupportingHeight),
            )
        val intrinsicVerticalPadding = (verticalPadding(intrinsicListItemType) * 2).roundToPx()

        val paddedLooseConstraints =
            looseConstraints.offset(
                horizontal = -horizontalPadding,
                vertical = -intrinsicVerticalPadding,
            )

        val leadingPlaceable = leadingMeasurable.firstOrNull()?.measure(paddedLooseConstraints)
        currentTotalWidth += leadingPlaceable.widthOrZero

        val trailingPlaceable =
            trailingMeasurable
                .firstOrNull()
                ?.measure(paddedLooseConstraints.offset(horizontal = -currentTotalWidth))
        currentTotalWidth += trailingPlaceable.widthOrZero

        var currentTotalHeight = 0

        val headlinePlaceable =
            headlineMeasurable
                .firstOrNull()
                ?.measure(paddedLooseConstraints.offset(horizontal = -currentTotalWidth))
        currentTotalHeight += headlinePlaceable.heightOrZero

        val supportingPlaceable =
            supportingMeasurable
                .firstOrNull()
                ?.measure(
                    paddedLooseConstraints.offset(
                        horizontal = -currentTotalWidth,
                        vertical = -currentTotalHeight,
                    ),
                )
        currentTotalHeight += supportingPlaceable.heightOrZero
        val isSupportingMultiline =
            supportingPlaceable != null &&
                (supportingPlaceable[FirstBaseline] != supportingPlaceable[LastBaseline])

        val overlinePlaceable =
            overlineMeasurable
                .firstOrNull()
                ?.measure(
                    paddedLooseConstraints.offset(
                        horizontal = -currentTotalWidth,
                        vertical = -currentTotalHeight,
                    ),
                )

        val listItemType =
            appListItemType(
                hasOverline = overlinePlaceable != null,
                hasSupporting = supportingPlaceable != null,
                isSupportingMultiline = isSupportingMultiline,
            )
        val topPadding = verticalPadding(listItemType)
        val totalVerticalPadding = topPadding * 2

        val width =
            if (constraints.hasBoundedWidth) {
                constraints.maxWidth
            } else {
                val mainContentWidth = maxOf(
                    headlinePlaceable.widthOrZero,
                    overlinePlaceable.widthOrZero,
                    supportingPlaceable.widthOrZero,
                )
                horizontalPadding + leadingPlaceable.widthOrZero + mainContentWidth +
                    trailingPlaceable.widthOrZero
            }
        val defaultMinHeight = when (listItemType) {
            AppListItemType.OneLine -> 56.dp
            AppListItemType.TwoLine -> 72.dp
            AppListItemType.ThreeLine -> 88.dp
        }
        val minHeight = maxOf(constraints.minHeight, defaultMinHeight.roundToPx())
        val mainContentHeight =
            headlinePlaceable.heightOrZero + overlinePlaceable.heightOrZero +
                supportingPlaceable.heightOrZero
        val height =
            maxOf(
                minHeight,
                totalVerticalPadding.roundToPx() +
                    maxOf(leadingPlaceable.heightOrZero, mainContentHeight, trailingPlaceable.heightOrZero),
            ).coerceAtMost(constraints.maxHeight)

        return place(
            width = width,
            height = height,
            leadingPlaceable = leadingPlaceable,
            trailingPlaceable = trailingPlaceable,
            headlinePlaceable = headlinePlaceable,
            overlinePlaceable = overlinePlaceable,
            supportingPlaceable = supportingPlaceable,
            isThreeLine = listItemType == AppListItemType.ThreeLine,
            startPadding = startPadding.roundToPx(),
            endPadding = endPadding.roundToPx(),
            topPadding = topPadding.roundToPx(),
        )
    }

    override fun IntrinsicMeasureScope.maxIntrinsicHeight(
        measurables: List<List<IntrinsicMeasurable>>,
        width: Int,
    ): Int = calculateIntrinsicHeight(measurables, width, IntrinsicMeasurable::maxIntrinsicHeight)

    override fun IntrinsicMeasureScope.maxIntrinsicWidth(
        measurables: List<List<IntrinsicMeasurable>>,
        height: Int,
    ): Int = calculateIntrinsicWidth(measurables, height, IntrinsicMeasurable::maxIntrinsicWidth)

    override fun IntrinsicMeasureScope.minIntrinsicHeight(
        measurables: List<List<IntrinsicMeasurable>>,
        width: Int,
    ): Int = calculateIntrinsicHeight(measurables, width, IntrinsicMeasurable::minIntrinsicHeight)

    override fun IntrinsicMeasureScope.minIntrinsicWidth(
        measurables: List<List<IntrinsicMeasurable>>,
        height: Int,
    ): Int = calculateIntrinsicWidth(measurables, height, IntrinsicMeasurable::minIntrinsicWidth)

    private fun IntrinsicMeasureScope.calculateIntrinsicWidth(
        measurables: List<List<IntrinsicMeasurable>>,
        height: Int,
        intrinsicMeasure: IntrinsicMeasurable.(height: Int) -> Int,
    ): Int {
        val (headlineMeasurable, overlineMeasurable, supportingMeasurable, leadingMeasurable, trailingMeasurable) =
            measurables
        val mainContentWidth = maxOf(
            headlineMeasurable.firstOrNull()?.intrinsicMeasure(height) ?: 0,
            overlineMeasurable.firstOrNull()?.intrinsicMeasure(height) ?: 0,
            supportingMeasurable.firstOrNull()?.intrinsicMeasure(height) ?: 0,
        )
        return (AppListItemStartPadding + AppListItemEndPadding).roundToPx() +
            (leadingMeasurable.firstOrNull()?.intrinsicMeasure(height) ?: 0) +
            mainContentWidth +
            (trailingMeasurable.firstOrNull()?.intrinsicMeasure(height) ?: 0)
    }

    private fun IntrinsicMeasureScope.calculateIntrinsicHeight(
        measurables: List<List<IntrinsicMeasurable>>,
        width: Int,
        intrinsicMeasure: IntrinsicMeasurable.(width: Int) -> Int,
    ): Int {
        val (headlineMeasurable, overlineMeasurable, supportingMeasurable, leadingMeasurable, trailingMeasurable) =
            measurables
        var remainingWidth =
            width.subtractSafely((AppListItemStartPadding + AppListItemEndPadding).roundToPx())
        val leadingHeight = leadingMeasurable.firstOrNull()?.let {
            val measured = it.intrinsicMeasure(remainingWidth)
            remainingWidth = remainingWidth.subtractSafely(it.maxIntrinsicWidth(Constraints.Infinity))
            measured
        } ?: 0
        val trailingHeight = trailingMeasurable.firstOrNull()?.let {
            val measured = it.intrinsicMeasure(remainingWidth)
            remainingWidth = remainingWidth.subtractSafely(it.maxIntrinsicWidth(Constraints.Infinity))
            measured
        } ?: 0
        val overlineHeight = overlineMeasurable.firstOrNull()?.intrinsicMeasure(remainingWidth) ?: 0
        val headlineHeight = headlineMeasurable.firstOrNull()?.intrinsicMeasure(remainingWidth) ?: 0
        val supportingHeight = supportingMeasurable.firstOrNull()?.intrinsicMeasure(remainingWidth) ?: 0
        val listItemType = appListItemType(
            hasOverline = overlineHeight > 0,
            hasSupporting = supportingHeight > 0,
            isSupportingMultiline = isSupportingMultiline(supportingHeight),
        )
        val defaultMinHeight = when (listItemType) {
            AppListItemType.OneLine -> 56.dp
            AppListItemType.TwoLine -> 72.dp
            AppListItemType.ThreeLine -> 88.dp
        }.roundToPx()
        val mainContentHeight = headlineHeight + overlineHeight + supportingHeight
        return maxOf(
            defaultMinHeight,
            (verticalPadding(listItemType) * 2).roundToPx() +
                maxOf(leadingHeight, mainContentHeight, trailingHeight),
        )
    }
}

private fun MeasureScope.place(
    width: Int,
    height: Int,
    leadingPlaceable: Placeable?,
    trailingPlaceable: Placeable?,
    headlinePlaceable: Placeable?,
    overlinePlaceable: Placeable?,
    supportingPlaceable: Placeable?,
    isThreeLine: Boolean,
    startPadding: Int,
    endPadding: Int,
    topPadding: Int,
): MeasureResult = layout(width, height) {
    leadingPlaceable?.let {
        it.placeRelative(
            x = startPadding,
            y = if (isThreeLine) topPadding else Alignment.CenterVertically.align(it.height, height),
        )
    }

    val mainContentX = startPadding + leadingPlaceable.widthOrZero
    val mainContentY = if (isThreeLine) {
        topPadding
    } else {
        val totalHeight =
            headlinePlaceable.heightOrZero + overlinePlaceable.heightOrZero +
                supportingPlaceable.heightOrZero
        Alignment.CenterVertically.align(totalHeight, height)
    }
    var currentY = mainContentY

    overlinePlaceable?.placeRelative(mainContentX, currentY)
    currentY += overlinePlaceable.heightOrZero

    headlinePlaceable?.placeRelative(mainContentX, currentY)
    currentY += headlinePlaceable.heightOrZero

    supportingPlaceable?.placeRelative(mainContentX, currentY)

    trailingPlaceable?.let {
        it.placeRelative(
            x = width - endPadding - it.width,
            y = if (isThreeLine) topPadding else Alignment.CenterVertically.align(it.height, height),
        )
    }
}

private enum class AppListItemType {
    OneLine,
    TwoLine,
    ThreeLine,
}

private fun appListItemType(
    hasOverline: Boolean,
    hasSupporting: Boolean,
    isSupportingMultiline: Boolean,
): AppListItemType = when {
    (hasOverline && hasSupporting) || isSupportingMultiline -> AppListItemType.ThreeLine
    hasOverline || hasSupporting -> AppListItemType.TwoLine
    else -> AppListItemType.OneLine
}

private fun verticalPadding(type: AppListItemType): Dp = when (type) {
    AppListItemType.ThreeLine -> AppListItemThreeLineVerticalPadding
    else -> AppListItemVerticalPadding
}

// 多行辅助行的判定阈值与 M3 一致：辅助行高度超过 30sp 即按 3 行处理。
private fun IntrinsicMeasureScope.isSupportingMultiline(estimatedSupportingHeight: Int): Boolean =
    estimatedSupportingHeight > 30.sp.roundToPx()

private val Placeable?.widthOrZero: Int get() = this?.width ?: 0

private val Placeable?.heightOrZero: Int get() = this?.height ?: 0

private fun Int.subtractSafely(other: Int): Int =
    if (this == Constraints.Infinity) this else (this - other).coerceAtLeast(0)

private val AppListItemStartPadding = 16.dp

private val AppListItemEndPadding = 16.dp

private val AppListItemVerticalPadding = 8.dp

private val AppListItemThreeLineVerticalPadding = 12.dp

private val AppListItemLeadingEndPadding = 16.dp

private val AppListItemTrailingStartPadding = 16.dp
