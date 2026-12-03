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

package com.github.zly2006.zhihu.ui

import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.FiniteAnimationSpec
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.ui.unit.IntOffset
import androidx.navigation.NavBackStackEntry
import com.github.zly2006.zhihu.viewmodel.sharedArticleAnswerSwitchState
import kotlin.math.abs

// 主壳页面栈的统一转场（E11-4）。此前 Android / Desktop / macOS 三个 adapter 各持一份
// 逐字相同的 `tween(300)` 副本，动效曲线也绕开了设计系统；这里收敛为唯一实现，
// 曲线一律传入 `AppTokens.spatialSpec` / `AppTokens.effectsSpec`。

/** 页面级前进：右侧滑入 + 淡入，与返回的「淡入 + 右滑出」构成对称的 push/pop 隐喻。 */
fun AnimatedContentTransitionScope<NavBackStackEntry>.navPageEnter(
    slide: FiniteAnimationSpec<IntOffset>,
    fade: FiniteAnimationSpec<Float>,
): EnterTransition = slideInHorizontally(slide) { it } + fadeIn(fade)

/** 页面级前进的退场页：只淡出，不做反向滑，避免整页被“拖走”的廉价感。 */
fun AnimatedContentTransitionScope<NavBackStackEntry>.navPageExit(
    fade: FiniteAnimationSpec<Float>,
): ExitTransition = fadeOut(fade)

/** 页面级返回的进场页：淡入。 */
fun AnimatedContentTransitionScope<NavBackStackEntry>.navPopEnter(
    fade: FiniteAnimationSpec<Float>,
): EnterTransition = fadeIn(fade)

/** 页面级返回：当前页向右滑出 + 淡出，呼应“被推开的面板收回”。 */
fun AnimatedContentTransitionScope<NavBackStackEntry>.navPopExit(
    slide: FiniteAnimationSpec<IntOffset>,
    fade: FiniteAnimationSpec<Float>,
): ExitTransition = slideOutHorizontally(slide) { it } + fadeOut(fade)

/**
 * 文章 / 回答页的进场转场：按 [sharedArticleAnswerSwitchState] 的滑动方向取同向滑入，
 * 保证切回答时新页面从手势来的方向进入。默认方向（列表 / deeplink 打开）与页面级前进同构。
 */
fun AnimatedContentTransitionScope<NavBackStackEntry>.articleSwitchEnter(
    slide: FiniteAnimationSpec<IntOffset>,
    fade: FiniteAnimationSpec<Float>,
): EnterTransition = when (sharedArticleAnswerSwitchState.answerTransitionDirection) {
    ArticleAnswerTransitionDirection.VERTICAL_NEXT ->
        slideInVertically(slide) { it } + fadeIn(fade)
    ArticleAnswerTransitionDirection.VERTICAL_PREVIOUS ->
        slideInVertically(slide) { -it } + fadeIn(fade)
    ArticleAnswerTransitionDirection.HORIZONTAL_NEXT ->
        slideInHorizontally(slide) { it } + fadeIn(fade)
    ArticleAnswerTransitionDirection.HORIZONTAL_PREVIOUS ->
        slideInHorizontally(slide) { -it } + fadeIn(fade)
    ArticleAnswerTransitionDirection.DEFAULT ->
        slideInHorizontally(slide) { it } + fadeIn(fade)
}

/**
 * 文章 / 回答页的退场转场：与 [articleSwitchEnter] 镜像（旧页朝手势反方向滑走）。
 * 默认方向原来是 `ExitTransition.None`（旧页滞留到被新页盖住），改为一律淡出。
 */
fun AnimatedContentTransitionScope<NavBackStackEntry>.articleSwitchExit(
    slide: FiniteAnimationSpec<IntOffset>,
    fade: FiniteAnimationSpec<Float>,
): ExitTransition = when (sharedArticleAnswerSwitchState.answerTransitionDirection) {
    ArticleAnswerTransitionDirection.VERTICAL_NEXT ->
        slideOutVertically(slide) { -it } + fadeOut(fade)
    ArticleAnswerTransitionDirection.VERTICAL_PREVIOUS ->
        slideOutVertically(slide) { it } + fadeOut(fade)
    ArticleAnswerTransitionDirection.HORIZONTAL_NEXT ->
        slideOutHorizontally(slide) { -it } + fadeOut(fade)
    ArticleAnswerTransitionDirection.HORIZONTAL_PREVIOUS ->
        slideOutHorizontally(slide) { it } + fadeOut(fade)
    ArticleAnswerTransitionDirection.DEFAULT ->
        fadeOut(fade)
}

/**
 * 主壳底部导航 Pager 的手动交叉淡化：JB Compose 1.12.2 的 foundation 尚未提供
 * `PageTransition` API（androidx/desktop 两侧 jar 均无该类），无法用官方交叉淡化；
 * 这里用随分页偏移衰减的 alpha 做近似——相邻页滑入过程从 [fadeStrength] 渐显到不透明，
 * 消掉纯滑动的生硬感，又因衰减幅度小不会滑出透底空隙。
 */
fun tabPagerFadeAlpha(pageOffset: Float, fadeStrength: Float = 0.3f): Float =
    1f - fadeStrength * abs(pageOffset.coerceIn(-1f, 1f))
