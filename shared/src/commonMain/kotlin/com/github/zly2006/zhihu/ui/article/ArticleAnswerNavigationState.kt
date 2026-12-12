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

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.navigation.NavHostController
import androidx.navigation.toRoute
import com.github.zly2006.zhihu.navigation.AnswerNavigator
import com.github.zly2006.zhihu.navigation.Article
import com.github.zly2006.zhihu.navigation.ArticleType
import com.github.zly2006.zhihu.navigation.NavDestination
import com.github.zly2006.zhihu.navigation.Navigator
import com.github.zly2006.zhihu.navigation.withReadingQueueSource
import com.github.zly2006.zhihu.ui.ArticleAnswerSwitchState
import com.github.zly2006.zhihu.ui.ArticleAnswerTransitionDirection
import com.github.zly2006.zhihu.ui.hasRoute
import com.github.zly2006.zhihu.viewmodel.ArticleViewModel
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch

@Stable
internal class ArticleAnswerNavigationState(
    private val switchState: ArticleAnswerSwitchState?,
    private val viewModel: ArticleViewModel,
    private val navigator: Navigator,
    private val navController: NavHostController?,
    private val coroutineScope: CoroutineScope,
    private val readingQueueSourceId: String?,
) {
    var navigatingToNextAnswer by mutableStateOf(false)
        private set

    var navigatingToPreviousAnswer by mutableStateOf(false)
        private set

    val answerNavigator: AnswerNavigator?
        get() = switchState?.navigator

    fun prepareArticle() {
        val state = switchState ?: return
        if (!state.navigatingFromAnswerSwitch) {
            state.reset()
        }
        state.navigatingFromAnswerSwitch = false
        state.answerTransitionDirection = ArticleAnswerTransitionDirection.DEFAULT

        val pending = state.pendingInitialContent ?: return
        viewModel.applyCachedContent(pending)
        state.pendingInitialContent = null
    }

    fun navigateToPrevious() {
        if (navigatingToPreviousAnswer) return
        val state = switchState ?: return
        val answerNavigator = state.navigator ?: return
        state.answerTransitionDirection = ArticleAnswerTransitionDirection.VERTICAL_PREVIOUS
        state.navigatingFromAnswerSwitch = true
        answerNavigator.pushAnswer(viewModel.toCachedContent(sourceLabel = answerNavigator.sourceName))

        val historyPrevious = answerNavigator.goToPrevious()
        if (historyPrevious != null) {
            state.pendingInitialContent = historyPrevious
            state.promoteForNavigation(state.answerTransitionDirection)
            navigate(historyPrevious.article)
            return
        }

        state.pendingInitialContent = answerNavigator.previousAnswer
        state.promoteForNavigation(state.answerTransitionDirection)
        navigatingToPreviousAnswer = true
        coroutineScope.launch {
            try {
                answerNavigator.loadPrevious()?.let { navigate(it.article) }
            } finally {
                navigatingToPreviousAnswer = false
            }
        }
    }

    fun navigateToNext() {
        if (navigatingToNextAnswer) return
        val state = switchState ?: return
        val answerNavigator = state.navigator ?: return
        state.answerTransitionDirection = ArticleAnswerTransitionDirection.VERTICAL_NEXT
        state.navigatingFromAnswerSwitch = true
        answerNavigator.pushAnswer(viewModel.toCachedContent(sourceLabel = answerNavigator.sourceName))

        val historyNext = answerNavigator.goToNext()
        if (historyNext != null) {
            state.pendingInitialContent = historyNext
            state.promoteForNavigation(state.answerTransitionDirection)
            navigate(historyNext.article)
            return
        }

        state.pendingInitialContent = answerNavigator.nextAnswer
        state.promoteForNavigation(state.answerTransitionDirection)
        navigatingToNextAnswer = true
        coroutineScope.launch {
            try {
                answerNavigator.loadNext()?.let(::navigate)
            } finally {
                navigatingToNextAnswer = false
            }
        }
    }

    private fun navigate(article: Article) {
        val controller = navController
        val currentIsAnswerRoute = controller?.currentBackStackEntry?.hasRoute(Article::class) == true &&
            controller.currentBackStackEntry?.toRoute<Article>()?.type == ArticleType.Answer
        dispatchAnswerSwitchNavigation(
            target = article.withReadingQueueSource(readingQueueSourceId),
            currentIsAnswerRoute = currentIsAnswerRoute,
            replaceCurrent = navigator.onReplaceCurrent,
            popCurrent = { controller?.popBackStack() },
            navigate = navigator.onNavigate,
        )
    }
}

/**
 * 回答切换时的导航分派。
 *
 * 平台提供 [replaceCurrent] 时用一次「替换栈顶」完成交接：旧回答退场、新回答进场都落在同一段转场里，
 * 中间不会退回来源列表，也就没有 pop 再 push 的两段等待。平台没有实现时退回旧的 pop + push。
 */
internal fun dispatchAnswerSwitchNavigation(
    target: NavDestination,
    currentIsAnswerRoute: Boolean,
    replaceCurrent: ((NavDestination) -> Unit)?,
    popCurrent: () -> Unit,
    navigate: (NavDestination) -> Unit,
) {
    if (currentIsAnswerRoute && replaceCurrent != null) {
        replaceCurrent(target)
        return
    }
    if (currentIsAnswerRoute) popCurrent()
    navigate(target)
}

@Composable
internal fun rememberArticleAnswerNavigationState(
    switchState: ArticleAnswerSwitchState?,
    viewModel: ArticleViewModel,
    navigator: Navigator,
    navController: NavHostController?,
    readingQueueSourceId: String?,
): ArticleAnswerNavigationState {
    val coroutineScope = rememberCoroutineScope()
    val state = remember(switchState, viewModel, navigator, navController, coroutineScope, readingQueueSourceId) {
        ArticleAnswerNavigationState(
            switchState = switchState,
            viewModel = viewModel,
            navigator = navigator,
            navController = navController,
            coroutineScope = coroutineScope,
            readingQueueSourceId = readingQueueSourceId,
        )
    }
    return state
}
