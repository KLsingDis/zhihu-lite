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

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import coil3.compose.AsyncImage
import com.github.zly2006.zhihu.data.DailySection
import com.github.zly2006.zhihu.data.DailyStory
import com.github.zly2006.zhihu.data.fetchDailyStoryDestination
import com.github.zly2006.zhihu.navigation.LocalNavigator
import com.github.zly2006.zhihu.platform.isLiteVariant
import com.github.zly2006.zhihu.theme.AppTheme
import com.github.zly2006.zhihu.theme.AppTokens
import com.github.zly2006.zhihu.ui.components.AppAlertDialog
import com.github.zly2006.zhihu.ui.components.AppCardDefaults
import com.github.zly2006.zhihu.ui.components.AppCircularProgressIndicator
import com.github.zly2006.zhihu.ui.components.AppDatePickerDialog
import com.github.zly2006.zhihu.ui.components.AppIconButton
import com.github.zly2006.zhihu.ui.components.AppPullToRefresh
import com.github.zly2006.zhihu.ui.components.AppScaffold
import com.github.zly2006.zhihu.ui.components.AppSkeleton
import com.github.zly2006.zhihu.ui.components.AppTextButton
import com.github.zly2006.zhihu.ui.components.AppTopAppBar
import com.github.zly2006.zhihu.ui.components.AppTopBarDefaults
import com.github.zly2006.zhihu.ui.icons.AccessTime
import com.github.zly2006.zhihu.ui.icons.AppIcons
import com.github.zly2006.zhihu.ui.icons.DateRange
import com.github.zly2006.zhihu.ui.primitives.Icon
import com.github.zly2006.zhihu.ui.primitives.Text
import com.github.zly2006.zhihu.util.formatDailyDate
import com.github.zly2006.zhihu.util.formatDailyDateSelection
import com.github.zly2006.zhihu.viewmodel.DailyViewModel
import com.github.zly2006.zhihu.viewmodel.getOrFetchContentDetail
import com.github.zly2006.zhihu.viewmodel.rememberPaginationEnvironment
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.supervisorScope
import kotlinx.coroutines.withContext
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime
import kotlin.time.Clock
import kotlin.time.ExperimentalTime

/**
 * 知乎日报页面。
 *
 * 顶部提供日期切换和刷新，主体展示指定日期的日报内容并支持继续加载历史日期。日报条目可能跳转到站内内容或外部链接，
 * 因此页面同时依赖 [LocalNavigator] 和系统 URI 打开能力。
 */
