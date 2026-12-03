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

import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.isSecondaryPressed
import androidx.compose.ui.input.pointer.pointerInput

/**
 * 平板外接鼠标 / 桌面端：右键按下等价于长按。
 *
 * 只接管次键按下，主键点击、拖拽与滚动保持 Compose 原行为；把本修饰符放在
 * `combinedClickable` 之后，右键就能打开同一套长按菜单。Android 接鼠标同样生效。
 */
fun Modifier.secondaryClickAsLongPress(onLongPress: (Offset) -> Unit): Modifier = pointerInput(onLongPress) {
    awaitPointerEventScope {
        while (true) {
            val event = awaitPointerEvent(PointerEventPass.Main)
            if (event.type != PointerEventType.Press || !event.buttons.isSecondaryPressed) continue
            val change = event.changes.firstOrNull { it.pressed && !it.isConsumed } ?: continue
            change.consume()
            onLongPress(change.position)
        }
    }
}
