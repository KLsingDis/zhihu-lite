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

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query

@Dao
interface RecommendationPreferenceDao {
    @Query("SELECT * FROM ${RecommendationPreference.TABLE_NAME} ORDER BY createdAt DESC")
    suspend fun getAll(): List<RecommendationPreference>

    @Query(
        "SELECT * FROM ${RecommendationPreference.TABLE_NAME} " +
            "WHERE targetType = :targetType AND targetId = :targetId LIMIT 1",
    )
    suspend fun find(
        targetType: String,
        targetId: String,
    ): RecommendationPreference?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(record: RecommendationPreference): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(records: List<RecommendationPreference>)

    @Query("DELETE FROM ${RecommendationPreference.TABLE_NAME} WHERE targetType = :targetType AND targetId = :targetId")
    suspend fun deleteByTarget(
        targetType: String,
        targetId: String,
    )

    @Query("DELETE FROM ${RecommendationPreference.TABLE_NAME}")
    suspend fun clearAll()

    @Query("SELECT COUNT(*) FROM ${RecommendationPreference.TABLE_NAME}")
    suspend fun count(): Int

    /** 超过上限时丢掉最老的记录，避免兴趣画像无限增长。 */
    @Query(
        """
        DELETE FROM ${RecommendationPreference.TABLE_NAME}
        WHERE id NOT IN (
            SELECT id FROM ${RecommendationPreference.TABLE_NAME}
            ORDER BY createdAt DESC
            LIMIT :limit
        )
        """,
    )
    suspend fun maintainLimit(limit: Int = RecommendationPreference.MAX_RECORDS)
}
