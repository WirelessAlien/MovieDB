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
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import kotlin.math.roundToInt

data class WrappedRatedItem(
    val title: String,
    val rating: Float,
    val posterPath: String,
    val backdropPath: String = ""
)

data class WrappedData(
    val year: Int,
    val totalMovies: Int,
    val totalShows: Int,
    val totalEpisodes: Int,
    val totalTitles: Int,
    val topGenres: List<Pair<String, Int>>,
    val averageRating: Float,
    val ratedCount: Int,
    val topRatedTitleIds: List<WrappedRatedItem>,
    val lowestRatedTitle: String?,
    val firstTitle: String,
    val firstDate: String,
    val firstPosterPath: String,
    val firstBackdropPath: String,
    val lastTitle: String,
    val lastDate: String,
    val lastPosterPath: String,
    val lastBackdropPath: String,
    val heroBackdropPath: String,
    val topGenreBackdropPath: String,
    val peakMonth: String,
    val peakMonthIndex: Int,
    val peakMonthCount: Int,
    val monthlyCounts: List<Int>,
    val peakDayOfWeek: String,
    val peakDayOfWeekIndex: Int,
    val peakDayOfWeekPercentage: Int,
    val dayOfWeekCounts: List<Int>,
    val topBingeDate: String,
    val topBingeCount: Int,
    val personaBadge: String,
    val personaDescription: String
)

class WrappedHelper(private val context: Context) {
    private val dbHelper = MovieDatabaseHelper(context)
    private val standardFormat = SimpleDateFormat("yyyy-MM-dd", Locale.US).apply {
        isLenient = false
    }
    private val displayFormat = SimpleDateFormat("MMM d", Locale.getDefault())

