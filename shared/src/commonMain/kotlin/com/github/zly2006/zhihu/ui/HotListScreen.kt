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

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.github.zly2006.zhihu.data.HotListFeed
import com.github.zly2006.zhihu.platform.UserMessageDuration
import com.github.zly2006.zhihu.platform.rememberUserMessageSink
import com.github.zly2006.zhihu.reading.RegisterReadingQueueSource
import com.github.zly2006.zhihu.theme.AppTheme
import com.github.zly2006.zhihu.ui.components.AppErrorState
import com.github.zly2006.zhihu.ui.components.AppScaffold
import com.github.zly2006.zhihu.ui.components.ContentBlockMenuItems
import com.github.zly2006.zhihu.ui.components.FeedCard
import com.github.zly2006.zhihu.ui.components.FeedPullToRefresh
import com.github.zly2006.zhihu.ui.components.FeedSkeletonList
import com.github.zly2006.zhihu.ui.components.FeedTopBar
import com.github.zly2006.zhihu.ui.components.PaginatedList
import com.github.zly2006.zhihu.ui.components.ProgressIndicatorFooter
import com.github.zly2006.zhihu.ui.components.rememberContentBlocker
import com.github.zly2006.zhihu.viewmodel.feed.HotListViewModel
import com.github.zly2006.zhihu.viewmodel.rememberPaginationEnvironment

const val HOT_LIST_LIST_TAG = "hot_list_list"

/**
 * 热榜页面。
 *
 * 页面主体是知乎热榜分页列表，支持下拉刷新、加载更多与双击底栏刷新（[refreshTrigger]）。
 */
@Composable
fun HotListScreen(
    innerPadding: PaddingValues = PaddingValues(0.dp),
    scrollToTopTrigger: Int = 0,
    refreshTrigger: Int = 0,
    isActive: Boolean = true,
) {
    val viewModel: HotListViewModel = viewModel { HotListViewModel() }
    val contentBlocker = rememberContentBlocker(items = { viewModel.displayItems })
    val readingQueueSourceId = "hot-list:total"
    if (isActive) {
        RegisterReadingQueueSource(
            sourceId = readingQueueSourceId,
            items = viewModel.displayItems,
        )
    }
    val environment = rememberPaginationEnvironment(viewModel.allowGuestAccess)
    val userMessages = rememberUserMessageSink()
    val listState = rememberLazyListState()
    var cachedScrollToTopTrigger by remember { mutableIntStateOf(scrollToTopTrigger) }
    var cachedRefreshTrigger by remember { mutableIntStateOf(refreshTrigger) }

    LaunchedEffect(Unit) {
        if (viewModel.displayItems.isEmpty()) {
            viewModel.refresh(environment)
        }
    }

    LaunchedEffect(scrollToTopTrigger, isActive) {
        val action = topLevelReselectAction(
            triggerDelta = scrollToTopTrigger - cachedScrollToTopTrigger,
            isAtTop = listState.firstVisibleItemIndex == 0 && listState.firstVisibleItemScrollOffset == 0,
        )
        if (isActive) {
            when (action) {
                TopLevelReselectAction.Refresh -> viewModel.refresh(environment)
                TopLevelReselectAction.ScrollToTop -> listState.animateScrollToItem(0)
                null -> {}
            }
        }
        cachedScrollToTopTrigger = scrollToTopTrigger
    }

    // 双击底栏刷新（E14-b）：激活时立即回顶并刷新，不受回顶开关限制。
    LaunchedEffect(refreshTrigger, isActive) {
        if (isActive && refreshTrigger != cachedRefreshTrigger) {
            listState.scrollToItem(0)
            viewModel.refresh(environment)
        }
        cachedRefreshTrigger = refreshTrigger
    }

    LaunchedEffect(viewModel.errorMessage) {
        viewModel.errorMessage?.let {
            userMessages.showMessage(it, UserMessageDuration.Long)
        }
    }

    AppScaffold(
        containerColor = AppTheme.colors.background,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            FeedTopBar(
                title = "热榜",
                topInset = WindowInsets.statusBars.asPaddingValues().calculateTopPadding(),
            )
        },
    ) { scaffoldPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(top = scaffoldPadding.calculateTopPadding()),
        ) {
            val listPadding = PaddingValues(bottom = innerPadding.calculateBottomPadding())
            FeedPullToRefresh(viewModel, environment) {
                val errorStateContent: (@Composable () -> Unit)? = viewModel.userFacingError?.let { error ->
                    {
                        AppErrorState(
                            error = error,
                            onRetry = { viewModel.refresh(environment) },
                        )
                    }
                }
                val skeletonContent: (@Composable () -> Unit)? = if (!viewModel.isEnd) {
                    { FeedSkeletonList(showAvatar = false) }
                } else {
                    null
                }
                PaginatedList(
                    items = viewModel.displayItems,
                    listState = listState,
                    onLoadMore = { viewModel.loadMore(environment) },
                    modifier = Modifier
                        .testTag(HOT_LIST_LIST_TAG),
                    contentPadding = listPadding,
                    isEnd = { viewModel.isEnd },
                    footer = ProgressIndicatorFooter,
                    emptyContent = errorStateContent ?: skeletonContent,
                ) { item ->
                    FeedCard(
                        item,
                        readingQueueSourceId = readingQueueSourceId.takeIf { isActive },
                        thumbnailUrl = (item.feed as? HotListFeed)?.children?.firstOrNull()?.thumbnail,
                        menuItems = { dismissMenu ->
                            ContentBlockMenuItems(item, dismissMenu, contentBlocker)
                        },
                    )
                }
            }
        }
    }
}