@OptIn(ExperimentalTime::class)
@Composable
fun DailyScreen(
    scrollToTopTrigger: Int = 0,
    refreshTrigger: Int = 0,
    isActive: Boolean = true,
    navigationPadding: PaddingValues = PaddingValues(0.dp),
) {
    val navigator = LocalNavigator.current
    val environment = rememberPaginationEnvironment(allowGuestAccess = false)
    val httpClient = environment.httpClient()
    val uriHandler = LocalUriHandler.current
    val viewModel = viewModel { DailyViewModel() }
    var isRefreshing by remember { mutableStateOf(false) }
    var currentViewingDate by remember { mutableStateOf("") }
    var showDatePicker by remember { mutableStateOf(false) }
    var missingOriginStoryUrl by remember { mutableStateOf<String?>(null) }
    var pendingDateSelection by remember { mutableStateOf<String?>(null) }
    var openingStoryId by remember { mutableStateOf<Long?>(null) }
    val scope = rememberCoroutineScope()
    val listState = rememberLazyListState()
    var cachedScrollToTopTrigger by remember { mutableIntStateOf(scrollToTopTrigger) }
    var cachedRefreshTrigger by remember { mutableIntStateOf(refreshTrigger) }
    LaunchedEffect(listState, viewModel.sections) {
        currentViewingDate = resolveViewingDate(
            firstVisibleItemIndex = listState.firstVisibleItemIndex,
            sections = viewModel.sections,
        )
        snapshotFlow { listState.firstVisibleItemIndex }
            .collect { index ->
                currentViewingDate = resolveViewingDate(
                    firstVisibleItemIndex = index,
                    sections = viewModel.sections,
                )
            }
    }

    LaunchedEffect(listState) {
        // 滚动到底部时加载更多
        snapshotFlow {
            val info = listState.layoutInfo
            (info.visibleItemsInfo.lastOrNull()?.index ?: 0) to info.totalItemsCount
        }.collect { (last, total) ->
            if (total > 0 && last >= total - 3) {
                viewModel.loadMore(httpClient)
            }
        }
    }

    LaunchedEffect(Unit) {
        if (viewModel.sections.isEmpty()) {
            viewModel.loadLatest(httpClient)
        }
    }

    // 首屏列表出来后预取前 4 条日报的站内目标；点击时命中缓存即可立即导航。
    // 不预取整页：详情接口是逐条请求，首屏 4 条足够覆盖最常见的点击。
    LaunchedEffect(viewModel.sections) {
        val stories = viewModel.sections
            .firstOrNull()
            ?.stories
            ?.take(4)
            .orEmpty()
        if (stories.isEmpty()) return@LaunchedEffect
        supervisorScope {
            stories.forEach { story ->
                launch(Dispatchers.Default) {
                    runCatching {
                        val destination = httpClient.fetchDailyStoryDestination(story)
                        // 解析出站内目标后顺手预取正文；Article/Question/Pin 的详情页
                        // 都走 ContentDetailCache，点击后可以直接命中。
                        if (destination != null) environment.getOrFetchContentDetail(destination)
                    }
                }
            }
        }
    }

    if (!isLiteVariant) {
        LaunchedEffect(showDatePicker, pendingDateSelection) {
            if (showDatePicker) return@LaunchedEffect
            val selectedDate = pendingDateSelection ?: return@LaunchedEffect
            // AppDatePickerDialog 宿主在平台窗口中。推迟页面替换，等关闭中的对话框
            // 把焦点与测量工作交还主内容窗口，避免同帧抢占。
            withFrameNanos { }
            viewModel.loadDate(httpClient, selectedDate)
            listState.scrollToItem(0)
            if (pendingDateSelection == selectedDate) {
                pendingDateSelection = null
            }
        }
    }

    val doRefresh: () -> Unit = {
        scope.launch {
            isRefreshing = true
            viewModel.loadLatest(httpClient)
            listState.scrollToItem(0)
            isRefreshing = false
        }
    }

    LaunchedEffect(scrollToTopTrigger, isActive) {
        val action = topLevelReselectAction(
            triggerDelta = scrollToTopTrigger - cachedScrollToTopTrigger,
            isAtTop = listState.firstVisibleItemIndex == 0 && listState.firstVisibleItemScrollOffset == 0,
        )
        if (isActive) {
            when (action) {
                TopLevelReselectAction.Refresh -> doRefresh()
                TopLevelReselectAction.ScrollToTop -> listState.animateScrollToItem(0)
                null -> {}
            }
        }
        cachedScrollToTopTrigger = scrollToTopTrigger
    }

    // 双击底栏刷新（E14-b）：激活时重新拉取最新日报并回顶，不受回顶开关限制。
    LaunchedEffect(refreshTrigger, isActive) {
        if (isActive && refreshTrigger != cachedRefreshTrigger) {
            doRefresh()
        }
        cachedRefreshTrigger = refreshTrigger
    }

    if (!isLiteVariant && showDatePicker) {
        val now = Clock.System.now()
        AppDatePickerDialog(
            initialDate = now.toLocalDateTime(TimeZone.currentSystemDefault()).date,
            onDismissRequest = { showDatePicker = false },
            onConfirm = { date ->
                showDatePicker = false
                pendingDateSelection = formatDailyDateSelection(date)
            },
        )
    }

    missingOriginStoryUrl?.let { storyUrl ->
        AppAlertDialog(
            onDismissRequest = { missingOriginStoryUrl = null },
            text = { Text("由于知乎的 Bug，无法找到原文") },
            confirmButton = {
                AppTextButton(onClick = {
                    missingOriginStoryUrl = null
                    uriHandler.openUri(storyUrl)
                }) {
                    Text("在浏览器中打开")
                }
            },
            dismissButton = {
                AppTextButton(onClick = { missingOriginStoryUrl = null }) {
                    Text("知道了")
                }
            },
        )
    }

    AppScaffold(
        topBar = {
            AppTopAppBar(
                title = {
                    Column {
                        Text(
                            "知乎日报",
                            style = AppTheme.type.titleLarge.copy(
                                fontWeight = FontWeight.Bold,
                            ),
                            modifier = Modifier.testTag(DAILY_SCREEN_TITLE_TAG),
                        )
                        if (currentViewingDate.isNotEmpty()) {
                            Text(
                                currentViewingDate,
                                style = AppTheme.type.bodySmall.copy(
                                    color = AppTheme.colors.onSurface.copy(alpha = 0.6f),
                                ),
                                modifier = Modifier.testTag(DAILY_SCREEN_CURRENT_DATE_TAG),
                            )
                        }
                    }
                },
                actions = {
                    if (!isLiteVariant) {
                        AppIconButton(
                            onClick = { showDatePicker = true },
                            modifier = Modifier.testTag(DAILY_SCREEN_DATE_PICKER_BUTTON_TAG),
                        ) {
                            Icon(AppIcons.DateRange, contentDescription = "选择日期")
                        }
                    }
                },
                colors = AppTopBarDefaults.topAppBarColors(
                    containerColor = AppTheme.colors.surface,
                    titleContentColor = AppTheme.colors.onSurface,
                ),
            )
        },
    ) { scaffoldPadding ->
        AppPullToRefresh(
            isRefreshing = isRefreshing,
            onRefresh = doRefresh,
            modifier = Modifier.fillMaxSize(),
            topPadding = scaffoldPadding.calculateTopPadding(),
        ) {
            when {
                viewModel.isLoading -> {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(scaffoldPadding)
                            .testTag(DAILY_SCREEN_LOADING_TAG),
                        contentPadding = PaddingValues(top = 8.dp, bottom = 8.dp),
                    ) {
                        items(5) {
                            DailyStorySkeleton(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 8.dp),
                            )
                        }
                    }
                }

                viewModel.error != null -> {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(scaffoldPadding)
                            .testTag(DAILY_SCREEN_ERROR_TAG),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            viewModel.error.orEmpty(),
                            color = AppTheme.colors.error,
                        )
                    }
                }

                viewModel.sections.isEmpty() -> {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(scaffoldPadding)
                            .testTag(DAILY_SCREEN_EMPTY_TAG),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            "暂无内容",
                            style = AppTheme.type.bodyLarge,
                            color = AppTheme.colors.onSurface.copy(alpha = 0.6f),
                        )
                    }
                }

                else -> {
                    val obscuredPadding = PaddingValues(
                        top = scaffoldPadding.calculateTopPadding(),
                        bottom = maxOf(
                            scaffoldPadding.calculateBottomPadding(),
                            navigationPadding.calculateBottomPadding(),
                        ),
                    )
                    LazyColumn(
                        state = listState,
                        modifier = Modifier
                            .fillMaxSize()
                            .testTag(DAILY_SCREEN_LIST_TAG),
                        contentPadding = PaddingValues(
                            top = obscuredPadding.calculateTopPadding() + 8.dp,
                            bottom = obscuredPadding.calculateBottomPadding() + 8.dp,
                        ),
                    ) {
                        viewModel.sections.forEach { section ->
                            // 日期分组标题。
                            item(key = "header_${section.date}") {
                                DateHeader(
                                    date = formatDailyDate(section.date),
                                    modifier = Modifier.testTag("daily_screen_section_${section.date}"),
                                )
                            }
                            // 当前日期的日报条目。
                            items(section.stories, key = { "story_${it.id}" }) { story ->
                                DailyStoryCard(
                                    story = story,
                                    loading = openingStoryId == story.id,
                                    modifier = Modifier.testTag("daily_screen_story_${story.id}"),
                                    onClick = {
                                        scope.launch {
                                            openingStoryId = story.id
                                            try {
                                                val destination = withContext(Dispatchers.Default) {
                                                    httpClient.fetchDailyStoryDestination(story)
                                                }
                                                if (destination != null) {
                                                    navigator.onNavigate(destination)
                                                } else {
                                                    missingOriginStoryUrl = story.url
                                                }
                                            } finally {
                                                openingStoryId = null
                                            }
                                        }
                                    },
                                )
                            }
                        }

                        // 底部加载指示器。
                        if (viewModel.isLoadingMore) {
                            item(key = "loading_more") {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(16.dp),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    AppCircularProgressIndicator(
                                        modifier = Modifier.size(24.dp),
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun DateHeader(
    date: String,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 12.dp),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(1.dp)
                    .background(AppTheme.colors.onSurface.copy(alpha = 0.2f)),
            )
            Text(
                text = date,
                style = AppTheme.type.titleMedium.copy(
                    fontWeight = FontWeight.Bold,
                    color = AppTheme.colors.primary,
                ),
                modifier = Modifier.padding(horizontal = 16.dp),
            )
            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(1.dp)
                    .background(AppTheme.colors.onSurface.copy(alpha = 0.2f)),
            )
        }
    }
}

