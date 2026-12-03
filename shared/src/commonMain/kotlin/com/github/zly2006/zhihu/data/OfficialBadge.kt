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

package com.github.zly2006.zhihu.data

import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

@Serializable
data class OfficialBadge(
    val title: String,
    val description: String,
    val iconUrl: String = "",
    val nightIconUrl: String = "",
    val url: String = "",
    val type: String = "",
    val detailType: String = "",
) {
    val isGenericCertification: Boolean
        get() = title == "认证"

    val isUsefulInList: Boolean
        get() = !isGenericCertification
}

fun DataHolder.BadgeV2?.officialBadge(): OfficialBadge? {
    this ?: return null
    val details = officialBadgeDetails()
    val primary = details.firstOrNull { it.type != "identity" && it.iconUrl.isNotBlank() }
        ?: details.firstOrNull { it.iconUrl.isNotBlank() }
        ?: return null

    return primary
        .copy(
            iconUrl = icon.ifBlank { primary.iconUrl },
            nightIconUrl = nightIcon.ifBlank { primary.nightIconUrl },
        )
}

fun DataHolder.BadgeV2?.officialBadgeDetails(): List<OfficialBadge> {
    this ?: return emptyList()
    val details = detailBadges
        ?.mapNotNull(DataHolder.BadgeV2.Badge::asOfficialBadge)
        .orEmpty()
    if (details.isNotEmpty()) return details
    return mergedBadges
        ?.mapNotNull(DataHolder.BadgeV2.Badge::asOfficialBadge)
        .orEmpty()
}

private fun DataHolder.BadgeV2.Badge.asOfficialBadge(): OfficialBadge? {
    if (badgeStatus != null && badgeStatus != "passed") return null
    val title = title.takeIf { it.isNotBlank() } ?: return null
    val description = description.takeIf { it.isNotBlank() } ?: title
    return OfficialBadge(
        title = title,
        description = description,
        iconUrl = icon,
        nightIconUrl = nightIcon,
        url = url,
        type = type,
        detailType = detailType,
    )
}

/**
 * 路由参数承载：navigation-compose 2.9.2 生成 route pattern 时只认基本类型 / String / 枚举，
 * `composable<Article>` 注册期遇到自定义类字段直接抛 IllegalArgumentException（整页白屏崩溃）。
 * 因此 [OfficialBadge] 以 JSON 字符串进出路由（见 `Article.authorBadgeJson`），不走自定义 NavType：
 * 自定义 NavType 需在注册与导航两侧都注入 typeMap，可空自定义类型的匹配语义库内未承诺。
 */
private val badgeRouteJson = Json {
    ignoreUnknownKeys = true
}

fun OfficialBadge.toRouteJson(): String = badgeRouteJson.encodeToString(this)

fun String?.toOfficialBadgeOrNull(): OfficialBadge? =
    this?.let { runCatching { badgeRouteJson.decodeFromString<OfficialBadge>(it) }.getOrNull() }
