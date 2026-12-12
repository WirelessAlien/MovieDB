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
package com.wirelessalien.android.moviedb.tmdb

import android.content.Context
import android.content.SharedPreferences
import androidx.preference.PreferenceManager
import com.wirelessalien.android.moviedb.data.TVSeason
import com.wirelessalien.android.moviedb.helper.ConfigHelper.getConfigValue
import org.json.JSONObject
import java.io.BufferedReader
import java.io.InputStreamReader
import java.net.HttpURLConnection
import java.net.URL

class GetTVSeason(private val tvShowId: Int, context: Context?) : Thread() {
    private var seasons: MutableList<TVSeason>? = null
    private var tvShowName: String? = null
    private val preferences: SharedPreferences
    private val apiKey: String?

    init {
        preferences = PreferenceManager.getDefaultSharedPreferences(context!!)
        apiKey = getConfigValue(context, "api_key")
    }

    override fun run() {
        var connection: HttpURLConnection? = null
        try {
            val url = URL("https://api.themoviedb.org/3/tv/$tvShowId?api_key=$apiKey")
            connection = url.openConnection() as HttpURLConnection
            connection.requestMethod = "GET"
            val builder = StringBuilder()
            BufferedReader(InputStreamReader(connection.inputStream)).use { reader ->
                var line: String?
                while (reader.readLine().also { line = it } != null) {
                    builder.append(line)
                }
            }
            val jsonResponse = JSONObject(builder.toString())
            tvShowName = jsonResponse.optString("name", "")
            val response = jsonResponse.optJSONArray("seasons") ?: return
            val parsedSeasons = ArrayList<TVSeason>()
            for (i in 0 until response.length()) {
                val seasonJson = response.getJSONObject(i)
                val seasonNumber = seasonJson.optInt("season_number", -1)
                if (seasonNumber > 0) {
                    val season = TVSeason()
                    season.tvShowName = tvShowName
                    season.airDate = if (seasonJson.isNull("air_date")) "" else seasonJson.optString("air_date", "")
                    season.episodeCount = seasonJson.optInt("episode_count", 0)
                    season.id = seasonJson.optInt("id", 0)
                    season.name = if (seasonJson.isNull("name")) "" else seasonJson.optString("name", "")
                    season.overview = if (seasonJson.isNull("overview")) "" else seasonJson.optString("overview", "")
                    season.setPosterPath(if (seasonJson.isNull("poster_path")) "" else seasonJson.optString("poster_path", ""))
                    season.seasonNumber = seasonNumber
                    season.voteAverage = seasonJson.optDouble("vote_average", 0.0)
                    parsedSeasons.add(season)
                }
            }
            seasons = parsedSeasons
            val editor = preferences.edit()
            editor.putInt("tvShowId", tvShowId)
            editor.apply()
        } catch (e: Exception) {
            e.printStackTrace()
        } finally {
            connection?.disconnect()
        }
    }

    fun getSeasons(): List<TVSeason>? {
        return seasons
    }
}