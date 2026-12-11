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

import com.github.zly2006.zhihu.navigation.Article
import com.github.zly2006.zhihu.navigation.ArticleType
import com.github.zly2006.zhihu.navigation.NavDestination
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class AnswerSwitchNavigationDispatchTest {
    private val target = Article(id = 102L, type = ArticleType.Answer)

    @Test
    fun replaceCurrentWinsOverPopAndPush() {
        val replaced = mutableListOf<NavDestination>()
        val navigated = mutableListOf<NavDestination>()
        var popped = false

        dispatchAnswerSwitchNavigation(
            target = target,
            currentIsAnswerRoute = true,
            replaceCurrent = { replaced += it },
            popCurrent = { popped = true },
            navigate = { navigated += it },
        )

        assertEquals(listOf<NavDestination>(target), replaced)
        assertFalse(popped)
        assertTrue(navigated.isEmpty())
    }

    @Test
    fun fallsBackToPopThenPushWithoutPlatformReplace() {
        val navigated = mutableListOf<NavDestination>()
        var popped = false

        dispatchAnswerSwitchNavigation(
            target = target,
            currentIsAnswerRoute = true,
            replaceCurrent = null,
            popCurrent = { popped = true },
            navigate = { navigated += it },
        )

        assertTrue(popped)
        assertEquals(listOf<NavDestination>(target), navigated)
    }

    @Test
    fun doesNotPopWhenCurrentTopIsNotAnAnswerRoute() {
        val replaced = mutableListOf<NavDestination>()
        val navigated = mutableListOf<NavDestination>()
        var popped = false

        dispatchAnswerSwitchNavigation(
            target = target,
            currentIsAnswerRoute = false,
            replaceCurrent = { replaced += it },
            popCurrent = { popped = true },
            navigate = { navigated += it },
        )

        assertFalse(popped)
        assertTrue(replaced.isEmpty())
        assertEquals(listOf<NavDestination>(target), navigated)
    }
}
