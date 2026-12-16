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

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.LocalBringIntoViewSpec
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.compose.currentBackStackEntryAsState
import coil3.compose.AsyncImage
import com.github.zly2006.zhihu.data.VoteUpState
import com.github.zly2006.zhihu.markdown.RenderMarkdown
import com.github.zly2006.zhihu.navigation.Article
import com.github.zly2006.zhihu.navigation.ArticleType
import com.github.zly2006.zhihu.navigation.LocalNavigator
import com.github.zly2006.zhihu.navigation.Topic
import com.github.zly2006.zhihu.navigation.requestLoginPrompt
import com.github.zly2006.zhihu.platform.PlatformBackHandler
import com.github.zly2006.zhihu.platform.rememberSettingsStore
import com.github.zly2006.zhihu.platform.rememberUserMessageSink
import com.github.zly2006.zhihu.theme.AppTheme
import com.github.zly2006.zhihu.theme.AppTokens
import com.github.zly2006.zhihu.ui.adaptive.LocalAppWindowSizeClass
import com.github.zly2006.zhihu.ui.adaptive.contentMaxWidth
import com.github.zly2006.zhihu.ui.article.ARTICLE_DOUBLE_TAP_ACTION_PREFERENCE_KEY
import com.github.zly2006.zhihu.ui.article.ARTICLE_NEAR_TOP_THRESHOLD_DP
import com.github.zly2006.zhihu.ui.article.ARTICLE_TOP_SNAP_THRESHOLD_DP
import com.github.zly2006.zhihu.ui.article.ArticleActionsMenu
import com.github.zly2006.zhihu.ui.article.ArticleAigcAssessment
import com.github.zly2006.zhihu.ui.article.ArticleBottomActionBar
import com.github.zly2006.zhihu.ui.article.ArticleCompactTopBar
import com.github.zly2006.zhihu.ui.article.ArticleDateTexts
import com.github.zly2006.zhihu.ui.article.ArticleDocumentHeader
import com.github.zly2006.zhihu.ui.article.ArticleDoubleTapAction
import com.github.zly2006.zhihu.ui.article.ArticleDoubleTapBurstOverlay
import com.github.zly2006.zhihu.ui.article.ArticleLoadingPlaceholder
import com.github.zly2006.zhihu.ui.article.ArticleScreenOverlays
import com.github.zly2006.zhihu.ui.article.ArticleSkipAnswerButton
import com.github.zly2006.zhihu.ui.article.ArticleVideoAttachmentContent
import com.github.zly2006.zhihu.ui.article.DoubleTapFeedbackBurst
import com.github.zly2006.zhihu.ui.article.articleActionPalette
import com.github.zly2006.zhihu.ui.article.articleBodyDoubleTap
import com.github.zly2006.zhihu.ui.article.computeArticleNearTopProgress
import com.github.zly2006.zhihu.ui.article.rememberArticleAnswerNavigationState
import com.github.zly2006.zhihu.ui.article.rememberArticleBottomBarState
import com.github.zly2006.zhihu.ui.article.rememberArticleTopBarState
import com.github.zly2006.zhihu.ui.article.rememberBottomBarAvoidingBringIntoViewSpec
import com.github.zly2006.zhihu.ui.article.shouldSnapArticleHeaderToTop
import com.github.zly2006.zhihu.ui.components.AnswerVerticalOverscroll
import com.github.zly2006.zhihu.ui.components.AppScaffold
import com.github.zly2006.zhihu.ui.components.VerticalReadingProgressBar
import com.github.zly2006.zhihu.ui.components.rememberContentBlocker
import com.github.zly2006.zhihu.ui.primitives.Text
import com.github.zly2006.zhihu.util.formatCompactCount
import com.github.zly2006.zhihu.util.parseEmphasizedHtmlTextWithTheme
import com.github.zly2006.zhihu.util.smoothGradient
import com.github.zly2006.zhihu.viewmodel.ArticleViewModel
import com.github.zly2006.zhihu.viewmodel.addReadHistory
import com.github.zly2006.zhihu.viewmodel.rememberPaginationEnvironment
import com.github.zly2006.zhihu.viewmodel.sharedArticleAnswerSwitchState
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch
import kotlin.time.Clock

