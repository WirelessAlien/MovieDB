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
import android.content.res.ColorStateList
import android.graphics.Color
import android.view.View
import android.widget.ImageView
import android.widget.TextView
import androidx.appcompat.content.res.AppCompatResources
import androidx.core.view.ViewCompat
import androidx.core.widget.ImageViewCompat
import com.google.android.material.color.MaterialColors
import com.wirelessalien.android.moviedb.R
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.Locale

object MediaBadgeHelper {

    @Volatile
    private var cachedStatusMap: Map<String, MovieDatabaseHelper.SavedStatusInfo>? = null
    private val cacheScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    fun getCachedSavedStatus(): Map<String, MovieDatabaseHelper.SavedStatusInfo> {
        return cachedStatusMap ?: emptyMap()
    }

    fun isSavedStatusLoaded(): Boolean = cachedStatusMap != null

    fun refreshSavedStatusAsync(context: Context, onLoaded: () -> Unit = {}) {
        val appContext = context.applicationContext
        cacheScope.launch {
            val loaded = try {
                MovieDatabaseHelper(appContext).use { it.getAllSavedStatusMap() }
            } catch (e: Exception) {
                emptyMap()
            }
            cachedStatusMap = loaded
            withContext(Dispatchers.Main) {
                onLoaded()
            }
        }
    }

    data class CategoryBadgeStyle(
        val label: String,
        val iconRes: Int,
        val bgColor: Int,
        val fgColor: Int
    )

    fun getCategoryBadgeStyle(context: Context, category: Int): CategoryBadgeStyle {
        return when (category) {
            MovieDatabaseHelper.CATEGORY_WATCHED -> CategoryBadgeStyle(
                label = context.getString(R.string.watched),
                iconRes = R.drawable.ic_check,
                bgColor = MaterialColors.getColor(
                    context, com.google.android.material.R.attr.colorPrimaryContainer, Color.DKGRAY
                ),
                fgColor = MaterialColors.getColor(
                    context, com.google.android.material.R.attr.colorOnPrimaryContainer, Color.WHITE
                )
            )

            MovieDatabaseHelper.CATEGORY_WATCHING -> CategoryBadgeStyle(
                label = context.getString(R.string.watching),
                iconRes = R.drawable.ic_dot,
                bgColor = MaterialColors.getColor(
                    context, com.google.android.material.R.attr.colorTertiaryContainer, Color.DKGRAY
                ),
                fgColor = MaterialColors.getColor(
                    context, com.google.android.material.R.attr.colorOnTertiaryContainer, Color.WHITE
                )
            )

            MovieDatabaseHelper.CATEGORY_PLAN_TO_WATCH -> CategoryBadgeStyle(
                label = context.getString(R.string.plan_to_watch),
                iconRes = R.drawable.ic_bookmark_border,
                bgColor = MaterialColors.getColor(
                    context, com.google.android.material.R.attr.colorSecondaryContainer, Color.DKGRAY
                ),
                fgColor = MaterialColors.getColor(
                    context, com.google.android.material.R.attr.colorOnSecondaryContainer, Color.WHITE
                )
            )

            MovieDatabaseHelper.CATEGORY_ON_HOLD -> CategoryBadgeStyle(
                label = context.getString(R.string.on_hold),
                iconRes = R.drawable.ic_pause,
                bgColor = MaterialColors.getColor(
                    context, com.google.android.material.R.attr.colorSurfaceContainerHighest, Color.DKGRAY
                ),
                fgColor = MaterialColors.getColor(
                    context, com.google.android.material.R.attr.colorOnSurfaceVariant, Color.WHITE
                )
            )

            MovieDatabaseHelper.CATEGORY_DROPPED -> CategoryBadgeStyle(
                label = context.getString(R.string.dropped),
                iconRes = R.drawable.ic_close,
                bgColor = MaterialColors.getColor(
                    context, com.google.android.material.R.attr.colorErrorContainer, Color.DKGRAY
                ),
                fgColor = MaterialColors.getColor(
                    context, com.google.android.material.R.attr.colorOnErrorContainer, Color.WHITE
                )
            )

            else -> CategoryBadgeStyle(
                label = context.getString(R.string.unknown),
                iconRes = R.drawable.ic_dot,
                bgColor = MaterialColors.getColor(
                    context, com.google.android.material.R.attr.colorSurfaceVariant, Color.DKGRAY
                ),
                fgColor = MaterialColors.getColor(
                    context, com.google.android.material.R.attr.colorOnSurfaceVariant, Color.WHITE
                )
            )
        }
    }

