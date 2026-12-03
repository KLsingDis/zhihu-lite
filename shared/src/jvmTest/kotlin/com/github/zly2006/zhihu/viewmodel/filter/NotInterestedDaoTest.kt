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

import kotlinx.coroutines.test.runTest
import kotlin.io.path.createTempDirectory
import kotlin.test.Test
import kotlin.test.assertEquals

class NotInterestedDaoTest {
    @Test
    fun replacesRecordWithSameTarget() = runTest {
        val database = openDatabase()
        val dao = database.notInterestedDao()

        dao.insert(record("answer:1", createdAt = 1L))
        dao.insert(record("answer:1", createdAt = 2L, label = "新标签"))

        val records = dao.getAll()
        assertEquals(1, records.size)
        assertEquals(2L, records.single().createdAt)
        assertEquals("新标签", records.single().label)
        database.close()
    }

    @Test
    fun deletesByTargetAndClearsAll() = runTest {
        val database = openDatabase()
        val dao = database.notInterestedDao()
        dao.insert(record("answer:1", NotInterestedRecord.TARGET_CONTENT))
        dao.insert(record("author-1", NotInterestedRecord.TARGET_AUTHOR))

        dao.deleteByTarget(NotInterestedRecord.TARGET_CONTENT, "answer:1")
        assertEquals(
            listOf(NotInterestedRecord.TARGET_AUTHOR),
            dao.getAll().map { it.targetType },
        )

        dao.clearAll()
        assertEquals(0, dao.count())
        database.close()
    }

    @Test
    fun maintainLimitKeepsNewestRecords() = runTest {
        val database = openDatabase()
        val dao = database.notInterestedDao()
        repeat(5) { index ->
            dao.insert(record("answer:$index", createdAt = index.toLong()))
        }

        dao.maintainLimit(limit = 3)

        assertEquals(listOf("answer:4", "answer:3", "answer:2"), dao.getAll().map { it.targetId })
        database.close()
    }

    private fun record(
        targetId: String,
        targetType: String = NotInterestedRecord.TARGET_CONTENT,
        createdAt: Long = 1L,
        label: String = "",
    ): NotInterestedRecord = NotInterestedRecord(
        targetType = targetType,
        targetId = targetId,
        label = label,
        createdAt = createdAt,
    )

    private fun openDatabase(): ContentFilterDatabase = getContentFilterDatabase(
        createTempDirectory("not-interested-room")
            .resolve("not-interested.db")
            .toFile(),
    )
}
