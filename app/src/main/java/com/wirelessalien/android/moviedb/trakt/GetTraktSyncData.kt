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

package com.wirelessalien.android.moviedb.trakt

import android.content.ContentValues
import android.content.Context
import android.content.SharedPreferences
import android.icu.text.SimpleDateFormat
import android.util.Log
import androidx.preference.PreferenceManager
import com.wirelessalien.android.moviedb.helper.TraktDatabaseHelper
import com.wirelessalien.android.moviedb.helper.TraktDatabaseHelper.Companion.USER_LISTS
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import okhttp3.Request
import okhttp3.Response
import org.json.JSONArray
import org.json.JSONObject
import java.io.IOException
import java.util.Date
import java.util.Locale

class GetTraktSyncData(private val context: Context, private val accessToken: String?, private val clientId: String?) {

    private val client = com.wirelessalien.android.moviedb.NetworkClient.client
    private val dbHelper = TraktDatabaseHelper(context)
    private val preferences: SharedPreferences = PreferenceManager.getDefaultSharedPreferences(context)

    companion object {
        private const val TAG = "GetTraktSyncData"
        private const val PREF_LAST_MOVIES_COLLECTED = "tkt_last_movies_collected"
        private const val PREF_LAST_SHOWS_COLLECTED = "tkt_last_shows_collected"
        private const val PREF_LAST_MOVIES_WATCHED = "tkt_last_movies_watched"
        private const val PREF_LAST_SHOWS_WATCHED = "tkt_last_shows_watched"
        private const val PREF_LAST_HISTORY_WATCHED = "tkt_last_history_watched"
        private const val PREF_LAST_RATINGS = "tkt_last_ratings"
        private const val PREF_LAST_WATCHLIST = "tkt_last_watchlist"
        private const val PREF_LAST_FAVORITES = "tkt_last_favorites"
        private const val PREF_LAST_LISTS = "tkt_last_lists"
    }

    private fun JSONObject?.optNonEmptyString(key: String): String? {
        if (this == null || !has(key) || isNull(key)) return null
        return optString(key).takeIf { it.isNotEmpty() && it != "null" }
    }

    suspend fun fetchData(forceSync: Boolean = false) = withContext(Dispatchers.IO) {
        if (accessToken.isNullOrEmpty()) {
            Log.w(TAG, "Cannot sync: access token is missing")
            return@withContext
        }

        try {
            val lastActivities = fetchLastActivities()

            if (lastActivities != null) {
                val moviesObj = lastActivities.optJSONObject("movies")
                val episodesObj = lastActivities.optJSONObject("episodes")
                val showsObj = lastActivities.optJSONObject("shows")
                val seasonsObj = lastActivities.optJSONObject("seasons")
                val listsObj = lastActivities.optJSONObject("lists")

                val moviesCollectedAt = moviesObj.optNonEmptyString("collected_at")
                val showsCollectedAt = episodesObj.optNonEmptyString("collected_at")
                val moviesWatchedAt = moviesObj.optNonEmptyString("watched_at")
                val showsWatchedAt = episodesObj.optNonEmptyString("watched_at")
                val historyWatchedAt = listOfNotNull(moviesWatchedAt, showsWatchedAt).joinToString("|").ifEmpty { null }
                val ratingsRatedAt = listOfNotNull(
                    moviesObj.optNonEmptyString("rated_at"),
                    showsObj.optNonEmptyString("rated_at"),
                    seasonsObj.optNonEmptyString("rated_at"),
                    episodesObj.optNonEmptyString("rated_at")
                ).joinToString("|").ifEmpty { null }
                val watchlistAt = listOfNotNull(
                    moviesObj.optNonEmptyString("watchlisted_at"),
                    showsObj.optNonEmptyString("watchlisted_at"),
                    seasonsObj.optNonEmptyString("watchlisted_at"),
                    episodesObj.optNonEmptyString("watchlisted_at")
                ).joinToString("|").ifEmpty { null }
                val favoritesAt = listOfNotNull(
                    moviesObj.optNonEmptyString("favorited_at"),
                    showsObj.optNonEmptyString("favorited_at")
                ).joinToString("|").ifEmpty { null }
                val listsUpdatedAt = listsObj.optNonEmptyString("updated_at")

                if (forceSync || moviesCollectedAt != preferences.getString(PREF_LAST_MOVIES_COLLECTED, null)) {
                    if (fetchCollectionData() && moviesCollectedAt != null) {
                        preferences.edit().putString(PREF_LAST_MOVIES_COLLECTED, moviesCollectedAt).apply()
                    }
                }

                if (forceSync || showsCollectedAt != preferences.getString(PREF_LAST_SHOWS_COLLECTED, null)) {
                    if (fetchCollectionShowData() && showsCollectedAt != null) {
                        preferences.edit().putString(PREF_LAST_SHOWS_COLLECTED, showsCollectedAt).apply()
                    }
                }

                if (forceSync || moviesWatchedAt != preferences.getString(PREF_LAST_MOVIES_WATCHED, null)) {
                    if (fetchWatchedDataMovie() && moviesWatchedAt != null) {
                        preferences.edit().putString(PREF_LAST_MOVIES_WATCHED, moviesWatchedAt).apply()
                    }
                }

                if (forceSync || showsWatchedAt != preferences.getString(PREF_LAST_SHOWS_WATCHED, null)) {
                    if (fetchWatchedDataShow() && showsWatchedAt != null) {
                        preferences.edit().putString(PREF_LAST_SHOWS_WATCHED, showsWatchedAt).apply()
                    }
                }

                if (forceSync || historyWatchedAt != preferences.getString(PREF_LAST_HISTORY_WATCHED, null)) {
                    if (fetchHistoryData() && historyWatchedAt != null) {
                        preferences.edit().putString(PREF_LAST_HISTORY_WATCHED, historyWatchedAt).apply()
                    }
                }

                if (forceSync || ratingsRatedAt != preferences.getString(PREF_LAST_RATINGS, null)) {
                    if (fetchRatingData() && ratingsRatedAt != null) {
                        preferences.edit().putString(PREF_LAST_RATINGS, ratingsRatedAt).apply()
                    }
                }

                if (forceSync || watchlistAt != preferences.getString(PREF_LAST_WATCHLIST, null)) {
                    if (fetchWatchlistData() && watchlistAt != null) {
                        preferences.edit().putString(PREF_LAST_WATCHLIST, watchlistAt).apply()
                    }
                }

                if (forceSync || favoritesAt != preferences.getString(PREF_LAST_FAVORITES, null)) {
                    if (fetchFavoriteData() && favoritesAt != null) {
                        preferences.edit().putString(PREF_LAST_FAVORITES, favoritesAt).apply()
                    }
                }

                if (forceSync || listsUpdatedAt != preferences.getString(PREF_LAST_LISTS, null)) {
                    if (fetchUserLists() && fetchAllListItems() && listsUpdatedAt != null) {
                        preferences.edit().putString(PREF_LAST_LISTS, listsUpdatedAt).apply()
                    }
                }
            } else {
                // Full fallback if last_activities could not be fetched
                fetchCollectionData()
                fetchCollectionShowData()
                fetchWatchedDataMovie()
                fetchWatchedDataShow()
                fetchHistoryData()
                fetchRatingData()
                fetchWatchlistData()
                fetchFavoriteData()
                if (fetchUserLists()) {
                    fetchAllListItems()
                }
            }

            // Always refresh upcoming 30-day calendar
            fetchCalendarData()
        } finally {
            dbHelper.close()
        }
    }

