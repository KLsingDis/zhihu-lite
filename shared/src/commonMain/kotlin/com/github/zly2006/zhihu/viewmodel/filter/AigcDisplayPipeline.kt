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

import com.github.zly2006.zhihu.data.AigcLevel
import com.github.zly2006.zhihu.data.FeedDisplayItem
import com.github.zly2006.zhihu.platform.SettingsStore

/**
 * 给一页列表套用端侧 AIGC 判定。
 *
 * 流程固定为：逐条打分 → 写回作者的命中聚合 → 按处理方式隐藏或稳定后移。
 * 判定结果回写到 [FeedDisplayItem.aigcVerdict]，卡片和详情页共用同一份结论；
 * 关闭开关时原样返回，保证「关闭后行为与上游一致」。
 */
fun applyAigcToFeedItems(
    items: List<FeedDisplayItem>,
    settings: AigcSettings,
    settingsStore: SettingsStore,
): List<FeedDisplayItem> {
    if (items.isEmpty() || !settings.enabled) return items

    val assessed = items.map { item ->
        val verdict = AigcScorer.assess(item.aigcAssessmentText(), settings.scoringConfig)
        if (verdict.isHit) item.copy(aigcVerdict = verdict) else item.copy(aigcVerdict = null)
    }

    val previous = settingsStore.loadAigcAuthorHitIndex()
    val updated = recordAigcAuthorHits(assessed, previous)
    if (updated != previous) {
        runCatching { settingsStore.saveAigcAuthorHitIndex(updated) }
    }

    return when (settings.action) {
        AigcAction.MARK -> assessed
        AigcAction.HIDE -> assessed.filter { (it.aigcVerdict?.level ?: AigcLevel.NONE) == AigcLevel.NONE }
        AigcAction.DEMOTE -> {
            val (neutral, demoted) = assessed.partition { !isAigcDemoted(it, updated) }
            neutral + demoted
        }
    }
}

/** 降权判定：本条自身命中，或作者累计命中达到阈值。 */
private fun isAigcDemoted(
    item: FeedDisplayItem,
    hits: AigcAuthorHitIndex,
): Boolean = item.aigcVerdict?.isHit == true || hits.isPenalized(item.aigcAuthorId())

private fun recordAigcAuthorHits(
    items: List<FeedDisplayItem>,
    index: AigcAuthorHitIndex,
): AigcAuthorHitIndex {
    var updated = index
    items.forEach { item ->
        if (item.aigcVerdict?.isHit != true) return@forEach
        val authorId = item.aigcAuthorId() ?: return@forEach
        val identity = item.resolveContentIdentity()
        updated = updated.withHit(authorId, "${identity.type}:${identity.id}")
    }
    return updated
}

/**
 * 卡片作者 ID。
 *
 * 复用「不感兴趣」已经处理过的 feed/raw 两条路径，避免两套作者解析在边界数据上分叉。
 */
internal fun FeedDisplayItem.aigcAuthorId(): String? = notInterestedAuthorId()
