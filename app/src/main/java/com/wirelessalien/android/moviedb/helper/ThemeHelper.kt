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

import android.app.Activity
import android.content.Context
import android.content.res.Configuration
import android.graphics.Color
import androidx.core.graphics.ColorUtils
import androidx.preference.PreferenceManager
import com.wirelessalien.android.moviedb.R

object ThemeHelper {

    const val AMOLED_THEME_PREFERENCE = "key_amoled_theme"

    fun isDarkTheme(context: Context): Boolean {
        return (context.resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK) == Configuration.UI_MODE_NIGHT_YES
    }

    fun applyAmoledTheme(activity: Activity) {
        val preferences = PreferenceManager.getDefaultSharedPreferences(activity)
        if (preferences.getBoolean(AMOLED_THEME_PREFERENCE, false) && isDarkTheme(activity)) {
            activity.setTheme(R.style.AppTheme_Amoled)
        }
    }

    /**
     * Clamps a palette swatch lightness so dynamic backgrounds stay muted and meet
     * high contrast (>= 7.0:1) against dark-theme white or light-theme black text.
     */
    fun adjustBackgroundForTheme(color: Int, isDarkTheme: Boolean, fallback: Int): Int {
        if (color == Color.TRANSPARENT) return fallback
        val opaqueColor = ColorUtils.setAlphaComponent(color, 255)
        val hsl = FloatArray(3)
        ColorUtils.colorToHSL(opaqueColor, hsl)
        val targetForeground = if (isDarkTheme) Color.WHITE else Color.BLACK
        val minContrast = 7.0
        if (isDarkTheme) {
            if (hsl[2] > 0.35f) hsl[2] = 0.35f
            var candidate = ColorUtils.HSLToColor(hsl)
            while (hsl[2] > 0f && ColorUtils.calculateContrast(targetForeground, candidate) < minContrast) {
                hsl[2] = (hsl[2] - 0.02f).coerceAtLeast(0f)
                candidate = ColorUtils.HSLToColor(hsl)
            }
            return candidate
        } else {
            if (hsl[2] < 0.72f) hsl[2] = 0.72f
            var candidate = ColorUtils.HSLToColor(hsl)
            while (hsl[2] < 1f && ColorUtils.calculateContrast(targetForeground, candidate) < minContrast) {
                hsl[2] = (hsl[2] + 0.02f).coerceAtMost(1f)
                candidate = ColorUtils.HSLToColor(hsl)
            }
            return candidate
        }
    }

    fun contrastingContentColor(backgroundColor: Int): Int {
        val opaqueBg = ColorUtils.setAlphaComponent(backgroundColor, 255)
        val whiteContrast = ColorUtils.calculateContrast(Color.WHITE, opaqueBg)
        val blackContrast = ColorUtils.calculateContrast(Color.BLACK, opaqueBg)
        return if (whiteContrast >= blackContrast) Color.WHITE else Color.BLACK
    }
}