    private fun fetchLastActivities(): JSONObject? {
        val url = "https://api.trakt.tv/sync/last_activities"
        val request = createRequest(url)
        var result: JSONObject? = null
        executeRequest(request) { responseBody ->
            try {
                result = JSONObject(responseBody)
            } catch (e: Exception) {
                Log.e(TAG, "Failed to parse last_activities: ${e.message}")
            }
        }
        return result
    }

    fun fetchAllListItems(): Boolean {
        val db = dbHelper.writableDatabase
        // Clean up any orphaned list items from deleted lists
        db.delete(
            TraktDatabaseHelper.TABLE_LIST_ITEM,
            "${TraktDatabaseHelper.COL_LIST_ID} NOT IN (SELECT ${TraktDatabaseHelper.COL_TRAKT_ID} FROM $USER_LISTS)",
            null
        )
        val listIds = mutableListOf<String>()
        val cursor = db.query(
            USER_LISTS,
            arrayOf(TraktDatabaseHelper.COL_TRAKT_ID),
            null,
            null,
            null,
            null,
            null
        )
        cursor.use {
            if (it.moveToFirst()) {
                do {
                    val listId = it.getInt(it.getColumnIndexOrThrow(TraktDatabaseHelper.COL_TRAKT_ID)).toString()
                    listIds.add(listId)
                } while (it.moveToNext())
            }
        }

        var allSuccess = true
        for (listId in listIds) {
            val success = getListsItems(listId)
            if (!success) {
                allSuccess = false
            }
        }
        return allSuccess
    }

    fun fetchFavoriteData(): Boolean {
        val url = "https://api.trakt.tv/sync/favorites"
        val request = createRequest(url)
        return executeRequest(request) { response ->
            val db = dbHelper.writableDatabase
            db.beginTransaction()
            try {
                db.delete(TraktDatabaseHelper.TABLE_FAVORITE, null, null)

                val jsonArray = JSONArray(response)
                for (i in 0 until jsonArray.length()) {
                    val jsonObject = jsonArray.getJSONObject(i)
                    val type = jsonObject.optString("type")
                    val values = ContentValues().apply {
                        put(TraktDatabaseHelper.COL_RANK, jsonObject.optInt("rank"))
                        put(TraktDatabaseHelper.COL_LISTED_AT, jsonObject.optString("listed_at"))
                        put(TraktDatabaseHelper.COL_NOTES, jsonObject.optString("notes"))
                        put(TraktDatabaseHelper.COL_TYPE, type)
                        when (type) {
                            "movie" -> {
                                val movie = jsonObject.optJSONObject("movie")
                                if (movie != null) {
                                    val ids = movie.optJSONObject("ids")
                                    put(TraktDatabaseHelper.COL_TITLE, movie.optString("title"))
                                    put(TraktDatabaseHelper.COL_YEAR, movie.optInt("year"))
                                    put(TraktDatabaseHelper.COL_TRAKT_ID, ids?.optInt("trakt", -1))
                                    put(TraktDatabaseHelper.COL_SLUG, ids?.optString("slug"))
                                    put(TraktDatabaseHelper.COL_IMDB, ids?.optString("imdb"))
                                    put(TraktDatabaseHelper.COL_TMDB, ids?.optInt("tmdb", -1))
                                }
                            }
                            "show" -> {
                                val show = jsonObject.optJSONObject("show")
                                if (show != null) {
                                    val ids = show.optJSONObject("ids")
                                    put(TraktDatabaseHelper.COL_TITLE, show.optString("title"))
                                    put(TraktDatabaseHelper.COL_YEAR, show.optInt("year"))
                                    put(TraktDatabaseHelper.COL_TRAKT_ID, ids?.optInt("trakt", -1))
                                    put(TraktDatabaseHelper.COL_SLUG, ids?.optString("slug"))
                                    put(TraktDatabaseHelper.COL_TVDB, ids?.optInt("tvdb", -1))
                                    put(TraktDatabaseHelper.COL_IMDB, ids?.optString("imdb"))
                                    put(TraktDatabaseHelper.COL_TMDB, ids?.optInt("tmdb", -1))
                                }
                            }
                        }
                    }
                    db.insert(TraktDatabaseHelper.TABLE_FAVORITE, null, values)
                }
                db.setTransactionSuccessful()
            } finally {
                db.endTransaction()
            }
        }
    }

