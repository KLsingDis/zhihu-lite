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

package com.github.zly2006.zhihu.ui.article

const val ARTICLE_DOUBLE_TAP_ACTION_PREFERENCE_KEY = "articleDoubleTapAction"

/**
 * 文章/回答正文双击手势的可配置动作。
 *
 * 默认 [VoteUpOnly]：双击即赞同，若已赞同则只再次播放赞同微动效与触觉反馈，避免误触撤赞。
 */
enum class ArticleDoubleTapAction(
    val preferenceValue: String,
    val label: String,
) {
    VoteUpOnly("voteUpOnly", "赞同（不误撤赞）"),
    ToggleVoteUp("toggleVoteUp", "切换赞同 / 取消"),
    ToggleBookmark("toggleBookmark", "收藏"),
    OpenComments("openComments", "打开评论区"),
    ToggleImmersive("toggleImmersive", "切换沉浸阅读"),
    ScrollToTop("scrollToTop", "回到顶部"),
    None("none", "关闭"),
    ;

    companion object {
        fun fromPreference(value: String?): ArticleDoubleTapAction = entries.firstOrNull {
            it.preferenceValue == value
        } ?: VoteUpOnly
    }
}
