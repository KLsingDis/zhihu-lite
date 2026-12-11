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
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PagerState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.navigation.NavBackStackEntry
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import androidx.navigation.toRoute
import com.github.zly2006.zhihu.filter.ContentOpenFrom
import com.github.zly2006.zhihu.navigation.Account
import com.github.zly2006.zhihu.navigation.Article
import com.github.zly2006.zhihu.navigation.CollectionContent
import com.github.zly2006.zhihu.navigation.Collections
import com.github.zly2006.zhihu.navigation.Daily
import com.github.zly2006.zhihu.navigation.Follow
import com.github.zly2006.zhihu.navigation.Home
import com.github.zly2006.zhihu.navigation.HotList
import com.github.zly2006.zhihu.navigation.MainTabs
import com.github.zly2006.zhihu.navigation.MyCollections
import com.github.zly2006.zhihu.navigation.NavDestination
import com.github.zly2006.zhihu.navigation.Notification
import com.github.zly2006.zhihu.navigation.OnlineHistory
import com.github.zly2006.zhihu.navigation.Person
import com.github.zly2006.zhihu.navigation.Pin
import com.github.zly2006.zhihu.navigation.Question
import com.github.zly2006.zhihu.navigation.Search
import com.github.zly2006.zhihu.navigation.TopLevelDestination
import com.github.zly2006.zhihu.navigation.Topic
import com.github.zly2006.zhihu.ui.components.AppNavigationItem
import com.github.zly2006.zhihu.ui.components.NoOpPagerNestedScrollConnection
import com.github.zly2006.zhihu.ui.icons.AppIcons
import com.github.zly2006.zhihu.ui.icons.Bookmarks
import com.github.zly2006.zhihu.ui.icons.Group
import com.github.zly2006.zhihu.ui.icons.History
import com.github.zly2006.zhihu.ui.icons.Home
import com.github.zly2006.zhihu.ui.icons.ManageAccounts
import com.github.zly2006.zhihu.ui.icons.Newspaper
import com.github.zly2006.zhihu.ui.icons.Whatshot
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
import kotlin.reflect.KClass

internal sealed class MainTabPage(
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
internal fun mainNavigationItems(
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

/**
 * 渲染可配置底部导航主壳内的页面。
 *
 * 每个页面都接收主壳给出的 [innerPadding]，保证系统栏、底部栏和子页面之间的留白一致。
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
internal fun MainTabsPager(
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
        beyondViewportPageCount = crossfadeMachine.beyondViewportPageCount,
        userScrollEnabled = !crossfadeMachine.isFading,
        pageNestedScrollConnection = NoOpPagerNestedScrollConnection,
    ) { pageIndex ->
        val page = pages.getOrNull(pageIndex) ?: return@HorizontalPager
        Box(
            Modifier
                .fillMaxSize()
                .graphicsLayer {
                    if (crossfadeMachine.current != null) {
                        alpha = crossfadeMachine.alphaFor(pageIndex)
                        translationX = -(pageIndex - pagerState.currentPage - pagerState.currentPageOffsetFraction) * size.width
                    } else {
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
internal fun MyCollectionsTopLevelPage(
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

internal val TopLevelDestination.openFrom: String?
    get() = when (this) {
        Home -> ContentOpenFrom.HOME_FEED
        OnlineHistory -> ContentOpenFrom.HISTORY
        else -> null
    }

internal fun NavBackStackEntry?.hasRoute(cls: KClass<out NavDestination>): Boolean {
    val dest = this?.destination ?: return false
    return dest.hierarchy.any { it.hasRoute(cls) }
}

internal fun NavBackStackEntry?.readingDestinationOrNull(): NavDestination? = when {
    this?.destination?.hasRoute<Article>() == true -> runCatching { toRoute<Article>() }.getOrNull()
    this?.destination?.hasRoute<Pin>() == true -> runCatching { toRoute<Pin>() }.getOrNull()
    this?.destination?.hasRoute<Question>() == true -> runCatching { toRoute<Question>() }.getOrNull()
    else -> null
}

internal fun NavDestination.isDirectDetailReadingDestination(): Boolean = when (this) {
    is Article, is Pin -> true
    else -> false
}

internal fun NavDestination.isAccountDetailDestination(): Boolean = when (this) {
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

internal fun NavBackStackEntry?.isListPaneDestination(): Boolean = when {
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

internal fun NavGraphBuilder.accountSettings(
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