private const val SCROLL_THRESHOLD = 10 // 滑动阈值，单位为dp
private val ScrollThresholdDp = SCROLL_THRESHOLD.dp

/**
 * 文章/回答详情页。
 *
 * 页面负责加载知乎回答或专栏文章，展示标题、作者、正文、附件视频、评论入口、分享/复制/朗读/浏览器打开等底部操作，
 * 正文统一使用 Compose Markdown 渲染。回答页还承载跳转下一个回答按钮与对应转场状态，因此改动时要同时关注
 * `buttonSkipAnswer`、`autoHideArticleBottomBar` 和 `titleAutoHide`。
 */
@OptIn(
    ExperimentalFoundationApi::class,
    ExperimentalLayoutApi::class,
)
@Composable
fun ArticleScreen(
    article: Article,
    viewModel: ArticleViewModel,
) {
    val navigator = LocalNavigator.current
    val readingPlayerOverlayPadding = LocalReadingPlayerOverlayPadding.current
    val environment = rememberPaginationEnvironment(allowGuestAccess = false)
    val articleNavController = LocalArticleNavController.current
    val backStackEntry by articleNavController?.currentBackStackEntryAsState()
        ?: remember { mutableStateOf(null) }

    val scrollState = rememberScrollState()
    val coroutineScope = rememberCoroutineScope()
    val settings = rememberSettingsStore()
    val actionPalette = articleActionPalette()
    val isTitleAutoHide by rememberObservedSetting(settings, "titleAutoHide") { getBoolean("titleAutoHide", false) }
    val autoHideArticleBottomBar by rememberObservedSetting(settings, "autoHideArticleBottomBar") {
        getBoolean("autoHideArticleBottomBar", false)
    }
    val pinAnswerDate by rememberObservedSetting(settings, "pinAnswerDate") { getBoolean("pinAnswerDate", false) }
    val buttonSkipAnswer by rememberObservedSetting(settings, "buttonSkipAnswer") { getBoolean("buttonSkipAnswer", true) }
    val autoHideSkipAnswerButton by rememberObservedSetting(settings, "autoHideSkipAnswerButton") {
        getBoolean("autoHideSkipAnswerButton", true)
    }
    val userMessages = rememberUserMessageSink()
    // 门控触觉实例在组合期捕获，必选传进 ViewModel 回调（结果触觉，haptics-research #8）。
    val haptic = LocalHapticFeedback.current
    val contentBlocker = rememberContentBlocker()
    val account = rememberAccountSettingsAccountState().value
    var showBlockAuthorDialog by remember(article.type, article.id) { mutableStateOf(false) }
    val density = LocalDensity.current
    val readingPlayerOverlayPaddingPx = with(density) { readingPlayerOverlayPadding.roundToPx() }
    val effectiveScrollMaxValue by remember(readingPlayerOverlayPaddingPx) {
        derivedStateOf {
            if (scrollState.maxValue == Int.MAX_VALUE) {
                Int.MAX_VALUE
            } else {
                (scrollState.maxValue - readingPlayerOverlayPaddingPx).coerceAtLeast(0)
            }
        }
    }
    val latestEffectiveScrollMaxValue by rememberUpdatedState(effectiveScrollMaxValue)
    var showComments by rememberSaveable(article.type, article.id) { mutableStateOf(false) }
    val commentPaneController = LocalCommentPaneController.current
    val commentsUseSupportingPane = commentPaneController?.isAvailable == true

    fun openComments() {
        if (commentsUseSupportingPane) {
            commentPaneController.openComments()
        } else {
            showComments = true
        }
    }

    // 窗口变宽、第三栏接管评论后，关掉遗留的底部弹层，避免两处同时展示。
    LaunchedEffect(commentsUseSupportingPane) {
        if (commentsUseSupportingPane) showComments = false
    }
    var showCollectionDialog by remember { mutableStateOf(false) }
    var showActionsMenu by remember { mutableStateOf(false) }
    var showSummaryDialog by remember { mutableStateOf(false) }
    var showAigcFlagSheet by remember { mutableStateOf(false) }
    var showExportDialog by remember { mutableStateOf(false) }
    var showVoters by rememberSaveable(article.type, article.id) { mutableStateOf(false) }
    val nearTopThresholdPx = with(density) { ARTICLE_NEAR_TOP_THRESHOLD_DP.dp.toPx() }
    val snapTopThresholdPx = with(density) { ARTICLE_TOP_SNAP_THRESHOLD_DP.dp.toPx() }
    val nearTopState by remember(scrollState, nearTopThresholdPx) {
        derivedStateOf {
            computeArticleNearTopProgress(
                scrollY = scrollState.value,
                thresholdPx = nearTopThresholdPx,
            )
        }
    }
    val doubleTapActionPref by rememberObservedSetting(settings, ARTICLE_DOUBLE_TAP_ACTION_PREFERENCE_KEY) {
        getString(ARTICLE_DOUBLE_TAP_ACTION_PREFERENCE_KEY, ArticleDoubleTapAction.VoteUpOnly.preferenceValue)
    }
    val doubleTapAction = remember(doubleTapActionPref) {
        ArticleDoubleTapAction.fromPreference(doubleTapActionPref)
    }
    var doubleTapBurst by remember { mutableStateOf<DoubleTapFeedbackBurst?>(null) }

    val topBarState = rememberArticleTopBarState(
        scrollState = scrollState,
        autoHide = isTitleAutoHide,
    )
    val bottomBarState = rememberArticleBottomBarState(
        scrollState = scrollState,
        autoHide = autoHideArticleBottomBar,
        scrollDeltaThreshold = with(density) { ScrollThresholdDp.toPx() },
        showSlot = backStackEntry?.hasRoute(Article::class) == true || articleNavController == null,
        navigationBarHeightPx = density.run {
            WindowInsets.navigationBars
                .asPaddingValues()
                .calculateBottomPadding()
                .toPx()
                .coerceAtLeast(0f)
        },
    )
    val sharedData = sharedArticleAnswerSwitchState.takeIf { article.type == ArticleType.Answer }
    var isImmersiveMode by remember(sharedData) {
        mutableStateOf(sharedData?.isImmersiveMode ?: false)
    }

    fun handleBodyDoubleTap(tapOffset: androidx.compose.ui.geometry.Offset) {
        when (doubleTapAction) {
            ArticleDoubleTapAction.None -> Unit
            ArticleDoubleTapAction.VoteUpOnly -> {
                if (!account.login) {
                    requestLoginPrompt("赞同")
                    return
                }
                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                doubleTapBurst = DoubleTapFeedbackBurst(
                    id = Clock.System.now().toEpochMilliseconds(),
                    position = tapOffset,
                )
                if (viewModel.voteUpState != VoteUpState.Up) {
                    viewModel.voteUp.toggle(environment, VoteUpState.Up)
                }
            }
            ArticleDoubleTapAction.ToggleVoteUp -> {
                if (!account.login) {
                    requestLoginPrompt("赞同")
                    return
                }
                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                val targetState = if (viewModel.voteUpState == VoteUpState.Up) VoteUpState.Neutral else VoteUpState.Up
                if (targetState == VoteUpState.Up) {
                    doubleTapBurst = DoubleTapFeedbackBurst(
                        id = Clock.System.now().toEpochMilliseconds(),
                        position = tapOffset,
                    )
                }
                viewModel.voteUp.toggle(environment, targetState)
            }
            ArticleDoubleTapAction.ToggleBookmark -> {
                if (!account.login) {
                    requestLoginPrompt("收藏")
                    return
                }
                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                showCollectionDialog = true
            }
            ArticleDoubleTapAction.OpenComments -> {
                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                openComments()
            }
            ArticleDoubleTapAction.ToggleImmersive -> {
                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                isImmersiveMode = !isImmersiveMode
            }
            ArticleDoubleTapAction.ScrollToTop -> {
                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                coroutineScope.launch { scrollState.animateScrollTo(0) }
            }
        }
    }
    val answerNavigationState = rememberArticleAnswerNavigationState(
        switchState = sharedData,
        viewModel = viewModel,
        navigator = navigator,
        navController = articleNavController,
        readingQueueSourceId = article.readingQueueSourceId,
    )
    var showSegmentComments by remember { mutableStateOf(false) }
    LaunchedEffect(sharedData, isImmersiveMode) {
        if (sharedData != null) sharedData.isImmersiveMode = isImmersiveMode
    }
    ArticleImmersiveModeEffect(isImmersiveMode)

    LaunchedEffect(Unit) {
        environment.addReadHistory(
            contentToken = article.id.toString(),
            contentTypeName = article.type.name.lowercase(),
        )
    }

    LaunchedEffect(scrollState) {
        snapshotFlow { scrollState.value }.collectLatest { currentScroll ->
            viewModel.updateAigcReadProgress(currentScroll, effectiveScrollMaxValue)
            viewModel.syncAigcReadEventIfEligible(environment)
        }
    }

    val articleBringIntoViewSpec = rememberBottomBarAvoidingBringIntoViewSpec(
        bottomBarState.obscuredHeightPx + readingPlayerOverlayPaddingPx,
    )
    LaunchedEffect(article.id) {
        answerNavigationState.prepareArticle()
        viewModel.loadArticle(environment)
        viewModel.loadCollections(environment)
        viewModel.loadAigcFlagStatus(environment)
    }

    LaunchedEffect(article.type, article.id, viewModel.content) {
        if (viewModel.content.isNotBlank()) {
            viewModel.updateAigcReadProgress(scrollState.value, latestEffectiveScrollMaxValue)
            delay(15_000)
            viewModel.updateAigcReadProgress(scrollState.value, latestEffectiveScrollMaxValue)
            viewModel.syncAigcReadEventIfEligible(environment)
        }
    }
    LaunchedEffect(scrollState, viewModel.content) {
        snapshotFlow { effectiveScrollMaxValue }.collectLatest { maxValue ->
            if (viewModel.content.isNotBlank()) {
                viewModel.updateAigcReadProgress(scrollState.value, maxValue)
            }
        }
    }

    @Composable
    fun MainContent() {
        val snapSpec = AppTokens.spatialSpec<Float>()
        val nearTopSnapConnection = remember(scrollState, snapTopThresholdPx, coroutineScope, snapSpec) {
            object : NestedScrollConnection {
                override suspend fun onPostFling(consumed: Velocity, available: Velocity): Velocity {
                    if (shouldSnapArticleHeaderToTop(scrollState.value, snapTopThresholdPx, available.y)) {
                        coroutineScope.launch {
                            scrollState.animateScrollTo(0, snapSpec)
                        }
                    }
                    return Velocity.Zero
                }
            }
        }
        val compactTitle = viewModel.title.ifBlank { article.title.takeUnless { it == "loading..." }.orEmpty() }
        AppScaffold(
            modifier = Modifier
                .fillMaxSize()
                .nestedScroll(nearTopSnapConnection),
            containerColor = actionPalette.background,
            topBar = if (isImmersiveMode) {
                {}
            } else {
                {
                    ArticleCompactTopBar(
                        title = compactTitle,
                        authorAvatarSrc = viewModel.authorAvatarSrc,
                        compactTitleAlpha = nearTopState.compactTitleAlpha,
                        onBackClick = {
                            if (articleNavController != null) {
                                articleNavController.popBackStack()
                            } else {
                                navigator.onNavigateBack()
                            }
                        },
                        onMoreClick = { showActionsMenu = true },
                    )
                }
            },
            bottomBar = if (isImmersiveMode) {
                {}
            } else {
                @Composable {
                    Column {
                        if (bottomBarState.showSlot) {
                            Box(
                                modifier = Modifier
                                    // 底色必须在 graphicsLayer 内侧：放在外侧时底栏自动隐藏只会把
                                    // 胶囊滑走、实心底留在原地，正文下方留一条空条。
                                    .graphicsLayer {
                                        translationY = bottomBarState.offset.value
                                        alpha = if (bottomBarState.heightPx > 0f) {
                                            1f - (bottomBarState.offset.value / bottomBarState.heightPx)
                                        } else {
                                            1f
                                        }
                                    }
                                    // 底栏不再画通栏色块，仅让页面底色延续到内容下方，视觉上只剩四个独立胶囊。
                                    .background(actionPalette.background)
                                    .onSizeChanged { bottomBarState.heightPx = it.height.toFloat() },
                            ) {
                                ArticleBottomActionBar(
                                    voteUpState = viewModel.voteUpState,
                                    voteUpCount = viewModel.voteUpCount,
                                    commentCount = viewModel.commentCount,
                                    isFavorited = viewModel.isFavorited,
                                    onVoteUpClick = {
                                        if (viewModel.voteUpState == VoteUpState.Up) {
                                            viewModel.voteUp.toggle(environment, VoteUpState.Neutral)
                                        } else if (account.login) {
                                            viewModel.voteUp.toggle(environment, VoteUpState.Up)
                                        } else {
                                            requestLoginPrompt("赞同")
                                        }
                                    },
                                    onVoteDownClick = {
                                        if (viewModel.voteUpState == VoteUpState.Down) {
                                            viewModel.voteUp.toggle(environment, VoteUpState.Neutral)
                                        } else if (account.login) {
                                            viewModel.voteUp.toggle(environment, VoteUpState.Down)
                                        } else {
                                            requestLoginPrompt("反对")
                                        }
                                    },
                                    onBookmarkClick = {
                                        if (account.login) {
                                            showCollectionDialog = true
                                        } else {
                                            requestLoginPrompt("收藏")
                                        }
                                    },
                                    onCommentClick = { openComments() },
                                    onMoreClick = { showActionsMenu = true },
                                    palette = actionPalette,
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(readingPlayerOverlayPadding))
                    }
                }
            },
        ) { innerPadding ->
            CompositionLocalProvider(LocalBringIntoViewSpec provides articleBringIntoViewSpec) {
                Box {
                    Column(
                        modifier = Modifier
                            .padding(horizontal = 16.dp)
                            // 大屏正文限宽 720dp 居中（M7 P0-3）；手机宽度不足时原样铺满。
                            .contentMaxWidth(LocalAppWindowSizeClass.current.articleMaxWidth)
                            .verticalScroll(scrollState)
                            .padding(innerPadding)
                            .padding(top = 8.dp),
                    ) {
                        if (!isImmersiveMode) {
                            ArticleDocumentHeader(
                                article = article,
                                viewModel = viewModel,
                                headerRevealProgress = nearTopState.headerRevealProgress,
                                isScrolledPastZero = scrollState.value > 0,
                                onBlockAuthorClick = { showBlockAuthorDialog = true },
                                showPublishedDate = pinAnswerDate,
                                onVotersClick = if (article.type == ArticleType.Answer) {
                                    {
                                        showVoters = true
                                        if (viewModel.voters.isEmpty()) {
                                            viewModel.loadMoreVoters(environment, reset = true)
                                        }
                                    }
                                } else {
                                    null
                                },
                            )
                            Spacer(Modifier.height(14.dp))
                        }
                        if (isImmersiveMode && viewModel.authorName.isNotBlank()) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable(enabled = viewModel.authorId.isNotBlank() || viewModel.authorUrlToken.isNotBlank()) {
                                        navigator.onNavigate(
                                            com.github.zly2006.zhihu.navigation.Person(
                                                id = viewModel.authorId,
                                                urlToken = viewModel.authorUrlToken,
                                                name = viewModel.authorName,
                                            ),
                                        )
                                    }.padding(vertical = 8.dp),
                            ) {
                                if (viewModel.authorAvatarSrc.isNotBlank()) {
                                    AsyncImage(
                                        model = viewModel.authorAvatarSrc,
                                        contentDescription = "作者头像",
                                        modifier = Modifier
                                            .size(24.dp)
                                            .clip(CircleShape),
                                    )
                                } else {
                                    Box(
                                        modifier = Modifier
                                            .size(24.dp)
                                            .clip(CircleShape)
                                            .background(AppTheme.colors.surfaceVariant),
                                    )
                                }
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = viewModel.authorName,
                                    style = AppTheme.type.labelLarge,
                                    color = AppTheme.colors.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            Spacer(modifier = Modifier.height(8.dp))
                        }

                        // 沉浸模式不渲染大头部，日期不会出现在固定槽里；此时「置顶回答日期」仍要生效，
                        // 否则这个设置项在沉浸阅读下会静默失效。
                        if (pinAnswerDate && isImmersiveMode) {
                            ArticleDateTexts(viewModel, showPublishedDate = true)
                            Spacer(Modifier.height(8.dp))
                        }

                        if (viewModel.content.isEmpty() && viewModel.attachment == null) {
                            if (viewModel.previewContent.isNotBlank()) {
                                RenderMarkdown(
                                    html = viewModel.previewContent,
                                    modifier = Modifier.testTag("article_preview").articleMarkdownSelectionWorkaround(),
                                    scrollState = scrollState,
                                    selectable = true,
                                    enableScroll = false,
                                    onSegmentCommentsVisibleChange = { showSegmentComments = it },
                                )
                                Spacer(Modifier.height(16.dp))
                            } else if (viewModel.previewExcerpt.isNotBlank()) {
                                Text(
                                    text = parseEmphasizedHtmlTextWithTheme(viewModel.previewExcerpt),
                                    style = AppTheme.type.bodyLarge,
                                    modifier = Modifier.fillMaxWidth().testTag("article_preview"),
                                )
                                Spacer(Modifier.height(16.dp))
                            }
                            if (viewModel.isLoading) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("article_body_skeleton")
                                        .semantics {
                                            contentDescription = "正在加载全文"
                                            progressBarRangeInfo = ProgressBarRangeInfo.Indeterminate
                                        },
                                    verticalArrangement = Arrangement.spacedBy(24.dp),
                                ) {
                                    repeat(2) {
                                        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                            repeat(3) {
                                                ArticleLoadingPlaceholder(Modifier.fillMaxWidth().height(16.dp))
                                            }
                                            ArticleLoadingPlaceholder(Modifier.fillMaxWidth(0.6f).height(16.dp))
                                        }
                                    }
                                }
                            }
                        }

                        if (viewModel.content.isNotEmpty() || viewModel.attachment != null) {
                            val endorsements = viewModel.endorsements
                            RenderMarkdown(
                                html = viewModel.content,
                                modifier = Modifier
                                    .testTag("article_content")
                                    .articleMarkdownSelectionWorkaround(),
                                scrollState = scrollState,
                                selectable = true,
                                enableScroll = false,
                                onSegmentCommentsVisibleChange = { showSegmentComments = it },
                                header = {},
                                footer = {
                                    ArticleVideoAttachmentContent(viewModel.attachment)
                                    Column(
                                        modifier = Modifier.fillMaxWidth().padding(top = 12.dp),
                                        verticalArrangement = Arrangement.spacedBy(8.dp),
                                    ) {
                                        // 平台侧人工/投票得出的 AIGC 标记，与下面的端侧推测是两回事，分开呈现。
                                        if (viewModel.aigcSupportVoterCount > 0) {
                                            Text(
                                                text = "有 ${formatCompactCount(viewModel.aigcSupportVoterCount)} 人认为此" +
                                                    (if (article.type == ArticleType.Answer) "回答" else "文章") +
                                                    "包含AIGC内容",
                                                style = AppTheme.type.bodySmall.copy(fontSize = 13.sp),
                                                color = AppTheme.colors.error,
                                            )
                                        }
                                        ArticleAigcAssessment(viewModel, settings)
                                        if (article.type == ArticleType.Article && viewModel.topics.isNotEmpty()) {
                                            FlowRow(
                                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                                verticalArrangement = Arrangement.spacedBy(8.dp),
                                            ) {
                                                viewModel.topics.forEach { topic ->
                                                    com.github.zly2006.zhihu.ui.components.AppFilterChip(
                                                        selected = false,
                                                        onClick = { navigator.onNavigate(Topic(topic.id, topic.name)) },
                                                        label = { Text("# ${topic.name}") },
                                                    )
                                                }
                                            }
                                        }
                                        if (endorsements.isNotEmpty()) {
                                            FlowRow(
                                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                                verticalArrangement = Arrangement.spacedBy(8.dp),
                                            ) {
                                                endorsements.forEach { endorsement ->
                                                    AnswerEndorsementChip(endorsement)
                                                }
                                            }
                                        }
                                    }
                                    Column(
                                        modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
                                        horizontalAlignment = Alignment.End,
                                    ) {
                                        // 「发布于」只在大头部未固定时才落到文末，避免同一份日期出现两次。
                                        ArticleDateTexts(viewModel, showPublishedDate = !pinAnswerDate)
                                        if (viewModel.ipInfo != null) {
                                            Text(
                                                "IP属地：${viewModel.ipInfo}",
                                                color = AppTheme.colors.onSurfaceVariant,
                                                fontSize = 11.sp,
                                            )
                                        }
                                    }
                                    Spacer(modifier = Modifier.height((16 + 36).dp))
                                },
                            )
                        }
                    }
                    Spacer(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(innerPadding),
                    )
                    // 状态栏渐变遮罩：无条件绘制，压住正文滚到顶时与状态栏图标的硬叠加。
                    val statusBarHeight = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
                    val surfaceColor = actionPalette.background
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(statusBarHeight + 16.dp)
                            .background(
                                Brush.verticalGradient(smoothGradient(surfaceColor, 0.8f)),
                            ),
                    ) {}
                }
            }
        }
    }

    val nav = answerNavigationState.answerNavigator
    val progressBarTopPadding = WindowInsets.statusBars.asPaddingValues().calculateTopPadding() + 64.dp
    val progressBarBottomPadding = WindowInsets.systemBars.asPaddingValues().calculateBottomPadding() + 96.dp

    Box(
        modifier = Modifier
            .fillMaxSize()
            .testTag("article_screen_root")
            .articleBodyDoubleTap(
                enabled = doubleTapAction != ArticleDoubleTapAction.None,
                onDoubleTap = ::handleBodyDoubleTap,
            ),
    ) {
        // 对回答页稳定挂载：nextAnswer 会随 loadNext 清空，若把子树上挂条件绑在它身上，
        // 旧页退场转场中会出现子树卸载/重排（闪一下顶部）。
        if (article.type == ArticleType.Answer && nav != null) {
            AnswerVerticalOverscroll(
                previousAnswer = nav.previousAnswer,
                nextAnswer = nav.nextAnswer,
                onNavigatePrevious = answerNavigationState::navigateToPrevious,
                onNavigateNext = answerNavigationState::navigateToNext,
                isAtTop = { scrollState.value == 0 },
                isAtBottom = { scrollState.value >= effectiveScrollMaxValue },
                scrollState = scrollState,
                // 文章底栏（赞同/评论/更多）压在系统手势区之上，预览卡再抬高，
                // 否则只会露出「下一个回答」标签，卡片主体被底栏盖住。
                previewBottomPadding = 96.dp,
            ) {
                MainContent()
            }
        } else {
            MainContent()
        }

        VerticalReadingProgressBar(
            scrollState = scrollState,
            modifier = Modifier
                .align(Alignment.CenterEnd)
                .padding(
                    top = progressBarTopPadding,
                    bottom = progressBarBottomPadding,
                    end = 2.dp,
                ),
        )

        ArticleDoubleTapBurstOverlay(
            burst = doubleTapBurst,
            onFinished = { finishedId ->
                if (doubleTapBurst?.id == finishedId) {
                    doubleTapBurst = null
                }
            },
        )

        // 跳转按钮需要压在问题区和回答区之上。
        ArticleSkipAnswerButton(
            articleType = article.type,
            buttonSkipAnswer = buttonSkipAnswer,
            isImmersiveMode = isImmersiveMode,
            autoHideSkipAnswerButton = autoHideSkipAnswerButton,
            bottomBarState = bottomBarState,
            readingPlayerOverlayPadding = readingPlayerOverlayPadding,
            scrollState = scrollState,
            answerNavigationState = answerNavigationState,
            onToggleImmersiveMode = { isImmersiveMode = !isImmersiveMode },
        )
    }

    // 全屏菜单
    ArticleActionsMenu(
        article = article,
        viewModel = viewModel,
        answerQueueFallbackProvider = sharedData?.navigator?.let { answerNavigator ->
            { limit -> answerNavigator.remainingAnswersSnapshot(article.id, limit) }
        },
        showMenu = showActionsMenu,
        onDismissRequest = { showActionsMenu = false },
        onSummaryRequest = {
            showSummaryDialog = true
            viewModel.requestAiSummary(environment, force = false)
        },
        onAigcFlagRequest = {
            showAigcFlagSheet = true
            viewModel.loadAigcFlagStatus(environment)
        },
        onExportRequest = { showExportDialog = true },
        onSetImmersiveDoubleTap = {
            showActionsMenu = false
            // 沉浸式模式下，按返回键优先退出沉浸式，不会直接退出回答
            isImmersiveMode = !isImmersiveMode
            userMessages.showMessage("已进入沉浸式，按返回键即可退出")
        },
        onBlockContent = contentBlocker::block,
        onNotInterested = { target -> contentBlocker.notInterested(target) },
        onMoreLikeThis = { target -> contentBlocker.moreLikeThis(target) },
    )

    ArticleScreenOverlays(
        article = article,
        viewModel = viewModel,
        environment = environment,
        haptic = haptic,
        navigator = navigator,
        contentBlocker = contentBlocker,
        commentsUseSupportingPane = commentsUseSupportingPane,
        showSummaryDialog = showSummaryDialog,
        onDismissSummary = { showSummaryDialog = false },
        showAigcFlagSheet = showAigcFlagSheet,
        onDismissAigcFlag = { showAigcFlagSheet = false },
        showBlockAuthorDialog = showBlockAuthorDialog,
        onDismissBlockAuthor = { showBlockAuthorDialog = false },
        showCollectionDialog = showCollectionDialog,
        onDismissCollection = { showCollectionDialog = false },
        showComments = showComments,
        onDismissComments = { showComments = false },
        showVoters = showVoters,
        onDismissVoters = { showVoters = false },
        showExportDialog = showExportDialog,
        onDismissExport = { showExportDialog = false },
    )

    // 沉浸式模式下，返回键优先退出沉浸式
    PlatformBackHandler(enabled = isImmersiveMode) {
        isImmersiveMode = false
    }

    PlatformBackHandler(showActionsMenu) {
        showActionsMenu = false
    }
}