    fun fetchWatchlistData(): Boolean {
        val url = "https://api.trakt.tv/sync/watchlist"
        val request = createRequest(url)
        return executeRequest(request) { response ->
            val db = dbHelper.writableDatabase
            db.beginTransaction()
            try {
                db.delete(TraktDatabaseHelper.TABLE_WATCHLIST, null, null)

                val jsonArray = JSONArray(response)
                for (i in 0 until jsonArray.length()) {
                    val jsonObject = jsonArray.getJSONObject(i)
                    val type = jsonObject.optString("type")
                    val values = ContentValues().apply {
                        put(TraktDatabaseHelper.COL_RANK, jsonObject.optInt("rank"))
                        put(TraktDatabaseHelper.COL_LISTED_AT, jsonObject.optString("listed_at"))
                        put(TraktDatabaseHelper.COL_NOTES, jsonObject.optString("notes"))
                        put(TraktDatabaseHelper.COL_TYPE, type)
                        when (type) {
                            "movie" -> {
                                val movie = jsonObject.optJSONObject("movie")
                                if (movie != null) {
                                    val ids = movie.optJSONObject("ids")
                                    put(TraktDatabaseHelper.COL_TITLE, movie.optString("title"))
                                    put(TraktDatabaseHelper.COL_YEAR, movie.optInt("year"))
                                    put(TraktDatabaseHelper.COL_TRAKT_ID, ids?.optInt("trakt", -1))
                                    put(TraktDatabaseHelper.COL_SLUG, ids?.optString("slug"))
                                    put(TraktDatabaseHelper.COL_IMDB, ids?.optString("imdb"))
                                    put(TraktDatabaseHelper.COL_TMDB, ids?.optInt("tmdb", -1))
                                }
                            }
                            "show" -> {
                                val show = jsonObject.optJSONObject("show")
                                if (show != null) {
                                    val ids = show.optJSONObject("ids")
                                    put(TraktDatabaseHelper.COL_TITLE, show.optString("title"))
                                    put(TraktDatabaseHelper.COL_YEAR, show.optInt("year"))
                                    put(TraktDatabaseHelper.COL_TRAKT_ID, ids?.optInt("trakt", -1))
                                    put(TraktDatabaseHelper.COL_SLUG, ids?.optString("slug"))
                                    put(TraktDatabaseHelper.COL_TVDB, ids?.optInt("tvdb", -1))
                                    put(TraktDatabaseHelper.COL_IMDB, ids?.optString("imdb"))
                                    put(TraktDatabaseHelper.COL_TMDB, ids?.optInt("tmdb", -1))
                                }
                            }
                            "season" -> {
                                val season = jsonObject.optJSONObject("season")
                                val show = jsonObject.optJSONObject("show")
                                val seasonIds = season?.optJSONObject("ids")
                                val showIds = show?.optJSONObject("ids")
                                put(TraktDatabaseHelper.COL_SEASON, season?.optInt("number"))
                                put(TraktDatabaseHelper.COL_TVDB, seasonIds?.optInt("tvdb", -1))
                                put(TraktDatabaseHelper.COL_TMDB, seasonIds?.optInt("tmdb", -1))
                                put(TraktDatabaseHelper.COL_SHOW_TITLE, show?.optString("title"))
                                put(TraktDatabaseHelper.COL_SHOW_YEAR, show?.optInt("year"))
                                put(TraktDatabaseHelper.COL_SHOW_TRAKT_ID, showIds?.optInt("trakt", -1))
                                put(TraktDatabaseHelper.COL_SHOW_SLUG, showIds?.optString("slug"))
                                put(TraktDatabaseHelper.COL_SHOW_TVDB, showIds?.optInt("tvdb", -1))
                                put(TraktDatabaseHelper.COL_SHOW_IMDB, showIds?.optString("imdb"))
                                put(TraktDatabaseHelper.COL_SHOW_TMDB, showIds?.optInt("tmdb", -1))
                            }
                            "episode" -> {
                                val episode = jsonObject.optJSONObject("episode")
                                val show = jsonObject.optJSONObject("show")
                                val epIds = episode?.optJSONObject("ids")
                                val showIds = show?.optJSONObject("ids")
                                put(TraktDatabaseHelper.COL_SEASON, episode?.optInt("season"))
                                put(TraktDatabaseHelper.COL_NUMBER, episode?.optInt("number"))
                                put(TraktDatabaseHelper.COL_TITLE, episode?.optString("title"))
                                put(TraktDatabaseHelper.COL_TRAKT_ID, epIds?.optInt("trakt", -1))
                                put(TraktDatabaseHelper.COL_TVDB, epIds?.optInt("tvdb", -1))
                                put(TraktDatabaseHelper.COL_IMDB, epIds?.optString("imdb"))
                                put(TraktDatabaseHelper.COL_TMDB, epIds?.optInt("tmdb", -1))
                                put(TraktDatabaseHelper.COL_SHOW_TITLE, show?.optString("title"))
                                put(TraktDatabaseHelper.COL_SHOW_YEAR, show?.optInt("year"))
                                put(TraktDatabaseHelper.COL_SHOW_TRAKT_ID, showIds?.optInt("trakt", -1))
                                put(TraktDatabaseHelper.COL_SHOW_SLUG, showIds?.optString("slug"))
                                put(TraktDatabaseHelper.COL_SHOW_TVDB, showIds?.optInt("tvdb", -1))
                                put(TraktDatabaseHelper.COL_SHOW_IMDB, showIds?.optString("imdb"))
                                put(TraktDatabaseHelper.COL_SHOW_TMDB, showIds?.optInt("tmdb", -1))
                            }
                        }
                    }
                    db.insert(TraktDatabaseHelper.TABLE_WATCHLIST, null, values)
                }
                db.setTransactionSuccessful()
            } finally {
                db.endTransaction()
            }
        }
    }

    fun fetchRatingData(): Boolean {
        val url = "https://api.trakt.tv/sync/ratings"
        val request = createRequest(url)
        return executeRequest(request) { response ->
            val db = dbHelper.writableDatabase
            db.beginTransaction()
            try {
                db.delete(TraktDatabaseHelper.TABLE_RATING, null, null)

                val jsonArray = JSONArray(response)
                for (i in 0 until jsonArray.length()) {
                    val jsonObject = jsonArray.getJSONObject(i)
                    val type = jsonObject.optString("type")
                    val values = ContentValues().apply {
                        put(TraktDatabaseHelper.COL_RATED_AT, jsonObject.optString("rated_at"))
                        put(TraktDatabaseHelper.COL_RATING, jsonObject.optInt("rating"))
                        put(TraktDatabaseHelper.COL_TYPE, type)
                        when (type) {
                            "movie" -> {
                                val movie = jsonObject.optJSONObject("movie")
                                if (movie != null) {
                                    val ids = movie.optJSONObject("ids")
                                    put(TraktDatabaseHelper.COL_TITLE, movie.optString("title"))
                                    put(TraktDatabaseHelper.COL_YEAR, movie.optInt("year"))
                                    put(TraktDatabaseHelper.COL_TRAKT_ID, ids?.optInt("trakt", -1))
                                    put(TraktDatabaseHelper.COL_SLUG, ids?.optString("slug"))
                                    put(TraktDatabaseHelper.COL_IMDB, ids?.optString("imdb"))
                                    put(TraktDatabaseHelper.COL_TMDB, ids?.optInt("tmdb", -1))
                                }
                            }
                            "show" -> {
                                val show = jsonObject.optJSONObject("show")
                                if (show != null) {
                                    val ids = show.optJSONObject("ids")
                                    put(TraktDatabaseHelper.COL_TITLE, show.optString("title"))
                                    put(TraktDatabaseHelper.COL_YEAR, show.optInt("year"))
                                    put(TraktDatabaseHelper.COL_TRAKT_ID, ids?.optInt("trakt", -1))
                                    put(TraktDatabaseHelper.COL_SLUG, ids?.optString("slug"))
                                    put(TraktDatabaseHelper.COL_TVDB, ids?.optInt("tvdb", -1))
                                    put(TraktDatabaseHelper.COL_IMDB, ids?.optString("imdb"))
                                    put(TraktDatabaseHelper.COL_TMDB, ids?.optInt("tmdb", -1))
                                }
                            }
                            "season" -> {
                                val season = jsonObject.optJSONObject("season")
                                val show = jsonObject.optJSONObject("show")
                                val seasonIds = season?.optJSONObject("ids")
                                val showIds = show?.optJSONObject("ids")
                                put(TraktDatabaseHelper.COL_SEASON, season?.optInt("number"))
                                put(TraktDatabaseHelper.COL_TVDB, seasonIds?.optInt("tvdb", -1))
                                put(TraktDatabaseHelper.COL_TMDB, seasonIds?.optInt("tmdb", -1))
                                put(TraktDatabaseHelper.COL_SHOW_TITLE, show?.optString("title"))
                                put(TraktDatabaseHelper.COL_SHOW_YEAR, show?.optInt("year"))
                                put(TraktDatabaseHelper.COL_SHOW_TRAKT_ID, showIds?.optInt("trakt", -1))
                                put(TraktDatabaseHelper.COL_SHOW_SLUG, showIds?.optString("slug"))
                                put(TraktDatabaseHelper.COL_SHOW_TVDB, showIds?.optInt("tvdb", -1))
                                put(TraktDatabaseHelper.COL_SHOW_IMDB, showIds?.optString("imdb"))
                                put(TraktDatabaseHelper.COL_SHOW_TMDB, showIds?.optInt("tmdb", -1))
                            }
                            "episode" -> {
                                val episode = jsonObject.optJSONObject("episode")
                                val show = jsonObject.optJSONObject("show")
                                val epIds = episode?.optJSONObject("ids")
                                val showIds = show?.optJSONObject("ids")
                                put(TraktDatabaseHelper.COL_SEASON, episode?.optInt("season"))
                                put(TraktDatabaseHelper.COL_NUMBER, episode?.optInt("number"))
                                put(TraktDatabaseHelper.COL_TITLE, episode?.optString("title"))
                                put(TraktDatabaseHelper.COL_TRAKT_ID, epIds?.optInt("trakt", -1))
                                put(TraktDatabaseHelper.COL_TVDB, epIds?.optInt("tvdb", -1))
                                put(TraktDatabaseHelper.COL_IMDB, epIds?.optString("imdb"))
                                put(TraktDatabaseHelper.COL_TMDB, epIds?.optInt("tmdb", -1))
                                put(TraktDatabaseHelper.COL_SHOW_TITLE, show?.optString("title"))
                                put(TraktDatabaseHelper.COL_SHOW_YEAR, show?.optInt("year"))
                                put(TraktDatabaseHelper.COL_SHOW_TRAKT_ID, showIds?.optInt("trakt", -1))
                                put(TraktDatabaseHelper.COL_SHOW_SLUG, showIds?.optString("slug"))
                                put(TraktDatabaseHelper.COL_SHOW_TVDB, showIds?.optInt("tvdb", -1))
                                put(TraktDatabaseHelper.COL_SHOW_IMDB, showIds?.optString("imdb"))
                                put(TraktDatabaseHelper.COL_SHOW_TMDB, showIds?.optInt("tmdb", -1))
                            }
                        }
                    }
                    db.insert(TraktDatabaseHelper.TABLE_RATING, null, values)
                }
                db.setTransactionSuccessful()
            } finally {
                db.endTransaction()
            }
        }
    }

