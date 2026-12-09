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

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.SharedTransitionLayout
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PagerState
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.rememberLifecycleOwner
import androidx.navigation.NavBackStackEntry
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraphBuilder
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.toRoute
import com.github.zly2006.zhihu.account.LoginScreen
import com.github.zly2006.zhihu.filter.ContentOpenFrom
import com.github.zly2006.zhihu.navigation.Account
import com.github.zly2006.zhihu.navigation.Article
import com.github.zly2006.zhihu.navigation.ArticleType
import com.github.zly2006.zhihu.navigation.ArticleTypeNavType
import com.github.zly2006.zhihu.navigation.CollectionContent
import com.github.zly2006.zhihu.navigation.Collections
import com.github.zly2006.zhihu.navigation.Daily
import com.github.zly2006.zhihu.navigation.EmptyDetail
import com.github.zly2006.zhihu.navigation.Follow
import com.github.zly2006.zhihu.navigation.Home
import com.github.zly2006.zhihu.navigation.HotList
import com.github.zly2006.zhihu.navigation.LocalNavigator
import com.github.zly2006.zhihu.navigation.Login
import com.github.zly2006.zhihu.navigation.LoginPromptRequest
import com.github.zly2006.zhihu.navigation.MainTabs
import com.github.zly2006.zhihu.navigation.MyCollections
import com.github.zly2006.zhihu.navigation.NavDestination
import com.github.zly2006.zhihu.navigation.Navigator
import com.github.zly2006.zhihu.navigation.Notification
import com.github.zly2006.zhihu.navigation.OnlineHistory
import com.github.zly2006.zhihu.navigation.Person
import com.github.zly2006.zhihu.navigation.Pin
import com.github.zly2006.zhihu.navigation.Question
import com.github.zly2006.zhihu.navigation.Search
import com.github.zly2006.zhihu.navigation.SentenceSimilarityTest
import com.github.zly2006.zhihu.navigation.TopLevelDestination
import com.github.zly2006.zhihu.navigation.Topic
import com.github.zly2006.zhihu.navigation.Video
import com.github.zly2006.zhihu.navigation.WriteAnswer
import com.github.zly2006.zhihu.navigation.WritePin
import com.github.zly2006.zhihu.navigation.loginNavigationRequestFlow
import com.github.zly2006.zhihu.navigation.loginPromptRequestFlow
import com.github.zly2006.zhihu.navigation.requestLoginNavigation
import com.github.zly2006.zhihu.platform.PlatformBackHandler
import com.github.zly2006.zhihu.platform.platformName
import com.github.zly2006.zhihu.platform.rememberSettingsStore
import com.github.zly2006.zhihu.reading.rememberReadingPlayerController
import com.github.zly2006.zhihu.reading.saveReadingPlaybackSpeed
import com.github.zly2006.zhihu.theme.AppTokens
import com.github.zly2006.zhihu.ui.adaptive.LocalAppWindowSizeClass
import com.github.zly2006.zhihu.ui.adaptive.NAVIGATION_RAIL_WIDTH
import com.github.zly2006.zhihu.ui.adaptive.SUPPORTING_PANE_WIDTH
import com.github.zly2006.zhihu.ui.adaptive.appWindowSizeClassOf
import com.github.zly2006.zhihu.ui.adaptive.currentOccludingHingeWidth
import com.github.zly2006.zhihu.ui.components.AppMainNavigationBar
import com.github.zly2006.zhihu.ui.components.AppNavigationBarHeight
import com.github.zly2006.zhihu.ui.components.AppNavigationItem
import com.github.zly2006.zhihu.ui.components.AppNavigationRail
import com.github.zly2006.zhihu.ui.components.AppScaffold
import com.github.zly2006.zhihu.ui.components.CommentPresentation
import com.github.zly2006.zhihu.ui.components.CommentScreenComponent
import com.github.zly2006.zhihu.ui.components.CompactReadingPlayerButton
import com.github.zly2006.zhihu.ui.components.LocalUndoMessageHost
import com.github.zly2006.zhihu.ui.components.LoginPromptSheet
import com.github.zly2006.zhihu.ui.components.NoOpPagerNestedScrollConnection
import com.github.zly2006.zhihu.ui.components.ReadingPlayerBar
import com.github.zly2006.zhihu.ui.components.ReadingQueueSheet
import com.github.zly2006.zhihu.ui.components.RiskControlPromptHost
import com.github.zly2006.zhihu.ui.components.UndoMessageHost
import com.github.zly2006.zhihu.ui.components.UndoMessageHostState
import com.github.zly2006.zhihu.ui.icons.AppIcons
import com.github.zly2006.zhihu.ui.icons.Bookmarks
import com.github.zly2006.zhihu.ui.icons.BookmarksFill
import com.github.zly2006.zhihu.ui.icons.Group
import com.github.zly2006.zhihu.ui.icons.GroupFill
import com.github.zly2006.zhihu.ui.icons.History
import com.github.zly2006.zhihu.ui.icons.HistoryFill
import com.github.zly2006.zhihu.ui.icons.Home
import com.github.zly2006.zhihu.ui.icons.HomeFill
import com.github.zly2006.zhihu.ui.icons.ManageAccounts
import com.github.zly2006.zhihu.ui.icons.ManageAccountsFill
import com.github.zly2006.zhihu.ui.icons.Newspaper
import com.github.zly2006.zhihu.ui.icons.NewspaperFill
import com.github.zly2006.zhihu.ui.icons.Whatshot
import com.github.zly2006.zhihu.ui.icons.WhatshotFill
import com.github.zly2006.zhihu.ui.subscreens.AigcSettingsScreen
import com.github.zly2006.zhihu.ui.subscreens.AppearanceSettingsScreen
import com.github.zly2006.zhihu.ui.subscreens.BlockedFeedHistoryScreen
import com.github.zly2006.zhihu.ui.subscreens.ColorSchemeScreen
import com.github.zly2006.zhihu.ui.subscreens.ContentFilterSettingsScreen
import com.github.zly2006.zhihu.ui.subscreens.DeveloperSettingsScreen
import com.github.zly2006.zhihu.ui.subscreens.IdentityManagementScreen
import com.github.zly2006.zhihu.ui.subscreens.OpenSourceLicensesScreen
import com.github.zly2006.zhihu.ui.subscreens.PrivacyPolicyScreen
import com.github.zly2006.zhihu.ui.subscreens.ReadingSettingsScreen
import com.github.zly2006.zhihu.ui.subscreens.RecommendationPreferencesScreen
import com.github.zly2006.zhihu.ui.subscreens.SettingsSearchScreen
import com.github.zly2006.zhihu.ui.subscreens.SystemAndUpdateSettingsScreen
import kotlinx.coroutines.delay
import kotlin.reflect.KClass
import kotlin.reflect.typeOf

private sealed class MainTabPage(
    val bottomDestination: TopLevelDestination,
    val key: String,
) {
    data object HomePage : MainTabPage(Home, "home")

    data object FollowPage : MainTabPage(Follow, "follow")

    data object HotListPage : MainTabPage(HotList, "hotlist")

    data object DailyPage : MainTabPage(Daily, "daily")

    data object OnlineHistoryPage : MainTabPage(OnlineHistory, "online_history")

    data object MyCollectionsPage : MainTabPage(MyCollections, "my_collections")

    data object AccountPage : MainTabPage(Account, "account")
}

/**
 * 主导航 tab 列表：底栏 [AppMainNavigationBar] 与侧边 [AppNavigationRail] 共用。
 *
 * 选中项以分页器目标页为准，保证底栏和 rail 在同一帧显示同一个选中态；
 * 选中用实心图标、未选中用描边图标，`nav_tab_<destination>` tag 保持不变。
 * 双击已选中的信息流 tab（首页/关注/热榜/日报）触发 [onDoubleTapRefresh]，不受回顶开关限制。
 */
