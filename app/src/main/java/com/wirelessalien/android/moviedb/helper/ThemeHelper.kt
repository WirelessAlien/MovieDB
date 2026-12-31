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
     * Clamps a palette swatch lightness so dynamic backgrounds stay readable
     * under dark-theme light foregrounds or light-theme dark foregrounds.
     */
    fun adjustBackgroundForTheme(color: Int, isDarkTheme: Boolean, fallback: Int): Int {
        if (color == Color.TRANSPARENT) return fallback
        val opaqueColor = ColorUtils.setAlphaComponent(color, 255)
        val hsl = FloatArray(3)
        ColorUtils.colorToHSL(opaqueColor, hsl)
        if (isDarkTheme && hsl[2] > 0.35f) {
            hsl[2] = 0.35f
        } else if (!isDarkTheme && hsl[2] < 0.72f) {
            hsl[2] = 0.72f
        }
        return ColorUtils.HSLToColor(hsl)
    }

    fun contrastingContentColor(backgroundColor: Int): Int {
        val opaqueBg = ColorUtils.setAlphaComponent(backgroundColor, 255)
        val whiteContrast = ColorUtils.calculateContrast(Color.WHITE, opaqueBg)
        val blackContrast = ColorUtils.calculateContrast(Color.BLACK, opaqueBg)
        return if (whiteContrast >= blackContrast) Color.WHITE else Color.BLACK
    }
}
