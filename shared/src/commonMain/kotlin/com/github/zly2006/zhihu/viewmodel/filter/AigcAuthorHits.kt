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

import com.github.zly2006.zhihu.platform.SettingsStore
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

/**
 * 作者维度的 AIGC 命中聚合。
 *
 * 单条命中可能是误伤，同一作者反复命中才更像批量生产；
 * 这里只记「这个作者有哪些内容被判过命中」，不存正文，控制体积与隐私面。
 * 达到 [HITS_FOR_PENALTY] 条后，该作者的其它内容在降权模式下一起后移。
 */
data class AigcAuthorHitIndex(
    val hits: Map<String, Set<String>> = emptyMap(),
) {
    val isEmpty: Boolean get() = hits.isEmpty()

    fun hitCount(authorId: String?): Int = if (authorId.isNullOrBlank()) 0 else hits[authorId]?.size ?: 0

    fun isPenalized(authorId: String?): Boolean = hitCount(authorId) >= HITS_FOR_PENALTY

    fun withHit(authorId: String, contentKey: String): AigcAuthorHitIndex {
        if (authorId.isBlank() || contentKey.isBlank()) return this
        val existing = hits[authorId].orEmpty()
        if (contentKey in existing) return this
        // 保留最近命中的若干条即可；超过上限后丢弃最旧的 key，避免作者记录无限增长。
        val updatedKeys = (existing + contentKey)
            .toList()
            .takeLast(MAX_CONTENT_KEYS_PER_AUTHOR)
            .toSet()
        val updated = LinkedHashMap(hits)
        updated[authorId] = updatedKeys
        val trimmed = if (updated.size <= MAX_AUTHORS) {
            updated
        } else {
            updated.entries
                .toList()
                .takeLast(MAX_AUTHORS)
                .associateTo(LinkedHashMap()) { it.key to it.value }
        }
        return AigcAuthorHitIndex(trimmed)
    }

    fun toJson(): String = aigcHitJson.encodeToString(
        AigcAuthorHitsPayload(
            authors = hits.mapValues { (_, keys) -> keys.toList() },
        ),
    )

    companion object {
        const val PREFERENCE_KEY = "aigcAuthorHits"

        /** 同一作者累计多少条命中后开始降权。 */
        const val HITS_FOR_PENALTY = 2

        const val MAX_CONTENT_KEYS_PER_AUTHOR = 5
        const val MAX_AUTHORS = 200

        val EMPTY = AigcAuthorHitIndex()

        fun fromJson(raw: String?): AigcAuthorHitIndex {
            if (raw.isNullOrBlank()) return EMPTY
            return runCatching {
                val payload = aigcHitJson.decodeFromString<AigcAuthorHitsPayload>(raw)
                val hits = payload.authors
                    .filterKeys { it.isNotBlank() }
                    .mapValues { (_, keys) -> keys.filter { it.isNotBlank() }.toSet() }
                    .filterValues { it.isNotEmpty() }
                if (hits.isEmpty()) EMPTY else AigcAuthorHitIndex(hits)
            }.getOrDefault(EMPTY)
        }
    }
}

@Serializable
private data class AigcAuthorHitsPayload(
    val authors: Map<String, List<String>> = emptyMap(),
)

private val aigcHitJson = Json {
    ignoreUnknownKeys = true
    encodeDefaults = false
}

fun SettingsStore.loadAigcAuthorHitIndex(): AigcAuthorHitIndex =
    AigcAuthorHitIndex.fromJson(getStringOrNull(AigcAuthorHitIndex.PREFERENCE_KEY))

fun SettingsStore.saveAigcAuthorHitIndex(index: AigcAuthorHitIndex) {
    if (index.isEmpty) {
        remove(AigcAuthorHitIndex.PREFERENCE_KEY)
    } else {
        putString(AigcAuthorHitIndex.PREFERENCE_KEY, index.toJson())
    }
}