    fun fetchHistoryData(): Boolean {
        val allHistoryValues = mutableListOf<ContentValues>()
        var page = 1
        var hasMorePages = true
        var fetchFailed = false

        while (hasMorePages && page <= 100) {
            val url = "https://api.trakt.tv/sync/history?page=$page&limit=50"
            val request = createRequest(url)
            var itemsInPage = 0

            val success = executeRequest(request) { response ->
                val jsonArray = JSONArray(response)
                itemsInPage = jsonArray.length()
                for (i in 0 until jsonArray.length()) {
                    val jsonObject = jsonArray.getJSONObject(i)
                    val type = jsonObject.optString("type")
                    val values = ContentValues().apply {
                        put(TraktDatabaseHelper.COL_WATCHED_AT, jsonObject.optString("watched_at"))
                        put(TraktDatabaseHelper.COL_ACTION, jsonObject.optString("action"))
                        put(TraktDatabaseHelper.COL_TYPE, type)
                        when (type) {
                            "movie" -> {
                                val movie = jsonObject.optJSONObject("movie")
                                if (movie != null) {
                                    val ids = movie.optJSONObject("ids")
                                    put(TraktDatabaseHelper.COL_TITLE, movie.optString("title"))
                                    put(TraktDatabaseHelper.COL_YEAR, movie.optInt("year"))
                                    put(TraktDatabaseHelper.COL_TRAKT_ID, ids?.optInt("trakt", -1))
                                    put(TraktDatabaseHelper.COL_SLUG, ids?.optString("slug"))
                                    put(TraktDatabaseHelper.COL_IMDB, ids?.optString("imdb"))
                                    put(TraktDatabaseHelper.COL_TMDB, ids?.optInt("tmdb", -1))
                                }
                            }
                            "episode" -> {
                                val episode = jsonObject.optJSONObject("episode")
                                val show = jsonObject.optJSONObject("show")
                                val epIds = episode?.optJSONObject("ids")
                                val showIds = show?.optJSONObject("ids")
                                put(TraktDatabaseHelper.COL_SEASON, episode?.optInt("season"))
                                put(TraktDatabaseHelper.COL_NUMBER, episode?.optInt("number"))
                                put(TraktDatabaseHelper.COL_TITLE, episode?.optString("title"))
                                put(TraktDatabaseHelper.COL_TRAKT_ID, epIds?.optInt("trakt", -1))
                                put(TraktDatabaseHelper.COL_TVDB, epIds?.optInt("tvdb", -1))
                                put(TraktDatabaseHelper.COL_IMDB, epIds?.optString("imdb"))
                                put(TraktDatabaseHelper.COL_TMDB, epIds?.optInt("tmdb", -1))
                                put(TraktDatabaseHelper.COL_SHOW_TITLE, show?.optString("title"))
                                put(TraktDatabaseHelper.COL_SHOW_YEAR, show?.optInt("year"))
                                put(TraktDatabaseHelper.COL_SHOW_TRAKT_ID, showIds?.optInt("trakt", -1))
                                put(TraktDatabaseHelper.COL_SHOW_SLUG, showIds?.optString("slug"))
                                put(TraktDatabaseHelper.COL_SHOW_TVDB, showIds?.optInt("tvdb", -1))
                                put(TraktDatabaseHelper.COL_SHOW_IMDB, showIds?.optString("imdb"))
                                put(TraktDatabaseHelper.COL_SHOW_TMDB, showIds?.optInt("tmdb", -1))
                            }
                        }
                    }
                    allHistoryValues.add(values)
                }
            }

            if (!success) {
                fetchFailed = true
                break
            }

            if (itemsInPage < 50) {
                hasMorePages = false
            } else {
                page++
            }
        }

        if (fetchFailed) {
            Log.e(TAG, "fetchHistoryData failed on page $page, skipping database update")
            return false
        }

        val db = dbHelper.writableDatabase
        db.beginTransaction()
        try {
            db.delete(TraktDatabaseHelper.TABLE_HISTORY, null, null)
            for (values in allHistoryValues) {
                db.insert(TraktDatabaseHelper.TABLE_HISTORY, null, values)
            }
            db.setTransactionSuccessful()
            return true
        } finally {
            db.endTransaction()
        }
    }

