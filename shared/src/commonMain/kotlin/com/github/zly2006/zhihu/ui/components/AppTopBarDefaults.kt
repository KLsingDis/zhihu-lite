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

import androidx.compose.animation.core.AnimationSpec
import androidx.compose.animation.core.DecayAnimationSpec
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.TopAppBarScrollBehavior
import androidx.compose.material3.TopAppBarState
import androidx.compose.material3.rememberTopAppBarState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.github.zly2006.zhihu.theme.AppTheme

/**
 * 「这也」顶栏色彩槽位，替代 M3 `TopAppBarColors`。
 *
 * 六个槽位与 M3 同名同义，迁移只换类型；业务层不再接触 `material3` 的顶栏 API。
 */
@Immutable
data class AppTopBarColors(
    val containerColor: Color,
    val scrolledContainerColor: Color,
    val navigationIconContentColor: Color,
    val titleContentColor: Color,
    val actionIconContentColor: Color,
    val subtitleContentColor: Color,
)

/**
 * 顶栏折叠状态，替代 M3 `TopAppBarState`。
 *
 * 写入经 M3 state 的 setter 钳制到 `[heightOffsetLimit, 0]`，overscroll 不会把顶栏推出屏幕；
 * 读出的 [collapsedFraction] 仍由同一份状态推导，单行/两行顶栏的容器色与标题透明度都走它。
 */
@Stable
class AppTopBarState internal constructor(
    internal val m3State: TopAppBarState,
) {
    var heightOffset: Float
        get() = m3State.heightOffset
        set(value) {
            m3State.heightOffset = value
        }

    var heightOffsetLimit: Float
        get() = m3State.heightOffsetLimit
        set(value) {
            m3State.heightOffsetLimit = value
        }

    var contentOffset: Float
        get() = m3State.contentOffset
        set(value) {
            m3State.contentOffset = value
        }

    val collapsedFraction: Float
        get() = m3State.collapsedFraction
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun rememberAppTopBarState(
    initialHeightOffsetLimit: Float = -Float.MAX_VALUE,
    initialHeightOffset: Float = 0f,
    initialContentOffset: Float = 0f,
): AppTopBarState {
    val state =
        rememberTopAppBarState(
            initialHeightOffsetLimit = initialHeightOffsetLimit,
            initialHeightOffset = initialHeightOffset,
            initialContentOffset = initialContentOffset,
        )
    return remember(state) { AppTopBarState(state) }
}

/**
 * 顶栏折叠力学，替代 M3 `TopAppBarScrollBehavior`。
 *
 * M3 仍是力学引擎（nested-scroll 与吸附），这里只把状态、动画规格与连接器换成本项目类型。
 */
@Stable
interface AppTopBarScrollBehavior {
    val state: AppTopBarState
    val snapAnimationSpec: AnimationSpec<Float>?
    val flingAnimationSpec: DecayAnimationSpec<Float>?
    val isPinned: Boolean
    val nestedScrollConnection: NestedScrollConnection
}

/** 把库内滚动行为适配到本项目类型；状态包装保持同一实例，避免 `remember` 键漂移。 */
@OptIn(ExperimentalMaterial3Api::class)
@Stable
private class Material3TopBarScrollBehavior(
    private val delegate: TopAppBarScrollBehavior,
    override val state: AppTopBarState,
) : AppTopBarScrollBehavior {
    override val snapAnimationSpec: AnimationSpec<Float>?
        get() = delegate.snapAnimationSpec

    override val flingAnimationSpec: DecayAnimationSpec<Float>?
        get() = delegate.flingAnimationSpec

    override val isPinned: Boolean
        get() = delegate.isPinned

    override val nestedScrollConnection: NestedScrollConnection
        get() = delegate.nestedScrollConnection
}

/**
 * 顶栏默认值：色彩、尺寸与折叠力学统一从这里取。
 *
 * 色彩默认值与 M3 token 对齐（surface / surfaceContainer / onSurface / onSurfaceVariant），
 * 尺寸取 M3 顶栏 token 的数值，保证 E14 前后的顶栏几何一致。
 */
object AppTopBarDefaults {
    val windowInsets: WindowInsets
        @Composable
        @OptIn(ExperimentalMaterial3Api::class)
        get() = TopAppBarDefaults.windowInsets

    /** M3 `TopAppBarDefaults.ContentPadding` 全零；左右留白由顶栏布局内部统一处理。 */
    val contentPadding: PaddingValues = PaddingValues(0.dp)

    val collapsedHeight: Dp = 64.dp
    val expandedHeightWithSubtitle: Dp = 136.dp
    val expandedHeightWithoutSubtitle: Dp = 112.dp
    val largeExpandedHeight: Dp = 152.dp

    @Composable
    @ReadOnlyComposable
    fun topAppBarColors(
        containerColor: Color = AppTheme.colors.surface,
        scrolledContainerColor: Color = AppTheme.colors.surfaceContainer,
        navigationIconContentColor: Color = AppTheme.colors.onSurface,
        titleContentColor: Color = AppTheme.colors.onSurface,
        actionIconContentColor: Color = AppTheme.colors.onSurfaceVariant,
        subtitleContentColor: Color = AppTheme.colors.onSurfaceVariant,
    ): AppTopBarColors =
        AppTopBarColors(
            containerColor = containerColor,
            scrolledContainerColor = scrolledContainerColor,
            navigationIconContentColor = navigationIconContentColor,
            titleContentColor = titleContentColor,
            actionIconContentColor = actionIconContentColor,
            subtitleContentColor = subtitleContentColor,
        )

    /** 设置页用的折叠行为：滚动时收起，顶部剩 64dp。 */
    @OptIn(ExperimentalMaterial3Api::class)
    @Composable
    fun exitUntilCollapsedScrollBehavior(
        state: AppTopBarState = rememberAppTopBarState(),
        canScroll: () -> Boolean = { true },
    ): AppTopBarScrollBehavior {
        val delegate =
            TopAppBarDefaults.exitUntilCollapsedScrollBehavior(
                state = state.m3State,
                canScroll = canScroll,
            )
        return remember(delegate, state) { Material3TopBarScrollBehavior(delegate, state) }
    }

    /** 上滑立即展开、下滑立即收起的行为；两行顶栏用 [rememberEnterAlwaysScrollBehavior] 的定制版。 */
    @OptIn(ExperimentalMaterial3Api::class)
    @Composable
    fun enterAlwaysScrollBehavior(
        state: AppTopBarState = rememberAppTopBarState(),
        canScroll: () -> Boolean = { true },
    ): AppTopBarScrollBehavior {
        val delegate =
            TopAppBarDefaults.enterAlwaysScrollBehavior(
                state = state.m3State,
                canScroll = canScroll,
            )
        return remember(delegate, state) { Material3TopBarScrollBehavior(delegate, state) }
    }
}