@Composable
private fun DailyStorySkeleton(modifier: Modifier = Modifier) {
    com.github.zly2006.zhihu.ui.components.AppCard(
        modifier = modifier,
        shape = RoundedCornerShape(AppTokens.radius.md),
        colors = AppCardDefaults.cardColors(containerColor = AppTheme.colors.surface),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(12.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            AppSkeleton(
                modifier = Modifier
                    .weight(0.3f)
                    .height(78.dp)
                    .clip(RoundedCornerShape(AppTokens.radius.sm)),
            )
            Column(
                modifier = Modifier.weight(0.7f),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                AppSkeleton(Modifier.fillMaxWidth().height(18.dp))
                AppSkeleton(Modifier.fillMaxWidth(0.82f).height(18.dp))
                AppSkeleton(Modifier.width(96.dp).height(12.dp))
            }
        }
    }
}

@Composable
fun DailyStoryCard(
    story: DailyStory,
    modifier: Modifier = Modifier,
    loading: Boolean = false,
    onClick: () -> Unit,
) {
    com.github.zly2006.zhihu.ui.components.AppCard(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp)
            .clickable(enabled = !loading, onClick = onClick),
        shape = RoundedCornerShape(AppTokens.radius.md),
        colors = AppCardDefaults.cardColors(
            containerColor = AppTheme.colors.surface,
        ),
    ) {
        Box {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(12.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                // 左侧图片区域
                if (story.images.isNotEmpty()) {
                    AsyncImage(
                        model = story.images.first(),
                        contentDescription = story.title,
                        modifier = Modifier
                            .weight(0.3f, fill = true)
                            .clip(RoundedCornerShape(AppTokens.radius.sm)),
                        contentScale = ContentScale.Crop,
                    )
                }

                // 右侧内容区域
                Column(
                    modifier = Modifier.weight(0.7f),
                    verticalArrangement = Arrangement.SpaceBetween,
                ) {
                    // 标题
                    Text(
                        text = story.title,
                        style = AppTheme.type.titleMedium.copy(
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 16.sp,
                        ),
                        maxLines = 4,
                        overflow = TextOverflow.Ellipsis,
                        color = AppTheme.colors.onSurface,
                    )

                    // 底部信息
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            imageVector = AppIcons.AccessTime,
                            contentDescription = null,
                            modifier = Modifier.size(14.dp),
                            tint = AppTheme.colors.onSurface.copy(alpha = 0.6f),
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = story.hint,
                            style = AppTheme.type.bodySmall.copy(
                                fontSize = 12.sp,
                            ),
                            color = AppTheme.colors.onSurface.copy(alpha = 0.6f),
                        )
                    }
                }
            }
            if (loading) {
                Box(
                    modifier = Modifier
                        .matchParentSize()
                        .background(AppTheme.colors.scrim.copy(alpha = 0.08f)),
                    contentAlignment = Alignment.Center,
                ) {
                    AppCircularProgressIndicator(Modifier.size(24.dp))
                }
            }
        }
    }
}

private fun resolveViewingDate(
    firstVisibleItemIndex: Int,
    sections: List<DailySection>,
): String {
    var count = 0
    for (section in sections) {
        if (firstVisibleItemIndex < count + 1 + section.stories.size) {
            return formatDailyDate(section.date)
        }
        count += 1 + section.stories.size
    }
    return ""
}

private const val DAILY_SCREEN_TITLE_TAG = "daily_screen_title"
private const val DAILY_SCREEN_CURRENT_DATE_TAG = "daily_screen_current_date"
private const val DAILY_SCREEN_DATE_PICKER_BUTTON_TAG = "daily_screen_date_picker_button"
private const val DAILY_SCREEN_LOADING_TAG = "daily_screen_loading"
private const val DAILY_SCREEN_ERROR_TAG = "daily_screen_error"
private const val DAILY_SCREEN_EMPTY_TAG = "daily_screen_empty"
private const val DAILY_SCREEN_LIST_TAG = "daily_screen_list"