@Composable
private fun mainNavigationItems(
    mainPagerState: PagerState,
    mainTabPages: List<MainTabPage>,
    bottomBarItems: List<Triple<TopLevelDestination, String, ImageVector>>,
    tapToScrollToTopEnabled: Boolean,
    doubleTapDetector: TopLevelDoubleTapDetector,
    onSelect: (TopLevelDestination) -> Unit,
    onReselectCurrent: () -> Unit,
    onDoubleTapRefresh: () -> Unit,
): List<AppNavigationItem> {
    val currentBottomDestination = mainTabPages
        .getOrNull(mainPagerState.targetPage)
        ?.bottomDestination
    val haptic = LocalHapticFeedback.current
    return bottomBarItems.map { (destination, label, icon) ->
        val selected = currentBottomDestination?.let { it::class == destination::class } == true
        AppNavigationItem(
            label = label,
            icon = icon,
            unselectedIcon = when (destination) {
                Home -> AppIcons.Home
                Follow -> AppIcons.Group
                HotList -> AppIcons.Whatshot
                Daily -> AppIcons.Newspaper
                OnlineHistory -> AppIcons.History
                MyCollections -> AppIcons.Bookmarks
                Account -> AppIcons.ManageAccounts
                else -> icon
            },
            selected = selected,
            tag = "nav_tab_${destination.name.lowercase()}",
            onClick = {
                val doubleTap = doubleTapDetector.onTap(destination.name)
                val isFeedTab = when (destination) {
                    Home, Follow, HotList, Daily -> true
                    else -> false
                }
                if (!selected) {
                    onSelect(destination)
                } else if (doubleTap && isFeedTab) {
                    // 双击刷新是明确的用户意图，发「确认」级触觉（haptics-research #2）。
                    haptic.performHapticFeedback(HapticFeedbackType.Confirm)
                    onDoubleTapRefresh()
                } else if (tapToScrollToTopEnabled) {
                    onReselectCurrent()
                }
            },
        )
    }
}

internal val LocalReadingPlayerOverlayPadding = staticCompositionLocalOf { 0.dp }
internal val LocalArticleNavController = staticCompositionLocalOf<NavHostController?> { null }

/**
 * Zhihu++ 的共享应用主壳。
 *
 * 这个 composable 是顶层体验的唯一所有者：渲染可配置底部导航栏，承载横向主 tab pager，向子页面提供 [LocalNavigator]，
 * 并注册跨平台共享的 typed [NavDestination] route。设计上把顶层 tab 收在 [MainTabs] 内部，而不是把每个 tab
 * 都作为独立 NavHost 页面 push，这样 tab 重选、回到顶部、顶/底栏自动隐藏和持久化 tab 选择都能使用同一套状态模型。
 *
 * 用户可见的主壳设置通过 [preferenceState] 流入。设置页退出时只 reload 这份状态，不重建 NavHost，从而在应用底栏和主题相关变更时
 * 保留已加载页面、返回栈和滚动位置。
 *
 * [navController] 是主内容 NavHost 的控制器；[navigate] 负责把目标交给平台主导航入口。
 * [navigateContent] 可将目标交给指定的内容控制器，用于横屏列表/详情布局的右侧 NavHost；未提供平台实现时会回退到 [navigate]。
 *
 * @param navController 主内容 NavHost；顶层 tab 和默认内容页使用它维护返回栈。
 * @param navigate 平台主导航入口，负责处理顶层 tab 与外部导航。
 * @param navigateContent 指定内容 NavHost 的导航入口；大屏列表/详情布局通过它打开右侧内容。
 */
