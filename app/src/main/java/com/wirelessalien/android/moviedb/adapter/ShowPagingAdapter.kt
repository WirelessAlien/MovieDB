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

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.icu.text.DateFormat
import android.icu.text.SimpleDateFormat
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.core.content.ContextCompat
import androidx.core.content.res.ResourcesCompat
import androidx.fragment.app.FragmentActivity
import androidx.paging.PagingDataAdapter
import androidx.preference.PreferenceManager
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.RecyclerView
import com.google.android.material.color.MaterialColors
import com.squareup.picasso.Picasso
import com.wirelessalien.android.moviedb.R
import com.wirelessalien.android.moviedb.activity.DetailActivity
import com.wirelessalien.android.moviedb.databinding.ShowCardBinding
import com.wirelessalien.android.moviedb.databinding.ShowGridCardBinding
import com.wirelessalien.android.moviedb.fragment.ShowDetailsBottomSheet
import com.wirelessalien.android.moviedb.helper.MediaBadgeHelper
import com.wirelessalien.android.moviedb.helper.MovieDatabaseHelper
import com.wirelessalien.android.moviedb.tmdb.account.DeleteFromList
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import org.json.JSONException
import org.json.JSONObject
import java.text.ParseException
import java.util.Locale

class ShowPagingAdapter(
    private val genreList: HashMap<String, String?>,
    private val gridView: Boolean,
    private val showDeleteButton: Boolean
) : PagingDataAdapter<JSONObject, ShowPagingAdapter.ShowItemViewHolder>(DIFF_CALLBACK) {

    private var genreType: String? = null
    private var statusLoadRequested = false

    private fun ensureSavedStatusLoaded(context: Context) {
        if (!MediaBadgeHelper.isSavedStatusLoaded() && !statusLoadRequested) {
            statusLoadRequested = true
            MediaBadgeHelper.refreshSavedStatusAsync(context) {
                notifyDataSetChanged()
            }
        }
    }

    fun refreshSavedStatus(context: Context) {
        MediaBadgeHelper.refreshSavedStatusAsync(context) {
            notifyDataSetChanged()
        }
    }

    init {
        genreType = when (genreType) {
            null, "2" -> null
            "1" -> SectionsPagerAdapter.MOVIE
            else -> SectionsPagerAdapter.TV
        }
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ShowItemViewHolder {
        return if (gridView) {
            val gridBinding = ShowGridCardBinding.inflate(LayoutInflater.from(parent.context), parent, false)
            ShowItemViewHolder(null, gridBinding)
        } else {
            val binding = ShowCardBinding.inflate(LayoutInflater.from(parent.context), parent, false)
            ShowItemViewHolder(binding, null)
        }
    }

    override fun onBindViewHolder(holder: ShowItemViewHolder, position: Int) {
        val showData = getItem(position) ?: return
        val context = holder.showView.context

        try {
            val defaultSharedPreferences = PreferenceManager.getDefaultSharedPreferences(context)
            val loadHDImage = defaultSharedPreferences.getBoolean(HD_IMAGE_SIZE, false)
            val imageSize = if (loadHDImage) "w780" else "w500"
            
            Picasso.get().cancelRequest(holder.showImage)
            holder.showImage.setImageDrawable(null)

            if (showData.getString(KEY_POSTER) == "null") {
                holder.showImage.setBackgroundColor(
                    MaterialColors.getColor(
                        context,
                        com.google.android.material.R.attr.colorOutline,
                        ContextCompat.getColor(context, R.color.md_theme_outline)
                    )
                )
            } else {
                Picasso.get().load("https://image.tmdb.org/t/p/$imageSize" + showData.getString(KEY_POSTER))
                    .into(holder.showImage)
            }

            val name = if (showData.has(KEY_TITLE)) showData.getString(KEY_TITLE) else showData.getString(KEY_NAME)
            holder.showTitle.text = name

            ensureSavedStatusLoaded(context)
            val statusMap = MediaBadgeHelper.getCachedSavedStatus()
            val isMovieFlag = if (showData.has(KEY_NAME)) 0 else 1
            val savedInfo = statusMap["${showData.optInt(KEY_ID)}_$isMovieFlag"]
            val effectiveCategory: Int? = if (showData.has(KEY_CATEGORIES)) {
                showData.getInt(KEY_CATEGORIES)
            } else {
                savedInfo?.category
            }

            if (effectiveCategory != null) {
                val style = MediaBadgeHelper.getCategoryBadgeStyle(context, effectiveCategory)
                if (!gridView) {
                    holder.categoryColorView?.visibility = View.GONE
                    if (holder.statusBadge != null && holder.statusIcon != null && holder.statusText != null) {
                        MediaBadgeHelper.applyStatusPillView(
                            holder.statusBadge,
                            holder.statusIcon,
                            holder.statusText,
                            style
                        )
                    }
                } else {
                    holder.statusBadge?.visibility = View.GONE
                    holder.categoryColorView?.let {
                        MediaBadgeHelper.applyStatusPillText(it, style.bgColor, style.fgColor, style.label)
                    }
                }
            } else {
                holder.categoryColorView?.visibility = View.GONE
                holder.statusBadge?.visibility = View.GONE
            }

            var dateString = if (showData.has(KEY_DATE_MOVIE)) showData.getString(KEY_DATE_MOVIE) else showData.getString(KEY_DATE_SERIES)
            val originalFormat = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
            try {
                val date = originalFormat.parse(dateString)
                val localFormat = DateFormat.getDateInstance(DateFormat.DEFAULT, Locale.getDefault())
                dateString = localFormat.format(date)
            } catch (e: ParseException) {
                e.printStackTrace()
            }
            holder.showDate.text = dateString

            val accountRatingValue: Double? = if (showData.has(KEY_P_RATING)) {
                val accountRating = showData.optJSONObject(KEY_P_RATING)
                if (accountRating != null && accountRating.has("value")) {
                    accountRating.optDouble("value").takeIf { !it.isNaN() }
                } else null
            } else null

            val personalRating = (accountRatingValue ?: savedInfo?.personalRating)
                ?.takeIf { !it.isNaN() && it > 0.0 }
            val tmdbRating = showData.optDouble(KEY_RATING, Double.NaN).let {
                if (it.isNaN()) showData.optString(KEY_RATING).toDoubleOrNull() else it
            }
            val displayRating = personalRating ?: tmdbRating
            val isPersonal = personalRating != null

            if (!gridView) {
                holder.pRating?.visibility = View.GONE
                holder.showRating?.visibility = View.GONE
                if (holder.ratingBadge != null && holder.ratingBadgeIcon != null && holder.ratingBadgeText != null) {
                    MediaBadgeHelper.applyRatingBadgeView(
                        context,
                        holder.ratingBadge,
                        holder.ratingBadgeIcon,
                        holder.ratingBadgeText,
                        displayRating,
                        isPersonal
                    )
                }
                holder.showDescription?.text = showData.getString(KEY_DESCRIPTION)

                var genreIds = showData.getString(KEY_GENRES)
                genreIds = if (!genreIds.isNullOrEmpty() && genreIds.length > 2) {
                    genreIds.substring(1, genreIds.length - 1)
                } else {
                    ""
                }
                val genreArray = genreIds.split(",").dropLastWhile { it.isEmpty() }.toTypedArray()
                val sharedPreferences = context.getSharedPreferences("GenreList", Context.MODE_PRIVATE)
                val genreNames = StringBuilder()
                for (aGenreArray in genreArray) {
                    if (genreList[aGenreArray] != null) {
                        genreNames.append(", ").append(genreList[aGenreArray])
                    } else {
                        genreNames.append(", ").append(sharedPreferences.getString(aGenreArray, ""))
                    }
                }
                holder.showGenre?.text = if (genreNames.isNotEmpty()) genreNames.substring(2) else ""
            } else {
                holder.ratingBadge?.visibility = View.GONE
                if (showDeleteButton) {
                    holder.pRating?.visibility = View.GONE
                } else {
                    holder.pRating?.let {
                        MediaBadgeHelper.applyRatingPillText(context, it, displayRating, isPersonal)
                    }
                }
            }

        } catch (e: JSONException) {
            e.printStackTrace()
        }

        holder.itemView.setOnClickListener { view: View ->
            val intent = Intent(view.context, DetailActivity::class.java)
            intent.putExtra("movieObject", showData.toString())
            if (showData.has(KEY_NAME)) {
                intent.putExtra("isMovie", false)
            }
            view.context.startActivity(intent)
        }

        holder.itemView.setOnLongClickListener { view: View ->
            val isMovie = !showData.has(KEY_NAME)
            val bottomSheet = ShowDetailsBottomSheet.newInstance(showData.toString(), isMovie)
            val activity = view.context as? FragmentActivity
            activity?.supportFragmentManager?.let { fragmentManager ->
                bottomSheet.show(fragmentManager, ShowDetailsBottomSheet.TAG)
            }
            true
        }

        if (showDeleteButton) {
            holder.deleteButton.visibility = View.VISIBLE
            holder.deleteButton.setOnClickListener {
                val popup = android.widget.PopupMenu(context, holder.deleteButton)
                popup.menuInflater.inflate(R.menu.menu_list_item_actions, popup.menu)
                popup.setOnMenuItemClickListener { menuItem ->
                    when (menuItem.itemId) {
                        R.id.action_share -> {
                            try {
                                val mediaId = showData.getInt(KEY_ID)
                                val type = if (showData.has(KEY_TITLE)) "movie" else "tv"
                                val tmdbUrl = "https://www.themoviedb.org/$type/$mediaId"
                                val shareIntent = Intent(Intent.ACTION_SEND).apply {
                                    this.type = "text/plain"
                                    putExtra(Intent.EXTRA_TEXT, tmdbUrl)
                                }
                                context.startActivity(Intent.createChooser(shareIntent, context.getString(R.string.share_link_using)))
                            } catch (e: JSONException) {
                                e.printStackTrace()
                            }
                            true
                        }
                        R.id.action_remove -> {
                            val mediaId: Int
                            val type: String
                            try {
                                mediaId = showData.getInt(KEY_ID)
                                type = if (showData.has(KEY_TITLE)) "movie" else "tv"
                            } catch (e: JSONException) {
                                e.printStackTrace()
                                return@setOnMenuItemClickListener true
                            }
                            val dataList = getCurrentData()
                            val prefs = PreferenceManager.getDefaultSharedPreferences(context)
                            val listId = prefs.getInt("listId", 0)
                            val activity = context as Activity
                            val deleteThread = DeleteFromList(
                                mediaId,
                                listId,
                                type,
                                activity,
                                position,
                                dataList,
                                this
                            )
                            
                            val askConfirmation = prefs.getBoolean("confirm_removal_preference", true)
                            if (askConfirmation) {
                                val dialogView = LayoutInflater.from(context).inflate(R.layout.dialog_remove_confirmation, null)
                                val checkBox = dialogView.findViewById<com.google.android.material.checkbox.MaterialCheckBox>(R.id.dont_ask_again_checkbox)
                                
                                com.google.android.material.dialog.MaterialAlertDialogBuilder(context)
                                    .setTitle(R.string.confirm_removal)
                                    .setMessage(R.string.remove_from_list_confirmation)
                                    .setView(dialogView)
                                    .setPositiveButton(android.R.string.ok) { _, _ ->
                                        if (checkBox.isChecked) {
                                            prefs.edit().putBoolean("confirm_removal_preference", false).apply()
                                        }
                                        CoroutineScope(Dispatchers.IO).launch { deleteThread.deleteFromList() }
                                    }
                                    .setNegativeButton(android.R.string.cancel, null)
                                    .show()
                            } else {
                                CoroutineScope(Dispatchers.IO).launch {
                                    deleteThread.deleteFromList()
                                }
                            }
                            true
                        }
                        else -> false
                    }
                }
                popup.show()
            }
        } else {
            holder.deleteButton.visibility = View.GONE
        }
    }

    private fun getCurrentData(): ArrayList<JSONObject> {
        val dataList = ArrayList<JSONObject>()
        for (i in 0 until itemCount) {
            getItem(i)?.let { dataList.add(it) }
        }
        return dataList
    }

    class ShowItemViewHolder(
        val binding: ShowCardBinding?,
        val gridBinding: ShowGridCardBinding?
    ) : RecyclerView.ViewHolder(gridBinding?.root ?: binding!!.root) {

        val showView = gridBinding?.cardView ?: binding!!.cardView
        val showTitle = gridBinding?.title ?: binding!!.title
        val showImage = gridBinding?.image ?: binding!!.image
        val showDescription = binding?.description
        val showGenre = binding?.genre
        val showRating = binding?.rating
        val pRating = gridBinding?.ratingText ?: binding?.ratingText
        val categoryColorView = gridBinding?.categoryColor ?: binding?.categoryColor
        val statusBadge = binding?.statusBadge
        val statusIcon = binding?.statusIcon
        val statusText = binding?.statusText
        val ratingBadge = binding?.ratingBadge
        val ratingBadgeIcon = binding?.ratingBadgeIcon
        val ratingBadgeText = binding?.ratingBadgeText
        val showDate = gridBinding?.date ?: binding!!.date
        val deleteButton = gridBinding?.deleteButton ?: binding!!.deleteButton
    }

    companion object {
        // API key names
        const val KEY_ID = "id"
        const val KEY_IMAGE = "backdrop_path"
        const val KEY_POSTER = "poster_path"
        const val KEY_TITLE = "title"
        const val KEY_NAME = "name"
        const val KEY_DESCRIPTION = "overview"
        const val KEY_RATING = "vote_average"
        const val KEY_DATE_MOVIE = "release_date"
        const val KEY_DATE_SERIES = "first_air_date"
        const val KEY_GENRES = "genre_ids"
        const val KEY_P_RATING = "account_rating"
        const val KEY_RELEASE_DATE = "release_date"
        private const val HD_IMAGE_SIZE = "key_hq_images"
        private const val KEY_CATEGORIES = MovieDatabaseHelper.COLUMN_CATEGORIES

        private val DIFF_CALLBACK = object : DiffUtil.ItemCallback<JSONObject>() {
            override fun areItemsTheSame(oldItem: JSONObject, newItem: JSONObject): Boolean {
                return oldItem.getInt(KEY_ID) == newItem.getInt(KEY_ID)
            }

            override fun areContentsTheSame(oldItem: JSONObject, newItem: JSONObject): Boolean {
                return oldItem.toString() == newItem.toString()
            }
        }
    }
}