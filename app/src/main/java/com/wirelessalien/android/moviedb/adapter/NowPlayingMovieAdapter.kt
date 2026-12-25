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
package com.wirelessalien.android.moviedb.adapter

import android.content.Intent
import android.icu.text.DateFormat
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.core.content.ContextCompat
import androidx.core.content.res.ResourcesCompat
import androidx.fragment.app.FragmentActivity
import androidx.preference.PreferenceManager
import androidx.recyclerview.widget.RecyclerView
import com.google.android.material.color.MaterialColors
import com.squareup.picasso.Picasso
import com.wirelessalien.android.moviedb.R
import com.wirelessalien.android.moviedb.activity.DetailActivity
import com.wirelessalien.android.moviedb.databinding.HomeCardOneBinding
import com.wirelessalien.android.moviedb.fragment.ShowDetailsBottomSheet
import com.wirelessalien.android.moviedb.helper.MediaBadgeHelper
import com.wirelessalien.android.moviedb.helper.MovieDatabaseHelper
import org.json.JSONException
import org.json.JSONObject
import java.text.ParseException
import java.text.SimpleDateFormat
import java.util.Locale

class NowPlayingMovieAdapter(private val mShowArrayList: ArrayList<JSONObject>?) :
    RecyclerView.Adapter<NowPlayingMovieAdapter.ShowItemViewHolder>() {

    private var statusLoadRequested = false

    private fun ensureSavedStatusLoaded(context: android.content.Context) {
        if (!MediaBadgeHelper.isSavedStatusLoaded() && !statusLoadRequested) {
            statusLoadRequested = true
            MediaBadgeHelper.refreshSavedStatusAsync(context) {
                notifyDataSetChanged()
            }
        }
    }

    fun refreshSavedStatus(context: android.content.Context) {
        MediaBadgeHelper.refreshSavedStatusAsync(context) {
            notifyDataSetChanged()
        }
    }

    override fun getItemCount(): Int {
        return mShowArrayList?.size ?: 0
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ShowItemViewHolder {
        val binding = HomeCardOneBinding.inflate(LayoutInflater.from(parent.context), parent, false)
        return ShowItemViewHolder(binding)
    }

    override fun onBindViewHolder(holder: ShowItemViewHolder, position: Int) {
        val showData = mShowArrayList?.get(position) ?: return
        val context = holder.binding.root.context

        try {
            val defaultSharedPreferences = PreferenceManager.getDefaultSharedPreferences(context)
            val loadHDImage = defaultSharedPreferences.getBoolean(HD_IMAGE_SIZE, false)
            val imageSize = if (loadHDImage) "w780" else "w500"
            if (showData.getString(KEY_POSTER) == "null") {
                val outlineColor = MaterialColors.getColor(
                    context,
                    com.google.android.material.R.attr.colorOutline,
                    ContextCompat.getColor(context, R.color.md_theme_outline)
                )
                holder.binding.image.setBackgroundColor(outlineColor)
            } else {
                Picasso.get().load("https://image.tmdb.org/t/p/$imageSize" + showData.getString(KEY_POSTER)).into(holder.binding.image)
            }

            val name = if (showData.has(KEY_TITLE)) showData.getString(KEY_TITLE) else showData.getString(KEY_NAME)
            holder.binding.title.text = name

            ensureSavedStatusLoaded(context)
            val statusMap = MediaBadgeHelper.getCachedSavedStatus()
            val isMovieFlag = if (showData.has(KEY_NAME)) 0 else 1
            val savedInfo = statusMap["${showData.optInt(KEY_ID)}_$isMovieFlag"]

            if (savedInfo != null) {
                val style = MediaBadgeHelper.getCategoryBadgeStyle(context, savedInfo.category)
                MediaBadgeHelper.applyStatusPillText(
                    holder.binding.categoryColor,
                    style.bgColor,
                    style.fgColor,
                    style.label
                )
            } else {
                holder.binding.categoryColor.visibility = View.GONE
            }

            val personalRating = savedInfo?.personalRating?.takeIf { !it.isNaN() && it > 0.0 }
            val tmdbRating = showData.optDouble(KEY_RATING, Double.NaN).let {
                if (it.isNaN()) showData.optString(KEY_RATING).toDoubleOrNull() else it
            }
            val displayRating = personalRating ?: tmdbRating
            val isPersonal = personalRating != null
            MediaBadgeHelper.applyRatingPillText(
                context,
                holder.binding.ratingText,
                displayRating,
                isPersonal
            )

            holder.binding.typeIcon.visibility = View.VISIBLE
            holder.binding.typeIcon.setImageResource(
                if (showData.has(KEY_NAME)) R.drawable.ic_tv_show else R.drawable.ic_movie
            )

            var dateString = if (showData.has(KEY_DATE_MOVIE)) showData.getString(KEY_DATE_MOVIE) else showData.getString(KEY_DATE_SERIES)
            val originalFormat = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
            try {
                val date = originalFormat.parse(dateString)
                val localFormat = DateFormat.getDateInstance(DateFormat.DEFAULT, Locale.getDefault())
                dateString = localFormat.format(date)
            } catch (e: ParseException) {
                e.printStackTrace()
            }
            holder.binding.date.text = dateString
        } catch (e: JSONException) {
            e.printStackTrace()
        }

        holder.binding.root.setOnClickListener { view: View ->
            val intent = Intent(view.context, DetailActivity::class.java)
            intent.putExtra("movieObject", showData.toString())
            if (showData.has(KEY_NAME)) {
                intent.putExtra("isMovie", false)
            }
            view.context.startActivity(intent)
        }

        holder.binding.root.setOnLongClickListener { view: View ->
            val isMovie = !showData.has(KEY_NAME) // If KEY_NAME exists, it's a TV show
            val bottomSheet = ShowDetailsBottomSheet.newInstance(showData.toString(), isMovie)
            val activity = view.context as? FragmentActivity
            activity?.supportFragmentManager?.let { fragmentManager ->
                bottomSheet.show(fragmentManager, ShowDetailsBottomSheet.TAG)
            }
            true
        }
    }

    override fun getItemId(position: Int): Long {
        return position.toLong()
    }

    class ShowItemViewHolder(val binding: HomeCardOneBinding) : RecyclerView.ViewHolder(binding.root)

    companion object {
        const val KEY_ID = "id"
        const val KEY_IMAGE = "backdrop_path"
        const val KEY_POSTER = "poster_path"
        const val KEY_TITLE = "title"
        const val KEY_NAME = "name"
        const val KEY_DESCRIPTION = "overview"
        const val KEY_RATING = "vote_average"
        const val KEY_DATE_MOVIE = "release_date"
        const val KEY_DATE_SERIES = "first_air_date"
        private const val HD_IMAGE_SIZE = "key_hq_images"
    }
}