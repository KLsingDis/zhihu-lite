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

package com.github.zly2006.zhihu.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.github.zly2006.zhihu.theme.AppTokens
import com.github.zly2006.zhihu.ui.icons.AppIcons
import com.github.zly2006.zhihu.ui.icons.KeyboardArrowLeft
import com.github.zly2006.zhihu.ui.icons.KeyboardArrowRight
import com.github.zly2006.zhihu.ui.primitives.Icon
import com.github.zly2006.zhihu.ui.primitives.Surface
import com.github.zly2006.zhihu.ui.primitives.Text
import com.github.zly2006.zhihu.util.calendarGrid
import kotlinx.datetime.LocalDate
import kotlinx.datetime.YearMonth
import kotlinx.datetime.minusMonth
import kotlinx.datetime.plusMonth

/**
 * 「这也」日期选择对话框（E14-d2 自建，plan §六 T4）：foundation Dialog + primitives 纸面。
 *
 * 周一开头的月历网格，纯逻辑在 [calendarGrid]（commonTest 有单测）；选中态本地持有，
 * 点「确认」才经 [onConfirm] 交回调用方，取消/点外关闭不产生副作用。
 * 外观走弹层统一口径：extraLarge 圆角、surfaceContainerHigh 纸面、4dp 真实阴影。
 */
@Composable
fun AppDatePickerDialog(
    initialDate: LocalDate,
    onDismissRequest: () -> Unit,
    onConfirm: (LocalDate) -> Unit,
    modifier: Modifier = Modifier,
) {
    Dialog(onDismissRequest = onDismissRequest) {
        var displayedMonth by remember {
            mutableStateOf(YearMonth(initialDate.year, initialDate.monthNumber))
        }
        var selectedDate by remember { mutableStateOf(initialDate) }
        Surface(
            modifier = modifier
                .fillMaxWidth()
                .padding(16.dp),
            shape = AppTokens.shapes.extraLarge,
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
            shadowElevation = 4.dp,
        ) {
            Column(Modifier.padding(16.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    AppIconButton(onClick = { displayedMonth = displayedMonth.minusMonth() }) {
                        Icon(AppIcons.KeyboardArrowLeft, contentDescription = "上个月")
                    }
                    Text(
                        "${displayedMonth.year} 年 ${displayedMonth.firstDay.monthNumber} 月",
                        modifier = Modifier.weight(1f),
                        style = MaterialTheme.typography.titleMedium,
                        textAlign = TextAlign.Center,
                    )
                    AppIconButton(onClick = { displayedMonth = displayedMonth.plusMonth() }) {
                        Icon(AppIcons.KeyboardArrowRight, contentDescription = "下个月")
                    }
                }
                Row(Modifier.fillMaxWidth()) {
                    listOf("一", "二", "三", "四", "五", "六", "日").forEach { label ->
                        Box(Modifier.weight(1f), contentAlignment = Alignment.Center) {
                            Text(
                                label,
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
                val weeks = remember(displayedMonth) { calendarGrid(displayedMonth) }
                weeks.forEach { week ->
                    Row(Modifier.fillMaxWidth()) {
                        week.forEach { day ->
                            Box(
                                Modifier
                                    .weight(1f)
                                    .height(40.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                if (day != null) {
                                    val selected = day == selectedDate
                                    Surface(
                                        onClick = { selectedDate = day },
                                        modifier = Modifier.size(40.dp),
                                        shape = AppTokens.pill,
                                        color = if (selected) {
                                            MaterialTheme.colorScheme.primary
                                        } else {
                                            Color.Transparent
                                        },
                                        contentColor = if (selected) {
                                            MaterialTheme.colorScheme.onPrimary
                                        } else {
                                            MaterialTheme.colorScheme.onSurface
                                        },
                                    ) {
                                        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                            Text(day.dayOfMonth.toString(), style = MaterialTheme.typography.bodyMedium)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                    AppTextButton(onClick = onDismissRequest) { Text("取消") }
                    Spacer(Modifier.width(8.dp))
                    AppTextButton(onClick = { onConfirm(selectedDate) }) { Text("确认") }
                }
            }
        }
    }
}
