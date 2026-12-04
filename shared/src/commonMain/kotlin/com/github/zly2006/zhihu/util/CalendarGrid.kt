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

package com.github.zly2006.zhihu.util

import kotlinx.datetime.LocalDate
import kotlinx.datetime.YearMonth

/**
 * 日期选择器日历网格（E14-d2 自建，plan §六 T4）：周一开头，前导/尾随补 null，固定 7 列。
 * 纯逻辑，单测见 commonTest `CalendarGridTest`。
 */
fun calendarGrid(month: YearMonth): List<List<LocalDate?>> {
    // DayOfWeek.MONDAY.ordinal == 0：周一开头时前导空格数即星期序号。
    val leading = month.firstDay.dayOfWeek.ordinal
    val cells = List<LocalDate?>(leading) { null } + month.days.toList()
    val trailing = (7 - cells.size % 7) % 7
    return (cells + List<LocalDate?>(trailing) { null }).chunked(7)
}

/** 日期选择结果格式化为 yyyyMMdd，与 [formatDailyDate] / DailyViewModel.loadDate 的键一致。 */
fun formatDailyDateSelection(date: LocalDate): String =
    date.year.toString().padStart(4, '0') +
        date.monthNumber.twoDigitString() +
        date.dayOfMonth.twoDigitString()
