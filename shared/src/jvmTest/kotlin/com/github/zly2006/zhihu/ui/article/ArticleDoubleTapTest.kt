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

package com.github.zly2006.zhihu.ui.article

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class ArticleDoubleTapTest {
    @Test
    fun defaultsToVoteUpOnlyAndParsesAllOptions() {
        assertEquals(ArticleDoubleTapAction.VoteUpOnly, ArticleDoubleTapAction.fromPreference(null))
        assertEquals(ArticleDoubleTapAction.VoteUpOnly, ArticleDoubleTapAction.fromPreference("unknown"))
        ArticleDoubleTapAction.entries.forEach { action ->
            assertEquals(action, ArticleDoubleTapAction.fromPreference(action.preferenceValue))
        }
    }

    @Test
    fun doubleTapRespectsChildConsumptionSelectionCooldownAndSegmentHighlight() {
        assertTrue(
            shouldTriggerBodyDoubleTap(
                isChildConsumed = false,
                isLongPressOrDrag = false,
                nowMs = 1000L,
                lastSelectionCooldownUntilMs = 900L,
                segmentHighlightTappedRecently = false,
            ),
        )
        assertFalse(
            shouldTriggerBodyDoubleTap(
                isChildConsumed = true,
                isLongPressOrDrag = false,
                nowMs = 1000L,
                lastSelectionCooldownUntilMs = 0L,
                segmentHighlightTappedRecently = false,
            ),
        )
        assertFalse(
            shouldTriggerBodyDoubleTap(
                isChildConsumed = false,
                isLongPressOrDrag = false,
                nowMs = 1000L,
                lastSelectionCooldownUntilMs = 1200L,
                segmentHighlightTappedRecently = false,
            ),
        )
        assertFalse(
            shouldTriggerBodyDoubleTap(
                isChildConsumed = false,
                isLongPressOrDrag = false,
                nowMs = 1000L,
                lastSelectionCooldownUntilMs = 0L,
                segmentHighlightTappedRecently = true,
            ),
        )
    }
}
