/*
 * Zhihu++ - Free & Ad-Free Zhihu client for all platforms.
 * Copyright (C) 2024-2026, zly2006 <i@zly2006.me>
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as
 * published by the Free Software Foundation (version 3 only).
 *
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE. See the
 * GNU Affero General Public License for more details.
 *
 * You should have received a copy of the GNU Affero General Public License
 * along with this program. If not, see <https://www.gnu.org/licenses/>.
 */

package com.github.zly2006.zhihu.ui.article

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBars
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.github.zly2006.zhihu.navigation.ArticleType
import com.github.zly2006.zhihu.theme.AppTokens
import com.github.zly2006.zhihu.ui.components.AppCircularProgressIndicator
import com.github.zly2006.zhihu.ui.components.DraggableRefreshButton
import com.github.zly2006.zhihu.ui.icons.AppIcons
import com.github.zly2006.zhihu.ui.icons.SkipNext
import com.github.zly2006.zhihu.ui.primitives.Icon
import kotlinx.coroutines.delay

// SkipNext 在 24dp 视口内字形高 200/256 → 18.75dp；放大到 25dp 后字形高 19.53dp，
// 与收藏按钮的 19.5dp 一致。
private val SkipNextIconSize = 25.dp

@Composable
internal fun ArticleSkipAnswerButton(
    articleType: ArticleType,
    buttonSkipAnswer: Boolean,
    isImmersiveMode: Boolean,
    autoHideSkipAnswerButton: Boolean,
    bottomBarState: ArticleBottomBarState,
    readingPlayerOverlayPadding: Dp,
    scrollState: ScrollState,
    answerNavigationState: ArticleAnswerNavigationState,
    onToggleImmersiveMode: () -> Unit,
) {
    if (articleType != ArticleType.Answer || !buttonSkipAnswer || isImmersiveMode) return

    val density = LocalDensity.current
    val isAtTop by remember(scrollState) {
        derivedStateOf { scrollState.value == 0 }
    }
    val showSkipButton = !autoHideSkipAnswerButton || bottomBarState.isScrollingUp || isAtTop
    val skipButtonAlpha by animateFloatAsState(
        targetValue = if (showSkipButton) 1f else 0f,
        animationSpec = tween(AppTokens.motion.base),
        label = "skipButtonAlpha",
    )
    var fabClickCount by remember { mutableIntStateOf(0) }
    LaunchedEffect(fabClickCount) {
        if (fabClickCount > 0) {
            delay(350)
            if (fabClickCount >= 2) {
                onToggleImmersiveMode()
            } else {
                if (showSkipButton) {
                    answerNavigationState.navigateToNext()
                }
            }
            fabClickCount = 0
        }
    }
    val fallbackBottomBarHeight =
        58.dp + WindowInsets.systemBars.asPaddingValues().calculateBottomPadding()
    val bottomBarHeight = with(density) { bottomBarState.heightPx.toDp() }
        .takeIf { it > 0.dp } ?: fallbackBottomBarHeight
    DraggableRefreshButton(
        modifier = Modifier.graphicsLayer { alpha = skipButtonAlpha },
        onClick = { fabClickCount++ },
        preferenceName = "buttonSkipAnswer",
        bottomAvoidance = bottomBarHeight + 8.dp + readingPlayerOverlayPadding,
        interactive = showSkipButton,
    ) {
        if (answerNavigationState.navigatingToNextAnswer) {
            AppCircularProgressIndicator(modifier = Modifier.size(30.dp))
        } else {
            Icon(
                AppIcons.SkipNext,
                contentDescription = "下一个回答",
                modifier = Modifier.size(SkipNextIconSize),
            )
        }
    }
}
