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

import android.content.ContentValues
import android.content.Context
import android.icu.text.SimpleDateFormat
import android.os.Handler
import android.os.Looper
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageButton
import android.widget.TextView
import android.widget.Toast
import androidx.recyclerview.widget.RecyclerView
import com.wirelessalien.android.moviedb.R
import com.wirelessalien.android.moviedb.helper.TraktDatabaseHelper
import com.wirelessalien.android.moviedb.trakt.TraktSync
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import okhttp3.Call
import okhttp3.Callback
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.Response
import org.json.JSONArray
import org.json.JSONObject
import java.io.IOException
import java.util.Date
import java.util.Locale

class EpisodeTraktAdapter(
    private val episodes: List<Int>,
    private val watchedEpisodes: MutableList<Int>,
    private val showData: JSONObject,
    private val seasonNumber: Int,
    private val context: Context,
    private val traktAccessToken: String,
    private val clientId: String,
    private val listener: EpisodeClickListener
) : RecyclerView.Adapter<EpisodeTraktAdapter.EpisodeViewHolder>() {
    private var mediaObject: JSONObject? = null
    private val episodeTraktIds = mutableMapOf<Int, Int>()

    interface EpisodeClickListener {
        fun onEpisodeClick(tvShowId: Int, traktId: Int, seasonNumber: Int, episodeNumber: Int, episodeTraktId: Int, title: String)
        fun onEpisodeWatchedStatusChanged(tvShowId: Int, seasonNumber: Int, episodeNumber: Int, isWatched: Boolean)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): EpisodeViewHolder {
        val view = LayoutInflater.from(parent.context).inflate(R.layout.episode_trakt_item, parent, false)
        return EpisodeViewHolder(view)
    }

    override fun onBindViewHolder(holder: EpisodeViewHolder, position: Int) {
        val episodeNumber = episodes[position]
        holder.episodeTextView.text = context.getString(R.string.episode_p, episodeNumber)

        val tvShowId = showData.optInt("id", -1)
        val isWatched = watchedEpisodes.contains(episodeNumber)
        val iconRes = if (isWatched) {
            R.drawable.ic_done_2
        } else {
            R.drawable.ic_close
        }
        holder.episodeStatusButton.setImageResource(iconRes)

        holder.episodeStatusButton.setOnClickListener {
            val currentDateTime = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss.SSS'Z'", Locale.ENGLISH).format(
                Date()
            )
            CoroutineScope(Dispatchers.Main).launch {
                val episodeData = fetchEpisodeData(showData.optInt("trakt_id", -1), seasonNumber, episodeNumber, traktAccessToken)
                val episodeObject = if (episodeData != null) {
                    val idsObj = episodeData.optJSONObject("ids") ?: JSONObject()
                    createTraktEpisodeObject(
                        episodeSeason = seasonNumber,
                        episodeNumber = episodeNumber,
                        episodeTitle = if (episodeData.isNull("title")) "" else episodeData.optString("title", ""),
                        episodeTmdbId = idsObj.optInt("tmdb", 0),
                        episodeTraktId = idsObj.optInt("trakt", -1),
                        episodeTvdbId = idsObj.optInt("tvdb", 0),
                        episodeImdbId = if (idsObj.isNull("imdb")) "" else idsObj.optString("imdb", "")
                    )
                } else {
                    null
                }
                if (episodeData != null) {
                    val fetchedTraktId = episodeData.optJSONObject("ids")?.optInt("trakt", -1) ?: -1
                    if (fetchedTraktId > 0) {
                        episodeTraktIds[episodeNumber] = fetchedTraktId
                    }
                }
                mediaObject = episodeObject
                val endpoint = if (isWatched) "sync/history/remove" else "sync/history"
                traktSync(endpoint, holder, episodeNumber, currentDateTime)
            }
        }

        holder.itemView.setOnClickListener {
            listener.onEpisodeClick(tvShowId, showData.optInt("trakt_id", -1), seasonNumber, episodeNumber, episodeTraktIds[episodeNumber] ?: -1, showData.optString("show_title", "NULL"))
        }
    }

    override fun getItemCount(): Int = episodes.size

    private suspend fun fetchEpisodeData(tvShowId: Int, seasonNumber: Int, episodeNumber: Int, accessToken: String): JSONObject? {
        return withContext(Dispatchers.IO) {
            val client = com.wirelessalien.android.moviedb.NetworkClient.client
            val request = Request.Builder()
                .url("https://api.trakt.tv/shows/$tvShowId/seasons/$seasonNumber/episodes/$episodeNumber")
                .get()
                .addHeader("accept", "application/json")
                .addHeader("Authorization", "Bearer $accessToken")
                .addHeader("trakt-api-version", "2")
                .addHeader("trakt-api-key", clientId)
                .build()

            try {
                client.newCall(request).execute().use { response ->
                    val responseBody = response.body?.string()
                    if (!response.isSuccessful || responseBody.isNullOrEmpty()) {
                        null
                    } else {
                        val jsonResponse = JSONObject(responseBody)
                        val ids = jsonResponse.optJSONObject("ids") ?: JSONObject()
                        JSONObject().apply {
                            put("season", jsonResponse.optInt("season", seasonNumber))
                            put("number", jsonResponse.optInt("number", episodeNumber))
                            put("title", if (jsonResponse.isNull("title")) "" else jsonResponse.optString("title", ""))
                            put("ids", ids)
                            put("traktid", ids.optInt("trakt", -1))
                            put("tvdbid", ids.optInt("tvdb", 0))
                            put("imdbid", if (ids.isNull("imdb")) "" else ids.optString("imdb", ""))
                        }
                    }
                }
            } catch (e: Exception) {
                e.printStackTrace()
                null
            }
        }
    }

    private fun createTraktEpisodeObject(
        episodeSeason: Int,
        episodeNumber: Int,
        episodeTitle: String,
        episodeTmdbId: Int,
        episodeTraktId: Int,
        episodeTvdbId: Int,
        episodeImdbId: String
    ): JSONObject {
        val episodeIds = JSONObject().apply {
            put("trakt", episodeTraktId)
            put("tvdb", episodeTvdbId)
            put("imdb", episodeImdbId)
            put("tmdb", episodeTmdbId)
        }

        val episodeObject = JSONObject().apply {
            put("season", episodeSeason)
            put("number", episodeNumber)
            put("title", episodeTitle)
            put("ids", episodeIds)
        }

        return JSONObject().apply {
            put("episodes", JSONArray().put(episodeObject))
        }
    }

    private fun traktSync(endpoint: String, holder: EpisodeViewHolder, episodeNumber: Int, currentTime: String) {
        val isWatched = watchedEpisodes.contains(episodeNumber)
        val traktApiService = TraktSync(traktAccessToken, context)
        val jsonBody = mediaObject ?: JSONObject()
        traktApiService.post(endpoint, jsonBody, object : Callback {
            override fun onFailure(call: Call, e: IOException) {
                Handler(Looper.getMainLooper()).post {
                    Toast.makeText(context, context.getString(R.string.failed_to_sync, endpoint), Toast.LENGTH_SHORT).show()
                }
            }

            override fun onResponse(call: Call, response: Response) {
                response.use {
                    if (it.isSuccessful) {
                        CoroutineScope(Dispatchers.IO).launch {
                            TraktDatabaseHelper(context).use { dbHelper ->
                                val traktId = showData.optInt("trakt_id", -1)
                                val tmdbId = showData.optInt("id", -1)

                                if (endpoint == "sync/history") {
                                    val values = ContentValues().apply {
                                        put(TraktDatabaseHelper.COL_SHOW_TRAKT_ID, traktId)
                                        put(TraktDatabaseHelper.COL_SHOW_TMDB_ID, showData.optInt("id", -1))
                                        put(TraktDatabaseHelper.COL_SEASON_NUMBER, seasonNumber)
                                        put(TraktDatabaseHelper.COL_EPISODE_NUMBER, episodeNumber)
                                        put(TraktDatabaseHelper.COL_LAST_WATCHED_AT, currentTime)
                                    }
                                    dbHelper.insertSeasonEpisodeWatchedData(values)
                                    dbHelper.addEpisodeToHistory(showData.optString("show_title", "NULL"), traktId, showData.optInt("id", -1), "episode", seasonNumber, episodeNumber, currentTime)
                                } else if (endpoint == "sync/history/remove") {
                                    dbHelper.removeEpisodeFromWatched(tmdbId, seasonNumber, episodeNumber)
                                    dbHelper.removeEpisodeFromHistory(tmdbId, seasonNumber, episodeNumber)
                                }
                            }

                            withContext(Dispatchers.Main) {
                                val newIsWatched = endpoint == "sync/history"
                                if (newIsWatched) {
                                    watchedEpisodes.add(episodeNumber)
                                } else if (endpoint == "sync/history/remove") {
                                    watchedEpisodes.remove(episodeNumber)
                                }
                                val pos = holder.bindingAdapterPosition
                                if (pos != RecyclerView.NO_POSITION && episodes.getOrNull(pos) == episodeNumber) {
                                    holder.episodeStatusButton.setImageResource(
                                        if (newIsWatched) R.drawable.ic_done_2 else R.drawable.ic_close
                                    )
                                }
                                listener.onEpisodeWatchedStatusChanged(showData.optInt("id"), seasonNumber, episodeNumber, newIsWatched)
                                Toast.makeText(context, context.getString(R.string.success), Toast.LENGTH_SHORT).show()
                            }
                        }
                    } else {
                        val msg = it.message
                        Handler(Looper.getMainLooper()).post {
                            Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
                        }
                    }
                }
            }
        })
    }

    fun updateEpisodeWatched(episodeNumberToUpdate: Int, isWatched: Boolean) {
        val episodeIndex = episodes.indexOf(episodeNumberToUpdate)
        if (episodeIndex != -1) {
            if (isWatched && !watchedEpisodes.contains(episodeNumberToUpdate)) {
                watchedEpisodes.add(episodeNumberToUpdate)
            } else if (!isWatched && watchedEpisodes.contains(episodeNumberToUpdate)) {
                watchedEpisodes.remove(episodeNumberToUpdate)
            }
            notifyItemChanged(episodeIndex)
        }
    }

    class EpisodeViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        val episodeTextView: TextView = itemView.findViewById(R.id.episodeTextView)
        val episodeStatusButton: ImageButton = itemView.findViewById(R.id.episodeStatusButton)
    }
}