    fun fetchWatchedDataMovie(): Boolean {
        val url = "https://api.trakt.tv/sync/watched/movies"
        val request = createRequest(url)
        return executeRequest(request) { response ->
            val db = dbHelper.writableDatabase
            db.beginTransaction()
            try {
                db.delete(TraktDatabaseHelper.TABLE_WATCHED, "${TraktDatabaseHelper.COL_TYPE} = ?", arrayOf("movie"))

                val jsonArray = JSONArray(response)
                for (i in 0 until jsonArray.length()) {
                    val jsonObject = jsonArray.getJSONObject(i)
                    val values = ContentValues().apply {
                        put(TraktDatabaseHelper.COL_PLAYS, jsonObject.optInt("plays"))
                        put(TraktDatabaseHelper.COL_LAST_WATCHED_AT, jsonObject.optString("last_watched_at"))
                        put(TraktDatabaseHelper.COL_LAST_UPDATED_AT, jsonObject.optString("last_updated_at"))
                    }

                    val movie = jsonObject.optJSONObject("movie")
                    if (movie != null) {
                        val ids = movie.optJSONObject("ids")
                        values.apply {
                            put(TraktDatabaseHelper.COL_TYPE, "movie")
                            put(TraktDatabaseHelper.COL_TITLE, movie.optString("title"))
                            put(TraktDatabaseHelper.COL_YEAR, movie.optInt("year"))
                            put(TraktDatabaseHelper.COL_TRAKT_ID, ids?.optInt("trakt", -1))
                            put(TraktDatabaseHelper.COL_SLUG, ids?.optString("slug"))
                            put(TraktDatabaseHelper.COL_IMDB, ids?.optString("imdb"))
                            put(TraktDatabaseHelper.COL_TMDB, ids?.optInt("tmdb", -1))
                        }
                        db.insert(TraktDatabaseHelper.TABLE_WATCHED, null, values)
                    }
                }
                db.setTransactionSuccessful()
            } finally {
                db.endTransaction()
            }
        }
    }

    fun fetchWatchedDataShow(): Boolean {
        val url = "https://api.trakt.tv/sync/watched/shows"
        val request = createRequest(url)
        return executeRequest(request) { response ->
            val db = dbHelper.writableDatabase
            db.beginTransaction()
            try {
                db.delete(TraktDatabaseHelper.TABLE_WATCHED, "${TraktDatabaseHelper.COL_TYPE} = ?", arrayOf("show"))
                db.delete(TraktDatabaseHelper.TABLE_SEASON_EPISODE_WATCHED, null, null)

                val jsonArray = JSONArray(response)
                for (i in 0 until jsonArray.length()) {
                    val jsonObject = jsonArray.getJSONObject(i)
                    val values = ContentValues().apply {
                        put(TraktDatabaseHelper.COL_PLAYS, jsonObject.optInt("plays"))
                        put(TraktDatabaseHelper.COL_LAST_WATCHED_AT, jsonObject.optString("last_watched_at"))
                        put(TraktDatabaseHelper.COL_LAST_UPDATED_AT, jsonObject.optString("last_updated_at"))
                    }

                    val show = jsonObject.optJSONObject("show")
                    if (show != null) {
                        val ids = show.optJSONObject("ids")
                        val showTraktId = ids?.optInt("trakt", -1) ?: -1
                        val showTmdbId = ids?.optInt("tmdb", -1) ?: -1

                        val showValues = ContentValues(values).apply {
                            put(TraktDatabaseHelper.COL_TYPE, "show")
                            put(TraktDatabaseHelper.COL_TITLE, show.optString("title"))
                            put(TraktDatabaseHelper.COL_YEAR, show.optInt("year"))
                            put(TraktDatabaseHelper.COL_TRAKT_ID, showTraktId)
                            put(TraktDatabaseHelper.COL_SLUG, ids?.optString("slug"))
                            put(TraktDatabaseHelper.COL_TVDB, ids?.optInt("tvdb", -1))
                            put(TraktDatabaseHelper.COL_IMDB, ids?.optString("imdb"))
                            put(TraktDatabaseHelper.COL_TMDB, showTmdbId)
                        }

                        db.insert(TraktDatabaseHelper.TABLE_WATCHED, null, showValues)

                        db.delete(TraktDatabaseHelper.TABLE_SEASON_EPISODE_WATCHED, "${TraktDatabaseHelper.COL_SHOW_TRAKT_ID} = ?", arrayOf(showTraktId.toString()))

                        val seasons = jsonObject.optJSONArray("seasons")
                        if (seasons != null) {
                            for (j in 0 until seasons.length()) {
                                val season = seasons.getJSONObject(j)
                                val seasonNumber = season.optInt("number")
                                val episodes = season.optJSONArray("episodes")

                                if (episodes != null) {
                                    for (k in 0 until episodes.length()) {
                                        val episode = episodes.getJSONObject(k)
                                        val episodeNumber = episode.optInt("number")

                                        val episodeValues = ContentValues().apply {
                                            put(TraktDatabaseHelper.COL_SHOW_TRAKT_ID, showTraktId)
                                            put(TraktDatabaseHelper.COL_SHOW_TMDB_ID, showTmdbId)
                                            put(TraktDatabaseHelper.COL_SEASON_NUMBER, seasonNumber)
                                            put(TraktDatabaseHelper.COL_EPISODE_NUMBER, episodeNumber)
                                            put(TraktDatabaseHelper.COL_PLAYS, episode.optInt("plays"))
                                            put(TraktDatabaseHelper.COL_LAST_WATCHED_AT, episode.optString("last_watched_at"))
                                        }
                                        db.insert(TraktDatabaseHelper.TABLE_SEASON_EPISODE_WATCHED, null, episodeValues)
                                    }
                                }
                            }
                        }
                    }
                }
                db.setTransactionSuccessful()
            } finally {
                db.endTransaction()
            }
        }
    }

