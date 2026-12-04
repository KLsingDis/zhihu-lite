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

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.github.zly2006.zhihu.navigation.requestLoginNavigation
import com.github.zly2006.zhihu.platform.PlatformBackHandler
import com.github.zly2006.zhihu.platform.rememberUserMessageSink
import com.github.zly2006.zhihu.reading.RegisterReadingQueueSource
import com.github.zly2006.zhihu.ui.TopLevelReselectAction
import com.github.zly2006.zhihu.ui.components.AppAlertDialog
import com.github.zly2006.zhihu.ui.components.AppButton
import com.github.zly2006.zhihu.ui.components.AppDropdownMenu
import com.github.zly2006.zhihu.ui.components.AppDropdownMenuItem
import com.github.zly2006.zhihu.ui.components.AppIconButton
import com.github.zly2006.zhihu.ui.components.AppScaffold
import com.github.zly2006.zhihu.ui.components.AppTextButton
import com.github.zly2006.zhihu.ui.components.AppTopAppBar
import com.github.zly2006.zhihu.ui.components.FeedCard
import com.github.zly2006.zhihu.ui.components.FeedPullToRefresh
import com.github.zly2006.zhihu.ui.components.PaginatedList
import com.github.zly2006.zhihu.ui.icons.AppIcons
import com.github.zly2006.zhihu.ui.icons.MoreVert
import com.github.zly2006.zhihu.ui.icons.Person
import com.github.zly2006.zhihu.ui.topLevelReselectAction
import com.github.zly2006.zhihu.viewmodel.feed.OnlineHistoryViewModel
import com.github.zly2006.zhihu.viewmodel.rememberPaginationEnvironment
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch

const val ONLINE_HISTORY_OVERFLOW_TAG = "online_history_overflow"