    fun calculateWrappedData(year: Int): WrappedData? {
        try {
        val db = dbHelper.readableDatabase
        val startOfYear = "$year-01-01"
        val nextYearStart = "${year + 1}-01-01"

        // 1. Movies Watched in Year
        val movieQuery = """
            SELECT ${MovieDatabaseHelper.COLUMN_TITLE}, 
                   ${MovieDatabaseHelper.COLUMN_PERSONAL_FINISH_DATE}, 
                   ${MovieDatabaseHelper.COLUMN_PERSONAL_RATING}, 
                   ${MovieDatabaseHelper.COLUMN_GENRES},
                   ${MovieDatabaseHelper.COLUMN_MOVIES_ID},
                   ${MovieDatabaseHelper.COLUMN_ICON},
                   ${MovieDatabaseHelper.COLUMN_IMAGE}
            FROM ${MovieDatabaseHelper.TABLE_MOVIES}
            WHERE ${MovieDatabaseHelper.COLUMN_MOVIE} = 1 
              AND ${MovieDatabaseHelper.COLUMN_PERSONAL_FINISH_DATE} >= ? 
              AND ${MovieDatabaseHelper.COLUMN_PERSONAL_FINISH_DATE} < ?
        """
        
        // 2. Episodes Watched in Year
        val episodeQuery = """
            SELECT m.${MovieDatabaseHelper.COLUMN_TITLE}, 
                   e.${MovieDatabaseHelper.COLUMN_EPISODE_WATCH_DATE}, 
                   e.${MovieDatabaseHelper.COLUMN_EPISODE_RATING},
                   m.${MovieDatabaseHelper.COLUMN_GENRES},
                   m.${MovieDatabaseHelper.COLUMN_MOVIES_ID},
                   m.${MovieDatabaseHelper.COLUMN_ICON},
                   m.${MovieDatabaseHelper.COLUMN_IMAGE},
                   e.${MovieDatabaseHelper.COLUMN_SEASON_NUMBER},
                   e.${MovieDatabaseHelper.COLUMN_EPISODE_NUMBER}
            FROM ${MovieDatabaseHelper.TABLE_EPISODES} e
            INNER JOIN (
                SELECT ${MovieDatabaseHelper.COLUMN_MOVIES_ID},
                       MAX(${MovieDatabaseHelper.COLUMN_TITLE}) AS ${MovieDatabaseHelper.COLUMN_TITLE},
                       MAX(${MovieDatabaseHelper.COLUMN_GENRES}) AS ${MovieDatabaseHelper.COLUMN_GENRES},
                       MAX(${MovieDatabaseHelper.COLUMN_ICON}) AS ${MovieDatabaseHelper.COLUMN_ICON},
                       MAX(${MovieDatabaseHelper.COLUMN_IMAGE}) AS ${MovieDatabaseHelper.COLUMN_IMAGE}
                FROM ${MovieDatabaseHelper.TABLE_MOVIES}
                WHERE ${MovieDatabaseHelper.COLUMN_MOVIE} = 0
                GROUP BY ${MovieDatabaseHelper.COLUMN_MOVIES_ID}
            ) m ON e.${MovieDatabaseHelper.COLUMN_MOVIES_ID} = m.${MovieDatabaseHelper.COLUMN_MOVIES_ID}
            WHERE e.${MovieDatabaseHelper.COLUMN_EPISODE_WATCH_DATE} >= ? 
              AND e.${MovieDatabaseHelper.COLUMN_EPISODE_WATCH_DATE} < ?
        """

        val movieCursor = db.rawQuery(movieQuery, arrayOf(startOfYear, nextYearStart))
        val episodeCursor = try {
            db.rawQuery(episodeQuery, arrayOf(startOfYear, nextYearStart))
        } catch (e: Exception) {
            movieCursor.close()
            throw e
        }

        val watchedShowIds = mutableSetOf<Int>()
        val totalMovies = movieCursor.count
        val totalEpisodes = episodeCursor.count

        if (totalMovies == 0 && totalEpisodes == 0) {
            movieCursor.close()
            episodeCursor.close()
            return null
        }

        var totalRating = 0f
        var ratedCount = 0
        var lowestRating = Float.MAX_VALUE
        var lowestRatedTitle: String? = null

        val genreCounts = mutableMapOf<String, Int>()
        val genreBackdrops = mutableMapOf<String, String>()
        val monthCounts = mutableMapOf<Int, Int>() // 0-11
        val dayOfWeekCounts = mutableMapOf<Int, Int>() // 1-7
        val dateCounts = mutableMapOf<String, Int>() // YYYY-MM-DD -> Count

        data class WatchEvent(
            val title: String,
            val date: String,
            val dateObj: Date,
            val isMovie: Boolean,
            val posterPath: String,
            val backdropPath: String
        )
        val watchEvents = mutableListOf<WatchEvent>()
        val allRatedTitles = mutableListOf<WrappedRatedItem>()

        // Process Movies
        movieCursor.use { cursor ->
            while (cursor.moveToNext()) {
                val title = cursor.getString(0) ?: ""
                val dateStr = cursor.getString(1) ?: ""
                val rating = if (!cursor.isNull(2)) RatingStorage.toDisplayFloat(cursor.getInt(2)) else 0f
                val genresStr = cursor.getString(3) ?: ""
                val posterPath = cursor.getString(5) ?: ""
                val backdropPath = cursor.getString(6) ?: ""

                if (rating > 0) {
                    totalRating += rating
                    ratedCount++
                    if (rating < lowestRating) {
                        lowestRating = rating
                        lowestRatedTitle = title
                    }
                    allRatedTitles.add(WrappedRatedItem(title, rating, posterPath, backdropPath))
                }

                genresStr.split(",").map { it.trim() }.filter { it.isNotEmpty() }.forEach { genre ->
                    genreCounts[genre] = genreCounts.getOrDefault(genre, 0) + 1
                    if (backdropPath.isNotBlank() && !genreBackdrops.containsKey(genre)) {
                        genreBackdrops[genre] = backdropPath
                    }
                }

                try {
                    val dateObj = standardFormat.parse(dateStr)
                    if (dateObj != null) {
                        watchEvents.add(WatchEvent(title, dateStr, dateObj, true, posterPath, backdropPath))
                        processDateStats(dateObj, dateStr, monthCounts, dayOfWeekCounts, dateCounts)
                    }
                } catch (e: Exception) {}
            }
        }

        // Process Episodes
        val processedShowGenresForCounts = mutableSetOf<Int>()
        data class ShowRatingAgg(val title: String, val posterPath: String, val backdropPath: String, var sum: Float = 0f, var count: Int = 0)
        val showRatingsMap = mutableMapOf<Int, ShowRatingAgg>()
        episodeCursor.use { cursor ->
            while (cursor.moveToNext()) {
                val title = cursor.getString(0) ?: ""
                val dateStr = cursor.getString(1) ?: ""
                val rating = if (!cursor.isNull(2)) RatingStorage.toDisplayFloat(cursor.getInt(2)) else 0f
                val genresStr = cursor.getString(3) ?: ""
                val movieId = cursor.getInt(4) // TV Show ID
                val posterPath = cursor.getString(5) ?: ""
                val backdropPath = cursor.getString(6) ?: ""
                val seasonNum = cursor.getInt(7)
                val episodeNum = cursor.getInt(8)

                if (rating > 0) {
                    val agg = showRatingsMap.getOrPut(movieId) {
                        ShowRatingAgg(title, posterPath, backdropPath)
                    }
                    agg.sum += rating
                    agg.count++
                    if (rating < lowestRating) {
                        lowestRating = rating
                        lowestRatedTitle = "$title (S${seasonNum}E${episodeNum})"
                    }
                }

                watchedShowIds.add(movieId)

                if (!processedShowGenresForCounts.contains(movieId)) {
                    processedShowGenresForCounts.add(movieId)
                    genresStr.split(",").map { it.trim() }.filter { it.isNotEmpty() }.forEach { genre ->
                        genreCounts[genre] = genreCounts.getOrDefault(genre, 0) + 1
                        if (backdropPath.isNotBlank() && !genreBackdrops.containsKey(genre)) {
                            genreBackdrops[genre] = backdropPath
                        }
                    }
                }

                try {
                    val dateObj = standardFormat.parse(dateStr)
                    if (dateObj != null) {
                        watchEvents.add(WatchEvent(title, dateStr, dateObj, false, posterPath, backdropPath))
                        processDateStats(dateObj, dateStr, monthCounts, dayOfWeekCounts, dateCounts)
                    }
                } catch (_: Exception) {}
            }
        }

        for (agg in showRatingsMap.values) {
            if (agg.count > 0) {
                val showAvg = agg.sum / agg.count
                totalRating += showAvg
                ratedCount++
                allRatedTitles.add(WrappedRatedItem(agg.title, showAvg, agg.posterPath, agg.backdropPath))
            }
        }

        val totalShows = watchedShowIds.size
        val totalTitles = totalMovies + totalShows

        watchEvents.sortBy { it.dateObj }

        val averageRating = if (ratedCount > 0) totalRating / ratedCount else 0f
        
        val topGenres = genreCounts.entries.sortedByDescending { it.value }.take(5).map {
            Pair(
                it.key,
                if (totalTitles > 0) Math.round((it.value.toDouble() / totalTitles) * 100.0).toInt().coerceIn(0, 100) else 0
            )
        }
        
        val topRatedItems = allRatedTitles.sortedByDescending { it.rating }.distinctBy { "${it.title}|${it.posterPath}" }.take(5)
        val effectiveLowestRatedTitle = if (ratedCount > 1 && lowestRating < (topRatedItems.firstOrNull()?.rating ?: Float.MAX_VALUE)) {
            lowestRatedTitle
        } else {
            null
        }
        
        val firstEvent = watchEvents.firstOrNull()
        val firstTitle = firstEvent?.title ?: ""
        val firstDate = firstEvent?.dateObj?.let { displayFormat.format(it) } ?: ""
        val firstPosterPath = firstEvent?.posterPath ?: ""
        val firstBackdropPath = firstEvent?.backdropPath ?: ""
        
        val lastEvent = watchEvents.lastOrNull()
        val lastTitle = lastEvent?.title ?: ""
        val lastDate = lastEvent?.dateObj?.let { displayFormat.format(it) } ?: ""
        val lastPosterPath = lastEvent?.posterPath ?: ""
        val lastBackdropPath = lastEvent?.backdropPath ?: ""

        val heroBackdropPath = topRatedItems.firstOrNull { it.backdropPath.isNotBlank() }?.backdropPath
            ?: lastBackdropPath.ifBlank { firstBackdropPath }
        val topGenreBackdropPath = topGenres.firstOrNull()?.first?.let { genreBackdrops[it] } ?: ""

        val peakMonthIndex = monthCounts.maxByOrNull { it.value }?.key ?: 0
        val peakMonthCount = monthCounts.maxByOrNull { it.value }?.value ?: 0
        val peakMonthName = getMonthName(peakMonthIndex)
        val monthlyCountsList = (0..11).map { monthCounts.getOrDefault(it, 0) }

        val peakDayIndex = dayOfWeekCounts.maxByOrNull { it.value }?.key ?: Calendar.SUNDAY
        val peakDayCount = dayOfWeekCounts.maxByOrNull { it.value }?.value ?: 0
        val peakDayName = getDayOfWeekName(peakDayIndex)
        val peakDayOfWeekPercentage = if (totalMovies + totalEpisodes > 0) ((peakDayCount.toFloat() / (totalMovies + totalEpisodes)) * 100).roundToInt() else 0
        // Calendar.SUNDAY = 1 .. Calendar.SATURDAY = 7; convert to Mon..Sun or Sun..Sat (1..7)
        val dayOfWeekList = (Calendar.SUNDAY..Calendar.SATURDAY).map { dayOfWeekCounts.getOrDefault(it, 0) }

        val topBingeDateStr = dateCounts.maxByOrNull { it.value }?.key ?: ""
        val topBingeCount = dateCounts.maxByOrNull { it.value }?.value ?: 0
        val topBingeDateDisplay = try {
            val d = standardFormat.parse(topBingeDateStr)
            if (d != null) displayFormat.format(d) else topBingeDateStr
        } catch (e: Exception) {
            topBingeDateStr
        }

        // Determine Persona
        val personaBadge: String
        val personaDescription: String

        if (totalMovies == 0 && totalEpisodes == 0) {
            personaBadge = "The Ghost"
            personaDescription = "You didn't watch anything this year!"
        } else if (averageRating > 0 && averageRating < 5.5f && ratedCount > (totalMovies + totalShows) * 0.2) {
            personaBadge = "The Critic"
            personaDescription = "High percentage of low ratings. Tough crowd!"
        } else if (averageRating >= 8.5f && ratedCount > (totalMovies + totalShows) * 0.2) {
            personaBadge = "The Easy Pleaser"
            personaDescription = "You find the good in everything you watch."
        } else if (topGenres.isNotEmpty() && genreCounts[topGenres.first().first] ?: 0 > (totalMovies + totalShows) * 0.5) {
            personaBadge = "The Genre Loyalist"
            personaDescription = "Over 50% of your watches were ${topGenres.first().first}!"
        } else if (topBingeCount >= 10) {
            personaBadge = "The Marathoner"
            personaDescription = "Unstoppable! You watched $topBingeCount titles in a single day."
        } else {
            personaBadge = "The Explorer"
            personaDescription = "A well-rounded watcher with diverse tastes."
        }

        return WrappedData(
            year = year,
            totalMovies = totalMovies,
            totalShows = totalShows,
            totalEpisodes = totalEpisodes,
            totalTitles = totalTitles,
            topGenres = topGenres,
            averageRating = averageRating,
            ratedCount = ratedCount,
            topRatedTitleIds = topRatedItems,
            lowestRatedTitle = effectiveLowestRatedTitle,
            firstTitle = firstTitle,
            firstDate = firstDate,
            firstPosterPath = firstPosterPath,
            firstBackdropPath = firstBackdropPath,
            lastTitle = lastTitle,
            lastDate = lastDate,
            lastPosterPath = lastPosterPath,
            lastBackdropPath = lastBackdropPath,
            heroBackdropPath = heroBackdropPath,
            topGenreBackdropPath = topGenreBackdropPath,
            peakMonth = peakMonthName,
            peakMonthIndex = peakMonthIndex,
            peakMonthCount = peakMonthCount,
            monthlyCounts = monthlyCountsList,
            peakDayOfWeek = peakDayName,
            peakDayOfWeekIndex = peakDayIndex - 1,
            peakDayOfWeekPercentage = peakDayOfWeekPercentage,
            dayOfWeekCounts = dayOfWeekList,
            topBingeDate = topBingeDateDisplay,
            topBingeCount = topBingeCount,
            personaBadge = personaBadge,
            personaDescription = personaDescription
        )
        } finally {
            dbHelper.close()
        }
    }

