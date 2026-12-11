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

import androidx.compose.animation.AnimatedVisibilityScope
import androidx.compose.animation.BoundsTransform
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.SharedTransitionScope
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Rect
import com.github.zly2006.zhihu.navigation.Article
import com.github.zly2006.zhihu.theme.AppTokens

// 卡片→文章的共享元素（E11-5）的接入层：作用域注入（CompositionLocal）、
// 键推导（articleShared*Key）与挂接（Modifier.sharedFeedElement）唯一实现。
// 只有列表 NavHost 被 SharedTransitionLayout 包裹并注入作用域；大屏分栏的
// 详情栏在布局树外，取不到作用域，自动退化为普通页面转场，不会半路 morph。

@OptIn(ExperimentalSharedTransitionApi::class)
val LocalSharedTransitionScope = staticCompositionLocalOf<SharedTransitionScope?> { null }

val LocalNavAnimatedVisibilityScope = staticCompositionLocalOf<AnimatedVisibilityScope?> { null }

// 键以 Article 路由身份 (type, id) 派生：卡片侧从 item.navDestination、
// 文章侧从 entry.toRoute() 各自算出同一字符串。不能用 navDestinationJson——
// 文章页拿到的是反序列化后的对象，重序列化不保证与原 JSON 逐字节一致。

/** 标题共享键：文本两端字号、行数不同，走 sharedBounds 交叉淡化而非拉伸。 */
fun articleSharedTitleKey(article: Article): String = "article-title-${article.type}-${article.id}"

/** 作者头像共享键：同一图片做 hero 缩放，走 sharedElement。 */
fun articleSharedAvatarKey(article: Article): String = "article-avatar-${article.type}-${article.id}"

/**
 * 把元素注册为卡片→文章共享元素。[key] 为 null、或当前子树不在
 * SharedTransitionLayout / NavHost 作用域内（分栏详情、对话框、测试场景）时
 * 原样返回，调用方无须判空。[crossFade] 用 sharedBounds：内容不拉伸，
 * 过渡中两端内容交叉淡化，适合标题这类文本。
 *
 * [boundsTransform] 默认走 [AppTokens.spatialSpec]，与 [navPageEnter] 的页面转场
 * 共用同一条时间线；默认的 `DefaultBoundsTransform` 是另一条 spring，元素会先于
 * 页面淡入落地，观感就是「落位前跳了一下」（E12-2）。
 */
@Composable
@OptIn(ExperimentalSharedTransitionApi::class)
fun Modifier.sharedFeedElement(
    key: String?,
    crossFade: Boolean = false,
    boundsTransform: BoundsTransform? = null,
): Modifier {
    if (key == null) return this
    val shared = LocalSharedTransitionScope.current ?: return this
    val visibility = LocalNavAnimatedVisibilityScope.current ?: return this
    val matchedBoundsTransform = boundsTransform ?: rememberPageMatchedBoundsTransform()
    return with(shared) {
        val state = rememberSharedContentState(key)
        if (crossFade) {
            this@sharedFeedElement.sharedBounds(
                sharedContentState = state,
                animatedVisibilityScope = visibility,
                boundsTransform = matchedBoundsTransform,
            )
        } else {
            this@sharedFeedElement.sharedElement(
                sharedContentState = state,
                animatedVisibilityScope = visibility,
                boundsTransform = matchedBoundsTransform,
            )
        }
    }
}

/** 共享元素的 bounds 动画复用页面转场的官方 spring，避免元素与页面各走一条曲线。 */
@Composable
@OptIn(ExperimentalSharedTransitionApi::class)
private fun rememberPageMatchedBoundsTransform(): BoundsTransform {
    val spec = AppTokens.spatialSpec<Rect>()
    return remember(spec) { BoundsTransform { _, _ -> spec } }
}
