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

import android.content.Context
import android.graphics.drawable.ColorDrawable
import android.widget.ImageView
import androidx.core.content.ContextCompat
import com.google.android.material.color.MaterialColors
import com.squareup.picasso.Picasso
import com.wirelessalien.android.moviedb.R

object PosterImageHelper {

    fun isValidPosterPath(posterPath: String?): Boolean {
        return !posterPath.isNullOrBlank() && posterPath != "null"
    }

    fun loadPoster(
        context: Context,
        imageView: ImageView,
        posterPath: String?,
        imageSize: String
    ) {
        Picasso.get().cancelRequest(imageView)

        val outlineColor = MaterialColors.getColor(
            context,
            com.google.android.material.R.attr.colorOutline,
            ContextCompat.getColor(context, R.color.md_theme_outline)
        )

        if (!isValidPosterPath(posterPath)) {
            imageView.setImageDrawable(null)
            imageView.setBackgroundColor(outlineColor)
            return
        }

        val surfaceColor = MaterialColors.getColor(
            context,
            com.google.android.material.R.attr.colorSurfaceVariant,
            ContextCompat.getColor(context, R.color.md_theme_surface)
        )
        // Clear any recycled placeholder background color before loading the new poster.
        imageView.background = null
        Picasso.get()
            .load("https://image.tmdb.org/t/p/$imageSize$posterPath")
            .placeholder(ColorDrawable(surfaceColor))
            .error(ColorDrawable(outlineColor))
            .into(imageView)
    }
}
