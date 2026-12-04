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

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.systemBars
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.contentColorFor
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.SubcomposeLayout
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.dp
import com.github.zly2006.zhihu.ui.primitives.Surface
import kotlin.math.max

private enum class AppScaffoldSlot { TopBar, BottomBar, Snackbar, Fab, Content }

/**
 * 页面外壳。foundation SubcomposeLayout 实现，语义组件统一从这里进入。
 *
 * 布局语义与 M3 Scaffold 对齐：内容从 (0,0) 铺满整面，顶栏/底栏叠在其上，
 * 通过 [PaddingValues] 把占位告诉内容；无顶栏时让位系统栏上 inset，
 * 底部让位取底栏高度与系统栏下 inset 的较大者。FAB 固定右下（End 语义，
 * 距边与距底栏各 16dp），snackbar 底部居中。色彩管道仍读 M3 colorScheme（L1 白名单）。
 */
@Composable
fun AppScaffold(
    modifier: Modifier = Modifier,
    topBar: @Composable () -> Unit = {},
    bottomBar: @Composable () -> Unit = {},
    snackbarHost: @Composable () -> Unit = {},
    floatingActionButton: @Composable () -> Unit = {},
    containerColor: Color = MaterialTheme.colorScheme.background,
    contentColor: Color = contentColorFor(containerColor),
    contentWindowInsets: WindowInsets = WindowInsets.systemBars,
    content: @Composable (PaddingValues) -> Unit,
) {
    Surface(
        modifier = modifier.fillMaxSize(),
        color = containerColor,
        contentColor = contentColor,
    ) {
        SubcomposeLayout { constraints ->
            val layoutWidth = constraints.maxWidth
            val layoutHeight = constraints.maxHeight
            val looseConstraints = Constraints(0, layoutWidth, 0, layoutHeight)

            val topBarPlaceables = subcompose(AppScaffoldSlot.TopBar, topBar).map { it.measure(looseConstraints) }
            val topBarHeight = topBarPlaceables.maxOfOrNull { it.height } ?: 0
            val bottomBarPlaceables = subcompose(AppScaffoldSlot.BottomBar, bottomBar).map { it.measure(looseConstraints) }
            val bottomBarHeight = bottomBarPlaceables.maxOfOrNull { it.height } ?: 0
            val snackbarPlaceables = subcompose(AppScaffoldSlot.Snackbar, snackbarHost).map { it.measure(looseConstraints) }
            val snackbarWidth = snackbarPlaceables.maxOfOrNull { it.width } ?: 0
            val snackbarHeight = snackbarPlaceables.maxOfOrNull { it.height } ?: 0
            val fabPlaceables = subcompose(AppScaffoldSlot.Fab, floatingActionButton).map { it.measure(looseConstraints) }
            val fabWidth = fabPlaceables.maxOfOrNull { it.width } ?: 0
            val fabHeight = fabPlaceables.maxOfOrNull { it.height } ?: 0

            val leftInset = contentWindowInsets.getLeft(this, layoutDirection)
            val rightInset = contentWindowInsets.getRight(this, layoutDirection)
            val topInset = contentWindowInsets.getTop(this)
            val bottomInset = contentWindowInsets.getBottom(this)
            val bottomOccupied = max(bottomBarHeight, bottomInset)
            val fabSpacing = 16.dp.roundToPx()

            val contentPlaceables = subcompose(AppScaffoldSlot.Content) {
                content(
                    PaddingValues(
                        start = leftInset.toDp(),
                        end = rightInset.toDp(),
                        top = if (topBarHeight > 0) topBarHeight.toDp() else topInset.toDp(),
                        bottom = bottomOccupied.toDp(),
                    ),
                )
            }.map { it.measure(looseConstraints) }

            layout(layoutWidth, layoutHeight) {
                contentPlaceables.forEach { it.placeRelative(0, 0) }
                topBarPlaceables.forEach { it.placeRelative(0, 0) }
                bottomBarPlaceables.forEach { it.placeRelative(0, layoutHeight - bottomBarHeight) }
                snackbarPlaceables.forEach {
                    it.placeRelative(
                        (layoutWidth - snackbarWidth) / 2,
                        layoutHeight - snackbarHeight - bottomOccupied,
                    )
                }
                fabPlaceables.forEach {
                    it.placeRelative(
                        layoutWidth - fabWidth - fabSpacing,
                        layoutHeight - fabHeight - bottomOccupied - fabSpacing,
                    )
                }
            }
        }
    }
}
