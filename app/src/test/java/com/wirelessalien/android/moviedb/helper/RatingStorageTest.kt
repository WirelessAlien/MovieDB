/*
 *     This file is part of "ShowCase" formerly Movie DB. <https://github.com/WirelessAlien/MovieDB>
 *     forked from <https://notabug.org/nvb/MovieDB>
 *
 *     Copyright (C) 2024  WirelessAlien <https://github.com/WirelessAlien>
 *
 *     ShowCase is free software: you can redistribute it and/or modify
 *     it under the terms of the GNU General Public License as published by
 *     the Free Software Foundation, either version 3 of the License, or
 *     (at your option) any later version.
 *
 *     ShowCase is distributed in the hope that it will be useful,
 *     but WITHOUT ANY WARRANTY; without even the implied warranty of
 *     MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 *     GNU General Public License for more details.
 *
 *     You should have received a copy of the GNU General Public License
 *     along with "ShowCase".  If not, see <https://www.gnu.org/licenses/>.
 */

package com.wirelessalien.android.moviedb.helper

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Locale

class RatingStorageTest {

    @Test
    fun floatPrecisionDriftRoundsExactlyToInteger() {
        assertEquals(79, RatingStorage.toStoredInt(7.9f))
        assertEquals(71, RatingStorage.toStoredInt(7.1f))
        assertEquals(72, RatingStorage.toStoredInt(7.2f))
        assertEquals(73, RatingStorage.toStoredInt(7.3f))
        assertEquals(81, RatingStorage.toStoredInt(8.1f))
        assertEquals(99, RatingStorage.toStoredInt(9.9f))
        assertEquals(7.9, RatingStorage.toDisplayDouble(79), 0.0)
        assertEquals(7.9f, RatingStorage.toDisplayFloat(79), 0.0f)
    }

    @Test
    fun clampsOutOfRangeAndNonFiniteValues() {
        assertEquals(0, RatingStorage.toStoredInt(-1.5f))
        assertEquals(100, RatingStorage.toStoredInt(12.3f))
        assertEquals(0, RatingStorage.toStoredInt(Double.NaN))
        assertEquals(0, RatingStorage.toStoredInt(Double.POSITIVE_INFINITY))
    }

    @Test
    fun parseToStoredIntSupportsLegacyFloatsAndScaledInts() {
        assertEquals(79, RatingStorage.parseToStoredInt("7.9"))
        assertEquals(79, RatingStorage.parseToStoredInt("7.900000095367432"))
        assertEquals(79, RatingStorage.parseToStoredInt("7,9"))
        assertEquals(80, RatingStorage.parseToStoredInt("8"))
        assertEquals(5, RatingStorage.parseToStoredInt("0.5"))
        assertEquals(79, RatingStorage.parseToStoredInt("79"))
        assertEquals(75, RatingStorage.parseToStoredInt("75.0"))
        assertEquals(86, RatingStorage.parseToStoredInt("85.5"))
        assertEquals(100, RatingStorage.parseToStoredInt("10.0"))
        assertEquals(100, RatingStorage.parseToStoredInt("100"))
        assertEquals(100, RatingStorage.parseToStoredInt("100.0"))
        assertNull(RatingStorage.parseToStoredInt(""))
        assertNull(RatingStorage.parseToStoredInt("   "))
        assertNull(RatingStorage.parseToStoredInt("abc"))
        assertNull(RatingStorage.parseToStoredInt("-2"))
    }

    @Test
    fun csvFormattingUsesRootLocaleRegardlessOfDefaultLocale() {
        val original = Locale.getDefault()
        try {
            Locale.setDefault(Locale.GERMANY)
            assertEquals("7.9", RatingStorage.formatForCsv(79))
            assertEquals("0.5", RatingStorage.formatForCsv(5))
            assertEquals("8.4", RatingStorage.formatDoubleForCsv(8.42))
        } finally {
            Locale.setDefault(original)
        }
    }

    @Test
    fun posterPathValidationRejectsNullEmptyAndBlank() {
        assertFalse(PosterImageHelper.isValidPosterPath(null))
        assertFalse(PosterImageHelper.isValidPosterPath(""))
        assertFalse(PosterImageHelper.isValidPosterPath("   "))
        assertFalse(PosterImageHelper.isValidPosterPath("null"))
        assertTrue(PosterImageHelper.isValidPosterPath("/abc123.jpg"))
    }
}
