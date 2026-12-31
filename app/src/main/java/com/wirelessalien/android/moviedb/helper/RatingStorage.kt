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

import java.util.Locale
import kotlin.math.roundToInt

/**
 * Converts user ratings between the UI 0.0..10.0 scale (0.1 step)
 * and the exact SQLite INTEGER 0..100 representation (#179).
 */
object RatingStorage {
    const val MIN_RATING_INT = 0
    const val MAX_RATING_INT = 100
    const val SCALE = 10.0

    fun toStoredInt(rating: Float): Int {
        return toStoredInt(rating.toDouble())
    }

    fun toStoredInt(rating: Double): Int {
        if (!rating.isFinite()) return MIN_RATING_INT
        return (rating * SCALE).roundToInt().coerceIn(MIN_RATING_INT, MAX_RATING_INT)
    }

    fun toDisplayDouble(stored: Int): Double {
        return stored / SCALE
    }

    fun toDisplayFloat(stored: Int): Float {
        return toDisplayDouble(stored).toFloat()
    }

    /**
     * Parses either a legacy 0..10 rating (e.g. "7.9", "7.900000095367432", "8")
     * or an integer 11..100 scaled rating (e.g. "79", "100") into a 0..100 integer.
     * Integers in 0..10 are interpreted on the 0..10 scale to match CSV import headers.
     */
    fun parseToStoredInt(raw: String?): Int? {
        if (raw.isNullOrBlank()) return null
        val normalized = raw.trim().replace(',', '.')
        val num = normalized.toDoubleOrNull() ?: return null
        if (!num.isFinite() || num < 0.0) return null
        return if (normalized.contains('.') || num <= 10.0) {
            toStoredInt(num)
        } else {
            num.roundToInt().coerceIn(MIN_RATING_INT, MAX_RATING_INT)
        }
    }

    fun formatForCsv(stored: Int): String {
        return formatDoubleForCsv(toDisplayDouble(stored))
    }

    fun formatDoubleForCsv(value: Double): String {
        return String.format(Locale.ROOT, "%.1f", value)
    }
}