    private fun processDateStats(
        dateObj: Date,
        dateStr: String,
        monthCounts: MutableMap<Int, Int>,
        dayOfWeekCounts: MutableMap<Int, Int>,
        dateCounts: MutableMap<String, Int>
    ) {
        val calendar = Calendar.getInstance()
        calendar.time = dateObj
        
        val month = calendar.get(Calendar.MONTH)
        monthCounts[month] = monthCounts.getOrDefault(month, 0) + 1
        
        val dayOfWeek = calendar.get(Calendar.DAY_OF_WEEK)
        dayOfWeekCounts[dayOfWeek] = dayOfWeekCounts.getOrDefault(dayOfWeek, 0) + 1
        
        val dayKey = standardFormat.format(dateObj)
        dateCounts[dayKey] = dateCounts.getOrDefault(dayKey, 0) + 1
    }

    private fun getMonthName(month: Int): String {
        val months = java.text.DateFormatSymbols(Locale.getDefault()).months
        return months.getOrNull(month)?.takeIf { it.isNotBlank() } ?: ""
    }

    private fun getDayOfWeekName(day: Int): String {
        val weekdays = java.text.DateFormatSymbols(Locale.getDefault()).weekdays
        return weekdays.getOrNull(day)?.takeIf { it.isNotBlank() } ?: ""
    }
    
