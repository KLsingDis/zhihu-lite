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

package com.github.zly2006.zhihu.viewmodel.filter

import com.github.zly2006.zhihu.data.AdvertisementFeed
import com.github.zly2006.zhihu.data.CommonFeed
import com.github.zly2006.zhihu.data.DataHolder
import com.github.zly2006.zhihu.data.Feed
import com.github.zly2006.zhihu.data.FeedDisplayItem
import com.github.zly2006.zhihu.data.HotListFeed
import com.github.zly2006.zhihu.data.Person
import com.github.zly2006.zhihu.data.toFeedDisplayItemNavDestinationJson
import com.github.zly2006.zhihu.navigation.Pin
import com.github.zly2006.zhihu.platform.MapSettingsStore
import kotlinx.serialization.json.buildJsonObject
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertSame
import kotlin.test.assertTrue

class ContentTypeFilterTest {
    @Test
    fun readsContentTypeSettingsFromStore() {
        val settings = MapSettingsStore(
            mutableMapOf(
                HIDE_VIDEO_CONTENT_PREFERENCE_KEY to true,
                HIDE_PIN_CONTENT_PREFERENCE_KEY to true,
                HIDE_HOT_LIST_PREFERENCE_KEY to true,
                HIDE_PAID_CONTENT_PREFERENCE_KEY to true,
                HIDE_ADVERTISEMENT_PREFERENCE_KEY to true,
            ),
        ).toContentTypeFilterSettings()

        assertTrue(settings.hideVideoContent)
        assertTrue(settings.hidePinContent)
        assertTrue(settings.hideHotList)
        assertTrue(settings.hidePaidContent)
        assertTrue(settings.hideAdvertisement)
        assertTrue(settings.isEnabled)
    }

    @Test
    fun feedFilterSettingsCarriesContentTypeSettings() {
        val settings = MapSettingsStore(mutableMapOf(HIDE_VIDEO_CONTENT_PREFERENCE_KEY to true))
            .toFeedFilterSettings()

        assertTrue(settings.contentTypeFilter.hideVideoContent)
    }

    @Test
    fun allSwitchesOffHideNothing() {
        val items = listOf(advertisementItem(), hotListItem(), videoItem(), pinItem(), articleItem())

        val visible = filterHiddenContentTypes(items, ContentTypeFilterSettings())

        assertSame(items, visible)
        assertEquals(items.size, visible.size)
    }

    @Test
    fun hidesAdvertisementCardsOnlyWhenEnabled() {
        val item = advertisementItem()

        assertNull(ContentTypeFilterSettings().hiddenCategoryOf(item))
        assertEquals(
            FeedContentCategory.ADVERTISEMENT,
            ContentTypeFilterSettings(hideAdvertisement = true).hiddenCategoryOf(item),
        )
    }

    @Test
    fun hidesHotListCardsOnlyWhenEnabled() {
        val item = hotListItem()

        assertNull(ContentTypeFilterSettings().hiddenCategoryOf(item))
        assertEquals(
            FeedContentCategory.HOT_LIST,
            ContentTypeFilterSettings(hideHotList = true).hiddenCategoryOf(item),
        )
    }

    @Test
    fun hidesVideoTargetsOnlyWhenEnabled() {
        val item = videoItem()

        assertNull(ContentTypeFilterSettings().hiddenCategoryOf(item))
        assertEquals(
            FeedContentCategory.VIDEO,
            ContentTypeFilterSettings(hideVideoContent = true).hiddenCategoryOf(item),
        )
    }

    @Test
    fun hidesPinsByFeedTargetOrNavigationDestination() {
        val byTarget = pinItem()
        val byDestination = FeedDisplayItem(
            title = "想法",
            summary = null,
            details = "",
            feed = null,
            navDestinationJson = Pin(id = 9L).toFeedDisplayItemNavDestinationJson(),
        )
        val settings = ContentTypeFilterSettings(hidePinContent = true)

        assertEquals(FeedContentCategory.PIN, settings.hiddenCategoryOf(byTarget))
        assertEquals(FeedContentCategory.PIN, settings.hiddenCategoryOf(byDestination))
        assertNull(settings.hiddenCategoryOf(articleItem()))
    }