    fun fetchCollectionData(): Boolean {
        val url = "https://api.trakt.tv/sync/collection/movies?extended=metadata"
        val request = createRequest(url)
        return executeRequest(request) { response ->
            val db = dbHelper.writableDatabase
            db.beginTransaction()
            try {
                db.delete(TraktDatabaseHelper.TABLE_COLLECTION, "${TraktDatabaseHelper.COL_TYPE} = ?", arrayOf("movie"))
                val jsonArray = JSONArray(response)
                for (i in 0 until jsonArray.length()) {
                    val jsonObject = jsonArray.getJSONObject(i)
                    val values = ContentValues().apply {
                        put(TraktDatabaseHelper.COL_COLLECTED_AT, jsonObject.optString("collected_at"))
                        put(TraktDatabaseHelper.COL_UPDATED_AT, jsonObject.optString("updated_at"))
                    }

                    val movie = jsonObject.optJSONObject("movie")
                    if (movie != null) {
                        val ids = movie.optJSONObject("ids")
                        values.apply {
                            put(TraktDatabaseHelper.COL_TYPE, "movie")
                            put(TraktDatabaseHelper.COL_TITLE, movie.optString("title"))
                            put(TraktDatabaseHelper.COL_YEAR, movie.optInt("year"))
                            put(TraktDatabaseHelper.COL_TRAKT_ID, ids?.optInt("trakt", -1))
                            put(TraktDatabaseHelper.COL_SLUG, ids?.optString("slug"))
                            put(TraktDatabaseHelper.COL_IMDB, ids?.optString("imdb"))
                            put(TraktDatabaseHelper.COL_TMDB, ids?.optInt("tmdb", -1))
                        }
                    }

                    val metadata = jsonObject.optJSONObject("metadata")
                    if (metadata != null) {
                        values.apply {
                            put(TraktDatabaseHelper.COL_MEDIA_TYPE, metadata.optString("media_type"))
                            put(TraktDatabaseHelper.COL_RESOLUTION, metadata.optString("resolution"))
                            put(TraktDatabaseHelper.COL_HDR, metadata.optString("hdr"))
                            put(TraktDatabaseHelper.COL_AUDIO, metadata.optString("audio"))
                            put(TraktDatabaseHelper.COL_AUDIO_CHANNELS, metadata.optString("audio_channels"))
                            put(TraktDatabaseHelper.COL_THD, metadata.optBoolean("3d"))
                        }
                    }

                    db.insert(TraktDatabaseHelper.TABLE_COLLECTION, null, values)
                }
                db.setTransactionSuccessful()
            } finally {
                db.endTransaction()
            }
        }
    }

    fun fetchCollectionShowData(): Boolean {
        val url = "https://api.trakt.tv/sync/collection/shows?extended=metadata"
        val request = createRequest(url)
        return executeRequest(request) { response ->
            val db = dbHelper.writableDatabase
            db.beginTransaction()
            try {
                db.delete(TraktDatabaseHelper.TABLE_COLLECTION, "${TraktDatabaseHelper.COL_TYPE} = ?", arrayOf("show"))

                val jsonArray = JSONArray(response)
                for (i in 0 until jsonArray.length()) {
                    val jsonObject = jsonArray.getJSONObject(i)
                    val values = ContentValues().apply {
                        put(TraktDatabaseHelper.COL_COLLECTED_AT, jsonObject.optString("last_collected_at"))
                        put(TraktDatabaseHelper.COL_UPDATED_AT, jsonObject.optString("last_updated_at"))
                    }

                    val show = jsonObject.optJSONObject("show")
                    if (show != null) {
                        val ids = show.optJSONObject("ids")
                        val showValues = ContentValues(values).apply {
                            put(TraktDatabaseHelper.COL_TYPE, "show")
                            put(TraktDatabaseHelper.COL_TITLE, show.optString("title"))
                            put(TraktDatabaseHelper.COL_YEAR, show.optInt("year"))
                            put(TraktDatabaseHelper.COL_TRAKT_ID, ids?.optInt("trakt", -1))
                            put(TraktDatabaseHelper.COL_SLUG, ids?.optString("slug"))
                            put(TraktDatabaseHelper.COL_TVDB, ids?.optInt("tvdb", -1))
                            put(TraktDatabaseHelper.COL_IMDB, ids?.optString("imdb"))
                            put(TraktDatabaseHelper.COL_TMDB, ids?.optInt("tmdb", -1))
                        }

                        val seasons = jsonObject.optJSONArray("seasons")
                        if (seasons != null) {
                            for (j in 0 until seasons.length()) {
                                val season = seasons.getJSONObject(j)
                                val seasonNumber = season.optInt("number")
                                val episodes = season.optJSONArray("episodes")
                                if (episodes != null) {
                                    for (k in 0 until episodes.length()) {
                                        val episode = episodes.getJSONObject(k)
                                        val episodeValues = ContentValues(showValues).apply {
                                            put(TraktDatabaseHelper.COL_SEASON, seasonNumber)
                                            put(TraktDatabaseHelper.COL_NUMBER, episode.optInt("number"))
                                            put(TraktDatabaseHelper.COL_COLLECTED_AT, episode.optString("collected_at"))
                                        }

                                        val metadata = episode.optJSONObject("metadata")
                                        if (metadata != null) {
                                            episodeValues.apply {
                                                put(TraktDatabaseHelper.COL_MEDIA_TYPE, metadata.optString("media_type"))
                                                put(TraktDatabaseHelper.COL_RESOLUTION, metadata.optString("resolution"))
                                                put(TraktDatabaseHelper.COL_HDR, metadata.optString("hdr"))
                                                put(TraktDatabaseHelper.COL_AUDIO, metadata.optString("audio"))
                                                put(TraktDatabaseHelper.COL_AUDIO_CHANNELS, metadata.optString("audio_channels"))
                                                put(TraktDatabaseHelper.COL_THD, metadata.optBoolean("3d"))
                                            }
                                        }

                                        db.insert(TraktDatabaseHelper.TABLE_COLLECTION, null, episodeValues)
                                    }
                                }
                            }
                        }
                    }
                }
                db.setTransactionSuccessful()
            } finally {
                db.endTransaction()
            }
        }
    }

    fun fetchUserLists(): Boolean {
        val url = "https://api.trakt.tv/users/me/lists"
        val request = createRequest(url)
        return executeRequest(request) { response ->
            val db = dbHelper.writableDatabase
            db.beginTransaction()
            try {
                db.delete(USER_LISTS, null, null)
                val jsonArray = JSONArray(response)
                for (i in 0 until jsonArray.length()) {
                    val jsonObject = jsonArray.getJSONObject(i)
                    val ids = jsonObject.optJSONObject("ids")
                    val values = ContentValues().apply {
                        put(TraktDatabaseHelper.COL_NAME, jsonObject.optString("name"))
                        put(TraktDatabaseHelper.COL_DESCRIPTION, jsonObject.optString("description"))
                        put(TraktDatabaseHelper.COL_PRIVACY, jsonObject.optString("privacy"))
                        put(TraktDatabaseHelper.COL_SHARE_LINK, jsonObject.optString("share_link"))
                        put(TraktDatabaseHelper.COL_TYPE, jsonObject.optString("type"))
                        put(TraktDatabaseHelper.COL_DISPLAY_NUMBERS, jsonObject.optBoolean("display_numbers"))
                        put(TraktDatabaseHelper.COL_ALLOW_COMMENTS, jsonObject.optBoolean("allow_comments"))
                        put(TraktDatabaseHelper.COL_SORT_BY, jsonObject.optString("sort_by"))
                        put(TraktDatabaseHelper.COL_SORT_HOW, jsonObject.optString("sort_how"))
                        put(TraktDatabaseHelper.COL_CREATED_AT, jsonObject.optString("created_at"))
                        put(TraktDatabaseHelper.COL_UPDATED_AT, jsonObject.optString("updated_at"))
                        put(TraktDatabaseHelper.COL_ITEM_COUNT, jsonObject.optInt("item_count"))
                        put(TraktDatabaseHelper.COL_COMMENT_COUNT, jsonObject.optInt("comment_count"))
                        put(TraktDatabaseHelper.COL_LIKES, jsonObject.optInt("likes"))
                        put(TraktDatabaseHelper.COL_TRAKT_ID, ids?.optInt("trakt", -1))
                        put(TraktDatabaseHelper.COL_SLUG, ids?.optString("slug"))
                    }
                    db.insert(USER_LISTS, null, values)
                }
                db.setTransactionSuccessful()
            } finally {
                db.endTransaction()
            }
        }
    }