    fun formatRating(rating: Double): String {
        return if (rating % 1.0 == 0.0) {
            String.format(Locale.getDefault(), "%.0f", rating)
        } else {
            String.format(Locale.getDefault(), "%.1f", rating)
        }
    }

    fun applyStatusPillView(
        container: View,
        iconView: ImageView,
        textView: TextView,
        style: CategoryBadgeStyle,
        text: String = style.label
    ) {
        container.visibility = View.VISIBLE
        ViewCompat.setBackgroundTintList(container, ColorStateList.valueOf(style.bgColor))
        iconView.setImageResource(style.iconRes)
        ImageViewCompat.setImageTintList(iconView, ColorStateList.valueOf(style.fgColor))
        textView.text = text
        textView.setTextColor(style.fgColor)
    }

    fun applyStatusPillText(
        textView: TextView,
        bgColor: Int,
        fgColor: Int,
        text: String
    ) {
        textView.visibility = View.VISIBLE
        textView.text = text
        textView.setTextColor(fgColor)
        textView.setBackgroundResource(R.drawable.bg_badge_pill)
        ViewCompat.setBackgroundTintList(textView, ColorStateList.valueOf(bgColor))
    }

    fun applyRatingBadgeView(
        context: Context,
        container: View,
        iconView: ImageView,
        textView: TextView,
        rating: Double?,
        isPersonal: Boolean
    ) {
        if (rating == null || rating.isNaN() || rating <= 0.0) {
            container.visibility = View.GONE
            return
        }
        val (bgColor, fgColor, starIcon) = ratingStyle(context, isPersonal)
        container.visibility = View.VISIBLE
        ViewCompat.setBackgroundTintList(container, ColorStateList.valueOf(bgColor))
        iconView.setImageResource(starIcon)
        ImageViewCompat.setImageTintList(iconView, ColorStateList.valueOf(fgColor))
        textView.text = formatRating(rating)
        textView.setTextColor(fgColor)
    }

    fun applyRatingPillText(
        context: Context,
        textView: TextView,
        rating: Double?,
        isPersonal: Boolean
    ) {
        if (rating == null || rating.isNaN() || rating <= 0.0) {
            textView.visibility = View.GONE
            return
        }
        val (bgColor, fgColor, starIcon) = ratingStyle(context, isPersonal)
        textView.visibility = View.VISIBLE
        textView.text = formatRating(rating)
        textView.setTextColor(fgColor)
        textView.setBackgroundResource(R.drawable.bg_badge_pill)
        ViewCompat.setBackgroundTintList(textView, ColorStateList.valueOf(bgColor))
        val icon = AppCompatResources.getDrawable(context, starIcon)?.mutate()
        val sizePx = (11 * context.resources.displayMetrics.density).toInt()
        icon?.setBounds(0, 0, sizePx, sizePx)
        icon?.setTint(fgColor)
        textView.compoundDrawablePadding = (2 * context.resources.displayMetrics.density).toInt()
        textView.setCompoundDrawablesRelative(icon, null, null, null)
    }

    private fun ratingStyle(context: Context, isPersonal: Boolean): Triple<Int, Int, Int> {
        val bgColor = if (isPersonal) {
            MaterialColors.getColor(
                context, androidx.appcompat.R.attr.colorPrimary, Color.DKGRAY
            )
        } else {
            MaterialColors.getColor(
                context, com.google.android.material.R.attr.colorSurfaceContainerHigh, Color.DKGRAY
            )
        }
        val fgColor = if (isPersonal) {
            MaterialColors.getColor(
                context, com.google.android.material.R.attr.colorOnPrimary, Color.WHITE
            )
        } else {
            MaterialColors.getColor(
                context, com.google.android.material.R.attr.colorOnSurfaceVariant, Color.WHITE
            )
        }
        val starIcon = if (isPersonal) R.drawable.ic_star else R.drawable.ic_star_border
        return Triple(bgColor, fgColor, starIcon)
    }
}
