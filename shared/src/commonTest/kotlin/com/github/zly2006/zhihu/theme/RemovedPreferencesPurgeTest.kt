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

package com.github.zly2006.zhihu.theme

import com.github.zly2006.zhihu.platform.MapSettingsStore
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class RemovedPreferencesPurgeTest {
    @Test
    fun purgesRemovedKeysButKeepsLiveSettings() {
        val store = MapSettingsStore()
        store.putString("githubToken", "secret")
        store.putString("aigcVoteClientId", "client-id")
        store.putString("aigcVoteServerUrl", "https://example.invalid")
        store.putBoolean("enableAigcMarking", true)
        store.putBoolean("checkNightlyUpdates", true)
        store.putBoolean("use_custom_nav_host", true)
        store.putBoolean("enable_predictive_back", true)
        store.putBoolean("allowCrashReport", true)
        store.putString("crashReportInstallId", "install-id")
        store.putString("themeMode", "DARK")

        purgeRemovedPreferences(store)

        assertNull(store.getStringOrNull("githubToken"))
        assertNull(store.getStringOrNull("aigcVoteClientId"))
        assertNull(store.getStringOrNull("aigcVoteServerUrl"))
        assertNull(store.getStringOrNull("crashReportInstallId"))
        assertEquals(false, store.getBoolean("enableAigcMarking", false))
        assertEquals(false, store.getBoolean("checkNightlyUpdates", false))
        assertEquals(false, store.getBoolean("use_custom_nav_host", false))
        assertEquals(false, store.getBoolean("enable_predictive_back", false))
        assertEquals(false, store.getBoolean("allowCrashReport", false))
        assertEquals("DARK", store.getString("themeMode", "SYSTEM"))
    }
}