    @Test
    fun hidesPaidContentOnlyWhenRawFlagIsAvailable() {
        val settings = ContentTypeFilterSettings(hidePaidContent = true)
        val item = articleItem()

        assertNull(settings.hiddenCategoryOf(item))
        assertEquals(FeedContentCategory.PAID, settings.hiddenCategoryOf(item, article(paid = true)))
        assertNull(settings.hiddenCategoryOf(item, article(paid = false)))
    }

    @Test
    fun mapsLocalRecommendationPrefixes() {
        val settings = ContentTypeFilterSettings(hideVideoContent = true)

        assertEquals(FeedContentCategory.VIDEO, settings.hiddenLocalContentCategory(ContentType.VIDEO))
        assertNull(settings.hiddenLocalContentCategory(ContentType.PIN))
        assertNull(settings.hiddenLocalContentCategory(ContentType.ANSWER))
        assertNull(settings.hiddenLocalContentCategory(null))
    }

    @Test
    fun filterHiddenContentTypesRemovesOnlyEnabledCategories() {
        val visible = filterHiddenContentTypes(
            listOf(advertisementItem(), videoItem(), articleItem()),
            ContentTypeFilterSettings(hideAdvertisement = true),
        )

        assertEquals(listOf("视频", "文章"), visible.map { it.title })
    }

    private fun advertisementItem(): FeedDisplayItem = FeedDisplayItem(
        title = "广告",
        summary = null,
        details = "",
        feed = AdvertisementFeed(ad = AdvertisementFeed.Ad()),
    )

    private fun hotListItem(): FeedDisplayItem = FeedDisplayItem(
        title = "热榜",
        summary = null,
        details = "",
        feed = HotListFeed(id = "hot", detailText = "", target = Feed.PinTarget(id = 1, url = "", author = person())),
    )

    private fun videoItem(): FeedDisplayItem = FeedDisplayItem(
        title = "视频",
        summary = null,
        details = "",
        feed = CommonFeed(
            target = Feed.VideoTarget(
                id = 2,
                author = person(),
                commentCount = 0,
                title = "视频",
                description = "",
                excerpt = "",
            ),
        ),
    )

    private fun pinItem(): FeedDisplayItem = FeedDisplayItem(
        title = "想法",
        summary = null,
        details = "",
        feed = CommonFeed(target = Feed.PinTarget(id = 3, url = "", author = person())),
    )

    private fun articleItem(): FeedDisplayItem = FeedDisplayItem(
        title = "文章",
        summary = null,
        details = "",
        feed = CommonFeed(target = Feed.ArticleTarget(id = 4, url = "", author = person(), title = "文章")),
    )

    private fun article(paid: Boolean): DataHolder.Article = DataHolder.Article(
        id = 4L,
        author = DataHolder.Author(
            avatarUrl = "",
            gender = 0,
            headline = "",
            id = "author-id",
            isAdvertiser = false,
            isOrg = false,
            name = "作者",
            type = "people",
            url = "",
            urlToken = "author",
            userType = "people",
        ),
        canComment = DataHolder.CanComment(status = true, reason = ""),
        title = "文章",
        content = "正文",
        excerpt = "",
        type = "article",
        created = 1L,
        updated = 1L,
        url = "https://zhuanlan.zhihu.com/p/4",
        voteupCount = 0,
        paidInfo = if (paid) buildJsonObject { } else null,
    )

    private fun person(): Person = Person(
        id = "author",
        url = "https://api.zhihu.com/people/author",
        userType = "people",
        name = "作者",
        headline = "",
        avatarUrl = "",
        followersCount = 0,
        isFollowing = false,
    )
}
