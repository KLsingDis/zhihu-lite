/*
 * 这也 - 基于 Zhihu++ 的二次开发版本。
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

import com.github.zly2006.zhihu.navigation.Pin
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.delay
import kotlinx.coroutines.runBlocking
import kotlin.test.Test
import kotlin.test.assertEquals

class ContentDetailCacheTest {
    /**
     * 点击预取与文章页同时请求同一内容时只能发一次网络；否则预取反而增加流量。
     */
    @Test
    fun concurrentMissesShareOneFetch() = runBlocking {
        var fetchCount = 0
        val destination = Pin(id = 987_654_321L)

        val jobs = (1..3).map {
            async {
                ContentDetailCache.getOrFetch(destination) {
                    fetchCount++
                    delay(100)
                    null
                }
            }
        }
        val results = jobs.awaitAll()

        assertEquals(1, fetchCount)
        assertEquals(3, results.size)
    }
}