    private fun getListsItems(listId: String): Boolean {
        val url = "https://api.trakt.tv/users/me/lists/$listId/items/"
        val request = createRequest(url)
        return executeRequest(request) { response ->
            val db = dbHelper.writableDatabase
            db.beginTransaction()
            try {
                db.delete(
                    TraktDatabaseHelper.TABLE_LIST_ITEM,
                    "${TraktDatabaseHelper.COL_LIST_ID} = ?",
                    arrayOf(listId)
                )
                val jsonArray = JSONArray(response)
                for (i in 0 until jsonArray.length()) {
                    val jsonObject = jsonArray.getJSONObject(i)
                    val type = jsonObject.optString("type")
                    val values = ContentValues().apply {
                        put(TraktDatabaseHelper.COL_LIST_ID, listId)
                        put(TraktDatabaseHelper.COL_RANK, jsonObject.optInt("rank"))
                        put(TraktDatabaseHelper.COL_LISTED_AT, jsonObject.optString("listed_at"))
                        put(TraktDatabaseHelper.COL_NOTES, jsonObject.optString("notes"))
                        put(TraktDatabaseHelper.COL_TYPE, type)
                        when (type) {
                            "movie" -> {
                                val movie = jsonObject.optJSONObject("movie")
                                if (movie != null) {
                                    val ids = movie.optJSONObject("ids")
                                    put(TraktDatabaseHelper.COL_TITLE, movie.optString("title"))
                                    put(TraktDatabaseHelper.COL_YEAR, movie.optInt("year"))
                                    put(TraktDatabaseHelper.COL_TRAKT_ID, ids?.optInt("trakt", -1))
                                    put(TraktDatabaseHelper.COL_SLUG, ids?.optString("slug"))
                                    put(TraktDatabaseHelper.COL_IMDB, ids?.optString("imdb"))
                                    put(TraktDatabaseHelper.COL_TMDB, ids?.optInt("tmdb", -1))
                                }
                            }
                            "show" -> {
                                val show = jsonObject.optJSONObject("show")
                                if (show != null) {
                                    val ids = show.optJSONObject("ids")
                                    put(TraktDatabaseHelper.COL_TITLE, show.optString("title"))
                                    put(TraktDatabaseHelper.COL_YEAR, show.optInt("year"))
                                    put(TraktDatabaseHelper.COL_TRAKT_ID, ids?.optInt("trakt", -1))
                                    put(TraktDatabaseHelper.COL_SLUG, ids?.optString("slug"))
                                    put(TraktDatabaseHelper.COL_TVDB, ids?.optInt("tvdb", -1))
                                    put(TraktDatabaseHelper.COL_IMDB, ids?.optString("imdb"))
                                    put(TraktDatabaseHelper.COL_TMDB, ids?.optInt("tmdb", -1))
                                }
                            }
                            "season" -> {
                                val season = jsonObject.optJSONObject("season")
                                val show = jsonObject.optJSONObject("show")
                                val seasonIds = season?.optJSONObject("ids")
                                val showIds = show?.optJSONObject("ids")
                                put(TraktDatabaseHelper.COL_SEASON, season?.optInt("number"))
                                put(TraktDatabaseHelper.COL_TVDB, seasonIds?.optInt("tvdb", -1))
                                put(TraktDatabaseHelper.COL_TMDB, seasonIds?.optInt("tmdb", -1))
                                put(TraktDatabaseHelper.COL_SHOW_TITLE, show?.optString("title"))
                                put(TraktDatabaseHelper.COL_SHOW_YEAR, show?.optInt("year"))
                                put(TraktDatabaseHelper.COL_SHOW_TRAKT_ID, showIds?.optInt("trakt", -1))
                                put(TraktDatabaseHelper.COL_SHOW_SLUG, showIds?.optString("slug"))
                                put(TraktDatabaseHelper.COL_SHOW_TVDB, showIds?.optInt("tvdb", -1))
                                put(TraktDatabaseHelper.COL_SHOW_IMDB, showIds?.optString("imdb"))
                                put(TraktDatabaseHelper.COL_SHOW_TMDB, showIds?.optInt("tmdb", -1))
                            }
                            "episode" -> {
                                val episode = jsonObject.optJSONObject("episode")
                                val show = jsonObject.optJSONObject("show")
                                val epIds = episode?.optJSONObject("ids")
                                val showIds = show?.optJSONObject("ids")
                                put(TraktDatabaseHelper.COL_SEASON, episode?.optInt("season"))
                                put(TraktDatabaseHelper.COL_NUMBER, episode?.optInt("number"))
                                put(TraktDatabaseHelper.COL_TITLE, episode?.optString("title"))
                                put(TraktDatabaseHelper.COL_TRAKT_ID, epIds?.optInt("trakt", -1))
                                put(TraktDatabaseHelper.COL_TVDB, epIds?.optInt("tvdb", -1))
                                put(TraktDatabaseHelper.COL_IMDB, epIds?.optString("imdb"))
                                put(TraktDatabaseHelper.COL_TMDB, epIds?.optInt("tmdb", -1))
                                put(TraktDatabaseHelper.COL_SHOW_TITLE, show?.optString("title"))
                                put(TraktDatabaseHelper.COL_SHOW_YEAR, show?.optInt("year"))
                                put(TraktDatabaseHelper.COL_SHOW_TRAKT_ID, showIds?.optInt("trakt", -1))
                                put(TraktDatabaseHelper.COL_SHOW_SLUG, showIds?.optString("slug"))
                                put(TraktDatabaseHelper.COL_SHOW_TVDB, showIds?.optInt("tvdb", -1))
                                put(TraktDatabaseHelper.COL_SHOW_IMDB, showIds?.optString("imdb"))
                                put(TraktDatabaseHelper.COL_SHOW_TMDB, showIds?.optInt("tmdb", -1))
                            }
                            "person" -> {
                                val person = jsonObject.optJSONObject("person")
                                if (person != null) {
                                    val ids = person.optJSONObject("ids")
                                    put(TraktDatabaseHelper.COL_NAME, person.optString("name"))
                                    put(TraktDatabaseHelper.COL_TRAKT_ID, ids?.optInt("trakt", -1))
                                    put(TraktDatabaseHelper.COL_SLUG, ids?.optString("slug"))
                                    put(TraktDatabaseHelper.COL_IMDB, ids?.optString("imdb"))
                                    put(TraktDatabaseHelper.COL_TMDB, ids?.optInt("tmdb", -1))
                                }
                            }
                        }
                    }
                    db.insert(TraktDatabaseHelper.TABLE_LIST_ITEM, null, values)
                }
                db.setTransactionSuccessful()
            } finally {
                db.endTransaction()
            }
        }
    }