/**
 * 在线浏览历史页面。
 *
 * 页面展示知乎账号侧的浏览历史，提供刷新、分页加载和清空历史入口。它既可能作为底部栏 tab 出现，也可能从账号页快捷入口独立 push。
 * 当前实现本身不绘制返回箭头，底栏显隐由外层 route 决定；如果包装层需要独立返回入口，应由包装层显式传入对应状态。
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun OnlineHistoryScreen(
    scrollToTopTrigger: Int = 0,
    isActive: Boolean = true,
    navigationPadding: PaddingValues = PaddingValues(0.dp),
) {
    val viewModel: OnlineHistoryViewModel = viewModel { OnlineHistoryViewModel() }
    val account = rememberAccountSettingsAccountState().value
    val readingQueueSourceId = "history:online"
    if (isActive) {
        RegisterReadingQueueSource(
            sourceId = readingQueueSourceId,
            items = viewModel.displayItems,
        )
    }
    val paginationEnvironment = rememberPaginationEnvironment(allowGuestAccess = false)
    val userMessages = rememberUserMessageSink()
    val coroutineScope = rememberCoroutineScope()
    val listState = rememberLazyListState()
    var cachedScrollToTopTrigger by remember { mutableIntStateOf(scrollToTopTrigger) }
    var showClearHistoryDialog by remember { mutableStateOf(false) }
    var showActionsMenu by remember { mutableStateOf(false) }

    // 浏览历史只存在知乎账号里：未登录时不能发请求。底栏会预组合相邻页面，
    // 过去游客态也会在这里拉一次接口，拿回 400 后弹出整屏错误框。
    LaunchedEffect(account.login) {
        if (account.login && viewModel.displayItems.isEmpty()) {
            viewModel.refresh(paginationEnvironment)
        }
    }

    LaunchedEffect(scrollToTopTrigger, isActive, account.login) {
        val action = topLevelReselectAction(
            triggerDelta = scrollToTopTrigger - cachedScrollToTopTrigger,
            isAtTop = listState.firstVisibleItemIndex == 0 && listState.firstVisibleItemScrollOffset == 0,
        )
        if (isActive && account.login) {
            when (action) {
                TopLevelReselectAction.Refresh -> viewModel.refresh(paginationEnvironment)
                TopLevelReselectAction.ScrollToTop -> listState.animateScrollToItem(0)
                null -> {}
            }
        }
        cachedScrollToTopTrigger = scrollToTopTrigger
    }

    PlatformBackHandler(enabled = showClearHistoryDialog) {
        showClearHistoryDialog = false
    }

    AppScaffold(
        modifier = Modifier.fillMaxSize(),
        topBar = {
            AppTopAppBar(
                title = { Text("历史记录") },
                actions = {
                    if (account.login) {
                        PlatformBackHandler(enabled = showActionsMenu) {
                            showActionsMenu = false
                        }
                        AppIconButton(
                            modifier = Modifier.testTag(ONLINE_HISTORY_OVERFLOW_TAG),
                            onClick = { showActionsMenu = true },
                        ) {
                            Icon(
                                AppIcons.MoreVert,
                                contentDescription = "更多选项",
                            )

                            AppDropdownMenu(
                                expanded = showActionsMenu,
                                onDismissRequest = { showActionsMenu = false },
                            ) {
                                AppDropdownMenuItem(
                                    text = { Text("清除历史记录") },
                                    onClick = {
                                        showActionsMenu = false
                                        showClearHistoryDialog = true
                                    },
                                )
                            }
                        }
                    }
                },
            )
        },
    ) { innerPadding ->
        if (showClearHistoryDialog) {
            AppAlertDialog(
                onDismissRequest = { showClearHistoryDialog = false },
                title = { Text("确认清除历史记录") },
                text = { Text("此操作会清除当前账号的在线和本地的全部历史记录。") },
                confirmButton = {
                    AppTextButton(onClick = {
                        showClearHistoryDialog = false
                        coroutineScope.launch {
                            paginationEnvironment.clearAllHistory()
                            viewModel.displayItems.clear()
                            userMessages.showShortMessage("已清除所有历史记录")
                        }
                    }) {
                        Text("确认")
                    }
                },
                dismissButton = {
                    AppTextButton(onClick = { showClearHistoryDialog = false }) {
                        Text("我再想想")
                    }
                },
            )
        }
        val listPadding = PaddingValues(
            top = innerPadding.calculateTopPadding(),
            bottom = maxOf(
                innerPadding.calculateBottomPadding(),
                navigationPadding.calculateBottomPadding(),
            ),
        )
        if (account.login) {
            FeedPullToRefresh(viewModel, paginationEnvironment, padding = listPadding) {
                PaginatedList(
                    modifier = Modifier
                        .fillMaxSize()
                        .testTag("online_history_list"),
                    contentPadding = listPadding,
                    items = viewModel.displayItems,
                    listState = listState,
                    onLoadMore = { viewModel.loadMore(paginationEnvironment) },
                    isEnd = { viewModel.isEnd },
                    key = { item -> item.stableKey },
                ) { item ->
                    FeedCard(
                        item,
                        readingQueueSourceId = readingQueueSourceId.takeIf { isActive },
                        menuItems = { dismissMenu ->
                            AppDropdownMenuItem(
                                text = { Text("删除该条历史记录") },
                                onClick = {
                                    dismissMenu()
                                    coroutineScope.launch {
                                        try {
                                            viewModel.deleteItem(paginationEnvironment, item)
                                            userMessages.showShortMessage("已删除")
                                        } catch (error: CancellationException) {
                                            throw error
                                        } catch (_: Exception) {
                                            userMessages.showShortMessage("操作失败")
                                        }
                                    }
                                },
                            )
                        },
                    )
                }
            }
        } else {
            OnlineHistoryGuestState(listPadding)
        }
    }
}

/** 游客态的浏览历史页：只说明需要登录，不发任何账号请求。 */
@Composable
private fun OnlineHistoryGuestState(contentPadding: PaddingValues) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(contentPadding)
            .padding(horizontal = 32.dp, vertical = 48.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Surface(
            shape = CircleShape,
            color = MaterialTheme.colorScheme.surfaceContainerHighest,
        ) {
            Icon(
                imageVector = AppIcons.Person,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier
                    .padding(16.dp)
                    .size(32.dp),
            )
        }
        Spacer(Modifier.height(16.dp))
        Text(
            text = "登录后查看浏览历史",
            style = MaterialTheme.typography.titleMedium,
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(4.dp))
        Text(
            text = "浏览历史保存在知乎账号中，登录后可在这里查看并清理。",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(24.dp))
        AppButton(onClick = ::requestLoginNavigation) {
            Text("登录知乎")
        }
    }
}
