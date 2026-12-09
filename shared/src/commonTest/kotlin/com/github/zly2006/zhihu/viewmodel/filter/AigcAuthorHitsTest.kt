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

import com.github.zly2006.zhihu.platform.MapSettingsStore
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class AigcAuthorHitsTest {
    @Test
    fun jsonRoundTripKeepsHits() {
        val original = AigcAuthorHitIndex.EMPTY
            .withHit("author-a", "answer:1")
            .withHit("author-a", "answer:2")
            .withHit("author-b", "article:9")

        val restored = AigcAuthorHitIndex.fromJson(original.toJson())

        assertEquals(original.hits, restored.hits)
        assertEquals(2, restored.hitCount("author-a"))
    }

    @Test
    fun duplicateKeyDoesNotDoubleCount() {
        val index = AigcAuthorHitIndex.EMPTY
            .withHit("author-a", "answer:1")
            .withHit("author-a", "answer:1")

        assertEquals(1, index.hitCount("author-a"))
    }

    @Test
    fun penaltyStartsAtThreshold() {
        val one = AigcAuthorHitIndex.EMPTY.withHit("author-a", "answer:1")
        val two = one.withHit("author-a", "answer:2")

        assertFalse(one.isPenalized("author-a"))
        assertTrue(two.isPenalized("author-a"))
        assertFalse(two.isPenalized("author-b"))
        assertFalse(two.isPenalized(null))
    }

    @Test
    fun blankAuthorOrContentIsIgnored() {
        val index = AigcAuthorHitIndex.EMPTY
            .withHit("", "answer:1")
            .withHit("author-a", "  ")

        assertTrue(index.isEmpty)
        assertEquals(0, index.hitCount("author-a"))
    }

    @Test
    fun perAuthorKeysAreCapped() {
        var index = AigcAuthorHitIndex.EMPTY
        repeat(AigcAuthorHitIndex.MAX_CONTENT_KEYS_PER_AUTHOR + 3) { i ->
            index = index.withHit("author-a", "answer:$i")
        }

        assertEquals(AigcAuthorHitIndex.MAX_CONTENT_KEYS_PER_AUTHOR, index.hitCount("author-a"))
        assertEquals((AigcAuthorHitIndex.MAX_CONTENT_KEYS_PER_AUTHOR + 2).toString(), index.hits["author-a"]?.last()?.substringAfter(':'))
    }

    @Test
    fun authorCountIsCapped() {
        var index = AigcAuthorHitIndex.EMPTY
        repeat(AigcAuthorHitIndex.MAX_AUTHORS + 5) { i ->
            index = index.withHit("author-$i", "answer:1")
        }

        assertEquals(AigcAuthorHitIndex.MAX_AUTHORS, index.hits.size)
        assertTrue(index.hits.containsKey("author-${AigcAuthorHitIndex.MAX_AUTHORS + 4}"))
        assertFalse(index.hits.containsKey("author-0"))
    }

    @Test
    fun malformedJsonFallsBackToEmpty() {
        assertEquals(AigcAuthorHitIndex.EMPTY, AigcAuthorHitIndex.fromJson("{not json"))
        assertEquals(AigcAuthorHitIndex.EMPTY, AigcAuthorHitIndex.fromJson(null))
        assertEquals(AigcAuthorHitIndex.EMPTY, AigcAuthorHitIndex.fromJson(""))
    }

    @Test
    fun settingsStorePersistsAndClears() {
        val store = MapSettingsStore()

        assertTrue(store.loadAigcAuthorHitIndex().isEmpty)
        store.saveAigcAuthorHitIndex(AigcAuthorHitIndex.EMPTY.withHit("author-a", "answer:1"))
        assertEquals(1, store.loadAigcAuthorHitIndex().hitCount("author-a"))

        store.saveAigcAuthorHitIndex(AigcAuthorHitIndex.EMPTY)
        assertNull(store.getStringOrNull(AigcAuthorHitIndex.PREFERENCE_KEY))
    }
}
