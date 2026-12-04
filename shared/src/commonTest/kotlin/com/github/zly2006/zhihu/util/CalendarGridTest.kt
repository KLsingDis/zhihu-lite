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
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class CalendarGridTest {
    @Test
    fun december2026StartsOnTuesdayWithFiveWeeks() {
        val weeks = calendarGrid(YearMonth(2026, 12))
        assertEquals(5, weeks.size, "December 2026 should span 5 weeks")
        assertNull(weeks[0][0], "Monday leading cell should be null")
        assertEquals(LocalDate(2026, 12, 1), weeks[0][1], "Dec 1 2026 is a Tuesday")
        val days = weeks.flatten().filterNotNull()
        assertEquals(31, days.size, "December has 31 days")
        assertEquals(LocalDate(2026, 12, 31), days.last(), "Last day should be Dec 31")
    }

    @Test
    fun leapFebruary2024StartsOnThursdayWithFiveWeeks() {
        val weeks = calendarGrid(YearMonth(2024, 2))
        assertEquals(5, weeks.size, "February 2024 should span 5 weeks")
        assertEquals(3, weeks[0].count { it == null }, "Feb 1 2024 is a Thursday, 3 leading nulls")
        assertEquals(LocalDate(2024, 2, 1), weeks[0][3], "First day sits in Thursday column")
        val days = weeks.flatten().filterNotNull()
        assertEquals(29, days.size, "Leap February has 29 days")
        assertEquals(LocalDate(2024, 2, 29), days.last(), "Last day should be Feb 29")
    }

    @Test
    fun march2026StartsOnSundayWithSixWeeks() {
        val weeks = calendarGrid(YearMonth(2026, 3))
        assertEquals(6, weeks.size, "March 2026 should span 6 weeks")
        assertEquals(6, weeks[0].count { it == null }, "Mar 1 2026 is a Sunday, 6 leading nulls")
        assertEquals(LocalDate(2026, 3, 1), weeks[0][6], "First day sits in Sunday column")
        val days = weeks.flatten().filterNotNull()
        assertEquals(31, days.size, "March has 31 days")
        assertEquals(LocalDate(2026, 3, 31), weeks[5][1], "Mar 31 lands in second cell of last week")
        assertNull(weeks[5][2], "Trailing cells after Mar 31 should be null")
    }

    @Test
    fun everyWeekHasSevenColumns() {
        val weeks = calendarGrid(YearMonth(2026, 3))
        weeks.forEach { week ->
            assertEquals(7, week.size, "Every week row must have exactly 7 columns")
        }
    }

    @Test
    fun selectionFormatsToYyyyMmDd() {
        assertEquals("20260305", formatDailyDateSelection(LocalDate(2026, 3, 5)), "Single digit month and day pad to two")
        assertEquals("20261231", formatDailyDateSelection(LocalDate(2026, 12, 31)), "Two digit month and day stay as is")
        assertEquals("09990102", formatDailyDateSelection(LocalDate(999, 1, 2)), "Year pads to four digits")
    }
}
