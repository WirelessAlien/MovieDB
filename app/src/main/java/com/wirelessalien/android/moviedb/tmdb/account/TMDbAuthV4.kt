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
package com.wirelessalien.android.moviedb.tmdb.account

import android.content.Context
import android.content.Intent
import android.content.SharedPreferences
import android.net.Uri
import androidx.preference.PreferenceManager
import com.wirelessalien.android.moviedb.helper.ConfigHelper.getConfigValue
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaTypeOrNull
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject

class TMDbAuthV4(private val context: Context) {
    private val apiKey: String? = getConfigValue(context, "api_read_access_token")
    private val preferences: SharedPreferences = PreferenceManager.getDefaultSharedPreferences(context)

    suspend fun authenticate(): String? {
        return withContext(Dispatchers.IO) {
            var accessToken: String? = null
            try {
                val client = com.wirelessalien.android.moviedb.NetworkClient.client
                val jSON = "application/json; charset=utf-8".toMediaTypeOrNull()

                // Create JSON object with redirect_to URL
                val json = JSONObject()
                json.put("redirect_to", "com.wirelessalien.android.moviedb://callback")

                // Generate a new request token
                val requestTokenRequest = Request.Builder()
                    .url("https://api.themoviedb.org/4/auth/request_token")
                    .post(
                        json.toString()
                            .toRequestBody(jSON)
                    ) // provide JSON object as request body
                    .addHeader("accept", "application/json")
                    .addHeader("content-type", "application/json")
                    .addHeader("authorization", "Bearer $apiKey")
                    .build()
                client.newCall(requestTokenRequest).execute().use { requestTokenResponse ->
                    if (!requestTokenResponse.isSuccessful) {
                        return@withContext null
                    }
                    val responseBody = requestTokenResponse.body?.string() ?: return@withContext null

                    // Parse the JSON response body
                    val jsonObject = JSONObject(responseBody)
                    val requestToken = jsonObject.getString("request_token")
                    preferences.edit().putString("request_token", requestToken).apply()
                    val uri =
                        Uri.parse("https://www.themoviedb.org/auth/access?request_token=$requestToken")
                    val browserIntent = Intent(Intent.ACTION_VIEW, uri).apply {
                        if (context !is android.app.Activity) {
                            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                        }
                    }
                    context.startActivity(browserIntent)
                    accessToken = requestToken
                }
            } catch (e: Exception) {
                e.printStackTrace()
            }
            accessToken
        }
    }
}