@OptIn(ExperimentalFoundationApi::class)
@Suppress("RestrictedApi")
@Composable
fun ZhihuMain(
    modifier: Modifier = Modifier,
    navController: NavHostController,
    mainTabNavigationTarget: TopLevelDestination?,
    navigate: (NavDestination) -> Unit,
    navigateContent: (NavDestination, NavHostController) -> Unit = { destination, _ -> navigate(destination) },
    enableLandscapeListDetail: Boolean = false,
    setCurrentMainTabOpenFrom: (String?) -> Unit,
    consumeMainTabNavigationTarget: (TopLevelDestination) -> Unit,
    preferenceState: ZhihuMainPreferenceState,
    articleContent: @Composable (Article, NavBackStackEntry) -> Unit,
    showMainNavigationBar: Boolean = true,
    showHomeTopActions: Boolean = true,
    onCurrentMainTabDestinationChange: (TopLevelDestination) -> Unit = {},
    sentenceSimilarityContent: @Composable () -> Unit = {
        error("$platformName 暂不支持句子相似度测试")
    },
    blocklistSettingsNlpContent: @Composable (onNavigateBack: () -> Unit) -> Unit = {
        error("$platformName 暂不支持 NLP 智能屏蔽设置")
    },
) = BoxWithConstraints(modifier = modifier.fillMaxSize()) {
    // 全项目唯一断点来源：真实布局尺寸进同一个封装，禁止在这里另比 600 / 840。
    val windowSizeClass = appWindowSizeClassOf(width = maxWidth, height = maxHeight)
    val isLargeLandscape = canShowListDetail(
        enabled = enableLandscapeListDetail,
        forceSingleColumn = preferenceState.forceSingleColumn,
        sizeClass = windowSizeClass,
    )
    val bottomPadding = WindowInsets.systemBars.asPaddingValues().calculateBottomPadding()
    val tapToScrollToTopEnabled = preferenceState.tapToScrollToTopEnabled
    val autoHideBottomBar = preferenceState.autoHideBottomBar
    val collectionDirectBrowseEnabled = preferenceState.collectionDirectBrowseEnabled
    val selectedBottomBarItemKeys = preferenceState.selectedBottomBarItemKeys
    val startDestination = preferenceState.startDestination
    val reloadBottomBarPreferences = preferenceState::reload
    val readingPlayer = rememberReadingPlayerController()
    val readingPlayerState by readingPlayer.state
    val settings = rememberSettingsStore()

    /** 右侧详情独立持有返回栈；栏内导航保留上级，从左侧重新选项时清空。 */
    val paneStateHolder = rememberSaveableStateHolder()
    val detailNavController = rememberNavController()
    val detailEntry by detailNavController.currentBackStackEntryAsState()
    val selectedContentDestination = detailEntry.readingDestinationOrNull()
    val hasOpenSecondaryDetail = detailEntry?.destination?.hasRoute<EmptyDetail>() == false
    var showReadingQueue by remember { mutableStateOf(false) }
    var isReadingPlayerExpandedByUser by remember { mutableStateOf(false) }
    var readingPlayerHeightPx by remember { mutableIntStateOf(0) }
    val density = LocalDensity.current
    val currentOnMainTabDestinationChange by rememberUpdatedState(onCurrentMainTabDestinationChange)

    val navEntry by navController.currentBackStackEntryAsState()
    val showMainNavigation = navEntry?.destination?.hasRoute<MainTabs>() == true
    // 页面转场统一读 M3 Expressive 的官方 motion spec。此前用固定 tween，
    // 连续导航时每段动画都从 0 起步，观感像「顿一下再滑」；弹簧能接住上一段速度。
    val pageSlideSpec = AppTokens.spatialSpec<IntOffset>()
    val pageScaleSpec = AppTokens.spatialSpec<Float>()
    val pageFadeSpec = AppTokens.effectsSpec<Float>()
    val navBarSlideSpec = AppTokens.fastSpatialSpec<IntOffset>()
    // 宽屏且当前在主 tab 时用 rail 替代底栏；平台禁用主导航（macOS 自绘窗口）时也不显示。
    val useNavigationRail = windowSizeClass.useNavigationRail && showMainNavigationBar && showMainNavigation
    // rail 占掉左侧固定宽度，列表/详情的内容宽度必须从这里扣掉，否则分栏比例和拖拽会算到 rail 上。
    val navigationRailWidth = if (useNavigationRail) NAVIGATION_RAIL_WIDTH else 0.dp
    val containerWidth = maxWidth - navigationRailWidth
    // 折叠屏的遮挡铰链当分栏间距：分栏线至少和铰链一样宽，正文就不会压在铰链上。
    val listDetailDividerWidth = LIST_DETAIL_DIVIDER_WIDTH.coerceAtLeast(currentOccludingHingeWidth())
    val isListPaneContext = navEntry.isListPaneDestination()
    // 窄屏从详情进入主栈页面时隐藏详情；返回原列表项后恢复同一详情和页面状态。
    var detailOwnerEntryId by rememberSaveable { mutableStateOf<String?>(null) }
    val showListDetail = isLargeLandscape && isListPaneContext
    val showDetailPane = hasOpenSecondaryDetail &&
        (showListDetail || navEntry?.id == detailOwnerEntryId)
    val hasOpenDetail = showDetailPane && selectedContentDestination != null
    // 窄屏守卫（gate bug 修复，上游 #754 缺守卫）：secondary 路径只在真正分栏时启用。
    // 此前只看 enableLandscapeListDetail（Android 硬编码 true），窄屏内容 push/pop 也走
    // pane 硬换出、丢主栈空间转场；isLargeLandscape 已含 enabled/forceSingleColumn/断点三重判定。
    val useSecondaryContentNavigation = isLargeLandscape && isListPaneContext
    val detailLifecycleOwner = rememberLifecycleOwner(
        maxLifecycle = if (showListDetail || showDetailPane) Lifecycle.State.RESUMED else Lifecycle.State.CREATED,
    )
    val listLifecycleOwner = rememberLifecycleOwner(
        maxLifecycle = if (showDetailPane && !showListDetail) Lifecycle.State.CREATED else Lifecycle.State.RESUMED,
    )

    // 第三栏只服务「右栏正在读文章 / 想法」的场景；折叠后整栏隐藏，正文评论按钮可重新展开。
    val commentPaneSupported = windowSizeClass.supportsSupportingPane && showListDetail
    val detailShowsReading = selectedContentDestination is Article || selectedContentDestination is Pin
    val commentPaneExpandedState = rememberSaveable {
        mutableStateOf(settings.getBoolean(COMMENT_SUPPORTING_PANE_EXPANDED_KEY, true))
    }
    val showCommentPane = commentPaneSupported && detailShowsReading && commentPaneExpandedState.value
    val commentPaneController = remember(commentPaneSupported) {
        object : CommentPaneController {
            override val isAvailable = commentPaneSupported
            override val isOpen: Boolean
                get() = commentPaneExpandedState.value

            override fun openComments() {
                commentPaneExpandedState.value = true
                settings.putBoolean(COMMENT_SUPPORTING_PANE_EXPANDED_KEY, true)
            }

            override fun collapse() {
                commentPaneExpandedState.value = false
                settings.putBoolean(COMMENT_SUPPORTING_PANE_EXPANDED_KEY, false)
            }
        }
    }

    LaunchedEffect(isLargeLandscape, navEntry) {
        if (showListDetail) detailOwnerEntryId = navEntry?.id
    }

    fun openListDetail(destination: NavDestination) {
        detailOwnerEntryId = navController.currentBackStackEntry?.id
        detailNavController.popBackStack(detailNavController.graph.startDestinationId, inclusive = false)
        navigateContent(destination, detailNavController)
    }

    fun openReadingDestination(destination: NavDestination, onlyIfReading: Boolean = false) {
        val current = if (hasOpenDetail) selectedContentDestination else navEntry.readingDestinationOrNull()
        if (current == destination || (onlyIfReading && current == null)) return
        // 阅读中切到问题 / 用户 / 话题时留在左栏，右栏继续显示当前文章（issue #680 的双栏契约）。
        val opensBesideReading = (current is Article || current is Pin) &&
            destination.isListPaneDrillDownDestination()
        val opensInDetail = useSecondaryContentNavigation &&
            destination.isDetailPaneDestination() &&
            !opensBesideReading
        if (hasOpenDetail) {
            if (opensInDetail) {
                detailNavController.popBackStack()
            } else {
                detailNavController.popBackStack(detailNavController.graph.startDestinationId, inclusive = false)
            }
        } else if (current != null && !opensInDetail) {
            navController.popBackStack()
        }
        if (opensInDetail) {
            detailOwnerEntryId = navController.currentBackStackEntry?.id
            navigateContent(destination, detailNavController)
        } else {
            navigate(destination)
        }
    }
    val isOnReadingDetail = hasOpenDetail ||
        navEntry?.destination?.hasRoute<Article>() == true ||
        navEntry?.destination?.hasRoute<Question>() == true ||
        navEntry?.destination?.hasRoute<Pin>() == true
    val isReadingPlayerExpanded = readingPlayerState.hasSession &&
        (isOnReadingDetail || isReadingPlayerExpandedByUser)
    val shouldCompactPlayerOnBackgroundInteraction by rememberUpdatedState(
        isReadingPlayerExpandedByUser && !isOnReadingDetail,
    )
    val readingPlayerOverlayPadding = when {
        !readingPlayerState.hasSession -> 0.dp
        !isReadingPlayerExpanded -> 0.dp
        readingPlayerHeightPx > 0 -> with(density) { readingPlayerHeightPx.toDp() } + 16.dp
        else -> 16.dp
    }

    LaunchedEffect(readingPlayerState.hasSession) {
        if (!readingPlayerState.hasSession) {
            showReadingQueue = false
            isReadingPlayerExpandedByUser = false
        }
    }
    var previousReadingItemKey by remember { mutableStateOf(readingPlayerState.currentItem?.key) }
    LaunchedEffect(readingPlayerState.currentItem?.key) {
        val currentItem = readingPlayerState.currentItem
        val currentItemKey = currentItem?.key
        val itemChanged = previousReadingItemKey != null && previousReadingItemKey != currentItemKey
        previousReadingItemKey = currentItemKey
        if (itemChanged && currentItem != null) {
            openReadingDestination(currentItem.toDestination(readingPlayerState.sourceId), onlyIfReading = true)
        }
    }

    // 离开文章页时恢复系统状态栏（只在实际切换时触发）
    val isOnArticle = (hasOpenDetail && detailEntry?.destination?.hasRoute<Article>() == true) ||
        navEntry?.destination?.hasRoute<Article>() == true
    // 双栏布局下详情栏内的页面切换不改 navEntry（搜索、问题等都被放进 detailNavController），
    // 只看 navEntry 会让手动展开的播放器留在展开态，违反 #550 的「离开阅读页即收起」契约。
    LaunchedEffect(navEntry, detailEntry?.id) {
        isReadingPlayerExpandedByUser = false
    }
    var wasOnArticle by remember { mutableStateOf(false) }
    if (!isOnArticle && wasOnArticle) {
        LeaveImmersiveModeCleanup()
    }
    SideEffect {
        wasOnArticle = isOnArticle
    }

    var scrollToTopTrigger by remember { mutableIntStateOf(0) }
    // 双击已选中的信息流 tab：立即回顶并刷新（E14-b），与回顶开关相互独立。
    var refreshTrigger by remember { mutableIntStateOf(0) }
    val doubleTapDetector = remember { TopLevelDoubleTapDetector() }
    // 滚动时自动隐藏底部导航栏
    var isBottomBarVisible by remember { mutableStateOf(true) }
    val bottomBarScrollConnection = remember {
        object : NestedScrollConnection {
            override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
                when {
                    available.y < -3f -> isBottomBarVisible = false
                    available.y > 3f -> isBottomBarVisible = true
                }
                return Offset.Zero
            }
        }
    }
    // 底栏可见性同时决定 Scaffold 的底部内边距。若只让底栏自己滑出，Scaffold 会在
    // 退出动画结束那一帧把内边距从底栏高度直接回落到系统内边距，正在打开的详情页
    // 会整体向下跳一下。这里让内边距和底栏共用同一个可见性，新页面第一帧就按最终
    // 高度排版，跳变只发生在正在离开的旧页面上。
    val bottomBarVisible = !useNavigationRail &&
        showMainNavigationBar &&
        navEntry != null &&
        showMainNavigation &&
        (!autoHideBottomBar || isBottomBarVisible)

    val allBottomBarItems = listOf(
        Triple(Home, "主页", AppIcons.HomeFill),
        Triple(Follow, "关注", AppIcons.GroupFill),
        Triple(HotList, "热榜", AppIcons.WhatshotFill),
        Triple(Daily, "日报", AppIcons.NewspaperFill),
        Triple(OnlineHistory, "历史", AppIcons.HistoryFill),
        Triple(MyCollections, "收藏夹", AppIcons.BookmarksFill),
        Triple(Account, "账号", AppIcons.ManageAccountsFill),
    )
    val bottomBarItems = selectedBottomBarItemKeys.mapNotNull { key ->
        allBottomBarItems.firstOrNull { it.first.name == key }
    }

    val mainTabPages = remember(bottomBarItems) {
        bottomBarItems.flatMap { item ->
            when (item.first) {
                Home -> listOf(MainTabPage.HomePage)
                Follow -> listOf(MainTabPage.FollowPage)
                HotList -> listOf(MainTabPage.HotListPage)
                Daily -> listOf(MainTabPage.DailyPage)
                OnlineHistory -> listOf(MainTabPage.OnlineHistoryPage)
                MyCollections -> listOf(MainTabPage.MyCollectionsPage)
                Account -> listOf(MainTabPage.AccountPage)
                else -> emptyList()
            }
        }
    }

    fun pageIndexForDestination(destination: TopLevelDestination): Int = mainTabPages
        .indexOfFirst {
            it.bottomDestination::class == destination::class
        }.takeIf { it >= 0 } ?: mainTabPages
        .indexOfFirst {
            it.bottomDestination::class == startDestination::class
        }.takeIf { it >= 0 } ?: 0

    val mainPagerState = rememberPagerState(
        initialPage = pageIndexForDestination(startDestination),
        pageCount = { mainTabPages.size },
    )
    // E13-a（Q12=B）：底栏点击 / back / deeplink 回 tab 统一走独立 crossfade，不再空间扫页。
    val tabCrossfade = rememberTabCrossfadeController(mainPagerState)

    var currentMainTabDestination by remember { mutableStateOf(startDestination) }
    val isAccountSurface = currentMainTabDestination == Account

    PlatformBackHandler(enabled = navEntry != null && !showMainNavigation && !showDetailPane) {
        navController.popBackStack()
    }
    PlatformBackHandler(enabled = showDetailPane) {
        detailNavController.popBackStack()
    }

    fun navigateTopLevel(destination: TopLevelDestination) {
        if (destination == Account && hasOpenDetail) {
            detailNavController.popBackStack(
                detailNavController.graph.startDestinationId,
                inclusive = false,
            )
        }
        val targetPage = pageIndexForDestination(destination)
        tabCrossfade.switchTo(targetPage)
    }

    LaunchedEffect(navController) {
        loginNavigationRequestFlow.collect {
            navController.navigate(Login) {
                launchSingleTop = true
            }
        }
    }

    // 未登录写操作统一由根级弹层承接，页面只通过 requestLoginPrompt() 发请求。
    var loginPromptRequest by remember { mutableStateOf<LoginPromptRequest?>(null) }
    LaunchedEffect(navController) {
        loginPromptRequestFlow.collect { request ->
            loginPromptRequest = request
        }
    }

    LaunchedEffect(mainPagerState.currentPage, mainTabPages) {
        mainTabPages.getOrNull(mainPagerState.currentPage)?.bottomDestination?.let { destination ->
            currentMainTabDestination = destination
            setCurrentMainTabOpenFrom(destination.openFrom)
            currentOnMainTabDestinationChange(destination)
        }
    }

    LaunchedEffect(currentMainTabDestination, navEntry) {
        if (isAccountSurface && hasOpenDetail) {
            // A reading detail belongs to the feed that opened it. Do not carry it into
            // the account split pane when the user switches tabs.
            detailNavController.popBackStack(
                detailNavController.graph.startDestinationId,
                inclusive = false,
            )
        }
    }

    PlatformBackHandler(
        showMainNavigation &&
            mainPagerState.currentPage != 0 &&
            !showDetailPane,
    ) {
        tabCrossfade.switchTo(0)
    }

    LaunchedEffect(mainTabNavigationTarget, mainTabPages) {
        mainTabNavigationTarget?.let { destination ->
            // 平台适配层会把旧的顶层 route 请求映射到 MainTabs。这里消费该请求，
            // 让 deeplink 等调用方仍能选中 Home/Follow 等 tab，而不是把旧 route 压入返回栈。
            tabCrossfade.switchTo(pageIndexForDestination(destination))
            consumeMainTabNavigationTarget(destination)
        }
    }

    LaunchedEffect(mainTabPages) {
        // 配置变更（tab 列表增减）：进行中的 fade 引用的页索引可能已失效，先取消；
        // 下面的校正保持瞬时跳，不做动效（E13-a 裁决）。
        tabCrossfade.cancel()
        if (mainTabPages.isNotEmpty()) {
            val currentDestinationStillVisible = mainTabPages.any {
                it.bottomDestination::class == currentMainTabDestination::class
            }
            val targetDestination = if (currentDestinationStillVisible) {
                currentMainTabDestination
            } else {
                startDestination
            }
            val targetPage = pageIndexForDestination(targetDestination)
            if (mainPagerState.currentPage != targetPage || mainPagerState.currentPage !in mainTabPages.indices) {
                mainPagerState.scrollToPage(targetPage)
            }
        }
    }

    var listPaneRatio by remember {
        mutableFloatStateOf(
            settings.getFloat(LANDSCAPE_LIST_PANE_RATIO_KEY, DEFAULT_LIST_PANE_RATIO),
        )
    }

    @Composable
    fun DetailPane(modifier: Modifier) {
        // 右栏当前是阅读内容时，问题 / 用户 / 话题链接留在左栏，保持左右对照。
        val detailShowsReading = selectedContentDestination is Article || selectedContentDestination is Pin
        CompositionLocalProvider(
            LocalLifecycleOwner provides detailLifecycleOwner,
            LocalArticleNavController provides detailNavController,
            LocalNavigator provides Navigator(
                onNavigate = { destination ->
                    when {
                        detailShowsReading && destination.isListPaneDrillDownDestination() -> navigate(destination)
                        destination is Video ||
                            destination.isDetailPaneDestination() ||
                            destination.isAccountDetailDestination() ->
                            navigateContent(destination, detailNavController)
                        else -> navigate(destination)
                    }
                },
                onNavigateBack = detailNavController::popBackStack,
                onNavigateTopLevel = ::navigateTopLevel,
            ),
            LocalSelectedContentDestination provides selectedContentDestination,
            LocalReadingPlayerOverlayPadding provides readingPlayerOverlayPadding,
        ) {
            NavHost(
                navController = detailNavController,
                startDestination = EmptyDetail,
                modifier = modifier.testTag("detail_pane"),
                enterTransition = { navPageEnter(pageSlideSpec, pageFadeSpec) },
                exitTransition = { navPageExit(pageFadeSpec) },
                popEnterTransition = { navPopEnter(pageFadeSpec) },
                popExitTransition = { navPopExit(pageSlideSpec, pageFadeSpec) },
            ) {
                composable<EmptyDetail> {
                    EmptyDetailPane()
                }
                composable<Article>(
                    typeMap = mapOf(typeOf<ArticleType>() to ArticleTypeNavType),
                    enterTransition = { articleSwitchEnter(pageSlideSpec, pageFadeSpec) },
                    exitTransition = { articleSwitchExit(pageSlideSpec, pageFadeSpec) },
                    // 同主栈：缺 popExit 会回退 exitTransition 吞掉 pop 右滑出，见主栈注册处注释。
                    popExitTransition = { navPopExit(pageSlideSpec, pageFadeSpec) },
                ) { entry ->
                    articleContent(entry.toRoute(), entry)
                }
                composable<Pin> { entry ->
                    PinScreen(entry.toRoute())
                }
                composable<Question> { entry ->
                    QuestionScreen(entry.toRoute())
                }
                composable<Topic> { entry ->
                    TopicScreen(entry.toRoute())
                }
                composable<Person> { entry ->
                    PeopleScreen(entry.toRoute())
                }
                composable<Search> { entry ->
                    SearchScreen(entry.toRoute())
                }
                accountSettings(reloadBottomBarPreferences, blocklistSettingsNlpContent)
            }
        }
    }

    val undoMessageScope = rememberCoroutineScope()
    val undoMessageHostState = remember { UndoMessageHostState(undoMessageScope) }

    CompositionLocalProvider(
        LocalAppWindowSizeClass provides windowSizeClass,
        LocalCommentPaneController provides commentPaneController,
        LocalUndoMessageHost provides undoMessageHostState,
    ) {
        Box(Modifier.fillMaxSize()) {
            val commentPaneReservedWidth = if (showCommentPane) {
                SUPPORTING_PANE_WIDTH + listDetailDividerWidth
            } else {
                0.dp
            }
            val listPaneWidth = if (showListDetail) {
                normalizedListPaneWidth(
                    availableWidth = containerWidth,
                    requestedRatio = listPaneRatio,
                    reservedTrailingWidth = commentPaneReservedWidth,
                    dividerWidth = listDetailDividerWidth,
                )
            } else {
                containerWidth
            }
            val listPaneModifier = if (showListDetail) {
                Modifier.width(listPaneWidth).fillMaxHeight().align(Alignment.CenterStart)
            } else {
                Modifier.fillMaxSize()
            }
            LaunchedEffect(navEntry, isLargeLandscape, hasOpenSecondaryDetail, isListPaneContext) {
                val directReadingDestination = navEntry.readingDestinationOrNull()?.takeIf { it.isDirectDetailReadingDestination() }
                if (isLargeLandscape && directReadingDestination != null) {
                    navController.popBackStack()
                    if (navController.currentBackStackEntry == null) navController.navigate(MainTabs)
                    detailOwnerEntryId = navController.currentBackStackEntry?.id
                    detailNavController.popBackStack(detailNavController.graph.startDestinationId, inclusive = false)
                    // 平台入口已经处理历史、评论交接等副作用，这里只转移页面归属。
                    detailNavController.navigate(directReadingDestination)
                }
            }
            if (useNavigationRail) {
                AppNavigationRail(
                    items = mainNavigationItems(
                        mainPagerState = mainPagerState,
                        mainTabPages = mainTabPages,
                        bottomBarItems = bottomBarItems,
                        tapToScrollToTopEnabled = tapToScrollToTopEnabled,
                        doubleTapDetector = doubleTapDetector,
                        onSelect = { destination ->
                            isReadingPlayerExpandedByUser = false
                            navigateTopLevel(destination)
                        },
                        onReselectCurrent = { scrollToTopTrigger++ },
                        onDoubleTapRefresh = { refreshTrigger++ },
                    ),
                    modifier = Modifier.align(Alignment.CenterStart),
                )
            }
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(start = navigationRailWidth),
            ) {
                if (showListDetail || !showDetailPane) {
                    paneStateHolder.SaveableStateProvider("list") {
                        AppScaffold(
                            modifier = listPaneModifier
                                .testTag("list_pane")
                                .nestedScroll(bottomBarScrollConnection),
                            bottomBar = {
                                // 页面切换时重置底部导航栏可见状态（宽窄切换回来时也不残留滚动隐藏态）
                                LaunchedEffect(navEntry) { isBottomBarVisible = true }
                                // 宽屏由左侧 rail 承担导航，底栏整体退出组合。
                                if (!useNavigationRail && showMainNavigationBar && navEntry != null) {
                                    AnimatedVisibility(
                                        visible = bottomBarVisible,
                                        enter = slideInVertically(animationSpec = navBarSlideSpec) { it },
                                        exit = slideOutVertically(animationSpec = navBarSlideSpec) { it },
                                    ) {
                                        AppMainNavigationBar(
                                            items = mainNavigationItems(
                                                mainPagerState = mainPagerState,
                                                mainTabPages = mainTabPages,
                                                bottomBarItems = bottomBarItems,
                                                tapToScrollToTopEnabled = tapToScrollToTopEnabled,
                                                doubleTapDetector = doubleTapDetector,
                                                onSelect = { destination ->
                                                    isReadingPlayerExpandedByUser = false
                                                    navigateTopLevel(destination)
                                                },
                                                onReselectCurrent = { scrollToTopTrigger++ },
                                                onDoubleTapRefresh = { refreshTrigger++ },
                                            ),
                                            bottomPadding = bottomPadding,
                                        )
                                    }
                                }
                            },
                        ) { scaffoldPadding ->
                            // 底部栏不透明，外层统一裁剪底部可见区域，子页面只消费剩余内边距。
                            val layoutDirection = androidx.compose.ui.platform.LocalLayoutDirection.current
                            val innerPadding = PaddingValues(
                                start = scaffoldPadding.calculateStartPadding(layoutDirection),
                                top = scaffoldPadding.calculateTopPadding(),
                                end = scaffoldPadding.calculateEndPadding(layoutDirection),
                            )
                            CompositionLocalProvider(
                                LocalLifecycleOwner provides listLifecycleOwner,
                                LocalArticleNavController provides navController,
                                LocalNavigator provides Navigator(
                                    onNavigate = { destination ->
                                        if (
                                            useSecondaryContentNavigation &&
                                            (
                                                destination.isDetailPaneDestination() ||
                                                    (showListDetail && currentMainTabDestination == Account && destination.isAccountDetailDestination())
                                            )
                                        ) {
                                            openListDetail(destination)
                                        } else {
                                            navigate(destination)
                                        }
                                    },
                                    onNavigateBack = navController::popBackStack,
                                    onNavigateTopLevel = ::navigateTopLevel,
                                ),
                                LocalReadingPlayerOverlayPadding provides readingPlayerOverlayPadding,
                                LocalSelectedContentDestination provides selectedContentDestination,
                            ) {
                                // E11-5：共享元素作用域只罩住列表 NavHost，卡片与文章在同一
                                // NavHost 内 push/pop 才 morph；分栏详情栏在作用域外自动退化。
                                @OptIn(ExperimentalSharedTransitionApi::class)
                                SharedTransitionLayout {
                                    CompositionLocalProvider(LocalSharedTransitionScope provides this) {
                                        NavHost(
                                            navController,
                                            modifier = Modifier
                                                // 底栏可见时内容让出「栏高 + 手势区」，退出详情页时
                                                // 直接按最终布局排版；不要再读 Scaffold 测量出的
                                                // 内边距，否则退出动画结束那一帧会回落并产生跳动。
                                                .padding(
                                                    bottom = if (bottomBarVisible) {
                                                        AppNavigationBarHeight + bottomPadding
                                                    } else {
                                                        bottomPadding
                                                    },
                                                ).pointerInput(Unit) {
                                                    while (true) {
                                                        awaitPointerEventScope {
                                                            awaitFirstDown(
                                                                requireUnconsumed = false,
                                                                pass = PointerEventPass.Initial,
                                                            )
                                                            while (
                                                                awaitPointerEvent(PointerEventPass.Final)
                                                                    .changes
                                                                    .any { it.pressed }
                                                            ) {
                                                                // 等手势完成后再重组，避免取消同一次背景点击或滚动。
                                                            }
                                                        }
                                                        if (shouldCompactPlayerOnBackgroundInteraction) {
                                                            delay(100)
                                                            isReadingPlayerExpandedByUser = false
                                                        }
                                                    }
                                                },
                                            startDestination = MainTabs,
                                            enterTransition = { navPageEnter(pageSlideSpec, pageFadeSpec) },
                                            exitTransition = { navPageExit(pageFadeSpec) },
                                            popEnterTransition = { navPopEnter(pageFadeSpec) },
                                            popExitTransition = { navPopExit(pageSlideSpec, pageFadeSpec) },
                                        ) {
                                            composable<MainTabs> {
                                                CompositionLocalProvider(
                                                    LocalNavAnimatedVisibilityScope provides this@composable,
                                                ) {
                                                    MainTabsPager(
                                                        pagerState = mainPagerState,
                                                        crossfadeMachine = tabCrossfade.machine,
                                                        pages = mainTabPages,
                                                        scrollToTopTrigger = scrollToTopTrigger,
                                                        refreshTrigger = refreshTrigger,
                                                        innerPadding = innerPadding,
                                                        collectionDirectBrowseEnabled = collectionDirectBrowseEnabled,
                                                        showHomeTopActions = showHomeTopActions,
                                                    )
                                                }
                                            }
                                            composable<Login> {
                                                LoginScreen(
                                                    onLoginComplete = { navController.popBackStack() },
                                                    onNavigateBack = { navController.popBackStack() },
                                                    onContinueAsGuest = {
                                                        // 与上游一致：游客显式选择后关闭自动登录引导，只保留只读浏览。
                                                        settings.putBoolean("loginForRecommendation", false)
                                                        navController.popBackStack()
                                                    },
                                                )
                                            }
                                            composable<Question> { navEntry ->
                                                val question: Question = navEntry.toRoute()
                                                QuestionScreen(question)
                                            }
                                            composable<Topic> { navEntry ->
                                                TopicScreen(navEntry.toRoute())
                                            }
                                            composable<WriteAnswer> { navEntry ->
                                                val args: WriteAnswer = navEntry.toRoute()
                                                WriteAnswerScreen(args)
                                            }
                                            composable<WritePin> { navEntry ->
                                                WritePinScreen(navEntry.toRoute())
                                            }
                                            composable<Article>(
                                                typeMap = mapOf(typeOf<ArticleType>() to ArticleTypeNavType),
                                                enterTransition = { articleSwitchEnter(pageSlideSpec, pageFadeSpec) },
                                                exitTransition = { articleSwitchExit(pageSlideSpec, pageFadeSpec) },
                                                // navigation-compose 缺 popExitTransition 时回退 entry 级 exitTransition：
                                                // articleSwitchExit 的 DEFAULT 只淡出，会吞掉页面级 pop 右滑出
                                                // （JVM 取证：pop 中途帧全程无空间位移）。显式补回 navPopExit；
                                                // exitTransition 保留给回答切换的方向性退场。
                                                popExitTransition = { navPopExit(pageSlideSpec, pageFadeSpec) },
                                            ) { navEntry ->
                                                val article: Article = navEntry.toRoute()
                                                // 宽屏分栏时由 effect 转交详情栈，不创建会抢先消费一次性交接数据的临时页面；
                                                // 窄屏（含强制单列）内容留在主栈，必须在此渲染，否则 push 出来是白页。
                                                if (!isLargeLandscape) {
                                                    CompositionLocalProvider(
                                                        LocalNavAnimatedVisibilityScope provides this@composable,
                                                    ) {
                                                        articleContent(article, navEntry)
                                                    }
                                                }
                                            }
                                            composable<HotList> {
                                                CompositionLocalProvider(
                                                    LocalNavAnimatedVisibilityScope provides this@composable,
                                                ) {
                                                    HotListScreen(innerPadding)
                                                }
                                            }
                                            composable<Follow> {
                                                CompositionLocalProvider(
                                                    LocalNavAnimatedVisibilityScope provides this@composable,
                                                ) {
                                                    FollowScreen(
                                                        scrollToTopTrigger = scrollToTopTrigger,
                                                        innerPadding = innerPadding,
                                                        parentPagerState = mainPagerState,
                                                    )
                                                }
                                            }
                                            composable<Daily> {
                                                DailyScreen()
                                            }
                                            composable<OnlineHistory> {
                                                CompositionLocalProvider(
                                                    LocalNavAnimatedVisibilityScope provides this@composable,
                                                ) {
                                                    OnlineHistoryScreen()
                                                }
                                            }
                                            composable<Account> {
                                                AccountSettingScreen(innerPadding)
                                            }
                                            composable<Search>(
                                                enterTransition = {
                                                    if (initialState.destination.hasRoute<Search>()) {
                                                        EnterTransition.None
                                                    } else {
                                                        // 搜索是浮层式覆盖：小幅下移 + 微缩放进场；曲线统一走 AppTokens spec。
                                                        fadeIn(pageFadeSpec) +
                                                            slideInVertically(animationSpec = pageSlideSpec) { it / 16 } +
                                                            scaleIn(
                                                                animationSpec = pageScaleSpec,
                                                                initialScale = AppTokens.scale.overlay,
                                                            )
                                                    }
                                                },
                                                popExitTransition = {
                                                    if (targetState.destination.hasRoute<Search>()) {
                                                        ExitTransition.None
                                                    } else {
                                                        fadeOut(pageFadeSpec) +
                                                            slideOutVertically(animationSpec = pageSlideSpec) { it / 20 } +
                                                            scaleOut(
                                                                animationSpec = pageScaleSpec,
                                                                targetScale = AppTokens.scale.overlay,
                                                            )
                                                    }
                                                },
                                            ) { navEntry ->
                                                val search: Search = navEntry.toRoute()
                                                CompositionLocalProvider(
                                                    LocalNavAnimatedVisibilityScope provides this@composable,
                                                ) {
                                                    SearchScreen(search)
                                                }
                                            }
                                            composable<Collections> { navEntry ->
                                                val data: Collections = navEntry.toRoute()
                                                CollectionScreen(
                                                    urlToken = data.userToken,
                                                    contentPadding = innerPadding,
                                                )
                                            }
                                            composable<CollectionContent> { navEntry ->
                                                val content: CollectionContent = navEntry.toRoute()
                                                CollectionContentScreen(content.collectionId)
                                            }
                                            composable<Person> { navEntry ->
                                                val person: Person = navEntry.toRoute()
                                                PeopleScreen(person)
                                            }
                                            composable<Pin> { navEntry ->
                                                val pin: Pin = navEntry.toRoute()
                                                if (!isLargeLandscape) PinScreen(pin)
                                            }
                                            accountSettings(reloadBottomBarPreferences, blocklistSettingsNlpContent)
                                            composable<Notification> {
                                                NotificationScreen()
                                            }
                                            composable<Notification.Entry> { navEntry ->
                                                val entry: Notification.Entry = navEntry.toRoute()
                                                NotificationTimelineScreen(entry.entryName, entry.title)
                                            }
                                            composable<Notification.Invitations> {
                                                NotificationTimelineScreen("invite", "邀请回答")
                                            }
                                            composable<Notification.Message> { navEntry ->
                                                PrivateMessageScreen(navEntry.toRoute())
                                            }
                                            composable<Notification.NotificationSettings> { navEntry ->
                                                NotificationSettingsScreen(
                                                    setting = navEntry.toRoute<Notification.NotificationSettings>().setting,
                                                )
                                            }
                                            composable<SentenceSimilarityTest> {
                                                sentenceSimilarityContent()
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                if (showListDetail || showDetailPane || detailEntry == null) {
                    paneStateHolder.SaveableStateProvider("detail") {
                        // 尺寸变化只调整同一宿主的布局；隐藏时保存整个导航子树，独立弹窗也随页面离开组合。
                        Row(if (showListDetail || showDetailPane) Modifier.fillMaxSize() else Modifier.size(0.dp)) {
                            if (showListDetail) {
                                Spacer(Modifier.width(listPaneWidth))
                                ListDetailDivider(
                                    onDrag = { deltaPx ->
                                        val usableWidthPx = with(density) {
                                            (containerWidth - listDetailDividerWidth).toPx()
                                        }
                                        if (usableWidthPx > 0f) {
                                            listPaneRatio = (listPaneRatio + deltaPx / usableWidthPx).coerceIn(0f, 1f)
                                        }
                                    },
                                    onAdjustBy = { ratioDelta ->
                                        listPaneRatio = (listPaneRatio + ratioDelta).coerceIn(0f, 1f)
                                    },
                                    onDragStopped = {
                                        val normalizedWidth = normalizedListPaneWidth(
                                            availableWidth = containerWidth,
                                            requestedRatio = listPaneRatio,
                                            dividerWidth = listDetailDividerWidth,
                                        )
                                        listPaneRatio = normalizedWidth.value /
                                            (containerWidth - listDetailDividerWidth).value
                                        settings.putFloat(LANDSCAPE_LIST_PANE_RATIO_KEY, listPaneRatio)
                                    },
                                    dividerWidth = listDetailDividerWidth,
                                )
                            }
                            DetailPane(Modifier.weight(1f).fillMaxSize())
                            val commentPaneContent = selectedContentDestination
                            if (commentPaneContent != null && detailShowsReading && commentPaneSupported) {
                                if (showCommentPane) StaticPaneDivider(dividerWidth = listDetailDividerWidth)
                                CompositionLocalProvider(
                                    LocalLifecycleOwner provides detailLifecycleOwner,
                                    LocalNavigator provides Navigator(
                                        onNavigate = { destination ->
                                            when {
                                                destination is Video ||
                                                    destination.isDetailPaneDestination() ||
                                                    destination.isAccountDetailDestination() ->
                                                    navigateContent(destination, detailNavController)
                                                else -> navigate(destination)
                                            }
                                        },
                                        onNavigateBack = detailNavController::popBackStack,
                                        onNavigateTopLevel = ::navigateTopLevel,
                                    ),
                                ) {
                                    CommentScreenComponent(
                                        showComments = showCommentPane,
                                        onDismiss = commentPaneController::collapse,
                                        content = commentPaneContent,
                                        presentation = CommentPresentation.SupportingPane,
                                        onCollapse = commentPaneController::collapse,
                                        modifier = Modifier
                                            .width(SUPPORTING_PANE_WIDTH)
                                            .fillMaxHeight(),
                                    )
                                }
                            }
                        }
                    }
                }
            }

            AnimatedVisibility(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(
                        start = navigationRailWidth + if (showListDetail && showDetailPane) listPaneWidth + listDetailDividerWidth else 0.dp,
                        bottom = bottomPadding + 16.dp + if (
                            !useNavigationRail && !showDetailPane && showMainNavigation && showMainNavigationBar && (!autoHideBottomBar || isBottomBarVisible)
                        ) {
                            AppNavigationBarHeight
                        } else {
                            0.dp
                        },
                    ).fillMaxWidth(),
                visible = isReadingPlayerExpanded,
                enter = fadeIn(tween(AppTokens.motion.base)) + scaleIn(tween(AppTokens.motion.base), initialScale = AppTokens.scale.menuEnter),
                exit = fadeOut(tween(AppTokens.motion.fast)) + scaleOut(tween(AppTokens.motion.fast), targetScale = AppTokens.scale.menuExit),
            ) {
                ReadingPlayerBar(
                    state = readingPlayerState,
                    onPrevious = readingPlayer::playPrevious,
                    onTogglePlayPause = readingPlayer::togglePlayPause,
                    onNext = readingPlayer::playNext,
                    onStop = readingPlayer::stop,
                    onOpenQueue = { showReadingQueue = true },
                    onPlaybackSpeedChange = { speed ->
                        saveReadingPlaybackSpeed(settings, speed)
                        readingPlayer.setPlaybackSpeed(speed)
                    },
                    onBackgroundInteraction = {
                        if (!isOnReadingDetail) isReadingPlayerExpandedByUser = false
                    },
                    modifier = Modifier
                        .onSizeChanged { readingPlayerHeightPx = it.height },
                )
            }

            UndoMessageHost(
                state = undoMessageHostState,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(
                        start = navigationRailWidth + 16.dp,
                        end = 16.dp,
                        bottom = bottomPadding + 16.dp + if (
                            !useNavigationRail && !showDetailPane && showMainNavigation && showMainNavigationBar && (!autoHideBottomBar || isBottomBarVisible)
                        ) {
                            AppNavigationBarHeight
                        } else {
                            0.dp
                        },
                    ).fillMaxWidth(),
            )

            AnimatedVisibility(
                visible = readingPlayerState.hasSession && !isReadingPlayerExpanded,
                enter = fadeIn(tween(AppTokens.motion.base)),
                exit = fadeOut(tween(AppTokens.motion.fast)),
            ) {
                Box(modifier = Modifier.fillMaxSize().padding(start = navigationRailWidth)) {
                    CompactReadingPlayerButton(
                        state = readingPlayerState,
                        onExpand = { isReadingPlayerExpandedByUser = true },
                    )
                }
            }

            // 风控验证入口盖在所有页面与浮层之上；没有待处理提示时它不占布局。
            RiskControlPromptHost()
        }
    }

    LoginPromptSheet(
        request = loginPromptRequest,
        onDismiss = { loginPromptRequest = null },
        onConfirm = {
            loginPromptRequest = null
            requestLoginNavigation()
        },
    )

    if (showReadingQueue && readingPlayerState.hasSession) {
        ReadingQueueSheet(
            state = readingPlayerState,
            onDismissRequest = {
                showReadingQueue = false
                if (!isOnReadingDetail) isReadingPlayerExpandedByUser = false
            },
            onItemClick = { index, item ->
                previousReadingItemKey = item.key
                if (index != readingPlayerState.currentIndex) {
                    readingPlayer.playAt(index)
                }
                showReadingQueue = false
                openReadingDestination(item.toDestination(readingPlayerState.sourceId))
            },
            onOpenSettings = {
                showReadingQueue = false
                isReadingPlayerExpandedByUser = false
                if (navEntry?.destination?.hasRoute<Account.ReadingSettings>() != true) {
                    navigate(Account.ReadingSettings)
                }
            },
        )
    }
}

/**
 * 渲染可配置底部导航主壳内的页面。
 *
 * 每个页面都接收主壳给出的 [innerPadding]，保证系统栏、底部栏和子页面之间的留白一致。
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun MainTabsPager(
    pagerState: PagerState,
    crossfadeMachine: TabCrossfadeMachine,
    pages: List<MainTabPage>,
    scrollToTopTrigger: Int,
    refreshTrigger: Int,
    innerPadding: PaddingValues,
    collectionDirectBrowseEnabled: Boolean,
    showHomeTopActions: Boolean,
) {
    HorizontalPager(
        state = pagerState,
        modifier = Modifier.fillMaxSize(),
        // 点击 crossfade 期间预组合来源页真实实例（量级与回收见 TabCrossfadeMachine 的内存否决注释）；
        // idle 恒为 0，常驻页实例数与 E13-a 之前一致。fade 期禁手势，防横滑打断原位叠放。
        beyondViewportPageCount = crossfadeMachine.beyondViewportPageCount,
        userScrollEnabled = !crossfadeMachine.isFading,
        pageNestedScrollConnection = NoOpPagerNestedScrollConnection,
    ) { pageIndex ->
        val page = pages.getOrNull(pageIndex) ?: return@HorizontalPager
        Box(
            Modifier
                .fillMaxSize()
                .graphicsLayer {
                    // E13-a（Q12=B）：fade 期来源页 / 目标页原位叠放——translationX 抵消
                    // pager 布局偏移，alpha 由独立 200ms crossfade 驱动。这版 foundation
                    // 无 PageTransition API（E11-4 取证），手动 graphicsLayer 实现。
                    // current / progress 都是绘制期延迟读：动画帧只重绘，不重组。
                    if (crossfadeMachine.current != null) {
                        alpha = crossfadeMachine.alphaFor(pageIndex)
                        translationX = -(pageIndex - pagerState.currentPage - pagerState.currentPageOffsetFraction) * size.width
                    } else {
                        // idle（含横滑）：纯空间跟手，全不透明，无淡化。
                        alpha = 1f
                        translationX = 0f
                    }
                },
        ) {
            when (page) {
                MainTabPage.HomePage -> HomeScreen(
                    scrollToTopTrigger = scrollToTopTrigger,
                    refreshTrigger = refreshTrigger,
                    innerPadding = innerPadding,
                    showTopActions = showHomeTopActions,
                    isActive = pagerState.currentPage == pageIndex,
                )
                MainTabPage.FollowPage -> FollowScreen(
                    scrollToTopTrigger = scrollToTopTrigger,
                    refreshTrigger = refreshTrigger,
                    innerPadding = innerPadding,
                    parentPagerState = pagerState,
                    isActive = pagerState.currentPage == pageIndex,
                )
                MainTabPage.HotListPage -> HotListScreen(
                    innerPadding = innerPadding,
                    scrollToTopTrigger = scrollToTopTrigger,
                    refreshTrigger = refreshTrigger,
                    isActive = pagerState.currentPage == pageIndex,
                )
                MainTabPage.DailyPage -> DailyScreen(
                    scrollToTopTrigger = scrollToTopTrigger,
                    refreshTrigger = refreshTrigger,
                    isActive = pagerState.currentPage == pageIndex,
                    navigationPadding = innerPadding,
                )
                MainTabPage.OnlineHistoryPage -> OnlineHistoryScreen(
                    scrollToTopTrigger = scrollToTopTrigger,
                    isActive = pagerState.currentPage == pageIndex,
                    navigationPadding = innerPadding,
                )
                MainTabPage.MyCollectionsPage -> MyCollectionsTopLevelPage(
                    scrollToTopTrigger = scrollToTopTrigger,
                    innerPadding = innerPadding,
                    collectionDirectBrowseEnabled = collectionDirectBrowseEnabled,
                    isActive = pagerState.currentPage == pageIndex,
                )
                MainTabPage.AccountPage -> AccountSettingScreen(
                    innerPadding = innerPadding,
                    isActive = pagerState.currentPage == pageIndex,
                )
            }
        }
    }
}

@Composable
private fun MyCollectionsTopLevelPage(
    scrollToTopTrigger: Int,
    innerPadding: PaddingValues,
    collectionDirectBrowseEnabled: Boolean,
    isActive: Boolean,
) {
    val account = rememberAccountSettingsAccountState().value
    if (collectionDirectBrowseEnabled) {
        CollectionBrowseScreen(
            urlToken = account.urlToken,
            contentPadding = innerPadding,
            showBackButton = false,
            scrollToTopTrigger = scrollToTopTrigger,
            isActive = isActive,
        )
    } else {
        CollectionScreen(
            urlToken = account.urlToken,
            contentPadding = innerPadding,
            showBackButton = false,
            isActive = isActive,
        )
    }
}

private val TopLevelDestination.openFrom: String?
    get() = when (this) {
        Home -> ContentOpenFrom.HOME_FEED
        OnlineHistory -> ContentOpenFrom.HISTORY
        else -> null
    }

internal fun NavBackStackEntry?.hasRoute(cls: KClass<out NavDestination>): Boolean {
    val dest = this?.destination ?: return false
    return dest.hierarchy.any { it.hasRoute(cls) }
}

private fun NavBackStackEntry?.readingDestinationOrNull(): NavDestination? = when {
    this?.destination?.hasRoute<Article>() == true -> runCatching { toRoute<Article>() }.getOrNull()
    this?.destination?.hasRoute<Pin>() == true -> runCatching { toRoute<Pin>() }.getOrNull()
    this?.destination?.hasRoute<Question>() == true -> runCatching { toRoute<Question>() }.getOrNull()
    else -> null
}

/**
 * 平台入口（deeplink、外部打开）直接压进主栈的阅读内容。
 *
 * 只转移文章和想法：问题页在既有契约里属于左侧列表栈（见 issue #680），
 * 从文章里点问题、听读队列切到问题都必须让问题留在左栏，不能被这里搬走。
 */
private fun NavDestination.isDirectDetailReadingDestination(): Boolean = when (this) {
    is Article, is Pin -> true
    else -> false
}

private fun NavDestination.isAccountDetailDestination(): Boolean = when (this) {
    is Account.AppearanceSettings,
    Account.ReadingSettings,
    is Account.RecommendSettings,
    Account.RecommendSettings.Blocklist,
    Account.RecommendSettings.Aigc,
    Account.RecommendSettings.Preferences,
    Account.RecommendSettings.BlockedFeedHistory,
    Account.IdentityManagement,
    is Account.SystemAndUpdateSettings,
    Account.SettingsSearch,
    Account.OpenSourceLicenses,
    Account.PrivacyPolicy,
    Account.DeveloperSettings,
    Account.DeveloperSettings.ColorScheme,
    -> true
    else -> false
}

private fun NavBackStackEntry?.isListPaneDestination(): Boolean = when {
    this == null -> false
    destination.hasRoute<MainTabs>() -> true
    destination.hasRoute<Search>() -> true
    destination.hasRoute<Collections>() -> true
    destination.hasRoute<CollectionContent>() -> true
    destination.hasRoute<Question>() -> true
    destination.hasRoute<Person>() -> true
    destination.hasRoute<Topic>() -> true
    destination.hasRoute<Notification>() -> true
    destination.hasRoute<Notification.Entry>() -> true
    destination.hasRoute<Notification.Invitations>() -> true
    destination.hasRoute<Account.RecommendSettings.BlockedFeedHistory>() -> true
    else -> false
}

private fun NavGraphBuilder.accountSettings(
    reloadPreferences: () -> Unit,
    nlpContent: @Composable (onNavigateBack: () -> Unit) -> Unit,
) {
    composable<Account.RecommendSettings.Blocklist> {
        BlocklistSettingsScreen(nlpContent)
    }
    composable<Account.RecommendSettings.Aigc> {
        AigcSettingsScreen()
    }
    composable<Account.RecommendSettings.Preferences> {
        RecommendationPreferencesScreen()
    }
    composable<Account.RecommendSettings.BlockedFeedHistory> {
        BlockedFeedHistoryScreen()
    }
    composable<Account.AppearanceSettings> { entry ->
        val args = entry.toRoute<Account.AppearanceSettings>()
        AppearanceSettingsScreen(
            setting = args.setting,
            onExit = reloadPreferences,
        )
    }
    composable<Account.RecommendSettings> { entry ->
        val args = entry.toRoute<Account.RecommendSettings>()
        ContentFilterSettingsScreen(args.setting)
    }
    composable<Account.IdentityManagement> {
        IdentityManagementScreen()
    }
    composable<Account.SystemAndUpdateSettings> { entry ->
        SystemAndUpdateSettingsScreen(
            setting = entry.toRoute<Account.SystemAndUpdateSettings>().setting,
        )
    }
    composable<Account.ReadingSettings> {
        ReadingSettingsScreen()
    }
    composable<Account.SettingsSearch> {
        SettingsSearchScreen()
    }
    composable<Account.OpenSourceLicenses> {
        OpenSourceLicensesScreen()
    }
    composable<Account.PrivacyPolicy> {
        PrivacyPolicyScreen()
    }
    composable<Account.DeveloperSettings> {
        DeveloperSettingsScreen()
    }
    composable<Account.DeveloperSettings.ColorScheme> {
        ColorSchemeScreen()
    }
}
