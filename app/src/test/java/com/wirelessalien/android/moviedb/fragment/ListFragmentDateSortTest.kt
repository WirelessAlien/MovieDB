package com.wirelessalien.android.moviedb.fragment

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class ListFragmentDateSortTest {

    private val isoFormat = SimpleDateFormat("yyyy-MM-dd", Locale.US).apply { isLenient = false }

    private fun formatted(date: Date?): String? = date?.let { isoFormat.format(it) }

    @Test
    fun sortsIssue202FullIsoDatesDescending() {
        val dates = listOf("2026-10-15", "2026-09-17", "2026-10-20")
        val sorted = dates.sortedByDescending {
            ListFragment.parseSortableDate(it) ?: Date(Long.MIN_VALUE)
        }
        assertEquals(listOf("2026-10-20", "2026-10-15", "2026-09-17"), sorted)
    }

    @Test
    fun parsesLegacyFullDates() {
        assertEquals("2026-10-20", formatted(ListFragment.parseSortableDate("20-10-2026")))
        assertEquals("2026-09-17", formatted(ListFragment.parseSortableDate("17-09-2026")))
    }

    @Test
    fun sortsIssue208MixedFullAndPartialDatesDescending() {
        val inputs = listOf(
            "2024-00-00",
            "2004-00-00",
            "2025-08-00",
            "2025-00-00",
            "2025-08-07",
            "2019-00-00",
            "2023-00-00",
            "2022-00-00",
            "2015-00-00",
            "00-08-2025",
            "00-00-2024"
        )
        val sorted = inputs.sortedByDescending {
            ListFragment.parseSortableDate(it) ?: Date(Long.MIN_VALUE)
        }
        assertEquals(
            listOf(
                "2025-08-07",
                "2025-08-00",
                "00-08-2025",
                "2025-00-00",
                "2024-00-00",
                "00-00-2024",
                "2023-00-00",
                "2022-00-00",
                "2019-00-00",
                "2015-00-00",
                "2004-00-00"
            ),
            sorted
        )
    }

    @Test
    fun normalizesPartialDatesToFirstDayOfMonthOrYear() {
        assertEquals("2025-08-01", formatted(ListFragment.parseSortableDate("2025-08-00")))
        assertEquals("2025-08-01", formatted(ListFragment.parseSortableDate("00-08-2025")))
        assertEquals("2025-01-01", formatted(ListFragment.parseSortableDate("2025-00-00")))
        assertEquals("2024-01-01", formatted(ListFragment.parseSortableDate("00-00-2024")))
    }

    @Test
    fun returnsNullForBlankAndInvalidDates() {
        assertNull(ListFragment.parseSortableDate(null))
        assertNull(ListFragment.parseSortableDate(""))
        assertNull(ListFragment.parseSortableDate("   "))
        assertNull(ListFragment.parseSortableDate("2025-13-00"))
        assertNull(ListFragment.parseSortableDate("00-13-2025"))
        assertNull(ListFragment.parseSortableDate("2025-02-30"))
        assertNull(ListFragment.parseSortableDate("not-a-date"))
    }
}
