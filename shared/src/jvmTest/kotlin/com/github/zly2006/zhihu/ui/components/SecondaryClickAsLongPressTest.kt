/*
 * 知乎轻阅 - 基于 Zhihu++ 的二次开发版本。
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

package com.github.zly2006.zhihu.ui.components

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performMouseInput
import androidx.compose.ui.test.rightClick
import androidx.compose.ui.test.runComposeUiTest
import androidx.compose.ui.unit.dp
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

@OptIn(ExperimentalTestApi::class, ExperimentalFoundationApi::class)
class SecondaryClickAsLongPressTest {
    @Test
    fun rightClickTriggersLongPressWithoutBreakingPrimaryClick() = runComposeUiTest {
        var clicks = 0
        var longPresses = 0
        var lastPosition = Offset.Unspecified
        val recordSecondaryClick: (Offset) -> Unit = { offset ->
            lastPosition = offset
            longPresses++
        }

        setContent {
            Box(modifier = Modifier.testTag("secondary_click_target")) {
                Box(
                    modifier = Modifier
                        .size(120.dp)
                        .combinedClickable(
                            onClick = { clicks++ },
                            onLongClick = { longPresses += 100 },
                        ).secondaryClickAsLongPress(recordSecondaryClick),
                )
            }
        }

        onNodeWithTag("secondary_click_target").performMouseInput { rightClick() }
        waitForIdle()
        assertEquals(1, longPresses, "右键必须触发一次长按回调")
        assertEquals(0, clicks, "右键不能同时触发主键点击")
        assertTrue(lastPosition.x > 0f && lastPosition.y > 0f, "长按回调需要拿到点击位置")

        onNodeWithTag("secondary_click_target").performClick()
        waitForIdle()
        assertEquals(1, clicks, "左键点击保持原有行为")
        assertEquals(1, longPresses)
    }
}
