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
import com.github.zly2006.zhihu.data.DataHolder
import com.github.zly2006.zhihu.data.Feed
import com.github.zly2006.zhihu.data.FeedDisplayItem
import com.github.zly2006.zhihu.data.HotListFeed
import com.github.zly2006.zhihu.data.navDestination
import com.github.zly2006.zhihu.data.target
import com.github.zly2006.zhihu.navigation.Pin
import com.github.zly2006.zhihu.platform.SettingsStore

const val HIDE_VIDEO_CONTENT_PREFERENCE_KEY = "hideVideoContent"
const val HIDE_PIN_CONTENT_PREFERENCE_KEY = "hidePinContent"
const val HIDE_HOT_LIST_PREFERENCE_KEY = "hideHotList"
const val HIDE_PAID_CONTENT_PREFERENCE_KEY = "hidePaidContent"
const val HIDE_ADVERTISEMENT_PREFERENCE_KEY = "hideAdvertisement"

/**
 * 内容类型开关能单独隐藏的类别。
 * [blockReason] 同时用于设置页说明和「屏蔽记录」里的原因，改动文案时两处一起变。
 */
enum class FeedContentCategory(
    val label: String,
) {
    VIDEO("视频"),
    PIN("想法"),
    HOT_LIST("热榜"),
    PAID("盐选"),
    ADVERTISEMENT("广告"),
    ;

    val blockReason: String
        get() = "内容类型过滤：$label"
}

/**
 * 视频/想法/热榜/盐选/广告的独立开关。
 *
 * 全部默认关闭，保证老用户升级后首页内容与升级前一致；关闭某一类后，首页各推荐来源、
 * 关注/热榜/搜索等列表和本地推荐都不再出现该类内容。
 */
data class ContentTypeFilterSettings(
    val hideVideoContent: Boolean = false,
    val hidePinContent: Boolean = false,
    val hideHotList: Boolean = false,
    val hidePaidContent: Boolean = false,
    val hideAdvertisement: Boolean = false,
) {
    val isEnabled: Boolean
        get() = hideVideoContent || hidePinContent || hideHotList || hidePaidContent || hideAdvertisement

    /**
     * 按 Feed 卡片本身的信息判断类别。盐选需要 [raw] 已抓取，抓取失败时按未命中处理，
     * 避免把普通内容误判成付费内容。
     */
    fun hiddenCategoryOf(
        item: FeedDisplayItem,
        raw: DataHolder.Content? = item.raw,
    ): FeedContentCategory? = when {
        hideAdvertisement && item.feed is AdvertisementFeed -> FeedContentCategory.ADVERTISEMENT
        hideHotList && item.feed is HotListFeed -> FeedContentCategory.HOT_LIST
        hideVideoContent && item.feed?.target is Feed.VideoTarget -> FeedContentCategory.VIDEO
        hidePinContent && (item.feed?.target is Feed.PinTarget || item.navDestination is Pin) -> FeedContentCategory.PIN
        hidePaidContent && raw.hasPaidInfo() -> FeedContentCategory.PAID
        else -> null
    }

    /**
     * 本地推荐只保留了内容 ID，没有 Feed 卡片，因此直接按 `video:123` / `pin:123` 的类型前缀判断。
     */
    fun hiddenLocalContentCategory(contentType: String?): FeedContentCategory? = when {
        hideVideoContent && contentType == ContentType.VIDEO -> FeedContentCategory.VIDEO
        hidePinContent && contentType == ContentType.PIN -> FeedContentCategory.PIN
        else -> null
    }
}

fun SettingsStore.toContentTypeFilterSettings(): ContentTypeFilterSettings = ContentTypeFilterSettings(
    hideVideoContent = getBoolean(HIDE_VIDEO_CONTENT_PREFERENCE_KEY, false),
    hidePinContent = getBoolean(HIDE_PIN_CONTENT_PREFERENCE_KEY, false),
    hideHotList = getBoolean(HIDE_HOT_LIST_PREFERENCE_KEY, false),
    hidePaidContent = getBoolean(HIDE_PAID_CONTENT_PREFERENCE_KEY, false),
    hideAdvertisement = getBoolean(HIDE_ADVERTISEMENT_PREFERENCE_KEY, false),
)

/**
 * 列表页统一的类型过滤入口。首页的屏蔽记录由 FeedDisplayFilterPipeline 负责写入，
 * 普通列表只做剔除，避免每次刷新都重复记录同一批内容。
 */
fun filterHiddenContentTypes(
    items: List<FeedDisplayItem>,
    settings: ContentTypeFilterSettings,
): List<FeedDisplayItem> {
    if (!settings.isEnabled) return items
    return items.filter { item -> settings.hiddenCategoryOf(item) == null }
}

private fun DataHolder.Content?.hasPaidInfo(): Boolean = when (this) {
    is DataHolder.Answer -> paidInfo != null
    is DataHolder.Article -> paidInfo != null
    else -> false
}