    fun fetchCalendarData(): Boolean {
        val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        val today = sdf.format(Date())

        val showsUrl = "https://api.trakt.tv/calendars/my/shows/$today/30"
        val showsRequest = createRequest(showsUrl)
        val showsSuccess = executeRequest(showsRequest) { showResponse ->
            val db = dbHelper.writableDatabase
            db.beginTransaction()
            try {
                db.delete(TraktDatabaseHelper.TABLE_CALENDER, "${TraktDatabaseHelper.COL_TYPE} = ?", arrayOf("episode"))

                val showsArray = JSONArray(showResponse)
                for (i in 0 until showsArray.length()) {
                    val item = showsArray.getJSONObject(i)
                    val firstAired = item.optString("first_aired")
                    val episode = item.optJSONObject("episode")
                    val show = item.optJSONObject("show")
                    val epIds = episode?.optJSONObject("ids")
                    val showIds = show?.optJSONObject("ids")

                    val values = ContentValues().apply {
                        put(TraktDatabaseHelper.COL_TYPE, "episode")
                        put(TraktDatabaseHelper.COL_AIR_DATE, firstAired)
                        put(TraktDatabaseHelper.COL_SEASON, episode?.optInt("season"))
                        put(TraktDatabaseHelper.COL_NUMBER, episode?.optInt("number"))
                        put(TraktDatabaseHelper.COL_EPISODE_TITLE, episode?.optString("title"))
                        put(TraktDatabaseHelper.COL_EPISODE_TRAKT_ID, epIds?.optInt("trakt", -1))
                        put(TraktDatabaseHelper.COL_EPISODE_TVDB, epIds?.optInt("tvdb", -1))
                        put(TraktDatabaseHelper.COL_EPISODE_IMDB, epIds?.optString("imdb"))
                        put(TraktDatabaseHelper.COL_EPISODE_TMDB, epIds?.optInt("tmdb", -1))
                        put(TraktDatabaseHelper.COL_SHOW_TITLE, show?.optString("title"))
                        put(TraktDatabaseHelper.COL_SHOW_YEAR, show?.optInt("year"))
                        put(TraktDatabaseHelper.COL_SHOW_TRAKT_ID, showIds?.optInt("trakt", -1))
                        put(TraktDatabaseHelper.COL_SHOW_SLUG, showIds?.optString("slug"))
                        put(TraktDatabaseHelper.COL_SHOW_TVDB, showIds?.optInt("tvdb", -1))
                        put(TraktDatabaseHelper.COL_SHOW_IMDB, showIds?.optString("imdb"))
                        put(TraktDatabaseHelper.COL_SHOW_TMDB, showIds?.optInt("tmdb", -1))
                    }
                    db.insert(TraktDatabaseHelper.TABLE_CALENDER, null, values)
                }
                db.setTransactionSuccessful()
            } finally {
                db.endTransaction()
            }
        }

        val moviesUrl = "https://api.trakt.tv/calendars/my/movies/$today/30"
        val moviesRequest = createRequest(moviesUrl)
        val moviesSuccess = executeRequest(moviesRequest) { movieResponse ->
            val db = dbHelper.writableDatabase
            db.beginTransaction()
            try {
                db.delete(TraktDatabaseHelper.TABLE_CALENDER, "${TraktDatabaseHelper.COL_TYPE} = ?", arrayOf("movie"))

                val moviesArray = JSONArray(movieResponse)
                for (i in 0 until moviesArray.length()) {
                    val item = moviesArray.getJSONObject(i)
                    val releaseDate = item.optString("released")
                    val movie = item.optJSONObject("movie")
                    val ids = movie?.optJSONObject("ids")

                    val values = ContentValues().apply {
                        put(TraktDatabaseHelper.COL_TYPE, "movie")
                        put(TraktDatabaseHelper.COL_AIR_DATE, releaseDate)
                        put(TraktDatabaseHelper.COL_TITLE, movie?.optString("title"))
                        put(TraktDatabaseHelper.COL_YEAR, movie?.optInt("year"))
                        put(TraktDatabaseHelper.COL_SHOW_TRAKT_ID, ids?.optInt("trakt", -1))
                        put(TraktDatabaseHelper.COL_SLUG, ids?.optString("slug"))
                        put(TraktDatabaseHelper.COL_IMDB, ids?.optString("imdb"))
                        put(TraktDatabaseHelper.COL_SHOW_TMDB, ids?.optInt("tmdb", -1))
                    }
                    db.insert(TraktDatabaseHelper.TABLE_CALENDER, null, values)
                }
                db.setTransactionSuccessful()
            } finally {
                db.endTransaction()
            }
        }

        return showsSuccess && moviesSuccess
    }

    fun fetchCurrentlyWatching(onResponse: (String) -> Unit) {
        CoroutineScope(Dispatchers.IO).launch {
            val url = "https://api.trakt.tv/users/me/watching"
            val request = createRequest(url)
            executeRequest(request, onResponse)
        }
    }

    private fun createRequest(url: String): Request {
        return Request.Builder()
            .url(url)
            .get()
            .addHeader("Content-Type", "application/json")
            .addHeader("Authorization", "Bearer $accessToken")
            .addHeader("trakt-api-version", "2")
            .addHeader("trakt-api-key", clientId ?: "")
            .build()
    }

    private fun executeRequest(
        request: Request,
        onSuccess: (String) -> Unit,
    ): Boolean {
        val maxAttempts = 3
        for (attempt in 1..maxAttempts) {
            try {
                client.newCall(request).execute().use { response ->
                    if (response.code == 429 && attempt < maxAttempts) {
                        val retryAfter = (response.header("Retry-After")?.toLongOrNull() ?: 1L).coerceIn(1L, 30L)
                        Log.w(TAG, "Rate limited (429) on ${request.url}. Retry-After: $retryAfter s (attempt $attempt/$maxAttempts)")
                        Thread.sleep(retryAfter * 1000)
                        return@use
                    }

                    if (response.isSuccessful) {
                        val responseBody = response.body?.string()
                        if (!responseBody.isNullOrEmpty()) {
                            onSuccess(responseBody)
                            return true
                        } else {
                            Log.d(TAG, "Empty response body for ${request.url}")
                            return false
                        }
                    } else {
                        Log.e(TAG, "Request failed with code: ${response.code} for ${request.url}")
                        return false
                    }
                }
            } catch (e: InterruptedException) {
                Thread.currentThread().interrupt()
                return false
            } catch (e: IOException) {
                Log.e(TAG, "Network error: ${e.message}")
                return false
            } catch (e: Exception) {
                Log.e(TAG, "Error executing request: ${e.message}")
                return false
            }
        }
        return false
    }
}