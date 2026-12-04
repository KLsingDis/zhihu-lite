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

import androidx.compose.animation.core.FastOutLinearInEasing
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.isTraversalGroup
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.github.zly2006.zhihu.theme.AppTheme

/**
 * 单行顶栏（E14-b 自建）：64dp 标题行，机械与两行顶栏同源——
 * 容器色随 collapsedFraction 走 FastOutLinearIn 插值，拖拽跟手复用 [rememberAppBarDragModifier]。
 * 外观、色彩与折叠状态全部走本项目类型，M3 只在 [AppTopBarDefaults] 内部充当力学引擎。
 */
@Composable
private fun SingleRowTopAppBar(
    title: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    navigationIcon: @Composable () -> Unit = {},
    actions: @Composable RowScope.() -> Unit = {},
    windowInsets: WindowInsets = AppTopBarDefaults.windowInsets,
    colors: AppTopBarColors = AppTopBarDefaults.topAppBarColors(),
    scrollBehavior: AppTopBarScrollBehavior? = null,
    titleHorizontalAlignment: Alignment.Horizontal = Alignment.Start,
) {
    val colorTransitionFraction = { scrollBehavior?.state?.collapsedFraction ?: 0f }
    val appBarContainerColor = {
        lerp(
            colors.containerColor,
            colors.scrolledContainerColor,
            FastOutLinearInEasing.transform(colorTransitionFraction()),
        )
    }
    Box(
        modifier =
            modifier
                .then(rememberAppBarDragModifier(scrollBehavior))
                .drawBehind { drawRect(color = appBarContainerColor()) }
                .semantics { isTraversalGroup = true }
                .pointerInput(Unit) {},
    ) {
        TopAppBarLayout(
            modifier =
                Modifier
                    .windowInsetsPadding(windowInsets)
                    .clipToBounds(),
            scrolledOffset = { 0f },
            navigationIconContentColor = colors.navigationIconContentColor,
            titleContentColor = colors.titleContentColor,
            actionIconContentColor = colors.actionIconContentColor,
            subtitleContentColor = colors.subtitleContentColor,
            title = title,
            titleTextStyle = AppTheme.type.titleLarge,
            subtitle = null,
            subtitleTextStyle = AppTheme.type.titleSmall,
            titleAlpha = { 1f },
            titleVerticalArrangement = Arrangement.Center,
            titleHorizontalAlignment = titleHorizontalAlignment,
            titleBottomPadding = 0,
            hideTitleSemantics = false,
            navigationIcon = navigationIcon,
            actions = {
                Row(
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically,
                    content = actions,
                )
            },
            height = AppTopBarDefaults.collapsedHeight,
            contentPadding = AppTopBarDefaults.contentPadding,
        )
    }
}

@Composable
fun AppTopAppBar(
    title: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    navigationIcon: @Composable () -> Unit = {},
    actions: @Composable RowScope.() -> Unit = {},
    windowInsets: WindowInsets = AppTopBarDefaults.windowInsets,
    colors: AppTopBarColors = AppTopBarDefaults.topAppBarColors(),
    scrollBehavior: AppTopBarScrollBehavior? = null,
) {
    SingleRowTopAppBar(
        title = title,
        modifier = modifier,
        navigationIcon = navigationIcon,
        actions = actions,
        windowInsets = windowInsets,
        colors = colors,
        scrollBehavior = scrollBehavior,
        titleHorizontalAlignment = Alignment.Start,
    )
}

@Composable
fun AppCenterAlignedTopAppBar(
    title: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    navigationIcon: @Composable () -> Unit = {},
    actions: @Composable RowScope.() -> Unit = {},
    windowInsets: WindowInsets = AppTopBarDefaults.windowInsets,
    colors: AppTopBarColors = AppTopBarDefaults.topAppBarColors(),
    scrollBehavior: AppTopBarScrollBehavior? = null,
) {
    SingleRowTopAppBar(
        title = title,
        modifier = modifier,
        navigationIcon = navigationIcon,
        actions = actions,
        windowInsets = windowInsets,
        colors = colors,
        scrollBehavior = scrollBehavior,
        titleHorizontalAlignment = Alignment.CenterHorizontally,
    )
}

/** 大顶栏：展开 152dp headlineMedium、收起 64dp titleLarge，折叠机械委托两行顶栏。 */
@Composable
fun AppLargeTopAppBar(
    title: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    navigationIcon: @Composable () -> Unit = {},
    actions: @Composable RowScope.() -> Unit = {},
    windowInsets: WindowInsets = AppTopBarDefaults.windowInsets,
    colors: AppTopBarColors = AppTopBarDefaults.topAppBarColors(),
    scrollBehavior: AppTopBarScrollBehavior? = null,
) {
    TwoRowsTopAppBar(
        modifier = modifier,
        title = title,
        titleTextStyle = AppTheme.type.headlineMedium,
        titleBottomPadding = 0.dp,
        smallTitle = title,
        smallTitleTextStyle = AppTheme.type.titleLarge,
        subtitle = null,
        subtitleTextStyle = AppTheme.type.titleSmall,
        smallSubtitle = null,
        smallSubtitleTextStyle = AppTheme.type.titleSmall,
        titleHorizontalAlignment = Alignment.Start,
        navigationIcon = navigationIcon,
        actions = actions,
        collapsedHeight = AppTopBarDefaults.collapsedHeight,
        expandedHeight = AppTopBarDefaults.largeExpandedHeight,
        windowInsets = windowInsets,
        colors = colors,
        scrollBehavior = scrollBehavior,
    )
}