    fun hasDataForYear(year: Int): Boolean {
        try {
            val db = dbHelper.readableDatabase
            val startOfYear = "$year-01-01"
            val nextYearStart = "${year + 1}-01-01"
            
            val movieQuery = """
                SELECT COUNT(*) FROM ${MovieDatabaseHelper.TABLE_MOVIES}
                WHERE ${MovieDatabaseHelper.COLUMN_MOVIE} = 1 
                  AND ${MovieDatabaseHelper.COLUMN_PERSONAL_FINISH_DATE} >= ? 
                  AND ${MovieDatabaseHelper.COLUMN_PERSONAL_FINISH_DATE} < ?
            """
            
            val episodeQuery = """
                SELECT COUNT(*) FROM ${MovieDatabaseHelper.TABLE_EPISODES} e
                INNER JOIN ${MovieDatabaseHelper.TABLE_MOVIES} m
                  ON e.${MovieDatabaseHelper.COLUMN_MOVIES_ID} = m.${MovieDatabaseHelper.COLUMN_MOVIES_ID}
                  AND m.${MovieDatabaseHelper.COLUMN_MOVIE} = 0
                WHERE e.${MovieDatabaseHelper.COLUMN_EPISODE_WATCH_DATE} >= ? 
                  AND e.${MovieDatabaseHelper.COLUMN_EPISODE_WATCH_DATE} < ?
            """
            
            var count = 0
            db.rawQuery(movieQuery, arrayOf(startOfYear, nextYearStart)).use { cursor ->
                if (cursor.moveToFirst()) count += cursor.getInt(0)
            }
            db.rawQuery(episodeQuery, arrayOf(startOfYear, nextYearStart)).use { cursor ->
                if (cursor.moveToFirst()) count += cursor.getInt(0)
            }
            return count > 0
        } finally {
            dbHelper.close()
        }
    }
}
